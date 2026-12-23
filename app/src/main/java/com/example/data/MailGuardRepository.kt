package com.example.data

import com.example.ml.ClassificationResult
import com.example.ml.EmailInput
import com.example.ml.EvaluationMetrics
import com.example.ml.LabeledEmail
import com.example.ml.PretrainedCorpus
import com.example.ml.SpamClassifierEngine
import com.example.ml.TokenStat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class FeedbackUpdateOutcome(
    val probBefore: Float,
    val probAfter: Float,
    val correctedIsSpam: Boolean,
    val newAccuracy: Float,
    val modelVersion: Int
)

class MailGuardRepository(
    private val dao: MailGuardDao
) {
    private val engine = SpamClassifierEngine()
    private val engineMutex = Mutex()

    val emailsFlow: Flow<List<EmailEntity>> = dao.observeAllEmails()
    val modelMetaFlow: Flow<ModelMetaEntity?> = dao.observeModelMeta()
    val snapshotsFlow: Flow<List<ModelSnapshotEntity>> = dao.observeSnapshots()
    val feedbackEventsFlow: Flow<List<FeedbackEventEntity>> = dao.observeFeedbackEvents()

    private val _metricsFlow = MutableStateFlow<EvaluationMetrics?>(null)
    val metricsFlow: StateFlow<EvaluationMetrics?> = _metricsFlow.asStateFlow()

    private val _topTokensFlow = MutableStateFlow<List<TokenStat>>(emptyList())
    val topTokensFlow: StateFlow<List<TokenStat>> = _topTokensFlow.asStateFlow()

    private val _vocabSizeFlow = MutableStateFlow(0)
    val vocabSizeFlow: StateFlow<Int> = _vocabSizeFlow.asStateFlow()

    private val _thresholdFlow = MutableStateFlow(0.50f)
    val thresholdFlow: StateFlow<Float> = _thresholdFlow.asStateFlow()

    private var initialized = false

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            if (initialized) return@withContext
            val existingMeta = dao.getModelMeta()
            if (existingMeta == null) {
                seedBaselineLocked()
            } else {
                val tokens = dao.getAllTokens().map {
                    com.example.ml.TokenState(
                        token = it.token,
                        spamCount = it.spamCount,
                        hamCount = it.hamCount,
                        isUserTouched = it.isUserTouched
                    )
                }
                engine.loadSnapshot(
                    spamDocs = existingMeta.spamDocCount,
                    hamDocs = existingMeta.hamDocCount,
                    version = existingMeta.version,
                    feedbackCount = existingMeta.feedbackUpdatesCount,
                    tokens = tokens
                )
                _thresholdFlow.value = existingMeta.threshold
                refreshDerivedMetricsLocked(existingMeta.threshold)
            }
            initialized = true
        }
    }

    private suspend fun seedBaselineLocked() {
        engine.fitBaseline(PretrainedCorpus.trainingEmails)
        val now = System.currentTimeMillis()
        val threshold = 0.50f
        _thresholdFlow.value = threshold

        persistEngineStateLocked(threshold, now)

        dao.clearEmails()
        val inboxEntities = PretrainedCorpus.incomingInbox.map { sample ->
            val res = engine.classify(EmailInput(sample.sender, sample.subject, sample.body), threshold)
            EmailEntity(
                sender = sample.sender,
                subject = sample.subject,
                body = sample.body,
                category = sample.category,
                timestamp = now - sample.timestampOffsetMinutes * 60_000L,
                predictedSpam = res.predictedSpam,
                spamProbability = res.spamProbability,
                confidence = res.confidence
            )
        }
        dao.insertEmails(inboxEntities)

        dao.clearFeedbackEvents()
        dao.clearSnapshots()

        // Seed 1-step prior baseline checkpoint + live validation evaluation for smooth initial trend line
        val currentEval = engine.evaluate(PretrainedCorpus.validationEmails, threshold)
        // Compute a genuine cold-start evaluation with only 1/3 of the corpus to plot honest learning progression
        val warmEngine = SpamClassifierEngine()
        val subset = PretrainedCorpus.trainingEmails.filterIndexed { index, _ -> index % 3 == 0 }
        warmEngine.fitBaseline(subset)
        val warmEval = warmEngine.evaluate(PretrainedCorpus.validationEmails, threshold)

        val midEngine = SpamClassifierEngine()
        val midSubset = PretrainedCorpus.trainingEmails.filterIndexed { index, _ -> index % 3 != 2 }
        midEngine.fitBaseline(midSubset)
        val midEval = midEngine.evaluate(PretrainedCorpus.validationEmails, threshold)

        dao.insertSnapshot(
            ModelSnapshotEntity(
                version = 0,
                label = "Seed 20",
                accuracy = warmEval.accuracy,
                precision = warmEval.precision,
                recall = warmEval.recall,
                f1Score = warmEval.f1Score,
                feedbackCount = 0,
                timestamp = now - 3 * 3_600_000L
            )
        )
        dao.insertSnapshot(
            ModelSnapshotEntity(
                version = 0,
                label = "Seed 40",
                accuracy = midEval.accuracy,
                precision = midEval.precision,
                recall = midEval.recall,
                f1Score = midEval.f1Score,
                feedbackCount = 0,
                timestamp = now - 2 * 3_600_000L
            )
        )
        dao.insertSnapshot(
            ModelSnapshotEntity(
                version = 1,
                label = "v1 Base",
                accuracy = currentEval.accuracy,
                precision = currentEval.precision,
                recall = currentEval.recall,
                f1Score = currentEval.f1Score,
                feedbackCount = 0,
                timestamp = now
            )
        )

        refreshDerivedMetricsLocked(threshold)
    }

    private suspend fun persistEngineStateLocked(threshold: Float, timestamp: Long) {
        dao.upsertModelMeta(
            ModelMetaEntity(
                id = 1,
                version = engine.modelVersion,
                spamDocCount = engine.spamDocCount,
                hamDocCount = engine.hamDocCount,
                feedbackUpdatesCount = engine.feedbackUpdatesCount,
                threshold = threshold,
                lastTrainedAt = timestamp
            )
        )
        val entities = engine.exportTokens().map {
            ModelTokenEntity(
                token = it.token,
                spamCount = it.spamCount,
                hamCount = it.hamCount,
                isUserTouched = it.isUserTouched
            )
        }
        dao.clearTokens()
        dao.upsertTokens(entities)
    }

    private suspend fun refreshDerivedMetricsLocked(threshold: Float) {
        val allEmails = dao.getAllEmails()
        val combinedEval = buildEvaluationDataset(allEmails)
        _metricsFlow.value = engine.evaluate(combinedEval, threshold)
        _topTokensFlow.value = engine.getTopTokens(limit = 60)
        _vocabSizeFlow.value = engine.vocabularySize()
    }

    private fun buildEvaluationDataset(allEmails: List<EmailEntity>): List<LabeledEmail> {
        val userVerified = allEmails.mapNotNull { email ->
            val label = email.userLabel ?: return@mapNotNull null
            LabeledEmail(
                sender = email.sender,
                subject = email.subject,
                body = email.body,
                isSpam = label,
                category = email.category
            )
        }
        return PretrainedCorpus.validationEmails + userVerified
    }

    suspend fun classifyLive(input: EmailInput): ClassificationResult = withContext(Dispatchers.Default) {
        engineMutex.withLock {
            engine.classify(input, _thresholdFlow.value)
        }
    }

    suspend fun saveScannedEmail(
        input: EmailInput,
        category: String = "Scanned",
        userLabel: Boolean? = null
    ): Long = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            val threshold = _thresholdFlow.value
            val before = engine.classify(input, threshold)
            var result = before
            val now = System.currentTimeMillis()

            if (userLabel != null) {
                engine.trainFromFeedback(input, userLabel)
                result = engine.classify(input, threshold)
                persistEngineStateLocked(threshold, now)
            }

            val id = dao.insertEmail(
                EmailEntity(
                    sender = input.sender.trim(),
                    subject = input.subject.trim(),
                    body = input.body.trim(),
                    category = category,
                    timestamp = now,
                    predictedSpam = result.predictedSpam,
                    spamProbability = result.spamProbability,
                    confidence = result.confidence,
                    userLabel = userLabel,
                    userConfirmed = userLabel != null && userLabel == before.predictedSpam,
                    isCustomScanned = true,
                    feedbackTimestamp = if (userLabel != null) now else null
                )
            )

            if (userLabel != null) {
                dao.insertFeedbackEvent(
                    FeedbackEventEntity(
                        emailId = id,
                        sender = input.sender.trim(),
                        subject = input.subject.trim(),
                        originalPredictedSpam = before.predictedSpam,
                        correctedIsSpam = userLabel,
                        probBefore = before.spamProbability,
                        probAfter = result.spamProbability,
                        timestamp = now
                    )
                )
                rescoreUnreviewedEmailsLocked(threshold)
                val metrics = engine.evaluate(buildEvaluationDataset(dao.getAllEmails()), threshold)
                _metricsFlow.value = metrics
                _topTokensFlow.value = engine.getTopTokens(limit = 60)
                _vocabSizeFlow.value = engine.vocabularySize()
                dao.insertSnapshot(
                    ModelSnapshotEntity(
                        version = engine.modelVersion,
                        label = "v${engine.modelVersion}",
                        accuracy = metrics.accuracy,
                        precision = metrics.precision,
                        recall = metrics.recall,
                        f1Score = metrics.f1Score,
                        feedbackCount = engine.feedbackUpdatesCount,
                        timestamp = now
                    )
                )
            }
            id
        }
    }

    suspend fun submitFeedback(
        emailId: Long,
        targetIsSpam: Boolean
    ): FeedbackUpdateOutcome? = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            val email = dao.getEmailById(emailId) ?: return@withContext null
            val input = EmailInput(email.sender, email.subject, email.body)
            val threshold = _thresholdFlow.value
            val before = engine.classify(input, threshold)
            val now = System.currentTimeMillis()

            // Train incrementally so similar tokens, domains, and bigrams immediately shift
            engine.trainFromFeedback(input, targetIsSpam)
            val after = engine.classify(input, threshold)

            val updatedEmail = email.copy(
                predictedSpam = after.predictedSpam,
                spamProbability = after.spamProbability,
                confidence = after.confidence,
                userLabel = targetIsSpam,
                userConfirmed = (targetIsSpam == before.predictedSpam),
                feedbackTimestamp = now
            )
            dao.updateEmail(updatedEmail)

            dao.insertFeedbackEvent(
                FeedbackEventEntity(
                    emailId = email.id,
                    sender = email.sender,
                    subject = email.subject,
                    originalPredictedSpam = before.predictedSpam,
                    correctedIsSpam = targetIsSpam,
                    probBefore = before.spamProbability,
                    probAfter = after.spamProbability,
                    timestamp = now
                )
            )

            persistEngineStateLocked(threshold, now)
            rescoreUnreviewedEmailsLocked(threshold)

            val metrics = engine.evaluate(buildEvaluationDataset(dao.getAllEmails()), threshold)
            _metricsFlow.value = metrics
            _topTokensFlow.value = engine.getTopTokens(limit = 60)
            _vocabSizeFlow.value = engine.vocabularySize()

            dao.insertSnapshot(
                ModelSnapshotEntity(
                    version = engine.modelVersion,
                    label = "v${engine.modelVersion}",
                    accuracy = metrics.accuracy,
                    precision = metrics.precision,
                    recall = metrics.recall,
                    f1Score = metrics.f1Score,
                    feedbackCount = engine.feedbackUpdatesCount,
                    timestamp = now
                )
            )

            FeedbackUpdateOutcome(
                probBefore = before.spamProbability,
                probAfter = after.spamProbability,
                correctedIsSpam = targetIsSpam,
                newAccuracy = metrics.accuracy,
                modelVersion = engine.modelVersion
            )
        }
    }

    suspend fun updateThreshold(newThreshold: Float) = withContext(Dispatchers.IO) {
        val clamped = newThreshold.coerceIn(0.15f, 0.85f)
        engineMutex.withLock {
            _thresholdFlow.value = clamped
            val meta = dao.getModelMeta()
            if (meta != null) {
                dao.upsertModelMeta(meta.copy(threshold = clamped))
            }
            rescoreAllEmailsLocked(clamped)
            refreshDerivedMetricsLocked(clamped)
        }
    }

    suspend fun retrainFullModel(): EvaluationMetrics = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            val threshold = _thresholdFlow.value
            val allEmails = dao.getAllEmails()
            val corrections = allEmails.mapNotNull { email ->
                val label = email.userLabel ?: return@mapNotNull null
                EmailInput(email.sender, email.subject, email.body) to label
            }
            val now = System.currentTimeMillis()
            engine.retrainFull(PretrainedCorpus.trainingEmails, corrections)
            persistEngineStateLocked(threshold, now)
            rescoreAllEmailsLocked(threshold)
            val metrics = engine.evaluate(buildEvaluationDataset(dao.getAllEmails()), threshold)
            _metricsFlow.value = metrics
            _topTokensFlow.value = engine.getTopTokens(limit = 60)
            _vocabSizeFlow.value = engine.vocabularySize()

            dao.insertSnapshot(
                ModelSnapshotEntity(
                    version = engine.modelVersion,
                    label = "v${engine.modelVersion}★",
                    accuracy = metrics.accuracy,
                    precision = metrics.precision,
                    recall = metrics.recall,
                    f1Score = metrics.f1Score,
                    feedbackCount = engine.feedbackUpdatesCount,
                    timestamp = now
                )
            )
            metrics
        }
    }

    suspend fun resetToBaseline() = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            seedBaselineLocked()
        }
    }

    suspend fun deleteEmail(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteEmailById(id)
        engineMutex.withLock {
            refreshDerivedMetricsLocked(_thresholdFlow.value)
        }
    }

    private suspend fun rescoreUnreviewedEmailsLocked(threshold: Float) {
        val all = dao.getAllEmails()
        val updated = all.filter { it.userLabel == null }.map { email ->
            val res = engine.classify(EmailInput(email.sender, email.subject, email.body), threshold)
            email.copy(
                predictedSpam = res.predictedSpam,
                spamProbability = res.spamProbability,
                confidence = res.confidence
            )
        }
        if (updated.isNotEmpty()) {
            dao.updateEmails(updated)
        }
    }

    private suspend fun rescoreAllEmailsLocked(threshold: Float) {
        val all = dao.getAllEmails()
        val updated = all.map { email ->
            val res = engine.classify(EmailInput(email.sender, email.subject, email.body), threshold)
            email.copy(
                predictedSpam = res.predictedSpam,
                spamProbability = res.spamProbability,
                confidence = res.confidence
            )
        }
        if (updated.isNotEmpty()) {
            dao.updateEmails(updated)
        }
    }
}

package com.example.ml

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * On-device Multinomial Naive Bayes spam classifier with Laplace smoothing,
 * domain/structural heuristic log-odds fusion, calibrated confidence scoring,
 * explainable token contributions, and online incremental learning from user feedback.
 */
class SpamClassifierEngine {

    private val spamCounts = mutableMapOf<String, Float>()
    private val hamCounts = mutableMapOf<String, Float>()
    private val userTouchedTokens = mutableSetOf<String>()

    var spamDocCount: Float = 0f
        private set
    var hamDocCount: Float = 0f
        private set
    var totalSpamTokenWeight: Float = 0f
        private set
    var totalHamTokenWeight: Float = 0f
        private set
    var modelVersion: Int = 1
        private set
    var feedbackUpdatesCount: Int = 0
        private set

    // Laplace smoothing constant alpha
    private val alpha = 0.75f

    // Temperature scaling for calibrated sigmoid probabilities
    private val temperature = 3.15f

    fun loadSnapshot(
        spamDocs: Float,
        hamDocs: Float,
        version: Int,
        feedbackCount: Int,
        tokens: List<TokenState>
    ) {
        spamCounts.clear()
        hamCounts.clear()
        userTouchedTokens.clear()
        spamDocCount = spamDocs
        hamDocCount = hamDocs
        modelVersion = version
        feedbackUpdatesCount = feedbackCount
        var totalSpam = 0f
        var totalHam = 0f
        for (t in tokens) {
            if (t.spamCount > 0f) {
                spamCounts[t.token] = t.spamCount
                totalSpam += t.spamCount
            }
            if (t.hamCount > 0f) {
                hamCounts[t.token] = t.hamCount
                totalHam += t.hamCount
            }
            if (t.isUserTouched) {
                userTouchedTokens.add(t.token)
            }
        }
        totalSpamTokenWeight = totalSpam
        totalHamTokenWeight = totalHam
    }

    fun exportTokens(): List<TokenState> {
        val allKeys = spamCounts.keys + hamCounts.keys
        return allKeys.map { key ->
            TokenState(
                token = key,
                spamCount = spamCounts[key] ?: 0f,
                hamCount = hamCounts[key] ?: 0f,
                isUserTouched = key in userTouchedTokens
            )
        }
    }

    fun vocabularySize(): Int = (spamCounts.keys + hamCounts.keys).size

    fun fitBaseline(corpus: List<LabeledEmail> = PretrainedCorpus.trainingEmails) {
        spamCounts.clear()
        hamCounts.clear()
        userTouchedTokens.clear()
        spamDocCount = 0f
        hamDocCount = 0f
        totalSpamTokenWeight = 0f
        totalHamTokenWeight = 0f
        modelVersion = 1
        feedbackUpdatesCount = 0

        for (sample in corpus) {
            trainInternal(
                EmailInput(sample.sender, sample.subject, sample.body),
                isSpam = sample.isSpam,
                sampleWeight = 1.0f,
                markUserTouched = false
            )
        }
    }

    /**
     * Incrementally learns from a single user feedback event.
     * Boosted sampleWeight (default 2.4x) ensures user corrections immediately adapt
     * domain, subject, and body weights without destabilizing the broader vocabulary.
     */
    fun trainFromFeedback(
        input: EmailInput,
        targetIsSpam: Boolean,
        sampleWeight: Float = 2.4f
    ) {
        trainInternal(
            input = input,
            isSpam = targetIsSpam,
            sampleWeight = sampleWeight,
            markUserTouched = true
        )
        modelVersion += 1
        feedbackUpdatesCount += 1
    }

    /**
     * Full retrain over baseline corpus plus all user-labeled emails with elevated feedback weight.
     */
    fun retrainFull(
        baseline: List<LabeledEmail>,
        userCorrections: List<Pair<EmailInput, Boolean>>
    ) {
        val prevFeedbackCount = feedbackUpdatesCount
        val prevVersion = modelVersion
        fitBaseline(baseline)
        for ((input, isSpam) in userCorrections) {
            trainInternal(
                input = input,
                isSpam = isSpam,
                sampleWeight = 2.6f,
                markUserTouched = true
            )
        }
        feedbackUpdatesCount = prevFeedbackCount
        modelVersion = prevVersion + 1
    }

    private fun trainInternal(
        input: EmailInput,
        isSpam: Boolean,
        sampleWeight: Float,
        markUserTouched: Boolean
    ) {
        val features = EmailFeatureExtractor.extract(input)
        if (isSpam) {
            spamDocCount += sampleWeight
            for ((token, weight) in features.tokenWeights) {
                val delta = weight * sampleWeight
                spamCounts[token] = (spamCounts[token] ?: 0f) + delta
                totalSpamTokenWeight += delta
                if (markUserTouched) userTouchedTokens.add(token)
            }
        } else {
            hamDocCount += sampleWeight
            for ((token, weight) in features.tokenWeights) {
                val delta = weight * sampleWeight
                hamCounts[token] = (hamCounts[token] ?: 0f) + delta
                totalHamTokenWeight += delta
                if (markUserTouched) userTouchedTokens.add(token)
            }
        }
    }

    fun classify(input: EmailInput, threshold: Float = 0.50f): ClassificationResult {
        val features = EmailFeatureExtractor.extract(input)
        val vocabSize = maxOf(vocabularySize().toFloat(), 1f)

        val totalDocs = (spamDocCount + hamDocCount).coerceAtLeast(1f)
        val pSpamPrior = (spamDocCount + 1f) / (totalDocs + 2f)
        val pHamPrior = (hamDocCount + 1f) / (totalDocs + 2f)
        val priorLogOdds = ln(pSpamPrior / pHamPrior)

        val spamDenom = totalSpamTokenWeight + alpha * vocabSize
        val hamDenom = totalHamTokenWeight + alpha * vocabSize

        var senderTokenLogOdds = 0f
        var subjectTokenLogOdds = 0f
        var bodyTokenLogOdds = 0f

        val contributions = mutableListOf<TokenContribution>()

        for ((token, weight) in features.tokenWeights) {
            val sCount = spamCounts[token] ?: 0f
            val hCount = hamCounts[token] ?: 0f
            if (sCount == 0f && hCount == 0f) continue

            val pGivenSpam = (sCount + alpha) / spamDenom
            val pGivenHam = (hCount + alpha) / hamDenom
            // Scale by sqrt-dampened weight to avoid single repeated words overwhelming probability
            val effectiveWeight = weight.coerceAtMost(2.8f)
            val impact = ln(pGivenSpam / pGivenHam) * effectiveWeight

            val (label, source) = EmailFeatureExtractor.formatTokenLabel(token)
            when (source) {
                "SENDER" -> senderTokenLogOdds += impact
                "SUBJECT" -> subjectTokenLogOdds += impact
                else -> bodyTokenLogOdds += impact
            }

            if (abs(impact) >= 0.08f) {
                contributions += TokenContribution(
                    token = token,
                    displayLabel = label,
                    source = source,
                    logOddsImpact = impact,
                    weight = weight,
                    isUserReinforced = token in userTouchedTokens
                )
            }
        }

        // Fuse probabilistic evidence with bounded domain & structural heuristics
        val combinedSender = senderTokenLogOdds + features.senderLogOdds * 1.15f
        val combinedHeuristic = features.heuristicLogOdds * 1.1f
        val totalLogOdds = priorLogOdds + combinedSender + subjectTokenLogOdds + bodyTokenLogOdds + combinedHeuristic

        // Add major heuristic risk signals as visible contributions too
        features.structuralSignals.forEach { sig ->
            contributions += TokenContribution(
                token = sig.id,
                displayLabel = sig.title,
                source = "HEURISTIC",
                logOddsImpact = sig.logOddsImpact,
                weight = 1f,
                isUserReinforced = false
            )
        }

        val calibratedProb = sigmoid(totalLogOdds / temperature).coerceIn(0.01f, 0.99f)
        val predictedSpam = calibratedProb >= threshold
        val confidence = if (predictedSpam) calibratedProb else (1f - calibratedProb)

        val riskTier = when {
            calibratedProb >= 0.86f -> RiskTier.CRITICAL
            calibratedProb >= threshold && calibratedProb >= 0.60f -> RiskTier.HIGH
            calibratedProb in (threshold - 0.14f)..(threshold + 0.14f) -> RiskTier.UNCERTAIN
            calibratedProb <= 0.16f -> RiskTier.VERIFIED
            else -> RiskTier.LOW
        }

        val topContributions = contributions
            .sortedByDescending { abs(it.logOddsImpact) }
            .take(8)

        return ClassificationResult(
            spamProbability = calibratedProb,
            predictedSpam = predictedSpam,
            confidence = confidence.coerceIn(0.50f, 0.99f),
            thresholdUsed = threshold,
            riskTier = riskTier,
            topContributions = topContributions,
            riskSignals = features.structuralSignals.sortedByDescending { abs(it.logOddsImpact) },
            breakdown = ScoreBreakdown(
                priorLogOdds = priorLogOdds,
                senderScore = combinedSender,
                subjectScore = subjectTokenLogOdds,
                bodyScore = bodyTokenLogOdds,
                heuristicScore = combinedHeuristic,
                totalLogOdds = totalLogOdds
            )
        )
    }

    /**
     * Evaluates current model weights against a labeled dataset (validation split + verified user feedback).
     */
    fun evaluate(
        dataset: List<LabeledEmail>,
        threshold: Float = 0.50f
    ): EvaluationMetrics {
        var tp = 0
        var fp = 0
        var tn = 0
        var fn = 0
        var confSum = 0f

        val bucketSpam = IntArray(5)
        val bucketSafe = IntArray(5)

        for (sample in dataset) {
            val result = classify(EmailInput(sample.sender, sample.subject, sample.body), threshold)
            confSum += result.confidence

            when {
                sample.isSpam && result.predictedSpam -> tp++
                !sample.isSpam && result.predictedSpam -> fp++
                !sample.isSpam && !result.predictedSpam -> tn++
                sample.isSpam && !result.predictedSpam -> fn++
            }

            // Confidence buckets: 50-60, 60-70, 70-80, 80-90, 90-100
            val idx = ((result.confidence - 0.50f) / 0.10f).toInt().coerceIn(0, 4)
            if (result.predictedSpam) bucketSpam[idx]++ else bucketSafe[idx]++
        }

        val total = (tp + fp + tn + fn).coerceAtLeast(1)
        val accuracy = (tp + tn).toFloat() / total
        val precision = if (tp + fp > 0) tp.toFloat() / (tp + fp) else 1f
        val recall = if (tp + fn > 0) tp.toFloat() / (tp + fn) else 1f
        val f1 = if (precision + recall > 0f) 2f * precision * recall / (precision + recall) else 0f
        val specificity = if (tn + fp > 0) tn.toFloat() / (tn + fp) else 1f
        val fpr = if (fp + tn > 0) fp.toFloat() / (fp + tn) else 0f
        val avgConf = confSum / total

        val labels = listOf("50–60%", "60–70%", "70–80%", "80–90%", "90–100%")
        val buckets = labels.indices.map { i ->
            ConfidenceBucket(
                label = labels[i],
                spamCount = bucketSpam[i],
                safeCount = bucketSafe[i]
            )
        }

        return EvaluationMetrics(
            confusionMatrix = ConfusionMatrix(tp, fp, tn, fn),
            accuracy = accuracy,
            precision = precision,
            recall = recall,
            f1Score = f1,
            specificity = specificity,
            falsePositiveRate = fpr,
            avgConfidence = avgConf,
            threshold = threshold,
            confidenceBuckets = buckets
        )
    }

    fun getTopTokens(limit: Int = 40, filterSpam: Boolean? = null): List<TokenStat> {
        val vocabSize = maxOf(vocabularySize().toFloat(), 1f)
        val spamDenom = totalSpamTokenWeight + alpha * vocabSize
        val hamDenom = totalHamTokenWeight + alpha * vocabSize

        val allKeys = spamCounts.keys + hamCounts.keys
        val stats = allKeys.mapNotNull { key ->
            if (key.startsWith("__")) return@mapNotNull null
            val s = spamCounts[key] ?: 0f
            val h = hamCounts[key] ?: 0f
            if (s + h < 1.5f) return@mapNotNull null
            val llr = ln(((s + alpha) / spamDenom) / ((h + alpha) / hamDenom))
            TokenStat(
                token = key,
                spamCount = s,
                hamCount = h,
                logOdds = llr,
                isUserTouched = key in userTouchedTokens
            )
        }

        return when (filterSpam) {
            true -> stats.filter { it.logOdds > 0f }.sortedByDescending { it.logOdds }.take(limit)
            false -> stats.filter { it.logOdds < 0f }.sortedBy { it.logOdds }.take(limit)
            null -> stats.sortedByDescending { abs(it.logOdds) }.take(limit)
        }
    }

    private fun sigmoid(x: Float): Float {
        val clamped = x.coerceIn(-12f, 12f)
        return (1.0 / (1.0 + exp(-clamped.toDouble()))).toFloat()
    }
}

data class TokenState(
    val token: String,
    val spamCount: Float,
    val hamCount: Float,
    val isUserTouched: Boolean
)

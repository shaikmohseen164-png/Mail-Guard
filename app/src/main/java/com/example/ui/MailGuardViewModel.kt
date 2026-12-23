package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EmailEntity
import com.example.data.FeedbackEventEntity
import com.example.data.MailGuardDatabase
import com.example.data.MailGuardRepository
import com.example.data.ModelMetaEntity
import com.example.data.ModelSnapshotEntity
import com.example.ml.ClassificationResult
import com.example.ml.EmailInput
import com.example.ml.EvaluationMetrics
import com.example.ml.PretrainedCorpus
import com.example.ml.ScanPreset
import com.example.ml.TokenStat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    INBOX("Inbox"),
    SCAN("Scan"),
    MODEL("Model")
}

enum class InboxFilter(val label: String) {
    ALL("All"),
    SPAM("Spam"),
    SAFE("Safe"),
    BORDERLINE("Borderline"),
    REVIEWED("Reviewed")
}

enum class TokenFilter(val label: String) {
    ALL("All Signals"),
    SPAM("Spam Words"),
    SAFE("Safe Words")
}

data class MailGuardUiState(
    val isReady: Boolean = false,
    val activeTab: AppTab = AppTab.DASHBOARD,
    val darkThemeOverride: Boolean? = null,
    val emails: List<EmailEntity> = emptyList(),
    val inboxFilter: InboxFilter = InboxFilter.ALL,
    val inboxQuery: String = "",
    val selectedEmailId: Long? = null,
    val selectedClassification: ClassificationResult? = null,
    val metrics: EvaluationMetrics? = null,
    val modelMeta: ModelMetaEntity? = null,
    val snapshots: List<ModelSnapshotEntity> = emptyList(),
    val feedbackEvents: List<FeedbackEventEntity> = emptyList(),
    val topTokens: List<TokenStat> = emptyList(),
    val tokenFilter: TokenFilter = TokenFilter.ALL,
    val tokenQuery: String = "",
    val vocabSize: Int = 0,
    val threshold: Float = 0.50f,
    // Live Scanner fields
    val scanSender: String = "",
    val scanSubject: String = "",
    val scanBody: String = "",
    val liveScanResult: ClassificationResult? = null,
    val isBusy: Boolean = false
) {
    val selectedEmail: EmailEntity?
        get() = selectedEmailId?.let { id -> emails.firstOrNull { it.id == id } }

    val filteredEmails: List<EmailEntity>
        get() {
            val q = inboxQuery.trim().lowercase(Locale.US)
            return emails.filter { email ->
                val matchesFilter = when (inboxFilter) {
                    InboxFilter.ALL -> true
                    InboxFilter.SPAM -> email.predictedSpam
                    InboxFilter.SAFE -> !email.predictedSpam
                    InboxFilter.BORDERLINE -> email.confidence < 0.78f
                    InboxFilter.REVIEWED -> email.userLabel != null
                }
                val matchesQuery = q.isEmpty() ||
                    email.subject.lowercase(Locale.US).contains(q) ||
                    email.sender.lowercase(Locale.US).contains(q) ||
                    email.body.lowercase(Locale.US).contains(q) ||
                    email.category.lowercase(Locale.US).contains(q)
                matchesFilter && matchesQuery
            }
        }

    val filteredTokens: List<TokenStat>
        get() {
            val q = tokenQuery.trim().lowercase(Locale.US)
            return topTokens.filter { stat ->
                val matchesFilter = when (tokenFilter) {
                    TokenFilter.ALL -> true
                    TokenFilter.SPAM -> stat.logOdds > 0f
                    TokenFilter.SAFE -> stat.logOdds < 0f
                }
                val matchesQuery = q.isEmpty() || stat.token.lowercase(Locale.US).contains(q)
                matchesFilter && matchesQuery
            }
        }

    val spamCount: Int get() = emails.count { it.predictedSpam }
    val safeCount: Int get() = emails.count { !it.predictedSpam }
    val borderlineCount: Int get() = emails.count { it.confidence < 0.78f }
    val reviewedCount: Int get() = emails.count { it.userLabel != null }
}

class MailGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MailGuardRepository(
        MailGuardDatabase.getInstance(application).dao()
    )

    private val _uiState = MutableStateFlow(MailGuardUiState())
    val uiState: StateFlow<MailGuardUiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            _uiState.update { it.copy(isReady = true) }

            // Pre-populate live scanner with a crisp phishing example? No, leave clean with preset chips
            combine(
                repository.emailsFlow,
                repository.modelMetaFlow,
                repository.snapshotsFlow,
                repository.feedbackEventsFlow,
                repository.metricsFlow
            ) { emails, meta, snapshots, events, metrics ->
                CombinedCore(emails, meta, snapshots, events, metrics)
            }.collect { core ->
                _uiState.update { state ->
                    state.copy(
                        emails = core.emails,
                        modelMeta = core.meta,
                        snapshots = core.snapshots,
                        feedbackEvents = core.events,
                        metrics = core.metrics
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                repository.topTokensFlow,
                repository.vocabSizeFlow,
                repository.thresholdFlow
            ) { tokens, vocab, threshold ->
                Triple(tokens, vocab, threshold)
            }.collect { (tokens, vocab, threshold) ->
                _uiState.update { state ->
                    state.copy(
                        topTokens = tokens,
                        vocabSize = vocab,
                        threshold = threshold
                    )
                }
                refreshSelectedClassification()
                refreshLiveScanIfPresent()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab, selectedEmailId = null, selectedClassification = null) }
    }

    fun toggleDarkTheme(currentIsDark: Boolean) {
        _uiState.update { it.copy(darkThemeOverride = !currentIsDark) }
    }

    fun setInboxFilter(filter: InboxFilter) {
        _uiState.update { it.copy(inboxFilter = filter) }
    }

    fun setInboxQuery(query: String) {
        _uiState.update { it.copy(inboxQuery = query) }
    }

    fun setTokenFilter(filter: TokenFilter) {
        _uiState.update { it.copy(tokenFilter = filter) }
    }

    fun setTokenQuery(query: String) {
        _uiState.update { it.copy(tokenQuery = query) }
    }

    fun openEmailDetail(email: EmailEntity) {
        _uiState.update { it.copy(selectedEmailId = email.id, activeTab = AppTab.INBOX) }
        viewModelScope.launch {
            val result = repository.classifyLive(EmailInput(email.sender, email.subject, email.body))
            _uiState.update { state ->
                if (state.selectedEmailId == email.id) state.copy(selectedClassification = result) else state
            }
        }
    }

    fun closeEmailDetail() {
        _uiState.update { it.copy(selectedEmailId = null, selectedClassification = null) }
    }

    fun submitEmailFeedback(emailId: Long, markAsSpam: Boolean) {
        viewModelScope.launch {
            val outcome = repository.submitFeedback(emailId, markAsSpam) ?: return@launch
            val beforePct = (outcome.probBefore * 100).toInt()
            val afterPct = (outcome.probAfter * 100).toInt()
            val labelText = if (markAsSpam) "SPAM" else "SAFE"
            val accText = String.format(Locale.US, "%.1f%%", outcome.newAccuracy * 100f)
            _snackbarEvents.tryEmit(
                "Model v${outcome.modelVersion} learned $labelText • Spam score $beforePct% → $afterPct% • Acc $accText"
            )
            refreshSelectedClassification()
            refreshLiveScanIfPresent()
        }
    }

    fun deleteEmail(emailId: Long) {
        viewModelScope.launch {
            repository.deleteEmail(emailId)
            if (_uiState.value.selectedEmailId == emailId) {
                closeEmailDetail()
            }
            _snackbarEvents.tryEmit("Removed email from inbox")
        }
    }

    fun updateScanSender(value: String) {
        _uiState.update { it.copy(scanSender = value) }
        refreshLiveScanIfPresent()
    }

    fun updateScanSubject(value: String) {
        _uiState.update { it.copy(scanSubject = value) }
        refreshLiveScanIfPresent()
    }

    fun updateScanBody(value: String) {
        _uiState.update { it.copy(scanBody = value) }
        refreshLiveScanIfPresent()
    }

    fun applyScanPreset(preset: ScanPreset) {
        _uiState.update {
            it.copy(
                scanSender = preset.sender,
                scanSubject = preset.subject,
                scanBody = preset.body
            )
        }
        analyzeCustomEmail()
    }

    fun clearScanner() {
        _uiState.update {
            it.copy(
                scanSender = "",
                scanSubject = "",
                scanBody = "",
                liveScanResult = null
            )
        }
    }

    fun analyzeCustomEmail() {
        val state = _uiState.value
        if (state.scanSender.isBlank() && state.scanSubject.isBlank() && state.scanBody.isBlank()) {
            _snackbarEvents.tryEmit("Enter a sender, subject, or message to analyze")
            return
        }
        viewModelScope.launch {
            val result = repository.classifyLive(
                EmailInput(state.scanSender, state.scanSubject, state.scanBody)
            )
            _uiState.update { it.copy(liveScanResult = result) }
        }
    }

    fun saveScannedEmail(userLabel: Boolean? = null) {
        val state = _uiState.value
        if (state.scanSubject.isBlank() && state.scanBody.isBlank()) {
            _snackbarEvents.tryEmit("Add subject or body before saving")
            return
        }
        viewModelScope.launch {
            val input = EmailInput(
                sender = state.scanSender.ifBlank { "unknown@sender.local" },
                subject = state.scanSubject.ifBlank { "(No subject)" },
                body = state.scanBody
            )
            val id = repository.saveScannedEmail(input, category = "Scanned", userLabel = userLabel)
            val msg = when (userLabel) {
                true -> "Saved & trained model as SPAM"
                false -> "Saved & trained model as SAFE"
                null -> "Saved scan to Inbox"
            }
            _snackbarEvents.tryEmit(msg)
            val saved = _uiState.value.emails.firstOrNull { it.id == id }
            if (saved != null) {
                openEmailDetail(saved)
            }
        }
    }

    fun updateThreshold(threshold: Float) {
        viewModelScope.launch {
            repository.updateThreshold(threshold)
        }
    }

    fun retrainFullModel() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val metrics = repository.retrainFullModel()
            _uiState.update { it.copy(isBusy = false) }
            val acc = String.format(Locale.US, "%.1f%%", metrics.accuracy * 100f)
            _snackbarEvents.tryEmit("Retrained full corpus + feedback • Accuracy $acc")
            refreshSelectedClassification()
        }
    }

    fun resetToBaseline() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, selectedEmailId = null, selectedClassification = null) }
            repository.resetToBaseline()
            _uiState.update { it.copy(isBusy = false) }
            _snackbarEvents.tryEmit("Model reset to baseline corpus (v1)")
        }
    }

    private fun refreshSelectedClassification() {
        val selected = _uiState.value.selectedEmail ?: return
        viewModelScope.launch {
            val result = repository.classifyLive(
                EmailInput(selected.sender, selected.subject, selected.body)
            )
            _uiState.update { state ->
                if (state.selectedEmailId == selected.id) {
                    state.copy(selectedClassification = result)
                } else state
            }
        }
    }

    private fun refreshLiveScanIfPresent() {
        val s = _uiState.value
        if (s.liveScanResult == null && s.scanSubject.isBlank() && s.scanBody.isBlank()) return
        if (s.scanSubject.isBlank() && s.scanBody.isBlank() && s.scanSender.isBlank()) {
            _uiState.update { it.copy(liveScanResult = null) }
            return
        }
        viewModelScope.launch {
            val result = repository.classifyLive(EmailInput(s.scanSender, s.scanSubject, s.scanBody))
            _uiState.update { it.copy(liveScanResult = result) }
        }
    }

    private data class CombinedCore(
        val emails: List<EmailEntity>,
        val meta: ModelMetaEntity?,
        val snapshots: List<ModelSnapshotEntity>,
        val events: List<FeedbackEventEntity>,
        val metrics: EvaluationMetrics?
    )

    val presets: List<ScanPreset> get() = PretrainedCorpus.scanPresets
}

package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.audit.MathAuditChecker
import com.example.data.local.AnchorPrefsState
import com.example.data.model.Bucket
import com.example.data.model.ErrorLogEntity
import com.example.data.model.GroundingStatus
import com.example.data.model.PendingCardDraft
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.ReviewBatch
import com.example.data.model.SourceDocumentEntity
import com.example.data.model.StudyCardEntity
import com.example.data.model.StudySubjects
import com.example.data.repository.StudyRepository
import com.example.data.srs.BridgeSession
import com.example.data.srs.ReviewGrade
import com.example.data.srs.SpacedRepetitionEngine
import com.example.system.AnchorCardWidgetProvider
import com.example.system.AnchorNotificationHelper
import com.example.system.AnchorReminderService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface OcrUiState {
    data object Idle : OcrUiState
    data object Extracting : OcrUiState
    data class Error(val message: String) : OcrUiState
}

data class HomeStats(
    val totalCards: Int = 0,
    val redCount: Int = 0,
    val yellowCount: Int = 0,
    val greenCount: Int = 0,
    val needsReviewCount: Int = 0,
    val mathWarningCount: Int = 0,
    val dueNowCount: Int = 0
)

data class AnchorMainUiState(
    val cards: List<StudyCardEntity> = emptyList(),
    val sources: List<SourceDocumentEntity> = emptyList(),
    val errorLogs: List<ErrorLogEntity> = emptyList(),
    val prefs: AnchorPrefsState = AnchorPrefsState(),
    val stats: HomeStats = HomeStats()
)

class AnchorMathViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    val uiState: StateFlow<AnchorMainUiState> = combine(
        repository.allCards,
        repository.allSources,
        repository.errorLogs,
        repository.preferences.stateFlow
    ) { cards, sources, logs, prefs ->
        val now = System.currentTimeMillis()
        var red = 0
        var yellow = 0
        var green = 0
        var needsReview = 0
        var mathWarn = 0
        var dueNow = 0
        for (card in cards) {
            when (card.parsedBucket) {
                Bucket.RED -> red++
                Bucket.YELLOW -> yellow++
                Bucket.GREEN -> green++
            }
            if (!card.isGroundedVerified) needsReview++
            if (card.hasMathAuditWarning) mathWarn++
            if (card.nextReviewAt <= now) dueNow++
        }
        val stats = HomeStats(
            totalCards = cards.size,
            redCount = red,
            yellowCount = yellow,
            greenCount = green,
            needsReviewCount = needsReview,
            mathWarningCount = mathWarn,
            dueNowCount = dueNow
        )
        AnchorMainUiState(cards, sources, logs, prefs, stats)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnchorMainUiState()
    )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _ocrState = MutableStateFlow<OcrUiState>(OcrUiState.Idle)
    val ocrState: StateFlow<OcrUiState> = _ocrState.asStateFlow()

    private val _pendingReviewBatch = MutableStateFlow<ReviewBatch?>(null)
    val pendingReviewBatch: StateFlow<ReviewBatch?> = _pendingReviewBatch.asStateFlow()

    private val _activeBridgeSession = MutableStateFlow<BridgeSession?>(null)
    val activeBridgeSession: StateFlow<BridgeSession?> = _activeBridgeSession.asStateFlow()

    private val _pillCard = MutableStateFlow<StudyCardEntity?>(null)
    val pillCard: StateFlow<StudyCardEntity?> = _pillCard.asStateFlow()

    private val _pillExpanded = MutableStateFlow(false)
    val pillExpanded: StateFlow<Boolean> = _pillExpanded.asStateFlow()

    private val _citationCard = MutableStateFlow<StudyCardEntity?>(null)
    val citationCard: StateFlow<StudyCardEntity?> = _citationCard.asStateFlow()

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun openCitation(card: StudyCardEntity) {
        _citationCard.value = card
    }

    fun closeCitation() {
        _citationCard.value = null
    }

    fun startBridgeSession(topicFilter: String? = null) {
        val cards = uiState.value.cards
        val session = SpacedRepetitionEngine.buildBridgeSession(cards, topicFilter)
        _activeBridgeSession.value = session
        if (session == null) {
            _statusBanner.value = "Chưa có thẻ nguồn. Hãy nạp tài liệu hoặc chụp ảnh trước."
        }
    }

    fun completeBridgeSession() {
        viewModelScope.launch {
            repository.preferences.incrementCompletedSessions()
            _statusBanner.value = "Đã hoàn tất 1 chu kỳ 3-Cầu!"
        }
    }

    fun gradeCard(context: Context, card: StudyCardEntity, grade: ReviewGrade) {
        viewModelScope.launch {
            val updated = repository.gradeCard(card, grade)
            _statusBanner.value = "Đã xếp '${updated.title}' vào ${updated.parsedBucket.displayLabel} (${updated.parsedBucket.cadenceLabel})."
            AnchorCardWidgetProvider.refreshAllWidgets(context)
        }
    }

    fun importDocumentToReview(uri: Uri, displayName: String) {
        viewModelScope.launch {
            _statusBanner.value = if (displayName.lowercase().endsWith(".pdf")) {
                "Đang đọc PDF '$displayName' (tự chuyển OCR nếu là PDF scan)..."
            } else {
                "Đang đọc tài liệu '$displayName'..."
            }
            val res = repository.extractDocumentToReviewBatch(uri, displayName)
            res.onSuccess { batch ->
                _pendingReviewBatch.value = batch
                _statusBanner.value = batch.warningMessage
            }.onFailure { err ->
                _statusBanner.value = "Lỗi đọc tài liệu: ${err.localizedMessage ?: "Định dạng không hỗ trợ"}"
            }
        }
    }

    fun openSampleDocumentReview() {
        _pendingReviewBatch.value = repository.buildSampleReviewBatch()
    }

    fun toggleDraftSelected(draftId: String) {
        val cur = _pendingReviewBatch.value ?: return
        _pendingReviewBatch.value = cur.copy(
            drafts = cur.drafts.map { if (it.draftId == draftId) it.copy(selected = !it.selected) else it }
        )
    }

    fun updatePendingDraft(updated: PendingCardDraft) {
        val cur = _pendingReviewBatch.value ?: return
        val audit = MathAuditChecker.audit(updated.verbatimFront, updated.verbatimBack)
        val reAudited = updated.copy(
            mathAuditStatus = audit.status,
            mathAuditIssue = audit.issue,
            mathAuditCorrection = audit.correction,
            mathAuditNote = audit.combinedNote
        )
        _pendingReviewBatch.value = cur.copy(
            drafts = cur.drafts.map { if (it.draftId == updated.draftId) reAudited else it }
        )
    }

    fun cancelReviewBatch() {
        _pendingReviewBatch.value = null
    }

    fun commitReviewBatch(context: Context) {
        val batch = _pendingReviewBatch.value ?: return
        viewModelScope.launch {
            val saved = repository.commitReviewBatch(batch)
            _pendingReviewBatch.value = null
            _ocrState.value = OcrUiState.Idle
            _statusBanner.value = "Đã lưu ${saved.size} thẻ nguyên văn vào Rổ Đỏ."
            AnchorCardWidgetProvider.refreshAllWidgets(context)
            refreshPillCardIfNeeded()
        }
    }

    fun importDemoDeck(context: Context) {
        openSampleDocumentReview()
    }

    fun deleteSource(context: Context, sourceId: String) {
        viewModelScope.launch {
            repository.deleteSourceAndCards(sourceId)
            _statusBanner.value = "Đã xóa nguồn và các thẻ liên quan."
            AnchorCardWidgetProvider.refreshAllWidgets(context)
            if (_pillCard.value?.sourceId == sourceId) _pillCard.value = null
        }
    }

    fun deleteCard(context: Context, cardId: String) {
        viewModelScope.launch {
            repository.deleteCard(cardId)
            _citationCard.value = null
            _statusBanner.value = "Đã xóa thẻ."
            AnchorCardWidgetProvider.refreshAllWidgets(context)
        }
    }

    fun saveManualCard(
        context: Context,
        topic: String,
        title: String,
        anchorQuestion: String,
        frontText: String,
        hintText: String,
        backText: String,
        trapNote: String,
        sourceRef: String,
        subject: String = StudySubjects.TOAN_VSAT
    ) {
        viewModelScope.launch {
            val saved = repository.saveManualCard(
                subject = subject,
                topic = topic,
                title = title.trim().ifBlank { "Thẻ tự nhập" },
                anchorQuestion = anchorQuestion.trim(),
                frontText = frontText.trim(),
                hintText = hintText.trim(),
                backText = backText.trim(),
                trapNote = trapNote.trim(),
                sourceRefLabel = sourceRef.trim().ifBlank { "Ghi chú tay" }
            )
            _statusBanner.value = "Đã lưu '${saved.title}' vào ${saved.parsedBucket.displayLabel}."
            AnchorCardWidgetProvider.refreshAllWidgets(context)
            refreshPillCardIfNeeded()
        }
    }

    fun updateCardFromReview(
        context: Context,
        card: StudyCardEntity,
        topic: String,
        title: String,
        anchorQuestion: String,
        frontText: String,
        hintText: String,
        backText: String,
        trapNote: String
    ) {
        viewModelScope.launch {
            val verified = frontText.isNotBlank() && backText.isNotBlank()
            val audit = MathAuditChecker.audit(frontText.trim(), backText.trim())
            val payload = if (verified) {
                card.questionPayload?.toJson() ?: QuestionPayload.TrueFalse(
                    statement = "Theo nguồn gốc (${title.take(50)}): ${backText.lineSequence().firstOrNull().orEmpty().take(150)}",
                    isTrue = true,
                    explanationFromSource = backText,
                    trapTag = if (audit.status.name != "VALID") "Cảnh báo toán học" else "Đã kiểm tra nguồn"
                ).toJson()
            } else {
                card.questionPayloadJson
            }
            val updated = card.copy(
                topic = topic,
                title = title.trim().ifBlank { card.title },
                anchorQuestion = anchorQuestion.trim().ifBlank { card.anchorQuestion },
                frontText = frontText.trim(),
                hintText = hintText.trim(),
                backText = backText.trim(),
                trapNote = trapNote.trim(),
                verbatimFront = frontText.trim(),
                verbatimBack = backText.trim(),
                mathAuditStatus = audit.status.name,
                mathAuditIssue = audit.issue,
                mathAuditCorrection = audit.correction,
                mathAuditNote = audit.combinedNote,
                isGroundedVerified = verified,
                groundingStatus = if (verified) GroundingStatus.VERIFIED.name else GroundingStatus.NEEDS_SOURCE_REVIEW.name,
                missingDataNote = if (verified) "" else "Thiếu mặt trước hoặc mặt sau gốc.",
                questionType = if (card.questionPayload != null) card.questionType else QuestionType.TRUE_FALSE.name,
                questionPayloadJson = payload
            )
            repository.updateCard(updated)
            _citationCard.value = updated
            _statusBanner.value = if (verified) "Đã cập nhật & kiểm tra toán học." else "Đã lưu (vẫn thiếu dữ liệu nguồn)."
            AnchorCardWidgetProvider.refreshAllWidgets(context)
        }
    }

    fun addErrorLog(card: StudyCardEntity, forgotWhat: String, whyForgot: String, signalCue: String) {
        viewModelScope.launch {
            if (forgotWhat.isBlank()) return@launch
            repository.addErrorLog(card, forgotWhat, whyForgot, signalCue)
            _statusBanner.value = "Đã ghi nhật ký lỗi gắn thẻ '${card.title}'."
        }
    }

    fun deleteErrorLog(id: Long) {
        viewModelScope.launch {
            repository.deleteErrorLog(id)
        }
    }

    fun resetOcrState() {
        _ocrState.value = OcrUiState.Idle
    }

    fun runOcrExtraction(
        context: Context,
        sourceBitmap: Bitmap,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
        sourceLabel: String
    ) {
        viewModelScope.launch {
            _ocrState.value = OcrUiState.Extracting
            try {
                val cropped = repository.ocrExtractor.cropBitmapNormalized(
                    sourceBitmap, cropLeft, cropTop, cropRight, cropBottom
                )
                val savedPath = repository.saveCropBitmap(cropped)
                val res = repository.ocrExtractor.extractAtomicCardsFromBitmap(cropped, savedPath, sourceLabel)
                res.onSuccess { batch ->
                    _ocrState.value = OcrUiState.Idle
                    _pendingReviewBatch.value = batch
                }.onFailure { err ->
                    _ocrState.value = OcrUiState.Error(
                        err.localizedMessage ?: "Không thể tách thẻ từ ảnh."
                    )
                }
            } catch (e: Exception) {
                _ocrState.value = OcrUiState.Error(
                    e.localizedMessage ?: "Lỗi xử lý vùng ảnh cắt."
                )
            }
        }
    }

    suspend fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? =
        repository.ocrExtractor.decodeUriToBitmap(context, uri)

    fun triggerFloatingPill(card: StudyCardEntity? = null, expanded: Boolean = true) {
        val candidate = card ?: uiState.value.cards.firstOrNull { it.questionPayload != null }
            ?: uiState.value.cards.firstOrNull()
        if (candidate == null) {
            _statusBanner.value = "Chưa có thẻ nguồn để đẩy câu hỏi dạng Pill."
            return
        }
        _pillCard.value = candidate
        _pillExpanded.value = expanded
    }

    fun togglePillExpanded() {
        _pillExpanded.value = !_pillExpanded.value
    }

    fun dismissPill() {
        val dismissedId = _pillCard.value?.cardId.orEmpty()
        _pillCard.value = null
        _pillExpanded.value = false
        if (dismissedId.isNotBlank()) {
            viewModelScope.launch { repository.preferences.setLastPillDismissed(dismissedId) }
        }
    }

    fun nextPillCard() {
        val pool = uiState.value.cards.filter { it.questionPayload != null }.ifEmpty { uiState.value.cards }
        if (pool.isEmpty()) return
        val curIdx = pool.indexOfFirst { it.cardId == _pillCard.value?.cardId }
        val next = pool[(curIdx + 1).mod(pool.size)]
        _pillCard.value = next
        _pillExpanded.value = true
    }

    private fun refreshPillCardIfNeeded() {
        if (uiState.value.prefs.floatingPillEnabled && _pillCard.value == null) {
            val pool = uiState.value.cards
            if (pool.isNotEmpty()) {
                _pillCard.value = pool.first()
                _pillExpanded.value = false
            }
        }
    }

    fun toggleLockScreenCard(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setLockScreenCardEnabled(enabled)
            if (enabled) {
                if (!AnchorNotificationHelper.hasNotificationPermission(context)) {
                    _statusBanner.value = "Vui lòng cấp quyền thông báo để hiển thị thẻ màn hình khóa."
                    return@launch
                }
                AnchorReminderService.start(context)
                _statusBanner.value = "Đã bật thẻ mỏ neo gọn trên màn hình khóa (giữ nguyên hình nền)."
            } else {
                AnchorReminderService.stop(context)
                _statusBanner.value = "Đã tắt thẻ nhắc màn hình khóa."
            }
        }
    }

    fun toggleFloatingPillEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setFloatingPillEnabled(enabled)
            if (enabled) {
                triggerFloatingPill(expanded = false)
            } else {
                _pillCard.value = null
                _pillExpanded.value = false
            }
        }
    }

    fun postTestUnlockNotification(context: Context) {
        val card = uiState.value.cards.firstOrNull()
        if (card == null) {
            _statusBanner.value = "Hãy nạp ít nhất 1 thẻ nguồn trước khi thử thông báo mở khóa."
            return
        }
        if (!AnchorNotificationHelper.hasNotificationPermission(context)) {
            _statusBanner.value = "Cần cấp quyền Thông báo (POST_NOTIFICATIONS) để thử."
            return
        }
        AnchorNotificationHelper.postUnlockDrillNotification(context, card)
        _statusBanner.value = "Đã đẩy 1 thông báo câu hỏi mẫu từ nguồn '${card.effectiveSourceFileName}'."
    }

    class Factory(private val repository: StudyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnchorMathViewModel(repository) as T
        }
    }
}

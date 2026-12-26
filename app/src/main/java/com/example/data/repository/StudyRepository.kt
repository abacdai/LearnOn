package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.ai.OcrVisionExtractor
import com.example.data.audit.MathAuditChecker
import com.example.data.local.AnchorMathDao
import com.example.data.local.UserPreferences
import com.example.data.model.Bucket
import com.example.data.model.ErrorLogEntity
import com.example.data.model.GroundingStatus
import com.example.data.model.PendingCardDraft
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.ReviewBatch
import com.example.data.model.SourceDocumentEntity
import com.example.data.model.SourceType
import com.example.data.model.StudyCardEntity
import com.example.data.model.StudySubjects
import com.example.data.model.encodeStringList
import com.example.data.parser.DocumentExtractor
import com.example.data.parser.ParseImportResult
import com.example.data.parser.VsatJsonParser
import com.example.data.srs.ReviewGrade
import com.example.data.srs.SpacedRepetitionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class StudyRepository(
    private val context: Context,
    private val dao: AnchorMathDao,
    val preferences: UserPreferences,
    val ocrExtractor: OcrVisionExtractor = OcrVisionExtractor()
) {
    val allCards: Flow<List<StudyCardEntity>> = dao.observeAllCards()
    val allSources: Flow<List<SourceDocumentEntity>> = dao.observeAllSources()
    val errorLogs: Flow<List<ErrorLogEntity>> = dao.observeErrorLogs()

    suspend fun getAllCardsOnce(): List<StudyCardEntity> = dao.getAllCardsOnce()

    suspend fun getCardById(cardId: String): StudyCardEntity? = dao.getCardById(cardId)

    suspend fun extractDocumentToReviewBatch(uri: Uri, displayName: String): Result<ReviewBatch> =
        withContext(Dispatchers.IO) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IllegalArgumentException("Không đọc được file đã chọn."))
                val lower = displayName.lowercase()
                when {
                    lower.endsWith(".docx") -> {
                        Result.success(DocumentExtractor.extractDocxToReviewBatch(bytes, displayName))
                    }
                    lower.endsWith(".pdf") -> {
                        DocumentExtractor.initPdfBox(context)
                        val textBatch = DocumentExtractor.extractPdfToReviewBatch(bytes, displayName)
                        if (textBatch.needsOcrFallback) {
                            DocumentExtractor.extractScannedPdfWithOcr(
                                context = context,
                                bytes = bytes,
                                fileName = displayName,
                                ocrExtractor = ocrExtractor
                            )
                        } else {
                            Result.success(textBatch)
                        }
                    }
                    else -> {
                        Result.success(DocumentExtractor.splitVerbatimTextToBatch(String(bytes, Charsets.UTF_8), displayName))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun buildSampleReviewBatch(): ReviewBatch =
        DocumentExtractor.splitVerbatimTextToBatch(
            rawText = DocumentExtractor.SAMPLE_NOTES_TEXT,
            fileName = "tai_lieu_mau_toan_vsat.txt",
            sourceType = SourceType.FILE_IMPORT,
            subjectOverride = StudySubjects.TOAN_VSAT
        )

    suspend fun commitReviewBatch(batch: ReviewBatch): List<StudyCardEntity> {
        val approved = batch.drafts.filter { it.selected }
        if (approved.isEmpty()) return emptyList()

        val now = System.currentTimeMillis()
        val sourceId = batch.batchId
        val source = SourceDocumentEntity(
            sourceId = sourceId,
            sourceType = batch.sourceType.name,
            title = batch.sourceFileName.substringBeforeLast("."),
            fileNameOrRef = batch.sourceFileName,
            rawContent = batch.rawContent.take(40_000),
            importedAt = now,
            cardCount = approved.size
        )

        val entities = approved.mapIndexed { idx, draft ->
            draftToEntity(draft, sourceId, idx, now)
        }
        dao.insertSource(source)
        dao.insertCards(entities)
        return entities
    }

    private fun draftToEntity(
        draft: PendingCardDraft,
        sourceId: String,
        index: Int,
        now: Long
    ): StudyCardEntity {
        val rawCombined = buildString {
            if (draft.verbatimFront.isNotBlank()) appendLine(draft.verbatimFront)
            if (draft.verbatimBack.isNotBlank()) appendLine(draft.verbatimBack)
        }.trim()

        val payload = draft.questionPayload ?: if (draft.verbatimFront.isNotBlank() && draft.verbatimBack.isNotBlank()) {
            QuestionPayload.TrueFalse(
                statement = "Theo tài liệu gốc (${draft.title.take(54)}): ${draft.verbatimBack.lineSequence().firstOrNull().orEmpty().take(150)}",
                isTrue = true,
                explanationFromSource = draft.verbatimBack,
                trapTag = if (draft.hasMathAuditWarning) "Cảnh báo toán học" else "Trích nguyên văn"
            )
        } else null

        val verified = draft.groundingStatus == GroundingStatus.VERIFIED &&
            draft.verbatimFront.isNotBlank() &&
            payload != null

        return StudyCardEntity(
            cardId = "${sourceId}_c$index",
            sourceId = sourceId,
            sourceType = draft.sourceType.name,
            sourceRef = draft.sourceRef,
            cardKind = draft.cardKind.name,
            topic = draft.topicGroup,
            title = draft.title.ifBlank { draft.verbatimFront.take(56).ifBlank { "Thẻ #${index + 1}" } },
            anchorQuestion = draft.anchorQuestion.ifBlank { "Tự suy lại trong 30 giây: ${draft.verbatimFront.take(80)}" },
            frontText = draft.verbatimFront,
            hintText = draft.hintText,
            backText = draft.verbatimBack,
            trapNote = draft.mathAuditIssue.ifBlank { draft.trapNote },
            rawExtractedText = rawCombined,
            isGroundedVerified = verified,
            groundingStatus = if (verified) GroundingStatus.VERIFIED.name else GroundingStatus.NEEDS_SOURCE_REVIEW.name,
            missingDataNote = draft.missingDataNote,
            attachedImagesJson = if (draft.sourceCropImageUri.isNotBlank()) {
                encodeStringList(listOf(draft.sourceCropImageUri))
            } else "[]",
            bucket = Bucket.RED.name,
            nextReviewAt = now,
            createdAt = now + index,
            questionType = draft.questionType.name,
            questionPayloadJson = payload?.toJson().orEmpty(),
            subject = draft.subject,
            sourceFileName = draft.sourceFileName,
            sourceCropImageUri = draft.sourceCropImageUri,
            verbatimFront = draft.verbatimFront,
            verbatimBack = draft.verbatimBack,
            mathAuditStatus = draft.mathAuditStatus.name,
            mathAuditIssue = draft.mathAuditIssue,
            mathAuditCorrection = draft.mathAuditCorrection,
            mathAuditNote = draft.mathAuditNote
        )
    }

    suspend fun importDemoVsatDeck(): Result<ParseImportResult> {
        val result = VsatJsonParser.parseVsatJson(VsatJsonParser.DEMO_VSAT_JSON, "sample_vsat_notes.json")
        result.onSuccess { parsed ->
            dao.insertSource(parsed.source)
            if (parsed.cards.isNotEmpty()) dao.insertCards(parsed.cards)
        }
        return result
    }

    suspend fun saveManualCard(
        subject: String,
        topic: String,
        title: String,
        anchorQuestion: String,
        frontText: String,
        hintText: String,
        backText: String,
        trapNote: String,
        sourceRefLabel: String
    ): StudyCardEntity {
        val now = System.currentTimeMillis()
        val sourceId = "man_${UUID.randomUUID().toString().take(8)}"
        val audit = MathAuditChecker.audit(frontText, backText)
        val verified = frontText.isNotBlank() && backText.isNotBlank()
        val payload = if (verified) {
            QuestionPayload.TrueFalse(
                statement = "Theo ghi chú gốc (${title.take(50)}): ${backText.lineSequence().firstOrNull().orEmpty().take(150)}",
                isTrue = true,
                explanationFromSource = backText,
                trapTag = if (audit.status.name != "VALID") "Cảnh báo toán học" else "Tự nhập nguồn"
            )
        } else null
        val source = SourceDocumentEntity(
            sourceId = sourceId,
            sourceType = SourceType.FILE_IMPORT.name,
            title = title,
            fileNameOrRef = sourceRefLabel,
            rawContent = "$frontText\n$hintText\n$backText\n$trapNote".trim(),
            importedAt = now,
            cardCount = 1
        )
        val card = StudyCardEntity(
            cardId = "${sourceId}_c0",
            sourceId = sourceId,
            sourceType = SourceType.FILE_IMPORT.name,
            sourceRef = sourceRefLabel,
            topic = topic,
            title = title,
            anchorQuestion = anchorQuestion.ifBlank { "Tự suy lại trong 30 giây: $frontText" },
            frontText = frontText,
            hintText = hintText,
            backText = backText,
            trapNote = audit.issue.ifBlank { trapNote },
            rawExtractedText = source.rawContent,
            isGroundedVerified = verified,
            groundingStatus = if (verified) GroundingStatus.VERIFIED.name else GroundingStatus.NEEDS_SOURCE_REVIEW.name,
            missingDataNote = if (!verified) "Thiếu mặt trước hoặc mặt sau." else "",
            bucket = Bucket.RED.name,
            nextReviewAt = now,
            createdAt = now,
            questionType = QuestionType.TRUE_FALSE.name,
            questionPayloadJson = payload?.toJson().orEmpty(),
            subject = subject,
            sourceFileName = sourceRefLabel,
            verbatimFront = frontText,
            verbatimBack = backText,
            mathAuditStatus = audit.status.name,
            mathAuditIssue = audit.issue,
            mathAuditCorrection = audit.correction,
            mathAuditNote = audit.combinedNote
        )
        dao.insertSource(source)
        dao.insertCard(card)
        return card
    }

    suspend fun updateCard(card: StudyCardEntity) = dao.updateCard(card)

    suspend fun gradeCard(card: StudyCardEntity, grade: ReviewGrade): StudyCardEntity {
        val updated = SpacedRepetitionEngine.nextSchedule(card, grade)
        dao.updateCard(updated)
        return updated
    }

    suspend fun deleteSourceAndCards(sourceId: String) {
        dao.deleteCardsBySource(sourceId)
        dao.deleteSourceById(sourceId)
    }

    suspend fun deleteCard(cardId: String) = dao.deleteCardById(cardId)

    suspend fun addErrorLog(
        card: StudyCardEntity,
        forgotWhat: String,
        whyForgot: String,
        signalCue: String
    ) {
        dao.insertErrorLog(
            ErrorLogEntity(
                cardId = card.cardId,
                cardTitle = card.title,
                sourceRef = card.sourceRef,
                forgotWhat = forgotWhat.trim(),
                whyForgot = whyForgot.trim(),
                signalCue = signalCue.trim()
            )
        )
    }

    suspend fun deleteErrorLog(id: Long) = dao.deleteErrorLogById(id)

    suspend fun saveCropBitmap(bitmap: Bitmap): String =
        ocrExtractor.saveCropImageToInternal(context, bitmap)
}

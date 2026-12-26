package com.example.data.parser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import android.util.Xml
import com.example.data.ai.OcrVisionExtractor
import com.example.data.audit.MathAuditChecker
import com.example.data.model.CardKind
import com.example.data.model.GroundingStatus
import com.example.data.model.MathTopics
import com.example.data.model.PendingCardDraft
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.ReviewBatch
import com.example.data.model.SourceType
import com.example.data.model.StudySubjects
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream

private const val TAG = "DocumentExtractor"
private const val MIN_READABLE_PDF_CHARS = 12
private const val MAX_OCR_PDF_PAGES = 10
private const val PDF_RENDER_TARGET_WIDTH = 1440

private val SECTION_SPLIT_REGEX = Regex("(?m)^(?:---|===|#{1,3}\\s|\\d+\\.\\s+(?=[A-ZÀ-Ỹ])|Bài\\s+\\d+[:.)]|Câu\\s+\\d+[:.)]|Định nghĩa\\b|Định lý\\b|Công thức\\b)")
private val EXERCISE_MARKER_REGEX = Regex("^(?:bài\\s+\\d+|câu\\s+\\d+|tính\\b|tìm\\b|giải\\b|chứng minh\\b)", RegexOption.IGNORE_CASE)

object DocumentExtractor {

    @Volatile
    private var pdfBoxInitialized: Boolean = false

    fun initPdfBox(context: Context) {
        if (pdfBoxInitialized) return
        synchronized(this) {
            if (!pdfBoxInitialized) {
                runCatching {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    pdfBoxInitialized = true
                }.onFailure { e ->
                    Log.w(TAG, "PDFBoxResourceLoader.init failed", e)
                }
            }
        }
    }

    fun extractDocxToReviewBatch(bytes: ByteArray, fileName: String): ReviewBatch {
        val extractedText = runCatching { readDocxParagraphs(bytes) }.getOrDefault("")
        if (extractedText.isBlank()) {
            return makeUnreadableBatch(
                fileName = fileName,
                notice = "Không trích xuất được chữ từ file DOCX này (có thể file chỉ chứa ảnh công thức). Hãy chụp từng trang bằng CameraX OCR để tách thẻ nguyên văn."
            )
        }
        return splitVerbatimTextToBatch(extractedText, fileName, SourceType.FILE_IMPORT)
    }

    fun extractPdfToReviewBatch(bytes: ByteArray, fileName: String): ReviewBatch {
        val extractedText = runCatching {
            PDDocument.load(ByteArrayInputStream(bytes)).use { doc ->
                if (doc.isEncrypted) {
                    return makeUnreadableBatch(
                        fileName = fileName,
                        notice = "File PDF đang đặt mật khẩu bảo vệ. Vui lòng gỡ mật khẩu trước khi nhập.",
                        needsOcrFallback = false
                    )
                }
                PDFTextStripper().apply {
                    sortByPosition = true
                }.getText(doc).orEmpty().trim()
            }
        }.onFailure { e ->
            Log.w(TAG, "PdfBox text extraction failed for '$fileName'; will try OCR fallback if available", e)
        }.getOrDefault("")

        val readableChars = extractedText.count { it.isLetterOrDigit() }
        return if (readableChars >= MIN_READABLE_PDF_CHARS) {
            splitVerbatimTextToBatch(extractedText, fileName, SourceType.FILE_IMPORT)
        } else {
            makeUnreadableBatch(
                fileName = fileName,
                notice = "PDF không có lớp văn bản (dạng ảnh scan) — đang chuyển sang OCR từng trang bằng Gemini Vision.",
                needsOcrFallback = true
            )
        }
    }

    suspend fun extractScannedPdfWithOcr(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        ocrExtractor: OcrVisionExtractor
    ): Result<ReviewBatch> = withContext(Dispatchers.IO) {
        val tempFile = File.createTempFile("anchor_scan_", ".pdf", context.cacheDir)
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            tempFile.writeBytes(bytes)
            pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val totalPages = renderer.pageCount
            if (totalPages <= 0) {
                return@withContext Result.failure(IllegalArgumentException("File PDF không có trang nào."))
            }

            val pagesToProcess = minOf(totalPages, MAX_OCR_PDF_PAGES)
            val batchId = "pdfocr_${UUID.randomUUID().toString().take(8)}"
            val mergedDrafts = mutableListOf<PendingCardDraft>()
            val rawParts = mutableListOf<String>()
            val pageErrors = mutableListOf<String>()
            var lastError: Throwable? = null

            for (pageIndex in 0 until pagesToProcess) {
                var pageBitmap: Bitmap? = null
                try {
                    pageBitmap = renderer.openPage(pageIndex).use { page ->
                        val scale = PDF_RENDER_TARGET_WIDTH.toFloat() / page.width.coerceAtLeast(1)
                        val width = (page.width * scale).toInt().coerceIn(600, 2000)
                        val height = (page.height * scale).toInt().coerceIn(600, 2800)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }

                    val savedPath = ocrExtractor.saveCropImageToInternal(context, pageBitmap)
                    val pageLabel = "$fileName • trang ${pageIndex + 1}"
                    val ocrResult = ocrExtractor.extractAtomicCardsFromBitmap(
                        bitmap = pageBitmap,
                        savedImagePath = savedPath,
                        sourceFileName = fileName
                    )

                    ocrResult.onSuccess { pageBatch ->
                        if (pageBatch.rawContent.isNotBlank()) {
                            rawParts += "--- Trang ${pageIndex + 1} ---\n${pageBatch.rawContent}"
                        }
                        pageBatch.drafts.forEach { draft ->
                            val newIdx = mergedDrafts.size
                            mergedDrafts += draft.copy(
                                draftId = "${batchId}_$newIdx",
                                sourceType = SourceType.FILE_IMPORT,
                                sourceFileName = fileName,
                                sourceRef = "$pageLabel • thẻ #${newIdx + 1}",
                                sourceCropImageUri = savedPath
                            )
                        }
                    }.onFailure { err ->
                        lastError = err
                        pageErrors += "Trang ${pageIndex + 1}: ${err.localizedMessage ?: "lỗi OCR"}"
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    pageErrors += "Trang ${pageIndex + 1}: ${e.localizedMessage ?: "không đọc được"}"
                } finally {
                    pageBitmap?.recycle()
                }
            }

            if (mergedDrafts.isEmpty()) {
                val rootCause = lastError?.localizedMessage
                    ?: "Không tách được nội dung từ các trang PDF scan."
                return@withContext Result.failure(Exception(rootCause))
            }

            val auditCount = mergedDrafts.count { it.hasMathAuditWarning }
            val warning = buildList {
                if (totalPages > MAX_OCR_PDF_PAGES) {
                    add("Đã OCR $pagesToProcess/$totalPages trang đầu (giới hạn an toàn)")
                }
                if (auditCount > 0) {
                    add("$auditCount thẻ có cảnh báo toán học cần duyệt")
                }
                if (pageErrors.isNotEmpty()) {
                    add("Lỗi ở ${pageErrors.size} trang (${pageErrors.first()})")
                }
            }.joinToString(" • ").ifBlank { null }

            Result.success(
                ReviewBatch(
                    batchId = batchId,
                    sourceType = SourceType.FILE_IMPORT,
                    sourceFileName = fileName,
                    rawContent = rawParts.joinToString("\n\n").take(40_000),
                    drafts = mergedDrafts,
                    warningMessage = warning,
                    needsOcrFallback = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "PdfRenderer OCR fallback failed for '$fileName'", e)
            Result.failure(
                Exception("Không thể mở PDF scan để OCR: ${e.localizedMessage ?: e.javaClass.simpleName}")
            )
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            runCatching { tempFile.delete() }
        }
    }

    fun splitVerbatimTextToBatch(
        rawText: String,
        fileName: String,
        sourceType: SourceType = SourceType.FILE_IMPORT,
        subjectOverride: String? = null
    ): ReviewBatch {
        val batchId = "doc_${UUID.randomUUID().toString().take(8)}"
        val normalized = rawText.replace("\r\n", "\n").trim()

        val rawBlocks = splitIntoAtomicUnits(normalized)
        val drafts = rawBlocks.mapIndexed { idx, block ->
            buildAtomicDraft(
                draftId = "${batchId}_d$idx",
                index = idx,
                verbatimBlock = block,
                fileName = fileName,
                sourceType = sourceType,
                subjectOverride = subjectOverride
            )
        }

        val auditCount = drafts.count { it.hasMathAuditWarning }
        val needsSource = drafts.count { it.groundingStatus == GroundingStatus.NEEDS_SOURCE_REVIEW }
        val warning = buildList {
            if (auditCount > 0) add("$auditCount thẻ có cảnh báo toán học cần duyệt")
            if (needsSource > 0) add("$needsSource thẻ thiếu phần giải/mặt sau")
        }.joinToString(" • ").ifBlank { null }

        return ReviewBatch(
            batchId = batchId,
            sourceType = sourceType,
            sourceFileName = fileName,
            rawContent = normalized.take(40_000),
            drafts = drafts,
            warningMessage = warning
        )
    }

    internal fun splitIntoAtomicUnits(text: String): List<String> {
        val byMarkers = text.split(SECTION_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.length >= 10 }

        val stage1 = if (byMarkers.size >= 2) {
            byMarkers
        } else {
            text.split(Regex("\n{2,}"))
                .map { it.trim() }
                .filter { it.length >= 10 }
        }

        // Prevent cramming very large multi-unit chunks into 1 card
        val atomic = mutableListOf<String>()
        for (chunk in stage1) {
            if (chunk.length <= 360 || chunk.lines().size <= 5) {
                atomic += chunk
            } else {
                val subLines = chunk.lines().map { it.trim() }.filter { it.isNotBlank() }
                var bucket = StringBuilder()
                for (line in subLines) {
                    val startsNewItem = line.startsWith("- ") || line.startsWith("• ") ||
                        line.matches(Regex("^\\d+[.)]\\s+.*"))
                    if (startsNewItem && bucket.length >= 60) {
                        atomic += bucket.toString().trim()
                        bucket = StringBuilder()
                    }
                    if (bucket.isNotEmpty()) bucket.append('\n')
                    bucket.append(line)
                }
                if (bucket.isNotBlank()) atomic += bucket.toString().trim()
            }
        }
        return atomic.ifEmpty { if (text.isNotBlank()) listOf(text) else emptyList() }
    }

    private fun buildAtomicDraft(
        draftId: String,
        index: Int,
        verbatimBlock: String,
        fileName: String,
        sourceType: SourceType,
        subjectOverride: String?
    ): PendingCardDraft {
        val lines = verbatimBlock.lines().map { it.trim() }.filter { it.isNotBlank() }
        val (verbatimFront, verbatimBack) = when {
            lines.size >= 2 -> lines.first() to lines.drop(1).joinToString("\n")
            verbatimBlock.contains(":") -> {
                val left = verbatimBlock.substringBefore(":").trim()
                val right = verbatimBlock.substringAfter(":").trim()
                if (left.isNotBlank() && right.isNotBlank()) left to right else verbatimBlock to ""
            }
            else -> verbatimBlock to ""
        }

        val hasBack = verbatimBack.isNotBlank()
        val subject = subjectOverride?.takeIf { it.isNotBlank() } ?: StudySubjects.inferFromText(verbatimBlock)
        val topicGroup = if (subject == StudySubjects.TOAN_VSAT) MathTopics.inferFromText(verbatimBlock) else subject
        val cardKind = if (EXERCISE_MARKER_REGEX.containsMatchIn(verbatimFront)) CardKind.EXERCISE else CardKind.THEORY
        val audit = MathAuditChecker.audit(verbatimFront, verbatimBack)
        val title = verbatimFront.take(58).ifBlank { "Đơn vị #${index + 1}" }
        val anchorQuestion = when {
            verbatimFront.contains("?") -> verbatimFront
            cardKind == CardKind.EXERCISE -> "Trong 30 giây, xác định hướng giải & điều kiện cho: $title"
            else -> "Trong 30 giây, tự nhớ & viết lại nguyên văn: $title"
        }

        val (qType, payload) = buildVerbatimQuestion(index, verbatimFront, verbatimBack, audit.correction)
        val status = if (hasBack && payload != null) GroundingStatus.VERIFIED else GroundingStatus.NEEDS_SOURCE_REVIEW
        val missingNote = if (!hasBack) "Tài liệu chỉ chứa vế đầu/câu hỏi — người dùng có thể tự bổ sung mặt sau." else ""

        return PendingCardDraft(
            draftId = draftId,
            selected = true,
            subject = subject,
            topicGroup = topicGroup,
            cardKind = cardKind,
            title = title,
            anchorQuestion = anchorQuestion,
            verbatimFront = verbatimFront,
            verbatimBack = verbatimBack,
            trapNote = audit.issue,
            sourceType = sourceType,
            sourceFileName = fileName,
            sourceRef = "$fileName • mục #${index + 1}",
            groundingStatus = status,
            missingDataNote = missingNote,
            mathAuditStatus = audit.status,
            mathAuditIssue = audit.issue,
            mathAuditCorrection = audit.correction,
            mathAuditNote = audit.combinedNote,
            questionType = qType,
            questionPayload = payload
        )
    }

    private fun buildVerbatimQuestion(
        index: Int,
        front: String,
        back: String,
        auditHint: String
    ): Pair<QuestionType, QuestionPayload?> {
        if (front.isBlank() || back.isBlank()) return QuestionType.TRUE_FALSE to null
        val backLines = back.lines()
            .map { it.trim().removePrefix("-").removePrefix("•").trim() }
            .filter { it.length >= 4 }

        return when {
            backLines.size >= 3 && index % 3 == 1 -> {
                val options = backLines.take(4)
                QuestionType.MULTI_SELECT to QuestionPayload.MultiSelect(
                    prompt = "Chọn TẤT CẢ khẳng định/điều kiện có trong thẻ gốc: ${front.take(90)}",
                    options = options,
                    correctIndices = options.indices.toList(),
                    explanationFromSource = back
                )
            }
            index % 3 == 2 || back.contains("=") -> {
                val rhs = extractRhsAnswer(back)
                if (rhs.isNotBlank()) {
                    QuestionType.FILL_BLANK to QuestionPayload.FillBlank(
                        prompt = "Tự điền lại biểu thức/nội dung nguyên văn cho: ${front.take(100)}",
                        expectedAnswers = listOf(rhs),
                        hintFromSource = auditHint,
                        formatLabel = "Nhập công thức / giá trị"
                    )
                } else {
                    makeTrueFalse(front, back)
                }
            }
            else -> makeTrueFalse(front, back)
        }
    }

    private fun makeTrueFalse(front: String, back: String): Pair<QuestionType, QuestionPayload> {
        val core = back.lineSequence().firstOrNull().orEmpty().take(180)
        return QuestionType.TRUE_FALSE to QuestionPayload.TrueFalse(
            statement = "Theo tài liệu gốc (${front.take(64)}): $core",
            isTrue = true,
            explanationFromSource = back,
            trapTag = "Kiểm tra nguyên văn"
        )
    }

    private fun extractRhsAnswer(back: String): String {
        val eqLine = back.lines()
            .map { it.trim().removePrefix("-").trim() }
            .firstOrNull { it.contains("=") && it.length in 3..80 }
        return if (eqLine != null) {
            eqLine.substringAfter("=").trim().trimEnd('.', ';', ',')
        } else {
            back.lineSequence().firstOrNull()?.take(48)?.trim().orEmpty()
        }
    }

    private fun readDocxParagraphs(bytes: ByteArray): String {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xmlBytes = zis.readBytes()
                    return parseWordDocumentXml(xmlBytes)
                }
                entry = zis.nextEntry
            }
        }
        return ""
    }

    internal fun parseWordDocumentXml(xmlBytes: ByteArray): String {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        val output = StringBuilder()
        val paragraph = StringBuilder()
        var inText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "t", "w:t" -> inText = true
                    "tab", "w:tab" -> paragraph.append('\t')
                    "br", "w:br" -> paragraph.append('\n')
                }
                XmlPullParser.TEXT -> if (inText) paragraph.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t", "w:t" -> inText = false
                    "p", "w:p" -> {
                        val line = paragraph.toString().trim()
                        if (line.isNotBlank()) {
                            if (output.isNotEmpty()) output.append('\n')
                            output.append(line)
                        }
                        paragraph.clear()
                    }
                }
            }
            event = parser.next()
        }
        val tail = paragraph.toString().trim()
        if (tail.isNotBlank()) {
            if (output.isNotEmpty()) output.append('\n')
            output.append(tail)
        }
        return output.toString()
    }

    private fun makeUnreadableBatch(
        fileName: String,
        notice: String,
        needsOcrFallback: Boolean = false
    ): ReviewBatch {
        val batchId = "unr_${UUID.randomUUID().toString().take(8)}"
        val draft = PendingCardDraft(
            draftId = "${batchId}_0",
            selected = true,
            subject = StudySubjects.TOAN_VSAT,
            topicGroup = MathTopics.KHAC,
            cardKind = CardKind.THEORY,
            title = "Cần chụp ảnh OCR: ${fileName.take(36)}",
            anchorQuestion = "Tài liệu chưa đọc trực tiếp được — chụp từng trang qua CameraX OCR?",
            verbatimFront = "File đã nạp: $fileName",
            verbatimBack = "",
            sourceType = SourceType.FILE_IMPORT,
            sourceFileName = fileName,
            sourceRef = "$fileName • cần OCR",
            groundingStatus = GroundingStatus.NEEDS_SOURCE_REVIEW,
            missingDataNote = notice
        )
        return ReviewBatch(
            batchId = batchId,
            sourceType = SourceType.FILE_IMPORT,
            sourceFileName = fileName,
            rawContent = notice,
            drafts = listOf(draft),
            warningMessage = notice,
            needsOcrFallback = needsOcrFallback
        )
    }

    val SAMPLE_NOTES_TEXT: String = """
---
Đơn điệu hàm bậc ba
Điều kiện để hàm số f(x) đồng biến trên khoảng K: f'(x) ≥ 0 với mọi x ∈ K.

---
Rút gọn logarit mũ chẵn
log_a(x^2) = 2log_a(x)

---
Nguyên hàm của 1/x
∫ (1/x) dx = ln(x)

---
Điều kiện tiệm cận ngang và đứng của y = f(x)
- TCN y = y0 nếu lim(x→+∞) f(x) = y0 hoặc lim(x→-∞) f(x) = y0.
- TCĐ x = x0 nếu ít nhất một giới hạn một phía (x0+ hoặc x0-) ra ±∞.
- Nghiệm mẫu bị rút gọn với tử chưa chắc là TCĐ.

---
Tập xác định và chu kỳ hàm số y = tan(x)
- Điều kiện xác định: cos(x) ≠ 0 ⇔ x ≠ π/2 + kπ (k ∈ ℤ).
- Chu kỳ tuần hoàn nhỏ nhất: T = π.
""".trimIndent()
}

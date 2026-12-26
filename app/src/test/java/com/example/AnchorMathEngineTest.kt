package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.OcrVisionExtractor
import com.example.data.audit.MathAuditChecker
import com.example.data.model.Bucket
import com.example.data.model.GroundingStatus
import com.example.data.model.MathAuditStatus
import com.example.data.model.QuestionType
import com.example.data.model.SourceType
import com.example.data.model.StudyCardEntity
import com.example.data.parser.DocumentExtractor
import com.example.data.parser.VsatJsonParser
import com.example.data.srs.ReviewGrade
import com.example.data.srs.SpacedRepetitionEngine
import com.example.ui.components.formatMathDisplay
import com.example.ui.components.normalizeMathInput
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnchorMathEngineTest {

    @Before
    fun setUp() {
        DocumentExtractor.initPdfBox(ApplicationProvider.getApplicationContext<Context>())
    }

    @Test
    fun parseDemoJson_groundsAllFiveCardsWithoutMcq() {
        val result = VsatJsonParser.parseVsatJson(VsatJsonParser.DEMO_VSAT_JSON, "sample.json")
        assertTrue(result.isSuccess)
        val parsed = result.getOrThrow()

        assertEquals(5, parsed.cards.size)
        assertEquals(0, parsed.needsReviewCount)

        val allowedTypes = setOf(QuestionType.TRUE_FALSE, QuestionType.MULTI_SELECT, QuestionType.FILL_BLANK)
        for (card in parsed.cards) {
            assertTrue(card.sourceId.isNotBlank())
            assertTrue(card.sourceRef.startsWith("sample.json"))
            assertEquals(SourceType.JSON_DECK.name, card.sourceType)
            assertTrue(card.isGroundedVerified)
            assertTrue(card.parsedQuestionType in allowedTypes)
            assertNotNull(card.questionPayload)
        }

        val byId = parsed.cards.associateBy { it.cardId }
        assertEquals(Bucket.RED, byId["demo_hs_01"]!!.parsedBucket)
        assertEquals(Bucket.YELLOW, byId["demo_tc_01"]!!.parsedBucket)
        assertEquals(Bucket.RED, byId["demo_log_01"]!!.parsedBucket)
        assertEquals(Bucket.GREEN, byId["demo_lg_01"]!!.parsedBucket)
        assertEquals(Bucket.YELLOW, byId["demo_nh_01"]!!.parsedBucket)
    }

    @Test
    fun parseJsonWithMissingBack_flagsNeedsSourceReview() {
        val incompleteJson = """
            {
              "title": "Incomplete",
              "flashcards": [
                { "id": "inc_1", "front": { "text": "Câu hỏi thiếu đáp án" }, "back": { "text": "" } }
              ]
            }
        """.trimIndent()

        val parsed = VsatJsonParser.parseVsatJson(incompleteJson, "incomplete.json").getOrThrow()
        assertEquals(1, parsed.cards.size)
        assertEquals(1, parsed.needsReviewCount)
        assertFalse(parsed.cards[0].isGroundedVerified)
        assertEquals(GroundingStatus.NEEDS_SOURCE_REVIEW, parsed.cards[0].parsedGroundingStatus)
    }

    @Test
    fun parseBinaryPdf_flagsNeedsSourceReview() {
        val fakeBinaryPdf = byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x00, 0x01, 0x02, 0x03)
        val parsed = VsatJsonParser.parsePdfBytes(fakeBinaryPdf, "scan.pdf")
        assertEquals(1, parsed.cards.size)
        assertEquals(1, parsed.needsReviewCount)
        assertFalse(parsed.cards[0].isGroundedVerified)
        assertEquals(GroundingStatus.NEEDS_SOURCE_REVIEW, parsed.cards[0].parsedGroundingStatus)
    }

    @Test
    fun spacedRepetition_followsThreeBasketIntervals() {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val now = 1_700_000_000_000L
        val baseCard = StudyCardEntity(
            cardId = "c1",
            sourceId = "s1",
            sourceType = SourceType.JSON_DECK.name,
            sourceRef = "s1 • #1",
            topic = "Hàm số",
            title = "Test",
            anchorQuestion = "Test?",
            frontText = "Front",
            hintText = "",
            backText = "Back",
            rawExtractedText = "Front Back",
            isGroundedVerified = true,
            groundingStatus = GroundingStatus.VERIFIED.name,
            bucket = Bucket.RED.name,
            intervalStage = 0,
            nextReviewAt = now,
            createdAt = now
        )

        val redSlow = SpacedRepetitionEngine.nextSchedule(baseCard, ReviewGrade.RECALLED_SLOW, now)
        assertEquals(Bucket.RED, redSlow.parsedBucket)
        assertEquals(now + 3 * dayMs, redSlow.nextReviewAt)

        val redToYellow = SpacedRepetitionEngine.nextSchedule(baseCard, ReviewGrade.DERIVED_CLEAN, now)
        assertEquals(Bucket.YELLOW, redToYellow.parsedBucket)
        assertEquals(now + 5 * dayMs, redToYellow.nextReviewAt)

        val yellowSlow = SpacedRepetitionEngine.nextSchedule(redToYellow, ReviewGrade.RECALLED_SLOW, now)
        assertEquals(Bucket.YELLOW, yellowSlow.parsedBucket)
        assertEquals(now + 7 * dayMs, yellowSlow.nextReviewAt)

        val yellowToGreen = SpacedRepetitionEngine.nextSchedule(yellowSlow, ReviewGrade.DERIVED_CLEAN, now)
        assertEquals(Bucket.GREEN, yellowToGreen.parsedBucket)
        assertEquals(now + 14 * dayMs, yellowToGreen.nextReviewAt)

        val greenClean = SpacedRepetitionEngine.nextSchedule(yellowToGreen, ReviewGrade.DERIVED_CLEAN, now)
        assertEquals(Bucket.GREEN, greenClean.parsedBucket)
        assertEquals(now + 21 * dayMs, greenClean.nextReviewAt)

        val reset = SpacedRepetitionEngine.nextSchedule(greenClean, ReviewGrade.FORGOT_OR_TRAP, now)
        assertEquals(Bucket.RED, reset.parsedBucket)
        assertEquals(0, reset.intervalStage)
        assertEquals(now + 1 * dayMs, reset.nextReviewAt)
    }

    @Test
    fun buildBridgeSession_prioritizesRedAndCapsSizes() {
        val parsed = VsatJsonParser.parseVsatJson(VsatJsonParser.DEMO_VSAT_JSON, "sample.json").getOrThrow()
        val session = SpacedRepetitionEngine.buildBridgeSession(parsed.cards)
        assertNotNull(session)
        assertTrue(session!!.bridge1Cards.size in 3..5)
        assertTrue(session.bridge2QuizCards.size <= 3)
        assertEquals(Bucket.RED, session.bridge1Cards.first().parsedBucket)
    }

    @Test
    fun mathFormattingAndNormalization_convertCoreTokens() {
        val formatted = formatMathDisplay("""$\int \frac{1}{x} dx, \sqrt{x} \le \pi, y' \equiv 0, a \ge b, c \neq 0$""")
        assertTrue(formatted.contains("∫"))
        assertTrue(formatted.contains("(1)/(x)"))
        assertTrue(formatted.contains("√(x)"))
        assertTrue(formatted.contains("≤"))
        assertTrue(formatted.contains("π"))
        assertTrue(formatted.contains("≡"))
        assertTrue(formatted.contains("≥"))
        assertTrue(formatted.contains("≠"))
        assertFalse(formatted.contains("$"))

        assertEquals("2log_a|x|", normalizeMathInput("2 * log_a(|x|)"))
        assertEquals("x^2-1", normalizeMathInput("X² − 1"))
    }

    @Test
    fun mathAuditChecker_detectsErrorsAndMissingConditionsWithoutMutatingInput() {
        val integralError = MathAuditChecker.audit("Nguyên hàm của 1/x", "∫ (1/x) dx = ln(x)")
        assertEquals(MathAuditStatus.ERROR_DETECTED, integralError.status)
        assertTrue(integralError.issue.contains("|x|"))

        val logAbsMissing = MathAuditChecker.audit("Rút gọn logarit mũ chẵn", "log_a(x^2) = 2log_a(x)")
        assertEquals(MathAuditStatus.MISSING_CONDITION, logAbsMissing.status)
        assertTrue(logAbsMissing.correction.contains("|x|"))

        val missingPlusC = MathAuditChecker.audit("Nguyên hàm x", "∫ x dx = x^2/2")
        assertEquals(MathAuditStatus.MISSING_CONDITION, missingPlusC.status)
        assertTrue(missingPlusC.correction.contains("+ C"))

        val monoMissingFinite = MathAuditChecker.audit("Đơn điệu hàm số", "Hàm số đồng biến khi y' ≥ 0 với mọi x ∈ K")
        assertEquals(MathAuditStatus.MISSING_CONDITION, monoMissingFinite.status)
        assertTrue(monoMissingFinite.issue.contains("hữu hạn"))

        val tanWrongPeriod = MathAuditChecker.audit("Hàm lượng giác", "y = tan(x) có chu kỳ 2π")
        assertEquals(MathAuditStatus.ERROR_DETECTED, tanWrongPeriod.status)

        val validCard = MathAuditChecker.audit(
            "Tập xác định và chu kỳ hàm số y = tan(x)",
            "Điều kiện: cos(x) ≠ 0 ⇔ x ≠ π/2 + kπ. Chu kỳ nhỏ nhất T = π."
        )
        assertEquals(MathAuditStatus.VALID, validCard.status)
    }

    @Test
    fun documentExtractor_splitsSampleNotesAtomicallyAndPreservesVerbatim() {
        val batch = DocumentExtractor.splitVerbatimTextToBatch(
            DocumentExtractor.SAMPLE_NOTES_TEXT,
            "notes.txt"
        )
        assertEquals(5, batch.drafts.size)

        val allowedTypes = setOf(QuestionType.TRUE_FALSE, QuestionType.MULTI_SELECT, QuestionType.FILL_BLANK)
        for (draft in batch.drafts) {
            assertTrue(draft.questionType in allowedTypes)
            assertEquals("notes.txt", draft.sourceFileName)
        }

        // Verify verbatim back text is NEVER overwritten by MathAuditChecker
        val logDraft = batch.drafts.first { it.verbatimFront.contains("logarit") }
        assertEquals("log_a(x^2) = 2log_a(x)", logDraft.verbatimBack)
        assertEquals(MathAuditStatus.MISSING_CONDITION, logDraft.mathAuditStatus)

        val intDraft = batch.drafts.first { it.verbatimFront.contains("1/x") }
        assertEquals("∫ (1/x) dx = ln(x)", intDraft.verbatimBack)
        assertEquals(MathAuditStatus.ERROR_DETECTED, intDraft.mathAuditStatus)

        val tanDraft = batch.drafts.first { it.verbatimFront.contains("tan(x)") }
        assertEquals(MathAuditStatus.VALID, tanDraft.mathAuditStatus)
    }

    @Test
    fun documentExtractor_parsesMinimalWordDocumentXml() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>Công thức diện tích</w:t></w:r></w:p>
                <w:p><w:r><w:t>S = a * b</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val extracted = DocumentExtractor.parseWordDocumentXml(xml)
        assertEquals("Công thức diện tích\nS = a * b", extracted)
    }

    @Test
    fun documentExtractor_extractsCompressedFlateDecodePdfText() {
        val pdfBytes = ByteArrayOutputStream().use { out ->
            PDDocument().use { doc ->
                val page = PDPage()
                doc.addPage(page)
                // Default compress = true writes a FlateDecode content stream (matches real PDFs)
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.OVERWRITE, true).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA, 12f)
                    cs.newLineAtOffset(50f, 700f)
                    cs.showText("Derivative Rule")
                    cs.newLineAtOffset(0f, -20f)
                    cs.showText("f(x) = x^2 => f'(x) = 2x")
                    cs.endText()
                }
                doc.save(out)
            }
            out.toByteArray()
        }

        val batch = DocumentExtractor.extractPdfToReviewBatch(pdfBytes, "flate_sample.pdf")
        assertFalse(batch.needsOcrFallback)
        assertTrue(batch.drafts.isNotEmpty())
        assertTrue(batch.rawContent.contains("Derivative Rule"))
        assertTrue(batch.rawContent.contains("f'(x) = 2x"))
    }

    @Test
    fun documentExtractor_blankPdf_setsNeedsOcrFallbackTrue() {
        val blankPdfBytes = ByteArrayOutputStream().use { out ->
            PDDocument().use { doc ->
                doc.addPage(PDPage())
                doc.save(out)
            }
            out.toByteArray()
        }

        val batch = DocumentExtractor.extractPdfToReviewBatch(blankPdfBytes, "scanned.pdf")
        assertTrue(batch.needsOcrFallback)
    }

    @Test
    fun ocrVisionExtractor_mapsFirebaseAndAppCheckErrorsClearly() {
        val extractor = OcrVisionExtractor()

        val uninitMsg = extractor.mapOcrExceptionToUserMessage(
            IllegalStateException("Default FirebaseApp is not initialized in this process")
        )
        assertTrue(uninitMsg.contains("Chưa cấu hình Firebase AI Logic"))
        assertTrue(uninitMsg.contains("google-services.json"))

        val appCheckMsg = extractor.mapOcrExceptionToUserMessage(
            Exception("HTTP 403 App Check token rejected")
        )
        assertTrue(appCheckMsg.contains("App Check"))
        assertTrue(appCheckMsg.contains("403"))

        val networkMsg = extractor.mapOcrExceptionToUserMessage(
            Exception("Unable to resolve host firebaseai.googleapis.com")
        )
        assertTrue(networkMsg.contains("kết nối mạng"))
    }
}

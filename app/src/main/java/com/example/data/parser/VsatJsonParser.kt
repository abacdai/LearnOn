package com.example.data.parser

import com.example.data.model.Bucket
import com.example.data.model.CardKind
import com.example.data.model.GroundingStatus
import com.example.data.model.MathTopics
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.SourceDocumentEntity
import com.example.data.model.SourceType
import com.example.data.model.StudyCardEntity
import com.example.data.srs.SpacedRepetitionEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ParseImportResult(
    val source: SourceDocumentEntity,
    val cards: List<StudyCardEntity>,
    val needsReviewCount: Int,
    val warningMessage: String? = null
)

private val MD_SPLIT_REGEX = Regex("(?m)^(?:---|===|#{1,3}\\s)")
private val PDF_TEXT_REGEX = Regex("\\(([^()]{4,180})\\)\\s*Tj")
private val ALLOWED_QUESTION_TYPES = setOf("TRUE_FALSE", "MULTI_SELECT", "FILL_BLANK")

object VsatJsonParser {

    fun parseVsatJson(
        rawJson: String,
        fileName: String,
        sourceId: String = "src_${UUID.randomUUID().toString().take(8)}"
    ): Result<ParseImportResult> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "File JSON rỗng." }

        val cardsArray: JSONArray
        val deckTitle: String
        if (trimmed.startsWith("[")) {
            cardsArray = JSONArray(trimmed)
            deckTitle = fileName.removeSuffix(".json")
        } else {
            val root = JSONObject(trimmed)
            deckTitle = root.optString("title")
                .ifBlank { root.optString("name") }
                .ifBlank { fileName.removeSuffix(".json") }
            cardsArray = root.optJSONArray("flashcards")
                ?: root.optJSONArray("cards")
                ?: throw IllegalArgumentException("Không tìm thấy mảng 'flashcards' hoặc 'cards' trong JSON.")
        }

        val now = System.currentTimeMillis()
        val parsedCards = mutableListOf<StudyCardEntity>()

        for (i in 0 until cardsArray.length()) {
            val obj = cardsArray.optJSONObject(i) ?: continue
            val cardId = obj.optString("id").ifBlank { "${sourceId}_c$i" }
            val frontText = extractFieldText(obj, "front")
            val backText = extractFieldText(obj, "back")
            val hintText = extractFieldText(obj, "hint")
            val trapNote = obj.optString("trap").ifBlank {
                obj.optString("warning").ifBlank { extractTrapLine(backText, hintText) }
            }
            val rawCombined = buildString {
                if (frontText.isNotBlank()) appendLine("FRONT: $frontText")
                if (hintText.isNotBlank()) appendLine("HINT: $hintText")
                if (backText.isNotBlank()) appendLine("BACK: $backText")
                if (trapNote.isNotBlank()) appendLine("TRAP: $trapNote")
            }.trim()

            val explicitTopic = obj.optString("topic").ifBlank {
                val tags = obj.optJSONArray("tags")
                if (tags != null && tags.length() > 0) tags.optString(0) else ""
            }
            val topic = explicitTopic.ifBlank { MathTopics.inferFromText(rawCombined) }

            val (correctCount, wrongCount) = parseReviewHistory(obj.optJSONArray("review_history"))
            val (bucket, nextReviewAt) = SpacedRepetitionEngine.initialBucketFromHistory(correctCount, wrongCount)

            val hasSufficientSource = frontText.isNotBlank() && backText.isNotBlank()
            val missingNote = when {
                frontText.isBlank() && backText.isBlank() -> "Thiếu cả mặt trước và mặt sau trong JSON gốc."
                frontText.isBlank() -> "Thiếu mặt trước (front.text) trong tài liệu gốc."
                backText.isBlank() -> "Thiếu dữ liệu đáp án/công thức mặt sau (back.text) trong tài liệu gốc."
                else -> ""
            }

            val anchorQuestion = obj.optString("anchor_question").ifBlank {
                deriveAnchorQuestion(frontText, hintText, backText)
            }
            val title = obj.optString("title").ifBlank {
                frontText.lineSequence().firstOrNull()?.take(56)?.trim() ?: "Thẻ #${i + 1}"
            }

            val (qType, qPayload) = buildGroundedQuestion(
                index = i,
                obj = obj,
                frontText = frontText,
                hintText = hintText,
                backText = backText,
                trapNote = trapNote
            )

            val grounded = hasSufficientSource && qPayload != null
            parsedCards += StudyCardEntity(
                cardId = cardId,
                sourceId = sourceId,
                sourceType = SourceType.JSON_DECK.name,
                sourceRef = "$fileName • thẻ #${i + 1}",
                cardKind = if (obj.optString("kind").equals("exercise", true)) CardKind.EXERCISE.name else CardKind.THEORY.name,
                topic = topic,
                title = title,
                anchorQuestion = anchorQuestion,
                frontText = frontText,
                hintText = hintText,
                backText = backText,
                trapNote = trapNote,
                rawExtractedText = rawCombined,
                isGroundedVerified = grounded,
                groundingStatus = if (grounded) GroundingStatus.VERIFIED.name else GroundingStatus.NEEDS_SOURCE_REVIEW.name,
                missingDataNote = missingNote,
                bucket = bucket.name,
                nextReviewAt = nextReviewAt,
                reviewCount = correctCount + wrongCount,
                createdAt = now + i,
                questionType = qType.name,
                questionPayloadJson = qPayload?.toJson().orEmpty()
            )
        }

        val source = SourceDocumentEntity(
            sourceId = sourceId,
            sourceType = SourceType.JSON_DECK.name,
            title = deckTitle,
            fileNameOrRef = fileName,
            rawContent = trimmed.take(40_000),
            importedAt = now,
            cardCount = parsedCards.size
        )

        val needsReview = parsedCards.count { !it.isGroundedVerified }
        ParseImportResult(
            source = source,
            cards = parsedCards,
            needsReviewCount = needsReview,
            warningMessage = if (needsReview > 0) "$needsReview thẻ thiếu dữ liệu gốc → đã đánh dấu Cần kiểm tra nguồn." else null
        )
    }

    fun parseTextOrMarkdown(
        rawText: String,
        fileName: String,
        sourceId: String = "txt_${UUID.randomUUID().toString().take(8)}"
    ): ParseImportResult {
        val now = System.currentTimeMillis()
        val blocks = rawText
            .split(MD_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.length >= 12 }
            .ifEmpty { listOf(rawText.trim()).filter { it.isNotBlank() } }

        val cards = blocks.mapIndexed { idx, block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            val title = lines.firstOrNull()?.take(56) ?: "Mục #${idx + 1}"
            val front = lines.firstOrNull().orEmpty()
            val body = lines.drop(1).joinToString("\n")
            val hasBack = body.isNotBlank()
            val trap = extractTrapLine(body, "")
            val topic = MathTopics.inferFromText(block)

            val (qType, qPayload) = if (hasBack) {
                buildGroundedQuestion(idx, JSONObject(), front, "", body, trap)
            } else {
                QuestionType.TRUE_FALSE to null
            }
            val verified = hasBack && qPayload != null
            StudyCardEntity(
                cardId = "${sourceId}_c$idx",
                sourceId = sourceId,
                sourceType = SourceType.FILE_IMPORT.name,
                sourceRef = "$fileName • mục #${idx + 1}",
                topic = topic,
                title = title,
                anchorQuestion = deriveAnchorQuestion(front, "", body),
                frontText = front,
                hintText = "",
                backText = body,
                trapNote = trap,
                rawExtractedText = block,
                isGroundedVerified = verified,
                groundingStatus = if (verified) GroundingStatus.VERIFIED.name else GroundingStatus.NEEDS_SOURCE_REVIEW.name,
                missingDataNote = if (!hasBack) "Thiếu phần giải thích/công thức trong tài liệu gốc." else "",
                bucket = Bucket.RED.name,
                nextReviewAt = now,
                createdAt = now + idx,
                questionType = qType.name,
                questionPayloadJson = qPayload?.toJson().orEmpty()
            )
        }

        val source = SourceDocumentEntity(
            sourceId = sourceId,
            sourceType = SourceType.FILE_IMPORT.name,
            title = fileName.substringBeforeLast("."),
            fileNameOrRef = fileName,
            rawContent = rawText.take(40_000),
            importedAt = now,
            cardCount = cards.size
        )
        val needsReview = cards.count { !it.isGroundedVerified }
        return ParseImportResult(
            source = source,
            cards = cards,
            needsReviewCount = needsReview,
            warningMessage = if (needsReview > 0) "$needsReview mục thiếu dữ liệu đáp án/công thức trong file gốc." else null
        )
    }

    fun parsePdfBytes(bytes: ByteArray, fileName: String): ParseImportResult {
        val raw = String(bytes, Charsets.ISO_8859_1)
        val extracted = PDF_TEXT_REGEX
            .findAll(raw)
            .map { it.groupValues[1].replace("\\n", "\n").trim() }
            .filter { line -> line.count { it.isLetterOrDigit() } >= 3 }
            .toList()

        return if (extracted.size >= 2) {
            parseTextOrMarkdown(extracted.joinToString("\n"), fileName)
        } else {
            val sourceId = "pdf_${UUID.randomUUID().toString().take(8)}"
            val now = System.currentTimeMillis()
            val notice = "Thiếu dữ liệu văn bản đọc trực tiếp từ PDF (có thể là file scan/nén FlateDecode). Hãy chụp từng trang bằng tab Quét ảnh (CameraX OCR) để bóc tách nguyên văn."
            val card = StudyCardEntity(
                cardId = "${sourceId}_review",
                sourceId = sourceId,
                sourceType = SourceType.FILE_IMPORT.name,
                sourceRef = "$fileName • cần chụp OCR",
                topic = MathTopics.KHAC,
                title = "PDF cần quét ảnh OCR: ${fileName.take(32)}",
                anchorQuestion = "Tài liệu PDF chưa trích xuất được chữ trực tiếp — bổ sung từ ảnh chụp?",
                frontText = "File PDF đã nạp: $fileName",
                hintText = "",
                backText = "",
                rawExtractedText = notice,
                isGroundedVerified = false,
                groundingStatus = GroundingStatus.NEEDS_SOURCE_REVIEW.name,
                missingDataNote = notice,
                bucket = Bucket.RED.name,
                nextReviewAt = now,
                createdAt = now
            )
            ParseImportResult(
                source = SourceDocumentEntity(
                    sourceId = sourceId,
                    sourceType = SourceType.FILE_IMPORT.name,
                    title = fileName.substringBeforeLast("."),
                    fileNameOrRef = fileName,
                    rawContent = notice,
                    importedAt = now,
                    cardCount = 1
                ),
                cards = listOf(card),
                needsReviewCount = 1,
                warningMessage = "PDF scan/nén không đọc trực tiếp → đã gắn NEEDS_SOURCE_REVIEW."
            )
        }
    }

    private fun extractFieldText(obj: JSONObject, key: String): String {
        val raw = obj.opt(key) ?: return ""
        return when (raw) {
            is JSONObject -> raw.optString("text").ifBlank { raw.optString("content") }
            is String -> raw
            else -> ""
        }.trim()
    }

    private fun parseReviewHistory(history: JSONArray?): Pair<Int, Int> {
        if (history == null) return 0 to 0
        var correct = 0
        var wrong = 0
        for (i in 0 until history.length()) {
            val h = history.optJSONObject(i) ?: continue
            val quality = h.optInt("quality", h.optInt("rating", -1))
            val result = h.optString("result").lowercase()
            if (quality >= 3 || result in listOf("correct", "good", "easy", "pass", "ok")) {
                correct++
            } else if (quality in 0..2 || result in listOf("wrong", "again", "hard", "fail")) {
                wrong++
            }
        }
        return correct to wrong
    }

    private fun extractTrapLine(backText: String, hintText: String): String {
        val combined = "$backText\n$hintText"
        return combined.lines().firstOrNull { line ->
            val l = line.lowercase()
            listOf("lưu ý", "bẫy", "chú ý", "điều kiện", "≠", "không được", "ngoại trừ", "sai lầm").any { it in l }
        }?.trim().orEmpty()
    }

    private fun deriveAnchorQuestion(front: String, hint: String, back: String): String {
        if (hint.isNotBlank() && hint.contains("?")) return hint.trim()
        if (front.contains("?")) return front.trim()
        val trapLine = extractTrapLine(back, hint)
        if (trapLine.isNotBlank()) return "Nhớ lại điều kiện / bẫy gốc: ${trapLine.take(90)}?"
        val cleanFront = front.lineSequence().firstOrNull()?.take(80)?.trim().orEmpty()
        return if (cleanFront.isNotBlank()) {
            "Trong 30 giây, tự suy lại công thức & điều kiện cho: $cleanFront"
        } else {
            "Thiếu dữ liệu trong tài liệu gốc — vui lòng bổ sung câu hỏi mỏ neo."
        }
    }

    private fun buildGroundedQuestion(
        index: Int,
        obj: JSONObject,
        frontText: String,
        hintText: String,
        backText: String,
        trapNote: String
    ): Pair<QuestionType, QuestionPayload?> {
        val explicitType = obj.optString("question_type").uppercase()
        val explicitObj = obj.optJSONObject("question_payload")
        if (explicitObj != null && explicitType in ALLOWED_QUESTION_TYPES) {
            val type = QuestionType.valueOf(explicitType)
            val parsed = QuestionPayload.fromJson(type, explicitObj.toString())
            if (parsed != null) return type to parsed
        }

        if (frontText.isBlank() || backText.isBlank()) {
            return QuestionType.TRUE_FALSE to null
        }

        val backLines = backText.lines().map { it.trim().removePrefix("-").removePrefix("•").trim() }
            .filter { it.length >= 4 }

        return when {
            backLines.size >= 3 && index % 3 == 1 -> {
                val options = backLines.take(4)
                val indices = options.indices.toList()
                QuestionType.MULTI_SELECT to QuestionPayload.MultiSelect(
                    prompt = "Chọn TẤT CẢ khẳng định/điều kiện có trong nguồn gốc về: ${frontText.take(90)}",
                    options = options,
                    correctIndices = indices,
                    explanationFromSource = backText
                )
            }
            index % 3 == 2 || backText.contains("=") -> {
                val keyAnswer = extractCoreFormula(backText)
                if (keyAnswer.isNotBlank()) {
                    QuestionType.FILL_BLANK to QuestionPayload.FillBlank(
                        prompt = "Tự điền lại công thức/giá trị khớp tài liệu gốc cho: ${frontText.take(100)}",
                        expectedAnswers = listOf(keyAnswer),
                        hintFromSource = hintText.ifBlank { trapNote },
                        formatLabel = "Nhập biểu thức / giá trị"
                    )
                } else {
                    makeTrueFalse(frontText, backText, trapNote)
                }
            }
            else -> makeTrueFalse(frontText, backText, trapNote)
        }
    }

    private fun makeTrueFalse(
        frontText: String,
        backText: String,
        trapNote: String
    ): Pair<QuestionType, QuestionPayload> {
        val coreLine = trapNote.ifBlank { backText.lineSequence().firstOrNull().orEmpty() }.take(180)
        return QuestionType.TRUE_FALSE to QuestionPayload.TrueFalse(
            statement = "Theo tài liệu gốc (${frontText.take(60)}): $coreLine",
            isTrue = true,
            explanationFromSource = backText,
            trapTag = if (trapNote.isNotBlank()) "Bẫy / Điều kiện gốc" else "Nhận diện từ nguồn"
        )
    }

    private fun extractCoreFormula(backText: String): String {
        val eqLine = backText.lines()
            .map { it.trim().removePrefix("-").trim() }
            .firstOrNull { it.contains("=") && it.length in 3..64 }
        return if (eqLine != null) {
            eqLine.substringAfter("=").trim().trimEnd('.', ';', ',')
        } else {
            backText.lineSequence().firstOrNull()?.take(48)?.trim().orEmpty()
        }
    }

    val DEMO_VSAT_JSON: String = """
{
  "title": "Bộ mẫu định dạng V-SAT Toán (Minh họa)",
  "flashcards": [
    {
      "id": "demo_hs_01",
      "topic": "Hàm số",
      "title": "Đơn điệu hàm bậc ba & dấu hiệu y' ≡ 0",
      "front": { "text": "Điều kiện để hàm số f(x) đồng biến trên khoảng K (với đạo hàm f'(x) ≥ 0)?" },
      "hint": { "text": "Nếu y' ≡ 0 trên cả một đoạn/khoảng con thì hàm số có đồng biến không?" },
      "back": { "text": "f'(x) ≥ 0 với mọi x ∈ K và dấu '=' chỉ xảy ra tại hữu hạn điểm. Lưu ý bẫy: nếu y' ≡ 0 trên một khoảng thì hàm là hàm hằng (không đồng biến ngặt)." },
      "review_history": [{ "quality": 2, "result": "wrong" }],
      "question_type": "TRUE_FALSE",
      "question_payload": {
        "statement": "Nếu y' ≥ 0 với mọi x ∈ K thì hàm số luôn đồng biến trên K, kể cả khi y' ≡ 0 trên một khoảng con.",
        "isTrue": false,
        "explanationFromSource": "f'(x) ≥ 0 với mọi x ∈ K và dấu '=' chỉ xảy ra tại hữu hạn điểm. Lưu ý bẫy: nếu y' ≡ 0 trên một khoảng thì hàm là hàm hằng.",
        "trapTag": "Bẫy y' ≡ 0"
      }
    },
    {
      "id": "demo_tc_01",
      "topic": "Tiệm cận",
      "title": "Điều kiện tiệm cận ngang & đứng",
      "front": { "text": "Phân biệt điều kiện tồn tại Tiệm cận ngang (TCN) và Tiệm cận đứng (TCĐ) của y = f(x)?" },
      "hint": { "text": "Kiểm tra đồng thời cả +∞ và -∞; đừng quên nghiệm mẫu phải không triệt tiêu trên tử." },
      "back": { "text": "- TCN y = y0 nếu lim(x→+∞) f(x) = y0 hoặc lim(x→-∞) f(x) = y0.\n- TCĐ x = x0 nếu ít nhất một giới hạn một phía (x0+ hoặc x0-) ra ±∞.\n- Lưu ý: nghiệm mẫu bị rút gọn hết với tử thì chưa chắc là TCĐ." },
      "review_history": [{ "quality": 4, "result": "correct" }],
      "question_type": "MULTI_SELECT",
      "question_payload": {
        "prompt": "Chọn TẤT CẢ điều kiện đúng để xác định tiệm cận theo tài liệu nguồn:",
        "options": [
          "y = y0 là TCN khi lim(x→+∞) f(x) = y0 hoặc lim(x→-∞) f(x) = y0",
          "x = x0 là TCĐ khi chỉ cần ít nhất một giới hạn một phía bằng ±∞",
          "Mọi nghiệm của mẫu số đều chắc chắn là TCĐ dù rút gọn được với tử",
          "Cần xét cả +∞ lẫn -∞ để không sót TCN thứ hai"
        ],
        "correctIndices": [0, 1, 3],
        "explanationFromSource": "Nghiệm mẫu bị rút gọn hết với tử thì có thể khử được gián đoạn, không tự động là TCĐ."
      }
    },
    {
      "id": "demo_log_01",
      "topic": "Mũ & Logarit",
      "title": "Kéo số mũ chẵn ra khỏi logarit",
      "front": { "text": "Công thức rút gọn log_a(x^(2n)) khi chưa biết dấu của x (với a > 0, a ≠ 1, x ≠ 0)?" },
      "hint": { "text": "Khi nào được kéo trị tuyệt đối ra ngoài? Nếu x có thể âm thì x^2 > 0 nhưng x chưa dương!" },
      "back": { "text": "log_a(x^(2n)) = 2n·log_a|x|. Bẫy: nếu viết thiếu dấu trị tuyệt đối |x| thì sai miền xác định khi x < 0." },
      "review_history": [{ "quality": 1, "result": "wrong" }],
      "question_type": "FILL_BLANK",
      "question_payload": {
        "prompt": "Điền vế phải rút gọn đúng miền xác định: log_a(x²) = ...",
        "expectedAnswers": ["2log_a|x|", "2*log_a|x|", "2log_a(|x|)"],
        "hintFromSource": "Bẫy: nếu thiếu trị tuyệt đối |x| sẽ sai khi x < 0.",
        "formatLabel": "Ví dụ: 2log_a|x|"
      }
    },
    {
      "id": "demo_lg_01",
      "topic": "Lượng giác",
      "title": "Điều kiện xác định hàm tan x",
      "front": { "text": "Tập xác định của hàm số y = tan(x) và chu kỳ tuần hoàn?" },
      "hint": { "text": "tan(x) = sin(x)/cos(x), xét nghiệm cos(x) = 0." },
      "back": { "text": "- Điều kiện xác định: cos(x) ≠ 0 ⇔ x ≠ π/2 + kπ (k ∈ ℤ).\n- Chu kỳ tuần hoàn nhỏ nhất: T = π (bẫy nhầm thành 2π)." },
      "review_history": [{ "quality": 5, "result": "correct" }, { "quality": 5, "result": "correct" }, { "quality": 5, "result": "correct" }],
      "question_type": "TRUE_FALSE",
      "question_payload": {
        "statement": "Hàm số y = tan(x) xác định khi x ≠ π/2 + kπ và có chu kỳ tuần hoàn nhỏ nhất là 2π.",
        "isTrue": false,
        "explanationFromSource": "Chu kỳ tuần hoàn nhỏ nhất của tan(x) là T = π, không phải 2π.",
        "trapTag": "Bẫy chu kỳ"
      }
    },
    {
      "id": "demo_nh_01",
      "topic": "Nguyên hàm – Tích phân",
      "title": "Nguyên hàm của 1/x và trị tuyệt đối",
      "front": { "text": "Công thức nguyên hàm ∫ (1/x) dx trên các khoảng không chứa 0?" },
      "hint": { "text": "Khi x < 0 thì ln(x) có tồn tại không? Hằng số C khác nhau trên hai nhánh?" },
      "back": { "text": "∫ (1/x) dx = ln|x| + C. Lưu ý bẫy: phải có |x| và nếu miền tách làm hai khoảng thì hằng số C trên mỗi khoảng có thể khác nhau." },
      "review_history": [{ "quality": 3, "result": "correct" }],
      "question_type": "FILL_BLANK",
      "question_payload": {
        "prompt": "Tự điền nguyên hàm chuẩn: ∫ (1/x) dx = ...",
        "expectedAnswers": ["ln|x|+C", "ln|x| + C", "ln(|x|)+C"],
        "hintFromSource": "Phải giữ dấu trị tuyệt đối |x| và hằng số C.",
        "formatLabel": "Ví dụ: ln|x|+C"
      }
    }
  ]
}
    """.trimIndent()
}

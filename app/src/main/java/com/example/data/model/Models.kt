package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class SourceType(val displayLabel: String) {
    JSON_DECK("Dữ liệu mẫu"),
    FILE_IMPORT("Tài liệu nhập"),
    CAMERA_OCR("Ảnh chụp OCR")
}

enum class Bucket(val displayLabel: String, val cadenceLabel: String) {
    RED("Rổ Đỏ", "1–3 ngày"),
    YELLOW("Rổ Vàng", "5–7 ngày"),
    GREEN("Rổ Xanh", "14–21 ngày")
}

enum class QuestionType(val displayLabel: String) {
    TRUE_FALSE("Đúng / Sai"),
    MULTI_SELECT("Nhiều lựa chọn"),
    FILL_BLANK("Tự điền")
}

enum class GroundingStatus(val displayLabel: String) {
    VERIFIED("Khớp nguồn gốc"),
    NEEDS_SOURCE_REVIEW("Cần kiểm tra nguồn")
}

enum class MathAuditStatus(val displayLabel: String) {
    VALID("Chưa phát hiện lỗi"),
    ERROR_DETECTED("Phát hiện lỗi toán học"),
    MISSING_CONDITION("Thiếu điều kiện / biên")
}

enum class CardKind(val displayLabel: String) {
    THEORY("Thẻ lý thuyết"),
    EXERCISE("Bài tập cần làm")
}

object StudySubjects {
    const val TOAN_VSAT = "Toán V-SAT"
    const val VAT_LI = "Vật lí"
    const val HOA_HOC = "Hóa học"
    const val SINH_HOC = "Sinh học"
    const val TIENG_ANH = "Tiếng Anh"
    const val NGU_VAN = "Ngữ văn"
    const val LICH_SU = "Lịch sử"
    const val DIA_LI = "Địa lí"
    const val KHAC = "Môn khác"

    val all = listOf(TOAN_VSAT, VAT_LI, HOA_HOC, SINH_HOC, TIENG_ANH, NGU_VAN, LICH_SU, DIA_LI, KHAC)

    fun inferFromText(text: String): String {
        val lower = text.lowercase()
        return when {
            listOf("log", "∫", "đạo hàm", "hàm số", "tiệm cận", "nguyên hàm", "tích phân", "sin(", "cos(", "tan(", "lim", "y'").any { it in lower } -> TOAN_VSAT
            listOf("vận tốc", "gia tốc", "con lắc", "điện trở", "bước sóng", "newton", "tần số").any { it in lower } -> VAT_LI
            listOf("mol", "phản ứng", "oxi hóa", "dung dịch", "axit", "bazơ", "este", "h2so4").any { it in lower } -> HOA_HOC
            listOf("adn", "arn", "nhiễm sắc thể", "quang hợp", "tế bào", "nguyên phân", "giảm phân").any { it in lower } -> SINH_HOC
            listOf("grammar", "present perfect", "passive voice", "clause", "vocabulary", "tense").any { it in lower } -> TIENG_ANH
            else -> TOAN_VSAT
        }
    }
}

object MathTopics {
    const val HAM_SO = "Hàm số"
    const val TIEM_CAN = "Tiệm cận"
    const val LUONG_GIAC = "Lượng giác"
    const val MU_LOG = "Mũ & Logarit"
    const val NGUYEN_HAM = "Nguyên hàm – Tích phân"
    const val KHAC = "Chủ đề khác"

    val all = listOf(HAM_SO, TIEM_CAN, LUONG_GIAC, MU_LOG, NGUYEN_HAM, KHAC)

    fun inferFromText(text: String): String {
        val lower = text.lowercase()
        return when {
            listOf("tiệm cận", "tiem can", "tcn", "tcđ", "tcx", "lim").any { it in lower } -> TIEM_CAN
            listOf("nguyên hàm", "tích phân", "int", "∫", "dx").any { it in lower } -> NGUYEN_HAM
            listOf("log", "ln", "mũ", "e^", "a^x", "logarit").any { it in lower } -> MU_LOG
            listOf("sin", "cos", "tan", "cot", "lượng giác", "rad", "π").any { it in lower } -> LUONG_GIAC
            listOf("hàm số", "cực trị", "đồng biến", "nghịch biến", "y'", "đạo hàm", "bảng biến thiên").any { it in lower } -> HAM_SO
            else -> KHAC
        }
    }
}

sealed class QuestionPayload {
    abstract fun toJson(): String

    data class TrueFalse(
        val statement: String,
        val isTrue: Boolean,
        val explanationFromSource: String,
        val trapTag: String = "Bẫy điều kiện"
    ) : QuestionPayload() {
        override fun toJson(): String = JSONObject().apply {
            put("type", QuestionType.TRUE_FALSE.name)
            put("statement", statement)
            put("isTrue", isTrue)
            put("explanationFromSource", explanationFromSource)
            put("trapTag", trapTag)
        }.toString()
    }

    data class MultiSelect(
        val prompt: String,
        val options: List<String>,
        val correctIndices: List<Int>,
        val explanationFromSource: String
    ) : QuestionPayload() {
        override fun toJson(): String = JSONObject().apply {
            put("type", QuestionType.MULTI_SELECT.name)
            put("prompt", prompt)
            put("options", JSONArray(options))
            put("correctIndices", JSONArray(correctIndices))
            put("explanationFromSource", explanationFromSource)
        }.toString()
    }

    data class FillBlank(
        val prompt: String,
        val expectedAnswers: List<String>,
        val hintFromSource: String,
        val formatLabel: String = "Biểu thức / giá trị"
    ) : QuestionPayload() {
        override fun toJson(): String = JSONObject().apply {
            put("type", QuestionType.FILL_BLANK.name)
            put("prompt", prompt)
            put("expectedAnswers", JSONArray(expectedAnswers))
            put("hintFromSource", hintFromSource)
            put("formatLabel", formatLabel)
        }.toString()
    }

    companion object {
        fun fromJson(type: QuestionType, jsonStr: String): QuestionPayload? {
            if (jsonStr.isBlank()) return null
            return try {
                val obj = JSONObject(jsonStr)
                when (type) {
                    QuestionType.TRUE_FALSE -> TrueFalse(
                        statement = obj.optString("statement"),
                        isTrue = obj.optBoolean("isTrue", true),
                        explanationFromSource = obj.optString("explanationFromSource"),
                        trapTag = obj.optString("trapTag", "Bẫy điều kiện")
                    )
                    QuestionType.MULTI_SELECT -> {
                        val optsArr = obj.optJSONArray("options") ?: JSONArray()
                        val idxArr = obj.optJSONArray("correctIndices") ?: JSONArray()
                        MultiSelect(
                            prompt = obj.optString("prompt"),
                            options = (0 until optsArr.length()).map { optsArr.getString(it) },
                            correctIndices = (0 until idxArr.length()).map { idxArr.getInt(it) },
                            explanationFromSource = obj.optString("explanationFromSource")
                        )
                    }
                    QuestionType.FILL_BLANK -> {
                        val ansArr = obj.optJSONArray("expectedAnswers") ?: JSONArray()
                        FillBlank(
                            prompt = obj.optString("prompt"),
                            expectedAnswers = (0 until ansArr.length()).map { ansArr.getString(it) },
                            hintFromSource = obj.optString("hintFromSource"),
                            formatLabel = obj.optString("formatLabel", "Biểu thức / giá trị")
                        )
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Entity(tableName = "source_documents")
data class SourceDocumentEntity(
    @PrimaryKey val sourceId: String,
    val sourceType: String,
    val title: String,
    val fileNameOrRef: String,
    val rawContent: String,
    val importedAt: Long,
    val cardCount: Int = 0
)

@Entity(tableName = "study_cards")
data class StudyCardEntity(
    @PrimaryKey val cardId: String,
    val sourceId: String,
    val sourceType: String,
    val sourceRef: String,
    val cardKind: String = CardKind.THEORY.name,
    val topic: String,
    val title: String,
    val anchorQuestion: String,
    val frontText: String,
    val hintText: String,
    val backText: String,
    val trapNote: String = "",
    val rawExtractedText: String,
    val isGroundedVerified: Boolean,
    val groundingStatus: String = if (isGroundedVerified) GroundingStatus.VERIFIED.name else GroundingStatus.NEEDS_SOURCE_REVIEW.name,
    val missingDataNote: String = "",
    val attachedImagesJson: String = "[]",
    val bucket: String = Bucket.RED.name,
    val intervalStage: Int = 0,
    val nextReviewAt: Long = System.currentTimeMillis(),
    val reviewCount: Int = 0,
    val lastReviewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val questionType: String = QuestionType.TRUE_FALSE.name,
    val questionPayloadJson: String = "",
    // AnchorStudy v2 schema fields (verbatim + non-destructive math audit)
    val subject: String = StudySubjects.TOAN_VSAT,
    val sourceFileName: String = "",
    val sourceCropImageUri: String = "",
    val verbatimFront: String = "",
    val verbatimBack: String = "",
    val mathAuditStatus: String = MathAuditStatus.VALID.name,
    val mathAuditIssue: String = "",
    val mathAuditCorrection: String = "",
    val mathAuditNote: String = ""
) {
    val id: String get() = cardId
    val topicGroup: String get() = topic

    val effectiveSourceFileName: String
        get() = sourceFileName.ifBlank { sourceRef }

    val effectiveVerbatimFront: String
        get() = verbatimFront.ifBlank { frontText }

    val effectiveVerbatimBack: String
        get() = verbatimBack.ifBlank { backText }

    val parsedSourceType: SourceType
        get() = runCatching { SourceType.valueOf(sourceType) }.getOrDefault(SourceType.FILE_IMPORT)

    val parsedBucket: Bucket
        get() = runCatching { Bucket.valueOf(bucket) }.getOrDefault(Bucket.RED)

    val parsedQuestionType: QuestionType
        get() = runCatching { QuestionType.valueOf(questionType) }.getOrDefault(QuestionType.TRUE_FALSE)

    val parsedGroundingStatus: GroundingStatus
        get() = runCatching { GroundingStatus.valueOf(groundingStatus) }.getOrDefault(GroundingStatus.NEEDS_SOURCE_REVIEW)

    val parsedMathAuditStatus: MathAuditStatus
        get() = runCatching { MathAuditStatus.valueOf(mathAuditStatus) }.getOrDefault(MathAuditStatus.VALID)

    val parsedCardKind: CardKind
        get() = runCatching { CardKind.valueOf(cardKind) }.getOrDefault(CardKind.THEORY)

    val hasMathAuditWarning: Boolean
        get() = parsedMathAuditStatus != MathAuditStatus.VALID &&
            (mathAuditIssue.isNotBlank() || mathAuditCorrection.isNotBlank() || mathAuditNote.isNotBlank())

    val attachedImages: List<String>
        get() = try {
            val list = mutableListOf<String>()
            if (sourceCropImageUri.isNotBlank()) list.add(sourceCropImageUri)
            val arr = JSONArray(attachedImagesJson)
            for (i in 0 until arr.length()) {
                val p = arr.getString(i)
                if (p.isNotBlank() && p !in list) list.add(p)
            }
            list
        } catch (_: Exception) {
            if (sourceCropImageUri.isNotBlank()) listOf(sourceCropImageUri) else emptyList()
        }

    val questionPayload: QuestionPayload?
        get() = QuestionPayload.fromJson(parsedQuestionType, questionPayloadJson)
}

@Entity(tableName = "error_logs")
data class ErrorLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: String,
    val cardTitle: String,
    val sourceRef: String,
    val forgotWhat: String,
    val whyForgot: String,
    val signalCue: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class PendingCardDraft(
    val draftId: String,
    val selected: Boolean = true,
    val subject: String = StudySubjects.TOAN_VSAT,
    val topicGroup: String = MathTopics.HAM_SO,
    val cardKind: CardKind = CardKind.THEORY,
    val title: String,
    val anchorQuestion: String,
    val verbatimFront: String,
    val verbatimBack: String,
    val hintText: String = "",
    val trapNote: String = "",
    val sourceType: SourceType,
    val sourceFileName: String,
    val sourceRef: String,
    val sourceCropImageUri: String = "",
    val groundingStatus: GroundingStatus = GroundingStatus.VERIFIED,
    val missingDataNote: String = "",
    val mathAuditStatus: MathAuditStatus = MathAuditStatus.VALID,
    val mathAuditIssue: String = "",
    val mathAuditCorrection: String = "",
    val mathAuditNote: String = "",
    val questionType: QuestionType = QuestionType.TRUE_FALSE,
    val questionPayload: QuestionPayload? = null
) {
    val hasMathAuditWarning: Boolean
        get() = mathAuditStatus != MathAuditStatus.VALID &&
            (mathAuditIssue.isNotBlank() || mathAuditCorrection.isNotBlank() || mathAuditNote.isNotBlank())
}

data class ReviewBatch(
    val batchId: String,
    val sourceType: SourceType,
    val sourceFileName: String,
    val rawContent: String,
    val drafts: List<PendingCardDraft>,
    val warningMessage: String? = null,
    val needsOcrFallback: Boolean = false
)

fun encodeStringList(items: List<String>): String = JSONArray(items).toString()

package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import com.example.data.audit.MathAuditChecker
import com.example.data.model.CardKind
import com.example.data.model.GroundingStatus
import com.example.data.model.MathAuditStatus
import com.example.data.model.MathTopics
import com.example.data.model.PendingCardDraft
import com.example.data.model.QuestionPayload
import com.example.data.model.QuestionType
import com.example.data.model.ReviewBatch
import com.example.data.model.SourceType
import com.example.data.model.StudySubjects
import com.example.AppCheckInitState
import com.example.MSG_FIREBASE_NOT_CONFIGURED
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "OcrVisionExtractor"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 38_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class OcrExtractedDraft(
    val savedImagePath: String,
    val cardKind: CardKind,
    val topic: String,
    val title: String,
    val anchorQuestion: String,
    val frontText: String,
    val hintText: String,
    val backText: String,
    val trapNote: String,
    val rawExtractedText: String,
    val groundingStatus: GroundingStatus,
    val missingDataNote: String,
    val questionType: String,
    val statementOrPrompt: String,
    val isTrueAnswer: Boolean,
    val expectedFillAnswer: String
)

class OcrVisionExtractor {
    private val atomicCardSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.enumeration(StudySubjects.all, description = "Detected subject name."),
            "topicGroup" to Schema.string(description = "Grouping topic (e.g., Hàm số, Tiệm cận, Mũ & Logarit, Nguyên hàm – Tích phân)."),
            "cardKind" to Schema.enumeration(listOf("THEORY", "EXERCISE"), description = "THEORY or EXERCISE."),
            "title" to Schema.string(description = "Concise title taken from the unit's heading."),
            "anchorQuestion" to Schema.string(description = "Short 30-second recall question derived strictly from the unit heading/front."),
            "verbatimFront" to Schema.string(description = "100% verbatim front prompt/definition/problem copied word-for-word with LaTeX symbols from image. NEVER rewrite or fix."),
            "verbatimBack" to Schema.string(description = "100% verbatim formula/proof/answer copied word-for-word from image. Empty if absent. NEVER fix errors inside verbatimBack."),
            "hintText" to Schema.string(description = "Visible hint/note in image, empty if absent."),
            "groundingStatus" to Schema.enumeration(listOf("VERIFIED", "NEEDS_SOURCE_REVIEW")),
            "missingDataNote" to Schema.string(description = "Describe blurry/missing text in Vietnamese, empty if clear."),
            "mathAuditStatus" to Schema.enumeration(listOf("VALID", "ERROR_DETECTED", "MISSING_CONDITION"), description = "Independent non-destructive math check."),
            "mathAuditIssue" to Schema.string(description = "Exact error or missing condition detected in the verbatim source. Empty if VALID."),
            "mathAuditCorrection" to Schema.string(description = "Mathematically correct addition/condition shown separately from verbatim text. Empty if VALID."),
            "questionType" to Schema.enumeration(listOf("TRUE_FALSE", "MULTI_SELECT", "FILL_BLANK")),
            "statementOrPrompt" to Schema.string(description = "Verbatim-grounded question prompt (NO A/B/C/D)."),
            "isTrueAnswer" to Schema.boolean(description = "Answer if TRUE_FALSE."),
            "options" to Schema.array(Schema.string(), description = "Options if MULTI_SELECT, empty otherwise."),
            "correctIndices" to Schema.array(Schema.integer(), description = "Correct indices if MULTI_SELECT, empty otherwise."),
            "expectedFillAnswer" to Schema.string(description = "Exact RHS/value if FILL_BLANK, empty otherwise.")
        ),
        optionalProperties = listOf(
            "hintText", "missingDataNote", "mathAuditIssue", "mathAuditCorrection",
            "options", "correctIndices", "expectedFillAnswer"
        )
    )

    private val batchSchema = Schema.obj(
        properties = mapOf(
            "rawFullTranscription" to Schema.string(description = "Full verbatim text visible on the page."),
            "cards" to Schema.array(atomicCardSchema, description = "Split atomic flashcards — ONE knowledge unit per card.")
        )
    )

    private val systemPrompt = content {
        text(
            """
            Bạn là bộ tách thẻ nguyên văn (Atomic Verbatim Splitter) & kiểm lỗi toán độc lập (Non-destructive Math Audit) cho ứng dụng ôn thi đa môn AnchorStudy (ưu tiên Toán V-SAT THPT).
            QUY TẮC CỨNG (BẮT BUỘC):
            1. CHIA NHỎ NGUYÊN TỬ (Atomic Splitting): KHÔNG nhồi cả trang ảnh vào 1 thẻ. Nếu ảnh có 2–5 định nghĩa, công thức, hoặc bài tập, PHẢI tách thành 2–5 thẻ riêng lẻ trong mảng `cards`, mỗi thẻ chỉ chứa 1 đơn vị kiến thức trọn vẹn.
            2. BẢO TOÀN NGUYÊN VĂN 100% (Verbatim Rule): `verbatimFront` và `verbatimBack` PHẢI chép chính xác từng chữ, từng ký hiệu, từng công thức nhìn thấy trên ảnh (dùng ký hiệu toán chuẩn hoặc LaTeX). TUYỆT ĐỐI KHÔNG tự viết lại văn phong, KHÔNG tự thêm ví dụ ngoài, KHÔNG tự sửa lỗi bên trong `verbatimFront`/`verbatimBack`.
            3. KIỂM TRA LỖI TOÁN KHÔNG GHI ĐÈ (Non-destructive Math Audit): Chạy kiểm tra độc lập trên từng thẻ vừa tách:
               - Nếu đúng & đủ điều kiện -> `mathAuditStatus = "VALID"`.
               - Nếu thiếu điều kiện xác định/trường hợp biên (chia biểu thức thiếu ≠ 0, hạ mũ chẵn log_a(x^2) quên |x|, nguyên hàm quên +C, đơn điệu y' ≥ 0 quên dấu = tại hữu hạn điểm / y' ≡ 0, căn thiếu ≥ 0, tan/cot thiếu điều kiện) -> `mathAuditStatus = "MISSING_CONDITION"`.
               - Nếu sai toán học trực tiếp (VD: tan x chu kỳ 2π, ∫(1/x)dx = ln(x) thiếu |x|, log(a+b)=log(a)+log(b)) -> `mathAuditStatus = "ERROR_DETECTED"`.
               - Ghi rõ `mathAuditIssue` và `mathAuditCorrection` (tách riêng, TUYỆT ĐỐI không sửa vào verbatim).
            4. LUẬT CÂU HỎI CỨNG: TUYỆT ĐỐI KHÔNG tạo trắc nghiệm 4 đáp án A/B/C/D. Chỉ dùng TRUE_FALSE, MULTI_SELECT hoặc FILL_BLANK bám sát nguyên văn thẻ.
            """.trimIndent()
        )
    }

    private fun buildModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryModel by lazy {
        buildModel(name = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(name = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary OCR model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary OCR model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun ensureFirebaseReadyOrThrow() {
        val hasApp = runCatching { FirebaseApp.getInstance() }.isSuccess
        if (!hasApp) {
            val detail = AppCheckInitState.lastErrorMessage ?: MSG_FIREBASE_NOT_CONFIGURED
            throw IllegalStateException(detail)
        }
    }

    internal fun mapOcrExceptionToUserMessage(e: Exception): String {
        val raw = e.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            "default firebaseapp is not initialized" in lower ||
                "chưa cấu hình firebase ai logic" in lower ||
                "google-services.json" in lower ||
                "failed to get firebaseapp" in lower ||
                "firebaseoptions" in lower -> {
                MSG_FIREBASE_NOT_CONFIGURED
            }
            "app check" in lower ||
                "attestation" in lower ||
                Regex("\\b403\\b").containsMatchIn(lower) -> {
                "Xác thực Firebase App Check thất bại (HTTP 403). Trên thiết bị thật bản debug, hãy lấy debug token trong Logcat (DebugAppCheckProvider) để đăng ký trên Firebase Console, hoặc chạy bản release đã cấu hình recaptcha_site_key."
            }
            "api key not valid" in lower || "api_key_invalid" in lower -> {
                "Cấu hình Firebase API key không hợp lệ trong app/google-services.json — vui lòng tải lại file từ Firebase Console."
            }
            "unable to resolve host" in lower || "network" in lower || "connectexception" in lower -> {
                "Không có kết nối mạng để gọi Firebase AI Logic. Vui lòng kiểm tra Internet rồi thử lại."
            }
            e is QuotaExceededException || "quota" in lower || Regex("\\b429\\b").containsMatchIn(lower) -> {
                "Đã vượt giới hạn gọi Gemini API (HTTP 429). Vui lòng đợi một lát rồi thử lại."
            }
            else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Không thể nhận diện ảnh lúc này."
        }
    }

    suspend fun extractAtomicCardsFromBitmap(
        bitmap: Bitmap,
        savedImagePath: String,
        sourceFileName: String
    ): Result<ReviewBatch> = try {
        ensureFirebaseReadyOrThrow()
        val scaled = scaleDownBitmap(bitmap, maxDim = 1440)
        val promptContent = content {
            image(scaled)
            text("Đọc toàn bộ trang ảnh, tách thành từng flashcard nguyên tử NGUYÊN VĂN 100%, và chạy kiểm lỗi toán học không ghi đè cho từng thẻ.")
        }

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            Result.failure(IllegalStateException("Mô hình trả về kết quả trống."))
        } else {
            val root = JSONObject(rawJson)
            val fullText = root.optString("rawFullTranscription")
            val cardsArr = root.optJSONArray("cards") ?: JSONArray()
            val batchId = "ocr_${UUID.randomUUID().toString().take(8)}"
            val drafts = mutableListOf<PendingCardDraft>()

            for (i in 0 until cardsArr.length()) {
                val obj = cardsArr.optJSONObject(i) ?: continue
                val vFront = obj.optString("verbatimFront").trim()
                val vBack = obj.optString("verbatimBack").trim()
                val aiAuditStatus = runCatching {
                    MathAuditStatus.valueOf(obj.optString("mathAuditStatus", "VALID"))
                }.getOrDefault(MathAuditStatus.VALID)
                val localAudit = MathAuditChecker.audit(vFront, vBack)
                val mergedAudit = MathAuditChecker.merge(
                    local = localAudit,
                    aiStatus = aiAuditStatus,
                    aiIssue = obj.optString("mathAuditIssue"),
                    aiCorrection = obj.optString("mathAuditCorrection")
                )

                val qTypeStr = obj.optString("questionType", "TRUE_FALSE")
                val qType = runCatching { QuestionType.valueOf(qTypeStr) }.getOrDefault(QuestionType.TRUE_FALSE)
                val prompt = obj.optString("statementOrPrompt")
                val payload: QuestionPayload? = when (qType) {
                    QuestionType.FILL_BLANK -> {
                        val ans = obj.optString("expectedFillAnswer").trim()
                        if (ans.isNotBlank()) {
                            QuestionPayload.FillBlank(
                                prompt = prompt.ifBlank { "Tự điền lại nguyên văn: ${vFront.take(90)}" },
                                expectedAnswers = listOf(ans),
                                hintFromSource = obj.optString("hintText").ifBlank { mergedAudit.correction }
                            )
                        } else null
                    }
                    QuestionType.MULTI_SELECT -> {
                        val optArr = obj.optJSONArray("options") ?: JSONArray()
                        val idxArr = obj.optJSONArray("correctIndices") ?: JSONArray()
                        val opts = (0 until optArr.length()).map { optArr.optString(it) }.filter { it.isNotBlank() }
                        val idxs = (0 until idxArr.length()).map { idxArr.optInt(it) }.filter { it in opts.indices }
                        if (opts.size >= 2 && idxs.isNotEmpty()) {
                            QuestionPayload.MultiSelect(
                                prompt = prompt.ifBlank { "Chọn TẤT CẢ ý có trong thẻ gốc:" },
                                options = opts,
                                correctIndices = idxs,
                                explanationFromSource = vBack.ifBlank { fullText }
                            )
                        } else null
                    }
                    QuestionType.TRUE_FALSE -> {
                        if (prompt.isNotBlank() || vBack.isNotBlank()) {
                            QuestionPayload.TrueFalse(
                                statement = prompt.ifBlank { "Theo ảnh gốc: ${vBack.take(150)}" },
                                isTrue = obj.optBoolean("isTrueAnswer", true),
                                explanationFromSource = vBack.ifBlank { fullText },
                                trapTag = if (mergedAudit.status != MathAuditStatus.VALID) "Cảnh báo toán học" else "Trích nguyên văn"
                            )
                        } else null
                    }
                }

                val groundingStr = obj.optString("groundingStatus", "NEEDS_SOURCE_REVIEW")
                val rawGrounding = runCatching { GroundingStatus.valueOf(groundingStr) }
                    .getOrDefault(GroundingStatus.NEEDS_SOURCE_REVIEW)
                val finalGrounding = if (vFront.isNotBlank() && payload != null && rawGrounding == GroundingStatus.VERIFIED) {
                    GroundingStatus.VERIFIED
                } else {
                    GroundingStatus.NEEDS_SOURCE_REVIEW
                }

                val subject = obj.optString("subject").ifBlank { StudySubjects.inferFromText("$vFront $vBack") }
                val topicGroup = obj.optString("topicGroup").ifBlank {
                    if (subject == StudySubjects.TOAN_VSAT) MathTopics.inferFromText("$vFront $vBack") else subject
                }
                val kind = runCatching { CardKind.valueOf(obj.optString("cardKind", "THEORY")) }
                    .getOrDefault(CardKind.THEORY)

                drafts += PendingCardDraft(
                    draftId = "${batchId}_$i",
                    selected = true,
                    subject = subject,
                    topicGroup = topicGroup,
                    cardKind = kind,
                    title = obj.optString("title").ifBlank { vFront.take(56).ifBlank { "Thẻ #${i + 1}" } },
                    anchorQuestion = obj.optString("anchorQuestion").ifBlank { "Tự suy lại trong 30 giây: ${vFront.take(80)}" },
                    verbatimFront = vFront,
                    verbatimBack = vBack,
                    hintText = obj.optString("hintText"),
                    trapNote = mergedAudit.issue,
                    sourceType = SourceType.CAMERA_OCR,
                    sourceFileName = sourceFileName,
                    sourceRef = "$sourceFileName • thẻ #${i + 1}",
                    sourceCropImageUri = savedImagePath,
                    groundingStatus = finalGrounding,
                    missingDataNote = obj.optString("missingDataNote"),
                    mathAuditStatus = mergedAudit.status,
                    mathAuditIssue = mergedAudit.issue,
                    mathAuditCorrection = mergedAudit.correction,
                    mathAuditNote = mergedAudit.combinedNote,
                    questionType = qType,
                    questionPayload = payload
                )
            }

            if (drafts.isEmpty()) {
                Result.failure(IllegalStateException("Không tách được đơn vị kiến thức nào từ ảnh."))
            } else {
                val warnCount = drafts.count { it.hasMathAuditWarning }
                val warnMsg = if (warnCount > 0) "Phát hiện $warnCount thẻ có điểm sai/thiếu toán học — hãy duyệt trước khi lưu." else null
                Result.success(
                    ReviewBatch(
                        batchId = batchId,
                        sourceType = SourceType.CAMERA_OCR,
                        sourceFileName = sourceFileName,
                        rawContent = fullText,
                        drafts = drafts,
                        warningMessage = warnMsg
                    )
                )
            }
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "OCR extraction timed out", e)
        Result.failure(Exception("Quá thời gian tách thẻ từ ảnh. Vui lòng thử lại hoặc chụp gọn vùng hơn."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalStateException) {
        Log.e(TAG, "Firebase/OCR state error: ${e.message}", e)
        Result.failure(Exception(mapOcrExceptionToUserMessage(e)))
    } catch (e: FirebaseException) {
        Log.e(TAG, "Firebase SDK error during OCR: ${e.message}", e)
        Result.failure(Exception(mapOcrExceptionToUserMessage(e)))
    } catch (e: Exception) {
        Log.e(TAG, "OCR extraction failed", e)
        Result.failure(Exception(mapOcrExceptionToUserMessage(e)))
    }

    suspend fun saveCropImageToInternal(
        context: Context,
        bitmap: Bitmap
    ): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "source_crops").apply { mkdirs() }
        val file = File(dir, "crop_${UUID.randomUUID().toString().take(8)}.jpg")
        FileOutputStream(file).use { out ->
            scaleDownBitmap(bitmap, 1600).compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        file.absolutePath
    }

    suspend fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed decoding image Uri", e)
            null
        }
    }

    fun cropBitmapNormalized(
        source: Bitmap,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ): Bitmap {
        val l = (leftFrac.coerceIn(0f, 0.9f) * source.width).toInt()
        val t = (topFrac.coerceIn(0f, 0.9f) * source.height).toInt()
        val r = (rightFrac.coerceIn(leftFrac + 0.1f, 1f) * source.width).toInt()
        val b = (bottomFrac.coerceIn(topFrac + 0.1f, 1f) * source.height).toInt()
        val w = (r - l).coerceAtLeast(16).coerceAtMost(source.width - l)
        val h = (b - t).coerceAtLeast(16).coerceAtMost(source.height - t)
        return Bitmap.createBitmap(source, l, t, w, h)
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxCurrent = maxOf(bitmap.width, bitmap.height)
        if (maxCurrent <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxCurrent.toFloat()
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

package com.example.data.audit

import com.example.data.model.MathAuditStatus

data class MathAuditResult(
    val status: MathAuditStatus,
    val issue: String = "",
    val correction: String = ""
) {
    val combinedNote: String
        get() = when {
            status == MathAuditStatus.VALID -> ""
            issue.isNotBlank() && correction.isNotBlank() ->
                "Điểm sai/thiếu: $issue\nPhần bổ sung đúng: $correction"
            issue.isNotBlank() -> "Điểm sai/thiếu: $issue"
            else -> correction
        }
}

private val LOG_EVEN_POWER_REGEX = Regex("log(?:_[a-zA-Z0-9]+)?\\s*\\([^)]*\\^(?:2n|2|4|6|8|2k)|log(?:_[a-zA-Z0-9]+)?\\s*\\([^)]*²")
private val LOG_ABS_REGEX = Regex("\\|[a-zA-Z0-9]+\\|")
private val INTEGRAL_SYMBOL_REGEX = Regex("(?:∫|\\\\int|nguyên hàm)")
private val INTEGRAL_PLUS_C_REGEX = Regex("\\+\\s*c\\b", RegexOption.IGNORE_CASE)
private val INTEGRAL_ONE_OVER_X_REGEX = Regex("(?:∫|\\\\int)\\s*(?:\\(?1/x\\)?|\\\\frac\\{1\\}\\{x\\})\\s*dx", RegexOption.IGNORE_CASE)
private val DEFINITE_INTEGRAL_REGEX = Regex("(?:∫|\\\\int)_|tích phân|cận", RegexOption.IGNORE_CASE)
private val MONOTONIC_DERIV_REGEX = Regex("(?:y'|f'\\(x\\)|đạo hàm)\\s*(?:≥|>=|≤|<=)\\s*0", RegexOption.IGNORE_CASE)
private val DIV_BY_VAR_REGEX = Regex("(?:\\b\\d+|[a-zA-Z])\\s*/\\s*\\(?[a-zA-Z][a-zA-Z0-9+\\-]*\\)?")
private val TAN_WRONG_PERIOD_REGEX = Regex("tan\\s*\\(?x\\)?[^\\n]{0,40}chu kỳ[^\\n]{0,20}(?:2π|2\\s*\\\\pi)", RegexOption.IGNORE_CASE)
private val LOG_SUM_ERROR_REGEX = Regex("log(?:_[a-z0-9]+)?\\s*\\(\\s*([a-z])\\s*\\+\\s*([a-z])\\s*\\)\\s*=\\s*log(?:_[a-z0-9]+)?\\s*\\(?\\1\\)?\\s*\\+\\s*log(?:_[a-z0-9]+)?\\s*\\(?\\2\\)?", RegexOption.IGNORE_CASE)
private val BINOMIAL_ERROR_REGEX = Regex("\\(\\s*a\\s*\\+\\s*b\\s*\\)\\s*(?:\\^2|²)\\s*=\\s*a\\s*(?:\\^2|²)\\s*\\+\\s*b\\s*(?:\\^2|²)(?!\\s*\\+\\s*2)", RegexOption.IGNORE_CASE)
private val SQRT_VAR_REGEX = Regex("(?:√|\\\\sqrt)\\s*\\(?[a-zA-Z][a-zA-Z0-9+\\-]*\\)?")
private val LOG_BASE_REGEX = Regex("log_a\\s*\\(", RegexOption.IGNORE_CASE)
private val LN_VAR_REGEX = Regex("\\bln\\s*\\(\\s*[a-zA-Z][^)]*\\)", RegexOption.IGNORE_CASE)

object MathAuditChecker {

    fun audit(verbatimFront: String, verbatimBack: String): MathAuditResult {
        val combined = "$verbatimFront\n$verbatimBack"
        val lower = combined.lowercase()
        val issues = mutableListOf<String>()
        val corrections = mutableListOf<String>()
        var hasHardError = false

        if (LOG_SUM_ERROR_REGEX.containsMatchIn(combined)) {
            hasHardError = true
            issues += "Biến đổi sai log_a(x + y) = log_a(x) + log_a(y)."
            corrections += "Chỉ đúng với tích: log_a(x·y) = log_a(x) + log_a(y) (với a>0, a≠1, x>0, y>0)."
        }

        if (BINOMIAL_ERROR_REGEX.containsMatchIn(combined)) {
            hasHardError = true
            issues += "Hằng đẳng thức (a + b)² thiếu hạng tử 2ab."
            corrections += "(a + b)² = a² + 2ab + b²."
        }

        if (TAN_WRONG_PERIOD_REGEX.containsMatchIn(combined) && !lower.contains("không phải 2π") && !lower.contains("nhầm thành 2π")) {
            hasHardError = true
            issues += "Ghi sai chu kỳ nhỏ nhất của y = tan(x) là 2π."
            corrections += "Chu kỳ tuần hoàn nhỏ nhất của tan(x) và cot(x) là T = π (với x ≠ π/2 + kπ cho tan)."
        }

        if (INTEGRAL_ONE_OVER_X_REGEX.containsMatchIn(combined) && lower.contains("ln") && !LOG_ABS_REGEX.containsMatchIn(combined)) {
            hasHardError = true
            issues += "Nguyên hàm ∫(1/x)dx viết ln(x) thiếu dấu giá trị tuyệt đối |x|."
            corrections += "∫(1/x)dx = ln|x| + C trên các khoảng không chứa 0."
        }

        if (LOG_EVEN_POWER_REGEX.containsMatchIn(combined) &&
            !LOG_ABS_REGEX.containsMatchIn(verbatimBack) &&
            !lower.contains("x > 0") &&
            !lower.contains("x>0")
        ) {
            issues += "Hạ số mũ chẵn trong logarit chưa đặt trị tuyệt đối |x| hoặc điều kiện x > 0."
            corrections += "log_a(x^(2n)) = 2n·log_a|x| (với a > 0, a ≠ 1, x ≠ 0)."
        }

        if (INTEGRAL_SYMBOL_REGEX.containsMatchIn(combined) &&
            !DEFINITE_INTEGRAL_REGEX.containsMatchIn(combined) &&
            !INTEGRAL_PLUS_C_REGEX.containsMatchIn(verbatimBack) &&
            verbatimBack.contains("=")
        ) {
            issues += "Công thức nguyên hàm có thể thiếu hằng số tích phân + C."
            corrections += "Bổ sung '+ C' (C ∈ ℝ) vào kết quả nguyên hàm bất định."
        }

        if (MONOTONIC_DERIV_REGEX.containsMatchIn(combined) &&
            (lower.contains("đồng biến") || lower.contains("nghịch biến")) &&
            !lower.contains("hữu hạn") &&
            !lower.contains("≡ 0") &&
            !lower.contains("hàm hằng")
        ) {
            issues += "Xét đơn điệu với y' ≥ 0 (hoặc ≤ 0) chưa nêu rõ điều kiện dấu '=' chỉ tại hữu hạn điểm."
            corrections += "Bổ sung: dấu '=' chỉ xảy ra tại hữu hạn điểm trên khoảng K (tránh y' ≡ 0 làm hàm thành hàm hằng)."
        }

        if (lower.contains("tan(") || lower.contains("tan x")) {
            if (!lower.contains("cos") && !lower.contains("π/2") && !lower.contains("≠")) {
                issues += "Chưa ghi điều kiện xác định của hàm tan(x)."
                corrections += "Điều kiện xác định: cos(x) ≠ 0 ⇔ x ≠ π/2 + kπ (k ∈ ℤ)."
            }
        }

        if (lower.contains("cot(") || lower.contains("cot x")) {
            if (!lower.contains("sin") && !lower.contains("kπ") && !lower.contains("≠")) {
                issues += "Chưa ghi điều kiện xác định của hàm cot(x)."
                corrections += "Điều kiện xác định: sin(x) ≠ 0 ⇔ x ≠ kπ (k ∈ ℤ)."
            }
        }

        if (DIV_BY_VAR_REGEX.containsMatchIn(verbatimBack) &&
            !INTEGRAL_ONE_OVER_X_REGEX.containsMatchIn(combined) &&
            !combined.contains("≠") && !lower.contains("!= 0") && !lower.contains("khác 0") &&
            !lower.contains("mẫu")
        ) {
            issues += "Biểu thức có phân thức chứa biến nhưng chưa nêu điều kiện mẫu thức ≠ 0."
            corrections += "Kiểm tra và bổ sung điều kiện mẫu thức khác 0 trên tập xác định."
        }

        if (SQRT_VAR_REGEX.containsMatchIn(verbatimBack) &&
            !combined.contains("≥") && !combined.contains(">=") && !lower.contains("không âm")
        ) {
            issues += "Biểu thức chứa căn bậc hai chưa nêu điều kiện biểu thức trong căn ≥ 0."
            corrections += "Bổ sung điều kiện dưới dấu căn ≥ 0 (với căn ở mẫu cần > 0)."
        }

        if (LOG_BASE_REGEX.containsMatchIn(combined) &&
            !lower.contains("a > 0") && !lower.contains("a>0") && !lower.contains("≠ 1") && !lower.contains("!= 1")
        ) {
            issues += "Biểu thức chứa log_a(...) nhưng thiếu điều kiện cơ số."
            corrections += "Bổ sung điều kiện cơ số: a > 0, a ≠ 1."
        }

        if (LN_VAR_REGEX.containsMatchIn(verbatimBack) &&
            !LOG_ABS_REGEX.containsMatchIn(verbatimBack) &&
            !lower.contains("> 0") && !lower.contains(">0")
        ) {
            issues += "Biểu thức chứa ln(...) chưa ghi điều kiện biểu thức trong logarit > 0."
            corrections += "Đặt điều kiện biểu thức trong ln(...) > 0."
        }

        return when {
            hasHardError -> MathAuditResult(
                status = MathAuditStatus.ERROR_DETECTED,
                issue = issues.distinct().joinToString(" • "),
                correction = corrections.distinct().joinToString(" • ")
            )
            issues.isNotEmpty() -> MathAuditResult(
                status = MathAuditStatus.MISSING_CONDITION,
                issue = issues.distinct().joinToString(" • "),
                correction = corrections.distinct().joinToString(" • ")
            )
            else -> MathAuditResult(status = MathAuditStatus.VALID)
        }
    }

    fun merge(local: MathAuditResult, aiStatus: MathAuditStatus, aiIssue: String, aiCorrection: String): MathAuditResult {
        if (aiStatus == MathAuditStatus.VALID && aiIssue.isBlank() && aiCorrection.isBlank()) {
            return local
        }
        if (local.status == MathAuditStatus.VALID) {
            return MathAuditResult(
                status = aiStatus,
                issue = aiIssue.trim(),
                correction = aiCorrection.trim()
            )
        }
        val mergedStatus = if (local.status == MathAuditStatus.ERROR_DETECTED || aiStatus == MathAuditStatus.ERROR_DETECTED) {
            MathAuditStatus.ERROR_DETECTED
        } else {
            MathAuditStatus.MISSING_CONDITION
        }
        val mergedIssue = listOf(aiIssue.trim(), local.issue.trim()).filter { it.isNotBlank() }.distinct().joinToString(" • ")
        val mergedCorrection = listOf(aiCorrection.trim(), local.correction.trim()).filter { it.isNotBlank() }.distinct().joinToString(" • ")
        return MathAuditResult(mergedStatus, mergedIssue, mergedCorrection)
    }
}

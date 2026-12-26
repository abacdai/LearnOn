package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.MathMonoFontFamily

private val FRAC_REGEX = Regex("\\\\frac\\{([^{}]+)\\}\\{([^{}]+)\\}")
private val SQRT_REGEX = Regex("\\\\sqrt\\{([^{}]+)\\}")
private val LR_REGEX = Regex("\\\\left|\\\\right")
private val SUP_BRACE_REGEX = Regex("\\^\\{([^{}]+)\\}")
private val SUB_BRACE_REGEX = Regex("_\\{([^{}]+)\\}")
private val MATH_TOKEN_REGEX = Regex(
    "([∫∑√∞≤≥≠≡±·×⇒⇔→∀∃∈∉ℝℤℕΔαβγθπφ²³]|f'\\(x\\)|y'|log_[a-zA-Z0-9]+|ln\\|[^|]+\\|)"
)

private val LATEX_REPLACEMENTS = listOf(
    "\\infty" to "∞",
    "\\int" to "∫",
    "\\sum" to "∑",
    "\\lim" to "lim",
    "\\leq" to "≤",
    "\\le" to "≤",
    "\\geq" to "≥",
    "\\ge" to "≥",
    "\\neq" to "≠",
    "\\equiv" to "≡",
    "\\pm" to "±",
    "\\cdot" to "·",
    "\\times" to "×",
    "\\Rightarrow" to "⇒",
    "\\Leftrightarrow" to "⇔",
    "\\rightarrow" to "→",
    "\\to" to "→",
    "\\forall" to "∀",
    "\\exists" to "∃",
    "\\in" to "∈",
    "\\notin" to "∉",
    "\\mathbb{R}" to "ℝ",
    "\\mathbb{Z}" to "ℤ",
    "\\mathbb{N}" to "ℕ",
    "\\Delta" to "Δ",
    "\\alpha" to "α",
    "\\beta" to "β",
    "\\gamma" to "γ",
    "\\theta" to "θ",
    "\\pi" to "π",
    "\\varphi" to "φ",
    "\\phi" to "φ",
    "\\^2" to "²",
    "^2" to "²",
    "^3" to "³"
)

fun formatMathDisplay(raw: String): String {
    var s = raw
    var prev = ""
    while (prev != s) {
        prev = s
        s = FRAC_REGEX.replace(s) { "(${it.groupValues[1]})/(${it.groupValues[2]})" }
    }
    s = SQRT_REGEX.replace(s) { "√(${it.groupValues[1]})" }
    s = LR_REGEX.replace(s, "")
    for ((k, v) in LATEX_REPLACEMENTS) {
        if (s.contains(k)) s = s.replace(k, v)
    }
    s = SUP_BRACE_REGEX.replace(s) { "^(${it.groupValues[1]})" }
    s = SUB_BRACE_REGEX.replace(s) { "_${it.groupValues[1]}" }
    return s.replace("$$", "").replace("$", "").trim()
}

@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val accentColor = MaterialTheme.colorScheme.secondary
    val annotated: AnnotatedString = remember(text, accentColor) {
        val display = formatMathDisplay(text)
        buildAnnotatedString {
            var cursor = 0
            for (match in MATH_TOKEN_REGEX.findAll(display)) {
                if (match.range.first > cursor) append(display.substring(cursor, match.range.first))
                val start = length
                append(match.value)
                addStyle(
                    SpanStyle(
                        fontFamily = MathMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    ),
                    start,
                    length
                )
                cursor = match.range.last + 1
            }
            if (cursor < display.length) append(display.substring(cursor))
        }
    }

    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow
    )
}

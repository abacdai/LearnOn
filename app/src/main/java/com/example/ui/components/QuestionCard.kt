package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.QuestionPayload
import com.example.data.model.StudyCardEntity
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketGreenSoft
import com.example.ui.theme.BucketRed
import com.example.ui.theme.BucketRedSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.GlassCardFillLight
import com.example.ui.theme.MathMonoFontFamily
import com.example.ui.theme.OliveUmberDark
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PeachSoft
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.SurfaceFillSubtle
import com.example.ui.theme.TextOnOliveSecondary

@Composable
fun QuestionCard(
    card: StudyCardEntity,
    onResult: (isCorrect: Boolean) -> Unit,
    onOpenCitation: (StudyCardEntity) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val payload = card.questionPayload
    if (!card.isGroundedVerified || payload == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = PeachSoft,
            border = BorderStroke(1.dp, PeachChampagne.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = PeachChampagne)
                    Text("Thiếu dữ liệu trong tài liệu gốc", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                }
                Text(
                    text = card.missingDataNote.ifBlank {
                        "Không tự sinh câu hỏi khi nguồn gốc chưa đủ công thức/đáp án. Chạm để bổ sung tay hoặc chụp thêm ảnh nguồn."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextOnOliveSecondary
                )
                OutlinedButton(
                    onClick = { onOpenCitation(card) },
                    border = BorderStroke(1.dp, PeachChampagne),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.testTag("needs_review_open_button")
                ) {
                    Text("Mở & bổ sung nguồn gốc", color = PeachChampagne)
                }
            }
        }
        return
    }

    var answered by remember(card.cardId) { mutableStateOf(false) }
    var wasCorrect by remember(card.cardId) { mutableStateOf(false) }
    var showHint by remember(card.cardId) { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppCornerShape,
        color = if (compact) Color(0xFF1A1713) else SurfaceElevated,
        shadowElevation = if (compact) 6.dp else 10.dp
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = PeachSoft) {
                    Text(
                        text = card.parsedQuestionType.displayLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = PeachChampagne,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenCitation(card) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("citation_badge_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.VerifiedUser, contentDescription = "Xem nguồn", tint = BucketGreen, modifier = Modifier.size(14.dp))
                    Text(card.sourceRef.take(20), style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                }
            }

            when (payload) {
                is QuestionPayload.TrueFalse -> TrueFalseBody(
                    payload = payload,
                    answered = answered,
                    onSubmit = { choice ->
                        wasCorrect = choice == payload.isTrue
                        answered = true
                        onResult(wasCorrect)
                    }
                )
                is QuestionPayload.MultiSelect -> MultiSelectBody(
                    payload = payload,
                    answered = answered,
                    onSubmit = { selected ->
                        wasCorrect = selected.sorted() == payload.correctIndices.sorted()
                        answered = true
                        onResult(wasCorrect)
                    }
                )
                is QuestionPayload.FillBlank -> FillBlankBody(
                    payload = payload,
                    answered = answered,
                    showHint = showHint,
                    onToggleHint = { showHint = !showHint },
                    onSubmit = { typed ->
                        val normTyped = normalizeMathInput(typed)
                        wasCorrect = payload.expectedAnswers.any { normalizeMathInput(it) == normTyped }
                        answered = true
                        onResult(wasCorrect)
                    }
                )
            }

            AnimatedVisibility(visible = answered) {
                val bg = if (wasCorrect) BucketGreenSoft else BucketRedSoft
                val fg = if (wasCorrect) BucketGreen else BucketRed
                val explanation = when (payload) {
                    is QuestionPayload.TrueFalse -> payload.explanationFromSource
                    is QuestionPayload.MultiSelect -> payload.explanationFromSource
                    is QuestionPayload.FillBlank -> "Đáp án gốc: ${payload.expectedAnswers.firstOrNull().orEmpty()}\n${card.backText}"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (wasCorrect) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (wasCorrect) "Chính xác • Khớp tài liệu gốc" else "Sai bẫy / Chưa khớp nguồn gốc",
                                style = MaterialTheme.typography.titleSmall,
                                color = fg
                            )
                        }
                        MathText(explanation, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrueFalseBody(
    payload: QuestionPayload.TrueFalse,
    answered: Boolean,
    onSubmit: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(payload.trapTag, style = MaterialTheme.typography.labelMedium, color = PeachChampagne)
        MathText(
            text = payload.statement,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = PureWhite
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onSubmit(true) },
                enabled = !answered,
                colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                shape = AppCornerShape,
                modifier = Modifier.weight(1f).height(50.dp).testTag("tf_true_button")
            ) {
                Text("ĐÚNG", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = { onSubmit(false) },
                enabled = !answered,
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                shape = AppCornerShape,
                modifier = Modifier.weight(1f).height(50.dp).testTag("tf_false_button")
            ) {
                Text("SAI", fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun MultiSelectBody(
    payload: QuestionPayload.MultiSelect,
    answered: Boolean,
    onSubmit: (List<Int>) -> Unit
) {
    val selected = remember(payload.prompt) { mutableStateListOf<Int>() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MathText(
            text = payload.prompt,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = PureWhite
        )
        payload.options.forEachIndexed { idx, opt ->
            val checked = idx in selected
            Surface(
                shape = AppCornerShape,
                color = if (checked) PeachSoft else SurfaceFillSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !answered) {
                        if (checked) selected.remove(idx) else selected.add(idx)
                    }
                    .testTag("multiselect_option_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        enabled = !answered,
                        colors = CheckboxDefaults.colors(
                            checkedColor = PeachChampagne,
                            checkmarkColor = PureBlack,
                            uncheckedColor = TextOnOliveSecondary
                        ),
                        onCheckedChange = {
                            if (it) {
                                if (idx !in selected) selected.add(idx)
                            } else {
                                selected.remove(idx)
                            }
                        }
                    )
                    MathText(opt, style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.weight(1f))
                }
            }
        }
        Button(
            onClick = { onSubmit(selected.toList()) },
            enabled = !answered && selected.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
            shape = RoundedCornerShape(30.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("multiselect_submit_button")
        ) {
            Text("Kiểm tra (${selected.size} đã chọn)", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FillBlankBody(
    payload: QuestionPayload.FillBlank,
    answered: Boolean,
    showHint: Boolean,
    onToggleHint: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var input by remember(payload.prompt) { mutableStateOf("") }
    val mathKeys = listOf(
        "∫", "√", "π", "∞", "≤", "≥", "≠", "≡", "±", "|x|",
        "^2", "^n", "log_a", "ln", "sin", "cos", "tan", "+C", "(", ")", "/"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MathText(
            text = payload.prompt,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = PureWhite
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            enabled = !answered,
            singleLine = true,
            label = { Text(payload.formatLabel) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = MathMonoFontFamily, color = PureWhite),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("fill_blank_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            mathKeys.forEach { sym ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OliveUmberDark.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clickable(enabled = !answered) { input += sym }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                        Text(sym, style = MaterialTheme.typography.labelSmall, color = PeachChampagne)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (payload.hintFromSource.isNotBlank()) {
                TextButton(
                    onClick = onToggleHint,
                    modifier = Modifier.testTag("fill_blank_hint_button")
                ) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = PeachChampagne, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showHint) "Ẩn gợi ý" else "Gợi ý gốc", color = PeachChampagne)
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Button(
                onClick = { onSubmit(input) },
                enabled = !answered && input.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.height(48.dp).testTag("fill_blank_submit_button")
            ) {
                Text("Đối chiếu nguồn", fontWeight = FontWeight.Bold)
            }
        }

        AnimatedVisibility(visible = showHint && payload.hintFromSource.isNotBlank()) {
            Surface(shape = RoundedCornerShape(14.dp), color = PeachSoft, modifier = Modifier.fillMaxWidth()) {
                MathText(
                    text = payload.hintFromSource,
                    style = MaterialTheme.typography.bodySmall,
                    color = PeachChampagne,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

internal fun normalizeMathInput(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        when (ch) {
            ' ', '\t', '\n', '\r', '*', '·', '(', ')' -> Unit
            '−' -> sb.append('-')
            '²' -> sb.append("^2")
            else -> sb.append(ch.lowercaseChar())
        }
    }
    return sb.toString()
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyCardEntity
import com.example.data.srs.BridgeSession
import com.example.data.srs.ReviewGrade
import com.example.ui.AnchorMainUiState
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.MathAuditWarningCard
import com.example.ui.components.MathText
import com.example.ui.components.QuestionCard
import com.example.ui.components.RulerSliderBar
import com.example.ui.components.ScratchpadCanvas
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketRed
import com.example.ui.theme.BucketRedSoft
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardFill
import com.example.ui.theme.GlassCardFillLight
import com.example.ui.theme.MathMonoFontFamily
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PeachSoft
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.SurfaceFillSubtle
import com.example.ui.theme.TextOnOliveSecondary
import com.example.ui.theme.TextSectionTitle
import kotlinx.coroutines.delay

@Composable
fun BridgeStudyScreen(
    uiState: AnchorMainUiState,
    activeSession: BridgeSession?,
    onStartSession: () -> Unit,
    onGradeCard: (StudyCardEntity, ReviewGrade) -> Unit,
    onSaveErrorLog: (StudyCardEntity, String, String, String) -> Unit,
    onDeleteErrorLog: (Long) -> Unit,
    onCompleteSession: () -> Unit,
    onOpenCitation: (StudyCardEntity) -> Unit,
    onGoSources: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.cards.size) {
        if (activeSession == null && uiState.cards.isNotEmpty()) onStartSession()
    }

    if (uiState.cards.isEmpty() || activeSession == null) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassSurfaceCard(cornerRadius = 30) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.AutoStories, contentDescription = null, tint = PeachChampagne, modifier = Modifier.size(40.dp))
                    Text("Chưa có bộ thẻ để học 3-Cầu", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text(
                        "Nạp file PDF, DOCX, TXT/Markdown hoặc chụp ảnh vở để tạo phiên Retrieval + Derivation bám sát 100% nguyên văn nguồn.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextOnOliveSecondary
                    )
                    Button(
                        onClick = onGoSources,
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Đến trang Nạp nguồn", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    var bridgeStep by remember { mutableIntStateOf(1) }
    var cardIndex by remember { mutableIntStateOf(0) }
    val bridge1Cards = activeSession.bridge1Cards
    val currentCard = bridge1Cards[cardIndex.mod(bridge1Cards.size)]

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BridgeStepPill("Cầu 1 • 3p", "Sơ đồ 30s", bridgeStep == 1, { bridgeStep = 1 }, Modifier.weight(1f).testTag("bridge_tab_1"))
            BridgeStepPill("Cầu 2 • 15p", "3 câu nén", bridgeStep == 2, { bridgeStep = 2 }, Modifier.weight(1f).testTag("bridge_tab_2"))
            BridgeStepPill("Cầu 3 • 5p", "Nhật ký lỗi", bridgeStep == 3, { bridgeStep = 3 }, Modifier.weight(1f).testTag("bridge_tab_3"))
        }

        when (bridgeStep) {
            1 -> BridgeOneView(
                cards = bridge1Cards,
                cardIndex = cardIndex,
                onGrade = { card, grade ->
                    onGradeCard(card, grade)
                    if (cardIndex + 1 < bridge1Cards.size) cardIndex++ else bridgeStep = 2
                },
                onOpenCitation = onOpenCitation,
                onAdvanceBridge = { bridgeStep = 2 }
            )
            2 -> BridgeTwoView(
                quizCards = activeSession.bridge2QuizCards,
                onGrade = onGradeCard,
                onOpenCitation = onOpenCitation,
                onAdvanceBridge = { bridgeStep = 3 }
            )
            else -> BridgeThreeView(
                currentCard = currentCard,
                allLogs = uiState.errorLogs,
                onSaveLog = onSaveErrorLog,
                onDeleteLog = onDeleteErrorLog,
                onCompleteSession = {
                    onCompleteSession()
                    bridgeStep = 1
                    cardIndex = 0
                    onStartSession()
                }
            )
        }
    }
}

@Composable
private fun BridgeStepPill(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = AppCornerShape,
        color = if (selected) PureWhite else SurfaceFillSubtle,
        modifier = modifier.height(54.dp).clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = if (selected) PureBlack else TextSectionTitle)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = if (selected) Color(0xFF4F4A3C) else TextOnOliveSecondary)
        }
    }
}

@Composable
private fun BridgeOneView(
    cards: List<StudyCardEntity>,
    cardIndex: Int,
    onGrade: (StudyCardEntity, ReviewGrade) -> Unit,
    onOpenCitation: (StudyCardEntity) -> Unit,
    onAdvanceBridge: () -> Unit
) {
    val card = cards[cardIndex.mod(cards.size)]
    var secondsLeft by remember(card.cardId) { mutableIntStateOf(30) }
    var timerRunning by remember(card.cardId) { mutableStateOf(true) }
    var showHint by remember(card.cardId) { mutableStateOf(false) }
    var showBack by remember(card.cardId) { mutableStateOf(false) }

    LaunchedEffect(card.cardId, timerRunning) {
        if (timerRunning) {
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft--
            }
            timerRunning = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cụm thẻ ${cardIndex + 1}/${cards.size} • ${card.topic}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clickable {
                                secondsLeft = 30
                                timerRunning = true
                            }
                            .padding(4.dp)
                    ) {
                        Icon(Icons.Outlined.Timer, contentDescription = "Đặt lại 30s", tint = if (secondsLeft <= 5) BucketRed else PeachChampagne, modifier = Modifier.size(18.dp))
                        Text("${secondsLeft}s", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MathMonoFontFamily), color = if (secondsLeft <= 5) BucketRed else PeachChampagne)
                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = TextOnOliveSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                RulerSliderBar(
                    progress = (secondsLeft / 30f).coerceIn(0.08f, 1f),
                    onProgressChange = { frac ->
                        secondsLeft = (frac * 30).toInt().coerceIn(5, 30)
                        timerRunning = true
                    }
                )
            }
        }

        item {
            GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(16.dp), color = PeachSoft) {
                            Text("CÂU HỎI MỎ NEO • 30 GIÂY", style = MaterialTheme.typography.labelSmall, color = PeachChampagne, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Row(
                            modifier = Modifier.clickable { onOpenCitation(card) }.padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = BucketGreen, modifier = Modifier.size(14.dp))
                            Text("Nguồn", style = MaterialTheme.typography.labelSmall, color = BucketGreen)
                        }
                    }

                    MathText(card.anchorQuestion, style = MaterialTheme.typography.headlineSmall, color = PureWhite)

                    if (card.frontText.isNotBlank() && card.frontText != card.anchorQuestion) {
                        MathText(card.frontText, style = MaterialTheme.typography.bodyMedium, color = TextOnOliveSecondary)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showHint = !showHint },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                            shape = AppCornerShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("bridge1_hint_button")
                        ) {
                            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = PureWhite.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showHint) "Ẩn gợi ý" else "Gợi ý gốc")
                        }
                        Button(
                            onClick = { showBack = !showBack },
                            colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                            shape = AppCornerShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("bridge1_reveal_button")
                        ) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showBack) "Ẩn mặt sau" else "Xem mặt sau", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    AnimatedVisibility(visible = showHint) {
                        Surface(shape = RoundedCornerShape(16.dp), color = PeachSoft, modifier = Modifier.fillMaxWidth()) {
                            MathText(
                                card.hintText.ifBlank { card.trapNote.ifBlank { "Tài liệu gốc không kèm gợi ý riêng." } },
                                style = MaterialTheme.typography.bodyMedium,
                                color = PeachChampagne,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showBack) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = GlassCardFillLight,
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Mặt sau nguyên văn (${card.effectiveSourceFileName})", style = MaterialTheme.typography.labelSmall, color = PeachChampagne)
                                    MathText(card.effectiveVerbatimBack.ifBlank { "Thiếu dữ liệu trong tài liệu gốc." }, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                                    if (card.trapNote.isNotBlank() && !card.hasMathAuditWarning) {
                                        Surface(shape = RoundedCornerShape(12.dp), color = BucketRedSoft) {
                                            MathText("Bẫy: ${card.trapNote}", style = MaterialTheme.typography.bodySmall, color = PureWhite, modifier = Modifier.padding(8.dp))
                                        }
                                    }
                                }
                            }
                            if (card.hasMathAuditWarning) {
                                MathAuditWarningCard(
                                    status = card.parsedMathAuditStatus,
                                    issue = card.mathAuditIssue,
                                    correction = card.mathAuditCorrection
                                )
                            }
                        }
                    }
                }
            }
        }

        item { ScratchpadCanvas(label = "Sơ đồ & nháp tự suy lại", heightDp = 175) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tự xếp rổ sau khi suy dẫn:", style = MaterialTheme.typography.titleSmall, color = TextOnOliveSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onGrade(card, ReviewGrade.FORGOT_OR_TRAP) },
                        colors = ButtonDefaults.buttonColors(containerColor = BucketRed, contentColor = PureBlack),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(54.dp).testTag("grade_red_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rổ Đỏ", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("1–3 ngày", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = { onGrade(card, ReviewGrade.RECALLED_SLOW) },
                        colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(54.dp).testTag("grade_yellow_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rổ Vàng", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("5–7 ngày", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = { onGrade(card, ReviewGrade.DERIVED_CLEAN) },
                        colors = ButtonDefaults.buttonColors(containerColor = BucketGreen, contentColor = PureBlack),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).height(54.dp).testTag("grade_green_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rổ Xanh", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("14–21 ngày", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Button(
                    onClick = onAdvanceBridge,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                    shape = AppCornerShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Sang Cầu 2: Làm 3 câu nén từ nguồn")
                }
            }
        }
    }
}

@Composable
private fun BridgeTwoView(
    quizCards: List<StudyCardEntity>,
    onGrade: (StudyCardEntity, ReviewGrade) -> Unit,
    onOpenCitation: (StudyCardEntity) -> Unit,
    onAdvanceBridge: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Cầu 2 • 3 câu nén từ nguồn", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
                Text(
                    "Chỉ Đúng/Sai, Nhiều lựa chọn & Tự điền — không có trắc nghiệm A/B/C/D.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextOnOliveSecondary
                )
            }
        }

        items(quizCards, key = { it.cardId }) { qCard ->
            QuestionCard(
                card = qCard,
                onResult = { ok -> onGrade(qCard, if (ok) ReviewGrade.DERIVED_CLEAN else ReviewGrade.FORGOT_OR_TRAP) },
                onOpenCitation = onOpenCitation
            )
        }

        item {
            Button(
                onClick = onAdvanceBridge,
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("bridge2_next_button")
            ) {
                Text("Sang Cầu 3: Ghi nhật ký lỗi 1 dòng", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BridgeThreeView(
    currentCard: StudyCardEntity,
    allLogs: List<com.example.data.model.ErrorLogEntity>,
    onSaveLog: (StudyCardEntity, String, String, String) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onCompleteSession: () -> Unit
) {
    var forgotWhat by remember { mutableStateOf("") }
    var whyForgot by remember { mutableStateOf("") }
    var signalCue by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nhật ký lỗi 1 dòng", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text("Thẻ: ${currentCard.title} (${currentCard.sourceRef})", style = MaterialTheme.typography.labelSmall, color = PeachChampagne)
                    OutlinedTextField(
                        value = forgotWhat,
                        onValueChange = { forgotWhat = it },
                        label = { Text("Quên gì?") },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("error_log_forgot_input")
                    )
                    OutlinedTextField(
                        value = whyForgot,
                        onValueChange = { whyForgot = it },
                        label = { Text("Tại sao quên?") },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = signalCue,
                        onValueChange = { signalCue = it },
                        label = { Text("Dấu hiệu nhận biết khi gặp bài") },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                onSaveLog(currentCard, forgotWhat, whyForgot, signalCue)
                                forgotWhat = ""; whyForgot = ""; signalCue = ""
                            },
                            enabled = forgotWhat.isNotBlank(),
                            border = BorderStroke(1.dp, PeachChampagne),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("error_log_save_button")
                        ) {
                            Text("Lưu nhật ký", color = PeachChampagne)
                        }
                        Button(
                            onClick = onCompleteSession,
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("bridge_complete_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hoàn tất", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (allLogs.isNotEmpty()) {
            item { Text("Lịch sử lỗi đã ghi (${allLogs.size})", style = MaterialTheme.typography.titleMedium, color = PureWhite) }
            items(allLogs, key = { it.id }) { log ->
                GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(log.cardTitle, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("• Quên: ${log.forgotWhat}", style = MaterialTheme.typography.bodySmall, color = TextOnOliveSecondary)
                            if (log.whyForgot.isNotBlank()) Text("• Lý do: ${log.whyForgot}", style = MaterialTheme.typography.bodySmall, color = TextOnOliveSecondary)
                            if (log.signalCue.isNotBlank()) Text("• Dấu hiệu: ${log.signalCue}", style = MaterialTheme.typography.bodySmall, color = PeachChampagne)
                            Text(log.sourceRef, style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                        }
                        IconButton(onClick = { onDeleteLog(log.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa dòng lỗi", tint = BucketRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

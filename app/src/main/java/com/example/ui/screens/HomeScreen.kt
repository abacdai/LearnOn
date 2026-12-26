package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Bucket
import com.example.data.model.MathTopics
import com.example.data.model.StudyCardEntity
import com.example.ui.AnchorMainUiState
import com.example.ui.components.GlassPillToggle
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.MathText
import com.example.ui.components.RulerSliderBar
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketRed
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceElevatedHigh
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.SurfaceFillSubtle
import com.example.ui.theme.TextOnOliveSecondary
import com.example.ui.theme.TextSectionTitle
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: AnchorMainUiState,
    onStartBridge: (String?) -> Unit,
    onGoSources: () -> Unit,
    onGoCapture: () -> Unit,
    onLoadDemoDeck: () -> Unit,
    onOpenPill: () -> Unit,
    onTogglePill: (Boolean) -> Unit,
    onOpenWelcome: () -> Unit,
    onOpenCardCitation: (StudyCardEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = uiState.stats
    val topics = remember { listOf("Tất cả") + MathTopics.all }
    var selectedTopic by remember { mutableStateOf("Tất cả") }
    var selectedScene by remember { mutableStateOf(0) }

    val topicCards = remember(uiState.cards, selectedTopic) {
        if (selectedTopic == "Tất cả") uiState.cards
        else uiState.cards.filter { it.topic == selectedTopic }
    }
    val masteryRatio = remember(stats) {
        if (stats.totalCards == 0) 0.25f
        else ((stats.greenCount * 1f + stats.yellowCount * 0.55f + stats.redCount * 0.15f) / stats.totalCards).coerceIn(0.08f, 1f)
    }
    var sliderValue by remember(masteryRatio) { mutableFloatStateOf(masteryRatio) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.clickable { onOpenWelcome() }
                ) {
                    Surface(
                        shape = AppCornerShape,
                        color = SurfaceFillMedium,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Anchor,
                                contentDescription = "AnchorStudy",
                                tint = PureWhite.copy(alpha = 0.9f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "AnchorStudy",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PureWhite
                        )
                        Text(
                            "Ôn thi đa môn bám nguồn",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextOnOliveSecondary
                        )
                    }
                }

                Surface(
                    shape = AppCornerShape,
                    color = SurfaceFillMedium,
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, AppCornerShape, ambientColor = PureBlack.copy(alpha = 0.4f))
                        .clickable { onOpenPill() }
                        .testTag("home_quick_pill")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = "Mở Pill ôn nhanh",
                            tint = PureWhite.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chọn Chủ Đề\nÔn Tập",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureWhite
                )
                Surface(
                    shape = AppCornerShape,
                    color = SurfaceFillMedium,
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(8.dp, AppCornerShape, ambientColor = PureBlack.copy(alpha = 0.4f))
                        .clickable { onGoCapture() }
                        .testTag("home_quick_ocr")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.CameraAlt,
                            contentDescription = "Quét ảnh OCR",
                            tint = PureWhite.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                topics.forEach { topic ->
                    val active = selectedTopic == topic
                    Surface(
                        shape = AppCornerShape,
                        color = if (active) PureWhite else SurfaceFillSubtle,
                        modifier = Modifier
                            .height(48.dp)
                            .shadow(
                                elevation = if (active) 8.dp else 0.dp,
                                shape = AppCornerShape,
                                ambientColor = PureBlack.copy(alpha = 0.35f)
                            )
                            .clickable { selectedTopic = topic }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = topic,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (active) PureBlack else TextSectionTitle
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Chế độ học",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextSectionTitle
                )
                GlassSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = SurfaceElevated,
                    elevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModeActionCell(
                            icon = Icons.Outlined.AutoStories,
                            label = "3-Cầu",
                            active = selectedScene == 0,
                            onClick = {
                                selectedScene = 0
                                onStartBridge(if (selectedTopic == "Tất cả") null else selectedTopic)
                            },
                            modifier = Modifier.weight(1f).testTag("home_start_bridge_button")
                        )
                        VerticalModeDivider()
                        ModeActionCell(
                            icon = Icons.Outlined.Timer,
                            label = "30s Suy",
                            active = selectedScene == 1,
                            onClick = {
                                selectedScene = 1
                                if (stats.totalCards > 0) {
                                    onStartBridge(if (selectedTopic == "Tất cả") null else selectedTopic)
                                } else {
                                    onGoSources()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VerticalModeDivider()
                        ModeActionCell(
                            icon = Icons.Outlined.CameraAlt,
                            label = "Quét OCR",
                            active = selectedScene == 2,
                            onClick = {
                                selectedScene = 2
                                onGoCapture()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VerticalModeDivider()
                        ModeActionCell(
                            icon = Icons.Outlined.FileUpload,
                            label = "Nạp nguồn",
                            active = selectedScene == 3,
                            onClick = {
                                selectedScene = 3
                                onGoSources()
                            },
                            modifier = Modifier.weight(1f).testTag("home_quick_import")
                        )
                    }
                }
            }
        }

        item {
            val activeCard = topicCards.firstOrNull()
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (stats.totalCards > 0) "${stats.dueNowCount} Thẻ đến hạn" else "0 Thẻ nguồn",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextSectionTitle
                )

                GlassSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = SurfaceElevated,
                    elevation = 14.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = AppCornerShape,
                                color = SurfaceFillMedium,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable {
                                        if (activeCard != null) onOpenCardCitation(activeCard) else onGoSources()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Layers,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (activeCard != null) onOpenCardCitation(activeCard) else onGoSources()
                                    },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = activeCard?.title ?: "Chưa có thẻ nguồn",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeCard?.effectiveSourceFileName ?: "Nhấn để nạp PDF/DOCX/TXT hoặc chụp OCR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextOnOliveSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            GlassPillToggle(
                                checked = uiState.prefs.floatingPillEnabled,
                                onCheckedChange = onTogglePill
                            )
                        }

                        HorizontalDivider(color = SurfaceDivider, thickness = 1.dp)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tiến độ ghi nhớ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextOnOliveSecondary
                                )
                                Text(
                                    text = "${(sliderValue * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite.copy(alpha = 0.90f)
                                )
                            }

                            RulerSliderBar(
                                progress = sliderValue,
                                onProgressChange = { sliderValue = it }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BucketDotStat(BucketRed, "Đỏ: ${stats.redCount}")
                                BucketDotStat(PeachChampagne, "Vàng: ${stats.yellowCount}")
                                BucketDotStat(BucketGreen, "Xanh: ${stats.greenCount}")
                            }
                        }
                    }
                }
            }
        }

        if (stats.totalCards == 0) {
            item {
                GlassSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = SurfaceElevatedHigh,
                    elevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Nguyên văn 100% • Chưa có dữ liệu",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSectionTitle
                        )
                        Text(
                            text = "Không cần tự soạn JSON. Nạp file PDF, DOCX, TXT/Markdown hoặc chụp ảnh trang vở — hệ thống sẽ tự tách thẻ và kiểm lỗi toán học trước khi lưu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextOnOliveSecondary
                        )
                        Button(
                            onClick = onLoadDemoDeck,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PeachChampagne,
                                contentColor = PureBlack
                            ),
                            shape = AppCornerShape,
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("home_load_demo_button")
                        ) {
                            Text(
                                "Duyệt thử tài liệu mẫu (5 thẻ tách sẵn)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        if (stats.mathWarningCount > 0 || stats.needsReviewCount > 0) {
            item {
                GlassSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onGoSources() },
                    fillColor = SurfaceElevatedHigh,
                    elevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = PeachChampagne)
                        val msg = buildList {
                            if (stats.mathWarningCount > 0) add("${stats.mathWarningCount} thẻ có cảnh báo toán học")
                            if (stats.needsReviewCount > 0) add("${stats.needsReviewCount} thẻ thiếu nguồn")
                        }.joinToString(" • ")
                        Text(
                            text = "$msg — chạm để kiểm tra",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSectionTitle,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (topicCards.size > 1) {
            item {
                Text(
                    text = "Mỏ neo tiếp theo",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextSectionTitle
                )
            }
            topicCards.drop(1).take(4).forEach { card ->
                item(key = card.cardId) {
                    GlassSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCardCitation(card) },
                        fillColor = SurfaceElevated,
                        elevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (card.parsedBucket) {
                                            Bucket.RED -> BucketRed
                                            Bucket.YELLOW -> PeachChampagne
                                            Bucket.GREEN -> BucketGreen
                                        }
                                    )
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MathText(
                                    text = card.anchorQuestion,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${card.parsedQuestionType.displayLabel} • ${card.sourceRef}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextOnOliveSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalModeDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(44.dp)
            .background(SurfaceDivider)
    )
}

@Composable
private fun ModeActionCell(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(AppCornerShape)
            .background(if (active) SurfaceFillMedium else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) PureWhite else TextOnOliveSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
            ),
            color = if (active) PureWhite else TextOnOliveSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BucketDotStat(dotColor: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextOnOliveSecondary
        )
    }
}

package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Bucket
import com.example.data.model.MathAuditStatus
import com.example.data.model.MathTopics
import com.example.data.model.StudyCardEntity
import com.example.ui.AnchorMainUiState
import com.example.ui.components.ConceptBlueprintMap
import com.example.ui.components.GlassPillToggle
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.MathText
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketRed
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamTextMuted
import com.example.ui.theme.GlassSheetFill
import com.example.ui.theme.OliveBronzeDeep
import com.example.ui.theme.OliveUmberDark
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceElevatedHigh
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.TextOnOliveSecondary
import com.example.ui.theme.TextSectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesScreen(
    uiState: AnchorMainUiState,
    onImportUri: (Uri, String) -> Unit,
    onLoadDemoDeck: () -> Unit,
    onDeleteSource: (String) -> Unit,
    onSaveManualCard: (String, String, String, String, String, String, String, String) -> Unit,
    onOpenCardCitation: (StudyCardEntity) -> Unit,
    onGoBridge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showManualDialog by remember { mutableStateOf(false) }
    var filterKey by remember { mutableStateOf("RED") }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = queryDisplayName(context, uri) ?: "tai_lieu_nguon.txt"
            onImportUri(uri, fileName)
        }
    }

    val filteredCards = remember(uiState.cards, filterKey) {
        when (filterKey) {
            "RED" -> uiState.cards.filter { it.parsedBucket == Bucket.RED }
            "YELLOW" -> uiState.cards.filter { it.parsedBucket == Bucket.YELLOW }
            "GREEN" -> uiState.cards.filter { it.parsedBucket == Bucket.GREEN }
            "REVIEW" -> uiState.cards.filter { !it.isGroundedVerified || it.hasMathAuditWarning }
            else -> uiState.cards
        }
    }
    val emptyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_source_empty) else null

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_hero_notebook,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(OliveUmberDark.copy(alpha = 0.55f))
        )

        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = GlassSheetFill,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(PureWhite.copy(alpha = 0.9f))
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Chọn Thẻ\nNguồn Gốc",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 30.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PureWhite
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    docPickerLauncher.launch(
                                        arrayOf(
                                            "application/pdf",
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                            "text/plain",
                                            "text/markdown",
                                            "*/*"
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                                shape = AppCornerShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sources_import_file_button")
                            ) {
                                Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Nhập PDF/DOCX/TXT", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { showManualDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                                shape = AppCornerShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sources_add_manual_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tạo thẻ tay", color = PureWhite)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BucketPortraitCard(
                            title = "Rổ Đỏ",
                            subtitle = "${uiState.stats.redCount} thẻ cần ôn",
                            schedule = "1–3 ngày",
                            dotColor = PeachChampagne,
                            selected = filterKey == "RED",
                            onToggle = { filterKey = if (filterKey == "RED") "ALL" else "RED" },
                            onClick = { filterKey = "RED" }
                        )
                        BucketPortraitCard(
                            title = "Rổ Vàng",
                            subtitle = "${uiState.stats.yellowCount} nhớ chậm",
                            schedule = "5–7 ngày",
                            dotColor = BucketGreen,
                            selected = filterKey == "YELLOW",
                            onToggle = { filterKey = if (filterKey == "YELLOW") "ALL" else "YELLOW" },
                            onClick = { filterKey = "YELLOW" }
                        )
                        BucketPortraitCard(
                            title = "Rổ Xanh",
                            subtitle = "${uiState.stats.greenCount} vững công thức",
                            schedule = "14–21 ngày",
                            dotColor = BucketGreen,
                            selected = filterKey == "GREEN",
                            onToggle = { filterKey = if (filterKey == "GREEN") "ALL" else "GREEN" },
                            onClick = { filterKey = "GREEN" }
                        )
                        BucketPortraitCard(
                            title = "Cần Duyệt",
                            subtitle = "${uiState.stats.needsReviewCount + uiState.stats.mathWarningCount} thẻ cảnh báo",
                            schedule = "AUDIT / REVIEW",
                            dotColor = BucketRed,
                            selected = filterKey == "REVIEW",
                            onToggle = { filterKey = if (filterKey == "REVIEW") "ALL" else "REVIEW" },
                            onClick = { filterKey = "REVIEW" }
                        )
                    }
                }

                item {
                    ConceptBlueprintMap(
                        redCount = uiState.stats.redCount,
                        yellowCount = uiState.stats.yellowCount,
                        greenCount = uiState.stats.greenCount,
                        needsReviewCount = uiState.stats.needsReviewCount,
                        onTapZone = onGoBridge
                    )
                }

                if (uiState.sources.isEmpty()) {
                    item {
                        GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_source_empty,
                                    contentDescription = "Chưa có tài liệu nguồn",
                                    placeholder = emptyPreview,
                                    error = emptyPreview,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 10f)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                                Text("Chưa nạp tài liệu nguồn", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    "Chọn file PDF, DOCX, TXT/Markdown hoặc chụp ảnh vở. Không cần tự soạn JSON — thẻ sẽ tách nguyên văn và kiểm lỗi toán học trước khi lưu.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextOnOliveSecondary
                                )
                                Button(
                                    onClick = onLoadDemoDeck,
                                    colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                                    shape = RoundedCornerShape(28.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Duyệt thử tài liệu mẫu (5 thẻ tách sẵn)", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tài liệu gốc (${uiState.sources.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = if (filterKey == "ALL") "Đang xem tất cả" else "Hiện tất cả",
                                style = MaterialTheme.typography.labelSmall,
                                color = PeachChampagne,
                                modifier = Modifier.clickable { filterKey = "ALL" }
                            )
                        }
                    }

                    items(uiState.sources, key = { it.sourceId }) { src ->
                        GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(src.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${src.fileNameOrRef} • ${src.cardCount} thẻ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextOnOliveSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteSource(src.sourceId) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa nguồn", tint = BucketRed, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    items(filteredCards, key = { it.cardId }) { card ->
                        GlassSurfaceCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCardCitation(card) },
                            cornerRadius = 20
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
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
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${card.subject} • ${card.topicGroup} • ${card.parsedQuestionType.displayLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PeachChampagne,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        val isError = card.parsedMathAuditStatus == MathAuditStatus.ERROR_DETECTED
                                        val hasWarn = card.hasMathAuditWarning || !card.isGroundedVerified
                                        Icon(
                                            imageVector = if (hasWarn) Icons.Outlined.WarningAmber else Icons.Outlined.VerifiedUser,
                                            contentDescription = if (hasWarn) "Có cảnh báo nguồn hoặc toán học" else "Đã kiểm nguồn",
                                            tint = when {
                                                isError -> BucketRed
                                                hasWarn -> PeachChampagne
                                                else -> BucketGreen
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    MathText(card.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    MathText(
                                        card.effectiveVerbatimFront.ifBlank { card.rawExtractedText },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextOnOliveSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (card.hasMathAuditWarning) {
                                        Text(
                                            text = card.parsedMathAuditStatus.displayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (card.parsedMathAuditStatus == MathAuditStatus.ERROR_DETECTED) BucketRed else PeachChampagne
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        ManualCardSheet(
            onDismiss = { showManualDialog = false },
            onSave = { topic, title, anchor, front, hint, back, trap, ref ->
                onSaveManualCard(topic, title, anchor, front, hint, back, trap, ref)
                showManualDialog = false
            }
        )
    }
}

@Composable
private fun BucketPortraitCard(
    title: String,
    subtitle: String,
    schedule: String,
    dotColor: Color,
    selected: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = AppCornerShape,
        color = if (selected) SurfaceElevatedHigh else SurfaceElevated,
        shadowElevation = if (selected) 10.dp else 4.dp,
        modifier = Modifier
            .width(172.dp)
            .height(200.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f)
                    .background(
                        Brush.verticalGradient(
                            if (selected) listOf(Color(0xFF423626), Color(0xFF2B241B))
                            else listOf(Color(0xFF24201B), Color(0xFF1A1713))
                        )
                    )
                    .padding(12.dp)
            ) {
                GlassPillToggle(
                    checked = selected,
                    onCheckedChange = { onToggle() },
                    lightTrack = selected,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.95f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) PureWhite else TextSectionTitle
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextOnOliveSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Text(
                        text = schedule,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) CreamTextMuted else TextOnOliveSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualCardSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String) -> Unit
) {
    var topic by remember { mutableStateOf(MathTopics.HAM_SO) }
    var topicExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var anchor by remember { mutableStateOf("") }
    var front by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var trap by remember { mutableStateOf("") }
    var sourceRef by remember { mutableStateOf("Vở ghi Toán THPT") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OliveBronzeDeep
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Tạo thẻ từ ghi chú gốc", style = MaterialTheme.typography.headlineSmall, color = PureWhite)
            ExposedDropdownMenuBox(expanded = topicExpanded, onExpandedChange = { topicExpanded = it }) {
                OutlinedTextField(
                    value = topic,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Chủ đề") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(topicExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = topicExpanded, onDismissRequest = { topicExpanded = false }) {
                    MathTopics.all.forEach { t ->
                        DropdownMenuItem(text = { Text(t) }, onClick = {
                            topic = t
                            topicExpanded = false
                        })
                    }
                }
            }
            OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("Trích dẫn nguồn (sourceRef)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề thẻ") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text("Mặt trước (đề / câu hỏi)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("Câu hỏi mỏ neo 30s") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hint, onValueChange = { hint = it }, label = { Text("Gợi ý suy dẫn gốc (tuỳ chọn)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text("Mặt sau (công thức / đáp án gốc)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = trap, onValueChange = { trap = it }, label = { Text("Bẫy cần tránh (tuỳ chọn)") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onSave(topic, title, anchor, front, hint, back, trap, sourceRef) },
                enabled = front.isNotBlank() && back.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = PureBlack),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Lưu vào Rổ Đỏ", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()
}

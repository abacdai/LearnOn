package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PendingCardDraft
import com.example.data.model.ReviewBatch
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.MathAuditWarningCard
import com.example.ui.components.MathText
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.OliveUmberDark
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
import java.io.File

@Composable
fun CardReviewQueueScreen(
    batch: ReviewBatch,
    onToggleDraftSelected: (String) -> Unit,
    onUpdateDraft: (PendingCardDraft) -> Unit,
    onConfirmSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onCancel() }

    val selectedCount = batch.drafts.count { it.selected }
    val warningCount = batch.drafts.count { it.hasMathAuditWarning }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OliveUmberDark.copy(alpha = 0.96f))
            .statusBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Đóng duyệt", tint = PureWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Duyệt thẻ trước khi lưu",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                    Text(
                        text = "${batch.sourceFileName} • ${batch.drafts.size} thẻ nguyên tử",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextOnOliveSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    GlassSurfaceCard(fillColor = SurfaceElevatedHigh, elevation = 6.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = PeachChampagne, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Nguyên văn 100% — Không tự sửa đè",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureWhite
                                )
                            }
                            Text(
                                text = if (warningCount > 0) {
                                    "Phát hiện $warningCount thẻ có điểm sai/thiếu toán học. Cảnh báo hiển thị tách biệt để bạn kiểm tra trước khi lưu."
                                } else {
                                    "Các đơn vị kiến thức đã được tách riêng. Bỏ chọn thẻ nào bạn chưa muốn đưa vào Rổ Đỏ."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextOnOliveSecondary
                            )
                        }
                    }
                }

                itemsIndexed(batch.drafts, key = { _, d -> d.draftId }) { idx, draft ->
                    ReviewDraftCard(
                        index = idx + 1,
                        draft = draft,
                        onToggleSelect = { onToggleDraftSelected(draft.draftId) },
                        onUpdate = onUpdateDraft
                    )
                }
            }
        }

        Surface(
            color = SurfaceElevated,
            shadowElevation = 18.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                    shape = AppCornerShape,
                    modifier = Modifier.height(50.dp)
                ) {
                    Text("Hủy")
                }
                Button(
                    onClick = onConfirmSave,
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                    shape = AppCornerShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("review_queue_save_button")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Lưu $selectedCount thẻ vào Rổ Đỏ",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewDraftCard(
    index: Int,
    draft: PendingCardDraft,
    onToggleSelect: () -> Unit,
    onUpdate: (PendingCardDraft) -> Unit
) {
    var editing by remember(draft.draftId) { mutableStateOf(false) }
    var editSubject by remember(draft.draftId) { mutableStateOf(draft.subject) }
    var editTopic by remember(draft.draftId) { mutableStateOf(draft.topicGroup) }
    var editBack by remember(draft.draftId) { mutableStateOf(draft.verbatimBack) }

    GlassSurfaceCard(
        fillColor = if (draft.selected) SurfaceElevated else SurfaceElevated.copy(alpha = 0.50f),
        elevation = if (draft.selected) 10.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = draft.selected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = PeachChampagne,
                        checkmarkColor = PureBlack,
                        uncheckedColor = TextOnOliveSecondary
                    )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Thẻ #$index • ${draft.subject} • ${draft.topicGroup}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PeachChampagne
                    )
                    Text(
                        text = draft.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { editing = !editing }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Sửa thẻ", tint = TextOnOliveSecondary, modifier = Modifier.size(18.dp))
                }
            }

            if (draft.sourceCropImageUri.isNotBlank()) {
                val f = File(draft.sourceCropImageUri)
                if (f.exists()) {
                    AsyncImage(
                        model = f,
                        contentDescription = "Ảnh gốc vùng cắt",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(AppCornerShape)
                    )
                }
            }

            Surface(shape = AppCornerShape, color = SurfaceFillSubtle, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Mặt trước (Nguyên văn)", style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                    MathText(draft.verbatimFront, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                    HorizontalDivider(color = SurfaceDivider)
                    Text("Mặt sau (Nguyên văn)", style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                    MathText(
                        draft.verbatimBack.ifBlank { "(Chưa có mặt sau trong tài liệu gốc)" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (draft.verbatimBack.isNotBlank()) TextSectionTitle else TextOnOliveSecondary
                    )
                }
            }

            MathAuditWarningCard(
                status = draft.mathAuditStatus,
                issue = draft.mathAuditIssue,
                correction = draft.mathAuditCorrection,
                showValidBadge = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Dạng câu hỏi: ${draft.questionType.displayLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnOliveSecondary
                )
                Text(
                    text = draft.sourceRef,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnOliveSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(visible = editing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editSubject,
                        onValueChange = { editSubject = it },
                        label = { Text("Môn học") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editTopic,
                        onValueChange = { editTopic = it },
                        label = { Text("Nhóm / Chủ đề") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editBack,
                        onValueChange = { editBack = it },
                        label = { Text("Bổ sung mặt sau (nếu nguồn bị thiếu)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdate(
                                draft.copy(
                                    subject = editSubject.trim().ifBlank { draft.subject },
                                    topicGroup = editTopic.trim().ifBlank { draft.topicGroup },
                                    verbatimBack = editBack
                                )
                            )
                            editing = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                        shape = AppCornerShape,
                        modifier = Modifier.align(Alignment.End).height(48.dp)
                    ) {
                        Text("Cập nhật thẻ")
                    }
                }
            }
        }
    }
}

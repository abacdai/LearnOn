package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.MathTopics
import com.example.data.model.StudyCardEntity
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketGreenSoft
import com.example.ui.theme.BucketYellow
import com.example.ui.theme.BucketYellowSoft
import com.example.ui.theme.MathMonoFontFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceCitationSheet(
    card: StudyCardEntity,
    onDismiss: () -> Unit,
    onSaveEdit: (
        topic: String,
        title: String,
        anchorQuestion: String,
        frontText: String,
        hintText: String,
        backText: String,
        trapNote: String
    ) -> Unit,
    onDelete: () -> Unit
) {
    var editMode by remember(card.cardId) { mutableStateOf(!card.isGroundedVerified) }
    var topic by remember(card.cardId) { mutableStateOf(card.topic) }
    var topicMenuOpen by remember { mutableStateOf(false) }
    var title by remember(card.cardId) { mutableStateOf(card.title) }
    var anchor by remember(card.cardId) { mutableStateOf(card.anchorQuestion) }
    var front by remember(card.cardId) { mutableStateOf(card.frontText) }
    var hint by remember(card.cardId) { mutableStateOf(card.hintText) }
    var back by remember(card.cardId) { mutableStateOf(card.backText) }
    var trap by remember(card.cardId) { mutableStateOf(card.trapNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = com.example.ui.theme.OliveBronzeDeep
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Truy xuất nguồn gốc",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Đóng")
                }
            }

            // Grounding status banner
            val statusBg = if (card.isGroundedVerified) BucketGreenSoft else BucketYellowSoft
            val statusFg = if (card.isGroundedVerified) BucketGreen else BucketYellow
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusBg,
                border = BorderStroke(1.dp, statusFg.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (card.isGroundedVerified) Icons.Outlined.VerifiedUser else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = statusFg
                    )
                    Column {
                        Text(
                            text = "${card.parsedGroundingStatus.displayLabel} • ${card.parsedSourceType.displayLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = statusFg
                        )
                        Text(
                            text = "sourceRef: ${card.sourceRef}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Attached crop images
            val images = card.attachedImages
            if (images.isNotEmpty()) {
                Text(
                    text = "Ảnh gốc đính kèm (${images.size})",
                    style = MaterialTheme.typography.titleSmall
                )
                images.forEach { path ->
                    val file = File(path)
                    if (file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Ảnh vùng crop nguồn",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            }

            if (!editMode) {
                Text("${card.subject} • ${card.topicGroup}", style = MaterialTheme.typography.labelMedium, color = BucketYellow)
                Text("Nội dung nguyên văn (verbatimFront / verbatimBack)", style = MaterialTheme.typography.titleSmall)
                Surface(
                    shape = AppCornerShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MathText(
                            text = card.effectiveVerbatimFront.ifBlank { "(Trống)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MathText(
                            text = card.effectiveVerbatimBack.ifBlank { "(Chưa có mặt sau)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                MathAuditWarningCard(
                    status = card.parsedMathAuditStatus,
                    issue = card.mathAuditIssue,
                    correction = card.mathAuditCorrection,
                    showValidBadge = true
                )

                if (card.missingDataNote.isNotBlank()) {
                    Text(
                        text = "Thiếu dữ liệu: ${card.missingDataNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BucketYellow
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { editMode = true },
                        modifier = Modifier.weight(1f).testTag("citation_edit_button")
                    ) {
                        Text("Chỉnh sửa / Bổ sung")
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("citation_delete_button")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Xóa thẻ",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                ExposedDropdownMenuBox(
                    expanded = topicMenuOpen,
                    onExpandedChange = { topicMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Chủ đề V-SAT") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(topicMenuOpen) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = topicMenuOpen,
                        onDismissRequest = { topicMenuOpen = false }
                    ) {
                        MathTopics.all.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t) },
                                onClick = {
                                    topic = t
                                    topicMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tiêu đề thẻ") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = anchor,
                    onValueChange = { anchor = it },
                    label = { Text("Câu hỏi mỏ neo (30 giây)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Mặt trước (front.text)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Gợi ý suy dẫn gốc (hint.text)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Mặt sau / Công thức gốc (back.text)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trap,
                    onValueChange = { trap = it },
                    label = { Text("Bẫy / Điều kiện cần lưu ý") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { editMode = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hủy")
                    }
                    Button(
                        onClick = {
                            onSaveEdit(topic, title, anchor, front, hint, back, trap)
                            editMode = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("citation_save_button")
                    ) {
                        Text("Lưu & Xác thực")
                    }
                }
            }
        }
    }
}

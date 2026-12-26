package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MathAuditStatus
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketGreenSoft
import com.example.ui.theme.BucketRed
import com.example.ui.theme.BucketRedSoft
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PeachSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextOnOliveSecondary

@Composable
fun MathAuditWarningCard(
    status: MathAuditStatus,
    issue: String,
    correction: String,
    modifier: Modifier = Modifier,
    showValidBadge: Boolean = false
) {
    if (status == MathAuditStatus.VALID) {
        if (showValidBadge) {
            Surface(
                shape = AppCornerShape,
                color = BucketGreenSoft,
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = BucketGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Kiểm toán học: Chưa phát hiện lỗi hay thiếu điều kiện",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite
                    )
                }
            }
        }
        return
    }

    val isHardError = status == MathAuditStatus.ERROR_DETECTED
    val bgColor = if (isHardError) BucketRedSoft else PeachSoft
    val accent = if (isHardError) BucketRed else PeachChampagne
    val icon = if (isHardError) Icons.Outlined.ErrorOutline else Icons.Outlined.WarningAmber

    Surface(
        shape = AppCornerShape,
        color = bgColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = status.displayLabel,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = status.displayLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accent
                )
            }

            if (issue.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Điểm sai/thiếu trong tài liệu gốc:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextOnOliveSecondary
                    )
                    MathText(
                        text = issue,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite
                    )
                }
            }

            if (correction.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Phần bổ sung đúng về toán học:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    MathText(
                        text = correction,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

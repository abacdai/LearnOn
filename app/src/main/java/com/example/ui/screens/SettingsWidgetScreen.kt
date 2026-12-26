package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.system.AnchorCardWidgetProvider
import com.example.system.AnchorNotificationHelper
import com.example.system.OverlayPermissionHelper
import com.example.ui.AnchorMainUiState
import com.example.ui.components.GlassPillToggle
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.components.MathText
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.OliveUmberDark
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.SurfaceFillSubtle
import com.example.ui.theme.TextOnOliveSecondary

@Composable
fun SettingsWidgetScreen(
    uiState: AnchorMainUiState,
    onToggleLockCard: (Boolean) -> Unit,
    onToggleFloatingPill: (Boolean) -> Unit,
    onTriggerPillPreview: () -> Unit,
    onTestUnlockNotification: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasNotifPermission by remember { mutableStateOf(AnchorNotificationHelper.hasNotificationPermission(context)) }
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
        if (granted) onShowMessage("Đã cấp quyền Thông báo.")
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }
    val previewCard = uiState.cards.firstOrNull()
    val overlayStatus = remember(context) { OverlayPermissionHelper.checkStatus(context) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Màn hình khóa\n& Pill nổi", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Text(
                    "Hiển thị thẻ gọn giữ nguyên hình nền gốc và đẩy 1 câu hỏi sau khi mở khóa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextOnOliveSecondary
                )
            }
        }

        item {
            GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 30) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("07:30", style = MaterialTheme.typography.displayLarge, color = PureWhite)
                    Text("Xem trước thẻ compact (không đè hình nền)", style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                    Surface(
                        shape = AppCornerShape,
                        color = PureBlack.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Anchor, contentDescription = null, tint = PeachChampagne, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (previewCard != null) "${previewCard.parsedBucket.displayLabel} • ${previewCard.subject}" else "AnchorStudy • Chờ nguồn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PeachChampagne
                                )
                            }
                            MathText(
                                text = previewCard?.anchorQuestion ?: "Nạp PDF/DOCX/TXT hoặc chụp ảnh vở để xem thẻ mỏ neo thật tại đây.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite
                            )
                            Text(
                                text = if (previewCard != null) "Nguồn: ${previewCard.effectiveSourceFileName}" else "Nguồn: Chưa nhập tài liệu",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextOnOliveSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = PeachChampagne)
                            Column {
                                Text("Thẻ màn hình khóa gọn", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text("Live Notification VISIBILITY_PUBLIC", style = MaterialTheme.typography.bodySmall, color = TextOnOliveSecondary)
                            }
                        }
                        GlassPillToggle(
                            checked = uiState.prefs.lockScreenCardEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onToggleLockCard(enabled)
                            },
                            modifier = Modifier.testTag("settings_lock_card_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Anchor, contentDescription = null, tint = PeachChampagne)
                            Column {
                                Text("Floating Pill (Dynamic Island)", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text("Kéo thả, thu gọn, vuốt tắt câu hỏi nguồn", style = MaterialTheme.typography.bodySmall, color = TextOnOliveSecondary)
                            }
                        }
                        GlassPillToggle(
                            checked = uiState.prefs.floatingPillEnabled,
                            onCheckedChange = onToggleFloatingPill,
                            modifier = Modifier.testTag("settings_pill_switch")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onTriggerPillPreview,
                            colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                            shape = AppCornerShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_show_pill_button")
                        ) {
                            Text("Mở Pill ngay", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onTestUnlockNotification,
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                            shape = AppCornerShape,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_test_notif_button")
                        ) {
                            Text("Thử thông báo")
                        }
                    }

                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val mgr = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, AnchorCardWidgetProvider::class.java)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(provider, null, null)
                                    onShowMessage("Đã gửi yêu cầu ghim Widget AnchorStudy.")
                                } else {
                                    onShowMessage("Thêm thủ công từ Widget màn hình chính/khóa → AnchorStudy.")
                                }
                            } else {
                                onShowMessage("Mở danh sách Widget hệ thống để thêm AnchorStudy.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillSubtle, contentColor = PureWhite),
                        shape = AppCornerShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_pin_widget_button")
                    ) {
                        Icon(Icons.Outlined.Widgets, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ghim Widget màn hình chính / khóa", color = PureWhite)
                    }
                }
            }
        }

        item {
            GlassSurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Trạng thái quyền Android", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    PermissionRow("Thông báo (POST_NOTIFICATIONS)", hasNotifPermission) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    PermissionRow("Camera (CAMERA • CameraX OCR)", hasCameraPermission) {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = OliveUmberDark.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = PeachChampagne, modifier = Modifier.size(18.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = overlayStatus.fallbackModeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = PureWhite
                                )
                                Text(
                                    text = overlayStatus.guidance,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextOnOliveSecondary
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
private fun PermissionRow(label: String, granted: Boolean, onRequest: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (granted) BucketGreen else PeachChampagne,
                modifier = Modifier.size(18.dp)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = PureWhite)
        }
        if (!granted) {
            Button(
                onClick = onRequest,
                colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PeachChampagne),
                shape = AppCornerShape,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cấp", style = MaterialTheme.typography.labelMedium)
            }
        } else {
            Text("Sẵn sàng", style = MaterialTheme.typography.labelSmall, color = BucketGreen)
        }
    }
}

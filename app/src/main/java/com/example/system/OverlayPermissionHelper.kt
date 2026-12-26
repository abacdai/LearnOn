package com.example.system

import android.content.Context
import android.provider.Settings

data class OverlayCapabilityStatus(
    val canDrawSystemOverlay: Boolean,
    val fallbackModeLabel: String,
    val guidance: String
)

object OverlayPermissionHelper {

    fun checkStatus(context: Context): OverlayCapabilityStatus {
        val granted = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        return if (granted) {
            OverlayCapabilityStatus(
                canDrawSystemOverlay = true,
                fallbackModeLabel = "Floating Pill hệ thống sẵn sàng",
                guidance = "Quyền hiển thị trên ứng dụng khác đã được cấp."
            )
        } else {
            OverlayCapabilityStatus(
                canDrawSystemOverlay = false,
                fallbackModeLabel = "Đang dùng chế độ an toàn (In-app Pill & Notification)",
                guidance = "Tương thích Google Play: ứng dụng ưu tiên Live Notification, Widget màn hình khóa và Floating Pill trong app thay vì tự yêu cầu quyền SYSTEM_ALERT_WINDOW."
            )
        }
    }
}

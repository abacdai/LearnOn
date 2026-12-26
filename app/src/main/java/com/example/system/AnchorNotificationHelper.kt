package com.example.system

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.StudyCardEntity

object AnchorNotificationHelper {
    const val CHANNEL_LOCK_CARD = "anchor_lock_card_channel"
    const val CHANNEL_UNLOCK_PILL = "anchor_unlock_pill_channel"

    const val NOTIF_ID_LOCK_CARD = 1001
    const val NOTIF_ID_UNLOCK_DRILL = 1002

    const val ACTION_NEXT_CARD = "com.example.action.NEXT_LOCK_CARD"
    const val ACTION_TOGGLE_HINT = "com.example.action.TOGGLE_HINT_LOCK_CARD"
    const val ACTION_STOP_REMINDER = "com.example.action.STOP_REMINDER"
    const val EXTRA_OPEN_CARD_ID = "extra_open_card_id"
    const val EXTRA_SHOW_PILL_ON_OPEN = "extra_show_pill_on_open"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val lockChannel = NotificationChannel(
                CHANNEL_LOCK_CARD,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            val pillChannel = NotificationChannel(
                CHANNEL_UNLOCK_PILL,
                context.getString(R.string.pill_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.pill_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(lockChannel)
            nm.createNotificationChannel(pillChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildLockCardNotification(
        context: Context,
        card: StudyCardEntity?,
        showHint: Boolean,
        index: Int,
        total: Int
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (card != null) putExtra(EXTRA_OPEN_CARD_ID, card.cardId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = Intent(context, AnchorActionReceiver::class.java).apply {
            action = ACTION_NEXT_CARD
        }
        val nextPending = PendingIntent.getBroadcast(
            context,
            11,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hintIntent = Intent(context, AnchorActionReceiver::class.java).apply {
            action = ACTION_TOGGLE_HINT
        }
        val hintPending = PendingIntent.getBroadcast(
            context,
            12,
            hintIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titleText = if (card != null) {
            "${card.parsedBucket.displayLabel} • ${card.subject} (${index + 1}/$total)"
        } else {
            "AnchorStudy • Chưa có thẻ nguồn"
        }

        val bodyText = when {
            card == null -> "Nạp PDF, DOCX, TXT/Markdown hoặc chụp ảnh vở để hiển thị thẻ mỏ neo trên màn hình khóa."
            showHint && card.hintText.isNotBlank() -> "Gợi ý gốc: ${card.hintText}\nNguồn: ${card.effectiveSourceFileName}"
            showHint -> "Gợi ý gốc: ${card.trapNote.ifBlank { "Tài liệu gốc không kèm gợi ý — mở thẻ để xem nguồn." }}"
            else -> card.anchorQuestion
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_LOCK_CARD)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openPending)

        if (card != null) {
            builder.addAction(
                0,
                if (showHint) "Ẩn gợi ý" else "Hiện gợi ý",
                hintPending
            )
            builder.addAction(0, "Thẻ tiếp", nextPending)
            // Compact progress bar representing progress through due cards
            if (total > 0) {
                builder.setProgress(total, (index % total) + 1, false)
            }
        }
        return builder.build()
    }

    fun postUnlockDrillNotification(context: Context, card: StudyCardEntity) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CARD_ID, card.cardId)
            putExtra(EXTRA_SHOW_PILL_ON_OPEN, true)
        }
        val openPending = PendingIntent.getActivity(
            context,
            20,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_UNLOCK_PILL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("1 câu nhanh • ${card.parsedQuestionType.displayLabel}")
            .setContentText(card.anchorQuestion)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${card.anchorQuestion}\n\nNguồn: ${card.sourceRef}")
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPending)
            .addAction(0, "Mở Pill ôn nhanh", openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_UNLOCK_DRILL, notif)
        }
    }

    fun updateLockCardNotification(
        context: Context,
        card: StudyCardEntity?,
        showHint: Boolean,
        index: Int,
        total: Int
    ) {
        if (!hasNotificationPermission(context)) return
        val notif = buildLockCardNotification(context, card, showHint, index, total)
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_LOCK_CARD, notif)
        }
    }
}

package com.example.system

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.AnchorMathApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val TAG = "AnchorReminderService"

/**
 * Foreground Service managing the compact Lock Screen Anchor Card notification
 * (preserving the user's wallpaper untouched) and listening for device unlock
 * (`ACTION_USER_PRESENT`) to queue a single source-grounded question notification.
 */
class AnchorReminderService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                serviceScope.launch {
                    val container = (application as AnchorMathApplication).container
                    val prefs = container.preferences.getSnapshot()
                    if (!prefs.floatingPillEnabled) return@launch
                    val cards = container.repository.getAllCardsOnce()
                    if (cards.isEmpty()) return@launch
                    val card = cards[prefs.currentCardIndex.mod(cards.size)]
                    AnchorNotificationHelper.postUnlockDrillNotification(this@AnchorReminderService, card)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(unlockReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(unlockReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AnchorNotificationHelper.ACTION_STOP_REMINDER) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotif = AnchorNotificationHelper.buildLockCardNotification(
            context = this,
            card = null,
            showHint = false,
            index = 0,
            total = 0
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    AnchorNotificationHelper.NOTIF_ID_LOCK_CARD,
                    initialNotif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(AnchorNotificationHelper.NOTIF_ID_LOCK_CARD, initialNotif)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start foreground service", e)
            stopSelf()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            refreshNotificationFromDb()
        }
        return START_STICKY
    }

    private suspend fun refreshNotificationFromDb() {
        val container = (application as AnchorMathApplication).container
        val prefs = container.preferences.getSnapshot()
        val cards = container.repository.getAllCardsOnce()
        val safeIdx = if (cards.isEmpty()) 0 else prefs.currentCardIndex.mod(cards.size)
        val card = cards.getOrNull(safeIdx)
        AnchorNotificationHelper.updateLockCardNotification(
            context = this,
            card = card,
            showHint = prefs.showHintOnLockCard,
            index = safeIdx,
            total = cards.size
        )
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(unlockReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, AnchorReminderService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AnchorReminderService::class.java).apply {
                action = AnchorNotificationHelper.ACTION_STOP_REMINDER
            }
            context.startService(intent)
        }
    }
}

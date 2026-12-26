package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AnchorMathApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AnchorActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? AnchorMathApplication ?: return
        val container = app.container
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cards = container.repository.getAllCardsOnce()
                val prefs = container.preferences.getSnapshot()
                when (intent.action) {
                    AnchorNotificationHelper.ACTION_NEXT_CARD -> {
                        val nextIdx = if (cards.isEmpty()) 0 else (prefs.currentCardIndex + 1).mod(cards.size)
                        container.preferences.setCurrentCardIndex(nextIdx)
                        AnchorNotificationHelper.updateLockCardNotification(
                            context = context,
                            card = cards.getOrNull(nextIdx),
                            showHint = false,
                            index = nextIdx,
                            total = cards.size
                        )
                        AnchorCardWidgetProvider.refreshAllWidgets(context)
                    }
                    AnchorNotificationHelper.ACTION_TOGGLE_HINT -> {
                        container.preferences.toggleHintOnLockCard()
                        val updatedPrefs = container.preferences.getSnapshot()
                        val idx = if (cards.isEmpty()) 0 else updatedPrefs.currentCardIndex.mod(cards.size)
                        AnchorNotificationHelper.updateLockCardNotification(
                            context = context,
                            card = cards.getOrNull(idx),
                            showHint = updatedPrefs.showHintOnLockCard,
                            index = idx,
                            total = cards.size
                        )
                    }
                    AnchorNotificationHelper.ACTION_STOP_REMINDER -> {
                        container.preferences.setLockScreenCardEnabled(false)
                        AnchorReminderService.stop(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

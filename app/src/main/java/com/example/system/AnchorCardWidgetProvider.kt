package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.AnchorMathApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AnchorCardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_NEXT) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? AnchorMathApplication ?: return@launch
                    val cards = app.container.repository.getAllCardsOnce()
                    val prefs = app.container.preferences.getSnapshot()
                    val nextIdx = if (cards.isEmpty()) 0 else (prefs.currentCardIndex + 1).mod(cards.size)
                    app.container.preferences.setCurrentCardIndex(nextIdx)
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, AnchorCardWidgetProvider::class.java))
                    updateWidgets(context, mgr, ids)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val app = context.applicationContext as? AnchorMathApplication ?: return
        val cards = app.container.repository.getAllCardsOnce()
        val prefs = app.container.preferences.getSnapshot()
        val safeIdx = if (cards.isEmpty()) 0 else prefs.currentCardIndex.mod(cards.size)
        val card = cards.getOrNull(safeIdx)

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_anchor_card)
            if (card != null) {
                views.setTextViewText(
                    R.id.widget_badge,
                    "ANCHORMATH • ${card.parsedBucket.displayLabel.uppercase()} (${safeIdx + 1}/${cards.size})"
                )
                views.setTextViewText(R.id.widget_anchor_question, card.anchorQuestion)
                views.setTextViewText(R.id.widget_source_ref, "Nguồn: ${card.sourceRef}")
            } else {
                views.setTextViewText(R.id.widget_badge, "ANCHORMATH • CHỜ NGUỒN")
                views.setTextViewText(
                    R.id.widget_anchor_question,
                    "Chưa có thẻ nguồn. Chạm để nạp file JSON hoặc chụp ảnh trang vở."
                )
                views.setTextViewText(R.id.widget_source_ref, "Nguồn: Chưa nhập tài liệu")
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (card != null) putExtra(AnchorNotificationHelper.EXTRA_OPEN_CARD_ID, card.cardId)
            }
            val openPending = PendingIntent.getActivity(
                context,
                widgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val nextIntent = Intent(context, AnchorCardWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_NEXT
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                widgetId + 1000,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next, nextPending)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_WIDGET_NEXT = "com.example.action.WIDGET_NEXT_CARD"

        fun refreshAllWidgets(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, AnchorCardWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, AnchorCardWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}

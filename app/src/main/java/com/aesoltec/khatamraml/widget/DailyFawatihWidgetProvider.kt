package com.aesoltec.khatamraml.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aesoltec.khatamraml.MainActivity
import com.aesoltec.khatamraml.R
import com.aesoltec.khatamraml.data.db.AppDatabase
import com.aesoltec.khatamraml.data.db.LocalDataRepository
import com.aesoltec.khatamraml.khatam.khatamWeekSpecs
import kotlinx.coroutines.runBlocking
import java.util.Calendar

/**
 * Standard Android home-screen widget displaying today's Fawātiḥ letter,
 * Divine Name, Fātiḥa verse reference, and persistent Zikr count.
 */
class DailyFawatihWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        Thread {
            try {
                val cal = Calendar.getInstance()
                val weekIdx = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
                val spec = khatamWeekSpecs[weekIdx]
                val todayKey = LocalDataRepository.todayDateKey()
                val zikrTotal = runCatching {
                    runBlocking {
                        AppDatabase.getInstance(context.applicationContext)
                            .dao()
                            .getTasbihLog(todayKey)
                            ?.totalCount ?: 0
                    }
                }.getOrDefault(0)

                val launchIntent = Intent(context, MainActivity::class.java)
                val pi = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_daily_fawatih).apply {
                        setTextViewText(R.id.widget_day_header, "${spec.dayFr} · ${spec.fawatihLetter} (${spec.planetFr})")
                        setTextViewText(R.id.widget_divine_name, "${spec.divineNameFr}  ${spec.divineNameAr}")
                        setTextViewText(R.id.widget_zikr_count, "Zikr du jour : $zikrTotal / 300")
                        setOnClickPendingIntent(R.id.widget_root, pi)
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}

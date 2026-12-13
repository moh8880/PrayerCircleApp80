package com.mohamed.prayercircle

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.*

class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences("prayer_widget_prefs", Context.MODE_PRIVATE)
        val minuteColor = prefs.getInt("minute_color", 0xFF76FF03.toInt())

        val now = Date()
        val hourStr = SimpleDateFormat("hh", Locale.ENGLISH).format(now)
        val minStr = SimpleDateFormat("mm", Locale.ENGLISH).format(now)
        val dateStr = SimpleDateFormat("EEE, MMM d", Locale.ENGLISH).format(now)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_dual_clock)
            views.setTextViewText(R.id.clock_hours, hourStr)
            views.setTextViewText(R.id.clock_minutes, minStr)
            views.setTextColor(R.id.clock_minutes, minuteColor)
            views.setTextViewText(R.id.clock_date, dateStr)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

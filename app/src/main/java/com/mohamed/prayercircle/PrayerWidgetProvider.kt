package com.mohamed.prayercircle

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.graphics.*
import android.widget.RemoteViews
import kotlin.math.cos
import kotlin.math.sin

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = PrayerCalculator.getPrayerState()
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_circular_prayer)
            val bitmap = renderCircularPrayerBitmap(state)
            views.setImageViewBitmap(R.id.widget_prayer_canvas, bitmap)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun renderCircularPrayerBitmap(state: PrayerUiState): Bitmap {
        val size = 600
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val radius = 210f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 255, 255)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius + 75f, bgPaint)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 13, 71, 161)
            style = Paint.Style.STROKE
            strokeWidth = 18f
        }
        canvas.drawCircle(cx, cy, radius, trackPaint)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = SweepGradient(cx, cy, intArrayOf(0xFF0D47A1.toInt(), 0xFFD32F2F.toInt(), 0xFF0D47A1.toInt()), null)
            style = Paint.Style.STROKE
            strokeWidth = 20f
            strokeCap = Paint.Cap.ROUND
        }
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(rect, -90f, 360f * state.progressFraction, false, arcPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD32F2F.toInt()
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(state.nextPrayerName, cx, cy - 55f, titlePaint)

        val countdownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0D47A1.toInt()
            textSize = 86f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(state.remainingFormatted, cx, cy + 35f, countdownPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("متبقي • الأذان ${state.nextPrayerTime}", cx, cy + 80f, subPaint)

        val prayers = listOf(
            "الفجر ${state.fajr}" to -90.0,
            "الشروق ${state.sunrise}" to -30.0,
            "الظهر ${state.dhuhr}" to 30.0,
            "العصر ${state.asr}" to 90.0,
            "المغرب ${state.maghrib}" to 150.0,
            "العشاء ${state.isha}" to 210.0
        )
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0D47A1.toInt()
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        prayers.forEach { (label, deg) ->
            val rad = Math.toRadians(deg)
            val lx = cx + ((radius + 45f) * cos(rad)).toFloat()
            val ly = cy + ((radius + 45f) * sin(rad)).toFloat() + 8f
            canvas.drawText(label, lx, ly, labelPaint)
        }

        return bmp
    }
}

package com.mohamed.prayercircle

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.SystemClock
import android.widget.RemoteViews
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object WidgetArt {
    fun prayerRing(state: PrayerUiState, size: Int = 360): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val cx = size / 2f; val cy = size / 2f
        val sw = size * 0.065f
        val r = size / 2f - sw
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
        p.color = Color.argb(30, 10, 36, 99)
        c.drawCircle(cx, cy, r, p)
        val prog = state.progress()
        p.shader = SweepGradient(cx, cy, intArrayOf(Palette2.NAVY, Palette2.BLUE, Palette2.RED, Palette2.NAVY), floatArrayOf(0f, 0.4f, 0.85f, 1f))
        c.save(); c.rotate(-90f, cx, cy)
        c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 0f, (360f * prog).coerceAtLeast(3f), false, p)
        c.restore()
        val a = Math.toRadians(-90.0 + 360.0 * prog)
        val dx = cx + (cos(a) * r).toFloat(); val dy = cy + (sin(a) * r).toFloat()
        c.drawCircle(dx, dy, sw * 0.75f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette2.RED })
        c.drawCircle(dx, dy, sw * 0.32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        return b
    }

    fun prayerList(state: PrayerUiState, w: Int = 420, h: Int = 360): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val rowH = h / 6f
        val name = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = rowH * 0.42f; typeface = Typeface.create("sans-serif", Typeface.BOLD); textAlign = Paint.Align.RIGHT }
        val time = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = rowH * 0.42f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); textAlign = Paint.Align.LEFT }
        val now = System.currentTimeMillis()
        state.items.forEachIndexed { i, it ->
            val top = i * rowH
            val isNext = i == state.nextIndex
            if (isNext) {
                val rr = RectF(4f, top + rowH * 0.08f, w - 4f, top + rowH * 0.92f)
                c.drawRoundRect(rr, rowH * 0.42f, rowH * 0.42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette2.RED })
            }
            val col = when {
                isNext -> Color.WHITE
                it.time.time < now -> Color.argb(140, 10, 36, 99)
                else -> Palette2.NAVY
            }
            name.color = col; time.color = col
            val y = top + rowH / 2f - (name.ascent() + name.descent()) / 2f
            c.drawText(it.name, w - rowH * 0.45f, y, name)
            c.drawText(it.label, rowH * 0.45f, y, time)
        }
        return b
    }
}

object WidgetUpdater {
    const val ACTION_REFRESH = "com.mohamed.prayercircle.REFRESH"

    private fun openApp(ctx: Context): PendingIntent =
        PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun updateAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val state = PrayerCalculator.getPrayerState(ctx)
        mgr.getAppWidgetIds(ComponentName(ctx, PrayerWidgetProvider::class.java)).forEach {
            mgr.updateAppWidget(it, prayerViews(ctx, state))
        }
        mgr.getAppWidgetIds(ComponentName(ctx, ClockWidgetProvider::class.java)).forEach {
            mgr.updateAppWidget(it, digitalViews(ctx, state))
        }
        mgr.getAppWidgetIds(ComponentName(ctx, AnalogWidgetProvider::class.java)).forEach {
            mgr.updateAppWidget(it, analogViews(ctx))
        }
        schedule(ctx, state)
    }

    private fun schedule(ctx: Context, state: PrayerUiState) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val i = Intent(ctx, PrayerWidgetProvider::class.java).setAction(ACTION_REFRESH)
        val pi = PendingIntent.getBroadcast(ctx, 7, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val now = System.currentTimeMillis()
        val t = min(state.nextMillis + 3_000L, now + 15 * 60_000L)
        am.setWindow(AlarmManager.RTC, t, 30_000L, pi)
    }

    fun prayerViews(ctx: Context, state: PrayerUiState): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_prayer)
        v.setImageViewBitmap(R.id.ring, WidgetArt.prayerRing(state))
        v.setImageViewBitmap(R.id.list, WidgetArt.prayerList(state))
        v.setTextViewText(R.id.next_name, state.nextName)
        v.setTextViewText(R.id.next_time, state.nextLabel)
        v.setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + state.remainingMs(), null, true)
        v.setChronometerCountDown(R.id.countdown, true)
        v.setOnClickPendingIntent(R.id.root, openApp(ctx))
        return v
    }

    fun digitalViews(ctx: Context, state: PrayerUiState): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_digital)
        val bg = Prefs.widgetBg(ctx)
        val accent = Prefs.accent(ctx)
        val bgRes = when (bg) { 1 -> R.drawable.widget_bg_glass; 2 -> R.drawable.widget_bg_white; 3 -> R.drawable.widget_bg_red; else -> R.drawable.widget_bg_navy }
        v.setInt(R.id.root, "setBackgroundResource", bgRes)
        val main = if (bg == 2) Palette2.NAVY else Color.WHITE
        val minutes = if (bg == 3 && accent == Palette2.RED) Color.WHITE else accent
        v.setTextColor(R.id.hours, main)
        v.setTextColor(R.id.minutes, minutes)
        v.setTextColor(R.id.date, if (bg == 2) Palette2.MUTED else Color.argb(210, 255, 255, 255))
        v.setTextColor(R.id.prayer_line, if (bg == 2) Palette2.NAVY else Color.WHITE)
        v.setTextViewText(R.id.prayer_line, "${state.nextName} • ${state.nextLabel}")
        v.setOnClickPendingIntent(R.id.root, openApp(ctx))
        return v
    }

    fun analogViews(ctx: Context): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_analog)
        var style = ClockRenderer.style(Prefs.clockStyle(ctx))
        if (style.digital) style = ClockRenderer.style(3)
        val size = 480
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        ClockRenderer.draw(Canvas(b), size / 2f, size / 2f, size / 2f, style.id, Prefs.accent(ctx), Calendar.getInstance(), hands = false, seconds = false)
        v.setImageViewBitmap(R.id.dial, b)
        v.setViewVisibility(R.id.clock_light, if (style.dark) android.view.View.GONE else android.view.View.VISIBLE)
        v.setViewVisibility(R.id.clock_dark, if (style.dark) android.view.View.VISIBLE else android.view.View.GONE)
        v.setOnClickPendingIntent(R.id.root, openApp(ctx))
        return v
    }

    fun requestPin(ctx: Context, cls: Class<*>): Boolean {
        val mgr = AppWidgetManager.getInstance(ctx)
        return if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(ctx, cls), null, null)
        } else false
    }
}

open class BaseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_REFRESH, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED ->
                WidgetUpdater.updateAll(context)
        }
    }
}

class PrayerWidgetProvider : BaseWidgetProvider()
class ClockWidgetProvider : BaseWidgetProvider()
class AnalogWidgetProvider : BaseWidgetProvider()

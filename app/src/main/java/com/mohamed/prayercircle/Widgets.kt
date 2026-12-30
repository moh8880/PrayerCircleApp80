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
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.ColorUtils
import android.graphics.Typeface
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The six prayer-widget shapes, all on a light glass card with an arabesque pattern. */
object WidgetArt {
    class Shape(val id: Int, val name: String, val wU: Float, val hU: Float, val provider: Class<*>, val radius: Float = 28f) {
        val wide: Boolean get() = wU / hU > 1.25f
    }

    val shapes = listOf(
        Shape(0, "حلقة 24 ساعة", 180f, 180f, PrayerWidgetRing::class.java),
        Shape(1, "شرائح الصلوات", 180f, 180f, PrayerWidgetSegments::class.java),
        Shape(2, "زهرة الصلوات", 180f, 180f, PrayerWidgetPetals::class.java),
        Shape(3, "محراب وجدول", 180f, 180f, PrayerWidgetArch::class.java),
        Shape(4, "صغير", 180f, 180f, PrayerWidgetSmall::class.java, 40f),
        Shape(5, "مسار الشمس", 340f, 170f, PrayerWidgetSun::class.java),
        Shape(6, "القوس الدائري", 340f, 290f, PrayerWidgetArcGauge::class.java),
        Shape(7, "شبكة البطاقات", 340f, 240f, PrayerWidgetGrid::class.java),
        Shape(8, "الخط الزمني", 340f, 300f, PrayerWidgetTimeline::class.java),
        Shape(9, "المربع المدمج", 340f, 200f, PrayerWidgetCompact::class.java),
        Shape(10, "المؤشر الدائري", 300f, 300f, PrayerWidgetGauge::class.java),
        Shape(11, "الأفقي السريع", 340f, 110f, PrayerWidgetStrip::class.java, 24f),
        Shape(12, "زجاجي مصغّر", 340f, 100f, PrayerWidgetPill::class.java, 50f),
        Shape(13, "المزدوج الرأسي", 340f, 230f, PrayerWidgetDual::class.java)
    )

    /** Colours of the text / rings, worked out from the chosen card colour (dark card → white text). */
    internal var BLUE = 0xFF2F6FED.toInt()
    internal var TRACK = 0xFFC9CFDB.toInt()
    internal var MUTED = 0xFF5B6A80.toInt()
    internal var NAVY = Palette2.NAVY
    internal var RED = Palette2.RED
    internal var SOFT = Color.argb(190, 255, 255, 255)
    internal var light = false

    val bgChoices = listOf(
        0xFF0A2463.toInt(), 0xFF1D3C8F.toInt(), 0xFF000000.toInt(), 0xFF1F2933.toInt(), 0xFF0B3D2E.toInt(), 0xFF14532D.toInt(),
        0xFF5B0E1A.toInt(), 0xFF8D0F1E.toInt(), 0xFF3B1E54.toInt(), 0xFF0F4C5C.toInt(), 0xFF4A2C17.toInt(), 0xFF7A5C2E.toInt(),
        0xFF5E6B7D.toInt(), 0xFFFFFFFF.toInt(), 0xFFF3EEE3.toInt(), 0xFFE3EAF6.toInt()
    )

    fun isLight(color: Int): Boolean {
        val l = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return l > 0.6
    }

    /** Lighter version of a colour so it stays visible on dark cards. */
    private fun lift(c: Int, amount: Float): Int {
        val hsv = FloatArray(3); Color.colorToHSV(c, hsv)
        hsv[2] = (hsv[2] + amount).coerceAtMost(1f); hsv[1] = (hsv[1] * (1f - amount * 0.5f))
        return Color.HSVToColor(hsv)
    }

    private fun applyTheme(ctx: Context) {
        light = isLight(Prefs.wBgColor(ctx)) && Prefs.wBgAlpha(ctx) > 0.35f
        val next = Prefs.wNextColor(ctx); val prog = Prefs.wProgColor(ctx)
        if (light) {
            BLUE = prog; TRACK = 0xFFC9CFDB.toInt(); MUTED = 0xFF5B6A80.toInt()
            NAVY = Palette2.NAVY; RED = next; SOFT = Color.argb(190, 255, 255, 255)
        } else {
            BLUE = lift(prog, 0.15f); TRACK = Color.argb(46, 255, 255, 255); MUTED = 0xFFB9C4DC.toInt()
            NAVY = Color.WHITE; RED = lift(next, 0.1f); SOFT = Color.argb(30, 255, 255, 255)
        }
    }

    private var patternBmp: Bitmap? = null
    private fun pattern(ctx: Context): Bitmap? {
        if (patternBmp == null) patternBmp = try {
            ctx.assets.open("arabesque.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        } catch (e: Exception) { null }
        return patternBmp
    }

    private class Ctx(val c: Canvas, val k: Float, val tf: Typeface, val numTf: Typeface)

    private fun minutesOfDay(d: java.util.Date, tz: java.util.TimeZone): Int {
        val cal = Calendar.getInstance(tz).apply { time = d }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    private fun ang(m: Float) = (m / 1440f * 2 * PI - PI / 2).toFloat()

    private fun star(path: Path, cx: Float, cy: Float, r: Float) {
        for (i in 0 until 16) {
            val a = i * PI / 8 - PI / 2
            val rr = if (i % 2 == 1) r * 0.62f else r
            val x = cx + (rr * cos(a)).toFloat(); val y = cy + (rr * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    /** Card in the chosen colour + transparency, with the rosette arabesque behind. */
    fun card(ctx: Context, c: Canvas, w: Float, h: Float, k: Float, radius: Float) {
        val rect = RectF(0f, 0f, w, h)
        val clip = Path().apply { addRoundRect(rect, radius * k, radius * k, Path.Direction.CW) }
        val base = Prefs.wBgColor(ctx)
        val alpha = (Prefs.wBgAlpha(ctx) * 255).toInt().coerceIn(0, 255)
        val hsv = FloatArray(3); Color.colorToHSV(base, hsv)
        val top = Color.HSVToColor(alpha, floatArrayOf(hsv[0], hsv[1], (hsv[2] * 1.25f + 0.04f).coerceAtMost(1f)))
        val bottom = Color.HSVToColor(alpha, floatArrayOf(hsv[0], hsv[1], hsv[2] * 0.7f))
        c.save(); c.clipPath(clip)
        c.drawRect(rect, Paint().apply {
            shader = android.graphics.LinearGradient(0f, 0f, w, h, top, bottom, android.graphics.Shader.TileMode.CLAMP)
        })
        val pat = pattern(ctx)
        if (pat != null) {
            val side = maxOf(w, h)
            val dst = RectF((w - side) / 2f, (h - side) / 2f, (w + side) / 2f, (h + side) / 2f)
            val pp = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                this.alpha = (Prefs.wPattern(ctx) * 255).toInt().coerceIn(0, 255)
                if (light) colorFilter = android.graphics.PorterDuffColorFilter(Palette2.NAVY, android.graphics.PorterDuff.Mode.SRC_IN)
            }
            c.drawBitmap(pat, null, dst, pp)
        }
        c.restore()
        c.drawRoundRect(RectF(0.5f * k, 0.5f * k, w - 0.5f * k, h - 0.5f * k), radius * k, radius * k,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f * k; color = Color.argb(70, 255, 255, 255) })
    }

    private fun Ctx.text(x: Float, y: Float, size: Float, color: Int, t: String, num: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size * k; this.color = color; typeface = if (num) numTf else tf; textAlign = Paint.Align.CENTER
        }
        c.drawText(t, x * k, y * k - (p.ascent() + p.descent()) / 2f, p)
    }

    private fun Ctx.arc(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, color: Int, w: Float, cap: Boolean = true) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = w * k; this.color = color
            strokeCap = if (cap) Paint.Cap.ROUND else Paint.Cap.BUTT
        }
        var sweep = Math.toDegrees((a1 - a0).toDouble()).toFloat()
        if (sweep < 0) sweep += 360f
        c.drawArc(RectF((cx - r) * k, (cy - r) * k, (cx + r) * k, (cy + r) * k), Math.toDegrees(a0.toDouble()).toFloat(), sweep, false, p)
    }

    private fun Ctx.dot(x: Float, y: Float, r: Float, color: Int) =
        c.drawCircle(x * k, y * k, r * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })

    private fun remainingText(state: PrayerUiState): String {
        val ms = state.remainingMs()
        val h = ms / 3_600_000; val m = (ms / 60_000) % 60
        return String.format(Locale.ENGLISH, "%d:%02d", h, m)
    }

    fun render(ctx: Context, shapeId: Int, state: PrayerUiState, px: Int = 600): Bitmap {
        val shape = shapes.firstOrNull { it.id == shapeId } ?: shapes[0]
        val wU = shape.wU
        val hU = shape.hU
        val k = px / wU
        val bmp = Bitmap.createBitmap((wU * k).toInt(), (hU * k).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val tf = Fonts.arabicTf(ctx) ?: Typeface.create("sans-serif", Typeface.BOLD)
        val numTf = Fonts.clockTf(ctx) ?: Typeface.create("sans-serif", Typeface.BOLD)
        applyTheme(ctx)
        card(ctx, c, wU * k, hU * k, k, shape.radius)
        if (shapeId >= 6) {
            WidgetShapes2.draw(shapeId, c, k, wU, hU, tf, numTf, state, shape.radius)
            return bmp
        }
        val x = Ctx(c, k, tf, numTf)
        when (shapeId) {
            1 -> x.segments(state)
            2 -> x.petals(state)
            3 -> x.arch(state)
            4 -> x.small(state)
            5 -> x.sun(state)
            else -> x.ring(state)
        }
        return bmp
    }

    private fun mins(state: PrayerUiState): List<Float> {
        val tz = java.util.TimeZone.getTimeZone(state.city.tz)
        return state.items.map { minutesOfDay(it.time, tz).toFloat() }
    }

    private fun nowMin(state: PrayerUiState): Float {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone(state.city.tz))
        return (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).toFloat()
    }

    private fun prevMin(state: PrayerUiState): Float {
        val tz = java.util.TimeZone.getTimeZone(state.city.tz)
        return minutesOfDay(java.util.Date(state.prevMillis), tz).toFloat()
    }

    private fun Ctx.ring(s: PrayerUiState) {
        val cx = 90f; val r = 44f
        arc(cx, cx, r, 0f, (2 * PI).toFloat() - 0.0001f, TRACK, 6f)
        arc(cx, cx, r, ang(prevMin(s)), ang(nowMin(s)), BLUE, 6f)
        val m = mins(s)
        s.items.forEachIndexed { i, it ->
            val a = ang(m[i]); val nx = i == s.nextIndex
            dot(cx + r * cos(a), cx + r * sin(a), if (nx) 5f else 3.5f, if (nx) RED else NAVY)
            val lx = cx + (r + 24) * cos(a); val ly = cx + (r + 24) * sin(a)
            text(lx, ly - 5f, 8f, if (nx) RED else NAVY, it.name)
            text(lx, ly + 5.5f, 7.5f, if (nx) RED else MUTED, it.label)
        }
        val na = ang(nowMin(s))
        dot(cx + r * cos(na), cx + r * sin(na), 4f, if (light) Color.WHITE else Palette2.NAVY_DEEP)
        arc(cx + r * cos(na), cx + r * sin(na), 3f, 0f, 6.28f, BLUE, 2.2f)
        text(cx, cx - 12f, 9.5f, RED, s.nextName)
        text(cx, cx + 4f, 16f, NAVY, remainingText(s), num = true)
        text(cx, cx + 18f, 7.5f, MUTED, "متبقي")
    }

    private fun Ctx.segments(s: PrayerUiState) {
        val cx = 90f; val r = 46f; val g = 0.05f
        val m = mins(s).toMutableList(); m.add(m[0] + 1440f)
        val cur = (s.nextIndex + 5) % 6
        for (i in 0 until 6) {
            val col = when {
                i == cur -> TRACK
                s.isTomorrow -> BLUE
                i < cur -> BLUE
                else -> TRACK
            }
            arc(cx, cx, r, ang(m[i]) + g, ang(m[i + 1]) - g, col, 11f)
        }
        val curStart = if (cur == 5 && nowMin(s) < m[0]) m[5] - 1440f else m[cur]
        arc(cx, cx, r, ang(curStart) + g, ang(nowMin(s)), RED, 11f)
        s.items.forEachIndexed { i, it ->
            val a = ang(m[i]); val nx = i == s.nextIndex
            val lx = cx + (r + 25) * cos(a); val ly = cx + (r + 25) * sin(a)
            text(lx, ly - 5f, 8f, if (nx) RED else NAVY, it.name)
            text(lx, ly + 5.5f, 7.5f, if (nx) RED else MUTED, it.label)
        }
        text(cx, cx - 10f, 8.5f, MUTED, "${s.nextName} بعد")
        text(cx, cx + 6f, 17f, NAVY, remainingText(s), num = true)
    }

    private fun Ctx.petals(s: PrayerUiState) {
        val cx = 90f
        dot(cx, cx, 30f, SOFT)
        arc(cx, cx, 30f, 0f, 6.283f, BLUE, 4f)
        s.items.forEachIndexed { i, it ->
            val a = (-PI / 2 + i * PI / 3).toFloat()
            val x = cx + 58 * cos(a); val y = cx + 58 * sin(a)
            val nx = i == s.nextIndex
            dot(x, y, 21f, if (nx) RED else SOFT)
            if (!nx) arc(x, y, 21f, 0f, 6.283f, TRACK, 0.8f)
            text(x, y - 5f, 7.5f, if (nx) Color.WHITE else NAVY, it.name)
            text(x, y + 6f, 7f, if (nx) Color.WHITE else MUTED, it.label)
        }
        text(cx, cx - 7f, 8f, RED, s.nextName)
        text(cx, cx + 7f, 12f, NAVY, remainingText(s), num = true)
    }

    private fun Ctx.arch(s: PrayerUiState) {
        val p = Path().apply {
            moveTo(40 * k, 168 * k); lineTo(40 * k, 80 * k)
            quadTo(40 * k, 30 * k, 90 * k, 16 * k); quadTo(140 * k, 30 * k, 140 * k, 80 * k); lineTo(140 * k, 168 * k)
        }
        c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f * k; color = if (light) Color.argb(90, 10, 36, 99) else Color.argb(80, 255, 255, 255) })
        text(90f, 46f, 9f, RED, s.nextName)
        text(90f, 62f, 16f, NAVY, remainingText(s), num = true)
        text(90f, 77f, 7.5f, MUTED, "متبقي")
        val name = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8f * k; typeface = tf; textAlign = Paint.Align.RIGHT }
        val time = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8f * k; typeface = tf; textAlign = Paint.Align.LEFT }
        s.items.forEachIndexed { i, it ->
            val y = 95f + i * 12.5f
            val nx = i == s.nextIndex
            if (nx) c.drawRoundRect(RectF(48 * k, (y - 6) * k, 132 * k, (y + 6) * k), 6 * k, 6 * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED })
            name.color = if (nx) Color.WHITE else NAVY
            time.color = if (nx) Color.WHITE else MUTED
            val by = y * k - (name.ascent() + name.descent()) / 2f
            c.drawText(it.name, 126 * k, by, name)
            c.drawText(it.label, 54 * k, by, time)
        }
    }

    private fun Ctx.small(s: PrayerUiState) {
        val cx = 90f; val r = 50f
        arc(cx, cx, r, 0f, 6.283f, TRACK, 9f)
        arc(cx, cx, r, (-PI / 2).toFloat(), (-PI / 2 + 2 * PI * s.progress()).toFloat(), BLUE, 9f)
        text(cx, cx - 16f, 12f, RED, s.nextName)
        text(cx, cx + 4f, 22f, NAVY, remainingText(s), num = true)
        text(cx, cx + 23f, 10f, MUTED, s.nextLabel)
    }

    private fun Ctx.sun(s: PrayerUiState) {
        val cx = 170f; val cy = 128f; val r = 100f
        val m = mins(s)
        val start = m[0]; val end = m[5]
        fun sa(v: Float) = (PI + ((v - start) / (end - start)).coerceIn(0f, 1f) * PI).toFloat()
        arc(cx, cy, r, PI.toFloat(), (2 * PI).toFloat(), TRACK, 5f)
        val now = nowMin(s)
        if (now > start) arc(cx, cy, r, PI.toFloat(), sa(now), BLUE, 5f)
        s.items.forEachIndexed { i, it ->
            val t = sa(m[i]); val nx = i == s.nextIndex
            dot(cx + r * cos(t), cy + r * sin(t), 4.5f, if (nx) RED else NAVY)
            val lx = cx + (r - 24) * cos(t); val ly = cy + (r - 24) * sin(t)
            text(lx, ly - 5f, 8.5f, if (nx) RED else NAVY, it.name)
            text(lx, ly + 6f, 8f, if (nx) RED else MUTED, it.label)
        }
        c.drawLine(40 * k, cy * k, 300 * k, cy * k, Paint().apply { color = TRACK; strokeWidth = 1f * k })
        text(cx, cy + 17f, 15f, NAVY, remainingText(s), num = true)
        text(cx, cy + 32f, 8.5f, RED, "${s.nextName} ${s.nextLabel}")
    }

    /** Digital clock widget rendered as a picture so it can use the chosen font and colours. */
    fun digital(ctx: Context, state: PrayerUiState, px: Int = 640): Bitmap {
        val w = px; val h = px / 2
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val k = w / 340f
        applyTheme(ctx)
        card(ctx, c, w.toFloat(), h.toFloat(), k, 28f)
        val main = NAVY
        var acc = Prefs.accent(ctx)
        if (!light && acc == Palette2.RED) acc = RED
        if (light && acc == Color.WHITE) acc = RED
        if (!light && acc == Prefs.wBgColor(ctx)) acc = Color.WHITE
        val cal = Calendar.getInstance()
        val hh = String.format(Locale.ENGLISH, "%02d", cal.get(Calendar.HOUR).let { if (it == 0) 12 else it })
        val mm = String.format(Locale.ENGLISH, "%02d", cal.get(Calendar.MINUTE))
        val tf = Fonts.arabicTf(ctx) ?: Typeface.create("sans-serif", Typeface.BOLD)
        val pair = Fonts.clockPair(ctx)
        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = pair.hours; textSize = h * 0.56f }
        val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = pair.minutes; textSize = h * 0.56f }
        if (pair.fakeBold) { hp.style = Paint.Style.FILL_AND_STROKE; hp.strokeWidth = h * 0.012f }
        val gap = h * 0.03f
        var tw = hp.measureText(hh) + gap + mp.measureText(mm)
        if (tw > w * 0.88f) { val f = w * 0.88f / tw; hp.textSize *= f; mp.textSize *= f; hp.strokeWidth *= f; tw *= f }
        val x0 = (w - tw) / 2f
        val y = h * 0.57f - (hp.ascent() + hp.descent()) / 2f
        hp.color = Prefs.hourColor(ctx).takeIf { it != 0 } ?: main; c.drawText(hh, x0, y, hp)
        mp.color = acc; c.drawText(mm, x0 + hp.measureText(hh) + gap, y, mp)

        // date — Gregorian line + Hijri line under it
        val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = h * 0.098f; color = main; textAlign = Paint.Align.CENTER }
        c.drawText(java.text.SimpleDateFormat("EEEE، d MMMM", Locale("ar", "EG")).format(cal.time), w / 2f, h * 0.145f, dp)
        val hjp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = h * 0.088f; color = acc; textAlign = Paint.Align.CENTER }
        val hijriTxt = DateText.hijri(cal.timeInMillis)
        if (hijriTxt.isNotEmpty()) c.drawText(hijriTxt, w / 2f, h * 0.255f, hjp)

        // bottom row (RTL): prayer + time on the right, progress bar in the middle, remaining on the left
        val warn = state.remainingMs() <= Prefs.warnMin(ctx) * 60_000L
        val barCol = if (warn) 0xFFFF4848.toInt() else main
        val by = h * 0.90f
        val pad = w * 0.055f
        val np = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = h * 0.10f; color = main; textAlign = Paint.Align.RIGHT }
        val nameTxt = "${state.nextName}  ${state.nextLabel}"
        c.drawText(nameTxt, w - pad, by, np)
        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = h * 0.09f; color = barCol; textAlign = Paint.Align.LEFT }
        val ms = state.remainingMs()
        val rh = ms / 3_600_000; val rm = (ms / 60_000) % 60 + if (ms % 60_000 > 0) 1 else 0
        val remTxt = when {
            rh > 0 -> String.format(Locale.ENGLISH, "باقي %d:%02d", rh, rm)
            else -> "باقي $rm د"
        }
        c.drawText(remTxt, pad, by, rp)
        val x1 = pad + rp.measureText(remTxt) + w * 0.03f
        val x2 = w - pad - np.measureText(nameTxt) - w * 0.03f
        if (x2 - x1 > w * 0.06f) {
            val cy = by + (np.ascent() + np.descent()) / 2f
            val th = h * 0.028f
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(main, 60) }
            c.drawRoundRect(RectF(x1, cy - th, x2, cy + th), th, th, track)
            val fx = x2 - (x2 - x1) * state.progress().coerceIn(0f, 1f)
            track.color = barCol
            c.drawRoundRect(RectF(fx, cy - th, x2, cy + th), th, th, track)
        }
        return b
    }
}

object WidgetUpdater {
    const val ACTION_REFRESH = "com.mohamed.prayercircle.REFRESH"

    private fun openApp(ctx: Context): PendingIntent =
        PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun updateAll(ctx: Context) {
        try { FajrAlarm.schedule(ctx) } catch (_: Exception) {}
        val mgr = AppWidgetManager.getInstance(ctx)
        val state = PrayerCalculator.getPrayerState(ctx)
        var any = false
        WidgetArt.shapes.forEach { shape ->
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, shape.provider))
            if (ids.isNotEmpty()) {
                any = true
                val v = RemoteViews(ctx.packageName, R.layout.widget_image)
                v.setImageViewBitmap(R.id.image, WidgetArt.render(ctx, shape.id, state))
                v.setOnClickPendingIntent(R.id.root, openApp(ctx))
                ids.forEach { mgr.updateAppWidget(it, v) }
            }
        }
        val dIds = mgr.getAppWidgetIds(ComponentName(ctx, ClockWidgetProvider::class.java))
        if (dIds.isNotEmpty()) {
            any = true
            val v = RemoteViews(ctx.packageName, R.layout.widget_image)
            v.setImageViewBitmap(R.id.image, WidgetArt.digital(ctx, state))
            v.setOnClickPendingIntent(R.id.root, openApp(ctx))
            dIds.forEach { mgr.updateAppWidget(it, v) }
        }
        mgr.getAppWidgetIds(ComponentName(ctx, AnalogWidgetProvider::class.java)).forEach {
            mgr.updateAppWidget(it, analogViews(ctx))
        }
        schedule(ctx, any)
    }

    /** Refresh at the next minute while any picture-based widget is on the home screen. */
    private fun schedule(ctx: Context, everyMinute: Boolean) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val i = Intent(ctx, PrayerWidgetRing::class.java).setAction(ACTION_REFRESH)
        val pi = PendingIntent.getBroadcast(ctx, 7, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val now = System.currentTimeMillis()
        val t = if (everyMinute) now - now % 60_000L + 60_000L + 500L else now + 15 * 60_000L
        am.setWindow(AlarmManager.RTC, t, 5_000L, pi)
    }

    fun analogViews(ctx: Context): RemoteViews {
        val v = RemoteViews(ctx.packageName, R.layout.widget_analog)
        var style = ClockRenderer.style(Prefs.clockStyle(ctx))
        if (style.digital) style = ClockRenderer.style(3)
        val size = 480
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val look = ClockRenderer.Look(null, Prefs.accent(ctx), Fonts.clockTf(ctx), Fonts.arabicTf(ctx))
        ClockRenderer.draw(Canvas(b), size / 2f, size / 2f, size / 2f, style.id, look, Calendar.getInstance(), hands = false, seconds = false)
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

class PrayerWidgetRing : BaseWidgetProvider()
class PrayerWidgetSegments : BaseWidgetProvider()
class PrayerWidgetPetals : BaseWidgetProvider()
class PrayerWidgetArch : BaseWidgetProvider()
class PrayerWidgetSmall : BaseWidgetProvider()
class PrayerWidgetSun : BaseWidgetProvider()
class PrayerWidgetArcGauge : BaseWidgetProvider()
class PrayerWidgetGrid : BaseWidgetProvider()
class PrayerWidgetTimeline : BaseWidgetProvider()
class PrayerWidgetCompact : BaseWidgetProvider()
class PrayerWidgetGauge : BaseWidgetProvider()
class PrayerWidgetStrip : BaseWidgetProvider()
class PrayerWidgetPill : BaseWidgetProvider()
class PrayerWidgetDual : BaseWidgetProvider()
class ClockWidgetProvider : BaseWidgetProvider()
class AnalogWidgetProvider : BaseWidgetProvider()

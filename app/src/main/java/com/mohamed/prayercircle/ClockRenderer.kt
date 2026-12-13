package com.mohamed.prayercircle

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** Draws every clock face used by the app, the widgets and the live wallpaper. */
object ClockRenderer {

    class Style(val id: Int, val name: String, val dark: Boolean, val digital: Boolean = false)

    val styles = listOf(
        Style(0, "كلاسيك", false),
        Style(1, "أرقام عربية", false),
        Style(2, "روماني", false),
        Style(3, "كحلي فاخر", true),
        Style(4, "زجاجي", true),
        Style(5, "رياضي", true),
        Style(6, "أحمر ملكي", true),
        Style(7, "الحلقة", true, digital = true),
        Style(8, "ممتد (طويل)", true, digital = true),
        Style(9, "رقمي مزدوج", true, digital = true),
        Style(10, "كبسولة", true, digital = true),
        Style(11, "أفقي", true, digital = true)
    )

    fun style(id: Int): Style = styles.firstOrNull { it.id == id } ?: styles[0]

    /** primary = hours / hands colour (null = style default), accent = minutes / second hand. */
    class Look(val primary: Int?, val accent: Int, val numTf: Typeface?, val textTf: Typeface?)

    private val BLACK_TF: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
    private val BOLD_TF: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    private val MED_TF: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val SERIF_TF: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val COND_TF: Typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)

    private val ARABIC = listOf("١٢", "١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "١٠", "١١")
    private val ROMAN = listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")
    private val LATIN = listOf("12", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")

    private fun paint() = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(
        c: Canvas, cx: Float, cy: Float, r: Float, styleId: Int, accent: Int, cal: Calendar,
        hands: Boolean = true, seconds: Boolean = true
    ) = draw(c, cx, cy, r, styleId, Look(null, accent, null, null), cal, hands, seconds)

    private var look = Look(null, Palette2.RED, null, null)
    private fun numTf(def: Typeface) = look.numTf ?: def
    private fun txtTf(def: Typeface) = look.textTf ?: def
    private fun prim(def: Int) = look.primary ?: def

    fun draw(
        c: Canvas, cx: Float, cy: Float, r: Float, styleId: Int, lk: Look, cal: Calendar,
        hands: Boolean = true, seconds: Boolean = true
    ) {
        look = lk
        val accent = lk.accent
        val h = cal.get(Calendar.HOUR)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        val hourA = (h + m / 60f) * 30f
        val minA = (m + s / 60f) * 6f
        val secA = s * 6f
        val t = Hands(hourA, minA, secA, hands, seconds)
        when (styleId) {
            0 -> classic(c, cx, cy, r, accent, t)
            1 -> arabic(c, cx, cy, r, accent, t)
            2 -> roman(c, cx, cy, r, accent, t)
            3 -> navyLux(c, cx, cy, r, accent, t, cal)
            4 -> glass(c, cx, cy, r, accent, t)
            5 -> sport(c, cx, cy, r, accent, t)
            6 -> royalRed(c, cx, cy, r, accent, t)
            7 -> ring(c, cx, cy, r, accent, cal, seconds)
            8 -> digitalWide(c, cx, cy, r, accent, cal)
            9 -> digitalStacked(c, cx, cy, r, accent, cal)
            10 -> capsule(c, cx, cy, r, accent, cal)
            11 -> horizontal(c, cx, cy, r, accent, cal)
            else -> classic(c, cx, cy, r, accent, t)
        }
    }

    private class Hands(val hour: Float, val min: Float, val sec: Float, val show: Boolean, val seconds: Boolean)

    // ---------- helpers ----------

    private fun ticks(
        c: Canvas, cx: Float, cy: Float, outer: Float,
        minorLen: Float, majorLen: Float, minorW: Float, majorW: Float,
        minorColor: Int, majorColor: Int, skipMajor: Boolean = false
    ) {
        val p = paint().apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        for (i in 0 until 60) {
            val major = i % 5 == 0
            if (major && skipMajor) continue
            val a = Math.toRadians(i * 6.0 - 90.0)
            val len = if (major) majorLen else minorLen
            p.color = if (major) majorColor else minorColor
            p.strokeWidth = if (major) majorW else minorW
            c.drawLine(
                cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat(),
                cx + (cos(a) * (outer - len)).toFloat(), cy + (sin(a) * (outer - len)).toFloat(), p
            )
        }
    }

    private fun numerals(
        c: Canvas, cx: Float, cy: Float, radius: Float, labels: List<String>, size: Float,
        color: Int, tf: Typeface, only: Set<Int>? = null, quarterColor: Int? = null, arabicText: Boolean = false
    ) {
        val p = paint().apply { textSize = size; typeface = if (arabicText) txtTf(tf) else numTf(tf); textAlign = Paint.Align.CENTER }
        for (i in 0 until 12) {
            if (only != null && i !in only) continue
            val a = Math.toRadians(i * 30.0 - 90.0)
            p.color = if (quarterColor != null && i % 3 == 0) quarterColor else color
            val x = cx + (cos(a) * radius).toFloat()
            val y = cy + (sin(a) * radius).toFloat() - (p.ascent() + p.descent()) / 2f
            c.drawText(labels[i], x, y, p)
        }
    }

    private fun hand(c: Canvas, cx: Float, cy: Float, angle: Float, len: Float, w: Float, color: Int, tail: Float) {
        val p = paint().apply { this.color = color }
        c.save()
        c.rotate(angle, cx, cy)
        c.drawRoundRect(RectF(cx - w / 2f, cy - len, cx + w / 2f, cy + tail), w / 2f, w / 2f, p)
        c.restore()
    }

    private fun stdHands(
        c: Canvas, cx: Float, cy: Float, r: Float, t: Hands, handColor: Int, secColor: Int, capColor: Int,
        hourW: Float = 0.075f, minW: Float = 0.048f
    ) {
        if (!t.show) return
        @Suppress("NAME_SHADOWING") val handColor = prim(handColor)
        val shadow = paint().apply { color = Color.argb(45, 0, 0, 0) }
        // soft shadow under hands
        c.save(); c.translate(r * 0.012f, r * 0.02f)
        hand(c, cx, cy, t.hour, r * 0.5f, r * hourW, shadow.color, r * 0.08f)
        hand(c, cx, cy, t.min, r * 0.76f, r * minW, shadow.color, r * 0.1f)
        c.restore()
        hand(c, cx, cy, t.hour, r * 0.5f, r * hourW, handColor, r * 0.08f)
        hand(c, cx, cy, t.min, r * 0.76f, r * minW, handColor, r * 0.1f)
        if (t.seconds) {
            hand(c, cx, cy, t.sec, r * 0.84f, r * 0.016f, secColor, r * 0.2f)
            val tip = paint().apply { color = secColor }
            val a = Math.toRadians(t.sec - 90.0)
            c.drawCircle(cx - (cos(a) * r * 0.16f).toFloat(), cy - (sin(a) * r * 0.16f).toFloat(), r * 0.032f, tip)
        }
        val p = paint()
        p.color = capColor; c.drawCircle(cx, cy, r * 0.055f, p)
        p.color = Color.WHITE; c.drawCircle(cx, cy, r * 0.022f, p)
    }

    private fun fillDial(c: Canvas, cx: Float, cy: Float, r: Float, inner: Int, outer: Int) {
        val p = paint()
        p.shader = RadialGradient(cx, cy - r * 0.25f, r * 1.25f, inner, outer, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
    }

    private fun ringStroke(c: Canvas, cx: Float, cy: Float, radius: Float, w: Float, color: Int) {
        val p = paint().apply { style = Paint.Style.STROKE; strokeWidth = w; this.color = color }
        c.drawCircle(cx, cy, radius, p)
    }

    private fun isReddish(color: Int): Boolean =
        Color.red(color) > 170 && Color.green(color) < 110 && Color.blue(color) < 120

    // ---------- analog styles ----------

    private fun classic(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands) {
        fillDial(c, cx, cy, r, Color.WHITE, 0xFFE4EAF4.toInt())
        ringStroke(c, cx, cy, r - r * 0.03f, r * 0.06f, Palette2.NAVY)
        ringStroke(c, cx, cy, r * 0.905f, r * 0.012f, accent)
        ticks(c, cx, cy, r * 0.87f, r * 0.04f, r * 0.1f, r * 0.012f, r * 0.03f, 0xFF8796AE.toInt(), Palette2.NAVY)
        numerals(c, cx, cy, r * 0.64f, LATIN, r * 0.17f, Palette2.NAVY, BOLD_TF)
        val lbl = paint().apply {
            color = accent; textSize = r * 0.07f; typeface = txtTf(MED_TF); textAlign = Paint.Align.CENTER; letterSpacing = 0.2f
        }
        c.drawText("PRAYER", cx, cy + r * 0.38f, lbl)
        stdHands(c, cx, cy, r, t, Palette2.NAVY, accent, accent)
    }

    private fun arabic(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands) {
        fillDial(c, cx, cy, r, Color.WHITE, 0xFFF1F3F8.toInt())
        ringStroke(c, cx, cy, r - r * 0.04f, r * 0.08f, accent)
        ringStroke(c, cx, cy, r * 0.88f, r * 0.01f, Palette2.NAVY)
        val dot = paint().apply { color = 0xFF9AA6BA.toInt() }
        for (i in 0 until 60) {
            if (i % 5 == 0) continue
            val a = Math.toRadians(i * 6.0 - 90.0)
            c.drawCircle(cx + (cos(a) * r * 0.84f).toFloat(), cy + (sin(a) * r * 0.84f).toFloat(), r * 0.012f, dot)
        }
        numerals(c, cx, cy, r * 0.68f, ARABIC, r * 0.2f, Palette2.NAVY, BOLD_TF, quarterColor = accent, arabicText = true)
        stdHands(c, cx, cy, r, t, Palette2.NAVY, accent, Palette2.NAVY)
    }

    private fun roman(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands) {
        fillDial(c, cx, cy, r, 0xFFFFFDF7.toInt(), 0xFFF1EADB.toInt())
        ringStroke(c, cx, cy, r - r * 0.05f, r * 0.1f, Palette2.NAVY)
        ringStroke(c, cx, cy, r * 0.86f, r * 0.008f, Palette2.NAVY)
        ringStroke(c, cx, cy, r * 0.8f, r * 0.008f, Palette2.NAVY)
        ticks(c, cx, cy, r * 0.86f, r * 0.06f, r * 0.06f, r * 0.008f, r * 0.02f, Palette2.NAVY, Palette2.NAVY)
        numerals(c, cx, cy, r * 0.65f, ROMAN, r * 0.13f, Palette2.NAVY, SERIF_TF)
        stdHands(c, cx, cy, r, t, Palette2.NAVY, accent, Palette2.NAVY, hourW = 0.06f, minW = 0.036f)
    }

    private fun navyLux(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands, cal: Calendar) {
        fillDial(c, cx, cy, r, 0xFF2A4AA0.toInt(), Palette2.NAVY_DEEP)
        ringStroke(c, cx, cy, r * 0.97f, r * 0.02f, Color.argb(170, 255, 255, 255))
        ticks(c, cx, cy, r * 0.9f, r * 0.04f, 0f, r * 0.01f, 0f, Color.argb(140, 255, 255, 255), 0, skipMajor = true)
        val bar = paint().apply { color = Color.WHITE; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
        for (i in 0 until 12) {
            if (i == 0 || i == 3) continue
            val a = Math.toRadians(i * 30.0 - 90.0)
            bar.strokeWidth = r * if (i % 3 == 0) 0.06f else 0.042f
            val o = r * 0.86f; val inn = r * if (i % 3 == 0) 0.66f else 0.72f
            c.drawLine(cx + (cos(a) * o).toFloat(), cy + (sin(a) * o).toFloat(),
                cx + (cos(a) * inn).toFloat(), cy + (sin(a) * inn).toFloat(), bar)
        }
        // 12 o'clock: accent triangle
        val tri = Path().apply {
            moveTo(cx, cy - r * 0.66f); lineTo(cx - r * 0.07f, cy - r * 0.86f); lineTo(cx + r * 0.07f, cy - r * 0.86f); close()
        }
        c.drawPath(tri, paint().apply { color = accent })
        // date window at 3
        val box = RectF(cx + r * 0.56f, cy - r * 0.1f, cx + r * 0.84f, cy + r * 0.1f)
        c.drawRoundRect(box, r * 0.03f, r * 0.03f, paint().apply { color = Color.WHITE })
        val dp = paint().apply {
            color = Palette2.NAVY; textSize = r * 0.13f; typeface = BOLD_TF; textAlign = Paint.Align.CENTER
        }
        c.drawText(cal.get(Calendar.DAY_OF_MONTH).toString(), box.centerX(), box.centerY() - (dp.ascent() + dp.descent()) / 2f, dp)
        stdHands(c, cx, cy, r, t, Color.WHITE, accent, accent)
    }

    private fun glass(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands) {
        c.drawCircle(cx, cy, r, paint().apply { color = Color.argb(70, 0, 0, 0) })
        ringStroke(c, cx, cy, r * 0.98f, r * 0.02f, Color.argb(150, 255, 255, 255))
        val bar = paint().apply { color = Color.WHITE; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90.0)
            val q = i % 3 == 0
            bar.strokeWidth = r * if (q) 0.05f else 0.03f
            bar.color = if (i == 0) accent else Color.WHITE
            val o = r * 0.9f; val inn = r * if (q) 0.72f else 0.8f
            c.drawLine(cx + (cos(a) * o).toFloat(), cy + (sin(a) * o).toFloat(),
                cx + (cos(a) * inn).toFloat(), cy + (sin(a) * inn).toFloat(), bar)
        }
        stdHands(c, cx, cy, r, t, Color.WHITE, accent, accent)
    }

    private fun sport(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands) {
        fillDial(c, cx, cy, r, 0xFF2A2F3B.toInt(), 0xFF101319.toInt())
        ringStroke(c, cx, cy, r * 0.92f, r * 0.15f, 0xFF1B1F28.toInt())
        val num = paint().apply {
            color = Color.argb(200, 255, 255, 255); textSize = r * 0.075f; typeface = numTf(COND_TF); textAlign = Paint.Align.CENTER
        }
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90.0)
            val label = String.format(Locale.ENGLISH, "%02d", if (i == 0) 60 else i * 5)
            val x = cx + (cos(a) * r * 0.92f).toFloat()
            val y = cy + (sin(a) * r * 0.92f).toFloat() - (num.ascent() + num.descent()) / 2f
            c.drawText(label, x, y, num)
        }
        ticks(c, cx, cy, r * 0.84f, r * 0.04f, r * 0.09f, r * 0.01f, r * 0.028f, Color.argb(150, 255, 255, 255), accent)
        numerals(c, cx, cy, r * 0.6f, LATIN, r * 0.2f, Color.WHITE, BLACK_TF, only = setOf(0, 3, 6, 9))
        val lbl = paint().apply {
            color = accent; textSize = r * 0.065f; typeface = BOLD_TF; textAlign = Paint.Align.CENTER; letterSpacing = 0.25f
        }
        c.drawText("CHRONO", cx, cy + r * 0.34f, lbl)
        stdHands(c, cx, cy, r, t, Color.WHITE, accent, accent)
    }

    private fun royalRed(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, t: Hands) {
        fillDial(c, cx, cy, r, 0xFFF04A56.toInt(), Palette2.RED_DEEP)
        ringStroke(c, cx, cy, r * 0.97f, r * 0.03f, Color.WHITE)
        ticks(c, cx, cy, r * 0.9f, r * 0.035f, r * 0.09f, r * 0.01f, r * 0.03f, Color.argb(150, 255, 255, 255), Color.WHITE)
        numerals(c, cx, cy, r * 0.64f, LATIN, r * 0.2f, Color.WHITE, BLACK_TF, only = setOf(0, 3, 6, 9))
        val sec = if (isReddish(accent)) Color.WHITE else accent
        stdHands(c, cx, cy, r, t, Color.WHITE, sec, Palette2.NAVY)
    }

    // ---------- digital / hybrid ----------

    private fun two(n: Int) = String.format(Locale.ENGLISH, "%02d", n)
    private fun hour12(cal: Calendar): Int = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }

    private fun fitText(p: Paint, text: String, maxW: Float, startSize: Float) {
        p.textSize = startSize
        val w = p.measureText(text)
        if (w > maxW) p.textSize = startSize * maxW / w
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, cal: Calendar, seconds: Boolean) {
        c.drawCircle(cx, cy, r, paint().apply { color = Color.argb(60, 0, 0, 0) })
        val track = r * 0.86f
        val sw = r * 0.07f
        val p = paint().apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
        p.color = Color.argb(55, 255, 255, 255)
        c.drawCircle(cx, cy, track, p)
        val m = cal.get(Calendar.MINUTE); val s = cal.get(Calendar.SECOND)
        p.color = accent
        p.shader = null
        val sweep = ((m + s / 60f) / 60f * 360f).coerceAtLeast(2f)
        c.drawArc(RectF(cx - track, cy - track, cx + track, cy + track), -90f, sweep, false, p)
        val dot = paint().apply { color = Color.WHITE }
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90.0)
            c.drawCircle(cx + (cos(a) * r * 0.72f).toFloat(), cy + (sin(a) * r * 0.72f).toFloat(), r * 0.018f, dot)
        }
        val ha = Math.toRadians((cal.get(Calendar.HOUR) + m / 60.0) * 30.0 - 90.0)
        c.drawCircle(cx + (cos(ha) * r * 0.72f).toFloat(), cy + (sin(ha) * r * 0.72f).toFloat(), r * 0.05f, paint().apply { color = accent })
        if (seconds) {
            val sa = Math.toRadians(s * 6.0 - 90.0)
            c.drawCircle(cx + (cos(sa) * track).toFloat(), cy + (sin(sa) * track).toFloat(), sw * 0.32f, dot)
        }
        val tp = paint().apply { color = prim(Color.WHITE); typeface = numTf(BLACK_TF); textAlign = Paint.Align.CENTER }
        val txt = "${two(hour12(cal))}:${two(m)}"
        fitText(tp, txt, r * 1.15f, r * 0.42f)
        c.drawText(txt, cx, cy - (tp.ascent() + tp.descent()) / 2f - r * 0.04f, tp)
        val dp = paint().apply {
            color = Color.argb(200, 255, 255, 255); textSize = r * 0.1f; typeface = txtTf(MED_TF); textAlign = Paint.Align.CENTER
        }
        val d = java.text.SimpleDateFormat("EEE d MMM", Locale("ar", "EG")).format(cal.time)
        c.drawText(d, cx, cy + r * 0.3f, dp)
    }

    private fun digitalWide(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, cal: Calendar) {
        val hh = two(hour12(cal)); val mm = two(cal.get(Calendar.MINUTE))
        val p = paint().apply { typeface = numTf(BLACK_TF); textAlign = Paint.Align.LEFT; letterSpacing = if (look.numTf == null) -0.04f else 0f }
        fitText(p, hh + mm, r * 1.9f, r * 0.95f)
        val wH = p.measureText(hh); val wM = p.measureText(mm)
        val x0 = cx - (wH + wM) / 2f
        val y = cy - (p.ascent() + p.descent()) / 2f + r * 0.08f
        p.setShadowLayer(r * 0.04f, 0f, r * 0.02f, Color.argb(90, 0, 0, 0))
        p.color = prim(Color.WHITE); c.drawText(hh, x0, y, p)
        p.color = accent; c.drawText(mm, x0 + wH, y, p)
        val dp = paint().apply {
            color = Color.WHITE; textSize = r * 0.13f; typeface = txtTf(BOLD_TF); textAlign = Paint.Align.CENTER
            setShadowLayer(r * 0.03f, 0f, r * 0.01f, Color.argb(90, 0, 0, 0))
        }
        val d = java.text.SimpleDateFormat("EEEE، d MMMM", Locale("ar", "EG")).format(cal.time)
        c.drawText(d, cx, y + p.ascent() - r * 0.06f, dp)
    }

    private fun digitalStacked(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, cal: Calendar) {
        val hh = two(hour12(cal)); val mm = two(cal.get(Calendar.MINUTE))
        val p = paint().apply { typeface = numTf(BLACK_TF); textAlign = Paint.Align.CENTER; letterSpacing = if (look.numTf == null) -0.02f else 0f }
        fitText(p, "88", r * 1.3f, r * 0.9f)
        p.setShadowLayer(r * 0.04f, 0f, r * 0.02f, Color.argb(90, 0, 0, 0))
        val lineH = -p.ascent() * 0.82f
        p.color = prim(Color.WHITE); c.drawText(hh, cx, cy - r * 0.04f, p)
        p.color = accent; c.drawText(mm, cx, cy - r * 0.04f + lineH, p)
        val lp = paint().apply { color = accent; strokeWidth = r * 0.02f; strokeCap = Paint.Cap.ROUND }
        c.drawLine(cx - r * 0.35f, cy + r * 0.02f - lineH * 0.06f, cx + r * 0.35f, cy + r * 0.02f - lineH * 0.06f, lp)
        val dp = paint().apply {
            color = Color.WHITE; textSize = r * 0.11f; typeface = txtTf(BOLD_TF); textAlign = Paint.Align.CENTER
            setShadowLayer(r * 0.03f, 0f, r * 0.01f, Color.argb(90, 0, 0, 0))
        }
        val d = java.text.SimpleDateFormat("EEEE d MMMM", Locale("ar", "EG")).format(cal.time)
        c.drawText(d, cx, cy - r * 0.04f - lineH - r * 0.05f, dp)
    }

    private fun capsule(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, cal: Calendar) {
        val hh = two(hour12(cal)); val mm = two(cal.get(Calendar.MINUTE))
        val w = r * 1.9f; val h = r * 0.85f
        val rect = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        c.drawRoundRect(rect, h / 2f, h / 2f, paint().apply { color = Color.argb(70, 0, 0, 0) })
        c.drawRoundRect(rect, h / 2f, h / 2f, paint().apply { style = Paint.Style.STROKE; strokeWidth = r * 0.025f; color = Color.argb(150, 255, 255, 255) })
        val p = paint().apply { typeface = numTf(BLACK_TF); textAlign = Paint.Align.LEFT }
        val txt = "$hh:$mm"
        fitText(p, txt, w * 0.78f, h * 0.7f)
        val y = cy - (p.ascent() + p.descent()) / 2f
        val wH = p.measureText("$hh:"); val total = p.measureText(txt)
        val x0 = cx - total / 2f
        p.color = prim(Color.WHITE); c.drawText("$hh:", x0, y, p)
        p.color = accent; c.drawText(mm, x0 + wH, y, p)
        val dp = paint().apply { color = Color.WHITE; textSize = r * 0.12f; typeface = txtTf(BOLD_TF); textAlign = Paint.Align.CENTER }
        val d = java.text.SimpleDateFormat("EEEE، d MMMM", Locale("ar", "EG")).format(cal.time)
        c.drawText(d, cx, rect.top - r * 0.1f, dp)
    }

    private fun horizontal(c: Canvas, cx: Float, cy: Float, r: Float, accent: Int, cal: Calendar) {
        val hh = two(hour12(cal)); val mm = two(cal.get(Calendar.MINUTE))
        val p = paint().apply { typeface = numTf(Typeface.create("sans-serif-light", Typeface.NORMAL)); textAlign = Paint.Align.LEFT }
        val txt = "$hh:$mm"
        fitText(p, txt, r * 1.95f, r * 0.75f)
        p.setShadowLayer(r * 0.03f, 0f, r * 0.015f, Color.argb(80, 0, 0, 0))
        val y = cy - (p.ascent() + p.descent()) / 2f
        val wH = p.measureText("$hh:"); val x0 = cx - p.measureText(txt) / 2f
        p.color = prim(Color.WHITE); c.drawText("$hh:", x0, y, p)
        p.color = accent; c.drawText(mm, x0 + wH, y, p)
        val ap = paint().apply { color = accent; textSize = r * 0.13f; typeface = txtTf(BOLD_TF); textAlign = Paint.Align.CENTER }
        val d = java.text.SimpleDateFormat("EEEE d MMMM", Locale("ar", "EG")).format(cal.time)
        c.drawText(d, cx, y + r * 0.26f, ap)
    }

    /** Small helper used by thumbnails of dark styles. */
    fun tileGradient(top: Float, bottom: Float) =
        LinearGradient(0f, top, 0f, bottom, Palette2.BLUE, Palette2.NAVY_DEEP, Shader.TileMode.CLAMP)
}

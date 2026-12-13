package com.mohamed.prayercircle

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** The eight widget designs the user sent as pictures (arc, cards, timeline, compact, gauge, strip, pill, dual). */
object WidgetShapes2 {
    private val G_BLUE get() = WidgetArt.BLUE
    private val G_RED get() = WidgetArt.RED
    private val G_PURPLE get() = androidx.core.graphics.ColorUtils.blendARGB(G_BLUE, G_RED, 0.5f)

    private class D(val c: Canvas, val k: Float, val tf: Typeface, val numTf: Typeface) {
        fun paint() = Paint(Paint.ANTI_ALIAS_FLAG)

        fun text(x: Float, y: Float, size: Float, color: Int, t: String, align: Paint.Align = Paint.Align.CENTER, num: Boolean = false): Float {
            val p = paint().apply { textSize = size * k; this.color = color; typeface = if (num) numTf else tf; textAlign = align }
            c.drawText(t, x * k, y * k - (p.ascent() + p.descent()) / 2f, p)
            return p.measureText(t) / k
        }

        fun measure(size: Float, t: String, num: Boolean = false): Float {
            val p = paint().apply { textSize = size * k; typeface = if (num) numTf else tf }
            return p.measureText(t) / k
        }

        fun rrect(l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int, stroke: Float = 0f) {
            val p = paint().apply {
                this.color = color
                if (stroke > 0) { style = Paint.Style.STROKE; strokeWidth = stroke * k }
            }
            c.drawRoundRect(RectF(l * k, t * k, r * k, b * k), rad * k, rad * k, p)
        }

        fun circle(x: Float, y: Float, r: Float, color: Int, stroke: Float = 0f) {
            val p = paint().apply {
                this.color = color
                if (stroke > 0) { style = Paint.Style.STROKE; strokeWidth = stroke * k }
            }
            c.drawCircle(x * k, y * k, r * k, p)
        }

        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, w: Float) {
            c.drawLine(x1 * k, y1 * k, x2 * k, y2 * k, paint().apply { this.color = color; strokeWidth = w * k; strokeCap = Paint.Cap.ROUND })
        }

        /** arc in degrees (0 = east, clockwise) */
        fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float, w: Float, color: Int, shader: Shader? = null) {
            val p = paint().apply {
                style = Paint.Style.STROKE; strokeWidth = w * k; strokeCap = Paint.Cap.ROUND
                this.color = color; this.shader = shader
            }
            c.drawArc(RectF((cx - r) * k, (cy - r) * k, (cx + r) * k, (cy + r) * k), start, sweep, false, p)
        }

        /** Small prayer icons: 0 fajr moon, 1 sunrise, 2 sun, 3 clock (asr), 4 sunset, 5 isha moon. */
        fun icon(kind: Int, x: Float, y: Float, s: Float, color: Int) {
            val sw = s * 0.1f
            val p = paint().apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = sw * k; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
            when (kind) {
                0, 5 -> {
                    val outer = Path().apply { addCircle(x * k, y * k, s * 0.38f * k, Path.Direction.CW) }
                    val inner = Path().apply { addCircle((x + s * 0.2f) * k, (y - s * 0.16f) * k, s * 0.32f * k, Path.Direction.CW) }
                    outer.op(inner, Path.Op.DIFFERENCE)
                    c.drawPath(outer, p)
                    val fp = paint().apply { this.color = color }
                    c.drawCircle((x + s * 0.34f) * k, (y - s * 0.36f) * k, s * 0.07f * k, fp)
                    c.drawCircle((x + s * 0.44f) * k, (y - s * 0.12f) * k, s * 0.045f * k, fp)
                }
                2 -> {
                    c.drawCircle(x * k, y * k, s * 0.2f * k, p)
                    for (i in 0 until 8) {
                        val a = i * Math.PI / 4
                        c.drawLine((x + s * 0.3f * cos(a).toFloat()) * k, (y + s * 0.3f * sin(a).toFloat()) * k,
                            (x + s * 0.44f * cos(a).toFloat()) * k, (y + s * 0.44f * sin(a).toFloat()) * k, p)
                    }
                }
                3 -> {
                    c.drawCircle(x * k, y * k, s * 0.38f * k, p)
                    c.drawLine(x * k, y * k, x * k, (y - s * 0.22f) * k, p)
                    c.drawLine(x * k, y * k, (x + s * 0.16f) * k, (y + s * 0.08f) * k, p)
                }
                1, 4 -> {
                    val base = y + s * 0.12f
                    c.drawArc(RectF((x - s * 0.22f) * k, (base - s * 0.22f) * k, (x + s * 0.22f) * k, (base + s * 0.22f) * k), 180f, 180f, false, p)
                    c.drawLine((x - s * 0.45f) * k, base * k, (x + s * 0.45f) * k, base * k, p)
                    c.drawLine((x - s * 0.3f) * k, (base + s * 0.18f) * k, (x + s * 0.3f) * k, (base + s * 0.18f) * k, p)
                    for (a in listOf(-150.0, -120.0, -90.0, -60.0, -30.0)) {
                        val r = Math.toRadians(a)
                        c.drawLine((x + s * 0.3f * cos(r).toFloat()) * k, (base + s * 0.3f * sin(r).toFloat()) * k,
                            (x + s * 0.42f * cos(r).toFloat()) * k, (base + s * 0.42f * sin(r).toFloat()) * k, p)
                    }
                }
            }
        }
    }

    private fun pad(t: String) = if (t.length == 4) "0$t" else t
    private fun countdown(s: PrayerUiState): String {
        val ms = s.remainingMs()
        return String.format(Locale.ENGLISH, "%02d:%02d", ms / 3_600_000, (ms / 60_000) % 60)
    }

    private val chipBg get() = if (WidgetArt.light) 0xFFF2F4F8.toInt() else Color.argb(26, 255, 255, 255)
    private val chipLine get() = if (WidgetArt.light) 0xFFDDE2EA.toInt() else Color.argb(45, 255, 255, 255)
    private val redTint get() = if (WidgetArt.light) 0xFFFCE4E6.toInt() else Color.argb(70, 255, 77, 94)

    fun draw(id: Int, c: Canvas, k: Float, w: Float, h: Float, tf: Typeface, numTf: Typeface, s: PrayerUiState, radius: Float) {
        val d = D(c, k, tf, numTf)
        when (id) {
            6 -> d.arcGauge(s)
            7 -> d.grid(s)
            8 -> d.timeline(s)
            9 -> d.compact(s)
            10 -> d.gauge(s)
            11 -> d.strip(s)
            12 -> d.pill(s)
            13 -> d.dual(s, radius)
        }
    }

    private fun gradient(cx: Float, cy: Float, k: Float, pos: FloatArray, cols: IntArray) =
        SweepGradient(cx * k, cy * k, cols, pos)

    // 1 — semicircle arc with six chips
    private fun D.arcGauge(s: PrayerUiState) {
        val cx = 170f; val cy = 168f; val r = 104f
        arc(cx, cy, r, 180f, 180f, 14f, WidgetArt.TRACK)
        val prog = s.progress()
        val sh = gradient(cx, cy, k, floatArrayOf(0f, 0.5f, 0.75f, 1f), intArrayOf(G_RED, G_BLUE, G_PURPLE, G_RED))
        arc(cx, cy, r, 180f, (180f * prog).coerceAtLeast(2f), 14f, G_BLUE, sh)
        val a = Math.toRadians(180.0 + 180.0 * prog)
        val dx = cx + r * cos(a).toFloat(); val dy = cy + r * sin(a).toFloat()
        circle(dx, dy, 10f, Color.WHITE); circle(dx, dy, 10f, G_RED, 4f)
        text(cx, 104f, 16f, WidgetArt.NAVY, s.nextName)
        text(cx, 136f, 38f, WidgetArt.NAVY, countdown(s), num = true)
        text(cx, 164f, 11f, WidgetArt.MUTED, "متبقي على الأذان")
        text(cx, 184f, 15f, WidgetArt.NAVY, pad(s.items[s.nextIndex].clock), num = true)
        val cw = 50f; val gap = 3.5f
        val total = 6 * cw + 5 * gap; val x0 = (340f - total) / 2f
        s.items.forEachIndexed { i, it ->
            val right = 340f - x0 - i * (cw + gap); val left = right - cw
            val nx = i == s.nextIndex
            rrect(left, 226f, right, 268f, 9f, if (nx) redTint else chipBg)
            rrect(left, 226f, right, 268f, 9f, chipLine, 1f)
            if (nx) circle(right - 9f, 239f, 3.5f, G_RED) else icon(i, right - 9f, 239f, 10f, WidgetArt.NAVY)
            text(right - 16f, 239f, 8.5f, WidgetArt.NAVY, it.name, Paint.Align.RIGHT)
            text((left + right) / 2f, 256f, 10f, WidgetArt.NAVY, pad(it.clock), num = true)
        }
    }

    // 2 — six cards
    private fun D.grid(s: PrayerUiState) {
        text(326f, 27f, 13f, WidgetArt.NAVY, "مواقيت الصلاة", Paint.Align.RIGHT)
        val pill = "${s.nextName} • متبقي ${countdown(s)}"
        val pw = measure(11f, pill) + 22f
        rrect(14f, 13f, 14f + pw, 41f, 14f, G_RED)
        text(14f + pw / 2f, 27f, 11f, Color.WHITE, pill)
        val cw = 98f; val ch = 82f; val gap = 10f
        val x0 = (340f - (3 * cw + 2 * gap)) / 2f
        s.items.forEachIndexed { i, it ->
            val col = i % 3; val row = i / 3
            val l = x0 + col * (cw + gap); val t = 54f + row * (ch + gap)
            val nx = i == s.nextIndex
            if (nx) rrect(l, t, l + cw, t + ch, 12f, G_RED)
            else { rrect(l, t, l + cw, t + ch, 12f, chipBg); rrect(l, t, l + cw, t + ch, 12f, chipLine, 1f) }
            val fg = if (nx) Color.WHITE else WidgetArt.NAVY
            icon(i, l + cw - 18f, t + ch / 2f, 22f, fg)
            text(l + cw - 34f, t + ch / 2f - 12f, 12f, fg, it.name, Paint.Align.RIGHT)
            text(l + cw - 34f, t + ch / 2f + 13f, 15f, fg, pad(it.clock), Paint.Align.RIGHT, num = true)
        }
    }

    // 3 — vertical timeline
    private fun D.timeline(s: PrayerUiState) {
        val lx = 312f; val top = 36f; val step = 45f
        val bottom = top + 5 * step
        val p = paint().apply {
            strokeWidth = 6f * k; strokeCap = Paint.Cap.ROUND
            val ny = (top + s.nextIndex * step) / (bottom + 0.01f)
            shader = LinearGradient(0f, top * k, 0f, bottom * k,
                intArrayOf(G_BLUE, G_PURPLE, G_RED, G_BLUE),
                floatArrayOf(0f, (ny - 0.12f).coerceIn(0.05f, 0.9f), ny.coerceIn(0.1f, 0.95f), 1f), Shader.TileMode.CLAMP)
        }
        c.drawLine(lx * k, top * k, lx * k, bottom * k, p)
        s.items.forEachIndexed { i, it ->
            val y = top + i * step
            val nx = i == s.nextIndex
            if (nx) { circle(lx, y, 11f, Color.WHITE); circle(lx, y, 8f, G_RED) } else circle(lx, y, 6f, G_BLUE)
            val fg = if (nx) G_RED else WidgetArt.NAVY
            icon(i, 284f, y, 20f, fg)
            text(266f, y, 16f, WidgetArt.NAVY, pad(it.clock), Paint.Align.RIGHT, num = true)
            circle(212f, y, 2.5f, WidgetArt.MUTED)
            val nw = text(202f, y, 16f, WidgetArt.NAVY, it.name, Paint.Align.RIGHT)
            if (nx) {
                val t = "${countdown(s)} متبقي"
                val tw = measure(12f, t) + 20f
                val r = 202f - nw - 10f
                rrect(r - tw, y - 13f, r, y + 13f, 8f, G_RED)
                text(r - tw / 2f, y, 12f, Color.WHITE, t)
            }
        }
    }

    // 4 — compact square
    private fun D.compact(s: PrayerUiState) {
        rrect(12f, 12f, 112f, 66f, 12f, G_RED)
        text(62f, 28f, 10f, Color.WHITE, "${s.nextName} القادم:")
        text(62f, 50f, 18f, Color.WHITE, pad(s.items[s.nextIndex].clock), num = true)
        text(184f, 88f, 40f, WidgetArt.NAVY, countdown(s), num = true)
        text(184f, 120f, 11f, WidgetArt.MUTED, "متبقي على الأذان")
        line(0f, 148f, 340f, 148f, chipLine, 1f)
        val idx = listOf(0, 2, 3, 5)
        val slot = 340f / 4f
        idx.forEachIndexed { j, i ->
            val cxr = 340f - slot * j - slot / 2f
            val it = s.items[i]
            val col = if (i == s.nextIndex) G_RED else WidgetArt.NAVY
            text(cxr, 174f, 12f, col, "${it.name} ${pad(it.clock)}")
            if (j < 3) circle(340f - slot * (j + 1), 174f, 2.2f, WidgetArt.MUTED)
        }
    }

    // 5 — circular gauge with labels around
    private fun D.gauge(s: PrayerUiState) {
        val cx = 150f; val cy = 152f; val r = 84f
        arc(cx, cy, r, 0f, 360f, 16f, WidgetArt.TRACK)
        circle(cx, cy, 66f, chipLine, 1.5f)
        val angs = FloatArray(6) { -60f + 60f * it }
        val nxt = s.nextIndex
        val prevA = angs[(nxt + 5) % 6]
        var nextA = angs[nxt]
        if (nextA <= prevA) nextA += 360f
        val cur = prevA + (nextA - prevA) * s.progress()
        var sweep = cur - (-90f)
        while (sweep < 0) sweep += 360f
        while (sweep > 360) sweep -= 360f
        val sh = SweepGradient(cx * k, cy * k, intArrayOf(G_BLUE, G_PURPLE, G_RED, G_RED), floatArrayOf(0f, 0.45f, 0.75f, 1f))
        val m = android.graphics.Matrix().apply { setRotate(-90f, cx * k, cy * k) }
        sh.setLocalMatrix(m)
        arc(cx, cy, r, -90f, sweep.coerceAtLeast(2f), 16f, G_BLUE, sh)
        angs.forEachIndexed { i, a ->
            val rad = Math.toRadians(a.toDouble())
            val x = cx + r * cos(rad).toFloat(); val y = cy + r * sin(rad).toFloat()
            circle(x, y, 6f, Color.WHITE); circle(x, y, 6f, if (i == nxt) G_RED else 0xFFB8C0CE.toInt(), 1.8f)
            val lx = cx + (r + 34f) * cos(rad).toFloat(); val ly = cy + (r + 34f) * sin(rad).toFloat()
            val it = s.items[i]
            val col = if (i == nxt) G_RED else WidgetArt.NAVY
            text(lx, ly - 9f, 12f, col, it.name)
            text(lx, ly + 9f, 13f, col, pad(it.clock), num = true)
        }
        text(cx, cy - 34f, 19f, G_RED, s.nextName)
        text(cx, cy + 2f, 38f, WidgetArt.NAVY, countdown(s), num = true)
        text(cx, cy + 32f, 9.5f, WidgetArt.MUTED, "متبقي على الأذان")
        text(cx, cy + 50f, 14f, WidgetArt.NAVY, pad(s.items[nxt].clock), num = true)
    }

    // 6 — horizontal quick strip
    private fun D.strip(s: PrayerUiState) {
        rrect(1.5f, 1.5f, 338.5f, 108.5f, 24f, G_BLUE, 3f)
        rrect(3f, 14f, 9f, 96f, 3f, G_RED)
        text(58f, 42f, 19f, G_RED, s.nextName)
        text(58f, 70f, 11f, WidgetArt.MUTED, "${countdown(s)} متبقي")
        line(108f, 20f, 108f, 90f, chipLine, 1.2f)
        s.items.forEachIndexed { i, it ->
            val x = 312f - i * 38.5f
            val nx = i == s.nextIndex
            icon(i, x, 30f, 18f, if (nx) G_RED else G_BLUE)
            text(x, 58f, 10f, if (nx) G_RED else WidgetArt.NAVY, it.name)
            text(x, 80f, 11.5f, if (nx) G_RED else WidgetArt.NAVY, pad(it.clock), num = true)
        }
    }

    // 7 — small glass pill
    private fun D.pill(s: PrayerUiState) {
        val p = paint().apply {
            shader = RadialGradient(90f * k, 50f * k, 75f * k, Color.argb(215, 47, 90, 210), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawCircle(90f * k, 50f * k, 75f * k, p)
        text(90f, 50f, 40f, Color.WHITE, countdown(s), num = true)
        val chip = "${s.nextName} - متبقي للأذان"
        val cw = measure(12f, chip) + 24f
        rrect(322f - cw, 22f, 322f, 48f, 9f, G_RED)
        text(322f - cw / 2f, 35f, 12f, Color.WHITE, chip)
        val after = s.items[(s.nextIndex + 1) % 6]
        text(322f, 70f, 12f, WidgetArt.MUTED, "${after.name} القادم: ${pad(after.clock)}", Paint.Align.RIGHT)
    }

    // 8 — dual vertical: countdown panel + list
    private fun D.dual(s: PrayerUiState, radius: Float) {
        val clip = Path().apply {
            addRoundRect(RectF(0f, 0f, 158f * k, 230f * k), floatArrayOf(radius * k, radius * k, 0f, 0f, 0f, 0f, radius * k, radius * k), Path.Direction.CW)
        }
        c.save(); c.clipPath(clip)
        c.drawRect(0f, 0f, 158f * k, 230f * k, paint().apply {
            shader = LinearGradient(0f, 0f, 158f * k, 230f * k, 0xFF2A4AA8.toInt(), 0xFF101F5C.toInt(), Shader.TileMode.CLAMP)
        })
        c.restore()
        text(79f, 106f, 36f, Color.WHITE, countdown(s), num = true)
        text(79f, 142f, 14f, 0xFFFF6B78.toInt(), "${s.nextName} - متبقي")
        s.items.forEachIndexed { i, it ->
            val y = 28f + i * 34.5f
            val nx = i == s.nextIndex
            if (nx) rrect(166f, y - 15f, 334f, y + 15f, 9f, if (WidgetArt.light) 0xFFF0F2F7.toInt() else Color.argb(30, 255, 255, 255))
            if (nx) circle(318f, y, 6f, G_RED) else icon(i, 318f, y, 17f, if (WidgetArt.light) G_BLUE else Color.WHITE)
            text(304f, y, 13.5f, WidgetArt.NAVY, it.name, Paint.Align.RIGHT)
            text(178f, y, 14f, if (nx) G_RED else WidgetArt.NAVY, pad(it.clock), Paint.Align.LEFT, num = true)
        }
    }
}

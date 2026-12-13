package com.mohamed.prayercircle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import java.io.File
import java.util.Calendar
import kotlin.math.max
import kotlin.random.Random

object Backgrounds {
    const val CUSTOM = -1
    const val VIDEO = -2
    fun videoFile(ctx: Context) = File(ctx.filesDir, "custom_bg.mp4")
    fun videoFrameFile(ctx: Context) = File(ctx.filesDir, "custom_video_frame.jpg")
    val names = listOf("ليلة كحلي", "ملكي", "لؤلؤي", "زخرفة إسلامية", "قرمزي", "المسجد", "شفق", "جرافيت")

    fun customFile(ctx: Context) = File(ctx.filesDir, "custom_bg.jpg")

    fun load(ctx: Context, id: Int, w: Int, h: Int): Bitmap {
        if (id == VIDEO) {
            val f = videoFrameFile(ctx)
            if (f.exists()) {
                val src = BitmapFactory.decodeFile(f.absolutePath)
                if (src != null) return centerCrop(src, w, h)
            }
            return render(0, w, h)
        }
        if (id == CUSTOM) {
            val f = customFile(ctx)
            if (f.exists()) {
                val src = BitmapFactory.decodeFile(f.absolutePath)
                if (src != null) return centerCrop(src, w, h)
            }
            return render(0, w, h)
        }
        return render(id, w, h)
    }

    fun centerCrop(src: Bitmap, w: Int, h: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val scale = max(w.toFloat() / src.width, h.toFloat() / src.height)
        val m = Matrix().apply {
            postScale(scale, scale)
            postTranslate((w - src.width * scale) / 2f, (h - src.height * scale) / 2f)
        }
        c.drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    fun render(id: Int, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wf = w.toFloat(); val hf = h.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (id) {
            0 -> { // navy night
                p.shader = LinearGradient(0f, 0f, 0f, hf, 0xFF14307A.toInt(), 0xFF030A20.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, p)
                stars(c, wf, hf * 0.75f, 90, 11)
                crescent(c, wf * 0.78f, hf * 0.12f, wf * 0.07f, Color.argb(235, 255, 255, 255))
                glow(c, wf * 0.5f, hf * 1.05f, wf * 0.9f, Color.argb(90, 230, 57, 70))
            }
            1 -> { // royal navy -> red
                p.shader = LinearGradient(0f, 0f, wf, hf, intArrayOf(0xFF0A2463.toInt(), 0xFF1D3C8F.toInt(), 0xFFB3202F.toInt()),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, p)
                drawStarPattern(c, wf, hf, wf / 5f, Color.argb(22, 255, 255, 255), wf * 0.0025f)
            }
            2 -> { // pearl
                p.shader = LinearGradient(0f, 0f, 0f, hf, 0xFFFFFFFF.toInt(), 0xFFDDE4EF.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, p)
                drawStarPattern(c, wf, hf, wf / 4.5f, Color.argb(30, 10, 36, 99), wf * 0.003f)
                glow(c, wf * 0.85f, hf * 0.05f, wf * 0.7f, Color.argb(50, 230, 57, 70))
            }
            3 -> { // islamic pattern navy
                p.color = 0xFF0A1C4D.toInt(); c.drawRect(0f, 0f, wf, hf, p)
                glow(c, wf * 0.5f, hf * 0.35f, wf, Color.argb(120, 29, 60, 143))
                drawStarPattern(c, wf, hf, wf / 4f, Color.argb(45, 255, 255, 255), wf * 0.004f)
                drawStarPattern(c, wf, hf, wf / 4f, Color.argb(25, 230, 57, 70), wf * 0.0015f, inner = true)
            }
            4 -> { // crimson
                p.shader = LinearGradient(0f, 0f, 0f, hf, 0xFFE63946.toInt(), 0xFF4A0710.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, p)
                drawStarPattern(c, wf, hf, wf / 3.5f, Color.argb(26, 255, 255, 255), wf * 0.003f)
                glow(c, wf * 0.2f, hf * 0.1f, wf * 0.8f, Color.argb(70, 255, 255, 255))
            }
            5 -> { // mosque silhouette at dusk
                p.shader = LinearGradient(0f, 0f, 0f, hf, intArrayOf(0xFF071338.toInt(), 0xFF1D3C8F.toInt(), 0xFFC2364A.toInt()),
                    floatArrayOf(0f, 0.55f, 0.88f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, p)
                stars(c, wf, hf * 0.45f, 60, 5)
                crescent(c, wf * 0.22f, hf * 0.12f, wf * 0.06f, Color.argb(240, 255, 255, 255))
                glow(c, wf * 0.5f, hf * 0.86f, wf * 0.8f, Color.argb(110, 255, 120, 90))
                mosque(c, wf, hf, 0xFF050B1F.toInt())
            }
            6 -> { // aurora blobs
                p.color = 0xFF050E2C.toInt(); c.drawRect(0f, 0f, wf, hf, p)
                glow(c, wf * 0.15f, hf * 0.2f, wf * 0.9f, Color.argb(170, 29, 60, 180))
                glow(c, wf * 0.9f, hf * 0.45f, wf * 0.85f, Color.argb(150, 230, 57, 70))
                glow(c, wf * 0.3f, hf * 0.85f, wf * 0.9f, Color.argb(130, 60, 110, 255))
                stars(c, wf, hf, 50, 21)
            }
            else -> { // graphite
                p.shader = LinearGradient(0f, 0f, wf, hf, 0xFF2B2F38.toInt(), 0xFF0B0D12.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, wf, hf, p)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(14, 255, 255, 255); strokeWidth = wf * 0.002f }
                var x = -hf
                while (x < wf) { c.drawLine(x, hf, x + hf, 0f, line); x += wf * 0.04f }
                glow(c, wf * 0.5f, hf * 0.3f, wf * 0.7f, Color.argb(50, 230, 57, 70))
            }
        }
        return bmp
    }

    private fun glow(c: Canvas, x: Float, y: Float, radius: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(x, y, radius, color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, radius, p)
    }

    private fun stars(c: Canvas, w: Float, h: Float, count: Int, seed: Int) {
        val rnd = Random(seed)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(count) {
            p.color = Color.argb(60 + rnd.nextInt(170), 255, 255, 255)
            c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, w * (0.0012f + rnd.nextFloat() * 0.0035f), p)
        }
    }

    fun crescent(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        val outer = Path().apply { addCircle(x, y, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(x + r * 0.42f, y - r * 0.32f, r * 0.86f, Path.Direction.CW) }
        outer.op(inner, Path.Op.DIFFERENCE)
        c.drawPath(outer, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    /** 8-point star lattice (Khatam) used for the Islamic pattern backgrounds. */
    fun drawStarPattern(c: Canvas, w: Float, h: Float, cell: Float, color: Int, stroke: Float, inner: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; this.color = color }
        val s = cell * (if (inner) 0.18f else 0.34f)
        var row = 0
        var y = 0f
        while (y < h + cell) {
            var x = if (row % 2 == 0) 0f else cell / 2f
            while (x < w + cell) {
                c.save()
                c.drawRect(x - s, y - s, x + s, y + s, p)
                c.rotate(45f, x, y)
                c.drawRect(x - s, y - s, x + s, y + s, p)
                c.restore()
                if (!inner) c.drawCircle(x, y, s * 0.45f, p)
                x += cell
            }
            y += cell / 2f
            row++
        }
    }

    private fun mosque(c: Canvas, w: Float, h: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val base = h * 0.86f
        c.drawRect(0f, base, w, h, p)
        // main hall
        val hallTop = base - h * 0.07f
        c.drawRect(w * 0.28f, hallTop, w * 0.72f, base, p)
        // main dome
        val dome = Path().apply {
            moveTo(w * 0.33f, hallTop)
            cubicTo(w * 0.31f, hallTop - w * 0.2f, w * 0.47f, hallTop - w * 0.25f, w * 0.5f, hallTop - w * 0.29f)
            cubicTo(w * 0.53f, hallTop - w * 0.25f, w * 0.69f, hallTop - w * 0.2f, w * 0.67f, hallTop)
            close()
        }
        c.drawPath(dome, p)
        c.drawRect(w * 0.497f, hallTop - w * 0.36f, w * 0.503f, hallTop - w * 0.28f, p)
        crescent(c, w * 0.5f, hallTop - w * 0.375f, w * 0.018f, color)
        // side domes
        for (cx in listOf(w * 0.22f, w * 0.78f)) {
            c.drawRect(cx - w * 0.08f, base - h * 0.045f, cx + w * 0.08f, base, p)
            c.drawOval(RectF(cx - w * 0.07f, base - h * 0.045f - w * 0.08f, cx + w * 0.07f, base - h * 0.045f + w * 0.06f), p)
        }
        // minarets
        for (mx in listOf(w * 0.1f, w * 0.9f)) {
            val top = base - h * 0.3f
            c.drawRect(mx - w * 0.022f, top, mx + w * 0.022f, base, p)
            c.drawRect(mx - w * 0.034f, top + h * 0.06f, mx + w * 0.034f, top + h * 0.07f, p)
            c.drawRect(mx - w * 0.03f, top + h * 0.14f, mx + w * 0.03f, top + h * 0.148f, p)
            val cone = Path().apply {
                moveTo(mx - w * 0.026f, top); lineTo(mx, top - h * 0.05f); lineTo(mx + w * 0.026f, top); close()
            }
            c.drawPath(cone, p)
        }
    }
}

/** Composes background + clock + next-prayer pill. Used by the live wallpaper and the in-app preview. */
object WallpaperComposer {
    /** Works out the clock colours + fonts for the wallpaper from the saved settings. */
    fun look(ctx: android.content.Context, bg: Bitmap?, bgKey: String, styleId: Int): ClockRenderer.Look {
        val dark = ClockRenderer.style(styleId).dark
        var primary: Int; var accent: Int
        if (Prefs.wpAuto(ctx)) {
            val (a, b) = ColorExtract.pick(bg, bgKey)
            primary = a; accent = b
        } else {
            primary = Prefs.wpPrimary(ctx); accent = Prefs.accent(ctx)
        }
        if (Prefs.wpSwap(ctx)) { val t = primary; primary = accent; accent = t }
        return ClockRenderer.Look(if (dark) primary else null, accent, Fonts.clockTf(ctx), Fonts.arabicTf(ctx))
    }

    fun draw(
        c: Canvas, w: Float, h: Float, bg: Bitmap?, styleId: Int, look: ClockRenderer.Look, scale: Float, pos: Int,
        showPrayer: Boolean, state: PrayerUiState?, cal: Calendar, now: Long, drawBackground: Boolean = true
    ) {
        if (!drawBackground) {
            // transparent overlay (video plays underneath)
        } else if (bg != null) {
            c.drawBitmap(bg, null, RectF(0f, 0f, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            c.drawColor(Palette2.NAVY_DEEP)
        }
        val scrim = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h * 0.6f, Color.argb(80, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w, h * 0.6f, scrim)

        val r = w * scale / 2f
        val cx = w / 2f
        val cy = if (pos == 0) max(h * 0.11f + r, h * 0.3f) else h * 0.47f
        ClockRenderer.draw(c, cx, cy, r, styleId, look, cal, hands = true, seconds = true)

        if (showPrayer && state != null) {
            val text = "${state.nextName}  ${state.nextLabel}   •   بعد ${PrayerCalculator.formatRemaining(state.remainingMs(now), false)}"
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textSize = w * 0.04f
                typeface = look.textTf ?: android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val tw = tp.measureText(text)
            val ph = w * 0.085f
            val top = cy + r + w * 0.06f
            val rect = RectF(cx - tw / 2f - w * 0.05f, top, cx + tw / 2f + w * 0.05f, top + ph)
            c.drawRoundRect(rect, ph / 2f, ph / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 0, 0, 0) })
            c.drawRoundRect(rect, ph / 2f, ph / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = w * 0.003f; color = Color.argb(90, 255, 255, 255)
            })
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = look.accent }
            c.drawCircle(rect.right - ph * 0.45f, rect.centerY(), ph * 0.11f, dot)
            c.drawText(text, cx - ph * 0.12f, rect.centerY() - (tp.ascent() + tp.descent()) / 2f, tp)
        }
    }
}

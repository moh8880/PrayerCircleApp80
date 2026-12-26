package com.mohamed.prayercircle

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.sin

/** Colours of the sky (top to horizon), the far and near buildings, and the light of the sun. */
class Sky(val c0: Color, val c1: Color, val c2: Color, val c3: Color, val far: Color, val ground: Color, val sun: Color)

object SkyClock {
    private fun sky(vararg v: Long) = Sky(Color(v[0]), Color(v[1]), Color(v[2]), Color(v[3]), Color(v[4]), Color(v[5]), Color(v[6]))
    val night = sky(0xFF070F28, 0xFF0D1A40, 0xFF162A5C, 0xFF24407C, 0xFF101D44, 0xFF070F28, 0xFFF2EBD8)
    val dawn = sky(0xFF1A2750, 0xFF35457A, 0xFF7C6F9C, 0xFFD39E98, 0xFF2A3463, 0xFF111B3E, 0xFFF6D9B8)
    private val sunrise = sky(0xFF274B86, 0xFF5A6BA3, 0xFFB4849A, 0xFFF0B98A, 0xFF36457A, 0xFF152350, 0xFFFFE0AE)
    private val day = sky(0xFF1F5490, 0xFF336FAB, 0xFF659BC8, 0xFFA9C9E2, 0xFF24568A, 0xFF143760, 0xFFFFF4D6)
    private val afternoon = sky(0xFF28508A, 0xFF4B6FA3, 0xFF9A93A8, 0xFFE6BE94, 0xFF35507F, 0xFF172F58, 0xFFFFE7B8)
    private val sunset = sky(0xFF262A5E, 0xFF6A4570, 0xFFB8605F, 0xFFEBA470, 0xFF4A2F5C, 0xFF1D1838, 0xFFFFDDA8)

    private fun mix(a: Sky, b: Sky, t: Float) = Sky(lerp(a.c0, b.c0, t), lerp(a.c1, b.c1, t), lerp(a.c2, b.c2, t), lerp(a.c3, b.c3, t),
        lerp(a.far, b.far, t), lerp(a.ground, b.ground, t), lerp(a.sun, b.sun, t))

    /** Today's Fajr also after Isha, when the list already shows tomorrow's. */
    private fun fajr(s: PrayerUiState) = s.items[0].time.time - if (s.isTomorrow) 86_400_000L else 0L

    fun at(s: PrayerUiState, now: Long): Sky {
        val m = 60_000L
        val rise = s.items[1].time.time; val noon = s.items[2].time.time; val asr = s.items[3].time.time
        val set = s.items[4].time.time; val isha = s.items[5].time.time
        val keys = listOf(
            fajr(s) - 25 * m to night, fajr(s) + 20 * m to dawn, rise to sunrise, rise + 70 * m to day, maxOf(noon, asr - 40 * m) to day,
            minOf(asr + 25 * m, set - 80 * m) to afternoon, set - 60 * m to sunset, set + 10 * m to sunset, isha to night
        )
        if (now <= keys.first().first) return night
        for (i in 1 until keys.size) {
            val (t1, b) = keys[i]
            if (now < t1) {
                val (t0, a) = keys[i - 1]
                return mix(a, b, ((now - t0).toFloat() / (t1 - t0).coerceAtLeast(1L)).coerceIn(0f, 1f))
            }
        }
        return night
    }

    /** 0..1 from sunrise to sunset, or null while the sun is down. */
    fun sunPath(s: PrayerUiState, now: Long): Float? {
        val rise = s.items[1].time.time; val set = s.items[4].time.time
        return if (now in rise..set) (now - rise).toFloat() / (set - rise) else null
    }

    /** How bright the moon and stars are. */
    fun nightness(s: PrayerUiState, now: Long): Float {
        val isha = s.items[5].time.time; val set = s.items[4].time.time; val rise = s.items[1].time.time
        val f = fajr(s)
        return when {
            now >= isha || now <= f -> 1f
            now > set -> (now - set).toFloat() / (isha - set)
            now < rise -> 1f - (now - f).toFloat() / (rise - f)
            else -> 0f
        }
    }
}

private fun Path.dome(x: Float, y: Float, r: Float) {
    moveTo(x - r, y)
    cubicTo(x - r * 1.25f, y - r * 0.8f, x - r * 0.35f, y - r * 1.15f, x, y - r * 1.7f)
    cubicTo(x + r * 0.35f, y - r * 1.15f, x + r * 1.25f, y - r * 0.8f, x + r, y)
    close()
}

private fun Path.minaret(x: Float, y: Float, h: Float, k: Float) {
    fun p(dx: Float, up: Float) = lineTo(x + dx * k, y - up * k)
    moveTo(x - 5 * k, y)
    p(-5f, h); p(-8f, h); p(-8f, h + 5); p(-4f, h + 5); p(-4f, h + 24); p(0f, h + 42)
    p(4f, h + 24); p(4f, h + 5); p(8f, h + 5); p(8f, h); p(5f, h); p(5f, 0f)
    close()
}

private val stars = listOf(0.24f to 0.10f, 0.33f to 0.30f, 0.27f to 0.47f, 0.70f to 0.25f, 0.77f to 0.42f, 0.66f to 0.62f, 0.45f to 0.66f, 0.80f to 0.60f, 0.21f to 0.62f)

/** Sky, side arabesque and mosque skyline down to [skyH]; quiet ground with a faint arabesque below it. */
fun DrawScope.drawSky(p: Sky, strips: SideStrips?, skyH: Float, sun: Float?, night: Float) {
    val w = size.width
    val k = w / 360f
    drawRect(p.ground)
    drawRect(Brush.verticalGradient(0f to p.c0, 0.4f to p.c1, 0.75f to p.c2, 1f to p.c3, startY = 0f, endY = skyH), size = Size(w, skyH))
    if (night > 0f) {
        stars.forEachIndexed { i, (x, y) -> drawCircle(Color.White.copy(alpha = 0.55f * night), (if (i % 3 == 0) 1.5f else 1f) * k, Offset(x * w, y * skyH)) }
        val r = 17f * k
        val c = Offset(96f * k, skyH - 134f * k)
        val moon = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
        val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * 0.5f, c.y - r * 0.32f), r * 0.86f)) }
        drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moon, bite), Color(0xFFF2EBD8), alpha = night)
    }
    drawSideStrips(strips, 0f, skyH, 0.30f)
    if (sun != null) {
        // Rises on the right and sets on the left, and stays low enough to leave the countdown clear.
        val x = (272f - 184f * sun) * k
        val y = skyH - (58f + 62f * sin(sun * PI).toFloat()) * k
        drawCircle(p.sun, 21f * k, Offset(x, y))
    }
    val far = Path().apply {
        dome(66f * k, skyH - 14 * k, 28f * k); dome(298f * k, skyH - 14 * k, 22f * k)
        minaret(20f * k, skyH - 14 * k, 64f, k); minaret(342f * k, skyH - 14 * k, 50f, k)
    }
    drawPath(far, p.far)
    drawRect(p.far, Offset(0f, skyH - 17 * k), Size(w, 17 * k + 1f))
    val near = Path().apply {
        dome(190f * k, skyH + 2 * k, 44f * k); minaret(126f * k, skyH + 2 * k, 88f, k); minaret(254f * k, skyH + 2 * k, 88f, k)
    }
    drawPath(near, p.ground)
    drawRect(p.ground, Offset(0f, skyH), Size(w, (size.height - skyH).coerceAtLeast(0f)))
    drawSideStrips(strips, skyH, size.height, 0.12f)
}

package com.mohamed.prayercircle

import android.graphics.Bitmap
import android.graphics.Color

/** Picks two readable, distinct colors from a wallpaper for the clock (hours / minutes). */
object ColorExtract {
    private var lastKey = ""
    private var last = Pair(Color.WHITE, Palette2.RED)

    fun pick(bg: Bitmap?, key: String): Pair<Int, Int> {
        if (bg == null) return Pair(Color.WHITE, Palette2.RED)
        if (key == lastKey) return last
        val small = Bitmap.createScaledBitmap(bg, 48, 96, true)
        val bins = DoubleArray(36)
        val sumH = DoubleArray(36); val sumS = DoubleArray(36); val sumV = DoubleArray(36)
        val hsv = FloatArray(3)
        for (y in 0 until small.height) for (x in 0 until small.width) {
            Color.colorToHSV(small.getPixel(x, y), hsv)
            if (hsv[1] < 0.22f || hsv[2] < 0.22f) continue
            val b = ((hsv[0] / 10f).toInt()).coerceIn(0, 35)
            val w = (hsv[1] * hsv[2]).toDouble()
            bins[b] += w; sumH[b] += hsv[0] * w; sumS[b] += hsv[1] * w; sumV[b] += hsv[2] * w
        }
        // smooth neighbouring bins
        val score = DoubleArray(36) { bins[it] + 0.5 * (bins[(it + 35) % 36] + bins[(it + 1) % 36]) }
        val order = (0 until 36).sortedByDescending { score[it] }
        val first = order.firstOrNull { bins[it] > 0 }
        val result = if (first == null) {
            Pair(Color.WHITE, Palette2.RED)
        } else {
            val c1 = binColor(first, bins, sumH, sumS, sumV)
            val h1 = sumH[first] / bins[first]
            val second = order.firstOrNull { b -> bins[b] > 0 && hueDist(sumH[b] / bins[b], h1) >= 40.0 && score[b] > score[first] * 0.08 }
            val c2 = if (second != null) binColor(second, bins, sumH, sumS, sumV) else {
                val h = FloatArray(3); Color.colorToHSV(c1, h); h[1] = (h[1] * 0.35f); h[2] = 1f; Color.HSVToColor(h)
            }
            Pair(c1, c2)
        }
        lastKey = key; last = result
        return result
    }

    private fun hueDist(a: Double, b: Double): Double { val d = Math.abs(a - b) % 360; return if (d > 180) 360 - d else d }

    private fun binColor(b: Int, bins: DoubleArray, h: DoubleArray, s: DoubleArray, v: DoubleArray): Int {
        val hsv = floatArrayOf((h[b] / bins[b]).toFloat(), (s[b] / bins[b]).toFloat().coerceIn(0.45f, 0.95f), 1f)
        // keep it bright so it stays readable on the darkened top of the wallpaper
        hsv[2] = maxOf((v[b] / bins[b]).toFloat(), 0.92f)
        return Color.HSVToColor(hsv)
    }
}

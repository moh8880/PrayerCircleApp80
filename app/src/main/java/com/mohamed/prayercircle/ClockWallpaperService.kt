package com.mohamed.prayercircle

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.util.Calendar

class ClockWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ClockEngine()

    inner class ClockEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var w = 0
        private var h = 0
        private var bg: Bitmap? = null
        private var bgKey = ""
        private var state: PrayerUiState? = null
        private var stateCity = -1
        private val tick = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    val now = System.currentTimeMillis()
                    handler.postDelayed(this, 1000L - now % 1000L + 5L)
                }
            }
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            handler.removeCallbacks(tick)
            if (v) tick.run()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            w = width; h = height
            bgKey = ""
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(tick)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            handler.removeCallbacks(tick)
            super.onDestroy()
        }

        private fun drawFrame() {
            if (w == 0 || h == 0) return
            val ctx = applicationContext
            val bgId = Prefs.wpBg(ctx)
            val key = "$bgId-${Prefs.customVer(ctx)}-$w-$h"
            if (key != bgKey || bg == null) {
                bg = try { Backgrounds.load(ctx, bgId, w, h) } catch (e: Throwable) { null }
                bgKey = key
            }
            val now = System.currentTimeMillis()
            val city = Prefs.city(ctx)
            val st = state
            if (st == null || now >= st.nextMillis || city != stateCity) {
                state = PrayerCalculator.getPrayerState(ctx)
                stateCity = city
            }
            val holder = surfaceHolder
            val c = try { holder.lockCanvas() } catch (e: Exception) { null } ?: return
            try {
                val style = Prefs.wpClock(ctx)
                WallpaperComposer.draw(
                    c, w.toFloat(), h.toFloat(), bg, style, WallpaperComposer.look(ctx, bg, bgKey, style), Prefs.wpScale(ctx),
                    Prefs.wpPos(ctx), Prefs.wpPrayer(ctx), state, Calendar.getInstance(), now
                )
            } finally {
                try { holder.unlockCanvasAndPost(c) } catch (e: Exception) { }
            }
        }
    }
}

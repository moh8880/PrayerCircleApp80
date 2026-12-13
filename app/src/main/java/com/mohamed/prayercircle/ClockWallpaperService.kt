package com.mohamed.prayercircle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.service.wallpaper.WallpaperService
import android.view.Surface
import android.view.SurfaceHolder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Calendar

/**
 * Live wallpaper: picture or the user's own video, with the clock + next prayer drawn on top.
 * Everything is drawn with OpenGL so a video can play underneath the clock.
 */
class ClockWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = ClockEngine()

    inner class ClockEngine : Engine() {
        private val thread = HandlerThread("clock-wp").apply { start() }
        private val gl = Handler(thread.looper)
        private var visible = false
        private var w = 0
        private var h = 0

        // EGL
        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        // GL objects
        private var progVideo = 0
        private var progOverlay = 0
        private var texVideo = 0
        private var texOverlay = 0
        private val quad: FloatBuffer = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(floatArrayOf(-1f, -1f, 0f, 0f, 1f, -1f, 1f, 0f, -1f, 1f, 0f, 1f, 1f, 1f, 1f, 1f)); position(0)
        }

        // video
        private var player: MediaPlayer? = null
        private var surfaceTexture: SurfaceTexture? = null
        private var videoSurface: Surface? = null
        private var videoKey = ""
        private var videoW = 1
        private var videoH = 1
        private val texMatrix = FloatArray(16)
        private var hasFrame = false

        // overlay
        private var overlay: Bitmap? = null
        private var bg: Bitmap? = null
        private var bgKey = ""
        private var state: PrayerUiState? = null
        private var stateCity = -1

        private val tick = object : Runnable {
            override fun run() {
                renderOverlay()
                drawGl()
                if (visible) {
                    val now = System.currentTimeMillis()
                    gl.postDelayed(this, 1000L - now % 1000L + 5L)
                }
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            val s = holder.surface
            gl.post { initEgl(s) }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            gl.post {
                w = width; h = height
                overlay?.recycle(); overlay = null
                bgKey = ""
                GLES20.glViewport(0, 0, w, h)
                renderOverlay(); drawGl()
            }
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            gl.post {
                gl.removeCallbacks(tick)
                if (v) {
                    syncVideo()
                    try { player?.start() } catch (e: Exception) { }
                    tick.run()
                } else {
                    try { player?.pause() } catch (e: Exception) { }
                }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            val latch = java.util.concurrent.CountDownLatch(1)
            gl.post { gl.removeCallbacks(tick); releaseAll(); latch.countDown() }
            try { latch.await(2, java.util.concurrent.TimeUnit.SECONDS) } catch (e: InterruptedException) { }
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            gl.post { releaseAll(); thread.quitSafely() }
            super.onDestroy()
        }

        // ---------- EGL / GL setup ----------

        private fun initEgl(surface: Surface) {
            try {
                eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
                val ver = IntArray(2)
                EGL14.eglInitialize(eglDisplay, ver, 0, ver, 1)
                val attrs = intArrayOf(
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE
                )
                val configs = arrayOfNulls<EGLConfig>(1); val num = IntArray(1)
                EGL14.eglChooseConfig(eglDisplay, attrs, 0, configs, 0, 1, num, 0)
                eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT,
                    intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
                eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], surface, intArrayOf(EGL14.EGL_NONE), 0)
                EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
                progVideo = program(VS, FS_VIDEO)
                progOverlay = program(VS, FS_OVERLAY)
                val t = IntArray(2); GLES20.glGenTextures(2, t, 0)
                texVideo = t[0]; texOverlay = t[1]
                GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texVideo)
                GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texOverlay)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                android.opengl.Matrix.setIdentityM(texMatrix, 0)
            } catch (e: Exception) { }
        }

        private fun program(vs: String, fs: String): Int {
            fun shader(type: Int, src: String): Int {
                val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s); return s
            }
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, vs))
            GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fs))
            GLES20.glLinkProgram(p)
            return p
        }

        private fun ready() = eglSurface != EGL14.EGL_NO_SURFACE && w > 0 && h > 0

        // ---------- video ----------

        private fun videoMode() = Prefs.wpBg(applicationContext) == Backgrounds.VIDEO && Backgrounds.videoFile(applicationContext).exists()

        private fun syncVideo() {
            val ctx = applicationContext
            val want = if (videoMode()) "${Backgrounds.videoFile(ctx).absolutePath}-${Prefs.customVer(ctx)}" else ""
            if (want == videoKey) return
            stopVideo()
            videoKey = want
            if (want.isEmpty() || !ready()) return
            try {
                val f = Backgrounds.videoFile(ctx)
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(f.absolutePath)
                val vw = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1
                val vh = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1
                val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                mmr.release()
                if (rot == 90 || rot == 270) { videoW = vh; videoH = vw } else { videoW = vw; videoH = vh }
                val st = SurfaceTexture(texVideo)
                st.setOnFrameAvailableListener({ t ->
                    if (!ready()) return@setOnFrameAvailableListener
                    try { t.updateTexImage(); t.getTransformMatrix(texMatrix); hasFrame = true } catch (e: Exception) { }
                    drawGl()
                }, gl)
                surfaceTexture = st
                videoSurface = Surface(st)
                player = MediaPlayer().apply {
                    setDataSource(f.absolutePath)
                    setSurface(videoSurface)
                    isLooping = true
                    setVolume(0f, 0f)
                    prepare()
                    if (visible) start()
                }
            } catch (e: Exception) { stopVideo() }
        }

        private fun stopVideo() {
            try { player?.release() } catch (e: Exception) { }
            player = null
            try { videoSurface?.release() } catch (e: Exception) { }
            videoSurface = null
            try { surfaceTexture?.release() } catch (e: Exception) { }
            surfaceTexture = null
            hasFrame = false
            videoKey = ""
        }

        // ---------- overlay (clock + prayer, or full picture wallpaper) ----------

        private fun renderOverlay() {
            if (!ready()) return
            val ctx = applicationContext
            syncVideo()
            val video = videoKey.isNotEmpty()
            val ow = w; val oh = h
            var bmp = overlay
            if (bmp == null || bmp.width != ow || bmp.height != oh) {
                bmp?.recycle(); bmp = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888); overlay = bmp
            }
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
                state = PrayerCalculator.getPrayerState(ctx); stateCity = city
            }
            bmp!!.eraseColor(Color.TRANSPARENT)
            val style = Prefs.wpClock(ctx)
            WallpaperComposer.draw(
                Canvas(bmp), w.toFloat(), h.toFloat(), bg, style, WallpaperComposer.look(ctx, bg, bgKey, style), Prefs.wpScale(ctx),
                Prefs.wpPos(ctx), Prefs.wpPrayer(ctx), state, Calendar.getInstance(), now, drawBackground = !video
            )
            try {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texOverlay)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            } catch (e: Exception) { }
        }

        private fun drawGl() {
            if (!ready()) return
            try {
                GLES20.glViewport(0, 0, w, h)
                GLES20.glClearColor(0.02f, 0.08f, 0.23f, 1f)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
                if (videoKey.isNotEmpty() && hasFrame) {
                    GLES20.glDisable(GLES20.GL_BLEND)
                    GLES20.glUseProgram(progVideo)
                    // center-crop the video to the screen
                    val va = videoW.toFloat() / videoH; val sa = w.toFloat() / h
                    val sx = if (va > sa) sa / va else 1f
                    val sy = if (va > sa) 1f else va / sa
                    GLES20.glUniform2f(GLES20.glGetUniformLocation(progVideo, "uScale"), sx, sy)
                    GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(progVideo, "uTexM"), 1, false, texMatrix, 0)
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texVideo)
                    drawQuad(progVideo)
                }
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glUseProgram(progOverlay)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texOverlay)
                drawQuad(progOverlay)
                EGL14.eglSwapBuffers(eglDisplay, eglSurface)
            } catch (e: Exception) { }
        }

        private fun drawQuad(p: Int) {
            val aPos = GLES20.glGetAttribLocation(p, "aPos")
            val aTex = GLES20.glGetAttribLocation(p, "aTex")
            quad.position(0)
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, quad)
            GLES20.glEnableVertexAttribArray(aPos)
            quad.position(2)
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, quad)
            GLES20.glEnableVertexAttribArray(aTex)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        private fun releaseAll() {
            stopVideo()
            try {
                if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                    EGL14.eglTerminate(eglDisplay)
                }
            } catch (e: Exception) { }
            eglDisplay = EGL14.EGL_NO_DISPLAY; eglContext = EGL14.EGL_NO_CONTEXT; eglSurface = EGL14.EGL_NO_SURFACE
            overlay?.recycle(); overlay = null
        }
    }

    companion object {
        private const val VS = """
            attribute vec4 aPos;
            attribute vec2 aTex;
            uniform mat4 uTexM;
            uniform vec2 uScale;
            varying vec2 vTex;
            varying vec2 vRaw;
            void main() {
                gl_Position = aPos;
                vec2 t = (aTex - 0.5) * uScale + 0.5;
                vTex = (uTexM * vec4(t, 0.0, 1.0)).xy;
                vRaw = vec2(aTex.x, 1.0 - aTex.y);
            }
        """
        private const val FS_VIDEO = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES sTex;
            varying vec2 vTex;
            varying vec2 vRaw;
            void main() { gl_FragColor = texture2D(sTex, vTex); }
        """
        private const val FS_OVERLAY = """
            precision mediump float;
            uniform sampler2D sTex;
            varying vec2 vTex;
            varying vec2 vRaw;
            void main() { gl_FragColor = texture2D(sTex, vRaw); }
        """
    }
}

package com.lien.gratitudewall

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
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
import android.view.Surface
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 배경화면 화면을 OpenGL로 그려요.
 * - 보통 배경: 배경+문구를 그린 그림 한 장을 그대로 보여 줘요 (showStill)
 * - 움직이는 배경: 영상을 꽉 차게(가운데 맞춰 잘라서) 반복 재생하고, 그 위에 문구만 그린 투명 그림을 얹어요 (playVideo)
 * 같은 화면에 Canvas와 OpenGL을 번갈아 쓰면 기기에 따라 화면이 안 나올 수 있어서, 이걸 쓰는 동안엔 모두 여기서 그려요.
 * 그리는 일은 모두 따로 만든 스레드에서 해요.
 */
class LiveVideo(private val target: Surface, w: Int, hgt: Int) {

    private val thread = HandlerThread("live-video").apply { start() }
    private val h = Handler(thread.looper)

    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var videoProg = 0
    private var overlayProg = 0
    private var videoTex = 0
    private var overlayTex = 0
    private var hasOverlay = false
    private var stillMode = true
    private var st: SurfaceTexture? = null
    private var player: MediaPlayer? = null
    private var width = 1
    private var height = 1
    private var videoW = 9
    private var videoH = 16
    private val texMatrix = FloatArray(16)
    @Volatile var file: File? = null
        private set
    @Volatile var failed = false
        private set
    /** OpenGL을 쓸 수 있는지 (false면 예전처럼 Canvas로 그려요) */
    val ok: Boolean

    init {
        width = w.coerceAtLeast(1); height = hgt.coerceAtLeast(1)
        val ready = CountDownLatch(1)
        var good = false
        h.post {
            good = try { setupGl(); true } catch (e: Exception) { false }
            ready.countDown()
        }
        ready.await(3, TimeUnit.SECONDS)
        ok = good
    }

    /** 보통 배경: 다 그린 그림(배경+문구, 화면 크기)을 보여 줘요 */
    fun showStill(bmp: Bitmap) {
        file = null
        failed = false
        h.post {
            stopPlayer()
            if (display == EGL14.EGL_NO_DISPLAY) { bmp.recycle(); return@post }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            bmp.recycle()
            stillMode = true
            drawStill()
        }
    }

    private fun drawStill() {
        GLES20.glViewport(0, 0, width, height)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(overlayProg)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
        quad(overlayProg, 1f, 1f, BITMAP_UV)
        EGL14.eglSwapBuffers(display, surface)
    }

    private fun stopPlayer() {
        try { player?.release() } catch (e: Exception) {}
        player = null
        try { st?.release() } catch (e: Exception) {}
        st = null
        hasOverlay = false
    }

    /** 움직이는 배경: 영상을 열고 반복 재생해요 (같은 영상이면 그대로) */
    fun playVideo(f: File) {
        if (file == f && !failed) return
        file = f
        failed = false
        h.post {
            try {
                stopPlayer()
                stillMode = false
                if (display == EGL14.EGL_NO_DISPLAY) throw IllegalStateException("no gl")
                val tex = SurfaceTexture(videoTex)
                tex.setOnFrameAvailableListener({ drawFrame() }, h)
                st = tex
                val s = Surface(tex)
                player = MediaPlayer().apply {
                    setDataSource(f.path)
                    setSurface(s)
                    isLooping = true
                    setVolume(0f, 0f)
                    setOnVideoSizeChangedListener { _, vw, vh -> if (vw > 0 && vh > 0) { videoW = vw; videoH = vh } }
                    setOnErrorListener { _, _, _ -> failed = true; true }
                    prepare()
                    start()
                }
                s.release()
            } catch (e: Exception) {
                failed = true
            }
        }
    }

    /** 문구를 바꿔요 (글자만 그린 투명 그림, 화면 크기와 같게) */
    fun setOverlay(bmp: Bitmap) {
        h.post {
            if (display == EGL14.EGL_NO_DISPLAY || stillMode) { bmp.recycle(); return@post }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            bmp.recycle()
            hasOverlay = true
            drawFrame()
        }
    }

    fun pause() = h.post { try { player?.pause() } catch (e: Exception) {} }

    fun resume() = h.post { try { player?.start() } catch (e: Exception) {} }

    /** 다 정리해요. 끝날 때까지 기다려서, 그다음엔 같은 화면에 보통 그림을 다시 그릴 수 있어요. */
    fun release() {
        val done = CountDownLatch(1)
        h.post {
            stopPlayer()
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglReleaseThread()
                EGL14.eglTerminate(display)
            }
            display = EGL14.EGL_NO_DISPLAY; context = EGL14.EGL_NO_CONTEXT; surface = EGL14.EGL_NO_SURFACE
            done.countDown()
        }
        done.await(2, TimeUnit.SECONDS)
        thread.quitSafely()
    }

    // ----- OpenGL -----

    private fun setupGl() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val ver = IntArray(2)
        EGL14.eglInitialize(display, ver, 0, ver, 1)
        val attrs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val num = IntArray(1)
        EGL14.eglChooseConfig(display, attrs, 0, configs, 0, 1, num, 0)
        val config = configs[0] ?: throw IllegalStateException("no egl config")
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        surface = EGL14.eglCreateWindowSurface(display, config, target, intArrayOf(EGL14.EGL_NONE), 0)
        if (surface == EGL14.EGL_NO_SURFACE) throw IllegalStateException("no egl surface")
        EGL14.eglMakeCurrent(display, surface, surface, context)

        videoProg = program(VERTEX, VIDEO_FRAG)
        overlayProg = program(VERTEX, OVERLAY_FRAG)
        val t = IntArray(2)
        GLES20.glGenTextures(2, t, 0)
        videoTex = t[0]; overlayTex = t[1]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTex)
        texParams(GLES11Ext.GL_TEXTURE_EXTERNAL_OES)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
        texParams(GLES20.GL_TEXTURE_2D)
    }

    private fun texParams(target: Int) {
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(target, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
    }

    private fun drawFrame() {
        if (display == EGL14.EGL_NO_DISPLAY || stillMode) return
        val tex = st ?: return
        try {
            tex.updateTexImage()
            tex.getTransformMatrix(texMatrix)
        } catch (e: Exception) {
            return
        }
        GLES20.glViewport(0, 0, width, height)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        // 영상: 화면을 꽉 채우게 (넘치는 쪽은 잘라요)
        val va = videoW.toFloat() / videoH
        val sa = width.toFloat() / height
        val sx = if (va > sa) va / sa else 1f
        val sy = if (va > sa) 1f else sa / va
        GLES20.glUseProgram(videoProg)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTex)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(videoProg, "uTex"), 1, false, texMatrix, 0)
        quad(videoProg, sx, sy, VIDEO_UV)

        // 문구
        if (hasOverlay) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)   // 안드로이드 그림은 알파가 미리 곱해져 있어요
            GLES20.glUseProgram(overlayProg)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
            quad(overlayProg, 1f, 1f, BITMAP_UV)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        EGL14.eglSwapBuffers(display, surface)
    }

    private fun quad(prog: Int, sx: Float, sy: Float, uv: FloatBuffer) {
        val pos = buf(floatArrayOf(-sx, -sy, sx, -sy, -sx, sy, sx, sy))
        val aPos = GLES20.glGetAttribLocation(prog, "aPos")
        val aUv = GLES20.glGetAttribLocation(prog, "aUv")
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, pos)
        GLES20.glEnableVertexAttribArray(aUv)
        uv.position(0)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 0, uv)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    private fun program(vs: String, fs: String): Int {
        fun shader(type: Int, src: String) = GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, src)
            GLES20.glCompileShader(it)
        }
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, vs))
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fs))
        GLES20.glLinkProgram(p)
        return p
    }

    companion object {
        private fun buf(a: FloatArray): FloatBuffer =
            ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(a); position(0) }

        // 영상은 SurfaceTexture 행렬이 위아래를 맞춰 줘요. 그림(Bitmap)은 첫 줄이 위쪽이라 v를 뒤집어요.
        private val VIDEO_UV = buf(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f))
        private val BITMAP_UV = buf(floatArrayOf(0f, 1f, 1f, 1f, 0f, 0f, 1f, 0f))

        private val VERTEX = """
            attribute vec2 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() { gl_Position = vec4(aPos, 0.0, 1.0); vUv = aUv; }
        """.trimIndent()
        private val VIDEO_FRAG = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES uSam;
            uniform mat4 uTex;
            varying vec2 vUv;
            void main() { gl_FragColor = texture2D(uSam, (uTex * vec4(vUv, 0.0, 1.0)).xy); }
        """.trimIndent()
        private val OVERLAY_FRAG = """
            precision mediump float;
            uniform sampler2D uSam;
            varying vec2 vUv;
            void main() { gl_FragColor = texture2D(uSam, vUv); }
        """.trimIndent()
    }
}

package com.lien.gratitudewall

import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * 라이브 배경화면.
 * - 화면을 켤 때마다 새 감사 문구로 바뀌어요.
 * - 화면이 켜져 있는 동안에도 30분마다 바뀌어요.
 */
class GratitudeWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        RemoteWalls.init(this)
        return GratitudeEngine()
    }

    inner class GratitudeEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var phrase: String = ""
        private var bgId: String? = null
        private val intervalMs = 30L * 60L * 1000L

        private val tick = object : Runnable {
            override fun run() {
                nextPhrase()
                draw()
                handler.postDelayed(this, intervalMs)
            }
        }

        private fun nextPhrase() {
            phrase = Phrases.random(this@GratitudeWallpaperService, phrase)
            bgId = Backgrounds.forWallpaper(this@GratitudeWallpaperService, bgId).id
        }

        override fun onVisibilityChanged(visible: Boolean) {
            handler.removeCallbacks(tick)
            if (visible) {
                nextPhrase()
                draw()
                handler.postDelayed(tick, intervalMs)
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            if (phrase.isEmpty()) nextPhrase()
            draw()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            handler.removeCallbacks(tick)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            handler.removeCallbacks(tick)
            super.onDestroy()
        }

        private fun draw() {
            val holder = surfaceHolder
            val canvas = (try { holder.lockCanvas() } catch (e: Exception) { null }) ?: return
            try {
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()
                val bg = Backgrounds.byId(bgId ?: Prefs.bgId(this@GratitudeWallpaperService))
                bg.draw(canvas, w, h)
                Renderer.drawPhrase(canvas, w, h, phrase)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }
}

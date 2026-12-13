package com.lien.gratitudewall

import android.content.SharedPreferences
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
        private var seenStamp = -1L
        private var holdPick = false   // 방금 적용한 배경을 한 번 더 지켜 줘요
        private var holdPhrase = false // 고른 문장으로 적용했으면 다음에 보일 때도 그 문장 그대로
        private var hiddenSince = 0L   // 화면이 꺼진 시각 (0 = 아직 한 번도 안 꺼짐)
        private val intervalMs = 30L * 60L * 1000L

        // 앱에서 새 배경을 "적용"하면 바로 다시 그려요 (미리보기 화면 포함)
        private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "pick_stamp" || key == "bg") draw()
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            getSharedPreferences("gratitude", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(prefsListener)
        }

        /** 방금 "적용"한 배경이 있으면 랜덤 모드여도 그걸 먼저 보여 줘요 */
        private fun takeNewPick(): Boolean {
            val ctx = this@GratitudeWallpaperService
            val stamp = Prefs.pickStamp(ctx)
            if (stamp == seenStamp) return false
            seenStamp = stamp
            bgId = Backgrounds.byId(Prefs.bgId(ctx)).id
            holdPick = true
            val picked = Prefs.pickPhrase(ctx)   // 고른 문장으로 적용했으면 그 문장부터
            holdPhrase = picked.isNotBlank()
            if (holdPhrase) phrase = picked
            return true
        }

        private val tick = object : Runnable {
            override fun run() {
                nextPhrase()
                draw()
                handler.postDelayed(this, intervalMs)
            }
        }

        /** 새 문구로. changeBg면 (랜덤 모드일 때) 배경도 바꿔요. 방금 적용한 배경이 있으면 그게 우선 */
        private fun nextPhrase(changeBg: Boolean = true) {
            if (holdPhrase) holdPhrase = false   // 적용 직후 첫 번째로 다시 보일 때는 고른 문장 그대로
            else phrase = Phrases.random(this@GratitudeWallpaperService, phrase)
            val picked = takeNewPick()
            Prefs.addRecent(this@GratitudeWallpaperService, phrase, Prefs.lang(this@GratitudeWallpaperService))
            if (picked) return
            if (bgId == null) bgId = Backgrounds.forWallpaper(this@GratitudeWallpaperService, null).id
            else if (changeBg) {
                if (holdPick) holdPick = false   // 적용 직후 첫 번째로 다시 보일 때는 그대로
                else bgId = Backgrounds.forWallpaper(this@GratitudeWallpaperService, bgId).id
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            handler.removeCallbacks(tick)
            if (visible) {
                // 미리보기·설정 직후처럼 처음 보일 때는 배경을 그대로 두고,
                // 화면이 꺼졌다가(1초 이상) 다시 켜질 때만 랜덤 배경으로 바꿔요
                val reallyReopened = hiddenSince > 0L && System.currentTimeMillis() - hiddenSince > 1000L
                nextPhrase(changeBg = reallyReopened)
                draw()
                handler.postDelayed(tick, intervalMs)
            } else {
                hiddenSince = System.currentTimeMillis()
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
            getSharedPreferences("gratitude", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefsListener)
            super.onDestroy()
        }

        private fun draw() {
            takeNewPick()
            if (phrase.isEmpty()) phrase = Phrases.random(this@GratitudeWallpaperService)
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

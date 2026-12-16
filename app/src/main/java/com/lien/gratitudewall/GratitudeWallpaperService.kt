package com.lien.gratitudewall

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * 라이브 배경화면.
 * - 화면을 켤 때마다 새 감사 문구로 바뀌어요.
 * - 화면이 켜져 있는 동안에도 30분마다 바뀌어요.
 * - 움직이는 배경(영상)이면 영상을 반복 재생하고 그 위에 문구를 얹어요 (LiveVideo).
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
        private var live: LiveVideo? = null   // OpenGL로 그리는 중일 때 (보통 배경·움직이는 배경 모두)
        private var glBroken = false          // 이 기기에서 OpenGL이 안 되면 예전처럼 Canvas로
        private var surfW = 0
        private var surfH = 0
        private var destroyed = false

        // 앱에서 새 배경을 "적용"하면 바로 다시 그려요 (미리보기 화면 포함)
        private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "pick_stamp" || key == "bg" || key == "phrase_pos" || key == "phrase_size") draw()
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
            if (!visible) live?.pause()   // 안 보일 때는 영상을 멈춰서 배터리를 아껴요
            if (visible) {
                // 미리보기·설정 직후처럼 처음 보일 때는 배경을 그대로 두고,
                // 화면이 꺼졌다가(1초 이상) 다시 켜질 때만 랜덤 배경으로 바꿔요
                val reallyReopened = hiddenSince > 0L && System.currentTimeMillis() - hiddenSince > 1000L
                // 미리보기 화면은 잠깐 숨었다 보였다를 반복해요. 그때마다 문장이 바뀌면
                // '먼저 보일 문장'과 다른 문장이 떠요 → 정말 화면을 껐다 켰을 때만 새 문장으로
                if (reallyReopened || phrase.isEmpty()) nextPhrase(changeBg = reallyReopened)
                draw()
                handler.postDelayed(tick, intervalMs)
            } else {
                hiddenSince = System.currentTimeMillis()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            if (width != surfW || height != surfH) stopLive()   // 크기가 바뀌면 영상을 새 크기로 다시 열어요
            surfW = width
            surfH = height
            if (phrase.isEmpty()) nextPhrase()
            draw()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            handler.removeCallbacks(tick)
            stopLive()
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            destroyed = true
            handler.removeCallbacks(tick)
            stopLive()
            getSharedPreferences("gratitude", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefsListener)
            super.onDestroy()
        }

        private fun stopLive() {
            live?.release()
            live = null
        }

        /** 문구만 그린 투명 그림 (영상 위에 얹어요) */
        private fun phraseBitmap(): Bitmap {
            val bmp = Bitmap.createBitmap(surfW, surfH, Bitmap.Config.ARGB_8888)
            Renderer.drawPhrase(Canvas(bmp), surfW.toFloat(), surfH.toFloat(), phrase, isPreview)
            return bmp
        }

        private fun draw() {
            if (destroyed) return
            Renderer.load(this@GratitudeWallpaperService)   // 설정에서 바꾼 문구 자리·크기
            takeNewPick()
            if (phrase.isEmpty()) phrase = Phrases.random(this@GratitudeWallpaperService)
            val ctx = this@GratitudeWallpaperService
            val bg = Backgrounds.byId(bgId ?: Prefs.bgId(ctx))
            val holder = surfaceHolder

            if (surfW <= 0 || surfH <= 0) return   // 화면 크기를 알기 전엔 그리지 않아요

            // 움직이는 배경인데 영상을 아직 안 받았으면 대표 그림을 보여 주면서 받기 시작
            val video = if (bg.video) RemoteWalls.videoFile(ctx, bg.id) else null
            if (bg.video && video == null) RemoteWalls.fetchVideo(ctx, bg.id) { ok -> if (ok) draw() }

            if (live == null && !glBroken) {
                val lv = LiveVideo(holder.surface, surfW, surfH)
                if (lv.ok) live = lv else { lv.release(); glBroken = true }
            }
            val lv = live
            if (lv != null) {
                if (video != null && !(lv.file == video && lv.failed)) {
                    lv.playVideo(video)
                    lv.setOverlay(phraseBitmap())
                    if (isVisible) lv.resume()
                } else {
                    lv.showStill(Renderer.bitmap(bg, surfW, surfH, phrase, isPreview))
                }
                return
            }

            // OpenGL이 안 되는 기기: 예전처럼 Canvas로 (움직이는 배경은 대표 그림으로)
            val canvas = (try { holder.lockCanvas() } catch (e: Exception) { null }) ?: return
            try {
                val w = canvas.width.toFloat()
                val h = canvas.height.toFloat()
                bg.draw(canvas, w, h)
                Renderer.drawPhrase(canvas, w, h, phrase, isPreview)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }
        }
    }
}

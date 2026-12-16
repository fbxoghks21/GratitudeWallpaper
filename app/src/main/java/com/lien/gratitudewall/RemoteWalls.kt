package com.lien.gratitudewall

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

/**
 * 사진 배경 (GitHub의 wallpapers 폴더에서 받아와요).
 * wallpapers/index.json 에 한 줄 추가하고 사진을 올리면, 앱 업데이트 없이 새 배경이 생겨요.
 */
object RemoteWalls {

    private const val BASE = "https://raw.githubusercontent.com/fbxoghks21/GratitudeWallpaper/main/wallpapers/"

    data class Info(val id: String, val ko: String, val vi: String, val file: String, val cat: String, val best: Boolean = false, val free: Boolean = false,
                    val topic: String = "scenery", val style: String = "art", val video: String = "", val videoKb: Int = 0)

    @Volatile private var infos: List<Info> = emptyList()
    private var appCtx: Context? = null

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** 사진 배경들 (Bg 형태) */
    val bgs: List<Bg>
        get() = infos.map { info -> Bg("r_" + info.id, info.ko, info.vi, info.cat, info.best, info.free, info.topic, info.style, info.video.isNotEmpty(), info.videoKb) { c, w, h -> draw(info, c, w, h) } }

    fun init(ctx: Context) {
        if (appCtx != null) return
        appCtx = ctx.applicationContext
        infos = parse(prefs(ctx).getString("index", null)).filter { File(dir(ctx), it.file).exists() }
    }

    /** 이 배경을 지금 바로 그릴 수 있는지 (사진 배경은 파일을 다 받았을 때만 true) */
    fun ready(bgId: String): Boolean {
        if (!bgId.startsWith("r_")) return true
        val ctx = appCtx ?: return false
        val info = infos.firstOrNull { "r_" + it.id == bgId } ?: return false
        return File(dir(ctx), info.file).exists()
    }

    /** 움직이는 배경: 영상 파일 (아직 안 받았으면 null) */
    fun videoFile(ctx: Context, bgId: String): File? {
        init(ctx)
        val info = infos.firstOrNull { "r_" + it.id == bgId } ?: return null
        if (info.video.isEmpty()) return null
        val f = File(dir(ctx), info.video)
        return if (f.exists()) f else null
    }

    private val fetching = mutableMapOf<String, MutableList<(Boolean) -> Unit>>()   // 받는 중인 영상 → 다 받으면 알려 줄 곳들

    /**
     * 움직이는 배경 영상은 데이터를 아끼려고 고를 때(미리보기·적용) 받아요.
     * 다 받으면 done(true), 못 받으면 done(false). 이미 있으면 바로 done(true).
     */
    fun fetchVideo(ctx: Context, bgId: String, done: (Boolean) -> Unit) {
        init(ctx)
        val app = ctx.applicationContext
        val info = infos.firstOrNull { "r_" + it.id == bgId }
        if (info == null || info.video.isEmpty()) { done(false); return }
        val f = File(dir(app), info.video)
        if (f.exists()) { done(true); return }
        synchronized(fetching) {
            val waiting = fetching[info.video]
            if (waiting != null) { waiting.add(done); return }
            fetching[info.video] = mutableListOf(done)
        }
        Thread {
            var ok = false
            try {
                val tmp = File(dir(app), info.video + ".part")
                tmp.writeBytes(download(BASE + info.video))
                ok = tmp.renameTo(f)
            } catch (e: Exception) {
                // 인터넷이 없으면 다음에 다시
            }
            val waiters = synchronized(fetching) { fetching.remove(info.video) }.orEmpty()
            Handler(Looper.getMainLooper()).post { waiters.forEach { it(ok) } }
        }.start()
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("remote_walls", Context.MODE_PRIVATE)
    private fun dir(ctx: Context) = File(ctx.filesDir, "walls").apply { mkdirs() }

    private fun parse(json: String?): List<Info> = try {
        val arr = JSONObject(json ?: "").getJSONArray("walls")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val cat = o.optString("cat", "photo")
            // topic/style 이 없는 예전 항목은 cat 으로 짐작해요
            val topic = o.optString("topic", if (cat == "animal") "animal" else "scenery")
            val style = o.optString("style", if (cat in listOf("photo", "najeon", "anime")) cat else "art")
            Info(o.getString("id"), o.getString("ko"), o.optString("vi", o.getString("ko")), o.getString("file"), cat, o.optBoolean("best", false), o.optBoolean("free", false), topic, style, o.optString("video", ""), o.optInt("vkb", 0))
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun download(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 30000
        c.useCaches = false
        try {
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    @Volatile private var syncing = false
    @Volatile private var lastSync = 0L

    /**
     * 목록과 사진을 받아 와요. 바뀐 게 있으면 화면에서 done() 실행.
     * 앱을 처음 열 때(force)와, 다시 화면으로 돌아올 때(1분에 한 번) 불러요.
     * 사진 한 장을 못 받아도 나머지는 먼저 보여 주고, 못 받은 건 다음에 다시 받아요.
     */
    fun sync(ctx: Context, force: Boolean = true, done: () -> Unit) {
        init(ctx)
        val now = System.currentTimeMillis()
        if (syncing || (!force && now - lastSync < 60 * 1000L)) return   // 다시 돌아올 때도 1분만 지나면 새 목록 확인
        syncing = true
        lastSync = now
        val app = ctx.applicationContext
        Thread {
            var changed = false
            try {
                Prefs.setPhrasesJson(app, String(download(BASE + "phrases.json?t=" + now / 60000), Charsets.UTF_8))
            } catch (e: Exception) {
                // 명언은 다음에 다시
            }
            try {
                val json = String(download(BASE + "index.json?t=" + now / 60000), Charsets.UTF_8)   // ?t= : GitHub 캐시(최대 5분) 때문에 예전 목록을 받지 않게
                val list = parse(json)
                if (list.isNotEmpty()) {
                    prefs(app).edit().putString("index", json).apply()
                    var got = 0
                    for (info in list) {
                        val f = File(dir(app), info.file)
                        if (!f.exists()) {
                            try {
                                val tmp = File(dir(app), info.file + ".part")
                                tmp.writeBytes(download(BASE + info.file))
                                tmp.renameTo(f)
                                changed = true
                                got++
                                // 처음 설치하면 사진이 많아요: 6장 받을 때마다 받은 것부터 화면에 보여 줘요
                                if (got % 6 == 0) {
                                    infos = list.filter { File(dir(app), it.file).exists() }
                                    Handler(Looper.getMainLooper()).post(done)
                                }
                            } catch (e: Exception) {
                                // 이 사진은 다음에 다시
                            }
                        }
                    }
                    // 목록에서 빠진 예전 영상(이름이 바뀐 것)은 지워서 자리를 비워요
                    val keep = list.map { it.video }.filter { it.isNotEmpty() }.toSet()
                    dir(app).listFiles()?.forEach { f -> if (f.name.endsWith(".mp4") && f.name !in keep) f.delete() }
                    val ready = list.filter { File(dir(app), it.file).exists() }
                    if (ready != infos) {
                        infos = ready
                        changed = true
                    }
                }
            } catch (e: Exception) {
                // 인터넷이 없으면 다음에 다시 시도
            }
            syncing = false
            if (changed) Handler(Looper.getMainLooper()).post(done)
        }.start()
    }

    private fun bitmap(info: Info, w: Int, h: Int): Bitmap? {
        val key = "${info.file}@${w}x$h"   // 파일 이름으로: 그림이 바뀌면(_v3 등) 새로 그려요
        cache.get(key)?.let { return it }
        val ctx = appCtx ?: return null
        val f = File(dir(ctx), info.file)
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= w && bounds.outHeight / (sample * 2) >= h) sample *= 2
        val bmp = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        cache.put(key, bmp)
        return bmp
    }

    private fun draw(info: Info, c: Canvas, w: Float, h: Float) {
        val bmp = bitmap(info, w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1))
        if (bmp == null) {
            c.drawColor(Color.parseColor("#3a5a6a"))   // 아직 받는 중
            return
        }
        val scale = max(w / bmp.width, h / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = (w - dw) / 2f
        val top = (h - dh) / 2f
        c.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    }
}

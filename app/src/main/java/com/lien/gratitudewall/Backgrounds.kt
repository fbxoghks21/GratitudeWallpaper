package com.lien.gratitudewall

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import java.util.Random
import kotlin.math.sin

/** 배경 하나. draw()는 어떤 크기의 캔버스에도 그릴 수 있어요 (미리보기, 고화질, 라이브 배경화면 공용). */
class Bg(
    val id: String,
    private val ko: String,
    private val vi: String,
    val cat: String = "simple",     // photo / art / anime / animal / simple
    val best: Boolean = false,      // BEST 탭에 보일지
    val free: Boolean = true,       // 광고 없이 바로 쓸 수 있는 기본 배경인지 (기본 그림은 모두 무료)
    val topic: String = "scenery",  // 주제: animal / travel / space / pattern / flower / scenery / people / env / future / myth / live
    val style: String = "art",      // 화풍: photo / art / najeon / anime
    val video: Boolean = false,     // 움직이는 배경(영상)인지. 그림(draw)은 영상을 받기 전에 보여 줄 대표 그림
    val videoKb: Int = 0,           // 영상 파일 크기(KB). 받기 전에 "약 2.1MB"처럼 보여 줘요 (모르면 0)
    val draw: (Canvas, Float, Float) -> Unit
) {
    fun name(lang: String) = if (lang == "vi") vi else ko
}

object Backgrounds {

    private fun col(hex: String) = Color.parseColor(hex)
    private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color.argb((a * 255).toInt(), r, g, b)
    private fun white(a: Float) = rgba(255, 255, 255, a)

    private fun fillGrad(
        c: Canvas, w: Float, h: Float, colors: List<String>,
        x0: Float = 0f, y0: Float = 0f, x1: Float = 0f, y1: Float = 1f
    ) {
        val p = Paint()
        p.shader = LinearGradient(
            x0 * w, y0 * h, x1 * w, y1 * h,
            colors.map { col(it) }.toIntArray(), null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, p)
    }

    private fun circle(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        c.drawCircle(x, y, r, p)
    }

    private fun wave(c: Canvas, w: Float, h: Float, y: Float, amp: Float, len: Float, ph: Float, color: Int) {
        val path = Path()
        path.moveTo(0f, h)
        var x = 0f
        val step = w / 60f
        while (x <= w + 0.5f) {
            path.lineTo(x, y + sin(x / len + ph) * amp)
            x += step
        }
        path.lineTo(w, h)
        path.close()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        c.drawPath(path, p)
    }

    private fun hills(c: Canvas, w: Float, h: Float, y: Float, amp: Float, seed: Long, color: Int) {
        val r = Random(seed)
        val path = Path()
        path.moveTo(0f, h)
        path.lineTo(0f, y)
        var px = 0f
        for (i in 1..6) {
            val x = w * i / 6f
            val yy = y - r.nextFloat() * amp
            path.quadTo(px + (x - px) / 2f, yy - amp * 0.3f, x, yy)
            px = x
        }
        path.lineTo(w, h)
        path.close()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        c.drawPath(path, p)
    }

    /** 사진 배경(제주 시리즈 등) + 코드로 그린 기본 배경 */
    /** 서버 배경만 보여 줌. 기본 그라데이션은 인터넷이 안 될 때만 대신 씀 */
    val all: List<Bg>
        get() = RemoteWalls.bgs.ifEmpty { builtIn }

    /** 카테고리별 배경 (best = 추천 표시된 것) */
    /** 배경 탭: 주제 칩(best 포함) + 화풍 줄(all 이면 거르지 않음) */
    fun inTopic(topic: String, style: String = "all"): List<Bg> =
        (when (topic) {
            "best" -> all.filter { it.best }
            "najeon" -> all.filter { it.style == "najeon" }   // 자개: 주제와 상관없이 자개 그림 모두 (앱의 대표 특색)
            else -> all.filter { it.topic == topic }
        })
            .filter { style == "all" || it.style == style }

    fun inCat(key: String): List<Bg> = when (key) {
        "all" -> all
        "best" -> all.filter { it.best }
        else -> all.filter { it.cat == key }
    }

    private val builtIn: List<Bg> = listOf(
        Bg("sunset", "제주 노을", "Hoàng hôn Jeju") { c, w, h ->
            fillGrad(c, w, h, listOf("#2b3a67", "#b25e7a", "#f29e6b", "#ffd59e"))
            circle(c, w * .5f, h * .62f, w * .17f, rgba(255, 236, 190, .95f))
            wave(c, w, h, h * .64f, h * .008f, w * .08f, 0f, col("#3d4f7a"))
            wave(c, w, h, h * .70f, h * .010f, w * .10f, 2f, col("#2e3d63"))
            wave(c, w, h, h * .80f, h * .012f, w * .13f, 4f, col("#22304f"))
            val p = Paint().apply { color = rgba(255, 220, 170, .35f) }
            for (i in 0 until 8) {
                val left = w * (.4f + sin(i.toFloat()) * .05f)
                val top = h * (.65f + i * .012f)
                c.drawRect(left, top, left + w * (.2f - i * .02f), top + h * .003f, p)
            }
        },
        Bg("ocean", "맑은 바다", "Biển trong") { c, w, h ->
            fillGrad(c, w, h, listOf("#bfe6f2", "#7cc6dc", "#2a8fb0", "#0f5a7a"))
            for (i in 0 until 5) {
                wave(c, w, h, h * (.42f + i * .11f), h * .012f, w * (.07f + i * .02f), i * 1.3f, white(.08f + i * .02f))
            }
            val r = Random(7)
            repeat(40) { circle(c, r.nextFloat() * w, h * .45f + r.nextFloat() * h * .55f, r.nextFloat() * w * .006f + 1f, white(.35f)) }
        },
        Bg("stars", "별이 빛나는 밤", "Đêm đầy sao") { c, w, h ->
            fillGrad(c, w, h, listOf("#0b1026", "#1b2350", "#3a3f7a", "#6e5a8f"))
            val r = Random(3)
            repeat(260) { circle(c, r.nextFloat() * w, r.nextFloat() * h * .75f, r.nextFloat() * w * .003f + .4f, white(.3f + r.nextFloat() * .7f)) }
            circle(c, w * .75f, h * .2f, w * .08f, rgba(255, 248, 220, .95f))
            circle(c, w * .79f, h * .19f, w * .07f, col("#1b2350"))
            hills(c, w, h, h * .85f, h * .06f, 11, col("#141a3a"))
            hills(c, w, h, h * .92f, h * .04f, 5, col("#0b0f25"))
        },
        Bg("forest", "숲속 아침", "Rừng buổi sáng") { c, w, h ->
            fillGrad(c, w, h, listOf("#f5efd8", "#d9e6c7", "#9cc39b", "#4f7f5c"))
            circle(c, w * .3f, h * .25f, w * .12f, rgba(255, 245, 200, .8f))
            hills(c, w, h, h * .60f, h * .08f, 2, rgba(120, 165, 120, .7f))
            hills(c, w, h, h * .70f, h * .08f, 9, rgba(80, 130, 95, .85f))
            hills(c, w, h, h * .82f, h * .06f, 4, col("#35604a"))
        },
        Bg("pastel", "파스텔 물결", "Sóng pastel") { c, w, h ->
            fillGrad(c, w, h, listOf("#fde2e4", "#e2ece9", "#dfe7fd"), 0f, 0f, 1f, 1f)
            val cols = listOf(rgba(255, 200, 210, .5f), rgba(190, 225, 215, .55f), rgba(200, 210, 250, .55f), rgba(255, 230, 200, .5f))
            cols.forEachIndexed { i, f -> wave(c, w, h, h * (.35f + i * .15f), h * .04f, w * .18f, i * 1.7f, f) }
        },
        Bg("dawn", "새벽 산", "Núi bình minh") { c, w, h ->
            fillGrad(c, w, h, listOf("#5b6f9a", "#c7a5b8", "#f6d2b8", "#fbe9d0"))
            circle(c, w * .62f, h * .48f, w * .1f, rgba(255, 240, 215, .9f))
            hills(c, w, h, h * .55f, h * .12f, 21, rgba(120, 110, 150, .6f))
            hills(c, w, h, h * .68f, h * .10f, 13, rgba(85, 80, 120, .8f))
            hills(c, w, h, h * .82f, h * .08f, 6, col("#3b3a5e"))
        },
        Bg("sand", "모래와 햇살", "Cát và nắng") { c, w, h ->
            fillGrad(c, w, h, listOf("#fff6e6", "#f6deb8", "#e8c49a"))
            for (i in 0 until 6) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * .004f
                    color = rgba(190, 140, 90, .12f + i * .03f)
                }
                val path = Path()
                var x = 0f
                while (x <= w + 0.5f) {
                    val y = h * (.5f + i * .08f) + sin(x / (w * .12f) + i) * h * .015f
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += w / 50f
                }
                c.drawPath(path, p)
            }
            circle(c, w * .8f, h * .15f, w * .14f, rgba(255, 220, 150, .55f))
        },
        Bg("mono", "고요한 초록", "Xanh tĩnh lặng") { c, w, h ->
            fillGrad(c, w, h, listOf("#e8efe9", "#b9cfc0", "#6f9580", "#2c5f4f"))
            circle(c, w * .2f, h * .3f, w * .5f, white(.12f))
            circle(c, w * .9f, h * .6f, w * .4f, white(.08f))
        }
    )

    fun byId(id: String?): Bg = all.firstOrNull { it.id == id } ?: all[0]

    /** 랜덤 모드면 고른 묶음(없으면 보관함 전체)에서 하나(직전 것 제외), 아니면 지정한 배경 */
    fun forWallpaper(ctx: android.content.Context, previous: String?): Bg {
        val saved = Prefs.saved(ctx).filter { id -> all.any { it.id == id } }
        val pool = Prefs.randomPool(ctx).filter { it in saved }
        val from = if (pool.size >= 2) pool else saved
        if (Prefs.randomMode(ctx) && from.size >= 2) {
            return byId(from.filter { it != previous }.random())
        }
        return byId(Prefs.bgId(ctx))
    }
}

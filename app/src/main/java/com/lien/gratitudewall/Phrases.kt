package com.lien.gratitudewall

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.util.Calendar
import java.util.Locale

/** 앱 설정 (선택한 배경, 언어, 내 감사 문구) */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("gratitude", Context.MODE_PRIVATE)

    fun lang(ctx: Context): String =
        sp(ctx).getString("lang", null) ?: if (Locale.getDefault().language == "vi") "vi" else "ko"
    fun setLang(ctx: Context, v: String) = sp(ctx).edit().putString("lang", v).apply()

    fun bgId(ctx: Context): String = sp(ctx).getString("bg", "sunset") ?: "sunset"
    fun setBgId(ctx: Context, v: String) = sp(ctx).edit().putString("bg", v).apply()

    fun custom(ctx: Context): List<String> =
        (sp(ctx).getString("custom", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun setCustom(ctx: Context, list: List<String>) =
        sp(ctx).edit().putString("custom", list.joinToString("\n")).apply()

    /** 공감 게시판에서 뽑힌 '이번 주의 감사' (언어별, 최근 30개) */
    fun winners(ctx: Context, lang: String): List<String> =
        (sp(ctx).getString("winners_$lang", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun addWinners(ctx: Context, lang: String, items: List<String>) {
        val merged = (items + winners(ctx, lang)).distinct().take(30)
        sp(ctx).edit().putString("winners_$lang", merged.joinToString("\n")).apply()
    }

    /** 내가 공감/신고한 글 (버튼 표시용) */
    fun marked(ctx: Context, kind: String): Set<String> =
        sp(ctx).getStringSet("marked_$kind", emptySet()) ?: emptySet()
    fun mark(ctx: Context, kind: String, id: String) =
        sp(ctx).edit().putStringSet("marked_$kind", marked(ctx, kind) + id).apply()
}

/** 감사 문구. 시간대(아침/낮/밤)에 맞는 문구 + 내가 추가한 문구 중에서 랜덤 */
object Phrases {
    private val ko = mapOf(
        "morning" to listOf(
            "오늘 아침 상쾌하게 눈뜨게 해줘서 감사합니다",
            "따뜻한 아침밥을 먹을 수 있어 감사합니다",
            "새로운 하루를 다시 시작할 수 있어 감사합니다",
            "창밖의 햇살에 감사합니다",
            "가족의 ‘잘 잤어?’ 한마디에 감사합니다",
            "출근할 곳이 있어 감사합니다"
        ),
        "day" to listOf(
            "소중한 사람들이 행복하게 지낼 수 있어 감사합니다",
            "건강한 하루 감사합니다",
            "맛있는 점심 한 끼에 감사합니다",
            "함께 일하는 동료들에게 감사합니다",
            "잠깐 쉬어 갈 수 있는 여유에 감사합니다",
            "오늘도 두 발로 걸을 수 있어 감사합니다",
            "웃을 일이 하나라도 있어 감사합니다"
        ),
        "night" to listOf(
            "오늘 하루도 무사히 마칠 수 있어 감사합니다",
            "돌아올 집이 있어 감사합니다",
            "아이의 잠든 얼굴에 감사합니다",
            "오늘 수고한 나에게 감사합니다",
            "편히 누울 수 있는 잠자리에 감사합니다",
            "내일이 또 온다는 것에 감사합니다"
        )
    )

    private val vi = mapOf(
        "morning" to listOf(
            "Cảm ơn vì sáng nay được thức dậy thật sảng khoái",
            "Cảm ơn vì bữa sáng ấm áp",
            "Cảm ơn vì được bắt đầu một ngày mới",
            "Cảm ơn ánh nắng ngoài cửa sổ",
            "Cảm ơn lời chào buổi sáng của gia đình",
            "Cảm ơn vì có nơi để đi làm"
        ),
        "day" to listOf(
            "Cảm ơn vì những người thân yêu được sống hạnh phúc",
            "Cảm ơn một ngày khỏe mạnh",
            "Cảm ơn bữa trưa ngon miệng",
            "Cảm ơn những đồng nghiệp bên cạnh",
            "Cảm ơn những phút nghỉ ngơi",
            "Cảm ơn vì hôm nay vẫn bước đi được bằng đôi chân",
            "Cảm ơn vì có ít nhất một điều khiến mình cười"
        ),
        "night" to listOf(
            "Cảm ơn vì đã bình an qua hết một ngày",
            "Cảm ơn vì có ngôi nhà để trở về",
            "Cảm ơn gương mặt say ngủ của con",
            "Cảm ơn chính mình đã vất vả hôm nay",
            "Cảm ơn chiếc giường êm ấm",
            "Cảm ơn vì ngày mai lại đến"
        )
    )

    private fun period(): String {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (h) {
            in 5..10 -> "morning"
            in 11..17 -> "day"
            else -> "night"
        }
    }

    fun random(ctx: Context, previous: String? = null): String {
        val lang = Prefs.lang(ctx)
        val base = (if (lang == "vi") vi else ko)[period()].orEmpty()
        val pool = base + Prefs.custom(ctx) + Prefs.winners(ctx, lang)
        val choices = pool.filter { it != previous }.ifEmpty { pool }
        return choices.random()
    }
}

/** 배경 + 문구를 그림으로 그려요 (미리보기, 사진 저장, 라이브 배경화면 공용) */
object Renderer {

    fun drawPhrase(c: Canvas, w: Float, h: Float, text: String) {
        if (text.isBlank()) return
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = w * 0.046f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            setShadowLayer(w * 0.01f, 0f, 0f, Color.argb(90, 0, 0, 0))
        }
        val boxW = w * 0.84f
        val textW = (boxW - w * 0.1f).toInt()
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, textW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.25f)
            .build()
        val pad = w * 0.05f
        val bottom = h * 0.86f          // 잠금화면 아래쪽 손전등/카메라 버튼 위
        val top = bottom - (layout.height + pad * 2)
        val left = (w - boxW) / 2f
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(50, 0, 0, 0) }
        c.drawRoundRect(RectF(left, top, left + boxW, bottom), w * 0.05f, w * 0.05f, boxPaint)
        c.save()
        c.translate(left + (boxW - textW) / 2f, top + pad)
        layout.draw(c)
        c.restore()
    }

    fun bitmap(bg: Bg, w: Int, h: Int, phrase: String?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        bg.draw(c, w.toFloat(), h.toFloat())
        if (phrase != null) drawPhrase(c, w.toFloat(), h.toFloat(), phrase)
        return bmp
    }
}
package com.lien.gratitudewall

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.util.Calendar
import java.util.Locale

/** 앱 설정 (선택한 배경, 언어, 내 감사 문구) */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("gratitude", Context.MODE_PRIVATE)

    fun lang(ctx: Context): String =
        sp(ctx).getString("lang", null) ?: if (Locale.getDefault().language == "vi") "vi" else "ko"
    fun setLang(ctx: Context, v: String) = sp(ctx).edit().putString("lang", v).apply()

    fun bgId(ctx: Context): String = sp(ctx).getString("bg", "sunset") ?: "sunset"
    fun setBgId(ctx: Context, v: String) = sp(ctx).edit().putString("bg", v).apply()

    fun custom(ctx: Context): List<String> =
        (sp(ctx).getString("custom", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun setCustom(ctx: Context, list: List<String>) =
        sp(ctx).edit().putString("custom", list.joinToString("\n")).apply()
}

/** 감사 문구. 시간대(아침/낮/밤)에 맞는 문구 + 내가 추가한 문구 중에서 랜덤 */
object Phrases {
    private val ko = mapOf(
        "morning" to listOf(
            "오늘 아침 상쾌하게 눈뜨게 해줘서 감사합니다",
            "따뜻한 아침밥을 먹을 수 있어 감사합니다",
            "새로운 하루를 다시 시작할 수 있어 감사합니다",
            "창밖의 햇살에 감사합니다",
            "가족의 ‘잘 잤어?’ 한마디에 감사합니다",
            "출근할 곳이 있어 감사합니다"
        ),
        "day" to listOf(
            "소중한 사람들이 행복하게 지낼 수 있어 감사합니다",
            "건강한 하루 감사합니다",
            "맛있는 점심 한 끼에 감사합니다",
            "함께 일하는 동료들에게 감사합니다",
            "잠깐 쉬어 갈 수 있는 여유에 감사합니다",
            "오늘도 두 발로 걸을 수 있어 감사합니다",
            "웃을 일이 하나라도 있어 감사합니다"
        ),
        "night" to listOf(
            "오늘 하루도 무사히 마칠 수 있어 감사합니다",
            "돌아올 집이 있어 감사합니다",
            "아이의 잠든 얼굴에 감사합니다",
            "오늘 수고한 나에게 감사합니다",
            "편히 누울 수 있는 잠자리에 감사합니다",
            "내일이 또 온다는 것에 감사합니다"
        )
    )

    private val vi = mapOf(
        "morning" to listOf(
            "Cảm ơn vì sáng nay được thức dậy thật sảng khoái",
            "Cảm ơn vì bữa sáng ấm áp",
            "Cảm ơn vì được bắt đầu một ngày mới",
            "Cảm ơn ánh nắng ngoài cửa sổ",
            "Cảm ơn lời chào buổi sáng của gia đình",
            "Cảm ơn vì có nơi để đi làm"
        ),
        "day" to listOf(
            "Cảm ơn vì những người thân yêu được sống hạnh phúc",
            "Cảm ơn một ngày khỏe mạnh",
            "Cảm ơn bữa trưa ngon miệng",
            "Cảm ơn những đồng nghiệp bên cạnh",
            "Cảm ơn những phút nghỉ ngơi",
            "Cảm ơn vì hôm nay vẫn bước đi được bằng đôi chân",
            "Cảm ơn vì có ít nhất một điều khiến mình cười"
        ),
        "night" to listOf(
            "Cảm ơn vì đã bình an qua hết một ngày",
            "Cảm ơn vì có ngôi nhà để trở về",
            "Cảm ơn gương mặt say ngủ của con",
            "Cảm ơn chính mình đã vất vả hôm nay",
            "Cảm ơn chiếc giường êm ấm",
            "Cảm ơn vì ngày mai lại đến"
        )
    )

    private fun period(): String {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (h) {
            in 5..10 -> "morning"
            in 11..17 -> "day"
            else -> "night"
        }
    }

    fun random(ctx: Context, previous: String? = null): String {
        val base = (if (Prefs.lang(ctx) == "vi") vi else ko)[period()].orEmpty()
        val pool = base + Prefs.custom(ctx)
        val choices = pool.filter { it != previous }.ifEmpty { pool }
        return choices.random()
    }
}

/** 배경 + 문구를 그림으로 그려요 (미리보기, 사진 저장, 라이브 배경화면 공용) */
object Renderer {

    fun drawPhrase(c: Canvas, w: Float, h: Float, text: String) {
        if (text.isBlank()) return
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = w * 0.046f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            setShadowLayer(w * 0.01f, 0f, 0f, Color.argb(90, 0, 0, 0))
        }
        val boxW = w * 0.84f
        val textW = (boxW - w * 0.1f).toInt()
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, textW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.25f)
            .build()
        val pad = w * 0.05f
        val bottom = h * 0.86f          // 잠금화면 아래쪽 손전등/카메라 버튼 위
        val top = bottom - (layout.height + pad * 2)
        val left = (w - boxW) / 2f
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(50, 0, 0, 0) }
        c.drawRoundRect(RectF(left, top, left + boxW, bottom), w * 0.05f, w * 0.05f, boxPaint)
        c.save()
        c.translate(left + (boxW - textW) / 2f, top + pad)
        layout.draw(c)
        c.restore()
    }

    fun bitmap(bg: Bg, w: Int, h: Int, phrase: String?): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        bg.draw(c, w.toFloat(), h.toFloat())
        if (phrase != null) drawPhrase(c, w.toFloat(), h.toFloat(), phrase)
        return bmp
    }
}

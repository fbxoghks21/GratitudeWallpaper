package com.lien.gratitudewall

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * 광고를 다 본 뒤 나오는 안내 화면: 배경이 준비됐다는 것, 오늘의 문구, 배경 선물 진행, 설정 3단계.
 * 광고 횟수나 금액 같은 숫자는 보여 주지 않아요 (선물 진행 칸만).
 */
class ApplyReadyActivity : Activity() {

    companion object {
        const val EXTRA_PHRASE = "phrase"
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val LINE = Color.parseColor("#E3DDD0")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "ready" to "✓ 배경이 준비됐어요",
            "readySub" to "아래 버튼을 누르고 3단계만 하면 끝나요",
            "today" to "먼저 보일 문장",
            "gift" to "🎁 배경 선물까지 %s %d/%d",
            "giftReady" to "🎁 배경 선물이 도착했어요. 첫 화면에서 골라 주세요",
            "step1" to "① 다음 화면에서 ‘배경화면 설정’을 눌러요",
            "step2" to "② ‘홈 화면 및 잠금화면’을 골라요",
            "step3" to "③ 화면을 껐다 켜서 문장을 확인해요",
            "go" to "배경화면 설정하러 가기",
            "later" to "나중에 할게요"
        ),
        "vi" to mapOf(
            "ready" to "✓ Hình nền đã sẵn sàng",
            "readySub" to "Bấm nút bên dưới và làm 3 bước là xong",
            "today" to "Câu sẽ hiện đầu tiên",
            "gift" to "🎁 Quà hình nền %s %d/%d",
            "giftReady" to "🎁 Bạn có quà hình nền. Hãy chọn ở màn hình chính",
            "step1" to "① Ở màn hình tiếp theo, bấm ‘Đặt hình nền’",
            "step2" to "② Chọn ‘Màn hình chính và màn hình khóa’",
            "step3" to "③ Tắt rồi mở màn hình để xem câu",
            "go" to "Đi đến cài đặt hình nền",
            "later" to "Để sau"
        )
    )

    private var lang = "ko"
    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius
        if (stroke > 0) setStroke(stroke, strokeColor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        val phrase = intent.getStringExtra(EXTRA_PHRASE) ?: ""
        val bg = Backgrounds.byId(Prefs.bgId(this))

        val root = ScrollView(this).apply { setBackgroundColor(BG) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(32), dp(22), dp(32))
        }
        root.addView(col)

        col.addView(text(s("ready"), 22f, ACCENT, bold = true).apply { gravity = Gravity.CENTER }, lp())
        col.addView(text(s("readySub"), 13f, MUTED).apply { gravity = Gravity.CENTER }, lp(top = 4))

        col.addView(ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 360, 780, phrase.ifBlank { null }))
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.BLACK, dp(18).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            contentDescription = bg.name(lang)
        }, LinearLayout.LayoutParams(dp(150), dp(325)).apply { topMargin = dp(16) })

        // 오늘의 문구
        if (phrase.isNotBlank()) {
            val band = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.WHITE, dp(14).toFloat(), dp(1), LINE)
                setPadding(dp(16), dp(12), dp(16), dp(12))
            }
            band.addView(text(s("today"), 12f, MUTED))
            band.addView(text(phrase, 15f, INK, bold = true).apply { setLineSpacing(0f, 1.15f) }, lp(top = 4))
            col.addView(band, lp(top = 16))
        }

        // 배경 선물 진행
        col.addView(text(giftLine(), 14f, GOLD, bold = true).apply { gravity = Gravity.CENTER }, lp(top = 14))

        // 3단계
        val steps = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(14).toFloat(), dp(1), LINE)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        listOf("step1", "step2", "step3").forEach { k ->
            steps.addView(text(s(k), 14f, INK).apply { setPadding(0, dp(4), 0, dp(4)) })
        }
        col.addView(steps, lp(top = 14))

        col.addView(Button(this).apply {
            text = s("go")
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(ACCENT, dp(14).toFloat())
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener { openWallpaperSettings() }
        }, lp(top = 18))
        col.addView(text(s("later"), 14f, MUTED).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(4))
            setOnClickListener { finish() }
        }, lp())

        setContentView(root)
    }

    private fun giftLine(): String {
        if (Prefs.giftsReady(this) > 0) return s("giftReady")
        val p = Prefs.giftProgress(this)
        val dots = "●".repeat(p) + "○".repeat(Prefs.GIFT_GOAL - p)
        return s("gift").format(dots, p, Prefs.GIFT_GOAL)
    }

    private fun openWallpaperSettings() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@ApplyReadyActivity, GratitudeWallpaperService::class.java)
            )
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            try { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (e2: Exception) {}
        }
        finish()
    }

    private fun text(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun lp(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top); bottomMargin = dp(bottom) }
}

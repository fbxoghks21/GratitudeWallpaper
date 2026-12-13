package com.lien.gratitudewall

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView

/** 처음 한 번만 보이는 세 장짜리 짧은 안내: 배경 고르기 → 적용 → 문장 담기 */
class OnboardingActivity : Activity() {

    companion object {
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val LINE = Color.parseColor("#E3DDD0")
    }

    private val pages = mapOf(
        "ko" to listOf(
            Triple("🖼️", "배경을 골라요", "아래 ‘배경’ 탭에서 마음에 드는 배경을 누르세요.\n길게 누르면 크게 볼 수 있어요."),
            Triple("📲", "적용해요", "‘오늘’ 탭에서 미리 보고 ‘적용하기’를 누르면\n화면을 켤 때마다 감사 문장이 바뀌어요."),
            Triple("♡", "문장을 담아요", "마음에 드는 문장은 ♡로 담고,\n‘문장’ 탭에서 나만의 감사도 써 보세요.")
        ),
        "vi" to listOf(
            Triple("🖼️", "Chọn hình nền", "Vào tab ‘Hình nền’ và chạm vào hình bạn thích.\nNhấn giữ để xem lớn."),
            Triple("📲", "Áp dụng", "Xem trước ở tab ‘Hôm nay’ rồi bấm ‘Áp dụng’.\nMỗi lần mở màn hình, câu biết ơn sẽ thay đổi."),
            Triple("♡", "Lưu câu yêu thích", "Nhấn ♡ để lưu câu bạn thích,\nvà viết lời biết ơn của bạn ở tab ‘Câu’.")
        )
    )
    private val words = mapOf(
        "ko" to listOf("다음", "시작하기", "건너뛰기"),
        "vi" to listOf("Tiếp", "Bắt đầu", "Bỏ qua")
    )

    private var lang = "ko"
    private var page = 0
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = if (Prefs.lang(this) == "vi") "vi" else "ko"
        render()
    }

    override fun onBackPressed() = finishOnboarding()

    private fun finishOnboarding() {
        Prefs.setOnboarded(this)
        finish()
    }

    private fun render() {
        val list = pages[lang] ?: return
        val (icon, title, body) = list[page]
        val w = words[lang] ?: return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            setPadding(dp(24), dp(24), dp(24), dp(28))
        }
        root.addView(text(w[2], 13f, MUTED).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            minHeight = dp(48)
            setOnClickListener { finishOnboarding() }
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        center.addView(text(icon, 56f, INK).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.WHITE, dp(40).toFloat())
        }, LinearLayout.LayoutParams(dp(120), dp(120)))
        center.addView(text(title, 22f, ACCENT, bold = true).apply { gravity = Gravity.CENTER }, lp(top = 24))
        center.addView(text(body, 16f, INK).apply { gravity = Gravity.CENTER; setLineSpacing(0f, 1.25f) }, lp(top = 12))
        root.addView(center, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        // 몇 번째 장인지 점으로
        val dots = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        list.indices.forEach { i ->
            dots.addView(android.view.View(this).apply {
                background = rounded(if (i == page) ACCENT else LINE, dp(4).toFloat())
            }, LinearLayout.LayoutParams(dp(if (i == page) 20 else 8), dp(8)).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        root.addView(dots, lp(bottom = 16))

        val last = page == list.size - 1
        root.addView(text(if (last) w[1] else w[0], 16f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            background = rounded(GOLD, dp(16).toFloat())
            setOnClickListener {
                if (last) finishOnboarding() else { page++; render() }
            }
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(54)))
        setContentView(root)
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

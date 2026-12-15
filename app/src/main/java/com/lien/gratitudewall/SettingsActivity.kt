package com.lien.gratitudewall

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** 설정: 문구 종류, 문구 모양, 아침 알림, 내 보관함(고르기·랜덤), 언어 */
class SettingsActivity : Activity() {

    companion object {
        private const val REQ_BOX = 8
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        const val PRIVACY_URL = "https://github.com/fbxoghks21/GratitudeWallpaper/blob/main/docs/privacy-policy.md"
        // 플레이 콘솔의 '개발자 이메일'과 같게 넣어요 (비어 있으면 문의하기 줄을 숨겨요)
        const val CONTACT_EMAIL = ""
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "title" to "⚙️ 설정",
            "kinds" to "문장 종류",
            "kindsSub" to "고른 종류 중에서 화면을 켤 때마다 하나씩 보여 줘요",
            "kindNeed" to "하나 이상은 골라 주세요",
            "kind_gratitude" to "🙏 감사",
            "kind_quotes" to "📜 명언",
            "kind_growth" to "💪 격려",
            "kind_comfort" to "🤗 위로",
            "box" to "내 보관함",
            "boxOpen" to "🗂 보관함 열기 (%d장)",
            "phraseOpen" to "♡ 내 문장 열기 (%d개)",
            "boxSub" to "담아 둔 배경과 문장을 모아 볼 수 있어요",
            "random" to "보관함 배경 랜덤으로 보기",
            "randomSub" to "화면을 켤 때마다 보관함 배경 중 하나로 바뀌어요 (지금 %d장)",
            "randomNeed" to "보관함에 배경을 2장 이상 담으면 켤 수 있어요 (지금 %d장)",
            "lang" to "언어",
            "look" to "문구 모양",
            "lookSub" to "잠금화면 시계나 얼굴을 가리지 않게 자리와 크기를 고르세요",
            "pos_0" to "위",
            "pos_1" to "가운데",
            "pos_2" to "아래",
            "size_0" to "작게",
            "size_1" to "보통",
            "size_2" to "크게",
            "morning" to "아침 알림 (월·수·토 아침 8시)",
            "morningSub" to "새 배경과 오늘의 문장이 왔다고 알려 줘요",
            "privacy" to "개인정보처리방침",
            "contact" to "문의하기 (메일)"
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "title" to "⚙️ Cài đặt",
            "kinds" to "Loại câu",
            "kindsSub" to "Mỗi lần mở màn hình sẽ hiện một câu trong các loại đã chọn",
            "kindNeed" to "Hãy chọn ít nhất một mục",
            "kind_gratitude" to "🙏 Biết ơn",
            "kind_quotes" to "📜 Danh ngôn",
            "kind_growth" to "💪 Động viên",
            "kind_comfort" to "🤗 An ủi",
            "box" to "Bộ sưu tập",
            "boxOpen" to "🗂 Mở bộ sưu tập (%d hình)",
            "phraseOpen" to "♡ Mở câu đã lưu (%d)",
            "boxSub" to "Xem lại các hình nền và câu bạn đã lưu",
            "random" to "Đổi ngẫu nhiên hình trong bộ sưu tập",
            "randomSub" to "Mỗi lần mở màn hình sẽ đổi sang một hình đã lưu (hiện có %d)",
            "randomNeed" to "Cần từ 2 hình trở lên để bật (hiện có %d)",
            "lang" to "Ngôn ngữ",
            "look" to "Kiểu chữ",
            "lookSub" to "Chọn vị trí và cỡ chữ để không che đồng hồ hay khuôn mặt",
            "pos_0" to "Trên",
            "pos_1" to "Giữa",
            "pos_2" to "Dưới",
            "size_0" to "Nhỏ",
            "size_1" to "Vừa",
            "size_2" to "Lớn",
            "morning" to "Nhắc buổi sáng (8 giờ sáng thứ 2, 4, 7)",
            "morningSub" to "Báo khi có hình nền và câu mới",
            "privacy" to "Chính sách quyền riêng tư",
            "contact" to "Liên hệ (email)"
        )
    )

    private var lang = "ko"
    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RemoteWalls.init(this)
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        // 보관함에서 사진을 골랐으면 첫 화면으로 돌아가 적용 창을 띄움
        if (requestCode == REQ_BOX && resultCode == RESULT_OK && data?.getBooleanExtra(MainActivity.EXTRA_APPLY, false) == true) {
            setResult(RESULT_OK, data)
            finish()
        }
    }

    private fun render() {
        lang = Prefs.lang(this)
        val root = ScrollView(this).apply { setBackgroundColor(BG) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(40))
        }
        root.addView(col)

        col.addView(text(s("back"), 14f, ACCENT).apply {
            setPadding(0, dp(4), 0, dp(12))
            setOnClickListener { finish() }
        })
        col.addView(text(s("title"), 24f, ACCENT, bold = true))

        // 문구 종류
        col.addView(text(s("kinds"), 16f, INK, bold = true), lp(top = 28))
        col.addView(text(s("kindsSub"), 12f, MUTED), lp(top = 4))
        val kinds = listOf("gratitude", "quotes", "growth", "comfort")
        kinds.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { k -> row.addView(kindChip(k), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(4), 0, dp(4), 0) }) }
            col.addView(row, lp(top = 10))
        }

        // 문구 모양: 자리(위·가운데·아래)와 크기. 작은 미리보기로 바로 확인해요
        col.addView(text(s("look"), 16f, INK, bold = true), lp(top = 32))
        col.addView(text(s("lookSub"), 12f, MUTED), lp(top = 4))
        Renderer.load(this)
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val sample = if (lang == "vi") "Cảm ơn vì hôm nay mình vẫn bình an." else "오늘도 무사히 하루를 보낼 수 있어 감사합니다."
        val look = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        look.addView(android.widget.ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 270, 585, sample))
            scaleType = android.widget.ImageView.ScaleType.FIT_XY
            background = rounded(Color.BLACK, dp(12).toFloat())
            clipToOutline = true
        }, LinearLayout.LayoutParams(dp(110), dp(238)))
        val opts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val posRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        (0..2).forEach { v -> posRow.addView(optChip(s("pos_$v"), Prefs.phrasePos(this) == v) { Prefs.setPhrasePos(this, v); render() }) }
        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        (0..2).forEach { v -> sizeRow.addView(optChip(s("size_$v"), Prefs.phraseSize(this) == v) { Prefs.setPhraseSize(this, v); render() }) }
        opts.addView(posRow)
        opts.addView(sizeRow, lp(top = 12))
        look.addView(opts, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = dp(14) })
        col.addView(look, lp(top = 12))

        // 아침 알림 (켠 사람만)
        col.addView(Switch(this).apply {
            text = s("morning")
            textSize = 15f
            setTextColor(INK)
            isChecked = Morning.isOn(this@SettingsActivity)
            setOnCheckedChangeListener { _, on ->
                Morning.setOn(this@SettingsActivity, on)
                if (on && android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9)
            }
        }, lp(top = 24))
        col.addView(text(s("morningSub"), 12f, MUTED), lp(top = 2))

        col.addView(button(s("phraseOpen").format(Prefs.savedPhraseTexts(this, lang).size)) {
            startActivity(Intent(this, PhraseBoxActivity::class.java))
        }, lp(top = 14))

        // 내 보관함
        val saved = Prefs.saved(this).filter { id -> Backgrounds.all.any { it.id == id } }
        col.addView(text(s("box"), 16f, INK, bold = true), lp(top = 32))
        col.addView(button(s("boxOpen").format(saved.size)) {
            startActivityForResult(Intent(this, CollectionActivity::class.java), REQ_BOX)
        }, lp(top = 10))
        col.addView(text(s("boxSub"), 12f, MUTED), lp(top = 4))
        val canRandom = saved.size >= 2
        col.addView(Switch(this).apply {
            text = s("random")
            textSize = 15f
            setTextColor(INK)
            isEnabled = canRandom
            isChecked = canRandom && Prefs.randomMode(this@SettingsActivity)
            setOnCheckedChangeListener { _, on -> Prefs.setRandomMode(this@SettingsActivity, on) }
        }, lp(top = 16))
        col.addView(text((if (canRandom) s("randomSub") else s("randomNeed")).format(saved.size), 12f, MUTED), lp(top = 2))

        // 언어
        col.addView(text(s("lang"), 16f, INK, bold = true), lp(top = 32))
        val langs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        langs.addView(langChip("한국어", "ko"))
        langs.addView(langChip("Tiếng Việt", "vi"))
        col.addView(langs, lp(top = 10))

        // 개인정보처리방침 · 문의하기 (구글 플레이 심사에 필요해요)
        col.addView(text(s("privacy") + " ›", 14f, ACCENT).apply {
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { openUrl(PRIVACY_URL) }
        }, lp(top = 28))
        if (CONTACT_EMAIL.isNotBlank()) col.addView(text(s("contact") + " ›", 14f, ACCENT).apply {
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:$CONTACT_EMAIL"))
                        .putExtra(Intent.EXTRA_SUBJECT, "감사 배경화면 문의 / Liên hệ"))
                } catch (e: Exception) { Toast.makeText(this@SettingsActivity, CONTACT_EMAIL, Toast.LENGTH_LONG).show() }
            }
        }, lp())

        // 앱 버전 (업데이트가 됐는지 확인용)
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (e: Exception) { "?" }
        col.addView(text("버전 $ver · Phiên bản $ver", 12f, MUTED).apply { gravity = android.view.Gravity.CENTER }, lp(top = 40, bottom = 20))

        setContentView(root)
    }

    private fun kindChip(kind: String) = TextView(this).apply {
        val on = Prefs.kinds(this@SettingsActivity).contains(kind)
        text = s("kind_" + kind)
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(14), dp(8), dp(14))
        setTextColor(if (on) Color.WHITE else INK)
        background = GradientDrawable().apply {
            setColor(if (on) ACCENT else Color.WHITE)
            cornerRadius = dp(14).toFloat()
            if (!on) setStroke(dp(1), Color.parseColor("#D9D4C8"))
        }
        setOnClickListener {
            val cur = Prefs.kinds(this@SettingsActivity)
            val next = if (cur.contains(kind)) cur - kind else cur + kind
            if (next.isEmpty()) {
                Toast.makeText(this@SettingsActivity, s("kindNeed"), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Prefs.setKinds(this@SettingsActivity, next)
            render()
        }
    }

    /** 문구 모양에서 쓰는 작은 선택 버튼 */
    private fun optChip(t: String, on: Boolean, onClick: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minWidth = dp(56)
        minHeight = dp(44)
        setPadding(dp(10), dp(8), dp(10), dp(8))
        setTextColor(if (on) Color.WHITE else INK)
        background = GradientDrawable().apply {
            setColor(if (on) ACCENT else Color.WHITE)
            cornerRadius = dp(12).toFloat()
            if (!on) setStroke(dp(1), Color.parseColor("#D9D4C8"))
        }
        layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(6) }
        setOnClickListener { onClick() }
    }

    private fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))) } catch (e: Exception) {}
    }

    private fun langChip(t: String, code: String) = TextView(this).apply {
        val on = code == lang
        text = t
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(16), dp(10), dp(16), dp(10))
        setTextColor(if (on) Color.WHITE else MUTED)
        background = rounded(if (on) ACCENT else Color.TRANSPARENT, dp(20).toFloat())
        setOnClickListener {
            Prefs.setLang(this@SettingsActivity, code)
            render()
        }
    }

    private fun button(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.WHITE)
        background = rounded(ACCENT, dp(14).toFloat())
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { onClick() }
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

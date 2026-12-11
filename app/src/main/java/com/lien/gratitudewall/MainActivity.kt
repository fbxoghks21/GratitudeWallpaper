package com.lien.gratitudewall

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class MainActivity : Activity() {

    companion object {
        // 구글 공식 '테스트용' 보상형 광고 ID. 출시 전에 내 애드몹 광고 단위 ID로 바꾸세요.
        private const val REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917"

        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "title" to "감사 배경화면",
            "tag" to "화면을 켤 때마다, 감사 한 줄",
            "tapPreview" to "미리보기를 누르면 문구가 바뀌어요",
            "pick" to "① 배경 고르기",
            "mine" to "② 나만의 감사 추가",
            "hint" to "예) 아이가 웃으며 깨어나서 감사합니다",
            "add" to "추가",
            "delHint" to "길게 누르면 삭제돼요",
            "deleted" to "삭제했어요",
            "apply" to "③ 적용하기",
            "live" to "▶ 광고 보고 라이브 배경화면 적용",
            "liveSub" to "화면을 켤 때마다 감사 문구가 바뀌어요",
            "photo" to "▶ 광고 보고 사진으로 저장",
            "liveGuide" to "‘배경화면 설정’을 누르고 잠금화면 / 홈 화면을 고르세요",
            "saved" to "사진첩(Pictures/GratitudeWallpaper)에 저장했어요",
            "saveFail" to "저장하지 못했어요",
            "adFail" to "광고를 불러오지 못해 바로 진행해요 (테스트 버전)",
            "note" to "※ 테스트 버전: 구글 테스트 광고가 나와요.",
            "share" to "공감 게시판에도 올리기",
            "shared" to "공감 게시판에 올렸어요",
            "shareFail" to "공감 게시판에 올리지 못했어요 (인터넷 확인)",
            "board" to "💬 공감 게시판",
            "boardSub" to "매주 공감 1~3위 감사글이 모두의 배경화면 문구로 올라가요",
            "p_empty" to "내용을 입력해 주세요",
            "p_long" to "80자까지 쓸 수 있어요",
            "p_bad" to "다른 사람이 불편할 수 있는 표현이 있어요",
            "p_private" to "전화번호·링크 같은 개인정보는 올릴 수 없어요"
        ),
        "vi" to mapOf(
            "title" to "Hình nền Biết ơn",
            "tag" to "Mỗi lần mở màn hình, một lời biết ơn",
            "tapPreview" to "Chạm vào hình xem trước để đổi câu",
            "pick" to "① Chọn hình nền",
            "mine" to "② Thêm lời biết ơn của bạn",
            "hint" to "VD: Cảm ơn vì con thức dậy với nụ cười",
            "add" to "Thêm",
            "delHint" to "Nhấn giữ để xóa",
            "deleted" to "Đã xóa",
            "apply" to "③ Áp dụng",
            "live" to "▶ Xem quảng cáo & đặt hình nền động",
            "liveSub" to "Mỗi lần mở màn hình, câu biết ơn sẽ thay đổi",
            "photo" to "▶ Xem quảng cáo & lưu thành ảnh",
            "liveGuide" to "Bấm ‘Đặt hình nền’ rồi chọn màn hình khóa / màn hình chính",
            "saved" to "Đã lưu vào Ảnh (Pictures/GratitudeWallpaper)",
            "saveFail" to "Không lưu được",
            "adFail" to "Không tải được quảng cáo, tiếp tục luôn (bản thử)",
            "note" to "※ Bản thử: hiển thị quảng cáo thử nghiệm của Google.",
            "share" to "Đăng lên bảng đồng cảm",
            "shared" to "Đã đăng lên bảng đồng cảm",
            "shareFail" to "Không đăng được (kiểm tra Internet)",
            "board" to "💬 Bảng đồng cảm",
            "boardSub" to "Mỗi tuần, 3 lời biết ơn nhiều tim nhất sẽ lên hình nền của mọi người",
            "p_empty" to "Vui lòng nhập nội dung",
            "p_long" to "Tối đa 80 ký tự",
            "p_bad" to "Có từ ngữ có thể làm người khác khó chịu",
            "p_private" to "Không được đăng số điện thoại, đường link"
        )
    )

    private var lang = "ko"
    private var phrase = ""
    private var rewardedAd: RewardedAd? = null
    private var adLoading = false

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        loadAd()
        Community.init(this)
        Community.refreshWinners(this)
        lang = Prefs.lang(this)
        phrase = Phrases.random(this)
        build()
    }

    // ---------------- 화면 ----------------

    private fun build() {
        val root = ScrollView(this).apply { setBackgroundColor(BG) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(40))
        }
        root.addView(col)

        // 제목 + 언어
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(label(s("title"), 24f, ACCENT, bold = true))
        titleBox.addView(label(s("tag"), 13f, MUTED))
        header.addView(titleBox, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(langButton("한국어", "ko"))
        header.addView(langButton("Việt", "vi"))
        col.addView(header)

        // 미리보기
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val preview = ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 540, 1170, phrase))
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.BLACK, dp(28).toFloat())
            setPadding(dp(6), dp(6), dp(6), dp(6))
            clipToOutline = true
            setOnClickListener {
                phrase = Phrases.random(this@MainActivity, phrase)
                setImageBitmap(Renderer.bitmap(bg, 540, 1170, phrase))
            }
        }
        col.addView(preview, LinearLayout.LayoutParams(dp(220), dp(476)).apply {
            gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(20)
        })
        col.addView(label(s("tapPreview"), 12f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 8))

        // ① 배경 고르기
        col.addView(section(s("pick")))
        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        Backgrounds.all.forEach { b -> strip.addView(thumb(b, b.id == bg.id)) }
        col.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(strip) })

        // ② 나만의 감사
        col.addView(section(s("mine")))
        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val input = EditText(this).apply { hint = s("hint"); textSize = 14f; setSingleLine(true) }
        addRow.addView(input, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        val share = CheckBox(this).apply { text = s("share"); textSize = 13f; setTextColor(MUTED) }
        addRow.addView(button(s("add"), ACCENT) {
            val v = input.text.toString().trim()
            if (v.isNotEmpty()) {
                if (share.isChecked) {
                    val p = Community.problem(v)
                    if (p != null) {
                        toast(s("p_$p"))
                        return@button
                    }
                    Community.add(this, lang, v) { ok -> toast(s(if (ok) "shared" else "shareFail")) }
                }
                Prefs.setCustom(this, listOf(v) + Prefs.custom(this))
                phrase = v
                build()
            }
        })
        col.addView(addRow)
        col.addView(share)
        val mine = Prefs.custom(this)
        if (mine.isNotEmpty()) {
            col.addView(label(s("delHint"), 12f, MUTED), full(top = 6))
            mine.forEach { p ->
                col.addView(label("🙏 $p", 15f, ACCENT).apply {
                    setPadding(0, dp(8), 0, dp(8))
                    setOnLongClickListener {
                        Prefs.setCustom(this@MainActivity, Prefs.custom(this@MainActivity) - p)
                        toast(s("deleted"))
                        build()
                        true
                    }
                })
            }
        }

        // 공감 게시판
        col.addView(button(s("board"), INK) {
            startActivity(Intent(this, BoardActivity::class.java))
        }, full(top = 16))
        col.addView(label(s("boardSub"), 12f, MUTED), full(top = 4))

        // ③ 적용
        col.addView(section(s("apply")))
        col.addView(button(s("live"), GOLD) { withRewardedAd { applyLiveWallpaper() } }, full())
        col.addView(label(s("liveSub"), 12f, MUTED), full(top = 4))
        col.addView(button(s("photo"), ACCENT) { withRewardedAd { savePhoto() } }, full(top = 14))
        col.addView(label(s("note"), 12f, MUTED), full(top = 16))

        setContentView(root)
    }

    private fun label(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun section(t: String) = label(t, 16f, INK, bold = true).apply {
        layoutParams = full(top = 28, bottom = 10)
    }

    private fun full(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top); bottomMargin = dp(bottom) }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun button(t: String, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.WHITE)
        background = rounded(color, dp(14).toFloat())
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { onClick() }
    }

    private fun langButton(t: String, code: String) = TextView(this).apply {
        text = t
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(6), dp(12), dp(6))
        val on = code == lang
        setTextColor(if (on) Color.WHITE else MUTED)
        background = rounded(if (on) ACCENT else Color.TRANSPARENT, dp(20).toFloat())
        setOnClickListener {
            lang = code
            Prefs.setLang(this@MainActivity, code)
            phrase = Phrases.random(this@MainActivity)
            build()
        }
    }

    private fun thumb(b: Bg, selected: Boolean): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        val img = ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(b, 180, 390, null))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(if (selected) ACCENT else Color.TRANSPARENT, dp(14).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            setOnClickListener {
                Prefs.setBgId(this@MainActivity, b.id)
                build()
            }
        }
        box.addView(img, LinearLayout.LayoutParams(dp(92), dp(199)))
        box.addView(label(b.name(lang), 12f, if (selected) ACCENT else MUTED).apply { gravity = Gravity.CENTER })
        return box
    }

    // ---------------- 광고 ----------------

    private fun loadAd() {
        if (adLoading || rewardedAd != null) return
        adLoading = true
        RewardedAd.load(this, REWARDED_AD_UNIT, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewardedAd = ad
                adLoading = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewardedAd = null
                adLoading = false
            }
        })
    }

    /** 광고를 끝까지 보면 reward()를 실행해요. */
    private fun withRewardedAd(reward: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            // 테스트 버전: 광고가 없으면 그냥 진행. 출시 버전에서는 "잠시 후 다시 시도"로 바꾸세요.
            toast(s("adFail"))
            reward()
            loadAd()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadAd()
                if (earned) reward()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                loadAd()
                reward()
            }
        }
        ad.show(this) { earned = true }
    }

    // ---------------- 적용 ----------------

    private fun applyLiveWallpaper() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@MainActivity, GratitudeWallpaperService::class.java)
            )
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
        toast(s("liveGuide"))
    }

    private fun savePhoto() {
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val bmp = Renderer.bitmap(bg, 1080, 2340, phrase)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "gratitude_${bg.id}_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GratitudeWallpaper")
        }
        try {
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("no uri")
            contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            toast(s("saved"))
        } catch (e: Exception) {
            toast(s("saveFail"))
        }
    }
}
package com.lien.gratitudewall

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

class MainActivity : Activity() {

    companion object {
        // 구글 공식 '테스트용' 보상형 광고 ID. 출시 전에 내 애드몹 광고 단위 ID로 바꾸세요.
        private const val REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917"

        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "title" to "감사 배경화면",
            "tag" to "화면을 켤 때마다, 감사 한 줄",
            "tapPreview" to "미리보기를 누르면 문구가 바뀌어요",
            "pick" to "① 배경 고르기",
            "mine" to "② 나만의 감사 추가",
            "hint" to "예) 아이가 웃으며 깨어나서 감사합니다",
            "add" to "추가",
            "delHint" to "길게 누르면 삭제돼요",
            "deleted" to "삭제했어요",
            "apply" to "③ 적용하기",
            "live" to "▶ 광고 보고 라이브 배경화면 적용",
            "liveSub" to "화면을 켤 때마다 감사 문구가 바뀌어요",
            "photo" to "▶ 광고 보고 사진으로 저장",
            "liveGuide" to "‘배경화면 설정’을 누르고 잠금화면 / 홈 화면을 고르세요",
            "saved" to "사진첩(Pictures/GratitudeWallpaper)에 저장했어요",
            "saveFail" to "저장하지 못했어요",
            "adFail" to "광고를 불러오지 못해 바로 진행해요 (테스트 버전)",
            "note" to "※ 테스트 버전: 구글 테스트 광고가 나와요."
        ),
        "vi" to mapOf(
            "title" to "Hình nền Biết ơn",
            "tag" to "Mỗi lần mở màn hình, một lời biết ơn",
            "tapPreview" to "Chạm vào hình xem trước để đổi câu",
            "pick" to "① Chọn hình nền",
            "mine" to "② Thêm lời biết ơn của bạn",
            "hint" to "VD: Cảm ơn vì con thức dậy với nụ cười",
            "add" to "Thêm",
            "delHint" to "Nhấn giữ để xóa",
            "deleted" to "Đã xóa",
            "apply" to "③ Áp dụng",
            "live" to "▶ Xem quảng cáo & đặt hình nền động",
            "liveSub" to "Mỗi lần mở màn hình, câu biết ơn sẽ thay đổi",
            "photo" to "▶ Xem quảng cáo & lưu thành ảnh",
            "liveGuide" to "Bấm ‘Đặt hình nền’ rồi chọn màn hình khóa / màn hình chính",
            "saved" to "Đã lưu vào Ảnh (Pictures/GratitudeWallpaper)",
            "saveFail" to "Không lưu được",
            "adFail" to "Không tải được quảng cáo, tiếp tục luôn (bản thử)",
            "note" to "※ Bản thử: hiển thị quảng cáo thử nghiệm của Google."
        )
    )

    private var lang = "ko"
    private var phrase = ""
    private var rewardedAd: RewardedAd? = null
    private var adLoading = false

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        loadAd()
        lang = Prefs.lang(this)
        phrase = Phrases.random(this)
        build()
    }

    // ---------------- 화면 ----------------

    private fun build() {
        val root = ScrollView(this).apply { setBackgroundColor(BG) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(40))
        }
        root.addView(col)

        // 제목 + 언어
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(label(s("title"), 24f, ACCENT, bold = true))
        titleBox.addView(label(s("tag"), 13f, MUTED))
        header.addView(titleBox, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(langButton("한국어", "ko"))
        header.addView(langButton("Việt", "vi"))
        col.addView(header)

        // 미리보기
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val preview = ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 540, 1170, phrase))
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.BLACK, dp(28).toFloat())
            setPadding(dp(6), dp(6), dp(6), dp(6))
            clipToOutline = true
            setOnClickListener {
                phrase = Phrases.random(this@MainActivity, phrase)
                setImageBitmap(Renderer.bitmap(bg, 540, 1170, phrase))
            }
        }
        col.addView(preview, LinearLayout.LayoutParams(dp(220), dp(476)).apply {
            gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(20)
        })
        col.addView(label(s("tapPreview"), 12f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 8))

        // ① 배경 고르기
        col.addView(section(s("pick")))
        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        Backgrounds.all.forEach { b -> strip.addView(thumb(b, b.id == bg.id)) }
        col.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(strip) })

        // ② 나만의 감사
        col.addView(section(s("mine")))
        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val input = EditText(this).apply { hint = s("hint"); textSize = 14f; setSingleLine(true) }
        addRow.addView(input, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addRow.addView(button(s("add"), ACCENT) {
            val v = input.text.toString().trim()
            if (v.isNotEmpty()) {
                Prefs.setCustom(this, listOf(v) + Prefs.custom(this))
                phrase = v
                build()
            }
        })
        col.addView(addRow)
        val mine = Prefs.custom(this)
        if (mine.isNotEmpty()) {
            col.addView(label(s("delHint"), 12f, MUTED), full(top = 6))
            mine.forEach { p ->
                col.addView(label("🙏 $p", 15f, ACCENT).apply {
                    setPadding(0, dp(8), 0, dp(8))
                    setOnLongClickListener {
                        Prefs.setCustom(this@MainActivity, Prefs.custom(this@MainActivity) - p)
                        toast(s("deleted"))
                        build()
                        true
                    }
                })
            }
        }

        // ③ 적용
        col.addView(section(s("apply")))
        col.addView(button(s("live"), GOLD) { withRewardedAd { applyLiveWallpaper() } }, full())
        col.addView(label(s("liveSub"), 12f, MUTED), full(top = 4))
        col.addView(button(s("photo"), ACCENT) { withRewardedAd { savePhoto() } }, full(top = 14))
        col.addView(label(s("note"), 12f, MUTED), full(top = 16))

        setContentView(root)
    }

    private fun label(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun section(t: String) = label(t, 16f, INK, bold = true).apply {
        layoutParams = full(top = 28, bottom = 10)
    }

    private fun full(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(top); bottomMargin = dp(bottom) }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun button(t: String, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.WHITE)
        background = rounded(color, dp(14).toFloat())
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { onClick() }
    }

    private fun langButton(t: String, code: String) = TextView(this).apply {
        text = t
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(6), dp(12), dp(6))
        val on = code == lang
        setTextColor(if (on) Color.WHITE else MUTED)
        background = rounded(if (on) ACCENT else Color.TRANSPARENT, dp(20).toFloat())
        setOnClickListener {
            lang = code
            Prefs.setLang(this@MainActivity, code)
            phrase = Phrases.random(this@MainActivity)
            build()
        }
    }

    private fun thumb(b: Bg, selected: Boolean): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        val img = ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(b, 180, 390, null))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(if (selected) ACCENT else Color.TRANSPARENT, dp(14).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            setOnClickListener {
                Prefs.setBgId(this@MainActivity, b.id)
                build()
            }
        }
        box.addView(img, LinearLayout.LayoutParams(dp(92), dp(199)))
        box.addView(label(b.name(lang), 12f, if (selected) ACCENT else MUTED).apply { gravity = Gravity.CENTER })
        return box
    }

    // ---------------- 광고 ----------------

    private fun loadAd() {
        if (adLoading || rewardedAd != null) return
        adLoading = true
        RewardedAd.load(this, REWARDED_AD_UNIT, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewardedAd = ad
                adLoading = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewardedAd = null
                adLoading = false
            }
        })
    }

    /** 광고를 끝까지 보면 reward()를 실행해요. */
    private fun withRewardedAd(reward: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            // 테스트 버전: 광고가 없으면 그냥 진행. 출시 버전에서는 "잠시 후 다시 시도"로 바꾸세요.
            toast(s("adFail"))
            reward()
            loadAd()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadAd()
                if (earned) reward()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                loadAd()
                reward()
            }
        }
        ad.show(this) { earned = true }
    }

    // ---------------- 적용 ----------------

    private fun applyLiveWallpaper() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@MainActivity, GratitudeWallpaperService::class.java)
            )
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
        toast(s("liveGuide"))
    }

    private fun savePhoto() {
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val bmp = Renderer.bitmap(bg, 1080, 2340, phrase)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "gratitude_${bg.id}_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GratitudeWallpaper")
        }
        try {
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("no uri")
            contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            toast(s("saved"))
        } catch (e: Exception) {
            toast(s("saveFail"))
        }
    }
}

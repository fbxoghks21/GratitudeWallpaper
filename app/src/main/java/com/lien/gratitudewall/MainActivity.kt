package com.lien.gratitudewall

import android.app.Activity
import android.app.AlertDialog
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
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.text.TextWatcher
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
import android.widget.Switch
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
        const val REQ_PICK = 7
        const val EXTRA_APPLY = "apply"
        /** 내 문장 › 이 문장으로 미리보기: 이 문장으로 적용 창을 열어요 */
        const val EXTRA_PREVIEW_PHRASE = "preview_phrase"
        // 구글 공식 '테스트용' 보상형 광고 ID. 출시 전에 내 애드몹 광고 단위 ID로 바꾸세요.
        private const val REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917"

        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val LINE = Color.parseColor("#E3DDD0")
        private val HEART = Color.parseColor("#D9534F")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "title" to "감사 배경화면",
            "tag" to "화면을 켤 때마다, 감사 한 줄",
            "tapPreview" to "미리보기를 누르면 문장이 바뀌어요",
            "pick" to "① 배경 고르기",
            "mine" to "② 나만의 감사 추가",
            "hint" to "예) 아이가 웃으며 깨어나서 감사합니다",
            "add" to "추가",
            "delHint" to "길게 누르면 삭제돼요",
            "deleted" to "삭제했어요",
            "apply" to "③ 적용하기",
            "live" to "▶ 광고 보고 배경화면 적용하기",
            "applyThis" to "📲 이 배경 적용하기",
            "close" to "닫기",
            "liveSub" to "화면을 켤 때마다 감사 문장이 바뀌어요",
            "photo" to "▶ 광고 보고 사진으로 저장",
            "liveGuide" to "‘배경화면 설정’을 누르고 잠금화면 / 홈 화면을 고르세요",
            "saved" to "사진첩(Pictures/GratitudeWallpaper)에 저장했어요",
            "saveFail" to "저장하지 못했어요",
            "adFail" to "광고를 불러오지 못해 바로 진행해요 (테스트 버전)",
            "adFailLive" to "광고를 불러오지 못해 이번에는 바로 진행해요",
            "note" to "※ 테스트 버전: 구글 테스트 광고가 나와요.",
            "share" to "공감 게시판에도 올리기",
            "shared" to "공감 게시판에 올렸어요. 다른 분들이 공감을 눌러 줄 거예요",
            "shareBtn" to "📤 공유",
            "sharedMark" to "✓ 공유됨",
            "shareFail" to "공감 게시판에 올리지 못했어요 (인터넷 확인)",
            "board" to "💬 공감 게시판",
            "boardSub" to "매주 공감을 가장 많이 받은 감사글 1~3위가 공감글로 뽑혀 모두의 배경화면에 올라가요",
            "p_empty" to "내용을 입력해 주세요",
            "p_long" to "80자까지 쓸 수 있어요",
            "p_bad" to "다른 사람이 불편할 수 있는 표현이 있어요",
            "p_private" to "전화번호·링크 같은 개인정보는 올릴 수 없어요",
            "collect" to "▶ 광고 보고 이 배경 보관함에 담기",
            "collected" to "보관함에 담았어요 ✓",
            "inBox" to "✓ 내 보관함에 있는 배경이에요",
            "random" to "보관함 배경 랜덤으로 보기",
            "randomSub" to "화면을 켤 때마다 보관함 배경 중 하나로 바뀌어요 (지금 %d장)",
            "randomNeed" to "보관함에 배경을 2장 이상 담으면 켤 수 있어요 (지금 %d장)",
            "box" to "🗂 내 보관함 열기 (%d/%d)",
            "full" to "보관함이 가득 찼어요 (%d장). 하나를 지우고 담아 주세요",
            "cat_all" to "전체",
            "cat_best" to "⭐ BEST",
            "cat_animal" to "🐾 동물",
            "cat_photo" to "📷 사진",
            "cat_art" to "🎨 그림",
            "cat_najeon" to "🐚 자개",
            "cat_anime" to "✨ 애니",
            "cat_live" to "🌊 라이브",
            "cat_simple" to "🌿 심플",
            "soon" to "이 카테고리는 곧 새 배경이 올라와요",
            "nowBg" to "지금 배경: %s · 카테고리를 눌러 골라 보세요",
            "tileCount" to "%d장",
            "tileSoon" to "곧 공개",
            "mode_gratitude" to "🙏 감사",
            "mode_quotes" to "📜 명언",
            "mode_mix" to "🔀 섞어서",
            "kind_gratitude" to "🙏 감사",
            "kind_comfort" to "🤗 위로",
            "kind_quotes" to "📜 명언",
            "kind_growth" to "💪 격려",
            "kindNeed" to "하나 이상은 골라 주세요",
            "joinSoon" to "가입은 곧 준비돼요. 지금은 이 폰에 저장돼요",
            "newC" to "  🔔 새 댓글 %d",
            "myPhrases" to "♡ 내 문장 (%d)",
            "myPhrasesSub" to "마음에 드는 문장을 담아 두고 따로 볼 수 있어요",
            "justShown" to "방금 화면에 나온 문장",
            "myPhrasesRow" to "♡ 내 문장 %d개",
            "open" to "열기 ›",
            "phraseAdded" to "♥ 내 문장에 담았어요",
            "phraseRemoved" to "담기를 취소했어요",
            "donBand" to "🌊 이 앱은 매달 수익의 일부를 기부해요",
            "donBandSoon" to "🌊 이 앱은 수익의 일부를 기부하려고 준비하고 있어요",
            "donWho" to "이번 달 기부처: %s · 자세히 ›",
            "donSoon" to "기부처는 곧 정해져요 · 자세히 ›",
            "giftReady" to "🎁 배경 선물이 도착했어요 (%d)",
            "giftPick" to "고르기 ›",
            "giftTitle" to "선물로 받을 배경을 골라 주세요",
            "giftSub" to "아직 보관함에 없는 배경만 보여요",
            "giftDone" to "선물로 보관함에 담았어요 ✓",
            "giftNone" to "담을 수 있는 배경이 없어요. 새 배경이 올라오면 골라 주세요",
            "giftProgress" to "🎁 배경 선물까지 %s %d/%d",
            "adNote" to "광고를 끝까지 보면 이 배경이 적용돼요",
            "counter" to "%d/%d",
            "del" to "삭제",
            "descJoin" to "가입",
            "descSettings" to "설정"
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
            "live" to "▶ Xem quảng cáo & áp dụng hình nền",
            "applyThis" to "📲 Áp dụng hình nền này",
            "close" to "Đóng",
            "liveSub" to "Mỗi lần mở màn hình, câu biết ơn sẽ thay đổi",
            "photo" to "▶ Xem quảng cáo & lưu thành ảnh",
            "liveGuide" to "Bấm ‘Đặt hình nền’ rồi chọn màn hình khóa / màn hình chính",
            "saved" to "Đã lưu vào Ảnh (Pictures/GratitudeWallpaper)",
            "saveFail" to "Không lưu được",
            "adFail" to "Không tải được quảng cáo, tiếp tục luôn (bản thử)",
            "adFailLive" to "Không tải được quảng cáo, lần này tiếp tục luôn",
            "note" to "※ Bản thử: hiển thị quảng cáo thử nghiệm của Google.",
            "share" to "Đăng lên bảng đồng cảm",
            "shared" to "Đã đăng lên bảng đồng cảm. Mọi người có thể bày tỏ đồng cảm",
            "shareBtn" to "📤 Chia sẻ",
            "sharedMark" to "✓ Đã chia sẻ",
            "shareFail" to "Không đăng được (kiểm tra Internet)",
            "board" to "💬 Bảng đồng cảm",
            "boardSub" to "Mỗi tuần, 3 lời biết ơn nhiều tim nhất sẽ lên hình nền của mọi người",
            "p_empty" to "Vui lòng nhập nội dung",
            "p_long" to "Tối đa 80 ký tự",
            "p_bad" to "Có từ ngữ có thể làm người khác khó chịu",
            "p_private" to "Không được đăng số điện thoại, đường link",
            "collect" to "▶ Xem quảng cáo & lưu hình nền này",
            "collected" to "Đã lưu vào bộ sưu tập ✓",
            "inBox" to "✓ Hình nền này có trong bộ sưu tập",
            "random" to "Đổi ngẫu nhiên hình trong bộ sưu tập",
            "randomSub" to "Mỗi lần mở màn hình sẽ đổi sang một hình đã lưu (hiện có %d)",
            "randomNeed" to "Lưu từ 2 hình trở lên để bật (hiện có %d)",
            "box" to "🗂 Mở bộ sưu tập (%d/%d)",
            "full" to "Bộ sưu tập đã đầy (%d hình). Hãy xóa bớt một hình rồi lưu.",
            "cat_all" to "Tất cả",
            "cat_best" to "⭐ BEST",
            "cat_animal" to "🐾 Động vật",
            "cat_photo" to "📷 Ảnh",
            "cat_art" to "🎨 Tranh",
            "cat_najeon" to "🐚 Khảm xà cừ",
            "cat_anime" to "✨ Hoạt hình",
            "cat_live" to "🌊 Động",
            "cat_simple" to "🌿 Đơn giản",
            "soon" to "Sắp có hình nền mới trong mục này",
            "nowBg" to "Đang chọn: %s · Chạm vào mục để chọn hình",
            "tileCount" to "%d hình",
            "tileSoon" to "Sắp có",
            "mode_gratitude" to "🙏 Lời biết ơn",
            "mode_quotes" to "📜 Danh ngôn",
            "mode_mix" to "🔀 Kết hợp",
            "kind_gratitude" to "🙏 Biết ơn",
            "kind_comfort" to "🤗 An ủi",
            "kind_quotes" to "📜 Danh ngôn",
            "kind_growth" to "💪 Động viên",
            "kindNeed" to "Hãy chọn ít nhất một mục",
            "joinSoon" to "Đăng ký sắp có. Hiện dữ liệu được lưu trên máy này",
            "newC" to "  🔔 %d bình luận mới",
            "myPhrases" to "♡ Câu đã lưu (%d)",
            "myPhrasesSub" to "Lưu những câu bạn thích và xem lại riêng",
            "justShown" to "Câu vừa hiện trên màn hình",
            "myPhrasesRow" to "♡ Câu đã lưu: %d",
            "open" to "Mở ›",
            "phraseAdded" to "♥ Đã lưu vào câu của tôi",
            "phraseRemoved" to "Đã bỏ lưu",
            "donBand" to "🌊 Ứng dụng này quyên góp một phần doanh thu mỗi tháng",
            "donBandSoon" to "🌊 Ứng dụng đang chuẩn bị quyên góp một phần doanh thu",
            "donWho" to "Nơi nhận tháng này: %s · Xem thêm ›",
            "donSoon" to "Nơi nhận sẽ sớm được chọn · Xem thêm ›",
            "giftReady" to "🎁 Bạn có quà hình nền (%d)",
            "giftPick" to "Chọn ›",
            "giftTitle" to "Chọn hình nền làm quà",
            "giftSub" to "Chỉ hiện những hình chưa có trong bộ sưu tập",
            "giftDone" to "Đã thêm quà vào bộ sưu tập ✓",
            "giftNone" to "Không còn hình để chọn. Hãy chọn khi có hình mới",
            "giftProgress" to "🎁 Quà hình nền %s %d/%d",
            "adNote" to "Xem hết quảng cáo để áp dụng hình nền này",
            "counter" to "%d/%d",
            "del" to "Xóa",
            "descJoin" to "Đăng ký",
            "descSettings" to "Cài đặt"
        )
    )

    private var lang = "ko"
    private var phrase = ""
    private var rewardedAd: RewardedAd? = null
    private var adLoading = false
    private var cat = "all"
    private var newComments = 0
    private var pendingApply = false
    private var pendingPreview: String? = null   // 내 문장에서 고른 문장 (적용 창을 이 문장으로)
    private val cats = listOf("best", "photo", "art", "najeon", "anime", "animal", "simple")

    private val isTestAds = REWARDED_AD_UNIT.startsWith("ca-app-pub-3940256099942544/")

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        loadAd()
        Community.init(this)
        Community.refreshWinners(this)
        RemoteWalls.init(this)
        RemoteWalls.sync(this) { build() }
        lang = Prefs.lang(this)
        phrase = Phrases.random(this)
        takePreview(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        takePreview(intent)
    }

    private fun takePreview(i: Intent?) {
        val t = i?.getStringExtra(EXTRA_PREVIEW_PHRASE)?.takeIf { it.isNotBlank() } ?: return
        i.removeExtra(EXTRA_PREVIEW_PHRASE)
        pendingPreview = t
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && data?.getBooleanExtra(EXTRA_APPLY, false) == true) pendingApply = true
    }

    override fun onResume() {
        super.onResume()
        lang = Prefs.lang(this)                       // 설정에서 언어·문구 종류를 바꿨을 수 있어요
        val preview = pendingPreview
        pendingPreview = null
        phrase = preview ?: Phrases.random(this, phrase)
        build()   // 보관함·게시판에서 돌아왔을 때 새로 그리기
        if (preview != null) {
            pendingApply = false
            showApplyDialog(preview)
        } else if (pendingApply) {
            pendingApply = false
            showApplyDialog()
        }
        Community.countNewComments(this) { n ->
            if (n != newComments) {
                newComments = n
                build()
            }
        }
    }

    // ---------------- 화면 ----------------

    private fun build() {
        val root = ScrollView(this).apply { setBackgroundColor(BG) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(40))
        }
        root.addView(col)

        // 제목 + 가입·설정 (문구 종류, 보관함, 언어는 설정 안으로)
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(label(s("title"), 24f, ACCENT, bold = true))
        titleBox.addView(label(s("tag"), 13f, MUTED))
        header.addView(titleBox, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        header.addView(iconButton("👤", s("descJoin")) { toast(s("joinSoon")) })
        header.addView(iconButton("⚙️", s("descSettings")) { startActivityForResult(Intent(this, SettingsActivity::class.java), REQ_PICK) })
        col.addView(header)

        // 기부 띠: 앱 단위로만 말해요 (광고를 보면 기부된다는 말은 쓰지 않아요)
        col.addView(donationBand(), full(top = 16))

        // 배경 선물이 도착했으면 바로 고를 수 있게
        val gifts = Prefs.giftsReady(this)
        if (gifts > 0) col.addView(giftRow(gifts), full(top = 10))

        // 큰 미리보기는 없앰: 배경은 사진을 눌렀을 때 뜨는 창에서 크게 봐요
        val bg = Backgrounds.byId(Prefs.bgId(this))


        // ① 배경 고르기
        col.addView(section(s("pick")))
        col.addView(label(s("nowBg").format(bg.name(lang)), 13f, MUTED), full(bottom = 4))
        cats.chunked(3).forEach { rowKeys ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowKeys.forEach { key -> row.addView(catTile(key, bg), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)) }
            repeat(3 - rowKeys.size) { row.addView(View(this), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)) }
            col.addView(row, full(top = 8))
        }

        // ② 나만의 감사
        col.addView(section(s("mine")))
        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val counter = label(s("counter").format(0, Community.MAX_LEN), 12f, MUTED).apply { gravity = Gravity.END }
        val input = EditText(this).apply {
            hint = s("hint"); textSize = 14f; setSingleLine(true)
            filters = arrayOf(InputFilter.LengthFilter(Community.MAX_LEN))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                override fun afterTextChanged(e: Editable?) {
                    counter.text = s("counter").format(e?.length ?: 0, Community.MAX_LEN)
                }
            })
        }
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
        col.addView(counter, full())
        val mine = Prefs.custom(this)
        if (mine.isNotEmpty()) {
            val sharedSet = Prefs.sharedMine(this)
            mine.forEach { p ->
                // 나만의 감사 한 줄 + 오른쪽 공유 버튼 (누르면 공감 게시판에 올라가요)
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                row.addView(label("🙏 $p", 15f, ACCENT).apply {
                    setPadding(0, dp(8), dp(8), dp(8))
                    setOnLongClickListener {
                        Prefs.setCustom(this@MainActivity, Prefs.custom(this@MainActivity) - p)
                        toast(s("deleted"))
                        build()
                        true
                    }
                }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                val done = sharedSet.contains(p)
                row.addView(label(if (done) s("sharedMark") else s("shareBtn"), 13f, if (done) MUTED else Color.WHITE, bold = true).apply {
                    setPadding(dp(12), dp(7), dp(12), dp(7))
                    if (!done) {
                        background = rounded(GOLD, dp(16).toFloat())
                        setOnClickListener { shareMine(p) }
                    }
                })
                // 길게 누르기 대신 눈에 보이는 ✕ (길게 눌러도 지워져요)
                row.addView(label("✕", 16f, MUTED).apply {
                    gravity = Gravity.CENTER
                    contentDescription = s("del")
                    setPadding(dp(12), dp(8), dp(4), dp(8))
                    setOnClickListener {
                        Prefs.setCustom(this@MainActivity, Prefs.custom(this@MainActivity) - p)
                        toast(s("deleted"))
                        build()
                    }
                })
                col.addView(row)
            }
        }

        // 방금 화면에 나온 문장 ♡: 잠금화면에서는 ♡를 못 누르니 앱을 열면 바로 담게
        val countLabel = label(s("myPhrasesRow").format(Prefs.savedPhraseTexts(this, lang).size), 15f, INK, bold = true)
        val last = Prefs.recentPhrases(this).firstOrNull { it.lang == lang }?.text
        if (last != null) col.addView(justShownCard(last, countLabel), full(top = 24))

        // 내 문장 (담은 문구 모아 보기): 가벼운 한 줄
        val myRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.WHITE, dp(14).toFloat(), dp(1), LINE)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener { startActivity(Intent(this@MainActivity, PhraseBoxActivity::class.java)) }
        }
        myRow.addView(countLabel, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        myRow.addView(label(s("open"), 14f, ACCENT, bold = true))
        col.addView(myRow, full(top = if (last != null) 8 else 24))

        // 공감 게시판
        col.addView(button(s("board") + (if (newComments > 0) s("newC").format(newComments) else ""), INK) {
            startActivity(Intent(this, BoardActivity::class.java))
        }, full(top = 16))
        col.addView(label(s("boardSub"), 12f, MUTED), full(top = 4))

        // 적용하기는 배경 사진을 누르면 뜨는 창에서 (사진 저장 버튼은 없앰)
        // 테스트 광고를 쓰는 동안에만 보여요 (진짜 광고 단위로 바꾸면 자동으로 사라져요)
        if (isTestAds) col.addView(label(s("note"), 12f, MUTED), full(top = 16))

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

    private fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius
        if (stroke > 0) setStroke(stroke, strokeColor)
    }

    /** 첫 화면 기부 띠: 누르면 기부 현황 화면으로 */
    private fun donationBand(): View {
        val band = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.parseColor("#E3EEF0"), dp(14).toFloat())
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener { startActivity(Intent(this@MainActivity, DonationActivity::class.java)) }
        }
        band.addView(label(s(if (Donation.TOTAL_KRW > 0) "donBand" else "donBandSoon"), 14f, INK, bold = true))
        val who = Donation.recipient(lang)
        band.addView(label(if (who.isBlank()) s("donSoon") else s("donWho").format(who), 13f, ACCENT).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }, full(top = 2))
        return band
    }

    /** 배경 선물이 도착했다는 줄 */
    private fun giftRow(n: Int): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.parseColor("#FBEFC8"), dp(14).toFloat())
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener { showGiftPicker() }
        }
        row.addView(label(s("giftReady").format(n), 14f, INK, bold = true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(label(s("giftPick"), 14f, GOLD, bold = true))
        return row
    }

    /** 선물 고르기: BEST 중 보관함에 없는 배경 (다 있으면 전체에서) */
    private fun showGiftPicker() {
        val saved = Prefs.saved(this)
        val items = Backgrounds.inCat("best").filter { it.id !in saved }
            .ifEmpty { Backgrounds.all.filter { it.id !in saved } }
        if (items.isEmpty()) {
            toast(s("giftNone"))
            return
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(12))
        }
        col.addView(label(s("giftTitle"), 17f, INK, bold = true))
        col.addView(label(s("giftSub"), 12f, MUTED), full(top = 4))
        val scroll = ScrollView(this).apply { addView(col) }
        val dialog = AlertDialog.Builder(this).setView(scroll).create()
        items.chunked(3).forEach { rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEach { b ->
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(3), 0, dp(3), 0)
                    setOnClickListener {
                        Prefs.addSaved(this@MainActivity, b.id)
                        Prefs.useGift(this@MainActivity)
                        toast(s("giftDone"))
                        dialog.dismiss()
                        build()
                    }
                }
                cell.addView(ImageView(this).apply {
                    setImageBitmap(Renderer.bitmap(b, 150, 325, null))
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    background = rounded(Color.TRANSPARENT, dp(12).toFloat())
                    clipToOutline = true
                    contentDescription = b.name(lang)
                }, LinearLayout.LayoutParams(MATCH_PARENT, dp(150)))
                cell.addView(label(b.name(lang), 11f, INK).apply {
                    gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                }, full(top = 3))
                row.addView(cell, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            }
            repeat(3 - rowItems.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f)) }
            col.addView(row, full(top = 10))
        }
        dialog.show()
    }

    /** 첫 화면 카드: 방금 화면에 나온 문장 + ♡ (누른 자리에서 바로 바뀌어요, 화면 전체를 다시 그리지 않아요) */
    private fun justShownCard(t: String, countLabel: TextView): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.WHITE, dp(14).toFloat(), dp(1), LINE)
            setPadding(dp(16), dp(12), dp(6), dp(12))
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(label(s("justShown"), 12f, MUTED))
        body.addView(label(t, 16f, INK, bold = true).apply { setLineSpacing(0f, 1.15f) }, full(top = 4))
        row.addView(body, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        val heart = TextView(this).apply {
            textSize = 24f
            gravity = Gravity.CENTER
        }
        fun paint(saved: Boolean) {
            heart.text = if (saved) "♥" else "♡"
            heart.setTextColor(if (saved) HEART else MUTED)
        }
        paint(Prefs.isPhraseSaved(this, t, lang))
        heart.setOnClickListener {
            val now = Prefs.togglePhrase(this, t, lang)
            paint(now)
            countLabel.text = s("myPhrasesRow").format(Prefs.savedPhraseTexts(this, lang).size)
            toast(if (now) s("phraseAdded") else s("phraseRemoved"))
        }
        row.addView(heart, LinearLayout.LayoutParams(dp(48), dp(48)))
        return row
    }

    private fun button(t: String, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.WHITE)
        background = rounded(color, dp(14).toFloat())
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { onClick() }
    }

    /** 오른쪽 위 작은 아이콘 버튼 (가입, 설정) */
    private fun iconButton(icon: String, desc: String, onClick: () -> Unit) = TextView(this).apply {
        text = icon
        contentDescription = desc
        textSize = 22f
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(6), dp(10), dp(6))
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

    private fun kindChip(kind: String) = TextView(this).apply {
        text = s("kind_" + kind)
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(7), dp(12), dp(7))
        val on = Prefs.kinds(this@MainActivity).contains(kind)
        setTextColor(if (on) Color.WHITE else MUTED)
        background = rounded(if (on) ACCENT else Color.TRANSPARENT, dp(20).toFloat())
        setOnClickListener {
            val cur = Prefs.kinds(this@MainActivity)
            val next = if (cur.contains(kind)) cur - kind else cur + kind
            if (next.isEmpty()) {
                toast(s("kindNeed"))
                return@setOnClickListener
            }
            Prefs.setKinds(this@MainActivity, next)
            phrase = Phrases.random(this@MainActivity, phrase)
            build()
        }
    }

    private fun catChip(key: String) = TextView(this).apply {
        text = s("cat_" + key)
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(7), dp(12), dp(7))
        val on = key == cat
        setTextColor(if (on) Color.WHITE else MUTED)
        background = rounded(if (on) INK else Color.TRANSPARENT, dp(20).toFloat())
        setOnClickListener {
            cat = key
            build()
        }
    }

    /** 카테고리 카드: 아이콘 + 이름 + 장수. 누르면 3장씩 펼쳐 보는 화면으로 */
    private fun catTile(key: String, current: Bg): View {
        val items = Backgrounds.inCat(key)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        // 사진 대신 아이콘: 비슷한 사진이 여러 장 겹쳐 보이지 않게
        val icons = mapOf("best" to "⭐", "photo" to "📷", "art" to "🎨", "najeon" to "🐚", "anime" to "🎬", "animal" to "🐾", "simple" to "🌿")
        val tints = mapOf("best" to "#FBEFC8", "photo" to "#DCE8F2", "art" to "#F6E3CF", "najeon" to "#2B2622", "anime" to "#EFE0F3", "animal" to "#D7EEEA", "simple" to "#E2EEDB")
        val icon = TextView(this).apply {
            text = icons[key] ?: "🖼️"
            textSize = 34f
            gravity = Gravity.CENTER
            background = rounded(Color.parseColor(tints[key] ?: "#E6E1D6"), dp(18).toFloat())
            alpha = if (items.isNotEmpty()) 1f else 0.45f
        }
        box.addView(icon, LinearLayout.LayoutParams(MATCH_PARENT, dp(84)))
        val name = s("cat_" + key).substringAfter(" ")
        box.addView(label(name, 14f, INK, bold = true).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }, full(top = 6))
        box.addView(label(if (items.isEmpty()) s("tileSoon") else s("tileCount").format(items.size), 12f, MUTED).apply { gravity = Gravity.CENTER })
        if (items.isNotEmpty()) box.setOnClickListener {
            startActivityForResult(Intent(this, GalleryActivity::class.java)
                .putExtra(GalleryActivity.EXTRA_CAT, key)
                .putExtra(GalleryActivity.EXTRA_TITLE, s("cat_" + key)), REQ_PICK)
        }
        return box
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
        val mark = if (Prefs.saved(this).contains(b.id)) "✓ " else "🔒 "
        box.addView(label(mark + b.name(lang), 12f, if (selected) ACCENT else MUTED).apply { gravity = Gravity.CENTER })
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
    private fun withRewardedAd(kind: String = "collect", reward: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            // 테스트 버전: 광고가 없으면 그냥 진행. 출시 버전에서는 "잠시 후 다시 시도"로 바꾸세요.
            toast(s(if (isTestAds) "adFail" else "adFailLive"))
            Prefs.addGiftStep(this)   // 테스트 버전에서만 (출시 때 이 진행 방식과 함께 바꾸세요)
            reward()
            loadAd()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadAd()
                if (earned) {
                    Community.logView(this@MainActivity, Prefs.bgId(this@MainActivity), kind)
                    Prefs.addGiftStep(this@MainActivity)
                    reward()
                }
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

    private fun openCollection() = startActivityForResult(Intent(this, CollectionActivity::class.java), REQ_PICK)

    /** 나만의 감사를 공감 게시판에 올리기: 다른 사람들이 보고 공감·댓글을 달 수 있어요 */
    private fun shareMine(p: String) {
        val problem = Community.problem(p)
        if (problem != null) {
            toast(s("p_$problem"))
            return
        }
        Community.add(this, lang, p) { ok ->
            if (ok) {
                Prefs.addSharedMine(this, p)
                toast(s("shared"))
                build()
            } else {
                toast(s("shareFail"))
            }
        }
    }

    /** 광고 보고 보관함에 담기 (개수 제한 없음) */
    private fun collect(bg: Bg) {
        withRewardedAd {
            Prefs.addSaved(this, bg.id)
            toast(s("collected"))
            build()
        }
    }

    /** 배경 사진을 누르면 뜨는 창: 사진 + 광고 보고 적용하기 버튼만. fixedPhrase는 내 문장에서 고른 문장 */
    private fun showApplyDialog(fixedPhrase: String? = null) {
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(12))
        }
        box.addView(ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 400, 866, phrase))
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.BLACK, dp(20).toFloat())
            setPadding(dp(4), dp(4), dp(4), dp(4))
            clipToOutline = true
        }, LinearLayout.LayoutParams(dp(180), dp(390)))
        val dialog = AlertDialog.Builder(this).setView(box).create()   // 바깥을 누르면 닫혀요
        // 배경 선물 진행 (선물이 와 있으면 그 안내)
        val p = Prefs.giftProgress(this)
        val giftText = if (Prefs.giftsReady(this) > 0) s("giftReady").format(Prefs.giftsReady(this))
            else s("giftProgress").format("●".repeat(p) + "○".repeat(Prefs.GIFT_GOAL - p), p, Prefs.GIFT_GOAL)
        box.addView(label(giftText, 13f, GOLD, bold = true).apply { gravity = Gravity.CENTER }, full(top = 12))
        box.addView(button(s("live"), GOLD) {
            dialog.dismiss()
            withRewardedAd("live") { applyLiveWallpaper(fixedPhrase) }
        }, full(top = 10))
        box.addView(label(s("adNote"), 12f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 6))
        dialog.show()
    }

    /** 광고를 본 뒤: 보관함에 담고, 미리보기에서 본 문장부터 보이게 한 다음 '배경이 준비됐어요' 안내 화면으로 */
    private fun applyLiveWallpaper(fixedPhrase: String? = null) {
        val shown = fixedPhrase ?: phrase
        Prefs.addSaved(this, Prefs.bgId(this))
        Prefs.bumpPickStamp(this, shown)   // 적용 창 미리보기에 나온 문장(또는 내 문장에서 고른 문장)부터 보여 줘요
        startActivity(Intent(this, ApplyReadyActivity::class.java).putExtra(ApplyReadyActivity.EXTRA_PHRASE, shown))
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

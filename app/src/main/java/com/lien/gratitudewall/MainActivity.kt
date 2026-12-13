package com.lien.gratitudewall

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.text.TextWatcher
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.InputMethodManager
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
        /** 알림 등에서 특정 탭으로 열기 */
        const val EXTRA_TAB = "tab"
        const val EXTRA_WRITE = "write"
        const val TAB_TODAY = "today"
        const val TAB_BG = "bg"
        const val TAB_PHRASE = "phrase"
        const val TAB_SHARE = "share"
        private const val REQ_NOTI = 9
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
            "mine" to "✍️ 내가 쓴 감사",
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
            "descSettings" to "설정",
            "tab_today" to "오늘",
            "tab_bg" to "배경",
            "tab_phrase" to "문장",
            "tab_share" to "나눔",
            "nowBgShort" to "지금 배경: %s · 그림을 누르면 다른 문장",
            "saveHeart" to "♡ 담기",
            "savedHeart" to "♥ 담음",
            "nextPhrase" to "↻ 다른 문장",
            "changeBg" to "🖼 배경 바꾸기",
            "writeToday" to "✍️ 오늘 감사한 일 한 줄 쓰기",
            "go" to "›",
            "shareLine" to "🌊 이번 달 기부처: %s · 나눔 소식 보기 ›",
            "shareLineSoon" to "🌊 나눔 소식 보기 ›",
            "boxShort" to "🗂 보관함 %d",
            "bgSub" to "누르면 오늘 화면에서 미리 보고, 길게 누르면 크게 볼 수 있어요. ✓는 보관함에 있는 배경이에요.",
            "bestSort" to "이번 주 많이 고른 순이에요",
            "pickThis" to "이 배경으로 미리보기",
            "box_saved" to "담은 문장 %d",
            "box_recent" to "최근 본",
            "box_browse" to "둘러보기",
            "mineEmpty" to "아직 쓴 감사가 없어요. 오늘 고마웠던 일을 한 줄 써 보세요.",
            "remindTitle" to "🔔 매일 감사 알림",
            "remind" to "매일 밤 9시쯤 감사 한 줄 알림",
            "remindSub" to "알림을 누르면 바로 쓸 수 있는 곳이 열려요",
            "remindOn" to "매일 밤 9시쯤 알려 드릴게요",
            "remindOff" to "알림을 껐어요",
            "remindDenied" to "알림을 허용해야 받을 수 있어요. 휴대폰 설정에서 바꿀 수 있어요",
            "donTotal" to "이 앱이 지금까지 기부한 금액",
            "donTotalSoon" to "첫 기부 뒤에 공개돼요",
            "donTotalNote" to "실제로 기부한 금액만 더해요",
            "donRecipient" to "🌊 이번 달 기부처",
            "donRecipientSoon" to "곧 정해져요",
            "more" to "자세히 보기 ›",
            "weekTop" to "👑 이번 주 공감 1위",
            "weekTopEmpty" to "아직 공감을 받은 글이 없어요. 공감 게시판에서 마음에 드는 글에 공감을 눌러 보세요.",
            "weekTopLikes" to "공감 %d · 이름 없이 보여요",
            "loading" to "불러오는 중…"
        ),
        "vi" to mapOf(
            "title" to "Hình nền Biết ơn",
            "tag" to "Mỗi lần mở màn hình, một lời biết ơn",
            "tapPreview" to "Chạm vào hình xem trước để đổi câu",
            "pick" to "① Chọn hình nền",
            "mine" to "✍️ Lời biết ơn của tôi",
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
            "descSettings" to "Cài đặt",
            "tab_today" to "Hôm nay",
            "tab_bg" to "Hình nền",
            "tab_phrase" to "Câu",
            "tab_share" to "Chia sẻ",
            "nowBgShort" to "Hình nền: %s · Chạm vào hình để đổi câu",
            "saveHeart" to "♡ Lưu",
            "savedHeart" to "♥ Đã lưu",
            "nextPhrase" to "↻ Câu khác",
            "changeBg" to "🖼 Đổi hình",
            "writeToday" to "✍️ Viết một lời biết ơn hôm nay",
            "go" to "›",
            "shareLine" to "🌊 Nơi nhận tháng này: %s · Xem ›",
            "shareLineSoon" to "🌊 Xem tin chia sẻ ›",
            "boxShort" to "🗂 Đã lưu %d",
            "bgSub" to "Chạm để xem trước ở màn hình Hôm nay, nhấn giữ để xem lớn. ✓ là hình đã có trong bộ sưu tập.",
            "bestSort" to "Xếp theo số lần được chọn tuần này",
            "pickThis" to "Xem trước với hình này",
            "box_saved" to "Đã lưu %d",
            "box_recent" to "Vừa xem",
            "box_browse" to "Khám phá",
            "mineEmpty" to "Bạn chưa viết lời biết ơn nào. Hãy viết một điều bạn biết ơn hôm nay.",
            "remindTitle" to "🔔 Nhắc mỗi ngày",
            "remind" to "Nhắc viết lời biết ơn khoảng 9 giờ tối",
            "remindSub" to "Chạm vào thông báo để viết ngay",
            "remindOn" to "Sẽ nhắc bạn khoảng 9 giờ tối mỗi ngày",
            "remindOff" to "Đã tắt nhắc nhở",
            "remindDenied" to "Cần cho phép thông báo để nhận nhắc nhở. Bạn có thể đổi trong cài đặt điện thoại",
            "donTotal" to "Tổng số tiền ứng dụng đã quyên góp",
            "donTotalSoon" to "Sẽ công bố sau lần quyên góp đầu tiên",
            "donTotalNote" to "Chỉ cộng số tiền đã thực sự quyên góp",
            "donRecipient" to "🌊 Nơi nhận tháng này",
            "donRecipientSoon" to "Sẽ sớm được chọn",
            "more" to "Xem thêm ›",
            "weekTop" to "👑 Top 1 tuần này",
            "weekTopEmpty" to "Chưa có bài nào được thả tim. Hãy thả tim bài bạn thích trên bảng đồng cảm.",
            "weekTopLikes" to "%d tim · không hiện tên",
            "loading" to "Đang tải…"
        )
    )

    private var lang = "ko"
    private var phrase = ""
    private var rewardedAd: RewardedAd? = null
    private var adLoading = false
    private var tab = TAB_TODAY                 // 아래 탭: today / bg / phrase / share
    private var bgCat = "best"                  // 배경 탭에서 고른 카테고리
    private var applyCounts: Map<String, Int>? = null   // BEST 정렬용 (이번 주 적용 수, 숫자는 안 보여요)
    private var countsAsked = false
    private var weekPosts: List<Community.Post>? = null // 나눔 탭: 이번 주 공감 1위
    private var weekLoading = false
    private var weekAsked = false
    private var focusWrite = false              // 문장 탭을 열 때 입력창에 바로 커서
    private var newComments = 0
    private var pendingApply = false
    private var pendingPreview: String? = null   // 내 문장에서 고른 문장 (오늘 탭 미리보기를 이 문장으로)
    private val cats = listOf("best", "photo", "art", "najeon", "anime", "animal", "simple")
    private val thumbs = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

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
        RemoteWalls.sync(this) { thumbs.evictAll(); build() }
        lang = Prefs.lang(this)
        phrase = Phrases.random(this)
        takeExtras(intent)
        if (Reminder.isOn(this)) Reminder.schedule(this)   // 업데이트·재설치 뒤에도 알림이 이어지게
        // 처음 한 번만: 세 장짜리 짧은 안내
        if (!Prefs.onboarded(this)) startActivity(Intent(this, OnboardingActivity::class.java))
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        takeExtras(intent)
    }

    private fun takeExtras(i: Intent?) {
        if (i == null) return
        i.getStringExtra(EXTRA_PREVIEW_PHRASE)?.takeIf { it.isNotBlank() }?.let {
            i.removeExtra(EXTRA_PREVIEW_PHRASE)
            pendingPreview = it
        }
        i.getStringExtra(EXTRA_TAB)?.let {
            i.removeExtra(EXTRA_TAB)
            tab = it
            focusWrite = i.getBooleanExtra(EXTRA_WRITE, false)
            i.removeExtra(EXTRA_WRITE)
        }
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
        // 보관함·내 문장에서 고르고 돌아오면 오늘 탭 미리보기로 (적용 버튼이 바로 아래에 있어요)
        if (preview != null || pendingApply) tab = TAB_TODAY
        pendingApply = false
        build()
        Community.countNewComments(this) { n ->
            if (n != newComments) {
                newComments = n
                if (tab == TAB_SHARE) build()
            }
        }
    }

    override fun onBackPressed() {
        if (tab != TAB_TODAY) {
            tab = TAB_TODAY
            build()
        } else super.onBackPressed()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_NOTI) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            Reminder.setOn(this, true)
            toast(s("remindOn"))
        } else {
            toast(s("remindDenied"))
        }
        build()
    }

    // ---------------- 화면 ----------------

    private fun build() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(24))
        }
        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        when (tab) {
            TAB_BG -> bgTab(col)
            TAB_PHRASE -> phraseTab(col)
            TAB_SHARE -> shareTab(col)
            else -> todayTab(col)
        }
        root.addView(View(this).apply { setBackgroundColor(LINE) }, LinearLayout.LayoutParams(MATCH_PARENT, dp(1)))
        root.addView(navBar(), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        setContentView(root)
    }

    /** 아래 탭 4개 (안드로이드 가이드: 같은 단계 화면 3~5개는 아래 내비게이션 바) */
    private fun navBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(0, dp(6), 0, dp(8))
        }
        listOf(TAB_TODAY to "☀️", TAB_BG to "🖼️", TAB_PHRASE to "♡", TAB_SHARE to "🌊").forEach { (key, icon) ->
            val on = key == tab
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = dp(52)
                contentDescription = s("tab_$key")
                setOnClickListener {
                    if (tab != key) {
                        tab = key
                        build()
                    }
                }
            }
            item.addView(label(icon, 20f, if (on) ACCENT else MUTED).apply { gravity = Gravity.CENTER })
            item.addView(label(s("tab_$key") + if (key == TAB_SHARE && newComments > 0) " •" else "", 12f, if (on) ACCENT else MUTED, bold = on).apply { gravity = Gravity.CENTER })
            bar.addView(item, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        return bar
    }

    private fun tabTitle(col: LinearLayout, title: String, right: View? = null) {
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(label(title, 22f, ACCENT, bold = true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        if (right != null) header.addView(right)
        col.addView(header)
    }

    // ----- ① 오늘: 큰 미리보기 + 적용하기 버튼 하나 -----

    private fun todayTab(col: LinearLayout) {
        tabTitle(col, s("title"), iconButton("⚙️", s("descSettings")) {
            startActivityForResult(Intent(this, SettingsActivity::class.java), REQ_PICK)
        })
        col.addView(label(s("tag"), 13f, MUTED))

        // 잠금화면처럼 보이는 큰 미리보기. 누르면 다른 문장으로
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val preview = ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 540, 1170, phrase))
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            background = rounded(Color.BLACK, dp(24).toFloat())
            setPadding(dp(5), dp(5), dp(5), dp(5))
            clipToOutline = true
            contentDescription = s("tapPreview")
            setOnClickListener { phrase = Phrases.random(this@MainActivity, phrase); build() }
        }
        val frame = LinearLayout(this).apply { gravity = Gravity.CENTER_HORIZONTAL }
        frame.addView(preview, LinearLayout.LayoutParams(WRAP_CONTENT, dp(420)))
        col.addView(frame, full(top = 14))
        col.addView(label(s("nowBgShort").format(bg.name(lang)), 13f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 6))

        // ♡ 담기 · ↻ 다른 문장 · 🖼 배경 바꾸기
        val acts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val saved = Prefs.isPhraseSaved(this, phrase, lang)
        acts.addView(smallButton(if (saved) s("savedHeart") else s("saveHeart"), if (saved) HEART else INK) {
            val now = Prefs.togglePhrase(this, phrase, lang)
            toast(if (now) s("phraseAdded") else s("phraseRemoved"))
            build()
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        acts.addView(smallButton(s("nextPhrase"), INK) {
            phrase = Phrases.random(this, phrase); build()
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(8), 0, dp(8), 0) })
        acts.addView(smallButton(s("changeBg"), INK) { tab = TAB_BG; build() }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        col.addView(acts, full(top = 12))

        // 누르는 큰 버튼은 이거 하나 (금색)
        col.addView(button(s("live"), GOLD) {
            withRewardedAd("live") { applyLiveWallpaper(phrase) }
        }, full(top = 12))
        val p = Prefs.giftProgress(this)
        val gifts = Prefs.giftsReady(this)
        val giftText = if (gifts > 0) s("giftReady").format(gifts)
            else s("giftProgress").format("●".repeat(p) + "○".repeat(Prefs.GIFT_GOAL - p), p, Prefs.GIFT_GOAL)
        col.addView(label(s("adNote") + " · " + giftText, 13f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 6))
        if (gifts > 0) col.addView(giftRow(gifts), full(top = 10))

        // 오늘 감사 한 줄 → 문장 탭 입력창
        col.addView(rowCard(s("writeToday"), s("go")) { tab = TAB_PHRASE; focusWrite = true; build() }, full(top = 16))

        // 나눔 소식 한 줄 (광고를 보면 기부된다는 말은 쓰지 않아요)
        val who = Donation.recipient(lang)
        col.addView(label(if (who.isBlank()) s("shareLineSoon") else s("shareLine").format(who), 13f, ACCENT).apply {
            gravity = Gravity.CENTER
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            minHeight = dp(48)
            setOnClickListener { tab = TAB_SHARE; build() }
        }, full(top = 6))

        // 테스트 광고를 쓰는 동안에만 보여요 (진짜 광고 단위로 바꾸면 자동으로 사라져요)
        if (isTestAds) col.addView(label(s("note"), 12f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 8))
    }

    // ----- ② 배경: 위쪽 칩 + 2열 큰 그리드 -----

    private fun bgTab(col: LinearLayout) {
        val saved = Prefs.saved(this)
        tabTitle(col, s("tab_bg"), smallButton(s("boxShort").format(saved.size), INK) { openCollection() })
        col.addView(label(s("bgSub"), 13f, MUTED), full(top = 4))

        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        cats.forEach { key -> chips.addView(catChip(key), LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(6) }) }
        col.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }, full(top = 12))

        if (bgCat == "best" && !countsAsked) {
            countsAsked = true
            Community.weeklyApplies(this) { counts ->
                if (counts != null && counts.isNotEmpty() && !isFinishing) {
                    applyCounts = counts
                    if (tab == TAB_BG) build()
                }
            }
        }
        val counts = applyCounts
        val items = Backgrounds.inCat(bgCat).let { list ->
            if (bgCat == "best" && counts != null) list.sortedByDescending { counts[it.id] ?: 0 } else list
        }
        if (bgCat == "best" && counts != null) col.addView(label("⭐ " + s("bestSort"), 13f, ACCENT, bold = true), full(top = 10))
        if (items.isEmpty()) {
            col.addView(label(s("soon"), 16f, MUTED), full(top = 20))
            return
        }
        val current = Prefs.bgId(this)
        items.chunked(2).forEach { rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { i, b ->
                row.addView(bgCell(b, b.id == current, saved.contains(b.id)), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
                    if (i == 0) rightMargin = dp(5) else leftMargin = dp(5)
                })
            }
            if (rowItems.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { leftMargin = dp(5) })
            col.addView(row, full(top = 10))
        }
    }

    private fun catChip(key: String) = TextView(this).apply {
        text = s("cat_" + key)
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minHeight = dp(40)
        setPadding(dp(14), dp(8), dp(14), dp(8))
        val on = key == bgCat
        setTextColor(if (on) Color.WHITE else INK)
        background = rounded(if (on) INK else Color.WHITE, dp(20).toFloat(), if (on) 0 else dp(1), LINE)
        setOnClickListener {
            if (bgCat != key) {
                bgCat = key
                build()
            }
        }
    }

    private fun thumbOf(b: Bg): Bitmap {
        val key = b.id + (if (RemoteWalls.ready(b.id)) ":r" else ":w")
        thumbs.get(key)?.let { return it }
        return Renderer.bitmap(b, 240, 520, null).also { thumbs.put(key, it) }
    }

    /** 배경 한 장: 누르면 오늘 탭 미리보기에 바로, 길게 누르면 크게 */
    private fun bgCell(b: Bg, isCurrent: Boolean, inBox: Boolean): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(ImageView(this).apply {
            setImageBitmap(thumbOf(b))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(if (isCurrent) ACCENT else Color.TRANSPARENT, dp(16).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            contentDescription = b.name(lang)
            setOnClickListener {
                Prefs.setBgId(this@MainActivity, b.id)
                tab = TAB_TODAY
                build()
            }
            setOnLongClickListener { showBigPreview(b); true }
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(300)))
        val mark = if (isCurrent) "● " else if (inBox) "✓ " else ""
        box.addView(label(mark + b.name(lang), 13f, if (isCurrent) ACCENT else INK, bold = isCurrent).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(4), 0, dp(4), 0)
        }, full(top = 4))
        return box
    }

    /** 길게 누르면 뜨는 큰 미리보기 (지금 문장을 얹어서) */
    private fun showBigPreview(b: Bg) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(20), dp(20), dp(12))
        }
        box.addView(ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(b, 400, 866, phrase))
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(Color.BLACK, dp(20).toFloat())
            setPadding(dp(4), dp(4), dp(4), dp(4))
            clipToOutline = true
            contentDescription = b.name(lang)
        }, LinearLayout.LayoutParams(dp(200), dp(433)))
        box.addView(label(b.name(lang), 16f, INK, bold = true).apply { gravity = Gravity.CENTER }, full(top = 10))
        val dialog = AlertDialog.Builder(this).setView(box).create()
        box.addView(button(s("pickThis"), GOLD) {
            dialog.dismiss()
            Prefs.setBgId(this, b.id)
            tab = TAB_TODAY
            build()
        }, full(top = 10))
        dialog.show()
    }

    // ----- ③ 문장: 방금 나온 문장 + 내 문장 + 내가 쓴 감사 + 매일 알림 -----

    private fun phraseTab(col: LinearLayout) {
        tabTitle(col, s("tab_phrase"))

        val countLabel = label(s("myPhrasesRow").format(Prefs.savedPhraseTexts(this, lang).size), 16f, INK, bold = true)
        val last = Prefs.recentPhrases(this).firstOrNull { it.lang == lang }?.text
        if (last != null) col.addView(justShownCard(last, countLabel), full(top = 14))

        // 내 문장 화면으로 (담은 / 최근 / 둘러보기)
        val savedN = Prefs.savedPhraseTexts(this, lang).size
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("saved" to s("box_saved").format(savedN), "recent" to s("box_recent"), "browse" to s("box_browse")).forEachIndexed { i, (k, t) ->
            row.addView(smallButton(t, INK) {
                startActivity(Intent(this, PhraseBoxActivity::class.java).putExtra(PhraseBoxActivity.EXTRA_TAB, k))
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { if (i > 0) leftMargin = dp(8) })
        }
        col.addView(row, full(top = 12))

        // ✍️ 내가 쓴 감사 (첫 화면에서 옮겨 왔어요)
        col.addView(section(s("mine")))
        val addRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val counter = label(s("counter").format(0, Community.MAX_LEN), 13f, MUTED).apply { gravity = Gravity.END }
        val input = EditText(this).apply {
            hint = s("hint"); textSize = 16f; setSingleLine(true)
            minHeight = dp(48)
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
        addRow.addView(button(s("add"), GOLD) {
            val v = input.text.toString().trim()
            if (v.isNotEmpty()) {
                Prefs.setCustom(this, listOf(v) + Prefs.custom(this))
                phrase = v
                build()
            }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { leftMargin = dp(8) })
        col.addView(addRow)
        col.addView(counter, full())
        if (focusWrite) {
            focusWrite = false
            input.post {
                input.requestFocus()
                (getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager)?.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
            }
        }
        val mine = Prefs.custom(this)
        if (mine.isEmpty()) col.addView(label(s("mineEmpty"), 13f, MUTED), full(top = 4))
        val sharedSet = Prefs.sharedMine(this)
        mine.forEach { p ->
            // 나만의 감사 한 줄 + 공유 버튼 (누르면 공감 게시판에 올라가요) + ✕
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(Color.WHITE, dp(16).toFloat(), dp(1), LINE)
                setPadding(dp(14), dp(4), dp(4), dp(4))
            }
            r.addView(label(p, 16f, INK).apply { setPadding(0, dp(10), dp(8), dp(10)) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            val done = sharedSet.contains(p)
            r.addView(label(if (done) s("sharedMark") else s("shareBtn"), 13f, if (done) MUTED else ACCENT, bold = true).apply {
                gravity = Gravity.CENTER
                minHeight = dp(48)
                setPadding(dp(10), 0, dp(10), 0)
                if (!done) setOnClickListener { shareMine(p) }
            })
            r.addView(label("✕", 16f, MUTED).apply {
                gravity = Gravity.CENTER
                contentDescription = s("del")
                setOnClickListener {
                    Prefs.setCustom(this@MainActivity, Prefs.custom(this@MainActivity) - p)
                    toast(s("deleted"))
                    build()
                }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
            col.addView(r, full(top = 8))
        }

        // 🔔 매일 감사 알림 (원하는 사람만)
        col.addView(section(s("remindTitle")))
        val rr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.WHITE, dp(16).toFloat(), dp(1), LINE)
            setPadding(dp(16), dp(10), dp(12), dp(10))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(s("remind"), 16f, INK, bold = true))
        texts.addView(label(s("remindSub"), 13f, MUTED), full(top = 2))
        rr.addView(texts, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        rr.addView(Switch(this).apply {
            isChecked = Reminder.isOn(this@MainActivity)
            contentDescription = s("remind")
            setOnCheckedChangeListener { _, on -> setReminder(on) }
        })
        col.addView(rr)
    }

    /** 알림 켜기: 안드로이드 13부터는 알림 권한을 먼저 물어요 */
    private fun setReminder(on: Boolean) {
        if (!on) {
            Reminder.setOn(this, false)
            toast(s("remindOff"))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTI)
            return
        }
        Reminder.setOn(this, true)
        toast(s("remindOn"))
    }

    // ----- ④ 나눔: 기부 현황 + 이번 주 공감 1위 + 공감 게시판 -----

    private fun shareTab(col: LinearLayout) {
        tabTitle(col, s("tab_share"))

        val total = card()
        total.addView(label(s("donTotal"), 13f, MUTED))
        total.addView(label(if (Donation.TOTAL_KRW > 0) Donation.won(Donation.TOTAL_KRW) else s("donTotalSoon"),
            if (Donation.TOTAL_KRW > 0) 22f else 16f, ACCENT, bold = true), full(top = 4))
        total.addView(label(s("donTotalNote"), 13f, MUTED), full(top = 4))
        col.addView(total, full(top = 14))

        val who = card(Color.parseColor("#E3EEF0"))
        who.addView(label(s("donRecipient"), 13f, MUTED))
        val name = Donation.recipient(lang)
        who.addView(label(name.ifBlank { s("donRecipientSoon") }, 16f, INK, bold = true).apply {
            maxLines = 2; ellipsize = TextUtils.TruncateAt.END
        }, full(top = 4))
        who.addView(label(s("more"), 13f, ACCENT, bold = true).apply {
            minHeight = dp(40); gravity = Gravity.CENTER_VERTICAL
        }, full(top = 4))
        who.setOnClickListener { startActivity(Intent(this, DonationActivity::class.java)) }
        col.addView(who, full(top = 10))

        // 이번 주 공감 1위: 광고가 아니라 공감 수로만, 이름 없이
        col.addView(section(s("weekTop")))
        if (!weekAsked) {
            weekAsked = true
            weekLoading = true
            Community.list(this, lang, 0) { list ->
                weekLoading = false
                weekPosts = list
                if (tab == TAB_SHARE && !isFinishing) build()
            }
        }
        val top = weekPosts?.filter { it.likes >= 1 }?.maxByOrNull { it.likes }
        val topCard = card()
        when {
            weekLoading -> topCard.addView(label(s("loading"), 13f, MUTED))
            top == null -> topCard.addView(label(s("weekTopEmpty"), 13f, MUTED))
            else -> {
                topCard.addView(label("“" + top.text + "”", 16f, INK).apply {
                    typeface = Typeface.SERIF; maxLines = 4; ellipsize = TextUtils.TruncateAt.END
                })
                topCard.addView(label(s("weekTopLikes").format(top.likes.toInt()), 13f, MUTED), full(top = 6))
            }
        }
        col.addView(topCard)

        col.addView(button(s("board") + (if (newComments > 0) s("newC").format(newComments) else ""), INK) {
            startActivity(Intent(this, BoardActivity::class.java))
        }, full(top = 16))
        col.addView(label(s("boardSub"), 13f, MUTED), full(top = 6))
    }

    private fun card(color: Int = Color.WHITE) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(color, dp(16).toFloat(), if (color == Color.WHITE) dp(1) else 0, LINE)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    /** 한 줄 카드 (왼쪽 글 + 오른쪽 ›) */
    private fun rowCard(t: String, right: String, onClick: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.WHITE, dp(16).toFloat(), dp(1), LINE)
            minimumHeight = dp(52)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener { onClick() }
        }
        row.addView(label(t, 16f, INK), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(label(right, 16f, ACCENT, bold = true))
        return row
    }

    /** 흰 바탕의 작은 버튼 (최소 48dp) */
    private fun smallButton(t: String, color: Int, onClick: () -> Unit) = TextView(this).apply {
        text = t
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(color)
        minHeight = dp(48)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(10), dp(6), dp(10), dp(6))
        background = rounded(Color.WHITE, dp(16).toFloat(), dp(1), LINE)
        setOnClickListener { onClick() }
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

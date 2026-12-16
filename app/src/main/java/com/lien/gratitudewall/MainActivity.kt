package com.lien.gratitudewall

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.text.TextWatcher
import android.util.LruCache
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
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
            "live" to "▶ 광고 보고 이 배경 받기",
            "applyFree" to "배경화면 적용하기",
            "backAgain" to "한 번 더 누르면 앱이 닫혀요",
            "ownedNote" to "받은 배경이라 광고 없이 적용돼요",
            "freeNote" to "기본 배경이라 광고 없이 바로 적용돼요",
            "freeMark" to "무료",
            "prev" to "이전 배경",
            "next" to "다음 배경",
            "adStep" to "%d/%d · %d번 더 보면 이 배경을 받아요",
            "unlocked" to "배경을 받았어요 ✓ 보관함에서 광고 없이 다시 쓸 수 있어요",
            "applyThis" to "📲 이 배경 적용하기",
            "close" to "닫기",
            "liveSub" to "화면을 켤 때마다 감사 문장이 바뀌어요",
            "photo" to "▶ 광고 보고 사진으로 저장",
            "liveGuide" to "‘배경화면 설정’을 누르고 잠금화면 / 홈 화면을 고르세요",
            "saved" to "사진첩(Pictures/GratitudeWallpaper)에 저장했어요",
            "saveFail" to "저장하지 못했어요",
            "adFail" to "광고를 불러오지 못해 한 번 본 것으로 칠게요 (테스트 버전)",
            "adFailLive" to "광고를 불러오지 못했어요. 잠시 뒤 다시 눌러 주세요",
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
            "cat_live" to "🎬 움직이는 배경",
            "cat_simple" to "🌿 심플",
            "cat_travel" to "🏯 여행·명소",
            "cat_space" to "🌌 우주",
            "cat_pattern" to "🏺 전통 문양",
            "cat_flower" to "🌸 꽃·식물",
            "cat_scenery" to "🌅 풍경",
            "cat_people" to "🙂 사람",
            "cat_env" to "🌍 환경",
            "cat_future" to "🔭 미래",
            "cat_myth" to "🐉 신화",
            "cat_more" to "··· 더보기",
            "doneTitle" to "🎉 적용됐어요!",
            "doneBody" to "화면을 껐다 켜면 오늘의 문장이 보여요.\n마음에 들면 친구에게도 보내 보세요.",
            "doneShare" to "💌 친구에게 보내기",
            "close" to "닫기",
            "failTitle" to "아직 적용되지 않았어요",
            "retry" to "다시 해 보기",
            "style_all" to "전체",
            "style_photo" to "📷 사진",
            "style_art" to "🎨 그림",
            "style_najeon" to "🐚 자개",
            "style_anime" to "✨ 애니",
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
            "adNote" to "광고를 %d번 끝까지 보면 이 배경을 받아요",
            "counter" to "%d/%d",
            "del" to "삭제",
            "descJoin" to "가입",
            "descSettings" to "설정",
            "tab_today" to "오늘",
            "tab_bg" to "배경",
            "tab_phrase" to "문장",
            "tab_share" to "나눔",
            "nowBgShort" to "지금 배경: %s · 그림을 누르면 다른 문장",
            "writeToday" to "✍️ 오늘 감사한 일 한 줄 쓰기",
            "go" to "›",
            "shareLine" to "🌊 이번 달 기부처: %s · 나눔 소식 보기 ›",
            "shareLineSoon" to "💬 다른 사람들의 감사 보기 ›",
            "boxShort" to "🗂 보관함 %d",
            "bgSub" to "누르면 크게 볼 수 있어요 · ‘무료’는 광고 없이",
            "bestSort" to "이번 주 많이 고른 순이에요",
            "pickThis" to "이 배경으로 하기",
            "liveLoading" to "움직이는 모습을 받는 중이에요…",
            "liveNote" to "🎬 잠금화면에서 살짝 움직여요",
            "box_saved" to "담은 문장 %d",
            "box_recent" to "최근 본",
            "box_browse" to "둘러보기",
            "mineEmpty" to "아직 쓴 감사가 없어요. 오늘 고마웠던 일을 한 줄 써 보세요.",
            "donTotal" to "이 앱이 지금까지 기부한 금액",
            "donTotalSoon" to "첫 기부 뒤에 공개돼요",
            "donTotalNote" to "실제로 기부한 금액만 더해요",
            "donRecipient" to "🌊 이번 달 기부처",
            "donRecipientSoon" to "곧 정해져요",
            "more" to "자세히 보기 ›",
            "weekTop" to "👑 이번 주 공감 1위",
            "weekTopEmpty" to "아직 공감을 받은 글이 없어요. 공감 게시판에서 마음에 드는 글에 공감을 눌러 보세요.",
            "weekTopLikes" to "공감 %d · 이름 없이 보여요",
            "loading" to "불러오는 중…",
            "otherBg" to "🖼 다른 배경 보기",
            "shareCard" to "💌 친구에게 보내기",
            "shareText" to "오늘 당신에게 보내는 감사 한 줄이에요 🌿 (감사 배경화면 앱)",
            "shareChooser" to "보낼 곳 고르기",
            "shareFail2" to "그림을 만들지 못했어요. 잠시 뒤 다시 눌러 주세요",
            "cardFooter" to "감사 배경화면 · Play 스토어에서 검색",
            "liveSize" to "🎬 영상 크기 약 %s (와이파이에서 보면 데이터 걱정 없어요)",
            "morningQ" to "아침 알림을 받을까요?",
            "morningQSub" to "월·수·토 아침 8시쯤 새 배경과 오늘의 문장이 왔다고 알려 드려요. 설정에서 언제든 끌 수 있어요.",
            "yesPlease" to "받을게요",
            "noThanks" to "괜찮아요",
            "tapHint" to "↻ 누르면 다른 문장",
            "helpLink" to "적용이 안 되나요?",
            "helpTitle" to "배경이 적용되지 않을 때",
            "helpBody" to "1. 금색 버튼을 누른 뒤 나오는 화면에서 ‘배경화면 설정’(또는 ‘적용’)을 눌러 주세요.\n\n2. 그 화면이 안 나오면: 휴대폰 설정 → 배경화면 → 라이브 배경화면(또는 ‘기타 배경화면’) → ‘감사 배경화면’을 고르세요.\n\n3. 일부 휴대폰은 잠금화면에 움직이는 배경을 쓸 수 없어요. 그럴 땐 홈 화면에만 적용되거나, 그림만 보여요.\n\n4. 그래도 안 되면 설정 맨 아래 ‘문의하기’로 휴대폰 이름을 알려 주세요.",
            "ok" to "확인"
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
            "live" to "▶ Xem quảng cáo để nhận hình nền này",
            "applyFree" to "Áp dụng hình nền",
            "backAgain" to "Bấm lại một lần nữa để thoát",
            "ownedNote" to "Hình nền đã nhận, áp dụng không cần quảng cáo",
            "freeNote" to "Hình nền cơ bản, áp dụng ngay không cần quảng cáo",
            "freeMark" to "Miễn phí",
            "prev" to "Hình trước",
            "next" to "Hình sau",
            "adStep" to "%d/%d · Xem thêm %d lần để nhận hình nền này",
            "unlocked" to "Đã nhận hình nền ✓ Có thể dùng lại trong bộ sưu tập mà không cần quảng cáo",
            "applyThis" to "📲 Áp dụng hình nền này",
            "close" to "Đóng",
            "liveSub" to "Mỗi lần mở màn hình, câu biết ơn sẽ thay đổi",
            "photo" to "▶ Xem quảng cáo & lưu thành ảnh",
            "liveGuide" to "Bấm ‘Đặt hình nền’ rồi chọn màn hình khóa / màn hình chính",
            "saved" to "Đã lưu vào Ảnh (Pictures/GratitudeWallpaper)",
            "saveFail" to "Không lưu được",
            "adFail" to "Không tải được quảng cáo, tính như đã xem một lần (bản thử)",
            "adFailLive" to "Không tải được quảng cáo. Hãy thử lại sau ít phút",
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
            "cat_live" to "🎬 Hình nền động",
            "cat_simple" to "🌿 Đơn giản",
            "cat_travel" to "🏯 Du lịch",
            "cat_space" to "🌌 Vũ trụ",
            "cat_pattern" to "🏺 Hoa văn",
            "cat_flower" to "🌸 Hoa & cây",
            "cat_scenery" to "🌅 Phong cảnh",
            "cat_people" to "🙂 Con người",
            "cat_env" to "🌍 Môi trường",
            "cat_future" to "🔭 Tương lai",
            "cat_myth" to "🐉 Thần thoại",
            "cat_more" to "··· Xem thêm",
            "doneTitle" to "🎉 Đã áp dụng!",
            "doneBody" to "Tắt rồi mở màn hình để xem câu hôm nay.\nNếu thích, hãy gửi cho bạn bè nhé.",
            "doneShare" to "💌 Gửi cho bạn bè",
            "close" to "Đóng",
            "failTitle" to "Hình nền chưa được áp dụng",
            "retry" to "Thử lại",
            "style_all" to "Tất cả",
            "style_photo" to "📷 Ảnh",
            "style_art" to "🎨 Tranh",
            "style_najeon" to "🐚 Khảm xà cừ",
            "style_anime" to "✨ Hoạt hình",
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
            "adNote" to "Xem hết quảng cáo %d lần để nhận hình nền này",
            "counter" to "%d/%d",
            "del" to "Xóa",
            "descJoin" to "Đăng ký",
            "descSettings" to "Cài đặt",
            "tab_today" to "Hôm nay",
            "tab_bg" to "Hình nền",
            "tab_phrase" to "Câu",
            "tab_share" to "Chia sẻ",
            "nowBgShort" to "Hình nền: %s · Chạm vào hình để đổi câu",
            "writeToday" to "✍️ Viết một lời biết ơn hôm nay",
            "go" to "›",
            "shareLine" to "🌊 Nơi nhận tháng này: %s · Xem ›",
            "shareLineSoon" to "💬 Xem lời biết ơn của mọi người ›",
            "boxShort" to "🗂 Đã lưu %d",
            "bgSub" to "Chạm để xem lớn · ‘Miễn phí’ không cần quảng cáo",
            "bestSort" to "Xếp theo số lần được chọn tuần này",
            "pickThis" to "Chọn hình này",
            "liveLoading" to "Đang tải hình động…",
            "liveNote" to "🎬 Hình nền chuyển động nhẹ trên màn hình khóa",
            "box_saved" to "Đã lưu %d",
            "box_recent" to "Vừa xem",
            "box_browse" to "Khám phá",
            "mineEmpty" to "Bạn chưa viết lời biết ơn nào. Hãy viết một điều bạn biết ơn hôm nay.",
            "donTotal" to "Tổng số tiền ứng dụng đã quyên góp",
            "donTotalSoon" to "Sẽ công bố sau lần quyên góp đầu tiên",
            "donTotalNote" to "Chỉ cộng số tiền đã thực sự quyên góp",
            "donRecipient" to "🌊 Nơi nhận tháng này",
            "donRecipientSoon" to "Sẽ sớm được chọn",
            "more" to "Xem thêm ›",
            "weekTop" to "👑 Top 1 tuần này",
            "weekTopEmpty" to "Chưa có bài nào được thả tim. Hãy thả tim bài bạn thích trên bảng đồng cảm.",
            "weekTopLikes" to "%d tim · không hiện tên",
            "loading" to "Đang tải…",
            "otherBg" to "🖼 Xem hình nền khác",
            "shareCard" to "💌 Gửi cho bạn bè",
            "shareText" to "Gửi bạn một câu biết ơn hôm nay 🌿 (ứng dụng Hình nền biết ơn)",
            "shareChooser" to "Chọn nơi gửi",
            "shareFail2" to "Chưa tạo được hình. Hãy thử lại sau",
            "cardFooter" to "Hình nền biết ơn · Tìm trên Google Play",
            "liveSize" to "🎬 Dung lượng khoảng %s (nên xem khi có Wi-Fi)",
            "morningQ" to "Nhận thông báo buổi sáng nhé?",
            "morningQSub" to "Khoảng 8 giờ sáng thứ 2, 4, 7, ứng dụng sẽ báo khi có hình nền và câu mới. Có thể tắt bất cứ lúc nào trong Cài đặt.",
            "yesPlease" to "Có",
            "noThanks" to "Không cần",
            "tapHint" to "↻ Chạm để đổi câu",
            "helpLink" to "Không áp dụng được?",
            "helpTitle" to "Khi hình nền không được áp dụng",
            "helpBody" to "1. Sau khi bấm nút vàng, ở màn hình tiếp theo hãy bấm ‘Đặt hình nền’ (hoặc ‘Áp dụng’).\n\n2. Nếu màn hình đó không hiện: Cài đặt điện thoại → Hình nền → Hình nền động (hoặc ‘Hình nền khác’) → chọn ‘Hình nền biết ơn’.\n\n3. Một số điện thoại không cho dùng hình nền động ở màn hình khóa. Khi đó chỉ màn hình chính được áp dụng, hoặc chỉ hiện ảnh tĩnh.\n\n4. Nếu vẫn không được, hãy cho chúng tôi biết tên điện thoại qua ‘Liên hệ’ ở cuối Cài đặt.",
            "ok" to "OK"
        )
    )

    private var lang = "ko"
    private var phrase = ""
    private var rewardedAd: RewardedAd? = null
    private var adLoading = false
    private var tab = TAB_TODAY                 // 아래 탭: today / bg / phrase / share
    private val tabHistory = ArrayDeque<String>()   // 뒤로가기로 하나씩 돌아갈 탭 순서
    private var lastBackAt = 0L                 // 첫 화면에서 뒤로가기를 두 번 눌러야 나가요
    private var bgCat = "best"                  // 배경 탭에서 고른 주제
    private var bgStyle = "all"                 // 배경 탭에서 고른 화풍 (all = 전체)
    private var applyCounts: Map<String, Int>? = null   // BEST 정렬용 (이번 주 적용 수, 숫자는 안 보여요)
    private var countsAsked = false
    private var weekPosts: List<Community.Post>? = null // 나눔 탭: 이번 주 공감 1위
    private var weekLoading = false
    private var weekAsked = false
    private var focusWrite = false              // 문장 탭을 열 때 입력창에 바로 커서
    private var newComments = 0
    private var pendingApply = false
    private var pendingPreview: String? = null   // 내 문장에서 고른 문장 (오늘 탭 미리보기를 이 문장으로)
    /** 위쪽 주제 칩 (배경이 없는 주제는 숨겨요). 아래 작은 줄은 화풍 */
    // 맨 앞 다섯 개는 이 앱만의 자랑거리 (추천 · 움직이는 · 신화 · 미래 · 자개), 그다음 주제들
    // 처음엔 칩 8개만 보여 주고, 나머지는 '더보기'를 눌러야 보여요
    private val cats = listOf("best", "live", "myth", "future", "najeon", "animal", "travel", "scenery")
    private val moreCats = listOf("flower", "space", "pattern", "people", "env")
    private var catsOpen = false
    private val styles = listOf("all", "photo", "art", "najeon", "anime")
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
        Renderer.load(this)
        phrase = Phrases.random(this)
        takeExtras(intent)
        clearOldReminder()   // 3.3에서 켜 둔 매일 알림이 있으면 끄기 (알림 기능은 뺐어요)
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
        Renderer.load(this)                           // 설정에서 문구 자리·크기를 바꿨을 수 있어요
        val preview = pendingPreview
        pendingPreview = null
        phrase = preview ?: Phrases.random(this, phrase)
        // 보관함·내 문장에서 고르고 돌아오면 오늘 탭 미리보기로 (적용 버튼이 바로 아래에 있어요)
        if (preview != null || pendingApply) goTab(TAB_TODAY)
        pendingApply = false
        build()
        RemoteWalls.sync(this, force = false) { thumbs.evictAll(); build() }   // 다시 열었을 때도 새 배경 받기
        // 처음으로 배경을 적용하고 돌아왔으면 아침 알림을 받을지 한 번만 물어요
        val pending = Prefs.applyPending(this)
        val since = System.currentTimeMillis() - pending
        if (pending > 0 && since < 2500L) {
            // 휴대폰에 따라 배경화면 설정 화면이 따로 열리면서 이 화면이 잠깐 먼저 보여요.
            // 아직 설정하는 중이니 결과를 묻지 않고 기다려요.
        } else if (pending > 0) {
            Prefs.setApplyPending(this, 0L)
            if (since < 30 * 60_000L) checkApplied(0)
        } else if (Prefs.pickStamp(this) > 0 && !Morning.asked(this)) askMorning()
        Community.countNewComments(this) { n ->
            if (n != newComments) {
                newComments = n
                if (tab == TAB_SHARE) build()
            }
        }
    }

    /** 탭 옮기기: 지금 탭을 기억해 두었다가 뒤로가기로 돌아와요 */
    private fun goTab(t: String) {
        if (t == tab) return
        tabHistory.addLast(tab)
        while (tabHistory.size > 10) tabHistory.removeFirst()
        tab = t
        build()
    }

    /** 뒤로가기: 앞에 보던 탭으로 하나씩 → 오늘 탭 → 오늘 탭에서 2초 안에 한 번 더 누르면 나가요 */
    override fun onBackPressed() {
        val prev = tabHistory.removeLastOrNull()
        if (prev != null) {
            tab = prev
            build()
            return
        }
        if (tab != TAB_TODAY) {
            tab = TAB_TODAY
            build()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastBackAt < 2000) {
            super.onBackPressed()
        } else {
            lastBackAt = now
            toast(s("backAgain"))
        }
    }

    // ---------------- 화면 ----------------

    override fun onPause() {
        super.onPause()
        stopTodayVideo()
    }

    private var scrollView: ScrollView? = null
    private var builtTab: String? = null

    private fun build() {
        stopTodayVideo()
        // 같은 탭을 다시 그릴 땐(새 배경 받기·미리보기 닫기 등) 보던 위치 그대로. 탭을 바꿀 때만 맨 위로
        val keepY = if (builtTab == tab) scrollView?.scrollY ?: 0 else 0
        builtTab = tab
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        val scroll = ScrollView(this)
        scrollView = scroll
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(24))
        }
        // 미리보기 창을 닫을 때 안쪽 칸으로 초점이 가면서 맨 위로 굴러가지 않게
        col.isFocusableInTouchMode = true
        col.descendantFocusability = android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS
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
        if (keepY > 0) restoreScroll(scroll, keepY)
    }

    /** 다시 그린 목록을 보던 위치로. 목록 높이가 정해진 다음(첫 배치 뒤)에 옮겨야 맨 위로 튀지 않아요 */
    private fun restoreScroll(scroll: ScrollView, y: Int) {
        scroll.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, orr: Int, ob: Int) {
                scroll.removeOnLayoutChangeListener(this)
                scroll.scrollTo(0, y)
            }
        })
    }

    /** 아래 탭 4개 (안드로이드 가이드: 같은 단계 화면 3~5개는 아래 내비게이션 바) */
    private fun navBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(0, dp(6), 0, dp(8))
        }
        listOf(TAB_TODAY to R.drawable.ic_tab_today, TAB_BG to R.drawable.ic_tab_bg,
            TAB_PHRASE to R.drawable.ic_tab_phrase, TAB_SHARE to R.drawable.ic_tab_share).forEach { (key, icon) ->
            val on = key == tab
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = dp(52)
                contentDescription = s("tab_$key")
                setOnClickListener {
                    goTab(key)
                }
            }
            // 이모지 대신 아이콘 그림 (폰마다 모양이 같아요). 고른 탭은 초록, 나머지는 회색
            item.addView(ImageView(this).apply {
                setImageResource(icon)
                setColorFilter(if (on) ACCENT else MUTED)
            }, LinearLayout.LayoutParams(dp(24), dp(24)))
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

    /** 오늘 탭 미리보기에서 움직이는 배경을 반복 재생 (소리 없이, 칸에 꽉 차게) */
    private var todayPlayer: MediaPlayer? = null

    private fun stopTodayVideo() {
        try { todayPlayer?.release() } catch (e: Exception) {}
        todayPlayer = null
    }

    private fun playTodayVideo(videoView: TextureView, image: ImageView, file: java.io.File) {
        val shownPhrase = phrase
        fun fit(vw: Int, vh: Int) {
            val w = videoView.width.toFloat(); val h = videoView.height.toFloat()
            if (vw <= 0 || vh <= 0 || w <= 0f || h <= 0f) return
            val va = vw.toFloat() / vh; val sa = w / h
            val m = Matrix()
            if (va > sa) m.setScale(va / sa, 1f, w / 2f, h / 2f) else m.setScale(1f, sa / va, w / 2f, h / 2f)
            videoView.setTransform(m)
        }
        fun start(st: SurfaceTexture) {
            stopTodayVideo()
            try {
                val surface = Surface(st)
                todayPlayer = MediaPlayer().apply {
                    setDataSource(file.path)
                    setSurface(surface)
                    isLooping = true
                    setVolume(0f, 0f)
                    setOnVideoSizeChangedListener { _, vw, vh -> fit(vw, vh) }
                    setOnPreparedListener { mp ->
                        if (todayPlayer !== mp) return@setOnPreparedListener
                        fit(mp.videoWidth, mp.videoHeight)
                        mp.start()
                        val bw = 540; val bh = 1170
                        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                        Renderer.drawPhrase(Canvas(bmp), bw.toFloat(), bh.toFloat(), shownPhrase)
                        image.setImageBitmap(bmp)
                    }
                    setOnErrorListener { _, _, _ -> true }
                    prepareAsync()
                }
                surface.release()
            } catch (e: Exception) {
                stopTodayVideo()
            }
        }
        videoView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(t: SurfaceTexture, w: Int, h: Int) { start(t) }
            override fun onSurfaceTextureSizeChanged(t: SurfaceTexture, w: Int, h: Int) {}
            override fun onSurfaceTextureDestroyed(t: SurfaceTexture): Boolean { stopTodayVideo(); return true }
            override fun onSurfaceTextureUpdated(t: SurfaceTexture) {}
        }
        videoView.surfaceTexture?.let { start(it) }
    }

    // ----- ① 오늘: 큰 미리보기 + 적용하기 버튼 하나 -----

    private fun todayTab(col: LinearLayout) {
        tabTitle(col, s("title"), iconButton("⚙️", s("descSettings")) {
            startActivityForResult(Intent(this, SettingsActivity::class.java), REQ_PICK)
        })
        col.addView(label(s("tag"), 13f, MUTED))

        // 처음 설치했으면 무료 배경 중 추천 그림을 먼저 골라 둬요 (3초 안에 바로 적용할 수 있게)
        if (!Prefs.hasBg(this) && RemoteWalls.bgs.isNotEmpty()) {
            val free = Backgrounds.all.filter { it.free && !it.video }
            (free.firstOrNull { it.best } ?: free.firstOrNull())?.let { Prefs.setBgId(this, it.id) }
        }
        // 잠금화면처럼 보이는 큰 미리보기. 누르면 다른 문장으로
        val bg = Backgrounds.byId(Prefs.bgId(this))
        val preview = ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(bg, 540, 1170, phrase))
            scaleType = ImageView.ScaleType.FIT_XY
            contentDescription = s("tapPreview")
            setOnClickListener { phrase = Phrases.random(this@MainActivity, phrase); build() }
        }
        // 그림 칸: 움직이는 배경이면 뒤에 영상을 깔고 그림 자리엔 문구만 남겨요 (받기 전에도 움직이는 모습을 볼 수 있게)
        val shot = FrameLayout(this).apply {
            background = rounded(Color.BLACK, dp(24).toFloat())
            setPadding(dp(5), dp(5), dp(5), dp(5))
            clipToOutline = true
        }
        // 숨겨 두면(INVISIBLE) 화면이 안 그려져서 영상 칸이 끝내 안 생겨요 → 보이게 두고 그림이 위를 덮게
        val videoView = TextureView(this)
        shot.addView(videoView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        shot.addView(preview, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        // 그림을 누르면 문장이 바뀐다는 작은 안내 (모르고 지나치지 않게)
        shot.addView(TextView(this).apply {
            text = s("tapHint")
            textSize = 11f
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = rounded(Color.parseColor("#66000000"), dp(10).toFloat())
            setOnClickListener { phrase = Phrases.random(this@MainActivity, phrase); build() }
        }, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { gravity = Gravity.TOP or Gravity.END; setMargins(0, dp(8), dp(8), 0) })
        val frame = LinearLayout(this).apply { gravity = Gravity.CENTER_HORIZONTAL }
        // 화면 높이에 맞춰요: 작은 폰에서도 적용 버튼이 첫 화면 안에 보이게 (260~420dp)
        val screenDp = (resources.displayMetrics.heightPixels / resources.displayMetrics.density).toInt()
        val shotH = dp((screenDp - 380).coerceIn(260, 420))
        frame.addView(shot, LinearLayout.LayoutParams((shotH - dp(10)) * 540 / 1170 + dp(10), shotH))
        col.addView(frame, full(top = 14))
        val bgLine = label("", 13f, MUTED).apply { gravity = Gravity.CENTER }
        fun bgLineText() = s("nowBgShort").format(bg.name(lang)) +
            (if (bg.video) "\n" + (if (RemoteWalls.videoFile(this, bg.id) == null) s("liveLoading") else s("liveNote")) else "")
        bgLine.text = bgLineText()
        col.addView(bgLine, full(top = 6))
        if (bg.video) {
            val f = RemoteWalls.videoFile(this, bg.id)
            if (f != null) playTodayVideo(videoView, preview, f)
            else RemoteWalls.fetchVideo(this, bg.id) { ok ->   // 다 받으면 바로 움직이게
                if (ok && tab == TAB_TODAY && Prefs.bgId(this) == bg.id) build()
            }
        }

        // 담기·다른 문장·배경 바꾸기 버튼은 뺐어요: 그림을 누르면 다른 문장, 배경은 배경 탭, 담기는 문장 탭에서

        // 누르는 큰 버튼은 이거 하나 (금색). 받은 배경이면 광고 없이, 아니면 광고 AD_GOAL번을 채워 받아요
        val bgId = bg.id
        if (Prefs.owns(this, bg)) {
            col.addView(button(s("applyFree"), GOLD) { applyLiveWallpaper(phrase) }, full(top = 16))
            col.addView(label(s(if (bgId in Prefs.saved(this)) "ownedNote" else "freeNote"), 13f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 6))
        } else {
            val p = Prefs.adProgress(this, bgId)
            col.addView(button(s("live"), GOLD) { watchAdForBg(bgId) }, full(top = 16))
            val goal = Prefs.adGoal(bgId)
            col.addView(label(s("adNote").format(goal), 13f, MUTED).apply { gravity = Gravity.CENTER }, full(top = 6))
            if (goal > 1) col.addView(label("●".repeat(p) + "○".repeat(goal - p) + "  $p/$goal", 15f, GOLD, bold = true)
                .apply { gravity = Gravity.CENTER }, full(top = 2))
        }

        // 금색 버튼 아래 작은 버튼 두 개: 다른 배경 보기 · 친구에게 보내기
        val twoBtns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        twoBtns.addView(smallButton(s("otherBg"), INK) { goTab(TAB_BG) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { rightMargin = dp(5) })
        twoBtns.addView(smallButton(s("shareCard"), ACCENT) { shareCard(bg) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { leftMargin = dp(5) })
        col.addView(twoBtns, full(top = 10))
        if (!isOurWallpaper()) col.addView(label(s("helpLink"), 12f, MUTED).apply {
            gravity = Gravity.CENTER
            paintFlags = paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
            minHeight = dp(40)
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle(s("helpTitle")).setMessage(s("helpBody"))
                    .setPositiveButton(s("ok"), null).show()
            }
        }, full(top = 2))

        // 오늘 감사 한 줄 → 문장 탭 입력창
        col.addView(rowCard(s("writeToday"), s("go")) { focusWrite = true; goTab(TAB_PHRASE) }, full(top = 16))

        // 나눔 소식 한 줄 (광고를 보면 기부된다는 말은 쓰지 않아요)
        val who = Donation.recipient(lang)
        col.addView(label(if (who.isBlank()) s("shareLineSoon") else s("shareLine").format(who), 13f, ACCENT).apply {
            gravity = Gravity.CENTER
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            minHeight = dp(48)
            setOnClickListener { goTab(TAB_SHARE) }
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
        var selectedChip: View? = null
        if (bgCat in moreCats) catsOpen = true
        val shownCats = (if (catsOpen) cats + moreCats else cats).filter { Backgrounds.inTopic(it).isNotEmpty() }
        shownCats.forEach { key ->
            val chip = catChip(key)
            if (key == bgCat) selectedChip = chip
            chips.addView(chip, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(6) })
        }
        if (!catsOpen && moreCats.any { Backgrounds.inTopic(it).isNotEmpty() }) {
            chips.addView(catChip("more").apply {
                setTextColor(MUTED)
                setOnClickListener { catsOpen = true; build() }
            }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(6) })
        }
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        }
        col.addView(chipScroll, full(top = 12))
        // 화면을 다시 그려도 고른 칩이 보이게, 그 칩이 가운데쯤 오도록 칩 줄을 옮겨요
        chipScroll.post {
            val c = selectedChip ?: return@post
            chipScroll.scrollTo((c.left - (chipScroll.width - c.width) / 2).coerceAtLeast(0), 0)
        }

        // 화풍 줄: 이 주제 안에 있는 화풍만 보여요 (하나뿐이면 줄을 숨겨요)
        val inTopic = Backgrounds.inTopic(bgCat)
        val shownStyles = styles.filter { it == "all" || inTopic.any { b -> b.style == it } }
        if (bgStyle !in shownStyles) bgStyle = "all"
        if (shownStyles.size > 2) {
            val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            shownStyles.forEach { key -> styleRow.addView(styleChip(key), LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(4) }) }
            col.addView(HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(styleRow)
            }, full(top = 6))
        }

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
        val items = Backgrounds.inTopic(bgCat, bgStyle).let { list ->
            if (bgCat == "best" && counts != null) list.sortedByDescending { counts[it.id] ?: 0 } else list
        }
        if (bgCat == "best" && counts != null) col.addView(label("⭐ " + s("bestSort"), 13f, ACCENT, bold = true), full(top = 10))
        if (items.isEmpty()) {
            col.addView(label(s("soon"), 16f, MUTED), full(top = 20))
            return
        }
        val current = Prefs.bgId(this)
        items.chunked(2).forEachIndexed { r, rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { i, b ->
                row.addView(bgCell(b, b.id == current, saved.contains(b.id), items, r * 2 + i), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply {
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
                bgStyle = "all"
                build()
            }
        }
    }

    /** 화풍 줄의 작은 글자 버튼 (고른 것만 초록 글씨에 밑줄 느낌의 연한 바탕) */
    private fun styleChip(key: String) = TextView(this).apply {
        text = s("style_" + key)
        textSize = 13f
        gravity = Gravity.CENTER
        minHeight = dp(36)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        val on = key == bgStyle
        setTextColor(if (on) ACCENT else MUTED)
        if (on) { typeface = Typeface.DEFAULT_BOLD; background = rounded(Color.parseColor("#E3EEE8"), dp(14).toFloat()) }
        setOnClickListener {
            if (bgStyle != key) {
                bgStyle = key
                build()
            }
        }
    }

    private fun thumbOf(b: Bg): Bitmap {
        val key = b.id + (if (RemoteWalls.ready(b.id)) ":r" else ":w")
        thumbs.get(key)?.let { return it }
        return Renderer.bitmap(b, 240, 520, null).also { thumbs.put(key, it) }
    }

    /** 배경 한 장: 누르면 그 자리에서 크게 미리 보기 (옆으로 넘겨 보며 고를 수 있어요) */
    private fun bgCell(b: Bg, isCurrent: Boolean, inBox: Boolean, list: List<Bg>, index: Int): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val frame = FrameLayout(this)
        frame.addView(ImageView(this).apply {
            setImageBitmap(thumbOf(b))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(if (isCurrent) ACCENT else Color.TRANSPARENT, dp(16).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            contentDescription = b.name(lang)
            setOnClickListener { showBigPreview(list, index) }
        }, FrameLayout.LayoutParams(MATCH_PARENT, dp(300)))
        if (b.video) {   // 움직이는 배경 표시
            frame.addView(TextView(this).apply {
                text = "🎬"
                textSize = 12f
                gravity = Gravity.CENTER
                background = rounded(Color.parseColor("#CCFFFFFF"), dp(12).toFloat())
            }, FrameLayout.LayoutParams(dp(24), dp(24)).apply { gravity = Gravity.TOP or Gravity.START; setMargins(dp(8), dp(8), 0, 0) })
        }
        box.addView(frame, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        val mark = if (isCurrent) "● " else if (inBox) "✓ " else if (b.free) s("freeMark") + " · " else ""
        box.addView(label(mark + (if (b.video) "🎬 " else "") + b.name(lang), 13f, if (isCurrent) ACCENT else INK, bold = isCurrent).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(4), 0, dp(4), 0)
        }, full(top = 4))
        return box
    }

    /** 배경을 누르면 뜨는 큰 미리보기 (지금 문장을 얹어서). ‹ › 로 옆 배경을 넘겨 보고, 마음에 들면 "이 배경으로 하기" */
    private fun showBigPreview(list: List<Bg>, start: Int) {
        if (list.isEmpty()) return
        var i = start.coerceIn(0, list.size - 1)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(20), dp(12), dp(12))
        }
        val screenDp = (resources.displayMetrics.heightPixels / resources.displayMetrics.density).toInt()
        val imgH = (screenDp - 280).coerceIn(300, 433)
        // 그림 칸: 영상(움직이는 배경일 때) 위에 그림을 겹쳐요. 영상이 나오면 그림엔 문구만 남겨요
        val frame = FrameLayout(this).apply {
            background = rounded(Color.BLACK, dp(20).toFloat())
            setPadding(dp(4), dp(4), dp(4), dp(4))
            clipToOutline = true
        }
        val videoView = TextureView(this)
        val image = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        frame.addView(videoView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        frame.addView(image, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        var player: MediaPlayer? = null
        var playingId: String? = null
        fun stopVideo() {
            try { player?.release() } catch (e: Exception) {}
            player = null
            playingId = null
            videoView.visibility = View.INVISIBLE
        }
        /** 영상을 칸에 꽉 차게 (넘치는 쪽은 가운데 맞춰 잘라요) */
        fun fitVideo(vw: Int, vh: Int) {
            val w = videoView.width.toFloat(); val h = videoView.height.toFloat()
            if (vw <= 0 || vh <= 0 || w <= 0f || h <= 0f) return
            val va = vw.toFloat() / vh; val sa = w / h
            val m = Matrix()
            if (va > sa) m.setScale(va / sa, 1f, w / 2f, h / 2f) else m.setScale(1f, sa / va, w / 2f, h / 2f)
            videoView.setTransform(m)
        }
        fun playVideo(b: Bg, file: java.io.File) {
            val st = videoView.surfaceTexture
            if (st == null) {   // 칸이 아직 화면에 안 붙었으면 붙은 다음에
                videoView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(t: SurfaceTexture, w: Int, h: Int) { if (playingId == b.id) { playingId = null; playVideo(b, file) } }
                    override fun onSurfaceTextureSizeChanged(t: SurfaceTexture, w: Int, h: Int) {}
                    override fun onSurfaceTextureDestroyed(t: SurfaceTexture) = true
                    override fun onSurfaceTextureUpdated(t: SurfaceTexture) {}
                }
                playingId = b.id
                return
            }
            stopVideo()
            playingId = b.id
            try {
                val surface = Surface(st)
                player = MediaPlayer().apply {
                    setDataSource(file.path)
                    setSurface(surface)
                    isLooping = true
                    setVolume(0f, 0f)
                    setOnVideoSizeChangedListener { _, vw, vh -> fitVideo(vw, vh) }
                    setOnPreparedListener { mp ->
                        if (playingId != b.id) return@setOnPreparedListener
                        fitVideo(mp.videoWidth, mp.videoHeight)
                        mp.start()
                        videoView.visibility = View.VISIBLE
                        // 영상 위엔 문구만
                        val bw = 400; val bh = 866
                        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                        Renderer.drawPhrase(Canvas(bmp), bw.toFloat(), bh.toFloat(), phrase)
                        image.setImageBitmap(bmp)
                        image.scaleType = ImageView.ScaleType.FIT_XY
                    }
                    setOnErrorListener { _, _, _ -> true }
                    prepareAsync()
                }
                surface.release()
            } catch (e: Exception) {
                stopVideo()
            }
        }
        var show: () -> Unit = {}
        fun arrow(t: String, desc: String, step: Int) = label(t, 30f, ACCENT, bold = true).apply {
            gravity = Gravity.CENTER
            contentDescription = desc
            setOnClickListener { if (list.size > 1) { i = (i + step + list.size) % list.size; show() } }
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(arrow("‹", s("prev"), -1), LinearLayout.LayoutParams(dp(44), dp(88)))
        row.addView(frame, LinearLayout.LayoutParams(dp(imgH * 200 / 433), dp(imgH)))
        row.addView(arrow("›", s("next"), 1), LinearLayout.LayoutParams(dp(44), dp(88)))
        box.addView(row)
        val name = label("", 16f, INK, bold = true).apply { gravity = Gravity.CENTER }
        box.addView(name, full(top = 10))
        val status = label("", 13f, MUTED).apply { gravity = Gravity.CENTER }
        box.addView(status, full(top = 2))
        val dialog = AlertDialog.Builder(this).setView(box).create()
        box.addView(button(s("pickThis"), GOLD) {
            dialog.dismiss()
            Prefs.setBgId(this, list[i].id)
            if (list[i].video) RemoteWalls.fetchVideo(this, list[i].id) {}   // 잠금화면에서 바로 움직이게 미리 받아 둬요
            goTab(TAB_TODAY)
        }, full(top = 10))
        dialog.setOnDismissListener { stopVideo() }
        show = {
            val b = list[i]
            stopVideo()
            image.scaleType = ImageView.ScaleType.FIT_CENTER
            image.setImageBitmap(Renderer.bitmap(b, 400, 866, phrase))
            if (b.video) {
                val f = RemoteWalls.videoFile(this, b.id)
                if (f != null) playVideo(b, f)
                else {
                    RemoteWalls.fetchVideo(this, b.id) { ok ->
                        if (ok && dialog.isShowing && list[i].id == b.id) show()   // 다 받았으면 다시 보여 주면서 재생
                    }
                }
            }
            // 아직 받지 않은 배경(무료도 아니고 광고도 안 본 것)은 큰 미리보기 캡처를 막아요.
            // 테스트용 앱(TEST_FREE)에서도 똑같이 막혀서 확인할 수 있어요.
            val locked = !b.free && b.id !in Prefs.saved(this)
            dialog.window?.let { w ->
                if (locked) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
            image.contentDescription = b.name(lang)
            name.text = b.name(lang)
            status.text = when {
                b.id in Prefs.saved(this) -> s("ownedNote")
                b.free || Prefs.TEST_FREE -> s("freeNote")
                else -> s("adNote").format(Prefs.adGoal(b.id))
            } + (if (list.size > 1) "  (${i + 1}/${list.size})" else "") +
                (if (b.video) "\n" + (if (RemoteWalls.videoFile(this, b.id) == null)
                    (if (b.videoKb > 0) s("liveSize").format(mb(b.videoKb)) + "\n" else "") + s("liveLoading") else s("liveNote")) else "")
        }
        show()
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
            if (Community.WRITE_OPEN || done) r.addView(label(if (done) s("sharedMark") else s("shareBtn"), 13f, if (done) MUTED else ACCENT, bold = true).apply {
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
    }

    /** 3.3에서 켜 둔 매일 알림 예약과 알림 채널을 지워요. 알림 기능은 3.3 뒤에 뺐어요 */
    /** 1234KB → "1.2MB" */
    private fun mb(kb: Int): String = if (kb < 1000) "${kb}KB" else String.format(java.util.Locale.US, "%.1fMB", kb / 1024f)

    /** 친구에게 보내기: 지금 배경 + 오늘 문장 + 맨 아래 작은 앱 이름을 그림 한 장으로 만들어 카톡·Zalo 등으로 보내요 */
    private fun shareCard(bg: Bg) {
        try {
            val w = 1080
            val h = 1920
            val bmp = Renderer.bitmap(bg, w, h, phrase)
            val c = Canvas(bmp)
            val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220, 255, 255, 255)
                textSize = w * 0.035f
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(6f, 0f, 0f, Color.argb(140, 0, 0, 0))
            }
            // 맨 아래 반투명 띠 위에 앱 이름 (카톡 미리보기에서도 보이게 조금 크게)
            c.drawRect(0f, h * 0.925f, w.toFloat(), h.toFloat(), android.graphics.Paint().apply { color = Color.argb(110, 0, 0, 0) })
            c.drawText("🌿 " + s("cardFooter"), w / 2f, h * 0.972f, tp)
            val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
            val file = java.io.File(dir, "gratitude_card.jpg")
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.share", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, s("shareText"))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, s("shareChooser")))
        } catch (e: Exception) {
            toast(s("shareFail2"))
        }
    }

    /** 첫 적용 뒤 한 번만: 아침 알림 받을지 묻기 (안드로이드 13부터는 알림 허용도 같이 물어요) */
    /** 지금 휴대폰 배경화면이 이 앱인지 */
    private fun isOurWallpaper(): Boolean = try {
        val wm = WallpaperManager.getInstance(this)
        val home = wm.wallpaperInfo?.packageName == packageName
        val lock = android.os.Build.VERSION.SDK_INT >= 34 &&
            wm.getWallpaperInfo(WallpaperManager.FLAG_LOCK)?.packageName == packageName
        home || lock
    } catch (e: Exception) { false }

    /** 설정 직후엔 휴대폰이 바뀐 배경을 늦게 알려 줄 때가 있어요 → 조금 기다리며 몇 번 더 확인해요 */
    private fun checkApplied(tries: Int) {
        if (isOurWallpaper() || tries >= 4) { afterApply(); return }
        window.decorView.postDelayed({ if (!isFinishing) checkApplied(tries + 1) }, 600L)
    }

    /** 배경화면 설정 화면에서 돌아왔을 때: 잘 됐으면 축하 + 친구에게 보내기, 안 됐으면 도움말 */
    private fun afterApply() {
        if (isOurWallpaper()) {
            AlertDialog.Builder(this)
                .setTitle(s("doneTitle"))
                .setMessage(s("doneBody"))
                .setPositiveButton(s("doneShare")) { _, _ -> shareCard(Backgrounds.byId(Prefs.bgId(this))) }
                .setNegativeButton(s("close"), null)
                .setOnDismissListener { if (!Morning.asked(this)) askMorning() }
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle(s("failTitle"))
                .setMessage(s("helpBody"))
                .setPositiveButton(s("retry")) { _, _ -> applyLiveWallpaper(phrase) }
                .setNegativeButton(s("close"), null)
                .show()
        }
    }

    private fun askMorning() {
        Morning.setAsked(this)
        AlertDialog.Builder(this)
            .setTitle(s("morningQ"))
            .setMessage(s("morningQSub"))
            .setPositiveButton(s("yesPlease")) { _, _ ->
                Morning.setOn(this, true)
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 9)
            }
            .setNegativeButton(s("noThanks"), null)
            .show()
    }

    private fun clearOldReminder() {
        val sp = getSharedPreferences("gratitude", MODE_PRIVATE)
        if (!sp.contains("reminder_on")) return
        sp.edit().remove("reminder_on").apply()
        val old = Intent().setComponent(ComponentName(packageName, "com.lien.gratitudewall.ReminderReceiver"))
        PendingIntent.getBroadcast(this, 0, old, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            (getSystemService(ALARM_SERVICE) as? AlarmManager)?.cancel(it)
            it.cancel()
        }
        (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.deleteNotificationChannel("daily_gratitude")
    }

    // ----- ④ 나눔: 기부 현황 + 이번 주 공감 1위 + 공감 게시판 -----

    private fun shareTab(col: LinearLayout) {
        tabTitle(col, s("tab_share"))
        // 기부처나 기부 금액이 아직 없으면 빈 카드("곧 공개돼요")는 숨기고 공감 게시판부터 보여 줘요
        val hasDonation = Donation.TOTAL_KRW > 0 || Donation.recipient(lang).isNotBlank()
        if (hasDonation) {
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
        }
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
            // 테스트 버전: 광고가 없으면 한 번 본 것으로 쳐요. 출시 버전: 보상 없이 다시 시도하게 해요
            toast(s(if (isTestAds) "adFail" else "adFailLive"))
            if (isTestAds) reward()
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
                    reward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                loadAd()
                toast(s(if (isTestAds) "adFail" else "adFailLive"))
                if (isTestAds) reward()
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

    /** 광고 한 번 끝까지 보면 한 칸. 칸을 다 채우면 (일반 2칸, 움직이는 배경 3칸) 그 배경을 받아 보관함에 담고 바로 적용 화면으로 */
    private fun watchAdForBg(bgId: String) {
        withRewardedAd("live") {
            if (Prefs.addAdStep(this, bgId)) {
                toast(s("unlocked"))
                applyLiveWallpaper(phrase)
            } else {
                val p = Prefs.adProgress(this, bgId)
                val goal = Prefs.adGoal(bgId)
                toast(s("adStep").format(p, goal, goal - p))
            }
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

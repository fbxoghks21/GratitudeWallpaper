package com.lien.gratitudewall

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * 기부 현황: 앱이 실제로 기부한 금액, 이번 달 기부처, 지난달 기부와 영수증, 이번 주 감사왕(공감 순).
 * 광고를 몇 번 봤는지는 어디에도 보여 주지 않아요.
 */
class DonationActivity : Activity() {

    companion object {
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val LINE = Color.parseColor("#E3DDD0")
        private val SEA = Color.parseColor("#E3EEF0")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "title" to "기부 현황",
            "sub" to "이 앱은 매달 수익의 일부를 기부해요",
            "subSoon" to "이 앱은 수익의 일부를 기부하려고 준비하고 있어요",
            "total" to "이 앱이 지금까지 기부한 금액",
            "totalSoon" to "첫 기부 뒤에 공개돼요",
            "totalNote" to "매달 실제로 기부한 금액만 더해요",
            "recipient" to "🌊 이번 달 기부처",
            "recipientSoon" to "기부처는 곧 정해져요",
            "storySoon" to "어떤 곳인지 정해지면 여기에서 소개할게요",
            "lastMonth" to "지난달 실제 기부",
            "lastSoon" to "아직 기부 기록이 없어요",
            "receipt" to "영수증 보기 ›",
            "receiptSoon" to "영수증은 첫 기부 뒤에 올라와요",
            "king" to "🏆 이번 주 공감 순위",
            "kingSub" to "공감을 많이 받은 순서예요. 이름 없이 보여요.",
            "kingEmpty" to "이번 주에는 아직 공감 받은 글이 없어요",
            "loading" to "불러오는 중…",
            "fail" to "연결하지 못했어요. 인터넷을 확인해 주세요.",
            "likes" to "공감 %d",
            "me" to "나의 이번 주 공감: %d",
            "meNone" to "공감 게시판에 감사를 나누면 여기에 내 공감 수가 보여요",
            "rank" to "%d위",
            "board" to "💬 공감 게시판 가기 ›"
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "title" to "Quyên góp",
            "sub" to "Ứng dụng này quyên góp một phần doanh thu mỗi tháng",
            "subSoon" to "Ứng dụng đang chuẩn bị quyên góp một phần doanh thu",
            "total" to "Số tiền ứng dụng đã quyên góp",
            "totalSoon" to "Sẽ công khai sau lần quyên góp đầu tiên",
            "totalNote" to "Chỉ cộng số tiền đã thực sự quyên góp mỗi tháng",
            "recipient" to "🌊 Nơi nhận tháng này",
            "recipientSoon" to "Nơi nhận sẽ sớm được chọn",
            "storySoon" to "Khi chọn xong, chúng tôi sẽ giới thiệu tại đây",
            "lastMonth" to "Đã quyên góp tháng trước",
            "lastSoon" to "Chưa có lần quyên góp nào",
            "receipt" to "Xem biên nhận ›",
            "receiptSoon" to "Biên nhận sẽ có sau lần quyên góp đầu tiên",
            "king" to "🏆 Xếp hạng tim tuần này",
            "kingSub" to "Xếp theo số tim nhận được. Không hiện tên.",
            "kingEmpty" to "Tuần này chưa có bài nào được thả tim",
            "loading" to "Đang tải…",
            "fail" to "Không kết nối được. Vui lòng kiểm tra Internet.",
            "likes" to "%d tim",
            "me" to "Tim của tôi tuần này: %d",
            "meNone" to "Chia sẻ lời biết ơn trên bảng đồng cảm để thấy số tim của bạn ở đây",
            "rank" to "Hạng %d",
            "board" to "💬 Đến bảng đồng cảm ›"
        )
    )

    private var lang = "ko"
    private var uid: String? = null
    private var posts: List<Community.Post>? = null
    private var loading = true

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius
        if (stroke > 0) setStroke(stroke, strokeColor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        render()
        Community.ensureUser(this) { id ->
            uid = id
            Community.list(this, lang, 0) { list ->
                loading = false
                posts = list
                render()
            }
        }
    }

    private fun render() {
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
        col.addView(text(s(if (Donation.TOTAL_KRW > 0) "sub" else "subSoon"), 13f, MUTED), lp(top = 6))

        // 지금까지 기부한 금액 (실제로 기부한 것만)
        val total = card(Color.WHITE)
        total.addView(text(s("total"), 13f, MUTED))
        total.addView(text(if (Donation.TOTAL_KRW > 0) Donation.won(Donation.TOTAL_KRW) else s("totalSoon"),
            if (Donation.TOTAL_KRW > 0) 30f else 18f, ACCENT, bold = true), lp(top = 4))
        total.addView(text(s("totalNote"), 12f, MUTED), lp(top = 6))
        col.addView(total, lp(top = 18))

        // 이번 달 기부처
        val who = card(SEA)
        who.addView(text(s("recipient"), 13f, MUTED))
        val name = Donation.recipient(lang)
        who.addView(text(name.ifBlank { s("recipientSoon") }, 18f, INK, bold = true).apply { maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END }, lp(top = 4))
        who.addView(text(Donation.story(lang).ifBlank { s("storySoon") }, 14f, INK).apply { setLineSpacing(0f, 1.2f) }, lp(top = 6))
        col.addView(who, lp(top = 12))

        // 지난달 실제 기부 + 영수증
        val last = card(Color.WHITE)
        val lastLabel = Donation.lastMonthLabel(lang)
        last.addView(text(s("lastMonth") + if (lastLabel.isNotBlank()) " · $lastLabel" else "", 13f, MUTED))
        last.addView(text(if (Donation.LAST_MONTH_KRW > 0) Donation.won(Donation.LAST_MONTH_KRW) else s("lastSoon"), 18f, INK, bold = true), lp(top = 4))
        val hasReceipt = Donation.RECEIPT_URL.startsWith("https://")
        last.addView(text(if (hasReceipt) s("receipt") else s("receiptSoon"), 14f, if (hasReceipt) ACCENT else MUTED, bold = hasReceipt).apply {
            setPadding(0, dp(10), 0, dp(2))
            if (hasReceipt) setOnClickListener {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Donation.RECEIPT_URL))) } catch (e: Exception) {}
            }
        })
        col.addView(last, lp(top = 12))

        // 이번 주 감사왕: 광고가 아니라 공감 수로만 뽑아요
        col.addView(text(s("king"), 17f, INK, bold = true), lp(top = 26))
        col.addView(text(s("kingSub"), 12f, MUTED), lp(top = 4))
        val list = posts
        when {
            loading -> col.addView(text(s("loading"), 14f, MUTED), lp(top = 12))
            list == null -> col.addView(text(s("fail"), 14f, MUTED), lp(top = 12))
            else -> {
                val top = list.filter { it.likes >= 1 }.take(3)
                if (top.isEmpty()) col.addView(text(s("kingEmpty"), 14f, MUTED), lp(top = 12))
                top.forEachIndexed { i, p -> col.addView(kingRow(i + 1, p), lp(top = 8)) }
                val mine = list.filter { uid != null && it.uid == uid }
                col.addView(text(if (mine.isEmpty()) s("meNone") else s("me").format(mine.sumOf { it.likes }.toInt()),
                    13f, if (mine.isEmpty()) MUTED else ACCENT, bold = mine.isNotEmpty()), lp(top = 12))
            }
        }
        col.addView(text(s("board"), 14f, ACCENT, bold = true).apply {
            setPadding(0, dp(14), 0, dp(4))
            setOnClickListener { startActivity(Intent(this@DonationActivity, BoardActivity::class.java)) }
        })

        setContentView(root)
    }

    private fun kingRow(rank: Int, p: Community.Post): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.WHITE, dp(14).toFloat(), dp(1), LINE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        row.addView(text(s("rank").format(rank), 13f, if (rank == 1) GOLD else MUTED, bold = true), LinearLayout.LayoutParams(dp(44), WRAP_CONTENT))
        row.addView(text(p.text, 15f, INK).apply {
            typeface = Typeface.SERIF
            maxLines = 3
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(text(s("likes").format(p.likes.toInt()), 12f, MUTED).apply { setPadding(dp(8), 0, 0, 0) })
        return row
    }

    private fun card(color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(color, dp(16).toFloat(), if (color == Color.WHITE) dp(1) else 0, LINE)
        setPadding(dp(18), dp(16), dp(18), dp(16))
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

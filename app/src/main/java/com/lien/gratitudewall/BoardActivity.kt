package com.lien.gratitudewall

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** 공감 게시판: 이번 주 글에 공감 ❤️, 지난주 결과 🏆 */
class BoardActivity : Activity() {

    companion object {
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val GOLD = Color.parseColor("#C08A3E")
        private val BG = Color.parseColor("#F4F1EA")
        private val CARD = Color.WHITE
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val RED = Color.parseColor("#C0392B")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "title" to "공감 게시판",
            "back" to "← 돌아가기",
            "info" to "🏆 매주 월요일, 지난주 공감을 가장 많이 받은 감사글 1~3위가 공감글로 뽑혀 모두의 배경화면 문장이 돼요.",
            "thisWeek" to "이번 주",
            "lastWeek" to "지난주 결과",
            "hint" to "오늘 감사한 일을 나눠 주세요 (80자)",
            "post" to "올리기",
            "posted" to "올렸어요! 공감을 많이 받으면 다음 주 배경화면에 올라가요",
            "empty" to "아직 글이 없어요. 첫 감사를 나눠 주세요!",
            "emptyLast" to "지난주에는 글이 없었어요.",
            "loading" to "불러오는 중…",
            "fail" to "연결하지 못했어요. 인터넷을 확인해 주세요.",
            "report" to "신고",
            "reportQ" to "이 글을 신고할까요? 신고가 3번 쌓이면 숨겨져요.",
            "yes" to "신고",
            "no" to "취소",
            "reported" to "신고했어요",
            "winner" to "🏆 공감글로 뽑혔어요",
            "mine" to "내 글",
            "comment" to "💬 %d",
            "newC" to " · 새 댓글 %d",
            "p_empty" to "내용을 입력해 주세요",
            "p_long" to "80자까지 쓸 수 있어요",
            "p_bad" to "다른 사람이 불편할 수 있는 표현이 있어요",
            "p_private" to "전화번호·링크 같은 개인정보는 올릴 수 없어요",
            "soon" to "✍️ 글쓰기는 곧 열려요. 지금은 감사글을 읽고 ❤️ 공감할 수 있어요.",
            "emptyRO" to "아직 글이 없어요. 글쓰기가 열리면 알려 드릴게요."
        ),
        "vi" to mapOf(
            "title" to "Bảng đồng cảm",
            "back" to "← Quay lại",
            "info" to "🏆 Mỗi thứ Hai, 3 lời biết ơn được thả tim nhiều nhất tuần trước sẽ trở thành câu trên hình nền của mọi người.",
            "thisWeek" to "Tuần này",
            "lastWeek" to "Kết quả tuần trước",
            "hint" to "Chia sẻ điều bạn biết ơn hôm nay (80 ký tự)",
            "post" to "Đăng",
            "posted" to "Đã đăng! Nhiều tim sẽ được lên hình nền tuần sau",
            "empty" to "Chưa có bài nào. Hãy chia sẻ lời biết ơn đầu tiên!",
            "emptyLast" to "Tuần trước không có bài nào.",
            "loading" to "Đang tải…",
            "fail" to "Không kết nối được. Vui lòng kiểm tra Internet.",
            "report" to "Báo cáo",
            "reportQ" to "Báo cáo bài này? Bài bị báo cáo 3 lần sẽ bị ẩn.",
            "yes" to "Báo cáo",
            "no" to "Hủy",
            "reported" to "Đã báo cáo",
            "winner" to "🏆 Được chọn vào Top tim",
            "mine" to "Bài của tôi",
            "comment" to "💬 %d",
            "newC" to " · %d bình luận mới",
            "p_empty" to "Vui lòng nhập nội dung",
            "p_long" to "Tối đa 80 ký tự",
            "p_bad" to "Có từ ngữ có thể làm người khác khó chịu",
            "p_private" to "Không được đăng số điện thoại, đường link",
            "soon" to "✍️ Sắp mở chức năng viết bài. Hiện bạn có thể đọc và ❤️ thả tim.",
            "emptyRO" to "Chưa có bài nào. Chúng tôi sẽ báo khi mở chức năng viết bài."
        )
    )

    private var lang = "ko"
    private var tab = 0L            // 0 = 이번 주, 1 = 지난주
    private var uid: String? = null
    private var posts: List<Community.Post>? = null
    private var loading = true
    private var failed = false
    private var draft = ""

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        render()
        Community.ensureUser(this) { id ->
            uid = id
            load()
        }
    }

    override fun onResume() {
        super.onResume()
        if (uid != null && !loading) load()   // 댓글 보고 돌아오면 숫자 새로고침
    }

    private fun load() {
        loading = true
        failed = false
        render()
        Community.list(this, lang, tab) { list ->
            loading = false
            failed = list == null
            posts = list
            render()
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
        // 맨 위 안내 띠: 공감 1~3위 글은 모두의 배경화면 문구가 돼요
        col.addView(text(s("info"), 13f, INK, bold = true).apply {
            background = rounded(Color.parseColor("#FBEFC8"), dp(14).toFloat())
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setLineSpacing(0f, 1.15f)
        }, lp(top = 10))

        // 탭
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.addView(tabButton(s("thisWeek"), 0L))
        tabs.addView(tabButton(s("lastWeek"), 1L))
        col.addView(tabs, lp(top = 16, bottom = 8))

        // 글쓰기 (이번 주 탭에서만)
        if (tab == 0L && !Community.WRITE_OPEN) {
            col.addView(text(s("soon"), 13f, MUTED).apply {
                background = rounded(CARD, dp(14).toFloat())
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }, lp(top = 4, bottom = 8))
        }
        if (tab == 0L && Community.WRITE_OPEN) {
            val input = EditText(this).apply {
                hint = s("hint")
                textSize = 15f
                filters = arrayOf(InputFilter.LengthFilter(Community.MAX_LEN))
                setText(draft)
                addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                    override fun onTextChanged(c: CharSequence?, a: Int, b: Int, d: Int) {}
                    override fun afterTextChanged(e: Editable?) { draft = e?.toString() ?: "" }
                })
                background = rounded(CARD, dp(14).toFloat())
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            col.addView(input, lp(top = 4))
            col.addView(Button(this).apply {
                text = s("post")
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(ACCENT, dp(14).toFloat())
                setOnClickListener {
                    val v = input.text.toString().trim()
                    val p = Community.problem(v)
                    if (p != null) { toast(s("p_$p")); return@setOnClickListener }
                    isEnabled = false
                    Community.add(this@BoardActivity, lang, v) { ok ->
                        if (ok) {
                            draft = ""
                            toast(s("posted"))
                            load()
                        } else {
                            draft = v
                            isEnabled = true
                            toast(s("fail"))
                        }
                    }
                }
            }, lp(top = 8, bottom = 8))
        }

        // 목록
        val list = posts
        when {
            loading -> col.addView(text(s("loading"), 14f, MUTED), lp(top = 16))
            failed || list == null -> col.addView(text(s("fail"), 14f, RED), lp(top = 16))
            list.isEmpty() -> col.addView(text(if (tab == 0L) s(if (Community.WRITE_OPEN) "empty" else "emptyRO") else s("emptyLast"), 14f, MUTED), lp(top = 16))
            else -> list.forEachIndexed { i, p -> col.addView(card(p, tab == 1L && i < 3 && p.likes >= 1), lp(top = 10)) }
        }

        setContentView(root)
    }

    private fun card(p: Community.Post, winner: Boolean): LinearLayout {
        val liked = Prefs.marked(this, "like").contains(p.id)
        val reported = Prefs.marked(this, "report").contains(p.id)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(CARD, dp(16).toFloat())
            setPadding(dp(16), dp(14), dp(16), dp(10))
        }
        if (winner) box.addView(text(s("winner"), 12f, GOLD, bold = true), lp(bottom = 4))
        box.addView(text("🙏 ${p.text}", 16f, INK).apply { typeface = Typeface.SERIF })

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val heart = text((if (liked) "❤️ " else "🤍 ") + p.likes, 15f, if (liked) RED else MUTED, bold = true).apply {
            setPadding(0, dp(8), dp(16), dp(4))
            setOnClickListener {
                if (liked || tab != 0L) return@setOnClickListener
                Community.like(this@BoardActivity, p.id) { ok ->
                    Prefs.mark(this@BoardActivity, "like", p.id)   // 실패해도 이미 공감한 글일 가능성이 높아요
                    if (ok) posts = posts?.map { if (it.id == p.id) it.copy(likes = it.likes + 1) else it }
                    render()
                }
            }
        }
        row.addView(heart)
        val newC = if (p.uid == uid) (p.comments.toInt() - Prefs.seenComments(this, p.id)).coerceAtLeast(0) else 0
        row.addView(text(s("comment").format(p.comments) + (if (newC > 0) s("newC").format(newC) else ""), 15f, if (newC > 0) ACCENT else MUTED, bold = true).apply {
            setPadding(0, dp(8), dp(16), dp(4))
            setOnClickListener {
                startActivity(Intent(this@BoardActivity, CommentActivity::class.java)
                    .putExtra(CommentActivity.EXTRA_ID, p.id)
                    .putExtra(CommentActivity.EXTRA_TEXT, p.text))
            }
        })
        row.addView(LinearLayout(this), LinearLayout.LayoutParams(0, 1, 1f))
        if (p.uid == uid) {
            row.addView(text(s("mine"), 12f, ACCENT))
        } else if (!reported && tab == 0L) {
            row.addView(text(s("report"), 12f, MUTED).apply {
                setPadding(dp(12), dp(8), 0, dp(4))
                setOnClickListener {
                    AlertDialog.Builder(this@BoardActivity)
                        .setMessage(s("reportQ"))
                        .setPositiveButton(s("yes")) { _, _ ->
                            Community.report(this@BoardActivity, p.id) { _ ->
                                Prefs.mark(this@BoardActivity, "report", p.id)
                                toast(s("reported"))
                                render()
                            }
                        }
                        .setNegativeButton(s("no"), null)
                        .show()
                }
            })
        }
        box.addView(row)
        return box
    }

    private fun tabButton(t: String, which: Long) = text(t, 14f, if (tab == which) Color.WHITE else MUTED, bold = true).apply {
        background = rounded(if (tab == which) ACCENT else Color.TRANSPARENT, dp(20).toFloat())
        setPadding(dp(14), dp(8), dp(14), dp(8))
        setOnClickListener {
            if (tab != which) {
                tab = which
                posts = null
                load()
            }
        }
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

package com.lien.gratitudewall

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** 공감글 하나의 댓글 보기 · 쓰기 */
class CommentActivity : Activity() {

    companion object {
        const val EXTRA_ID = "post_id"
        const val EXTRA_TEXT = "post_text"
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val BG = Color.parseColor("#F4F1EA")
        private val CARD = Color.WHITE
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val RED = Color.parseColor("#C0392B")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "count" to "💬 댓글 %d",
            "hint" to "따뜻한 한마디를 남겨 주세요 (80자)",
            "send" to "등록",
            "empty" to "첫 댓글을 남겨 보세요. 글쓴이에게 큰 힘이 돼요!",
            "loading" to "불러오는 중…",
            "fail" to "연결하지 못했어요. 인터넷을 확인해 주세요.",
            "mine" to "내 댓글",
            "delete" to "삭제",
            "deleteQ" to "이 댓글을 지울까요?",
            "yes" to "삭제",
            "no" to "취소",
            "p_empty" to "내용을 입력해 주세요",
            "p_long" to "80자까지 쓸 수 있어요",
            "p_bad" to "다른 사람이 불편할 수 있는 표현이 있어요",
            "p_private" to "전화번호·링크 같은 개인정보는 올릴 수 없어요"
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "count" to "💬 Bình luận %d",
            "hint" to "Để lại một lời ấm áp (80 ký tự)",
            "send" to "Gửi",
            "empty" to "Hãy là người bình luận đầu tiên. Đó là động lực lớn cho người viết!",
            "loading" to "Đang tải…",
            "fail" to "Không kết nối được. Vui lòng kiểm tra Internet.",
            "mine" to "Của tôi",
            "delete" to "Xóa",
            "deleteQ" to "Xóa bình luận này?",
            "yes" to "Xóa",
            "no" to "Hủy",
            "p_empty" to "Vui lòng nhập nội dung",
            "p_long" to "Tối đa 80 ký tự",
            "p_bad" to "Có từ ngữ có thể làm người khác khó chịu",
            "p_private" to "Không được đăng số điện thoại, đường link"
        )
    )

    private var lang = "ko"
    private var postId = ""
    private var postText = ""
    private var uid: String? = null
    private var comments: List<Community.Comment>? = null
    private var loading = true
    private var failed = false
    private var draft = ""

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        postId = intent.getStringExtra(EXTRA_ID) ?: ""
        postText = intent.getStringExtra(EXTRA_TEXT) ?: ""
        render()
        Community.ensureUser(this) { id ->
            uid = id
            load()
        }
    }

    private fun load() {
        loading = true
        failed = false
        render()
        Community.comments(this, postId) { list ->
            loading = false
            failed = list == null
            comments = list
            if (list != null) Prefs.setSeenComments(this, postId, list.size)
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

        // 원글
        col.addView(text("🙏 " + postText, 18f, INK).apply {
            typeface = Typeface.SERIF
            background = rounded(CARD, dp(16).toFloat())
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }, lp())

        val list = comments
        col.addView(text(s("count").format(list?.size ?: 0), 15f, INK, bold = true), lp(top = 18, bottom = 6))

        when {
            loading -> col.addView(text(s("loading"), 14f, MUTED), lp(top = 8))
            failed || list == null -> col.addView(text(s("fail"), 14f, RED), lp(top = 8))
            list.isEmpty() -> col.addView(text(s("empty"), 14f, MUTED), lp(top = 8))
            else -> list.forEach { c -> col.addView(row(c), lp(top = 8)) }
        }

        // 쓰기 (출시 때는 닫아 둬요)
        if (Community.WRITE_OPEN) {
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
            col.addView(input, lp(top = 20))
            col.addView(Button(this).apply {
                text = s("send")
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(ACCENT, dp(14).toFloat())
                setOnClickListener {
                    val v = input.text.toString().trim()
                    val p = Community.problem(v)
                    if (p != null) { toast(s("p_$p")); return@setOnClickListener }
                    isEnabled = false
                    Community.addComment(this@CommentActivity, postId, v) { ok ->
                        if (ok) {
                            draft = ""
                            load()
                        } else {
                            isEnabled = true
                            toast(s("fail"))
                        }
                    }
                }
            }, lp(top = 8))
        }

        setContentView(root)
    }

    private fun row(c: Community.Comment): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(CARD, dp(14).toFloat())
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        box.addView(text(c.text, 15f, INK))
        if (c.uid == uid) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            r.addView(text(s("mine"), 12f, ACCENT))
            r.addView(LinearLayout(this), LinearLayout.LayoutParams(0, 1, 1f))
            r.addView(text(s("delete"), 12f, RED).apply {
                setOnClickListener {
                    AlertDialog.Builder(this@CommentActivity)
                        .setMessage(s("deleteQ"))
                        .setPositiveButton(s("yes")) { _, _ ->
                            Community.deleteComment(this@CommentActivity, postId, c.id) { load() }
                        }
                        .setNegativeButton(s("no"), null)
                        .show()
                }
            })
            box.addView(r, lp(top = 4))
        }
        return box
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

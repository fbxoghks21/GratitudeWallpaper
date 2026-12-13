package com.lien.gratitudewall

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * 내 문장: 마음에 드는 문구를 담아 두고 따로 보기
 * - 담은 문장: 담아 둔 문구 모아 보기, 이것만 화면에 띄우기
 * - 최근 본 문장: 잠금화면에 나왔던 문구에서 바로 담기
 * - 둘러보기: 종류별 전체 문구에서 담기
 */
class PhraseBoxActivity : Activity() {

    companion object {
        /** 문장 탭에서 열 때 처음 보여 줄 칸: saved / recent / browse */
        const val EXTRA_TAB = "tab"
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val RED = Color.parseColor("#C0392B")
        private val LINE = Color.parseColor("#E3DDD0")
        private val HEART = Color.parseColor("#D9534F")
        private const val PAGE = 40
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "title" to "♡ 내 문장",
            "sub" to "마음에 드는 문장을 ♡로 담아 두고 언제든 다시 보세요.",
            "tab_saved" to "담은 문장 %d",
            "tab_recent" to "최근 본 문장",
            "tab_browse" to "둘러보기",
            "onlyMine" to "담은 문장만 화면에 띄우기",
            "onlyMineSub" to "화면을 켤 때마다 담은 문장 중 하나가 나와요",
            "onlyNeed" to "2개 이상 담으면 켤 수 있어요",
            "emptySaved" to "아직 담은 문장이 없어요.\n‘최근 본 문장’이나 ‘둘러보기’에서 ♡를 눌러 담아 보세요.",
            "emptyRecent" to "아직 기록이 없어요.\n잠금화면에 나온 문장이 여기에 쌓여요.",
            "emptyBrowse" to "문장을 아직 받지 못했어요. 인터넷을 확인해 주세요.",
            "recentSub" to "잠금화면에 나왔던 문장이에요 (최근 30개)",
            "added" to "♥ 담았어요",
            "removed" to "담기를 취소했어요",
            "select" to "여러 개 고르기",
            "all" to "모두 고르기",
            "cancel" to "취소",
            "removeN" to "고른 %d개 빼기",
            "confirm" to "고른 %d개 문장을 뺄까요?",
            "yes" to "빼기",
            "no" to "취소",
            "more" to "더 보기 (%d개 남음)",
            "kind_gratitude" to "🙏 감사",
            "kind_comfort" to "🤗 위로",
            "kind_growth" to "💪 격려",
            "kind_quotes" to "📜 명언",
            "kind_mine" to "✍️ 나의 감사",
            "kind_winners" to "🏆 공감글",
            "emptyWinners" to "아직 뽑힌 글이 없어요.\n매주 월요일, 공감 게시판에서 공감을 가장 많이 받은 글 1~3위가 여기에 올라와요.",
            "preview" to "이 문장으로 미리보기 ›"
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "title" to "♡ Câu đã lưu",
            "sub" to "Nhấn ♡ để lưu câu bạn thích và xem lại bất cứ lúc nào.",
            "tab_saved" to "Đã lưu %d",
            "tab_recent" to "Vừa xem",
            "tab_browse" to "Khám phá",
            "onlyMine" to "Chỉ hiện câu đã lưu",
            "onlyMineSub" to "Mỗi lần mở màn hình sẽ hiện một câu đã lưu",
            "onlyNeed" to "Lưu từ 2 câu trở lên để bật",
            "emptySaved" to "Chưa có câu nào.\nHãy nhấn ♡ ở ‘Vừa xem’ hoặc ‘Khám phá’.",
            "emptyRecent" to "Chưa có.\nCác câu hiện trên màn hình khóa sẽ được ghi lại ở đây.",
            "emptyBrowse" to "Chưa tải được câu. Hãy kiểm tra Internet.",
            "recentSub" to "Các câu đã hiện trên màn hình khóa (30 câu gần nhất)",
            "added" to "♥ Đã lưu",
            "removed" to "Đã bỏ lưu",
            "select" to "Chọn nhiều",
            "all" to "Chọn tất cả",
            "cancel" to "Hủy",
            "removeN" to "Bỏ %d câu đã chọn",
            "confirm" to "Bỏ %d câu đã chọn?",
            "yes" to "Bỏ",
            "no" to "Hủy",
            "more" to "Xem thêm (còn %d)",
            "kind_gratitude" to "🙏 Biết ơn",
            "kind_comfort" to "🤗 An ủi",
            "kind_growth" to "💪 Động viên",
            "kind_quotes" to "📜 Danh ngôn",
            "kind_mine" to "✍️ Của tôi",
            "kind_winners" to "🏆 Top tim",
            "emptyWinners" to "Chưa có bài nào được chọn.\nMỗi thứ Hai, 3 bài được thả tim nhiều nhất trên bảng đồng cảm sẽ hiện ở đây.",
            "preview" to "Xem trước với câu này ›"
        )
    )

    private var lang = "ko"
    private var tab = "saved"
    private var browseKind = "gratitude"
    private var shown = PAGE
    private var selecting = false
    private val picked = linkedSetOf<String>()
    private var kindOf: Map<String, String> = emptyMap()
    private var savedSet: Set<String> = emptySet()
    private var scrollView: ScrollView? = null
    private var resetScroll = false

    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    private fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius
        if (stroke > 0) setStroke(stroke, strokeColor)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        buildKindMap()
        if (Prefs.savedPhrases(this).none { it.lang == lang }) tab = if (Prefs.recentPhrases(this).any { it.lang == lang }) "recent" else "browse"
        intent.getStringExtra(EXTRA_TAB)?.takeIf { it in listOf("saved", "recent", "browse") }?.let { tab = it }
        render()
    }

    override fun onBackPressed() {
        if (selecting) { selecting = false; picked.clear(); render() } else super.onBackPressed()
    }

    /** 문구 → 종류 (라벨 표시용) */
    private fun buildKindMap() {
        val m = HashMap<String, String>()
        listOf("gratitude", "comfort", "growth", "quotes").forEach { k ->
            Prefs.allPhrases(this, k, lang).forEach { m.putIfAbsent(it, k) }
        }
        Phrases.builtIn(lang).forEach { m.putIfAbsent(it, "gratitude") }
        Prefs.custom(this).forEach { m.putIfAbsent(it, "mine") }
        Prefs.winners(this, lang).forEach { m.putIfAbsent(it, "winners") }
        kindOf = m
    }

    private fun render() {
        // 다시 그려도 보던 위치 그대로 (탭·종류를 바꿀 때만 맨 위로)
        val keepY = if (resetScroll) 0 else (scrollView?.scrollY ?: 0)
        resetScroll = false
        val saved = Prefs.savedPhrases(this).filter { it.lang == lang }.map { it.text }
        savedSet = saved.toSet()
        picked.retainAll(savedSet)

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(BG) }
        val scroll = ScrollView(this)
        scrollView = scroll
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        col.addView(text(s("back"), 14f, ACCENT).apply {
            setPadding(0, dp(4), 0, dp(12))
            setOnClickListener { if (selecting) onBackPressed() else finish() }
        })
        col.addView(text(s("title"), 24f, ACCENT, bold = true))
        col.addView(text(s("sub"), 13f, MUTED), lp(top = 6, bottom = 12))

        // 탭
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("saved" to s("tab_saved").format(saved.size), "recent" to s("tab_recent"), "browse" to s("tab_browse")).forEach { (k, label) ->
            tabs.addView(tabChip(label, tab == k) {
                tab = k; selecting = false; picked.clear(); shown = PAGE; resetScroll = true; render()
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        col.addView(tabs, lp(bottom = 12))

        when (tab) {
            "saved" -> renderSaved(col, saved)
            "recent" -> renderRecent(col)
            else -> renderBrowse(col)
        }

        if (selecting && tab == "saved") {
            root.addView(TextView(this).apply {
                text = s("removeN").format(picked.size)
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = rounded(if (picked.isEmpty()) Color.parseColor("#D9A49D") else RED, dp(14).toFloat())
                setOnClickListener { confirmRemove() }
            }, LinearLayout.LayoutParams(MATCH_PARENT, dp(54)).apply { setMargins(dp(16), dp(8), dp(16), dp(16)) })
        }
        setContentView(root)
        if (keepY > 0) scroll.post { scroll.scrollTo(0, keepY) }
    }

    private fun renderSaved(col: LinearLayout, saved: List<String>) {
        // 담은 문장만 띄우기
        val can = saved.size >= 2
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.parseColor("#E4EFEA"), dp(12).toFloat())
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        box.addView(Switch(this).apply {
            text = s("onlyMine")
            textSize = 15f
            setTextColor(INK)
            isEnabled = can
            isChecked = can && Prefs.phraseSavedOnly(this@PhraseBoxActivity)
            setOnCheckedChangeListener { _, on -> Prefs.setPhraseSavedOnly(this@PhraseBoxActivity, on) }
        })
        box.addView(text(if (can) s("onlyMineSub") else s("onlyNeed"), 12f, MUTED), lp(top = 2))
        col.addView(box, lp(bottom = 12))

        if (saved.isEmpty()) {
            col.addView(text(s("emptySaved"), 14f, MUTED), lp(top = 16))
            return
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (!selecting) {
            bar.addView(chip(s("select")) { selecting = true; render() })
        } else {
            bar.addView(chip(s("all")) {
                if (picked.size == saved.size) picked.clear() else picked.addAll(saved)
                render()
            })
            bar.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
            bar.addView(chip(s("cancel")) { selecting = false; picked.clear(); render() })
        }
        col.addView(bar, lp(bottom = 4))
        saved.forEach { col.addView(card(it, selectable = true), lp(top = 8)) }
    }

    private fun renderRecent(col: LinearLayout) {
        val list = Prefs.recentPhrases(this).filter { it.lang == lang }.map { it.text }
        if (list.isEmpty()) {
            col.addView(text(s("emptyRecent"), 14f, MUTED), lp(top = 16))
            return
        }
        col.addView(text(s("recentSub"), 12f, MUTED), lp(bottom = 4))
        list.forEach { col.addView(card(it, selectable = false), lp(top = 8)) }
    }

    private fun renderBrowse(col: LinearLayout) {
        val kinds = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("gratitude", "comfort", "growth", "quotes", "winners").forEach { k ->
            kinds.addView(tabChip(s("kind_$k"), browseKind == k, small = true) {
                browseKind = k; shown = PAGE; resetScroll = true; render()
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        col.addView(kinds, lp(bottom = 4))
        // 문구 파일을 아직 못 받았으면(첫 실행·인터넷 없음) 감사는 앱에 든 기본 문구로 보여 줘요
        // 🏆 공감글: 공감 게시판에서 매주 뽑힌 1~3위 글 (공감 수로만 뽑아요)
        val list = if (browseKind == "winners") Prefs.winners(this, lang)
            else Prefs.allPhrases(this, browseKind, lang)
                .ifEmpty { if (browseKind == "gratitude") Phrases.builtIn(lang) else emptyList() }
        if (list.isEmpty()) {
            col.addView(text(s(if (browseKind == "winners") "emptyWinners" else "emptyBrowse"), 14f, MUTED), lp(top = 16))
            return
        }
        list.take(shown).forEach { col.addView(card(it, selectable = false, showKind = false), lp(top = 8)) }
        if (list.size > shown) {
            col.addView(chip(s("more").format(list.size - shown)) { shown += PAGE; render() }.apply { gravity = Gravity.CENTER }, lp(top = 14))
        }
    }

    /** 문구 카드: 글 + 종류 + ♡ */
    private fun card(t: String, selectable: Boolean, showKind: Boolean = true): View {
        val isSaved = savedSet.contains(t)
        val isPicked = picked.contains(t)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(if (isPicked) Color.parseColor("#E4EFEA") else Color.WHITE, dp(14).toFloat(), dp(if (isPicked) 2 else 1), if (isPicked) ACCENT else LINE)
            setPadding(dp(14), dp(12), dp(6), dp(12))
        }
        if (selecting && selectable) {
            row.addView(text(if (isPicked) "☑" else "☐", 20f, ACCENT), LinearLayout.LayoutParams(dp(30), WRAP_CONTENT))
        }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(text(t, 16f, INK).apply { setLineSpacing(0f, 1.15f) })
        // 종류 · 이 문장으로 미리보기 (누르면 지금 배경 + 이 문장으로 적용 창이 열려요)
        val k = kindOf[t]
        val meta = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        if (showKind && k != null) meta.addView(text(s("kind_$k") + if (selecting) "" else "  ·  ", 11f, MUTED))
        if (!selecting) {
            meta.addView(text(s("preview"), 13f, ACCENT, bold = true).apply {
                setPadding(0, dp(6), dp(8), dp(6))
                setOnClickListener { openPreview(t) }
            })
        }
        if (meta.childCount > 0) body.addView(meta, lp(top = 2))
        row.addView(body, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        if (!selecting) {
            row.addView(TextView(this).apply {
                text = if (isSaved) "♥" else "♡"
                textSize = 24f
                gravity = Gravity.CENTER
                setTextColor(if (isSaved) HEART else MUTED)
                setOnClickListener {
                    val now = Prefs.togglePhrase(this@PhraseBoxActivity, t, lang)
                    toast(if (now) s("added") else s("removed"))
                    render()
                }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        if (selectable) {
            row.setOnClickListener {
                if (selecting) {
                    if (!picked.remove(t)) picked.add(t)
                    render()
                }
            }
            row.setOnLongClickListener {
                if (!selecting) { selecting = true; picked.add(t); render() }
                true
            }
        }
        return row
    }

    /** 첫 화면으로 돌아가 이 문장 + 지금 배경으로 적용 창을 열어요 (광고 버튼 문구는 그대로) */
    private fun openPreview(t: String) {
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_PREVIEW_PHRASE, t))
    }

    private fun confirmRemove() {
        if (picked.isEmpty()) return
        AlertDialog.Builder(this)
            .setMessage(s("confirm").format(picked.size))
            .setPositiveButton(s("yes")) { _, _ ->
                Prefs.removePhrases(this, picked.toList(), lang)
                picked.clear()
                selecting = false
                render()
            }
            .setNegativeButton(s("no"), null)
            .show()
    }

    private fun tabChip(label: String, on: Boolean, small: Boolean = false, click: () -> Unit) = TextView(this).apply {
        text = label
        textSize = if (small) 13f else 14f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        maxLines = 1
        setTextColor(if (on) Color.WHITE else INK)
        background = rounded(if (on) ACCENT else Color.WHITE, dp(20).toFloat(), dp(1), if (on) ACCENT else LINE)
        setPadding(dp(4), dp(10), dp(4), dp(10))
        setOnClickListener { click() }
    }

    private fun chip(label: String, click: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 14f
        setTextColor(INK)
        background = rounded(Color.WHITE, dp(20).toFloat(), dp(1), LINE)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        setOnClickListener { click() }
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

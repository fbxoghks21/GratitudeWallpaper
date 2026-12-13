package com.lien.gratitudewall

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** 카테고리 하나의 배경을 가로 3장씩 펼쳐 보기. 누르면 그 배경을 고르고 첫 화면으로 */
class GalleryActivity : Activity() {

    companion object {
        const val EXTRA_CAT = "cat"
        const val EXTRA_TITLE = "title"
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "count" to "%s  (%d장)",
            "sub" to "마음에 드는 배경을 누르면 미리보기에 적용돼요. ✓는 보관함에 있는 배경이에요.",
            "empty" to "이 카테고리는 곧 새 배경이 올라와요",
            "bestSort" to "이번 주 많이 고른 순이에요"
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "count" to "%s  (%d hình)",
            "sub" to "Chạm vào hình bạn thích để xem trước. ✓ là hình đã có trong bộ sưu tập.",
            "empty" to "Sắp có hình nền mới trong mục này",
            "bestSort" to "Xếp theo số lần được chọn tuần này"
        )
    )

    private var lang = "ko"
    private var cat = "all"
    private var title = ""
    private var applyCounts: Map<String, Int>? = null   // BEST 정렬용 (이번 주 적용 수, 화면에는 숫자 안 보여요)
    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        cat = intent.getStringExtra(EXTRA_CAT) ?: "all"
        title = intent.getStringExtra(EXTRA_TITLE) ?: ""
        RemoteWalls.init(this)
        render()
        if (cat == "best") Community.weeklyApplies(this) { counts ->
            if (counts != null && counts.isNotEmpty() && !isFinishing) {
                applyCounts = counts
                render()
            }
        }
    }

    private fun render() {
        val counts = applyCounts
        val items = Backgrounds.inCat(cat).let { list ->
            // 원래 순서를 지키면서 이번 주 많이 적용된 배경을 앞으로 (sortedBy는 같은 값끼리 순서를 유지해요)
            if (counts == null) list else list.sortedByDescending { counts[it.id] ?: 0 }
        }
        val current = Prefs.bgId(this)
        val saved = Prefs.saved(this)

        val root = ScrollView(this).apply { setBackgroundColor(BG) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(24), dp(14), dp(40))
        }
        root.addView(col)

        col.addView(text(s("back"), 14f, ACCENT).apply {
            setPadding(dp(6), dp(4), 0, dp(12))
            setOnClickListener { finish() }
        })
        col.addView(text(s("count").format(title, items.size), 22f, ACCENT, bold = true).apply { setPadding(dp(6), 0, 0, 0) })
        col.addView(text(s("sub"), 13f, MUTED).apply { setPadding(dp(6), 0, dp(6), 0) }, lp(top = 6, bottom = if (counts != null) 0 else 10))
        if (counts != null) col.addView(text("⭐ " + s("bestSort"), 13f, ACCENT, bold = true).apply { setPadding(dp(6), 0, dp(6), 0) }, lp(top = 4, bottom = 10))

        if (items.isEmpty()) {
            col.addView(text(s("empty"), 14f, MUTED).apply { setPadding(dp(6), 0, 0, 0) }, lp(top = 16))
        } else {
            items.chunked(3).forEach { rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                rowItems.forEach { b ->
                    row.addView(cell(b, b.id == current, saved.contains(b.id)), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                }
                repeat(3 - rowItems.size) { row.addView(LinearLayout(this), LinearLayout.LayoutParams(0, 1, 1f)) }
                col.addView(row, lp(top = 10))
            }
        }
        setContentView(root)
    }

    private fun cell(b: Bg, isCurrent: Boolean, inBox: Boolean): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        box.addView(ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(b, 200, 433, null))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(if (isCurrent) ACCENT else Color.TRANSPARENT, dp(14).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            contentDescription = b.name(lang)
            setOnClickListener {
                // 고르면 첫 화면으로 돌아가 '적용하기' 창을 띄움
                Prefs.setBgId(this@GalleryActivity, b.id)
                setResult(RESULT_OK, android.content.Intent().putExtra(MainActivity.EXTRA_APPLY, true))
                finish()
            }
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(210)))
        val mark = if (inBox) "✓ " else ""
        box.addView(text(mark + b.name(lang), 12f, if (isCurrent) ACCENT else INK, bold = isCurrent).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, lp(top = 4))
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

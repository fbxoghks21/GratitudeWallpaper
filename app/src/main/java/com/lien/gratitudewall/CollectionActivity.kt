package com.lien.gratitudewall

import android.app.Activity
import android.app.AlertDialog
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
import android.widget.Toast

/** 내 보관함: 담아 둔 배경 보기 · 지금 배경으로 지정 · 지우기 (최대 15장) */
class CollectionActivity : Activity() {

    companion object {
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val RED = Color.parseColor("#C0392B")
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "title" to "내 보관함 (%d/%d)",
            "sub" to "누르면 지금 배경으로 지정돼요. 질리는 배경은 지우고 새 배경을 담아 보세요.",
            "empty" to "아직 담은 배경이 없어요. 배경을 고르고 '광고 보고 보관함에 담기'를 눌러 보세요.",
            "remove" to "지우기",
            "removeQ" to "이 배경을 보관함에서 지울까요? 다시 담으려면 광고를 한 번 더 봐야 해요.",
            "yes" to "지우기",
            "no" to "취소",
            "removed" to "보관함에서 지웠어요",
            "now" to "✓ 지금 배경",
            "set" to "지금 배경으로 지정했어요"
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "title" to "Bộ sưu tập (%d/%d)",
            "sub" to "Chạm để đặt làm hình nền. Xóa hình đã chán và lưu hình mới.",
            "empty" to "Chưa có hình nào. Hãy chọn hình và bấm 'Xem quảng cáo & lưu hình nền này'.",
            "remove" to "Xóa",
            "removeQ" to "Xóa hình này khỏi bộ sưu tập? Muốn lưu lại phải xem quảng cáo thêm lần nữa.",
            "yes" to "Xóa",
            "no" to "Hủy",
            "removed" to "Đã xóa khỏi bộ sưu tập",
            "now" to "✓ Đang dùng",
            "set" to "Đã đặt làm hình nền"
        )
    )

    private var lang = "ko"
    private fun s(key: String) = strings[lang]?.get(key) ?: key
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lang = Prefs.lang(this)
        RemoteWalls.init(this)
        render()
    }

    private fun render() {
        val saved = Prefs.saved(this)
        val items = Backgrounds.all.filter { saved.contains(it.id) }
        val current = Prefs.bgId(this)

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
        col.addView(text(s("title").format(items.size, Prefs.MAX_SAVED), 24f, ACCENT, bold = true))
        col.addView(text(s("sub"), 13f, MUTED), lp(top = 6, bottom = 12))

        if (items.isEmpty()) {
            col.addView(text(s("empty"), 14f, MUTED), lp(top = 16))
        } else {
            items.chunked(3).forEach { rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                rowItems.forEach { b -> row.addView(cell(b, b.id == current), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)) }
                repeat(3 - rowItems.size) { row.addView(LinearLayout(this), LinearLayout.LayoutParams(0, 1, 1f)) }
                col.addView(row, lp(top = 8))
            }
        }
        setContentView(root)
    }

    private fun cell(b: Bg, isCurrent: Boolean): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        box.addView(ImageView(this).apply {
            setImageBitmap(Renderer.bitmap(b, 180, 390, null))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(if (isCurrent) ACCENT else Color.TRANSPARENT, dp(14).toFloat())
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            setOnClickListener {
                Prefs.setBgId(this@CollectionActivity, b.id)
                setResult(RESULT_OK, android.content.Intent().putExtra(MainActivity.EXTRA_APPLY, true))
                finish()
            }
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(200)))
        box.addView(text(if (isCurrent) s("now") else b.name(lang), 12f, if (isCurrent) ACCENT else INK, bold = isCurrent).apply {
            gravity = Gravity.CENTER
            maxLines = 1
        }, lp(top = 4))
        box.addView(text(s("remove"), 12f, RED).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(8))
            setOnClickListener {
                AlertDialog.Builder(this@CollectionActivity)
                    .setMessage(s("removeQ"))
                    .setPositiveButton(s("yes")) { _, _ ->
                        Prefs.removeSaved(this@CollectionActivity, b.id)
                        toast(s("removed"))
                        render()
                    }
                    .setNegativeButton(s("no"), null)
                    .show()
            }
        }, lp())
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

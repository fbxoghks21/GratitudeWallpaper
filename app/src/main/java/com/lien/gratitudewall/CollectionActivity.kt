package com.lien.gratitudewall

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * 내 보관함: 담아 둔 배경을 갤러리처럼 보기 (개수 제한 없음)
 * - 최근에 담은 순서로 3칸씩
 * - 누르면 지금 배경으로 적용
 * - 길게 누르거나 '여러 장 고르기'로 골라서 한꺼번에 빼기
 */
class CollectionActivity : Activity() {

    companion object {
        private val ACCENT = Color.parseColor("#2C5F4F")
        private val BG = Color.parseColor("#F4F1EA")
        private val INK = Color.parseColor("#1F2421")
        private val MUTED = Color.parseColor("#6F746F")
        private val RED = Color.parseColor("#C0392B")
        private val LINE = Color.parseColor("#E3DDD0")

        /** 보관함 썸네일. 한 번 그린 건 다시 그리지 않아요 (보관함이 커져도 고르기가 느려지지 않게) */
        private val thumbs = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
            override fun sizeOf(key: String, value: Bitmap) = value.byteCount
        }
    }

    private val strings = mapOf(
        "ko" to mapOf(
            "back" to "← 돌아가기",
            "title" to "내 보관함 (%d장)",
            "sub" to "누르면 그 배경으로 적용돼요. 길게 누르면 여러 장을 골라 랜덤으로 돌리거나 한꺼번에 뺄 수 있어요.",
            "empty" to "아직 담은 배경이 없어요. ‘무료’ 배경은 적용하면 바로 담기고, 다른 배경은 광고를 ${Prefs.AD_GOAL}번(움직이는 배경은 ${Prefs.AD_GOAL_LIVE}번) 끝까지 보면 받아서 담겨요.",
            "select" to "여러 장 고르기",
            "cancel" to "취소",
            "all" to "모두 고르기",
            "removeN" to "고른 %d장 빼기",
            "removeQ" to "고른 %d장을 보관함에서 뺄까요? 다시 받으려면 광고를 ${Prefs.AD_GOAL}~${Prefs.AD_GOAL_LIVE}번 봐야 해요.",
            "yes" to "빼기",
            "no" to "취소",
            "removed" to "%d장을 보관함에서 뺐어요",
            "pickFirst" to "뺄 배경을 먼저 골라 주세요",
            "now" to "✓ 지금 배경",
            "shuffleN" to "🔀 고른 %d장만 랜덤",
            "needTwo" to "랜덤으로 돌리려면 2장 이상 골라 주세요",
            "shuffleOn" to "고른 %d장만 랜덤으로 돌아가요",
            "poolNow" to "🔀 고른 %d장만 랜덤으로 돌아가는 중",
            "allNow" to "🔀 보관함 전체가 랜덤으로 돌아가는 중",
            "useAll" to "전체로 돌리기",
            "off" to "랜덤 끄기",
            "allOn" to "보관함 전체로 랜덤을 돌려요",
            "offDone" to "랜덤을 껐어요",
            "editPool" to "🔀 랜덤 묶음 고치기",
            "editHint" to "✓ 표시된 그림이 지금 랜덤 묶음이에요. 눌러서 넣고 빼세요.",
            "savePool" to "🔀 이 %d장으로 랜덤 저장",
            "poolSaved" to "랜덤 묶음을 %d장으로 바꿨어요",
            "fAll" to "전체 %d",
            "fLive" to "🎬 움직이는 %d",
            "fStill" to "🖼 일반 %d",
            "emptyF" to "이 종류는 아직 담은 배경이 없어요."
        ),
        "vi" to mapOf(
            "back" to "← Quay lại",
            "title" to "Bộ sưu tập (%d hình)",
            "sub" to "Chạm để áp dụng hình nền. Nhấn giữ để chọn nhiều hình, cho đổi ngẫu nhiên hoặc xóa cùng lúc.",
            "empty" to "Chưa có hình nào. Hình ‘Miễn phí’ được lưu ngay khi áp dụng, hình khác cần xem hết quảng cáo ${Prefs.AD_GOAL} lần (hình động ${Prefs.AD_GOAL_LIVE} lần).",
            "select" to "Chọn nhiều hình",
            "cancel" to "Hủy",
            "all" to "Chọn tất cả",
            "removeN" to "Xóa %d hình đã chọn",
            "removeQ" to "Xóa %d hình đã chọn khỏi bộ sưu tập? Muốn nhận lại phải xem quảng cáo ${Prefs.AD_GOAL}–${Prefs.AD_GOAL_LIVE} lần.",
            "yes" to "Xóa",
            "no" to "Hủy",
            "removed" to "Đã xóa %d hình khỏi bộ sưu tập",
            "pickFirst" to "Hãy chọn hình muốn xóa trước",
            "now" to "✓ Đang dùng",
            "shuffleN" to "🔀 Ngẫu nhiên %d hình",
            "needTwo" to "Hãy chọn từ 2 hình trở lên để chạy ngẫu nhiên",
            "shuffleOn" to "Chỉ %d hình đã chọn sẽ đổi ngẫu nhiên",
            "poolNow" to "🔀 Đang đổi ngẫu nhiên %d hình đã chọn",
            "allNow" to "🔀 Đang đổi ngẫu nhiên cả bộ sưu tập",
            "useAll" to "Dùng tất cả",
            "off" to "Tắt ngẫu nhiên",
            "allOn" to "Đổi ngẫu nhiên cả bộ sưu tập",
            "offDone" to "Đã tắt ngẫu nhiên",
            "editPool" to "🔀 Sửa nhóm ngẫu nhiên",
            "editHint" to "Hình có dấu ✓ đang trong nhóm ngẫu nhiên. Chạm để thêm hoặc bỏ.",
            "savePool" to "🔀 Lưu nhóm %d hình",
            "poolSaved" to "Đã đổi nhóm ngẫu nhiên thành %d hình",
            "fAll" to "Tất cả %d",
            "fLive" to "🎬 Hình động %d",
            "fStill" to "🖼 Hình tĩnh %d",
            "emptyF" to "Chưa có hình nào thuộc loại này."
        )
    )

    private var lang = "ko"
    private var selecting = false
    private var editingPool = false   // 랜덤 묶음 고치기: 지금 묶음이 체크된 채로 시작
    private val picked = linkedSetOf<String>()
    private var scrollView: ScrollView? = null
    private var activePool: Set<String> = emptySet()
    private var filter = "all"   // all · live(움직이는 배경) · still(일반 배경)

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
        RemoteWalls.init(this)
        render()
    }

    override fun onBackPressed() {
        if (selecting) { selecting = false; editingPool = false; picked.clear(); render() } else super.onBackPressed()
    }

    /** 최근에 담은 순서 (지금 앱에 없는 배경은 빼고) */
    private fun items(): List<Bg> {
        val all = Backgrounds.all
        return Prefs.savedOrdered(this).mapNotNull { id -> all.firstOrNull { it.id == id } }
    }

    private fun render() {
        val keepY = scrollView?.scrollY ?: 0   // 다시 그려도 보던 위치 그대로
        val list = items()
        val current = Prefs.bgId(this)
        picked.retainAll(list.map { it.id }.toSet())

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
        col.addView(text(s("title").format(list.size), 24f, ACCENT, bold = true))
        col.addView(text(s("sub"), 13f, MUTED), lp(top = 6, bottom = 10))

        // 지금 랜덤 상태
        val savedIds = list.map { it.id }
        val pool = Prefs.randomPool(this).filter { it in savedIds }
        activePool = if (Prefs.randomMode(this) && pool.size >= 2) pool.toSet() else emptySet()
        if (Prefs.randomMode(this) && savedIds.size >= 2) {
            val st = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(Color.parseColor("#E4EFEA"), dp(12).toFloat())
                setPadding(dp(12), dp(8), dp(8), dp(8))
            }
            st.addView(text(if (pool.size >= 2) s("poolNow").format(pool.size) else s("allNow"), 13f, ACCENT, bold = true),
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            if (pool.size >= 2) st.addView(chip(s("useAll"), false) {
                Prefs.setRandomPool(this, emptyList()); toast(s("allOn")); render()
            })
            st.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
            st.addView(chip(s("off"), false) {
                Prefs.setRandomMode(this, false); toast(s("offDone")); render()
            })
            col.addView(st, lp(bottom = 10))
        }

        // 움직이는 배경 / 일반 배경 나눠 보기 (둘 다 있을 때만)
        val liveN = list.count { it.video }
        if (liveN == 0 || liveN == list.size) filter = "all"
        if (liveN > 0 && liveN < list.size) {
            val fr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            listOf("all" to s("fAll").format(list.size), "live" to s("fLive").format(liveN), "still" to s("fStill").format(list.size - liveN))
                .forEach { (k, label) ->
                    fr.addView(chip(label, filter == k) { filter = k; picked.clear(); render() })
                    fr.addView(View(this), LinearLayout.LayoutParams(dp(6), 1))
                }
            col.addView(android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(fr) }, lp(bottom = 10))
        }
        val shown = when (filter) { "live" -> list.filter { it.video }; "still" -> list.filter { !it.video }; else -> list }

        if (list.isEmpty()) {
            col.addView(text(s("empty"), 14f, MUTED), lp(top = 16))
        } else if (shown.isEmpty()) {
            col.addView(text(s("emptyF"), 14f, MUTED), lp(top = 16))
        } else {
            // 고르기 버튼 줄
            val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            if (!selecting) {
                bar.addView(chip(s("select"), false) { selecting = true; render() })
                if (activePool.isNotEmpty()) {
                    bar.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
                    bar.addView(chip(s("editPool"), false) {
                        selecting = true; editingPool = true; filter = "all"   // 묶음 고칠 땐 전체를 보여 줘요
                        picked.clear(); picked.addAll(list.map { it.id }.filter { it in activePool })
                        render()
                    })
                }
            } else {
                bar.addView(chip(s("all"), false) {
                    if (picked.size == shown.size) picked.clear() else picked.addAll(shown.map { it.id })
                    render()
                })
                bar.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
                bar.addView(chip(s("cancel"), false) { selecting = false; editingPool = false; picked.clear(); render() })
            }
            col.addView(bar, lp(bottom = 6))
            if (editingPool) col.addView(text(s("editHint"), 13f, ACCENT, bold = true), lp(bottom = 4))

            shown.chunked(3).forEach { rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                rowItems.forEach { b -> row.addView(cell(b, b.id == current), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)) }
                repeat(3 - rowItems.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f)) }
                col.addView(row, lp(top = 8))
            }
        }

        // 고르는 중이면 아래에 '랜덤' · '빼기' 버튼 고정
        if (selecting && editingPool) {
            root.addView(bigButton(s("savePool").format(picked.size), if (picked.size < 2) Color.parseColor("#9DB8AE") else ACCENT) { shufflePicked() },
                LinearLayout.LayoutParams(MATCH_PARENT, dp(54)).apply { setMargins(dp(16), dp(8), dp(16), dp(16)) })
        } else if (selecting) {
            val acts = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            acts.addView(bigButton(s("shuffleN").format(picked.size), if (picked.size < 2) Color.parseColor("#9DB8AE") else ACCENT) { shufflePicked() },
                LinearLayout.LayoutParams(0, dp(54), 1f))
            acts.addView(View(this), LinearLayout.LayoutParams(dp(8), 1))
            acts.addView(bigButton(s("removeN").format(picked.size), if (picked.isEmpty()) Color.parseColor("#D9A49D") else RED) { confirmRemove() },
                LinearLayout.LayoutParams(0, dp(54), 1f))
            root.addView(acts, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(dp(16), dp(8), dp(16), dp(16)) })
        }
        setContentView(root)
        if (keepY > 0) scroll.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {   // 높이가 정해진 다음에 옮겨요
            override fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, orr: Int, ob: Int) {
                scroll.removeOnLayoutChangeListener(this)
                scroll.scrollTo(0, keepY)
            }
        })
    }

    /** 썸네일: 캐시에 있으면 그대로, 없으면 그려서 넣어 둬요 (사진을 아직 받는 중이면 넣지 않음) */
    private fun thumb(b: Bg): Bitmap {
        thumbs.get(b.id)?.let { return it }
        val bmp = Renderer.bitmap(b, 135, 292, null)
        if (RemoteWalls.ready(b.id)) thumbs.put(b.id, bmp)
        return bmp
    }

    private fun bigButton(label: String, color: Int, click: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = rounded(color, dp(14).toFloat())
        setOnClickListener { click() }
    }

    /** 고른 그림만 묶어서 랜덤으로 돌리기 */
    private fun shufflePicked() {
        if (picked.size < 2) { toast(s("needTwo")); return }
        val n = picked.size
        val wasEditing = editingPool
        Prefs.setRandomPool(this, picked.toList())
        Prefs.setRandomMode(this, true)
        picked.clear()
        selecting = false
        editingPool = false
        toast(if (wasEditing) s("poolSaved").format(n) else s("shuffleOn").format(n))
        render()
    }

    private fun confirmRemove() {
        if (picked.isEmpty()) { toast(s("pickFirst")); return }
        val n = picked.size
        AlertDialog.Builder(this)
            .setMessage(s("removeQ").format(n))
            .setPositiveButton(s("yes")) { _, _ ->
                Prefs.removeSavedAll(this, picked.toList())
                picked.clear()
                selecting = false
                toast(s("removed").format(n))
                render()
            }
            .setNegativeButton(s("no"), null)
            .show()
    }

    private fun cell(b: Bg, isCurrent: Boolean): LinearLayout {
        val isPicked = picked.contains(b.id)
        val inPool = activePool.contains(b.id)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), 0, dp(4), 0)
        }
        val frame = FrameLayout(this)
        frame.addView(ImageView(this).apply {
            setImageBitmap(thumb(b))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(
                when { isPicked -> if (editingPool) ACCENT else RED; isCurrent -> ACCENT; else -> Color.TRANSPARENT },
                dp(14).toFloat()
            )
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
            alpha = if (selecting && !isPicked) 0.85f else 1f
        }, FrameLayout.LayoutParams(MATCH_PARENT, dp(190)))
        if (b.video) {   // 움직이는 배경 표시
            frame.addView(TextView(this).apply {
                text = "🎬"
                textSize = 12f
                gravity = Gravity.CENTER
                background = rounded(Color.parseColor("#CCFFFFFF"), dp(12).toFloat())
            }, FrameLayout.LayoutParams(dp(24), dp(24)).apply { gravity = Gravity.TOP or Gravity.START; setMargins(dp(8), dp(8), 0, 0) })
        }
        if (inPool && !selecting) {
            frame.addView(TextView(this).apply {
                text = "🔀"
                textSize = 12f
                gravity = Gravity.CENTER
                background = rounded(Color.parseColor("#CCFFFFFF"), dp(12).toFloat())
            }, FrameLayout.LayoutParams(dp(24), dp(24)).apply { gravity = Gravity.BOTTOM or Gravity.START; setMargins(dp(8), 0, 0, dp(8)) })
        }
        if (selecting) {
            frame.addView(TextView(this).apply {
                text = if (isPicked) "✓" else ""
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                background = rounded(if (isPicked) (if (editingPool) ACCENT else RED) else Color.parseColor("#66000000"), dp(13).toFloat(), dp(2), Color.WHITE)
            }, FrameLayout.LayoutParams(dp(26), dp(26)).apply { gravity = Gravity.TOP or Gravity.END; setMargins(0, dp(8), dp(8), 0) })
        }
        frame.setOnClickListener {
            if (selecting) {
                if (!picked.add(b.id)) picked.remove(b.id)
                render()
            } else {
                Prefs.setBgId(this@CollectionActivity, b.id)
                setResult(RESULT_OK, android.content.Intent().putExtra(MainActivity.EXTRA_APPLY, true))
                finish()
            }
        }
        frame.setOnLongClickListener {
            selecting = true
            picked.add(b.id)
            render()
            true
        }
        box.addView(frame, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        box.addView(text((if (b.video) "🎬 " else "") + (if (isCurrent) s("now") else b.name(lang)), 12f, if (isCurrent) ACCENT else INK, bold = isCurrent).apply {
            gravity = Gravity.CENTER
            maxLines = 1
        }, lp(top = 4))
        return box
    }

    private fun chip(label: String, on: Boolean, click: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 14f
        setTextColor(if (on) Color.WHITE else INK)
        background = rounded(if (on) ACCENT else Color.WHITE, dp(20).toFloat(), dp(1), LINE)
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

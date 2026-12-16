package com.lien.gratitudewall

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.util.Calendar
import java.util.Locale

/** 앱 설정 (선택한 배경, 언어, 내 감사 문구) */
object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("gratitude", Context.MODE_PRIVATE)

    fun lang(ctx: Context): String =
        sp(ctx).getString("lang", null) ?: if (Locale.getDefault().language == "vi") "vi" else "ko"
    fun setLang(ctx: Context, v: String) = sp(ctx).edit().putString("lang", v).apply()

    fun bgId(ctx: Context): String = sp(ctx).getString("bg", "sunset") ?: "sunset"
    fun setBgId(ctx: Context, v: String) = sp(ctx).edit().putString("bg", v).apply()

    /** 처음 안내(세 장)를 봤는지 */
    fun onboarded(ctx: Context): Boolean = sp(ctx).getBoolean("onboarded", false)
    fun setOnboarded(ctx: Context) = sp(ctx).edit().putBoolean("onboarded", true).apply()

    /** 배경을 "적용"할 때마다 1씩 올라가요. 배경화면이 이걸 보고 방금 고른 그림을 먼저 보여 줘요 */
    fun pickStamp(ctx: Context): Long = sp(ctx).getLong("pick_stamp", 0L)
    /** 배경을 적용했다는 표시. phrase를 주면 적용 직후 그 문장을 먼저 보여 줘요 (내 문장 › 이 문장으로 미리보기) */
    fun bumpPickStamp(ctx: Context, phrase: String = "") {
        sp(ctx).edit().putString("pick_phrase", phrase).putLong("pick_stamp", pickStamp(ctx) + 1).commit()
    }
    fun pickPhrase(ctx: Context): String = sp(ctx).getString("pick_phrase", "") ?: ""

    /** 배경화면 설정 화면으로 보냈다는 표시 (돌아오면 적용됐는지 확인해요) */
    fun applyPending(ctx: Context): Long = sp(ctx).getLong("apply_pending", 0L)
    fun setApplyPending(ctx: Context, v: Long) = sp(ctx).edit().putLong("apply_pending", v).apply()

    /** 처음 설치해서 아직 배경을 한 번도 고르지 않았는지 */
    fun hasBg(ctx: Context): Boolean = sp(ctx).contains("bg")

    /** 문구 자리·크기 (Renderer.pos/size와 같은 숫자) */
    fun phrasePos(ctx: Context): Int = sp(ctx).getInt("phrase_pos", 2)
    fun setPhrasePos(ctx: Context, v: Int) = sp(ctx).edit().putInt("phrase_pos", v).apply()
    fun phraseSize(ctx: Context): Int = sp(ctx).getInt("phrase_size", 1)
    fun setPhraseSize(ctx: Context, v: Int) = sp(ctx).edit().putInt("phrase_size", v).apply()

    /** 배경 받기: 배경마다 광고를 AD_GOAL번 끝까지 보면 그 배경을 받아 보관함에 담겨요. 받은 배경은 광고 없이 다시 적용해요 */
    // 일반 배경은 광고 2번, 움직이는 배경은 3번 (문구·진행 칸도 이 숫자를 따라가요). 테스트할 때는 1로 낮춰도 돼요
    const val AD_GOAL = 2
    const val AD_GOAL_LIVE = 3
    fun adGoal(bgId: String): Int =
        if (Backgrounds.all.firstOrNull { it.id == bgId }?.video == true) AD_GOAL_LIVE else AD_GOAL
    fun adProgress(ctx: Context, bgId: String): Int = sp(ctx).getInt("ad_$bgId", 0).coerceIn(0, adGoal(bgId) - 1)
    /** 광고 한 번 끝까지 본 것을 한 칸 채우기. 다 채우면 그 배경을 받아 보관함에 담고 true */
    fun addAdStep(ctx: Context, bgId: String): Boolean {
        val p = adProgress(ctx, bgId) + 1
        if (p >= adGoal(bgId)) {
            sp(ctx).edit().remove("ad_$bgId").apply()
            addSaved(ctx, bgId)
            return true
        }
        sp(ctx).edit().putInt("ad_$bgId", p).apply()
        return false
    }

    fun custom(ctx: Context): List<String> =
        (sp(ctx).getString("custom", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun setCustom(ctx: Context, list: List<String>) =
        sp(ctx).edit().putString("custom", list.joinToString("\n")).apply()

    /** 공감 게시판에 이미 공유한 나만의 감사 */
    fun sharedMine(ctx: Context): Set<String> = sp(ctx).getStringSet("shared_mine", emptySet()) ?: emptySet()
    fun addSharedMine(ctx: Context, v: String) =
        sp(ctx).edit().putStringSet("shared_mine", sharedMine(ctx) + v).apply()

    /** 공감 게시판에서 뽑힌 '이번 주의 감사' (언어별, 최근 30개) */
    fun winners(ctx: Context, lang: String): List<String> =
        (sp(ctx).getString("winners_$lang", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun addWinners(ctx: Context, lang: String, items: List<String>) {
        val merged = (items + winners(ctx, lang)).distinct().take(30)
        sp(ctx).edit().putString("winners_$lang", merged.joinToString("\n")).apply()
    }

    /** 내가 공감/신고한 글 (버튼 표시용) */
    fun marked(ctx: Context, kind: String): Set<String> =
        sp(ctx).getStringSet("marked_$kind", emptySet()) ?: emptySet()
    fun mark(ctx: Context, kind: String, id: String) =
        sp(ctx).edit().putStringSet("marked_$kind", marked(ctx, kind) + id).apply()

    /** 광고를 보고 보관함에 담은 배경 */
    /** 광고 없이 쓸 수 있는 배경인지: 기본(무료) 배경이거나 이미 받아서 보관함에 있는 배경 */
    /** 테스트용 APK(디버그 빌드)는 광고 없이 모든 배경을 바로 적용해요. Play 출시용(릴리스)은 광고 그대로 */
    val TEST_FREE: Boolean = BuildConfig.DEBUG
    fun owns(ctx: Context, bg: Bg): Boolean = TEST_FREE || bg.free || bg.id in saved(ctx)
    fun saved(ctx: Context): Set<String> = sp(ctx).getStringSet("saved_bgs", emptySet()) ?: emptySet()
    /** 보관함 순서 (최근에 담은 것이 앞). 개수 제한 없음 */
    fun savedOrdered(ctx: Context): List<String> {
        val set = saved(ctx)
        val order = (sp(ctx).getString("saved_order", "") ?: "").split("\n").filter { it.isNotBlank() && set.contains(it) }
        return order + set.filter { it !in order }.sorted()
    }

    /** 보관함에 담기 (개수 제한 없음) */
    fun addSaved(ctx: Context, id: String): Boolean {
        val order = listOf(id) + savedOrdered(ctx).filter { it != id }
        sp(ctx).edit().putStringSet("saved_bgs", order.toSet()).putString("saved_order", order.joinToString("\n")).apply()
        return true
    }
    fun removeSaved(ctx: Context, id: String) = removeSavedAll(ctx, listOf(id))

    /** 여러 장 한꺼번에 빼기 */
    fun removeSavedAll(ctx: Context, ids: Collection<String>) {
        val left = savedOrdered(ctx).filter { it !in ids }
        val pool = randomPool(ctx).filter { it in left }.toSet()
        sp(ctx).edit().putStringSet("saved_bgs", left.toSet()).putString("saved_order", left.joinToString("\n")).putStringSet("random_pool", pool).apply()
    }

    /** 문구 종류 (여러 개 선택): gratitude 감사 / comfort 위로 / quotes 명언 / growth 자기계발 */
    fun kinds(ctx: Context): Set<String> =
        sp(ctx).getStringSet("kinds", null) ?: setOf("gratitude", "comfort")
    fun setKinds(ctx: Context, v: Set<String>) = sp(ctx).edit().putStringSet("kinds", v).apply()

    /** 문구 목록 (GitHub의 phrases.json). 지금 시간·요일·계절(tags)에 맞는 것만 */
    /** 받은 문구 파일이 멀쩡할 때만 저장. 깨져 있으면 무시하고 마지막 정상본을 계속 씀 */
    fun setPhrasesJson(ctx: Context, json: String): Boolean {
        val ok = try {
            val o = org.json.JSONObject(json)
            listOf("gratitude", "comfort", "growth", "quotes").count { (o.optJSONArray(it)?.length() ?: 0) > 0 } >= 2
        } catch (e: Exception) {
            false
        }
        if (ok) sp(ctx).edit().putString("phrases_json", json).apply()
        return ok
    }
    fun phrases(ctx: Context, kind: String, lang: String, tags: Set<String>): List<String> {
        val json = sp(ctx).getString("phrases_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONObject(json).optJSONArray(kind) ?: return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null   // 한 줄이 이상해도 나머지는 살림
                val t = o.optString(lang)
                val w = o.optString("when")
                val src = o.optString("src_" + lang)
                when {
                    t.isBlank() -> null
                    w.isNotBlank() && w !in tags -> null
                    src.isNotBlank() && !o.optBoolean("checked", false) -> null   // 원문 확인 전 명언은 안 띄움
                    src.isBlank() -> t
                    else -> t + "\n— " + src
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** 공감글별로 마지막에 본 댓글 수 (새 댓글 표시용) */
    fun seenComments(ctx: Context, postId: String): Int = sp(ctx).getInt("seen_c_$postId", 0)
    fun setSeenComments(ctx: Context, postId: String, n: Int) = sp(ctx).edit().putInt("seen_c_$postId", n).apply()

    /** 보관함 배경을 랜덤으로 바꿔 보기 */
    fun randomMode(ctx: Context): Boolean = sp(ctx).getBoolean("random_bg", false)
    fun setRandomMode(ctx: Context, on: Boolean) = sp(ctx).edit().putBoolean("random_bg", on).apply()

    /** 랜덤으로 돌릴 묶음 (비어 있으면 보관함 전체) */
    fun randomPool(ctx: Context): Set<String> = sp(ctx).getStringSet("random_pool", emptySet()) ?: emptySet()
    fun setRandomPool(ctx: Context, ids: Collection<String>) = sp(ctx).edit().putStringSet("random_pool", ids.toSet()).apply()

    // ---------- 내 문장: 담은 문장 · 최근 본 문장 ----------
    data class SavedPhrase(val text: String, val lang: String)
    private val ALL_TAGS = setOf("morning", "day", "night", "mon", "fri", "weekend", "spring", "summer", "autumn", "winter")

    private fun readList(ctx: Context, key: String): List<SavedPhrase> = try {
        val arr = org.json.JSONArray(sp(ctx).getString(key, "[]"))
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val t = o.optString("t")
            if (t.isBlank()) null else SavedPhrase(t, o.optString("l", "ko"))
        }
    } catch (e: Exception) { emptyList() }

    private fun writeList(ctx: Context, key: String, list: List<SavedPhrase>) {
        val arr = org.json.JSONArray()
        list.forEach { arr.put(org.json.JSONObject().put("t", it.text).put("l", it.lang)) }
        sp(ctx).edit().putString(key, arr.toString()).apply()
    }

    /** 담은 문장 (최근에 담은 것이 위) */
    fun savedPhrases(ctx: Context): List<SavedPhrase> = readList(ctx, "saved_phrases")
    fun savedPhraseTexts(ctx: Context, lang: String): List<String> = savedPhrases(ctx).filter { it.lang == lang }.map { it.text }
    fun isPhraseSaved(ctx: Context, text: String, lang: String): Boolean = savedPhrases(ctx).any { it.text == text && it.lang == lang }
    /** 담기/빼기를 바꾸고, 담긴 상태면 true */
    fun togglePhrase(ctx: Context, text: String, lang: String): Boolean {
        val cur = savedPhrases(ctx)
        val has = cur.any { it.text == text && it.lang == lang }
        writeList(ctx, "saved_phrases", if (has) cur.filterNot { it.text == text && it.lang == lang } else listOf(SavedPhrase(text, lang)) + cur)
        return !has
    }
    fun removePhrases(ctx: Context, texts: Collection<String>, lang: String) =
        writeList(ctx, "saved_phrases", savedPhrases(ctx).filterNot { it.lang == lang && it.text in texts })

    /** 잠금화면에 나왔던 문장 (최근 30개) */
    fun recentPhrases(ctx: Context): List<SavedPhrase> = readList(ctx, "recent_phrases")
    fun addRecent(ctx: Context, text: String, lang: String) {
        if (text.isBlank()) return
        val next = (listOf(SavedPhrase(text, lang)) + recentPhrases(ctx).filterNot { it.text == text && it.lang == lang }).take(30)
        writeList(ctx, "recent_phrases", next)
    }

    /** 담은 문장만 화면에 띄우기 */
    fun phraseSavedOnly(ctx: Context): Boolean = sp(ctx).getBoolean("phrase_saved_only", false)
    fun setPhraseSavedOnly(ctx: Context, on: Boolean) = sp(ctx).edit().putBoolean("phrase_saved_only", on).apply()

    /** 둘러보기용: 시간·계절 상관없이 그 종류 전체 */
    fun allPhrases(ctx: Context, kind: String, lang: String): List<String> = phrases(ctx, kind, lang, ALL_TAGS)
}

/** 감사 문구. 시간대(아침/낮/밤)에 맞는 문구 + 내가 추가한 문구 중에서 랜덤 */
object Phrases {
    private val ko = mapOf(
        "morning" to listOf(
            "오늘 아침 상쾌하게 눈뜨게 해줘서 감사합니다",
            "따뜻한 아침밥을 먹을 수 있어 감사합니다",
            "새로운 하루를 다시 시작할 수 있어 감사합니다",
            "창밖의 햇살에 감사합니다",
            "가족의 ‘잘 잤어?’ 한마디에 감사합니다",
            "출근할 곳이 있어 감사합니다"
        ),
        "day" to listOf(
            "소중한 사람들이 행복하게 지낼 수 있어 감사합니다",
            "건강한 하루 감사합니다",
            "맛있는 점심 한 끼에 감사합니다",
            "함께 일하는 동료들에게 감사합니다",
            "잠깐 쉬어 갈 수 있는 여유에 감사합니다",
            "오늘도 두 발로 걸을 수 있어 감사합니다",
            "웃을 일이 하나라도 있어 감사합니다"
        ),
        "night" to listOf(
            "오늘 하루도 무사히 마칠 수 있어 감사합니다",
            "돌아올 집이 있어 감사합니다",
            "아이의 잠든 얼굴에 감사합니다",
            "오늘 수고한 나에게 감사합니다",
            "편히 누울 수 있는 잠자리에 감사합니다",
            "내일이 또 온다는 것에 감사합니다"
        )
    )

    private val vi = mapOf(
        "morning" to listOf(
            "Cảm ơn vì sáng nay được thức dậy thật sảng khoái",
            "Cảm ơn vì bữa sáng ấm áp",
            "Cảm ơn vì được bắt đầu một ngày mới",
            "Cảm ơn ánh nắng ngoài cửa sổ",
            "Cảm ơn lời chào buổi sáng của gia đình",
            "Cảm ơn vì có nơi để đi làm"
        ),
        "day" to listOf(
            "Cảm ơn vì những người thân yêu được sống hạnh phúc",
            "Cảm ơn một ngày khỏe mạnh",
            "Cảm ơn bữa trưa ngon miệng",
            "Cảm ơn những đồng nghiệp bên cạnh",
            "Cảm ơn những phút nghỉ ngơi",
            "Cảm ơn vì hôm nay vẫn bước đi được bằng đôi chân",
            "Cảm ơn vì có ít nhất một điều khiến mình cười"
        ),
        "night" to listOf(
            "Cảm ơn vì đã bình an qua hết một ngày",
            "Cảm ơn vì có ngôi nhà để trở về",
            "Cảm ơn gương mặt say ngủ của con",
            "Cảm ơn chính mình đã vất vả hôm nay",
            "Cảm ơn chiếc giường êm ấm",
            "Cảm ơn vì ngày mai lại đến"
        )
    )

    private fun period(): String {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (h) {
            in 5..10 -> "morning"
            in 11..17 -> "day"
            else -> "night"
        }
    }

    /** 지금 상황 태그: 시간대 + 요일 + 계절 */
    private fun tags(): Set<String> {
        val cal = Calendar.getInstance()
        val t = mutableSetOf(period())
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> t += "mon"
            Calendar.FRIDAY -> t += "fri"
            Calendar.SATURDAY, Calendar.SUNDAY -> t += "weekend"
        }
        t += when (cal.get(Calendar.MONTH) + 1) {
            in 3..5 -> "spring"
            in 6..8 -> "summer"
            in 9..11 -> "autumn"
            else -> "winter"
        }
        return t
    }

    /** 앱에 들어 있는 기본 감사 문구 전체 (시간대 상관없이) */
    fun builtIn(lang: String): List<String> = (if (lang == "vi") vi else ko).values.flatten().distinct()

    /** 고른 종류 중 하나를 고르고, 그 안에서 랜덤 */
    fun random(ctx: Context, previous: String? = null): String {
        val lang = Prefs.lang(ctx)
        if (Prefs.phraseSavedOnly(ctx)) {
            val mine = Prefs.savedPhraseTexts(ctx, lang)
            if (mine.size >= 2) return mine.filter { it != previous }.ifEmpty { mine }.random()
        }
        val tags = tags()
        val builtIn = (if (lang == "vi") vi else ko)[period()].orEmpty()
        val pools = Prefs.kinds(ctx).mapNotNull { k ->
            var list = Prefs.phrases(ctx, k, lang, tags)
            if (k == "gratitude") {
                if (list.isEmpty()) list = builtIn
                list = list + Prefs.custom(ctx) + Prefs.winners(ctx, lang)
            }
            list.ifEmpty { null }
        }.ifEmpty { listOf(builtIn) }
        val pool = pools.random()
        return pool.filter { it != previous }.ifEmpty { pool }.random()
    }
}

/** 배경 + 문구를 그림으로 그려요 (미리보기, 사진 저장, 라이브 배경화면 공용) */
object Renderer {

    /** 문구 자리 (0 위 · 1 가운데 · 2 아래)와 글자 크기 (0 작게 · 1 보통 · 2 크게). 설정에서 바꾸고 load()로 읽어요 */
    @Volatile var pos = 2
    @Volatile var size = 1

    fun load(ctx: android.content.Context) {
        pos = Prefs.phrasePos(ctx)
        size = Prefs.phraseSize(ctx)
    }

    /** inPreview: 휴대폰의 '배경화면 설정' 미리보기 화면. 아래쪽에 앱 이름·버튼이 겹쳐 그려지니 '아래' 자리 문구를 조금 올려요 */
    fun drawPhrase(c: Canvas, w: Float, h: Float, text: String, inPreview: Boolean = false) {
        if (text.isBlank()) return
        val scale = when (size) { 0 -> 0.85f; 2 -> 1.2f; else -> 1f }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            // 긴 문장은 글자를 조금 줄여 3~4줄 안에 들어가게
            textSize = scale * w * when {
                text.length > 60 -> 0.038f
                text.length > 40 -> 0.042f
                else -> 0.046f
            }
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            setShadowLayer(w * 0.01f, 0f, 0f, Color.argb(90, 0, 0, 0))
        }
        val boxW = w * 0.84f
        val textW = (boxW - w * 0.1f).toInt()
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, textW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(0f, 1.25f)
            .build()
        val pad = w * 0.05f
        val boxH = layout.height + pad * 2
        // 아래: 잠금화면 아래쪽 손전등/카메라 버튼 위 · 위: 시계 아래 · 가운데: 화면 한가운데
        val top = when (pos) {
            0 -> h * 0.30f
            1 -> (h - boxH) / 2f
            else -> if (inPreview) h * 0.70f - boxH else h * 0.86f - boxH
        }
        val bottom = top + boxH
        val left = (w - boxW) / 2f
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(110, 0, 0, 0) }   // 밝은 배경에서도 글이 잘 보이게 (약 43%)
        c.drawRoundRect(RectF(left, top, left + boxW, bottom), w * 0.05f, w * 0.05f, boxPaint)
        c.save()
        c.translate(left + (boxW - textW) / 2f, top + pad)
        layout.draw(c)
        c.restore()
    }

    fun bitmap(bg: Bg, w: Int, h: Int, phrase: String?, inPreview: Boolean = false): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        bg.draw(c, w.toFloat(), h.toFloat())
        if (phrase != null) drawPhrase(c, w.toFloat(), h.toFloat(), phrase, inPreview)
        return bmp
    }
}

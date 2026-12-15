package com.lien.gratitudewall

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Date

/**
 * 공감 게시판 (Firebase).
 * - posts/{id}: text, lang, uid, wk("ko_2026-W50"), createdAt, likes, reports, hidden
 * - posts/{id}/likes/{uid}, posts/{id}/reports/{uid}: 한 사람당 한 번
 * - 지난주 공감 1~3위 글은 모든 사용자의 감사 문구에 자동으로 추가돼요.
 */
object Community {

    const val MAX_LEN = 80
    /** 출시 때는 읽기 전용: 글·댓글 쓰기를 닫아 둬요 (true로 바꾸면 다시 열려요) */
    const val WRITE_OPEN = false
    private const val HIDE_AT_REPORTS = 3
    private val ZONE: ZoneId = ZoneId.of("Asia/Seoul")

    data class Post(
        val id: String,
        val text: String,
        val likes: Long,
        val reports: Long,
        val uid: String,
        val createdAt: Date?,
        val comments: Long = 0
    )

    data class Comment(val id: String, val text: String, val uid: String)

    fun init(ctx: Context) {
        if (FirebaseApp.getApps(ctx).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setProjectId("gratitude-wallpaper")
                .setApplicationId("1:942439080810:android:59474875b97464327e3b13")
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setStorageBucket("gratitude-wallpaper.firebasestorage.app")
                .build()
            FirebaseApp.initializeApp(ctx.applicationContext, options)
        }
    }

    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance()

    /** 익명 로그인 후 uid 전달 (실패 시 null) */
    fun ensureUser(ctx: Context, done: (String?) -> Unit) {
        init(ctx)
        val auth = FirebaseAuth.getInstance()
        val current = auth.currentUser
        if (current != null) {
            done(current.uid)
            return
        }
        auth.signInAnonymously()
            .addOnSuccessListener { done(it.user?.uid) }
            .addOnFailureListener { done(null) }
    }

    // ---------- 주 계산 (한국 시간, 월요일 시작) ----------

    private fun monday(weeksAgo: Long): LocalDate =
        LocalDate.now(ZONE).minusWeeks(weeksAgo).with(WeekFields.ISO.dayOfWeek(), 1)

    fun weekKey(lang: String, weeksAgo: Long = 0): String {
        val d = monday(weeksAgo)
        val wf = WeekFields.ISO
        return "%s_%d-W%02d".format(lang, d.get(wf.weekBasedYear()), d.get(wf.weekOfWeekBasedYear()))
    }

    private fun weekRange(weeksAgo: Long): Pair<Date, Date> {
        val start = monday(weeksAgo).atStartOfDay(ZONE).toInstant()
        return Date.from(start) to Date.from(start.plusSeconds(7L * 24 * 3600))
    }

    // ---------- 글 확인 ----------

    private val banned = listOf("시발", "씨발", "병신", "개새", "좆", "꺼져", "fuck", "đụ", "địt", "lồn", "cặc")
    private val phone = Regex("""\d{2,4}[-.\s]?\d{3,4}[-.\s]?\d{4}""")
    private val link = Regex("""(https?://|www\.|\.com|\.kr|\.vn)""", RegexOption.IGNORE_CASE)

    /** 올리면 안 되는 글이면 이유(키)를, 괜찮으면 null */
    fun problem(text: String): String? {
        val t = text.trim()
        if (t.isEmpty()) return "empty"
        if (t.length > MAX_LEN) return "long"
        val lower = t.lowercase()
        if (banned.any { lower.contains(it) }) return "bad"
        if (phone.containsMatchIn(t) || link.containsMatchIn(t)) return "private"
        return null
    }

    // ---------- 읽기 / 쓰기 ----------

    fun add(ctx: Context, lang: String, text: String, done: (Boolean) -> Unit) {
        ensureUser(ctx) { uid ->
            if (uid == null) { done(false); return@ensureUser }
            val data = hashMapOf<String, Any>(
                "text" to text.trim(),
                "lang" to lang,
                "uid" to uid,
                "wk" to weekKey(lang),
                "createdAt" to FieldValue.serverTimestamp(),
                "likes" to 0L,
                "reports" to 0L,
                "hidden" to false
            )
            db().collection("posts").add(data)
                .addOnSuccessListener { done(true) }
                .addOnFailureListener { done(false) }
        }
    }

    /** 해당 주의 글 (숨김/신고 3회 이상 제외), 공감 많은 순 */
    fun list(ctx: Context, lang: String, weeksAgo: Long, done: (List<Post>?) -> Unit) {
        init(ctx)
        db().collection("posts")
            .whereEqualTo("wk", weekKey(lang, weeksAgo))
            .limit(500)
            .get()
            .addOnSuccessListener { snap ->
                val posts = snap.documents.mapNotNull { d ->
                    val text = d.getString("text") ?: return@mapNotNull null
                    if (d.getBoolean("hidden") == true) return@mapNotNull null
                    val reports = d.getLong("reports") ?: 0L
                    if (reports >= HIDE_AT_REPORTS) return@mapNotNull null
                    Post(d.id, text, d.getLong("likes") ?: 0L, reports, d.getString("uid") ?: "", d.getTimestamp("createdAt")?.toDate(), d.getLong("comments") ?: 0L)
                }.sortedWith(compareByDescending<Post> { it.likes }.thenByDescending { it.createdAt?.time ?: Long.MAX_VALUE })
                done(posts)
            }
            .addOnFailureListener { done(null) }
    }

    private fun bump(ctx: Context, postId: String, sub: String, field: String, done: (Boolean) -> Unit) {
        ensureUser(ctx) { uid ->
            if (uid == null) { done(false); return@ensureUser }
            val ref = db().collection("posts").document(postId)
            db().runBatch { b ->
                b.set(ref.collection(sub).document(uid), hashMapOf<String, Any>())
                b.update(ref, field, FieldValue.increment(1))
            }
                .addOnSuccessListener { done(true) }
                .addOnFailureListener { done(false) }
        }
    }

    // ---------- 댓글 ----------

    fun comments(ctx: Context, postId: String, done: (List<Comment>?) -> Unit) {
        init(ctx)
        db().collection("posts").document(postId).collection("comments")
            .orderBy("createdAt")
            .limit(200)
            .get()
            .addOnSuccessListener { snap ->
                done(snap.documents.mapNotNull { d ->
                    val t = d.getString("text") ?: return@mapNotNull null
                    Comment(d.id, t, d.getString("uid") ?: "")
                })
            }
            .addOnFailureListener { done(null) }
    }

    fun addComment(ctx: Context, postId: String, text: String, done: (Boolean) -> Unit) {
        ensureUser(ctx) { uid ->
            if (uid == null) { done(false); return@ensureUser }
            val post = db().collection("posts").document(postId)
            val ref = post.collection("comments").document()
            db().runBatch { b ->
                b.set(ref, hashMapOf<String, Any>("text" to text.trim(), "uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                b.update(post, "comments", FieldValue.increment(1))
            }
                .addOnSuccessListener { done(true) }
                .addOnFailureListener { done(false) }
        }
    }

    fun deleteComment(ctx: Context, postId: String, commentId: String, done: () -> Unit) {
        val post = db().collection("posts").document(postId)
        db().runBatch { b ->
            b.delete(post.collection("comments").document(commentId))
            b.update(post, "comments", FieldValue.increment(-1))
        }.addOnCompleteListener { done() }
    }

    /** 내 공감글에 새로 달린 댓글 수 (마지막으로 본 뒤로) */
    fun countNewComments(ctx: Context, done: (Int) -> Unit) {
        ensureUser(ctx) { uid ->
            if (uid == null) return@ensureUser
            db().collection("posts").whereEqualTo("uid", uid).limit(100).get()
                .addOnSuccessListener { snap ->
                    done(snap.documents.sumOf { d ->
                        ((d.getLong("comments") ?: 0L).toInt() - Prefs.seenComments(ctx, d.id)).coerceAtLeast(0)
                    })
                }
        }
    }

    /** 어떤 배경 때문에 광고를 봤는지 기록 (나중에 배경별 기부금·기부왕 계산용) */
    fun logView(ctx: Context, bgId: String, kind: String) {
        ensureUser(ctx) { uid ->
            if (uid == null) return@ensureUser
            val data = hashMapOf<String, Any>(
                "bg" to bgId,
                "kind" to kind,
                "uid" to uid,
                "lang" to Prefs.lang(ctx),
                "at" to FieldValue.serverTimestamp()
            )
            db().collection("views").add(data)
        }
    }

    /**
     * 이번 주(월요일부터) 배경별로 몇 번 적용됐는지. BEST를 '많이 고른 순'으로 줄 세우는 데만 써요.
     * 숫자는 화면에 보여 주지 않아요. 읽지 못하면(인터넷, 보안 규칙) null.
     */
    fun weeklyApplies(ctx: Context, done: (Map<String, Int>?) -> Unit) {
        init(ctx)
        val (start, _) = weekRange(0)
        db().collection("views")
            .whereGreaterThanOrEqualTo("at", start)
            .limit(3000)
            .get()
            .addOnSuccessListener { snap ->
                val counts = HashMap<String, Int>()
                snap.documents.forEach { d ->
                    if (d.getString("kind") != "live") return@forEach
                    val bg = d.getString("bg") ?: return@forEach
                    counts[bg] = (counts[bg] ?: 0) + 1
                }
                done(counts)
            }
            .addOnFailureListener { done(null) }
    }

    fun like(ctx: Context, postId: String, done: (Boolean) -> Unit) = bump(ctx, postId, "likes", "likes", done)
    fun report(ctx: Context, postId: String, done: (Boolean) -> Unit) = bump(ctx, postId, "reports", "reports", done)

    /** 지난주 1~3위를 가져와 감사 문구에 추가 (앱을 열 때마다 확인) */
    fun refreshWinners(ctx: Context) {
        val lang = Prefs.lang(ctx)
        list(ctx, lang, 1) { posts ->
            if (posts == null) return@list
            val (start, end) = weekRange(1)
            val top = posts
                .filter { it.likes >= 1 }
                .filter { p -> p.createdAt?.let { !it.before(start) && it.before(end) } ?: false }
                .take(3)
                .map { it.text }
            if (top.isNotEmpty()) Prefs.addWinners(ctx, lang, top)
        }
    }
}

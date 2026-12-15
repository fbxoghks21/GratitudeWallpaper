package com.lien.gratitudewall

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Calendar

/**
 * 아침 알림: 월·수·토 아침 8시쯤 "오늘의 배경과 문장이 왔어요" (켠 사람만, 처음엔 꺼져 있어요).
 * 매일 8시쯤 깨어나서 그 요일일 때만 알림을 띄워요. 정확한 시각 대신 대략적인 시각이라 특별한 권한이 필요 없어요.
 * (예전 '매일 감사 알림'과는 다른 이름·설정값을 써서, 예전 알림을 지우는 코드와 부딪치지 않아요)
 */
object Morning {
    private const val CHANNEL = "morning_wall"
    private const val NOTI_ID = 3108
    private const val HOUR = 8
    private val DAYS = setOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.SATURDAY)

    private fun sp(ctx: Context) = ctx.getSharedPreferences("gratitude", Context.MODE_PRIVATE)
    fun isOn(ctx: Context): Boolean = sp(ctx).getBoolean("morning_on", false)
    /** 첫 적용 뒤에 "아침 알림 받을까요?"를 이미 물어봤는지 (한 번만 물어요) */
    fun asked(ctx: Context): Boolean = sp(ctx).getBoolean("morning_asked", false)
    fun setAsked(ctx: Context) = sp(ctx).edit().putBoolean("morning_asked", true).apply()

    fun setOn(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean("morning_on", on).putBoolean("morning_asked", true).apply()
        if (on) schedule(ctx) else cancel(ctx)
    }

    private fun pending(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, MorningReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, next.timeInMillis, AlarmManager.INTERVAL_DAY, pending(ctx))
    }

    fun cancel(ctx: Context) {
        (ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.cancel(pending(ctx))
    }

    fun show(ctx: Context) {
        if (!isOn(ctx)) return
        if (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) !in DAYS) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val vi = Prefs.lang(ctx) == "vi"
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL, if (vi) "Nhắc buổi sáng" else "아침 알림", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            ctx, 2,
            Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_TODAY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_tab_today)
            .setContentTitle(if (vi) "Hình nền và câu hôm nay đã đến ☀️" else "오늘의 배경과 문장이 왔어요 ☀️")
            .setContentText(if (vi) "Chạm để xem hình nền mới" else "눌러서 새 배경 구경하기")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTI_ID, n)
    }
}

/** 알람이 울리면 알림을 띄워요 (앱 안에서만 부르는 수신기) */
class MorningReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) = Morning.show(context)
}

/** 휴대폰을 다시 켜면 알람이 지워지므로 다시 걸어요 */
class MorningBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && Morning.isOn(context)) Morning.schedule(context)
    }
}

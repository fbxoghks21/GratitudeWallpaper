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

/** 매일 밤 9시쯤 '오늘 감사 한 줄' 알림 (켠 사람만). 정확한 시각 대신 대략적인 시각이라 특별한 권한이 필요 없어요 */
object Reminder {
    private const val CHANNEL = "daily_gratitude"
    private const val NOTI_ID = 2109
    private const val HOUR = 21

    private fun sp(ctx: Context) = ctx.getSharedPreferences("gratitude", Context.MODE_PRIVATE)
    fun isOn(ctx: Context): Boolean = sp(ctx).getBoolean("reminder_on", false)

    fun setOn(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean("reminder_on", on).apply()
        if (on) schedule(ctx) else cancel(ctx)
    }

    private fun pending(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, ReminderReceiver::class.java),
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val vi = Prefs.lang(ctx) == "vi"
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.createNotificationChannel(NotificationChannel(
            CHANNEL, if (vi) "Nhắc biết ơn mỗi ngày" else "매일 감사 알림", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            ctx, 1,
            Intent(ctx, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_PHRASE)
                .putExtra(MainActivity.EXTRA_WRITE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(if (vi) "Hôm nay bạn biết ơn điều gì?" else "오늘 감사했던 일 하나 떠올려 볼까요?")
            .setContentText(if (vi) "Chạm để viết một lời biết ơn" else "눌러서 감사 한 줄 쓰기")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTI_ID, n)
    }
}

/** 알람이 울리면 알림을 띄워요 (앱 안에서만 부르는 수신기) */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) = Reminder.show(context)
}

/** 휴대폰을 다시 켜면 알람이 지워지므로 다시 걸어요 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && Reminder.isOn(context)) Reminder.schedule(context)
    }
}

package com.feath3red.matcha

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

fun nextReminder(now: ZonedDateTime, minuteOfDay: Int): ZonedDateTime {
    val today = now.withHour(minuteOfDay / 60).withMinute(minuteOfDay % 60).withSecond(0).withNano(0)
    return if (today.isAfter(now)) today else today.plusDays(1)
}

/** A daily alarm. Reply consent is stored independently of imported settings. */
class StreakReminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = Settings.open(context)
        try {
            if (intent.action == ACTION && settings[Keys.streakReminder]) {
                val sent = runCatching {
                    val store = ReplyStore(context)
                    val plan = store.plan()
                    if (plan.enabled && plan.minute == settings[Keys.streakMinute]) {
                        store.run(context, plan.minute, StreakReplies.targets())
                    } else 0
                }.getOrDefault(0)
                try { notify(localized(context, settings), sent) } catch (_: SecurityException) {}
            }
        } finally { schedule(context, settings) }
    }

    private fun notify(context: Context, sent: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL, context.getString(R.string.streak_title), NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val open = TIKTOK_PACKAGES.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(context, MainActivity::class.java)
        manager.notify(
            1,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_flame)
                .setContentTitle(context.getString(R.string.streak_notice_title))
                .setContentText(if (sent > 0) context.getString(R.string.reply_count, sent) else context.getString(R.string.streak_notice_text))
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
                .build(),
        )
    }

    companion object {
        private const val ACTION = "com.feath3red.matcha.STREAK"
        private const val CHANNEL = "streak"

        fun schedule(context: Context, settings: Settings) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val pending = PendingIntent.getBroadcast(
                context, 0, Intent(context, StreakReminder::class.java).setAction(ACTION),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            if (!settings[Keys.streakReminder]) return alarms.cancel(pending)
            val at = nextReminder(ZonedDateTime.now(), settings[Keys.streakMinute])
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), pending)
        }
    }
}

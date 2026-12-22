package com.feath3red.matcha.hooks
import android.app.*
import android.content.*
import com.feath3red.matcha.*
import java.time.ZonedDateTime

class Daily : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            Matcha.sync(context)
            val cfg = Matcha.config
            if (!cfg[Keys.streakReminder] || intent.action != ACTION) return
            val store = ReplyStore(context)
            val sent = if (store.plan().enabled)
                store.run(context,cfg[Keys.streakMinute],StreakReplies.targets(context)) else 0
            val nm=context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(NotificationChannel("matcha_streak","MaTcha · Огоньки",3))
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
            val message = if (sent>0) "Передано в TikTok: $sent. Проверьте доставку." else "Проверьте чаты и напишите друзьям."
            nm.notify("MaTcha", 203, Notification.Builder(context,"matcha_streak")
                .setContentTitle("MaTcha · Огоньки 🔥").setContentText(message)
                .setSmallIcon(android.R.drawable.ic_dialog_info).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context,203,open,PendingIntent.FLAG_IMMUTABLE)).build())
        } catch (_:Exception) {} finally { schedule(context) }
    }
    companion object {
        const val ACTION = "com.feath3red.matcha.DAILY"
        fun precise(ctx:Context)=android.os.Build.VERSION.SDK_INT<31||ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms()==true
        fun ensure(ctx: Context) {
            try {
                if (PendingIntent.getBroadcast(ctx,203,Intent(ctx,Daily::class.java).setAction(ACTION),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE) == null) schedule(ctx)
            } catch (_: Exception) {}
        }
        fun schedule(ctx: Context) {
            try {
                val pending = PendingIntent.getBroadcast(ctx,203,Intent(ctx,Daily::class.java).setAction(ACTION),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                val alarms=ctx.getSystemService(AlarmManager::class.java) ?: return
                val cfg=Matcha.config
                if (!cfg[Keys.streakReminder]) return alarms.cancel(pending)
                val min=cfg[Keys.streakMinute]
                val now=ZonedDateTime.now()
                val at=now.withHour(min/60).withMinute(min%60).withSecond(0).withNano(0)
                val next=if(at>now) at else at.plusDays(1)
                val whenMs=next.toInstant().toEpochMilli()
                if(precise(ctx)){
                    try{alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,whenMs,pending);return}
                    catch(_:SecurityException){}
                }
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,whenMs,pending)
            } catch (_:Exception) {}
        }
    }
}

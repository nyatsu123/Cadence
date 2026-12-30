package com.banbiao.app.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.banbiao.app.MainActivity
import com.banbiao.app.R

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra(ReminderScheduler.EXTRA_TEXT).orEmpty()
        val date = intent.getStringExtra(ReminderScheduler.EXTRA_DATE).orEmpty()
        if (text.isBlank()) return
        ReminderScheduler.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            4100,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_memo_notification)
            .setContentTitle(if (date.isBlank()) "今日备忘" else "$date 的备忘")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(
                intent.getStringExtra(ReminderScheduler.EXTRA_MEMO_ID).hashCode() and 0x7fffffff,
                notification,
            )
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val state = com.banbiao.app.data.StateStore(context).load()
        ReminderScheduler.sync(context, state)
    }
}

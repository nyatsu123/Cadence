package com.banbiao.app.core

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.banbiao.app.data.AppState
import com.banbiao.app.data.Memo

/** Schedules one alarm per future memo reminder. All state stays in SharedPreferences. */
object ReminderScheduler {
    const val CHANNEL_ID = "cadence_memo_reminder"
    const val EXTRA_MEMO_ID = "memo_id"
    const val EXTRA_DATE = "memo_date"
    const val EXTRA_TEXT = "memo_text"
    private const val PREFS = "banbiao.reminders"
    private const val KEY_IDS = "scheduled_ids"

    private fun alarmManager(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pendingIntent(context: Context, memo: Memo, dateKey: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_MEMO_ID, memo.id)
            putExtra(EXTRA_DATE, dateKey)
            putExtra(EXTRA_TEXT, memo.text)
            action = context.packageName + ".MEMO_REMINDER." + memo.id
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode(memo.id), intent, flags)
    }

    private fun requestCode(id: String): Int = id.hashCode() and 0x7fffffff

    fun sync(context: Context, state: AppState) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().forEach { id ->
            cancelById(context, id)
        }
        val now = System.currentTimeMillis()
        val scheduled = buildSet {
            state.memos.forEach { (key, list) ->
                list.forEach { memo ->
                    if (!memo.done && memo.remindAt > now) {
                        schedule(context, key, memo)
                        add(memo.id)
                    }
                }
            }
        }
        prefs.edit().putStringSet(KEY_IDS, scheduled).apply()
    }

    private fun schedule(context: Context, dateKey: String, memo: Memo) {
        val manager = alarmManager(context)
        val pending = pendingIntent(context, memo, dateKey)
        val canExact = Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
        if (canExact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, memo.remindAt, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, memo.remindAt, pending)
        }
    }

    fun cancel(context: Context, memo: Memo) = cancelById(context, memo.id)

    private fun cancelById(context: Context, id: String) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = context.packageName + ".MEMO_REMINDER." + id
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getBroadcast(context, requestCode(id), intent, flags)
        alarmManager(context).cancel(pending)
        pending.cancel()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "今日备忘提醒",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "按设定时间提醒当天工作中的注意事项"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }
}

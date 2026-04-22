package com.aspartame.remindme.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.data.ReminderEntity
import com.aspartame.remindme.receiver.ReminderAlarmReceiver
import java.util.Calendar

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(reminder: ReminderEntity) {
        if (!reminder.enabled) return
        val manager = alarmManager ?: return
        val triggerAtMillis = reminder.triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + MIN_SCHEDULE_LEAD_MS)
        val pendingIntent = reminderPendingIntent(reminder.id)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
                Log.w(TAG, "Exact alarms not allowed, using inexact fallback for reminder ${reminder.id}")
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (securityException: SecurityException) {
            Log.w(TAG, "Exact alarm scheduling failed, falling back for reminder ${reminder.id}", securityException)
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancel(reminderId: Long) {
        alarmManager?.cancel(reminderPendingIntent(reminderId))
    }

    fun scheduleAcknowledgementRepeat(reminderId: Long, triggerAtMillis: Long? = null) {
        val manager = alarmManager ?: return
        val repeatMinutes = AppSettings.acknowledgementRepeatMinutes(context)
        if (repeatMinutes <= 0) return
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis ?: (System.currentTimeMillis() + repeatMinutes * 60_000L),
            acknowledgementPendingIntent(reminderId)
        )
    }

    fun cancelAcknowledgementRepeat(reminderId: Long) {
        alarmManager?.cancel(acknowledgementPendingIntent(reminderId))
    }

    fun canScheduleExactAlarms(): Boolean {
        val manager = alarmManager ?: return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
    }

    private fun reminderPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun acknowledgementPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
            .putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            .putExtra(ReminderAlarmReceiver.EXTRA_REPEAT_NOTIFICATION_ONLY, true)
        return PendingIntent.getBroadcast(
            context,
            (reminderId + ACK_REPEAT_REQUEST_OFFSET).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "ReminderScheduler"
        private const val MIN_SCHEDULE_LEAD_MS = 5_000L
        private const val ACK_REPEAT_REQUEST_OFFSET = 100_000L

        fun computeNextTrigger(reminder: ReminderEntity): Long? {
            return when (RepeatType.fromStoredValue(reminder.repeatType)) {
                RepeatType.ONE_TIME -> null
                RepeatType.DAILY -> reminder.triggerAtMillis + 24L * 60L * 60L * 1000L
                RepeatType.WEEKLY -> reminder.triggerAtMillis + 7L * 24L * 60L * 60L * 1000L
                RepeatType.CUSTOM -> reminder.repeatIntervalMillis?.let { reminder.triggerAtMillis + it }
                RepeatType.MONTHLY -> {
                    val calendar = Calendar.getInstance().apply {
                        timeInMillis = reminder.triggerAtMillis
                    }
                    calendar.add(Calendar.MONTH, 1)
                    calendar.timeInMillis
                }
            }
        }
    }
}

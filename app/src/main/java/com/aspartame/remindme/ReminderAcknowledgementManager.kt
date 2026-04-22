package com.aspartame.remindme

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.aspartame.remindme.ui.AlertOverlayService
import com.aspartame.remindme.data.ReminderDatabase
import com.aspartame.remindme.data.ReminderEntity
import com.aspartame.remindme.scheduler.ReminderScheduler
import com.aspartame.remindme.scheduler.RepeatType

object ReminderAcknowledgementManager {

    suspend fun acknowledge(context: Context, reminder: ReminderEntity, deleteOneTime: Boolean) {
        val appContext = context.applicationContext
        val dao = ReminderDatabase.getInstance(appContext).reminderDao()

        AlertSoundPlayer.stop()
        appContext.stopService(android.content.Intent(appContext, AlertOverlayService::class.java))
        ReminderScheduler(appContext).cancelAcknowledgementRepeat(reminder.id)
        NotificationManagerCompat.from(appContext).cancel(reminder.id.toInt())

        if (deleteOneTime && RepeatType.fromStoredValue(reminder.repeatType) == RepeatType.ONE_TIME) {
            dao.delete(reminder)
            return
        }

        dao.update(
            reminder.copy(
                awaitingAcknowledgement = false,
                lastTriggeredAtMillis = null
            )
        )
    }
}

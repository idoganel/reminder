package com.aspartame.remindme.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aspartame.remindme.data.ReminderDatabase
import com.aspartame.remindme.scheduler.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val dao = ReminderDatabase.getInstance(context).reminderDao()
            val reminders = dao.getEnabledReminders()
            val awaitingAcknowledgement = dao.getAwaitingAcknowledgementReminders()
            val scheduler = ReminderScheduler(context)
            reminders.forEach { scheduler.schedule(it) }
            awaitingAcknowledgement.forEach { scheduler.scheduleAcknowledgementRepeat(it.id) }
            pendingResult.finish()
        }
    }
}

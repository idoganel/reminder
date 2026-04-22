package com.aspartame.remindme.receiver

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.ActivityOptions
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.net.toUri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.R
import com.aspartame.remindme.ReminderAcknowledgementManager
import com.aspartame.remindme.data.ReminderDatabase
import com.aspartame.remindme.scheduler.ReminderScheduler
import com.aspartame.remindme.scheduler.RepeatType
import com.aspartame.remindme.ui.AlarmAlertActivity
import com.aspartame.remindme.ui.AlertOverlayService
import com.aspartame.remindme.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0) return
        if (intent.action == ACTION_ACKNOWLEDGE_REMINDER) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                ReminderDatabase.getInstance(context).reminderDao().getById(reminderId)?.let { reminder ->
                    ReminderAcknowledgementManager.acknowledge(
                        context,
                        reminder,
                        deleteOneTime = RepeatType.fromStoredValue(reminder.repeatType) == RepeatType.ONE_TIME
                    )
                }
                pendingResult.finish()
            }
            return
        }
        val repeatNotificationOnly = intent.getBooleanExtra(EXTRA_REPEAT_NOTIFICATION_ONLY, false)

        Log.d(TAG, "Alarm received for reminder $reminderId repeatOnly=$repeatNotificationOnly")
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val db = ReminderDatabase.getInstance(context)
            val dao = db.reminderDao()
            val reminder = dao.getById(reminderId)
            if (reminder != null) {
                if (repeatNotificationOnly && !reminder.awaitingAcknowledgement) {
                    pendingResult.finish()
                    return@launch
                }

                val scheduler = ReminderScheduler(context)
                val acknowledgedState = reminder.copy(
                    awaitingAcknowledgement = true,
                    lastTriggeredAtMillis = System.currentTimeMillis()
                )
                dao.update(acknowledgedState)
                showNotification(context, acknowledgedState)
                scheduler.scheduleAcknowledgementRepeat(reminder.id)
                if (!repeatNotificationOnly) {
                    maybeStartOverlayService(context, acknowledgedState)
                    launchAlertActivity(context, acknowledgedState)
                }

                if (!repeatNotificationOnly) {
                    val nextTrigger = ReminderScheduler.computeNextTrigger(reminder)
                    if (nextTrigger == null || RepeatType.fromStoredValue(reminder.repeatType) == RepeatType.ONE_TIME) {
                        dao.update(acknowledgedState.copy(enabled = false))
                    } else {
                        val updated = acknowledgedState.copy(triggerAtMillis = nextTrigger, enabled = true)
                        dao.update(updated)
                        scheduler.schedule(updated)
                    }
                }
            }
            pendingResult.finish()
        }
    }

    private fun showNotification(context: Context, reminder: com.aspartame.remindme.data.ReminderEntity) {
        val channelId = channelIdForSettings(context)
        createChannel(context, channelId)
        val reminderId = reminder.id
        val description = reminder.description

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Notification permission missing for reminder $reminderId")
            return
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_FIRED_REMINDER_ID, reminderId)
                .setData("remindme://fired/$reminderId/${reminder.lastTriggeredAtMillis ?: 0L}".toUri()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val acknowledgeIntent = PendingIntent.getBroadcast(
            context,
            (reminderId + ACKNOWLEDGE_REQUEST_OFFSET).toInt(),
            Intent(context, ReminderAlarmReceiver::class.java)
                .setAction(ACTION_ACKNOWLEDGE_REMINDER)
                .putExtra(EXTRA_REMINDER_ID, reminderId)
                .setData("remindme://ack/$reminderId/${reminder.lastTriggeredAtMillis ?: 0L}".toUri()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fullScreenIntent = PendingIntent.getActivity(
            context,
            (reminderId + FULL_SCREEN_REQUEST_OFFSET).toInt(),
            Intent(context, AlarmAlertActivity::class.java)
                .putExtra(EXTRA_OPEN_FIRED_REMINDER_ID, reminderId)
                .setData("remindme://alarm/$reminderId/${reminder.lastTriggeredAtMillis ?: 0L}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = description.ifBlank { context.getString(R.string.notification_default_body) }
        val soundUri = AppSettings.notificationSoundUri(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setChannelId(channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_title_due))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setSound(soundUri)
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenIntent, true)
            .setVibrate(if (AppSettings.vibrateEnabled(context)) longArrayOf(0, 350, 250, 350) else longArrayOf(0))
            .addAction(0, context.getString(R.string.acknowledge_action), acknowledgeIntent)
            .build()

        NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
    }

    private fun createChannel(context: Context, channelId: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val soundUri = AppSettings.notificationSoundUri(context)
        if (manager.getNotificationChannel(channelId) != null) return
        val channel = NotificationChannel(
            channelId,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setSound(
                soundUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(AppSettings.vibrateEnabled(context))
        }
        manager.createNotificationChannel(channel)
    }

    private fun channelIdForSettings(context: Context): String {
        val soundKey = AppSettings.notificationSoundUri(context).toString().hashCode().toUInt().toString(16)
        val vibrateKey = if (AppSettings.vibrateEnabled(context)) "v1" else "v0"
        return String.format(Locale.US, "%s_%s_%s", CHANNEL_ID, soundKey, vibrateKey)
    }

    private fun launchAlertActivity(
        context: Context,
        reminder: com.aspartame.remindme.data.ReminderEntity
    ) {
        val intent = Intent(context, AlarmAlertActivity::class.java)
            .putExtra(EXTRA_OPEN_FIRED_REMINDER_ID, reminder.id)
            .setData("remindme://launch/${
                reminder.id
            }/${reminder.lastTriggeredAtMillis ?: 0L}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                context.startActivity(intent, ActivityOptions.makeBasic().toBundle())
            } else {
                context.startActivity(intent)
            }
        }.onFailure {
            Log.w(TAG, "Direct alert activity launch was blocked; notification fallback remains active", it)
        }
    }

    private fun maybeStartOverlayService(
        context: Context,
        reminder: com.aspartame.remindme.data.ReminderEntity
    ) {
        if (!AppSettings.aggressiveAlertEnabled(context)) return
        if (!Settings.canDrawOverlays(context)) return

        val intent = Intent(context, AlertOverlayService::class.java)
            .putExtra(AlertOverlayService.EXTRA_REMINDER_ID, reminder.id)

        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            Log.w(TAG, "Unable to start overlay service", it)
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REPEAT_NOTIFICATION_ONLY = "extra_repeat_notification_only"
        const val EXTRA_OPEN_FIRED_REMINDER_ID = "extra_open_fired_reminder_id"
        private const val ACTION_ACKNOWLEDGE_REMINDER = "com.aspartame.remindme.action.ACKNOWLEDGE_REMINDER"
        private const val CHANNEL_ID = "reminders"
        private const val TAG = "ReminderAlarmReceiver"
        private const val FULL_SCREEN_REQUEST_OFFSET = 200_000L
        private const val ACKNOWLEDGE_REQUEST_OFFSET = 300_000L
    }
}

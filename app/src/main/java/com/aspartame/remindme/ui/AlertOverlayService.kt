package com.aspartame.remindme.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.AlertSoundPlayer
import com.aspartame.remindme.R
import com.aspartame.remindme.TimeFormatters
import com.aspartame.remindme.databinding.ActivityAlarmAlertBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
class AlertOverlayService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var binding: ActivityAlarmAlertBinding? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val reminderId = intent?.getLongExtra(EXTRA_REMINDER_ID, -1L) ?: -1L
        val previewMode = intent?.getBooleanExtra(EXTRA_PREVIEW_MODE, false) ?: false
        if ((!previewMode && reminderId <= 0L) || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(FOREGROUND_ID, buildForegroundNotification(reminderId))
        showOverlay(reminderId, previewMode, intent)
        return START_NOT_STICKY
    }

    private fun showOverlay(reminderId: Long, previewMode: Boolean, sourceIntent: Intent?) {
        removeOverlay()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val inflated = ActivityAlarmAlertBinding.inflate(LayoutInflater.from(this))
        binding = inflated

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        inflated.root.findViewById<FrameLayout>(android.R.id.content)
        serviceScope.launch {
            if (previewMode) {
                val previewTime = sourceIntent?.getLongExtra(
                    AlarmAlertActivity.EXTRA_PREVIEW_TIME_MILLIS,
                    System.currentTimeMillis()
                ) ?: System.currentTimeMillis()
                inflated.timeText.text = TimeFormatters.formatTime(this@AlertOverlayService, previewTime)
                inflated.dateText.text = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
                    .format(java.util.Date(previewTime))
                inflated.descriptionText.text = sourceIntent?.getStringExtra(AlarmAlertActivity.EXTRA_PREVIEW_DESCRIPTION)
                    .orEmpty()
                    .ifBlank { getString(R.string.test_alert_message) }
                inflated.rescheduleButton.isEnabled = false
                inflated.rescheduleButton.alpha = 0.5f
                inflated.rescheduleButton.setOnClickListener { stopSelf() }
                inflated.okButton.setOnClickListener { stopSelf() }
                inflated.openAppButton.text = getString(R.string.close_action)
                inflated.openAppButton.setOnClickListener { stopSelf() }

                windowManager?.addView(inflated.root, params)
                AlertSoundPlayer.playPreview(
                    this@AlertOverlayService,
                    sourceIntent.previewSoundUri()
                )
                return@launch
            }

            val reminder = com.aspartame.remindme.data.ReminderDatabase.getInstance(this@AlertOverlayService)
                .reminderDao()
                .getById(reminderId)
            if (reminder == null || !reminder.awaitingAcknowledgement) {
                stopSelf()
                return@launch
            }

            val time = reminder.lastTriggeredAtMillis ?: reminder.triggerAtMillis
            inflated.timeText.text = TimeFormatters.formatTime(this@AlertOverlayService, time)
            inflated.dateText.text = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
                .format(java.util.Date(time))
            inflated.descriptionText.text = reminder.description.ifBlank {
                getString(R.string.notification_default_body)
            }
            val oneTime = com.aspartame.remindme.scheduler.RepeatType.fromStoredValue(reminder.repeatType) ==
                com.aspartame.remindme.scheduler.RepeatType.ONE_TIME
            inflated.rescheduleButton.isEnabled = oneTime
            inflated.rescheduleButton.alpha = if (oneTime) 1f else 0.5f

            inflated.okButton.setOnClickListener {
                serviceScope.launch {
                    com.aspartame.remindme.ReminderAcknowledgementManager.acknowledge(
                        this@AlertOverlayService,
                        reminder,
                        deleteOneTime = oneTime
                    )
                    stopSelf()
                }
            }
            inflated.rescheduleButton.setOnClickListener {
                if (!oneTime) return@setOnClickListener
                serviceScope.launch {
                    com.aspartame.remindme.ReminderAcknowledgementManager.acknowledge(
                        this@AlertOverlayService,
                        reminder,
                        deleteOneTime = false
                    )
                    startActivity(
                        Intent(this@AlertOverlayService, ReminderEditorActivity::class.java)
                            .putExtra(ReminderEditorActivity.EXTRA_REMINDER_ID, reminder.id)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    stopSelf()
                }
            }
            inflated.openAppButton.setOnClickListener {
                startActivity(
                    Intent(this@AlertOverlayService, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                stopSelf()
            }

            windowManager?.addView(inflated.root, params)
            AlertSoundPlayer.play(this@AlertOverlayService)
        }
    }

    private fun buildForegroundNotification(reminderId: Long): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                OVERLAY_CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager?.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            reminderId.toInt(),
            Intent(this, AlarmAlertActivity::class.java)
                .putExtra(com.aspartame.remindme.receiver.ReminderAlarmReceiver.EXTRA_OPEN_FIRED_REMINDER_ID, reminderId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, OVERLAY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title_due))
            .setContentText(getString(R.string.overlay_service_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    private fun removeOverlay() {
        binding?.root?.let { root ->
            runCatching { windowManager?.removeView(root) }
        }
        binding = null
    }

    override fun onDestroy() {
        AlertSoundPlayer.stop()
        removeOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_PREVIEW_MODE = "extra_preview_mode"
        private const val FOREGROUND_ID = 9001
        private const val OVERLAY_CHANNEL_ID = "alert_overlay"
    }
}

private fun Intent?.previewSoundUri(): Uri? {
    if (this == null) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(AlarmAlertActivity.EXTRA_PREVIEW_SOUND_URI, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(AlarmAlertActivity.EXTRA_PREVIEW_SOUND_URI)
    }
}

package com.aspartame.remindme.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aspartame.remindme.AlertSoundPlayer
import com.aspartame.remindme.ReminderAcknowledgementManager
import com.aspartame.remindme.TimeFormatters
import com.aspartame.remindme.data.ReminderDatabase
import com.aspartame.remindme.data.ReminderEntity
import com.aspartame.remindme.databinding.ActivityAlarmAlertBinding
import com.aspartame.remindme.receiver.ReminderAlarmReceiver
import com.aspartame.remindme.scheduler.RepeatType
import kotlinx.coroutines.launch

class AlarmAlertActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAlarmAlertBinding
    private var reminder: ReminderEntity? = null
    private var previewMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureWindowForAlarm()

        binding = ActivityAlarmAlertBinding.inflate(layoutInflater)
        setContentView(binding.root)

        previewMode = intent.getBooleanExtra(EXTRA_PREVIEW_MODE, false)
        if (previewMode) {
            bindPreviewState()
            return
        }

        AlertSoundPlayer.play(this)

        val reminderId = intent.getLongExtra(ReminderAlarmReceiver.EXTRA_OPEN_FIRED_REMINDER_ID, -1L)
        if (reminderId <= 0L) {
            finish()
            return
        }

        binding.okButton.setOnClickListener {
            val currentReminder = reminder ?: return@setOnClickListener
            lifecycleScope.launch {
                ReminderAcknowledgementManager.acknowledge(
                    this@AlarmAlertActivity,
                    currentReminder,
                    deleteOneTime = RepeatType.fromStoredValue(currentReminder.repeatType) == RepeatType.ONE_TIME
                )
                finish()
            }
        }

        binding.rescheduleButton.setOnClickListener {
            val currentReminder = reminder ?: return@setOnClickListener
            lifecycleScope.launch {
                ReminderAcknowledgementManager.acknowledge(
                    this@AlarmAlertActivity,
                    currentReminder,
                    deleteOneTime = false
                )
                startActivity(
                    Intent(this@AlarmAlertActivity, ReminderEditorActivity::class.java)
                        .putExtra(ReminderEditorActivity.EXTRA_REMINDER_ID, currentReminder.id)
                )
                finish()
            }
        }

        binding.openAppButton.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        lifecycleScope.launch {
            val loadedReminder = ReminderDatabase.getInstance(this@AlarmAlertActivity)
                .reminderDao()
                .getById(reminderId)

            if (loadedReminder == null || !loadedReminder.awaitingAcknowledgement) {
                finish()
                return@launch
            }

            reminder = loadedReminder
            bindReminder(loadedReminder)
        }
    }

    private fun bindPreviewState() {
        val previewTime = intent.getLongExtra(EXTRA_PREVIEW_TIME_MILLIS, System.currentTimeMillis())
        val previewDescription = intent.getStringExtra(EXTRA_PREVIEW_DESCRIPTION).orEmpty()
        val previewCanReschedule = intent.getBooleanExtra(EXTRA_PREVIEW_CAN_RESCHEDULE, false)

        binding.timeText.text = TimeFormatters.formatTime(this, previewTime)
        binding.dateText.text = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
            .format(java.util.Date(previewTime))
        binding.descriptionText.text = previewDescription.ifBlank {
            getString(com.aspartame.remindme.R.string.test_alert_message)
        }
        binding.rescheduleButton.isEnabled = previewCanReschedule
        binding.rescheduleButton.alpha = if (previewCanReschedule) 1f else 0.5f
        binding.rescheduleButton.setOnClickListener { finish() }
        binding.okButton.setOnClickListener { finish() }
        binding.openAppButton.text = getString(com.aspartame.remindme.R.string.close_action)
        binding.openAppButton.setOnClickListener { finish() }

        AlertSoundPlayer.playPreview(
            this,
            previewSoundUri()
        )
    }

    private fun previewSoundUri(): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_PREVIEW_SOUND_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_PREVIEW_SOUND_URI)
        }
    }

    private fun bindReminder(reminder: ReminderEntity) {
        val time = reminder.lastTriggeredAtMillis ?: reminder.triggerAtMillis
        binding.timeText.text = TimeFormatters.formatTime(this, time)
        binding.dateText.text = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
            .format(java.util.Date(time))
        binding.descriptionText.text = reminder.description.ifBlank {
            getString(com.aspartame.remindme.R.string.notification_default_body)
        }
        binding.rescheduleButton.isEnabled = RepeatType.fromStoredValue(reminder.repeatType) == RepeatType.ONE_TIME
        binding.rescheduleButton.alpha = if (binding.rescheduleButton.isEnabled) 1f else 0.5f
    }

    private fun configureWindowForAlarm() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    override fun onDestroy() {
        AlertSoundPlayer.stop()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PREVIEW_MODE = "extra_preview_mode"
        const val EXTRA_PREVIEW_TIME_MILLIS = "extra_preview_time_millis"
        const val EXTRA_PREVIEW_DESCRIPTION = "extra_preview_description"
        const val EXTRA_PREVIEW_CAN_RESCHEDULE = "extra_preview_can_reschedule"
        const val EXTRA_PREVIEW_SOUND_URI = "extra_preview_sound_uri"
    }
}

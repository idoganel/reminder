package com.aspartame.remindme.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.ReminderAcknowledgementManager
import com.aspartame.remindme.TimeFormatters
import com.aspartame.remindme.data.ReminderDatabase
import com.aspartame.remindme.data.ReminderEntity
import com.aspartame.remindme.databinding.DialogMainMenuBinding
import com.aspartame.remindme.receiver.ReminderAlarmReceiver
import com.aspartame.remindme.databinding.ActivityMainBinding
import com.aspartame.remindme.scheduler.ReminderScheduler
import com.aspartame.remindme.scheduler.RepeatType
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: ReminderListAdapter
    private var pendingFiredReminderId: Long? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, com.aspartame.remindme.R.string.notifications_permission_denied, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ReminderListAdapter(
            onReminderClicked = { openEditor(it.id) },
            onDeleteClicked = { confirmDelete(it) }
        )

        binding.remindersList.layoutManager = LinearLayoutManager(this)
        binding.remindersList.adapter = adapter

        binding.newReminderCard.setOnClickListener {
            openEditor(null)
        }

        binding.newReminderCard.setOnLongClickListener {
            openEditor(null, RepeatType.DAILY)
            true
        }
        binding.menuButton.setOnClickListener { showMainMenu() }

        requestNotificationPermissionIfNeeded()
        promptForExactAlarmAccessIfNeeded()
        promptForBatteryOptimizationExemptionIfNeeded()
        pendingFiredReminderId = intent.getLongExtra(ReminderAlarmReceiver.EXTRA_OPEN_FIRED_REMINDER_ID, -1L).takeIf { it > 0L }
        observeReminders()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingFiredReminderId = intent.getLongExtra(ReminderAlarmReceiver.EXTRA_OPEN_FIRED_REMINDER_ID, -1L).takeIf { it > 0L }
        maybeShowFiredReminderDialog()
    }

    override fun onResume() {
        super.onResume()
        adapter.refreshPresentation()
    }

    private fun observeReminders() {
        lifecycleScope.launch {
            ReminderDatabase.getInstance(this@MainActivity)
                .reminderDao()
                .observeAll()
                .collectLatest { reminders ->
                    adapter.submitList(reminders)
                    binding.emptyState.text =
                        if (reminders.isEmpty()) getString(com.aspartame.remindme.R.string.no_pending_reminders)
                        else getString(com.aspartame.remindme.R.string.pending_reminders_label)
                    maybeShowFiredReminderDialog()
                }
        }
    }

    private fun confirmDelete(reminder: ReminderEntity) {
        AlertDialog.Builder(this)
            .setTitle(com.aspartame.remindme.R.string.delete_title)
            .setMessage(com.aspartame.remindme.R.string.delete_message)
            .setPositiveButton(com.aspartame.remindme.R.string.delete_action) { _, _ ->
                lifecycleScope.launch {
                    ReminderDatabase.getInstance(this@MainActivity).reminderDao().delete(reminder)
                    ReminderScheduler(this@MainActivity).apply {
                        cancel(reminder.id)
                        cancelAcknowledgementRepeat(reminder.id)
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openEditor(reminderId: Long?, initialRepeatType: RepeatType? = null) {
        val intent = Intent(this, ReminderEditorActivity::class.java)
        reminderId?.let { intent.putExtra(ReminderEditorActivity.EXTRA_REMINDER_ID, it) }
        initialRepeatType?.let { intent.putExtra(ReminderEditorActivity.EXTRA_REPEAT_TYPE, it.name) }
        startActivity(intent)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun showMainMenu() {
        val dialogBinding = DialogMainMenuBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialogBinding.closeButton.setOnClickListener {
            dialog.dismiss()
        }
        dialogBinding.settingsRow.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        dialogBinding.helpRow.setOnClickListener {
            dialog.dismiss()
            showInfoDialog(
                title = getString(com.aspartame.remindme.R.string.help),
                iconRes = com.aspartame.remindme.R.drawable.help_32,
                message = getString(com.aspartame.remindme.R.string.help_text)
            )
        }
        dialogBinding.aboutRow.setOnClickListener {
            dialog.dismiss()
            showInfoDialog(
                title = getString(com.aspartame.remindme.R.string.about),
                iconRes = com.aspartame.remindme.R.drawable.about_32,
                message = getString(com.aspartame.remindme.R.string.about_text)
            )
        }
        dialog.show()
    }

    private fun showInfoDialog(title: String, iconRes: Int, message: String) {
        AlertDialog.Builder(this)
            .setIcon(iconRes)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun promptForExactAlarmAccessIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val scheduler = ReminderScheduler(this)
        if (scheduler.canScheduleExactAlarms()) return

        AlertDialog.Builder(this)
            .setTitle(com.aspartame.remindme.R.string.exact_alarm_title)
            .setMessage(com.aspartame.remindme.R.string.exact_alarm_message)
            .setPositiveButton(com.aspartame.remindme.R.string.open_settings_action) { _, _ ->
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun promptForBatteryOptimizationExemptionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        if (AppSettings.batteryPromptDismissed(this)) return
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isIgnoringBatteryOptimizations(packageName)) return

        AlertDialog.Builder(this)
            .setTitle(com.aspartame.remindme.R.string.battery_optimization_title)
            .setMessage(com.aspartame.remindme.R.string.battery_optimization_message)
            .setPositiveButton(com.aspartame.remindme.R.string.open_settings_action) { _, _ ->
                startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                        .setData(Uri.parse("package:$packageName"))
                )
            }
            .setNegativeButton(android.R.string.cancel) { _, _ ->
                AppSettings.setBatteryPromptDismissed(this, true)
            }
            .show()
    }

    private fun maybeShowFiredReminderDialog() {
        val reminderId = pendingFiredReminderId ?: return
        pendingFiredReminderId = null

        lifecycleScope.launch {
            val reminder = ReminderDatabase.getInstance(this@MainActivity).reminderDao().getById(reminderId)
            if (reminder == null || !reminder.awaitingAcknowledgement) return@launch
            showExpiredReminderDialog(reminder)
        }
    }

    private fun showExpiredReminderDialog(reminder: ReminderEntity) {
        val time = reminder.lastTriggeredAtMillis ?: reminder.triggerAtMillis
        val whenText = TimeFormatters.formatDateTime(this, time)
        val message = reminder.description.ifBlank {
            getString(com.aspartame.remindme.R.string.notification_default_body)
        }

        AlertDialog.Builder(this)
            .setIcon(com.aspartame.remindme.R.drawable.advertisment_32)
            .setTitle(whenText)
            .setMessage(message)
            .setPositiveButton(com.aspartame.remindme.R.string.acknowledge_action) { _, _ ->
                lifecycleScope.launch {
                    acknowledgeReminder(reminder, deleteOneTime = RepeatType.fromStoredValue(reminder.repeatType) == RepeatType.ONE_TIME)
                }
            }
            .apply {
                if (RepeatType.fromStoredValue(reminder.repeatType) == RepeatType.ONE_TIME) {
                    setNegativeButton(com.aspartame.remindme.R.string.reschedule_action) { _, _ ->
                        lifecycleScope.launch {
                            acknowledgeReminder(reminder, deleteOneTime = false)
                            openEditor(reminder.id)
                        }
                    }
                }
            }
            .show()
    }

    private suspend fun acknowledgeReminder(reminder: ReminderEntity, deleteOneTime: Boolean) {
        ReminderAcknowledgementManager.acknowledge(this, reminder, deleteOneTime)
    }
}

package com.aspartame.remindme.ui

import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.NumberPicker
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.R
import com.aspartame.remindme.TimeFormatters
import com.aspartame.remindme.data.ReminderDatabase
import com.aspartame.remindme.data.ReminderEntity
import com.aspartame.remindme.databinding.ActivityReminderEditorBinding
import com.aspartame.remindme.databinding.DialogDatePickerBinding
import com.aspartame.remindme.databinding.DialogNumberPickerBinding
import com.aspartame.remindme.scheduler.ReminderScheduler
import com.aspartame.remindme.scheduler.RepeatType
import kotlinx.coroutines.launch
import java.text.DateFormat as JavaDateFormat
import java.util.Calendar

class ReminderEditorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReminderEditorBinding
    private val calendar = Calendar.getInstance().apply {
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private var reminderId: Long? = null
    private var customRepeatMillis: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReminderEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L).takeIf { it > 0L }

        setupRepeatChoices()
        setupActions()
        refreshLabels()
        loadReminderIfEditing()
    }

    override fun onResume() {
        super.onResume()
        refreshLabels()
    }

    private fun setupRepeatChoices() {
        val labels = listOf(
            getString(R.string.repeat_one_time),
            getString(R.string.repeat_daily),
            getString(R.string.repeat_weekly),
            getString(R.string.repeat_monthly),
            getString(R.string.repeat_custom)
        )
        binding.repeatSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            labels
        )

        val initialRepeat = intent.getStringExtra(EXTRA_REPEAT_TYPE)
            ?.let { runCatching { RepeatType.valueOf(it) }.getOrNull() }
            ?: RepeatType.ONE_TIME
        binding.repeatSpinner.setSelection(initialRepeat.ordinal)
        updateCustomRepeatVisibility()
    }

    private fun setupActions() {
        binding.timerRow.setOnClickListener { showTimerDialog() }
        binding.dateRow.setOnClickListener { showDatePicker() }
        binding.timeRow.setOnClickListener { showTimePicker() }
        binding.customIntervalButton.setOnClickListener { showCustomIntervalDialog() }
        binding.repeatSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCustomRepeatVisibility()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        binding.saveButton.setOnClickListener { saveReminder() }
        binding.cancelButton.setOnClickListener { finish() }
    }

    private fun loadReminderIfEditing() {
        val id = reminderId ?: return
        binding.titleText.setText(R.string.edit_reminder_title)

        lifecycleScope.launch {
            val reminder = ReminderDatabase.getInstance(this@ReminderEditorActivity).reminderDao().getById(id)
            if (reminder != null) {
                calendar.timeInMillis = reminder.triggerAtMillis
                binding.descriptionInput.setText(reminder.description)
                binding.repeatSpinner.setSelection(RepeatType.fromStoredValue(reminder.repeatType).ordinal)
                customRepeatMillis = reminder.repeatIntervalMillis
                refreshLabels()
                updateCustomRepeatVisibility()
            }
        }
    }

    private fun showDatePicker() {
        val dialogBinding = DialogDatePickerBinding.inflate(layoutInflater)
        dialogBinding.dialogTitle.setText(R.string.date_label)
        dialogBinding.firstLabel.setText(R.string.day_label)
        dialogBinding.secondLabel.setText(R.string.month_label)
        dialogBinding.thirdLabel.setText(R.string.year_label)

        configureNumberPicker(dialogBinding.firstPicker, 1, 31, calendar.get(Calendar.DAY_OF_MONTH))
        configureNumberPicker(dialogBinding.secondPicker, 1, 12, calendar.get(Calendar.MONTH) + 1)
        configureNumberPicker(dialogBinding.thirdPicker, 2024, 2099, calendar.get(Calendar.YEAR))

        AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.set_action) { _, _ ->
                val year = dialogBinding.thirdPicker.value
                val month = dialogBinding.secondPicker.value - 1
                val day = dialogBinding.firstPicker.value.coerceAtMost(daysInMonth(year, month))
                calendar.set(year, month, day)
                refreshLabels()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showTimePicker() {
        if (AppSettings.use24HourClock(this)) {
            val dialogBinding = DialogNumberPickerBinding.inflate(layoutInflater)
            dialogBinding.dialogTitle.setText(R.string.time_label)
            dialogBinding.firstLabel.setText(R.string.hours)
            dialogBinding.secondLabel.setText(R.string.minutes)
            configureNumberPicker(dialogBinding.firstPicker, 0, 23, calendar.get(Calendar.HOUR_OF_DAY))
            configureNumberPicker(dialogBinding.secondPicker, 0, 59, calendar.get(Calendar.MINUTE))

            AlertDialog.Builder(this)
                .setView(dialogBinding.root)
                .setPositiveButton(R.string.set_action) { _, _ ->
                    calendar.set(Calendar.HOUR_OF_DAY, dialogBinding.firstPicker.value)
                    calendar.set(Calendar.MINUTE, dialogBinding.secondPicker.value)
                    refreshLabels()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            return
        }

        val dialogBinding = DialogDatePickerBinding.inflate(layoutInflater)
        dialogBinding.dialogTitle.setText(R.string.time_label)
        dialogBinding.firstLabel.setText(R.string.hours)
        dialogBinding.secondLabel.setText(R.string.minutes)
        dialogBinding.thirdLabel.setText(R.string.am_pm_label)

        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val isPm = hour24 >= 12

        configureNumberPicker(dialogBinding.firstPicker, 1, 12, hour12)
        configureNumberPicker(dialogBinding.secondPicker, 0, 59, calendar.get(Calendar.MINUTE))
        dialogBinding.thirdPicker.minValue = 0
        dialogBinding.thirdPicker.maxValue = 1
        dialogBinding.thirdPicker.displayedValues = arrayOf(
            getString(R.string.am_value),
            getString(R.string.pm_value)
        )
        dialogBinding.thirdPicker.value = if (isPm) 1 else 0

        AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.set_action) { _, _ ->
                val selectedHour12 = dialogBinding.firstPicker.value
                val selectedMinute = dialogBinding.secondPicker.value
                val selectedIsPm = dialogBinding.thirdPicker.value == 1
                val hourOfDay = when {
                    selectedHour12 == 12 && !selectedIsPm -> 0
                    selectedHour12 == 12 && selectedIsPm -> 12
                    selectedIsPm -> selectedHour12 + 12
                    else -> selectedHour12
                }
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                calendar.set(Calendar.MINUTE, selectedMinute)
                refreshLabels()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showTimerDialog() {
        val dialogBinding = DialogNumberPickerBinding.inflate(layoutInflater)
        configureNumberPicker(dialogBinding.firstPicker, 0, 23, 0)
        configureNumberPicker(dialogBinding.secondPicker, 0, 59, 0)
        dialogBinding.dialogTitle.setText(R.string.set_timer)
        dialogBinding.firstLabel.setText(R.string.hours)
        dialogBinding.secondLabel.setText(R.string.minutes)

        AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.set_action) { _, _ ->
                val addHours = dialogBinding.firstPicker.value
                val addMinutes = dialogBinding.secondPicker.value
                val base = Calendar.getInstance().apply {
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                base.add(Calendar.HOUR_OF_DAY, addHours)
                base.add(Calendar.MINUTE, addMinutes)
                calendar.timeInMillis = base.timeInMillis
                refreshLabels()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showCustomIntervalDialog() {
        val dialogBinding = DialogNumberPickerBinding.inflate(layoutInflater)
        val currentDays = ((customRepeatMillis ?: 0L) / (24L * 60L * 60L * 1000L)).toInt()
        val currentHours = (((customRepeatMillis ?: 0L) / (60L * 60L * 1000L)) % 24L).toInt()

        configureNumberPicker(dialogBinding.firstPicker, 0, 30, currentDays)
        configureNumberPicker(dialogBinding.secondPicker, 0, 23, currentHours)
        dialogBinding.dialogTitle.setText(R.string.custom_interval)
        dialogBinding.firstLabel.setText(R.string.days)
        dialogBinding.secondLabel.setText(R.string.hours)

        AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.set_action) { _, _ ->
                val days = dialogBinding.firstPicker.value
                val hours = dialogBinding.secondPicker.value
                customRepeatMillis = ((days * 24L) + hours) * 60L * 60L * 1000L
                updateCustomRepeatVisibility()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun configureNumberPicker(picker: NumberPicker, min: Int, max: Int, value: Int) {
        picker.minValue = min
        picker.maxValue = max
        picker.value = value.coerceIn(min, max)
    }

    private fun daysInMonth(year: Int, month: Int): Int {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    private fun refreshLabels() {
        binding.dateValue.text = JavaDateFormat.getDateInstance(JavaDateFormat.MEDIUM).format(calendar.time)
        binding.timeValue.text = formatTime(calendar.timeInMillis)

        val diffMinutes = ((calendar.timeInMillis - System.currentTimeMillis()) / 60000L).coerceAtLeast(0L)
        val hours = diffMinutes / 60L
        val minutes = diffMinutes % 60L
        binding.timerValue.text = when {
            hours == 0L && minutes == 0L -> getString(R.string.set_timer)
            hours == 0L -> getString(R.string.timer_minutes_template, minutes)
            minutes == 0L -> getString(R.string.timer_hours_template, hours)
            else -> getString(R.string.timer_hours_minutes_template, hours, minutes)
        }
    }

    private fun formatTime(timeInMillis: Long): String {
        return TimeFormatters.formatTime(this, timeInMillis)
    }

    private fun selectedRepeatType(): RepeatType = RepeatType.entries[binding.repeatSpinner.selectedItemPosition]

    private fun updateCustomRepeatVisibility() {
        val repeatType = selectedRepeatType()
        binding.customIntervalButton.isVisible = repeatType == RepeatType.CUSTOM
        binding.customIntervalValue.isVisible = repeatType == RepeatType.CUSTOM
        binding.customIntervalValue.text = if (repeatType == RepeatType.CUSTOM) {
            getString(R.string.repeat_custom_template, formatCustomRepeat())
        } else {
            ""
        }
    }

    private fun formatCustomRepeat(): String {
        val interval = customRepeatMillis ?: 0L
        val totalHours = interval / (60L * 60L * 1000L)
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return buildList {
            if (days > 0) add(getString(R.string.days_short, days))
            if (hours > 0) add(getString(R.string.hours_short, hours))
        }.joinToString(" ").ifBlank { getString(R.string.no_interval_set) }
    }

    private fun saveReminder() {
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, R.string.time_must_be_future, Toast.LENGTH_SHORT).show()
            return
        }

        val repeatType = selectedRepeatType()
        if (repeatType == RepeatType.CUSTOM && (customRepeatMillis == null || customRepeatMillis == 0L)) {
            Toast.makeText(this, R.string.custom_interval_required, Toast.LENGTH_SHORT).show()
            return
        }

        val reminder = ReminderEntity(
            id = reminderId ?: 0,
            description = binding.descriptionInput.text?.toString()?.trim().orEmpty(),
            triggerAtMillis = calendar.timeInMillis,
            repeatType = repeatType.name,
            repeatIntervalMillis = if (repeatType == RepeatType.CUSTOM) customRepeatMillis else null,
            enabled = true,
            awaitingAcknowledgement = false,
            lastTriggeredAtMillis = null
        )

        lifecycleScope.launch {
            val dao = ReminderDatabase.getInstance(this@ReminderEditorActivity).reminderDao()
            val scheduler = ReminderScheduler(this@ReminderEditorActivity)

            val savedReminder = if (reminderId == null) {
                val newId = dao.insert(reminder)
                reminder.copy(id = newId)
            } else {
                scheduler.cancel(reminder.id)
                scheduler.cancelAcknowledgementRepeat(reminder.id)
                dao.update(reminder)
                reminder
            }

            scheduler.schedule(savedReminder)
            Toast.makeText(
                this@ReminderEditorActivity,
                R.string.reminder_saved,
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REPEAT_TYPE = "extra_repeat_type"
    }
}

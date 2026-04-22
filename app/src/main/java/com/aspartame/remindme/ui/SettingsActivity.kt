package com.aspartame.remindme.ui

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.R
import com.aspartame.remindme.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private var selectedSoundUri: Uri? = null
    private var aggressiveAlertRequested = false

    private val ringtonePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pickedUri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        selectedSoundUri = pickedUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        updateSoundSummary()
    }

    private val customAudioPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            selectedSoundUri = uri
            updateSoundSummary()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backButton.setOnClickListener { finish() }

        binding.repeatSpinner.adapter = ArrayAdapter.createFromResource(
            this,
            R.array.repeat_entries,
            android.R.layout.simple_spinner_dropdown_item
        )

        bindValues()
        bindListeners()
    }

    override fun onResume() {
        super.onResume()
        updateAggressiveAlertStatus()
    }

    private fun bindValues() {
        binding.clockFormatToggle.isChecked = AppSettings.use24HourClock(this)
        binding.vibrateToggle.isChecked = AppSettings.vibrateEnabled(this)
        binding.aggressiveAlertToggle.isChecked = AppSettings.aggressiveAlertEnabled(this)
        selectedSoundUri = AppSettings.notificationSoundUri(this)
        updateSoundSummary()
        updateAggressiveAlertStatus()

        val values = resources.getStringArray(R.array.repeat_values)
        val storedMinutes = AppSettings.acknowledgementRepeatMinutes(this).toString()
        val index = values.indexOf(storedMinutes).takeIf { it >= 0 } ?: 0
        binding.repeatSpinner.setSelection(index)
    }

    private fun bindListeners() {
        binding.clockFormatToggle.setOnCheckedChangeListener { _, isChecked ->
            AppSettings.setUse24HourClock(this, isChecked)
        }

        binding.vibrateToggle.setOnCheckedChangeListener { _, isChecked ->
            AppSettings.setVibrateEnabled(this, isChecked)
        }

        binding.aggressiveAlertToggle.setOnCheckedChangeListener { _, isChecked ->
            aggressiveAlertRequested = isChecked
            if (isChecked && !Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        }

        binding.soundButton.setOnClickListener {
            ringtonePickerLauncher.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, selectedSoundUri)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, getString(R.string.choose_sound))
                }
            )
        }

        binding.customSoundButton.setOnClickListener {
            customAudioPickerLauncher.launch(arrayOf("audio/*"))
        }

        binding.saveButton.setOnClickListener {
            val values = resources.getStringArray(R.array.repeat_values)
            val selectedMinutes = values[binding.repeatSpinner.selectedItemPosition].toIntOrNull() ?: 0
            AppSettings.setAcknowledgementRepeatMinutes(this, selectedMinutes)
            AppSettings.setNotificationSoundUri(this, selectedSoundUri)
            AppSettings.setAggressiveAlertEnabled(this, aggressiveAlertRequested && Settings.canDrawOverlays(this))
            finish()
        }
    }

    private fun updateSoundSummary() {
        val ringtone = RingtoneManager.getRingtone(this, selectedSoundUri)
        binding.soundSummary.text = ringtone?.getTitle(this).orEmpty().ifBlank {
            getString(R.string.sound_default_summary)
        }
    }

    private fun updateAggressiveAlertStatus() {
        binding.aggressiveAlertStatus.text = if (Settings.canDrawOverlays(this)) {
            getString(R.string.aggressive_alert_status_ready)
        } else {
            getString(R.string.aggressive_alert_status_permission_needed)
        }
    }
}

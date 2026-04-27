package com.aspartame.remindme

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri

object AppSettings {
    private const val PREFS_NAME = "remindme_settings"
    private const val KEY_USE_24_HOUR = "use_24_hour"
    private const val KEY_VIBRATE = "vibrate"
    private const val KEY_REPEAT_MINUTES = "repeat_minutes"
    private const val KEY_SOUND_URI = "sound_uri"
    private const val KEY_AGGRESSIVE_ALERT = "aggressive_alert"
    private const val KEY_BATTERY_PROMPT_DISMISSED = "battery_prompt_dismissed"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun use24HourClock(context: Context): Boolean = prefs(context).getBoolean(KEY_USE_24_HOUR, false)

    fun setUse24HourClock(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_USE_24_HOUR, enabled).apply()
    }

    fun vibrateEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_VIBRATE, true)

    fun setVibrateEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_VIBRATE, enabled).apply()
    }

    fun acknowledgementRepeatMinutes(context: Context): Int = prefs(context).getInt(KEY_REPEAT_MINUTES, 0)

    fun setAcknowledgementRepeatMinutes(context: Context, minutes: Int) {
        prefs(context).edit().putInt(KEY_REPEAT_MINUTES, minutes).apply()
    }

    fun notificationSoundUri(context: Context): Uri {
        val stored = prefs(context).getString(KEY_SOUND_URI, null)
        return stored?.let(Uri::parse)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    }

    fun setNotificationSoundUri(context: Context, uri: Uri?) {
        prefs(context).edit().putString(KEY_SOUND_URI, uri?.toString()).apply()
    }

    fun aggressiveAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AGGRESSIVE_ALERT, false)

    fun setAggressiveAlertEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AGGRESSIVE_ALERT, enabled).apply()
    }

    fun batteryPromptDismissed(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BATTERY_PROMPT_DISMISSED, false)

    fun setBatteryPromptDismissed(context: Context, dismissed: Boolean) {
        prefs(context).edit().putBoolean(KEY_BATTERY_PROMPT_DISMISSED, dismissed).apply()
    }
}

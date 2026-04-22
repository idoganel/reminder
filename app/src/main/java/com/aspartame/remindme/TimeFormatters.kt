package com.aspartame.remindme

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatters {
    fun formatTime(context: Context, timeInMillis: Long): String {
        val pattern = if (AppSettings.use24HourClock(context)) "HH:mm" else "hh:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timeInMillis))
    }

    fun formatDateTime(context: Context, timeInMillis: Long): String {
        val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM)
            .format(Date(timeInMillis))
        return "$date ${formatTime(context, timeInMillis)}"
    }
}

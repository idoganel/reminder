package com.aspartame.remindme.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val triggerAtMillis: Long,
    val repeatType: String,
    val repeatIntervalMillis: Long? = null,
    val enabled: Boolean = true,
    val awaitingAcknowledgement: Boolean = false,
    val lastTriggeredAtMillis: Long? = null
)

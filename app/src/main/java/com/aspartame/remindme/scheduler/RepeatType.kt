package com.aspartame.remindme.scheduler

enum class RepeatType {
    ONE_TIME,
    DAILY,
    WEEKLY,
    MONTHLY,
    CUSTOM;

    companion object {
        fun fromStoredValue(value: String): RepeatType {
            return entries.firstOrNull { it.name == value } ?: ONE_TIME
        }
    }
}

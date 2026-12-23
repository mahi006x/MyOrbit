package com.myorbit.app.data.model

enum class HabitType {
    BOOLEAN,
    NUMERIC,
    COUNT,
    DURATION;

    companion object {
        fun fromStorageValue(value: String): HabitType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BOOLEAN
    }
}

enum class HabitStatus {
    ACTIVE,
    PAUSED,
    ARCHIVED;

    companion object {
        fun fromStorageValue(value: String): HabitStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ACTIVE
    }
}

enum class HabitFrequency {
    DAILY,
    WEEKDAYS,
    CUSTOM_DAYS,
    TIMES_PER_WEEK;

    companion object {
        fun fromStorageValue(value: String): HabitFrequency =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DAILY
    }
}

package com.myorbit.app.data.model

/**
 * Recurrence and optional reminder schedule rule for a [Habit].
 */
data class HabitSchedule(
    val id: String,
    val habitId: String,
    val frequency: HabitFrequency,
    val daysOfWeek: List<Int> = emptyList(),
    val timesPerWeek: Int? = null,
    val reminderTime: String? = null,
    val startDate: String,
    val endDate: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

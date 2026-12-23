package com.myorbit.app.data.model

/**
 * Daily aggregate record for a [Habit] on a specific ISO date (`YYYY-MM-DD`).
 *
 * For positive habits, [isCompleted] indicates the daily target was met.
 * For avoidance habits, [isCompleted] indicates the habit was successfully avoided
 * (a recorded slip/undesirable occurrence sets [isCompleted] to `false`).
 */
data class HabitCompletion(
    val id: String,
    val habitId: String,
    val date: String,
    val value: Double,
    val isCompleted: Boolean,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

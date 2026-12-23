package com.myorbit.app.ui.habits.statistics

/**
 * Daily-schedule metrics for `DAILY`, `WEEKDAYS`, and `CUSTOM_DAYS` habits.
 * Not populated for `TIMES_PER_WEEK` habits because they have no fixed daily weekdays.
 */
data class HabitDailyStatistics(
    val eligibleScheduledDays: Int,
    val successfulScheduledDays: Int,
    val missedScheduledDays: Int,
    val currentStreak: Int,
    val longestStreak: Int,
)

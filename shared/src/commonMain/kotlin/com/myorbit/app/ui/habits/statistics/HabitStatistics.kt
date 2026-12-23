package com.myorbit.app.ui.habits.statistics

/**
 * Immutable summary statistics for a single habit as of an explicit ISO date.
 *
 * Metrics that cannot be computed meaningfully (for example, completion rate when
 * zero eligible days have occurred) are represented as `null` rather than fake defaults.
 */
data class HabitStatistics(
    val habitId: String,
    val asOfDate: String,
    val effectiveStartDate: String?,
    val effectiveEndDate: String?,
    val totalRecordedDays: Int,
    val totalSuccessfulCompletions: Int,
    val totalUnsuccessfulCompletions: Int,
    val completionRatePercent: Double?,
    val daily: HabitDailyStatistics? = null,
    val weekly: HabitWeeklyStatistics? = null,
    val pauseHistoryNote: String? = null,
)

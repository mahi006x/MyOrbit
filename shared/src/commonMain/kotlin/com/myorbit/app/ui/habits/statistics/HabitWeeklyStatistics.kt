package com.myorbit.app.ui.habits.statistics

/**
 * Calendar-week metrics (Monday–Sunday) for `TIMES_PER_WEEK` habits.
 *
 * Policy notes:
 * - Every evaluated calendar week (including partial first/last boundary weeks) is
 *   evaluated against the full [weeklyTarget] (no proration or exclusion).
 * - [currentWeekProgressPercent] is raw uncapped progress (`currentWeekSuccesses / weeklyTarget * 100.0`)
 *   and may exceed `100.0`; UI progress indicators should clamp their visual fraction separately.
 */
data class HabitWeeklyStatistics(
    val weeklyTarget: Int,
    val currentWeekStart: String,
    val currentWeekSuccesses: Int,
    val currentWeekProgressPercent: Double?,
    val currentWeekTargetMet: Boolean,
    val currentWeeklyStreak: Int,
    val longestWeeklyStreak: Int,
    val completedWeeks: Int,
    val evaluatedWeeks: Int,
)

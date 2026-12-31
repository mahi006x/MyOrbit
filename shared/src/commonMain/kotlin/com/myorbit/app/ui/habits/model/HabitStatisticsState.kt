package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.HabitType
import com.myorbit.app.ui.habits.statistics.HabitStatistics

/**
 * Immutable state for on-demand habit statistics dialog for a single habit.
 */
data class HabitStatisticsDialogState(
    val isVisible: Boolean = false,
    val isLoading: Boolean = false,
    val habitId: String? = null,
    val habitTitle: String = "",
    val habitType: HabitType = HabitType.BOOLEAN,
    val isAvoidance: Boolean = false,
    val unit: String? = null,
    val statistics: HabitStatistics? = null,
    val errorMessage: String? = null,
)

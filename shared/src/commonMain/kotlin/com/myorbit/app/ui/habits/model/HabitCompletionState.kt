package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitType

/**
 * Immutable state for logging or updating today's completion for a single habit.
 */
data class HabitLogDialogState(
    val isVisible: Boolean = false,
    val isSaving: Boolean = false,
    val habit: HabitUiItem? = null,
    val date: String = "",
    val booleanSuccessSelected: Boolean = true,
    val valueInput: String = "",
    val note: String = "",
    val valueError: String? = null,
    val submitError: String? = null,
) {
    companion object {
        fun forHabit(item: HabitUiItem, todayIsoDate: String): HabitLogDialogState {
            val initialBoolSuccess = if (item.hasTodayLog) {
                item.isCompletedToday
            } else {
                true
            }
            val initialValue = when {
                item.type == HabitType.BOOLEAN -> ""
                item.todayValue != null -> formatCompact(item.todayValue)
                item.isAvoidance -> "0"
                else -> formatCompact(item.targetValue)
            }
            return HabitLogDialogState(
                isVisible = true,
                habit = item,
                date = todayIsoDate,
                booleanSuccessSelected = initialBoolSuccess,
                valueInput = initialValue,
                note = item.todayNote.orEmpty(),
            )
        }

        private fun formatCompact(value: Double): String {
            val asLong = value.toLong()
            return if (value == asLong.toDouble()) asLong.toString() else value.toString()
        }
    }
}

/**
 * Immutable state for on-demand completion history dialog of a single habit.
 */
data class HabitHistoryDialogState(
    val isVisible: Boolean = false,
    val isLoading: Boolean = false,
    val habitId: String? = null,
    val habitTitle: String = "",
    val habitType: HabitType = HabitType.BOOLEAN,
    val isAvoidance: Boolean = false,
    val unit: String? = null,
    val entries: List<HabitCompletion> = emptyList(),
    val errorMessage: String? = null,
)

package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.HabitStatus

/**
 * Filter options displayed in the Habit list UI.
 */
enum class HabitFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    ARCHIVED("Archived");

    fun matches(status: HabitStatus): Boolean = when (this) {
        ALL -> true
        ACTIVE -> status == HabitStatus.ACTIVE
        PAUSED -> status == HabitStatus.PAUSED
        ARCHIVED -> status == HabitStatus.ARCHIVED
    }
}

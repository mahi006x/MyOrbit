package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus

/**
 * Filter options displayed in the Habit list UI.
 */
enum class HabitFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    PAUSED("Paused"),
    ARCHIVED("Archived");

    fun matches(status: HabitStatus): Boolean = when (this) {
        ALL -> true
        ACTIVE, DAILY, WEEKLY -> status == HabitStatus.ACTIVE
        PAUSED -> status == HabitStatus.PAUSED
        ARCHIVED -> status == HabitStatus.ARCHIVED
    }

    fun matches(status: HabitStatus, schedule: HabitSchedule?): Boolean = when (this) {
        ALL -> true
        ACTIVE -> status == HabitStatus.ACTIVE
        DAILY -> status == HabitStatus.ACTIVE && schedule?.frequency != HabitFrequency.TIMES_PER_WEEK
        WEEKLY -> status == HabitStatus.ACTIVE && schedule?.frequency == HabitFrequency.TIMES_PER_WEEK
        PAUSED -> status == HabitStatus.PAUSED
        ARCHIVED -> status == HabitStatus.ARCHIVED
    }
}

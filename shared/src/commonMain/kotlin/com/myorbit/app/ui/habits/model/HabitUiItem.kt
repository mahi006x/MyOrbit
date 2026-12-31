package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType

/**
 * Display-ready immutable presentation model for a single habit row/card.
 *
 * Keeps Compose UI decoupled from SQLDelight-generated row types and avoids
 * duplicating persistence-only metadata unnecessarily.
 */
data class HabitUiItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val priority: String = "MEDIUM",
    val type: HabitType,
    val isAvoidance: Boolean,
    val targetValue: Double,
    val unit: String?,
    val colorKey: String,
    val iconKey: String,
    val status: HabitStatus,
    val todayValue: Double? = null,
    val isCompletedToday: Boolean = false,
    val todayNote: String? = null,
) {
    val hasTodayLog: Boolean
        get() = todayValue != null
}

/**
 * Maps a domain [Habit] and optional [todayCompletion] into a [HabitUiItem].
 */
fun Habit.toUiItem(todayCompletion: HabitCompletion? = null): HabitUiItem = HabitUiItem(
    id = id,
    title = title,
    description = description,
    category = category,
    priority = priority,
    type = type,
    isAvoidance = isAvoidance,
    targetValue = targetValue,
    unit = unit,
    colorKey = colorKey,
    iconKey = iconKey,
    status = status,
    todayValue = todayCompletion?.value,
    isCompletedToday = todayCompletion?.isCompleted == true,
    todayNote = todayCompletion?.note,
)

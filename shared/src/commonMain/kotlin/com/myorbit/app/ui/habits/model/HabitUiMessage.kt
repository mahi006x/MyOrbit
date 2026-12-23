package com.myorbit.app.ui.habits.model

enum class HabitMessageType {
    INFO,
    SUCCESS,
    ERROR,
}

/**
 * One-shot or dismissible user feedback message for the Habit presentation layer.
 */
data class HabitUiMessage(
    val id: Long,
    val text: String,
    val type: HabitMessageType = HabitMessageType.INFO,
)

package com.myorbit.app.data.model

import com.myorbit.app.ui.habits.statistics.IsoDate

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromStorage(raw: String): TaskPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class TaskRecurrence(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly");

    companion object {
        fun fromStorage(raw: String): TaskRecurrence =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

/**
 * Immutable domain model representing a user task stored in local SQLite.
 *
 * For non-recurring tasks (`recurrence == NONE`), completion is stored directly
 * in [isCompleted] / [completedAt]. For recurring tasks, per-date completions
 * are stored in [TaskCompletion] so historical days stay accurate.
 */
data class TaskItem(
    val id: String,
    val title: String,
    val description: String = "",
    val scheduledDate: String,
    val dueTime: String? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: String = "General",
    val categoryId: String? = null,
    val recurrence: TaskRecurrence = TaskRecurrence.NONE,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /**
     * Returns true if this task applies to [date] according to its [scheduledDate]
     * and [recurrence] rule.
     */
    fun isScheduledOn(date: IsoDate): Boolean {
        val start = runCatching { IsoDate.parse(scheduledDate) }.getOrNull() ?: return false
        return when (recurrence) {
            TaskRecurrence.NONE -> date == start
            TaskRecurrence.DAILY -> date >= start
            TaskRecurrence.WEEKDAYS -> date >= start && date.dayOfWeekIso() in 1..5
            TaskRecurrence.WEEKLY -> date >= start && date.dayOfWeekIso() == start.dayOfWeekIso()
        }
    }
}

data class TaskCompletion(
    val id: String,
    val taskId: String,
    val completedDate: String,
    val isCompleted: Boolean,
    val completedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

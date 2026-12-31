package com.myorbit.app.ui.today

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.habits.model.HabitUiItem
import com.myorbit.app.ui.habits.model.HabitUiMessage
import com.myorbit.app.ui.habits.statistics.IsoDate

/**
 * Date-aware presentation item for a habit on the Today dashboard.
 */
data class TodayHabitItem(
    val uiItem: HabitUiItem,
    val schedule: HabitSchedule?,
) {
    val id: String get() = uiItem.id
    val isCompletedOnDate: Boolean get() = uiItem.isCompletedToday
    val hasLogOnDate: Boolean get() = uiItem.hasTodayLog
}

/**
 * Date-aware presentation item for a task on the Today dashboard.
 */
data class TodayTaskItem(
    val task: TaskItem,
    val isCompletedOnDate: Boolean,
) {
    val id: String get() = task.id
    val title: String get() = task.title
    val description: String get() = task.description
    val dueTime: String? get() = task.dueTime
    val priority: TaskPriority get() = task.priority
    val category: String get() = task.category
    val recurrence: TaskRecurrence get() = task.recurrence
}

/**
 * Immutable state for the Add / Edit Task dialog.
 */
data class TaskFormDialogState(
    val isVisible: Boolean = false,
    val isSaving: Boolean = false,
    val editingTaskId: String? = null,
    val title: String = "",
    val description: String = "",
    val scheduledDate: String = "",
    val dueTime: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: String = "General",
    val recurrence: TaskRecurrence = TaskRecurrence.NONE,
    val titleError: String? = null,
    val dateError: String? = null,
    val timeError: String? = null,
    val submitError: String? = null,
) {
    val isEditing: Boolean get() = editingTaskId != null

    companion object {
        fun forNew(scheduledDate: String): TaskFormDialogState = TaskFormDialogState(
            isVisible = true,
            scheduledDate = scheduledDate,
        )

        fun forEdit(task: TaskItem): TaskFormDialogState = TaskFormDialogState(
            isVisible = true,
            editingTaskId = task.id,
            title = task.title,
            description = task.description,
            scheduledDate = task.scheduledDate,
            dueTime = task.dueTime.orEmpty(),
            priority = task.priority,
            category = task.category,
            recurrence = task.recurrence,
        )
    }
}

/**
 * Immutable state snapshot driving the date-aware Today dashboard.
 *
 * The [selectedDate] (`YYYY-MM-DD`) is the single source of truth for all
 * scheduled habits, applicable tasks, completion logs, and progress calculations.
 */
data class TodayUiState(
    val todayDate: String = "",
    val selectedDate: String = "",
    val isLoading: Boolean = true,
    val scheduledHabits: List<TodayHabitItem> = emptyList(),
    val weeklyHabits: List<TodayHabitItem> = emptyList(),
    val scheduledTasks: List<TodayTaskItem> = emptyList(),
    val completedHabitCount: Int = 0,
    val totalHabitCount: Int = 0,
    val completedTaskCount: Int = 0,
    val totalTaskCount: Int = 0,
    val habitProgressPercent: Double? = null,
    val taskProgressPercent: Double? = null,
    val overallProgressPercent: Double? = null,
    val errorMessage: String? = null,
    val message: HabitUiMessage? = null,
    val logDialogState: HabitLogDialogState = HabitLogDialogState(),
    val taskFormState: TaskFormDialogState = TaskFormDialogState(),
    val showDatePicker: Boolean = false,
) {
    val isViewingToday: Boolean
        get() = selectedDate.isNotEmpty() && selectedDate == todayDate

    val hasApplicableItems: Boolean
        get() = totalHabitCount + totalTaskCount > 0
}

/**
 * Determines whether [habit] is eligible to appear in the daily scheduled list
 * on [date] according to its status and existing [HabitSchedule].
 *
 * - Archived and paused habits are excluded from daily targets.
 * - `TIMES_PER_WEEK` habits are NOT counted as daily scheduled occurrences.
 * - Respects `startDate` and `endDate` inclusively.
 */
fun isHabitScheduledOnDate(
    habit: Habit,
    schedule: HabitSchedule?,
    date: IsoDate,
): Boolean {
    if (habit.status != HabitStatus.ACTIVE) return false

    if (schedule != null) {
        val start = runCatching { IsoDate.parse(schedule.startDate) }.getOrNull()
        val end = schedule.endDate?.let { runCatching { IsoDate.parse(it) }.getOrNull() }
        if (start != null && date < start) return false
        if (end != null && date > end) return false

        return when (schedule.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.WEEKDAYS -> date.dayOfWeekIso() in 1..5
            HabitFrequency.CUSTOM_DAYS -> date.dayOfWeekIso() in schedule.daysOfWeek
            HabitFrequency.TIMES_PER_WEEK -> false
        }
    }

    // No explicit schedule defaults to DAILY, matching HabitStatisticsCalculator fallback.
    return true
}

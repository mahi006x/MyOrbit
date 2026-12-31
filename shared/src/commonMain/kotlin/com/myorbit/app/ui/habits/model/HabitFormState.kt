package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType

val AVAILABLE_HABIT_COLORS = listOf("indigo", "teal", "amber")
val AVAILABLE_HABIT_ICONS = listOf("flame", "target", "check", "clock", "book", "heart")

data class HabitFormFieldErrors(
    val title: String? = null,
    val targetValue: String? = null,
    val daysOfWeek: String? = null,
    val timesPerWeek: String? = null,
    val reminderTime: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
) {
    val hasErrors: Boolean
        get() = title != null ||
            targetValue != null ||
            daysOfWeek != null ||
            timesPerWeek != null ||
            reminderTime != null ||
            startDate != null ||
            endDate != null
}

/**
 * Immutable draft snapshot for creating or editing a [Habit] and its [HabitSchedule].
 */
data class HabitFormState(
    val isVisible: Boolean = false,
    val isEditing: Boolean = false,
    val isLoadingInitial: Boolean = false,
    val isSaving: Boolean = false,
    val editingHabitId: String? = null,
    val originalHabit: Habit? = null,
    val originalSchedule: HabitSchedule? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "General",
    val priority: String = "MEDIUM",
    val type: HabitType = HabitType.BOOLEAN,
    val isAvoidance: Boolean = false,
    val targetValueInput: String = "1",
    val unit: String = "",
    val colorKey: String = "indigo",
    val iconKey: String = "flame",
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val daysOfWeek: Set<Int> = emptySet(),
    val timesPerWeekInput: String = "3",
    val reminderTime: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val fieldErrors: HabitFormFieldErrors = HabitFormFieldErrors(),
    val submitError: String? = null,
    val showDiscardConfirmation: Boolean = false,
    val initialFingerprint: String = "",
) {
    val currentFingerprint: String
        get() = listOf(
            title,
            description,
            category,
            priority,
            type.name,
            isAvoidance.toString(),
            targetValueInput,
            unit,
            colorKey,
            iconKey,
            frequency.name,
            daysOfWeek.sorted().joinToString(","),
            timesPerWeekInput,
            reminderTime,
            startDate,
            endDate,
        ).joinToString("|")

    val hasUnsavedChanges: Boolean
        get() = isVisible && !isLoadingInitial && currentFingerprint != initialFingerprint

    companion object {
        fun forCreate(todayIsoDate: String): HabitFormState {
            val draft = HabitFormState(
                isVisible = true,
                isEditing = false,
                startDate = todayIsoDate,
                targetValueInput = "1",
            )
            return draft.copy(initialFingerprint = draft.currentFingerprint)
        }

        fun forEdit(
            habit: Habit,
            schedule: HabitSchedule?,
            todayIsoDate: String,
        ): HabitFormState {
            val formattedTarget = formatEditableNumber(habit.targetValue)
            val draft = HabitFormState(
                isVisible = true,
                isEditing = true,
                editingHabitId = habit.id,
                originalHabit = habit,
                originalSchedule = schedule,
                title = habit.title,
                description = habit.description,
                category = habit.category,
                priority = habit.priority,
                type = habit.type,
                isAvoidance = habit.isAvoidance,
                targetValueInput = formattedTarget,
                unit = habit.unit.orEmpty(),
                colorKey = habit.colorKey,
                iconKey = habit.iconKey,
                frequency = schedule?.frequency ?: HabitFrequency.DAILY,
                daysOfWeek = schedule?.daysOfWeek?.toSet().orEmpty(),
                timesPerWeekInput = schedule?.timesPerWeek?.toString() ?: "3",
                reminderTime = schedule?.reminderTime.orEmpty(),
                startDate = schedule?.startDate ?: todayIsoDate,
                endDate = schedule?.endDate.orEmpty(),
            )
            return draft.copy(initialFingerprint = draft.currentFingerprint)
        }

        private fun formatEditableNumber(value: Double): String {
            val asLong = value.toLong()
            return if (value == asLong.toDouble()) asLong.toString() else value.toString()
        }
    }
}

/**
 * Pure validation helper for [HabitFormState], aligned with `SqlDelightHabitRepository` rules.
 */
object HabitFormValidator {
    private val ISO_DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
    private val REMINDER_TIME_REGEX = Regex("""^([01]\d|2[0-3]):[0-5]\d$""")

    fun validate(state: HabitFormState): HabitFormFieldErrors {
        val titleError = if (state.title.trim().isBlank()) "Habit name is required." else null

        val targetError = if (state.type == HabitType.BOOLEAN) {
            null
        } else {
            val parsed = state.targetValueInput.trim().toDoubleOrNull()
            when {
                parsed == null || !parsed.isFinite() -> "Enter a valid number."
                parsed < 0.0 -> "Target cannot be negative."
                !state.isAvoidance && parsed <= 0.0 -> "Target must be greater than 0."
                else -> null
            }
        }

        val daysError = when (state.frequency) {
            HabitFrequency.CUSTOM_DAYS -> when {
                state.daysOfWeek.isEmpty() -> "Select at least one day."
                state.daysOfWeek.any { it !in 1..7 } -> "Invalid day selected."
                else -> null
            }
            HabitFrequency.WEEKDAYS -> {
                if (state.daysOfWeek.any { it == 6 || it == 7 }) {
                    "Weekdays cannot include Saturday or Sunday."
                } else {
                    null
                }
            }
            HabitFrequency.DAILY, HabitFrequency.TIMES_PER_WEEK -> null
        }

        val timesPerWeekError = if (state.frequency == HabitFrequency.TIMES_PER_WEEK) {
            val parsed = state.timesPerWeekInput.trim().toIntOrNull()
            if (parsed == null || parsed !in 1..7) "Enter a number from 1 to 7." else null
        } else {
            null
        }

        val trimmedReminder = state.reminderTime.trim()
        val reminderError = if (trimmedReminder.isNotEmpty() && !REMINDER_TIME_REGEX.matches(trimmedReminder)) {
            "Use 24-hour HH:mm format (e.g. 07:30)."
        } else {
            null
        }

        val trimmedStart = state.startDate.trim()
        val startDateError = validateIsoDateOrNull(trimmedStart, required = true)

        val trimmedEnd = state.endDate.trim()
        var endDateError = if (trimmedEnd.isNotEmpty()) {
            validateIsoDateOrNull(trimmedEnd, required = false)
        } else {
            null
        }
        if (startDateError == null && endDateError == null && trimmedEnd.isNotEmpty() && trimmedStart > trimmedEnd) {
            endDateError = "End date must be on or after start date."
        }

        return HabitFormFieldErrors(
            title = titleError,
            targetValue = targetError,
            daysOfWeek = daysError,
            timesPerWeek = timesPerWeekError,
            reminderTime = reminderError,
            startDate = startDateError,
            endDate = endDateError,
        )
    }

    fun resolveTargetValue(state: HabitFormState): Double =
        if (state.type == HabitType.BOOLEAN) {
            if (state.isAvoidance) 0.0 else 1.0
        } else {
            state.targetValueInput.trim().toDoubleOrNull() ?: if (state.isAvoidance) 0.0 else 1.0
        }

    fun buildHabit(
        state: HabitFormState,
        id: String,
        timestamp: Long,
    ): Habit {
        val original = state.originalHabit
        return Habit(
            id = original?.id ?: id,
            title = state.title.trim(),
            description = state.description.trim(),
            category = state.category.trim().ifBlank { "General" },
            priority = state.priority,
            type = state.type,
            isAvoidance = state.isAvoidance,
            targetValue = resolveTargetValue(state),
            unit = if (state.type == HabitType.BOOLEAN) null else state.unit.trim().takeIf { it.isNotEmpty() },
            colorKey = state.colorKey,
            iconKey = state.iconKey,
            status = original?.status ?: HabitStatus.ACTIVE,
            sortOrder = original?.sortOrder ?: 0,
            createdAt = original?.createdAt ?: timestamp,
            updatedAt = timestamp,
            archivedAt = original?.archivedAt,
        )
    }

    fun buildSchedule(
        state: HabitFormState,
        scheduleId: String,
        habitId: String,
        timestamp: Long,
    ): HabitSchedule {
        val original = state.originalSchedule
        val days = when (state.frequency) {
            HabitFrequency.CUSTOM_DAYS -> state.daysOfWeek.sorted()
            HabitFrequency.WEEKDAYS -> listOf(1, 2, 3, 4, 5)
            HabitFrequency.DAILY, HabitFrequency.TIMES_PER_WEEK -> emptyList()
        }
        val timesPerWeek = if (state.frequency == HabitFrequency.TIMES_PER_WEEK) {
            state.timesPerWeekInput.trim().toInt()
        } else {
            null
        }
        return HabitSchedule(
            id = original?.id ?: scheduleId,
            habitId = habitId,
            frequency = state.frequency,
            daysOfWeek = days,
            timesPerWeek = timesPerWeek,
            reminderTime = state.reminderTime.trim().takeIf { it.isNotEmpty() },
            startDate = state.startDate.trim(),
            endDate = state.endDate.trim().takeIf { it.isNotEmpty() },
            createdAt = original?.createdAt ?: timestamp,
            updatedAt = timestamp,
        )
    }

    private fun validateIsoDateOrNull(value: String, required: Boolean): String? {
        if (value.isBlank()) {
            return if (required) "Start date is required." else null
        }
        if (!ISO_DATE_REGEX.matches(value)) {
            return "Use YYYY-MM-DD format."
        }
        val year = value.substring(0, 4).toInt()
        val month = value.substring(5, 7).toInt()
        val day = value.substring(8, 10).toInt()
        if (month !in 1..12) return "Invalid month."
        val maxDay = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
            else -> 0
        }
        return if (day in 1..maxDay) null else "Invalid calendar date."
    }
}

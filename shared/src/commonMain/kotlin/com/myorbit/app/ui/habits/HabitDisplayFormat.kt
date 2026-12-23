package com.myorbit.app.ui.habits

import com.myorbit.app.data.model.HabitType
import com.myorbit.app.ui.habits.model.HabitUiItem

enum class TodayStatusKind {
    NOT_LOGGED,
    SUCCESS,
    IN_PROGRESS,
    SLIP_LOGGED,
}

data class TodayStatusBadge(
    val label: String,
    val kind: TodayStatusKind,
)

/**
 * Formats a compact human-readable target summary for a [HabitUiItem].
 */
fun formatHabitTargetSummary(item: HabitUiItem): String {
    val cleanUnit = item.unit?.trim()?.takeIf { it.isNotEmpty() }
    val targetText = formatCompactNumber(item.targetValue)
    val targetWithUnit = if (cleanUnit != null) "$targetText $cleanUnit" else targetText

    return if (item.isAvoidance) {
        when (item.type) {
            HabitType.BOOLEAN -> "Avoid"
            HabitType.NUMERIC,
            HabitType.COUNT,
            HabitType.DURATION,
            -> if (item.targetValue == 0.0) "Zero tolerance" else "Limit: $targetWithUnit"
        }
    } else {
        when (item.type) {
            HabitType.BOOLEAN -> "Yes / No"
            HabitType.NUMERIC,
            HabitType.COUNT,
            HabitType.DURATION,
            -> "Target: $targetWithUnit"
        }
    }
}

/**
 * Returns an accurate display status for today that respects both [HabitUiItem.hasTodayLog]
 * and [HabitUiItem.isCompletedToday], never treating an avoidance habit's slip log as success.
 */
fun resolveTodayStatusBadge(item: HabitUiItem): TodayStatusBadge {
    if (!item.hasTodayLog) {
        return TodayStatusBadge(label = "Not logged today", kind = TodayStatusKind.NOT_LOGGED)
    }

    val loggedValue = item.todayValue ?: 0.0
    val cleanUnit = item.unit?.trim()?.takeIf { it.isNotEmpty() }
    val formattedValue = formatCompactNumber(loggedValue)
    val valueWithUnit = if (cleanUnit != null) "$formattedValue $cleanUnit" else formattedValue

    return if (item.isAvoidance) {
        if (item.isCompletedToday) {
            TodayStatusBadge(label = "Avoided", kind = TodayStatusKind.SUCCESS)
        } else {
            val detail = if (item.type == HabitType.BOOLEAN) {
                "Slip logged"
            } else {
                "Slip logged ($valueWithUnit)"
            }
            TodayStatusBadge(label = detail, kind = TodayStatusKind.SLIP_LOGGED)
        }
    } else {
        if (item.isCompletedToday) {
            val detail = if (item.type == HabitType.BOOLEAN) {
                "Completed"
            } else {
                "Completed ($valueWithUnit)"
            }
            TodayStatusBadge(label = detail, kind = TodayStatusKind.SUCCESS)
        } else {
            TodayStatusBadge(label = "In progress ($valueWithUnit)", kind = TodayStatusKind.IN_PROGRESS)
        }
    }
}

private fun formatCompactNumber(value: Double): String {
    val longValue = value.toLong()
    return if (value == longValue.toDouble()) longValue.toString() else value.toString()
}

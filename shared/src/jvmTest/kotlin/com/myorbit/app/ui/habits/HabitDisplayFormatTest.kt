package com.myorbit.app.ui.habits

import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.ui.habits.model.HabitUiItem
import kotlin.test.Test
import kotlin.test.assertEquals

class HabitDisplayFormatTest {

    private fun item(
        type: HabitType = HabitType.BOOLEAN,
        isAvoidance: Boolean = false,
        targetValue: Double = if (isAvoidance) 0.0 else 1.0,
        unit: String? = null,
        todayValue: Double? = null,
        isCompletedToday: Boolean = false,
    ) = HabitUiItem(
        id = "h1",
        title = "Sample",
        description = "",
        category = "General",
        type = type,
        isAvoidance = isAvoidance,
        targetValue = targetValue,
        unit = unit,
        colorKey = "indigo",
        iconKey = "flame",
        status = HabitStatus.ACTIVE,
        todayValue = todayValue,
        isCompletedToday = isCompletedToday,
    )

    @Test
    fun targetSummaryFormatsPositiveAndAvoidanceHabits() {
        assertEquals("Yes / No", formatHabitTargetSummary(item(type = HabitType.BOOLEAN, isAvoidance = false)))
        assertEquals("Avoid", formatHabitTargetSummary(item(type = HabitType.BOOLEAN, isAvoidance = true)))
        assertEquals("Target: 30 min", formatHabitTargetSummary(item(type = HabitType.DURATION, targetValue = 30.0, unit = "min")))
        assertEquals("Zero tolerance", formatHabitTargetSummary(item(type = HabitType.COUNT, isAvoidance = true, targetValue = 0.0)))
        assertEquals("Limit: 2 cups", formatHabitTargetSummary(item(type = HabitType.COUNT, isAvoidance = true, targetValue = 2.0, unit = "cups")))
    }

    @Test
    fun todayStatusBadgeRespectsAvoidanceSemantics() {
        assertEquals(
            TodayStatusBadge("Not logged today", TodayStatusKind.NOT_LOGGED),
            resolveTodayStatusBadge(item(todayValue = null, isCompletedToday = false)),
        )
        assertEquals(
            TodayStatusBadge("Completed", TodayStatusKind.SUCCESS),
            resolveTodayStatusBadge(item(isAvoidance = false, todayValue = 1.0, isCompletedToday = true)),
        )
        assertEquals(
            TodayStatusBadge("In progress (20 min)", TodayStatusKind.IN_PROGRESS),
            resolveTodayStatusBadge(item(type = HabitType.DURATION, unit = "min", targetValue = 30.0, todayValue = 20.0, isCompletedToday = false)),
        )
        assertEquals(
            TodayStatusBadge("Avoided", TodayStatusKind.SUCCESS),
            resolveTodayStatusBadge(item(isAvoidance = true, todayValue = 0.0, isCompletedToday = true)),
        )
        assertEquals(
            TodayStatusBadge("Slip logged", TodayStatusKind.SLIP_LOGGED),
            resolveTodayStatusBadge(item(isAvoidance = true, todayValue = 1.0, isCompletedToday = false)),
        )
    }
}

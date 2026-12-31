package com.myorbit.app.ui.insights

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.ui.habits.statistics.IsoDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InsightsCalculatorTest {

    // 2026-12-31 is Thursday
    private val today = IsoDate(2026, 12, 31)

    @Test
    fun emptyDataReturnsNullOverallPercent() {
        val snap = InsightsCalculator.calculate(
            range = InsightsRange.WEEK,
            asOfDate = today,
            habits = emptyList(),
            schedulesByHabitId = emptyMap(),
            habitCompletions = emptyList(),
            tasks = emptyList(),
            taskCompletions = emptyList(),
        )
        assertNull(snap.overallCompletionPercent)
        assertEquals(0, snap.habitsTotal)
        assertEquals(0, snap.tasksTotal)
    }

    @Test
    fun weekRangeExcludesFutureDaysAndUnscheduledWeekends() {
        val wkHabit = Habit(id = "h1", title = "Code", status = HabitStatus.ACTIVE, createdAt = 1L, updatedAt = 1L)
        val wkSched = HabitSchedule(
            id = "s1",
            habitId = "h1",
            frequency = HabitFrequency.WEEKDAYS,
            startDate = "2026-12-01",
            createdAt = 1L,
            updatedAt = 1L,
        )
        // Mon Dec 28..Thu Dec 31 = 4 scheduled days so far (Fri..Sun are future)
        val logs = listOf(
            HabitCompletion("c1", "h1", "2026-12-28", 1.0, true, null, 1L, 1L),
            HabitCompletion("c2", "h1", "2026-12-29", 1.0, true, null, 1L, 1L),
        )
        val snap = InsightsCalculator.calculate(
            range = InsightsRange.WEEK,
            asOfDate = today,
            habits = listOf(wkHabit),
            schedulesByHabitId = mapOf("h1" to wkSched),
            habitCompletions = logs,
            tasks = emptyList(),
            taskCompletions = emptyList(),
        )
        assertEquals(2, snap.habitsCompleted)
        assertEquals(4, snap.habitsTotal)
        assertEquals(50.0, snap.overallCompletionPercent)
        // Future days (Fri..Sun) marked isFuture=true
        assertTrue(snap.trendPoints.takeLast(3).all { it.isFuture })
    }

    @Test
    fun pausedHabitsExcludedAndTimesPerWeekUsesWeeklyTarget() {
        val paused = Habit(id = "p", title = "Paused", status = HabitStatus.PAUSED, createdAt = 1L, updatedAt = 1L)
        val weekly = Habit(id = "w", title = "Gym", status = HabitStatus.ACTIVE, createdAt = 1L, updatedAt = 1L)
        val wSched = HabitSchedule(
            id = "sw",
            habitId = "w",
            frequency = HabitFrequency.TIMES_PER_WEEK,
            timesPerWeek = 3,
            startDate = "2026-12-01",
            createdAt = 1L,
            updatedAt = 1L,
        )
        val logs = listOf(
            HabitCompletion("c1", "w", "2026-12-28", 1.0, true, null, 1L, 1L),
            HabitCompletion("c2", "w", "2026-12-30", 1.0, true, null, 1L, 1L),
        )
        val snap = InsightsCalculator.calculate(
            range = InsightsRange.WEEK,
            asOfDate = today,
            habits = listOf(paused, weekly),
            schedulesByHabitId = mapOf("w" to wSched),
            habitCompletions = logs,
            tasks = emptyList(),
            taskCompletions = emptyList(),
        )
        assertEquals(1, snap.habitRows.size)
        assertEquals("w", snap.habitRows.first().habitId)
        assertEquals(2, snap.habitsCompleted)
        assertEquals(3, snap.habitsTotal)
    }

    @Test
    fun taskBreakdownsByCategoryAndPriorityAndHabitSortingHighestFirst() {
        val hLow = Habit(id = "hLow", title = "Low", createdAt = 1L, updatedAt = 1L)
        val hHigh = Habit(id = "hHigh", title = "High", createdAt = 1L, updatedAt = 1L)
        val sLow = HabitSchedule("sLow", "hLow", HabitFrequency.DAILY, startDate = "2026-12-31", createdAt = 1L, updatedAt = 1L)
        val sHigh = HabitSchedule("sHigh", "hHigh", HabitFrequency.DAILY, startDate = "2026-12-31", createdAt = 1L, updatedAt = 1L)
        val hLogs = listOf(HabitCompletion("c1", "hHigh", "2026-12-31", 1.0, true, null, 1L, 1L))

        val tasks = listOf(
            TaskItem("t1", "Work A", scheduledDate = "2026-12-31", priority = TaskPriority.HIGH, category = "Work", isCompleted = true, createdAt = 1L, updatedAt = 1L),
            TaskItem("t2", "Work B", scheduledDate = "2026-12-31", priority = TaskPriority.HIGH, category = "Work", isCompleted = false, createdAt = 2L, updatedAt = 2L),
            TaskItem("t3", "Study A", scheduledDate = "2026-12-31", priority = TaskPriority.LOW, category = "Study", isCompleted = true, createdAt = 3L, updatedAt = 3L),
        )

        val snap = InsightsCalculator.calculate(
            range = InsightsRange.WEEK,
            asOfDate = today,
            habits = listOf(hLow, hHigh),
            schedulesByHabitId = mapOf("hLow" to sLow, "hHigh" to sHigh),
            habitCompletions = hLogs,
            tasks = tasks,
            taskCompletions = emptyList(),
        )
        assertEquals(listOf("hHigh", "hLow"), snap.habitRows.map { it.habitId })
        assertEquals(2, snap.tasksCompleted)
        assertEquals(3, snap.tasksTotal)
        assertEquals("Work", snap.tasksByCategory.first().category)
        assertEquals(2, snap.tasksByCategory.first().total)
        assertEquals(1, snap.tasksByCategory.first().completed)
        assertEquals(2, snap.tasksByPriority.first { it.priority == TaskPriority.HIGH }.total)
        assertEquals(1, snap.tasksByPriority.first { it.priority == TaskPriority.HIGH }.completed)
    }

    @Test
    fun yearRangeAggregatesIntoTwelveMonthPoints() {
        val snap = InsightsCalculator.calculate(
            range = InsightsRange.YEAR,
            asOfDate = today,
            habits = emptyList(),
            schedulesByHabitId = emptyMap(),
            habitCompletions = emptyList(),
            tasks = emptyList(),
            taskCompletions = emptyList(),
        )
        assertEquals(12, snap.trendPoints.size)
    }
}

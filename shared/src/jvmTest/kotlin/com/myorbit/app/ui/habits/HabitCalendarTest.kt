package com.myorbit.app.ui.habits

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.ui.habits.statistics.IsoDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HabitCalendarTest {

    // 2026-12-31 is Thursday (ISO day 4)
    private val today = IsoDate(2026, 12, 31)

    private fun habit(id: String, status: HabitStatus = HabitStatus.ACTIVE) = Habit(
        id = id,
        title = id,
        status = status,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun schedule(
        habitId: String,
        frequency: HabitFrequency,
        daysOfWeek: List<Int> = emptyList(),
        timesPerWeek: Int? = null,
        startDate: String = "2026-12-01",
    ) = HabitSchedule(
        id = "sched-$habitId",
        habitId = habitId,
        frequency = frequency,
        daysOfWeek = daysOfWeek,
        timesPerWeek = timesPerWeek,
        startDate = startDate,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun weekdaysHabitMarksWeekendsAsUnscheduledNeverMissed() {
        val h = habit("wk")
        val sched = schedule("wk", HabitFrequency.WEEKDAYS)
        val days = HabitCalendarCalculator.computeMonthDays(
            year = 2026,
            month = 12,
            today = today,
            habits = listOf(h),
            schedulesByHabitId = mapOf("wk" to sched),
            completionsByDate = emptyMap(),
        )

        // 2026-12-26 is Saturday, 2026-12-27 is Sunday
        val sat = days.first { it.date.day == 26 }
        val sun = days.first { it.date.day == 27 }
        val wed = days.first { it.date.day == 30 }

        assertEquals(CalendarDayStatus.UNSCHEDULED, sat.status)
        assertEquals(CalendarDayStatus.UNSCHEDULED, sun.status)
        assertEquals(CalendarDayStatus.MISSED, wed.status)
    }

    @Test
    fun customDaysHabitRespectsConfiguredDays() {
        val h = habit("custom")
        val sched = schedule("custom", HabitFrequency.CUSTOM_DAYS, daysOfWeek = listOf(1, 4)) // Mon, Thu
        val days = HabitCalendarCalculator.computeMonthDays(
            year = 2026,
            month = 12,
            today = IsoDate(2026, 12, 20),
            habits = listOf(h),
            schedulesByHabitId = mapOf("custom" to sched),
            completionsByDate = mapOf(
                "2026-12-28" to emptyList(),
            ),
        )

        val dec28Mon = days.first { it.date.day == 28 }
        val dec29Tue = days.first { it.date.day == 29 }
        val dec31Thu = days.first { it.date.day == 31 }

        assertEquals(CalendarDayStatus.FUTURE, dec28Mon.status)
        assertEquals(CalendarDayStatus.UNSCHEDULED, dec29Tue.status)
        assertEquals(CalendarDayStatus.FUTURE, dec31Thu.status)
    }

    @Test
    fun completedPartialMissedAndTodayStatusesAreAccurate() {
        val h1 = habit("h1")
        val h2 = habit("h2")
        val s1 = schedule("h1", HabitFrequency.DAILY)
        val s2 = schedule("h2", HabitFrequency.DAILY)

        val completions = mapOf(
            "2026-12-28" to listOf(
                HabitCompletion("c1", "h1", "2026-12-28", 1.0, true, null, 1L, 1L),
                HabitCompletion("c2", "h2", "2026-12-28", 1.0, true, null, 1L, 1L),
            ),
            "2026-12-29" to listOf(
                HabitCompletion("c3", "h1", "2026-12-29", 1.0, true, null, 1L, 1L),
            ),
        )

        val days = HabitCalendarCalculator.computeMonthDays(
            year = 2026,
            month = 12,
            today = today,
            habits = listOf(h1, h2),
            schedulesByHabitId = mapOf("h1" to s1, "h2" to s2),
            completionsByDate = completions,
        )

        assertEquals(CalendarDayStatus.COMPLETED, days.first { it.date.day == 28 }.status)
        assertEquals(CalendarDayStatus.PARTIAL, days.first { it.date.day == 29 }.status)
        assertEquals(CalendarDayStatus.MISSED, days.first { it.date.day == 30 }.status)
        assertEquals(CalendarDayStatus.SCHEDULED_TODAY, days.first { it.date.day == 31 }.status)
    }

    @Test
    fun timesPerWeekShowsWeeklyTargetWithoutDailyOccurrences() {
        val h = habit("gym")
        val s = schedule("gym", HabitFrequency.TIMES_PER_WEEK, timesPerWeek = 3)
        val weekLogs = listOf(
            HabitCompletion("c1", "gym", "2026-12-28", 1.0, true, null, 1L, 1L),
            HabitCompletion("c2", "gym", "2026-12-30", 1.0, true, null, 1L, 1L),
        )

        val dailyScheduled = HabitCalendarCalculator.computeScheduledForDate(
            date = today,
            habits = listOf(h),
            schedulesByHabitId = mapOf("gym" to s),
            completionsForDate = emptyList(),
        )
        assertTrue(dailyScheduled.isEmpty())

        val weekly = HabitCalendarCalculator.computeWeeklyTargetsForDate(
            date = today,
            habits = listOf(h),
            schedulesByHabitId = mapOf("gym" to s),
            allCompletions = weekLogs,
        )
        assertEquals(1, weekly.size)
        assertEquals(3, weekly.first().weeklyTarget)
        assertEquals(2, weekly.first().weeklyCompleted)
        assertFalse(weekly.first().completedOnSelectedDate)
    }

    @Test
    fun stepMonthHandlesYearBoundaries() {
        assertEquals(2027 to 1, HabitCalendarCalculator.stepMonth(2026, 12, 1))
        assertEquals(2025 to 12, HabitCalendarCalculator.stepMonth(2026, 1, -1))
        assertEquals(2026 to 11, HabitCalendarCalculator.stepMonth(2026, 12, -1))
    }

    @Test
    fun habitFilterMatchesDailyAndWeeklySchedules() {
        val dailySched = schedule("d", HabitFrequency.DAILY)
        val weekdaySched = schedule("w", HabitFrequency.WEEKDAYS)
        val weeklySched = schedule("t", HabitFrequency.TIMES_PER_WEEK, timesPerWeek = 3)

        assertTrue(com.myorbit.app.ui.habits.model.HabitFilter.DAILY.matches(HabitStatus.ACTIVE, dailySched))
        assertTrue(com.myorbit.app.ui.habits.model.HabitFilter.DAILY.matches(HabitStatus.ACTIVE, weekdaySched))
        assertFalse(com.myorbit.app.ui.habits.model.HabitFilter.DAILY.matches(HabitStatus.ACTIVE, weeklySched))
        assertFalse(com.myorbit.app.ui.habits.model.HabitFilter.DAILY.matches(HabitStatus.PAUSED, dailySched))

        assertTrue(com.myorbit.app.ui.habits.model.HabitFilter.WEEKLY.matches(HabitStatus.ACTIVE, weeklySched))
        assertFalse(com.myorbit.app.ui.habits.model.HabitFilter.WEEKLY.matches(HabitStatus.ACTIVE, dailySched))
        assertFalse(com.myorbit.app.ui.habits.model.HabitFilter.WEEKLY.matches(HabitStatus.ARCHIVED, weeklySched))
    }
}

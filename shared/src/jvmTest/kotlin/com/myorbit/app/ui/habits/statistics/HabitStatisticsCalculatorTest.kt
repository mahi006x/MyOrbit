package com.myorbit.app.ui.habits.statistics

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitStatisticsCalculatorTest {

    private fun habit(
        id: String = "h1",
        isAvoidance: Boolean = false,
        status: HabitStatus = HabitStatus.ACTIVE,
        type: HabitType = HabitType.BOOLEAN,
    ) = Habit(
        id = id,
        title = "Sample",
        type = type,
        isAvoidance = isAvoidance,
        targetValue = if (isAvoidance) 0.0 else 1.0,
        status = status,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun schedule(
        habitId: String = "h1",
        frequency: HabitFrequency = HabitFrequency.DAILY,
        daysOfWeek: List<Int> = emptyList(),
        timesPerWeek: Int? = null,
        startDate: String = "2026-12-01",
        endDate: String? = null,
    ) = HabitSchedule(
        id = "s1",
        habitId = habitId,
        frequency = frequency,
        daysOfWeek = daysOfWeek,
        timesPerWeek = timesPerWeek,
        startDate = startDate,
        endDate = endDate,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun completion(
        date: String,
        isCompleted: Boolean = true,
        value: Double = if (isCompleted) 1.0 else 0.0,
        habitId: String = "h1",
        updatedAt: Long = 10L,
    ) = HabitCompletion(
        id = "c-$date-$updatedAt",
        habitId = habitId,
        date = date,
        value = value,
        isCompleted = isCompleted,
        createdAt = updatedAt,
        updatedAt = updatedAt,
    )

    @Test
    fun noCompletionHistoryOnZeroEligibleDaysReturnsNullRate() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-23"),
            completions = emptyList(),
            asOfDate = "2026-12-23", // Today unlogged -> 0 eligible elapsed days
        )
        assertEquals(0, stats.totalRecordedDays)
        assertEquals(0, stats.totalSuccessfulCompletions)
        assertEquals(0, stats.totalUnsuccessfulCompletions)
        assertNull(stats.completionRatePercent)
        assertEquals(0, stats.daily?.eligibleScheduledDays)
        assertEquals(0, stats.daily?.missedScheduledDays)
        assertEquals(0, stats.daily?.currentStreak)
        assertEquals(0, stats.daily?.longestStreak)
    }

    @Test
    fun allScheduledDaysSuccessful() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", true),
                completion("2026-12-02", true),
                completion("2026-12-03", true),
            ),
            asOfDate = "2026-12-03",
        )
        assertEquals(3, stats.totalRecordedDays)
        assertEquals(100.0, stats.completionRatePercent)
        assertEquals(3, stats.daily?.currentStreak)
        assertEquals(3, stats.daily?.longestStreak)
        assertEquals(0, stats.daily?.missedScheduledDays)
    }

    @Test
    fun unsuccessfulDayBreaksStreak() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", true),
                completion("2026-12-02", true),
                completion("2026-12-03", false),
                completion("2026-12-04", true),
            ),
            asOfDate = "2026-12-04",
        )
        assertEquals(1, stats.totalUnsuccessfulCompletions)
        assertEquals(1, stats.daily?.currentStreak)
        assertEquals(2, stats.daily?.longestStreak)
        assertEquals(75.0, stats.completionRatePercent)
    }

    @Test
    fun missedScheduledDayBreaksStreak() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", true),
                completion("2026-12-02", true),
                // 2026-12-03 missed
                completion("2026-12-04", true),
            ),
            asOfDate = "2026-12-04",
        )
        assertEquals(1, stats.daily?.missedScheduledDays)
        assertEquals(4, stats.daily?.eligibleScheduledDays)
        assertEquals(1, stats.daily?.currentStreak)
        assertEquals(2, stats.daily?.longestStreak)
        assertEquals(75.0, stats.completionRatePercent)
    }

    @Test
    fun unscheduledWeekendDoesNotBreakWeekdayStreak() {
        // 2026-12-18 = Friday, 19 = Sat, 20 = Sun, 21 = Monday
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(frequency = HabitFrequency.WEEKDAYS, startDate = "2026-12-18"),
            completions = listOf(
                completion("2026-12-18", true),
                completion("2026-12-21", true),
            ),
            asOfDate = "2026-12-21",
        )
        assertEquals(2, stats.daily?.eligibleScheduledDays)
        assertEquals(0, stats.daily?.missedScheduledDays)
        assertEquals(2, stats.daily?.currentStreak)
        assertEquals(2, stats.daily?.longestStreak)
        assertEquals(100.0, stats.completionRatePercent)
    }

    @Test
    fun customDaysRespectConfiguredWeekdays() {
        // Mon(1) / Wed(3) / Fri(5): 2026-12-07 Mon, 09 Wed, 11 Fri
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.CUSTOM_DAYS,
                daysOfWeek = listOf(1, 3, 5),
                startDate = "2026-12-07",
            ),
            completions = listOf(
                completion("2026-12-07", true),
                completion("2026-12-09", true),
                completion("2026-12-11", true),
            ),
            asOfDate = "2026-12-13", // Sunday (unscheduled)
        )
        assertEquals(3, stats.daily?.eligibleScheduledDays)
        assertEquals(0, stats.daily?.missedScheduledDays)
        assertEquals(3, stats.daily?.currentStreak)
        assertEquals(100.0, stats.completionRatePercent)
    }

    @Test
    fun respectsScheduleStartAndEndDates() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-05", endDate = "2026-12-07"),
            completions = listOf(
                completion("2026-12-05", true),
                completion("2026-12-06", true),
                completion("2026-12-07", true),
            ),
            asOfDate = "2026-12-20",
        )
        assertEquals("2026-12-05", stats.effectiveStartDate)
        assertEquals("2026-12-07", stats.effectiveEndDate)
        assertEquals(3, stats.daily?.eligibleScheduledDays)
        assertEquals(0, stats.daily?.missedScheduledDays)
        assertEquals(3, stats.daily?.currentStreak)
        assertEquals(100.0, stats.completionRatePercent)
    }

    @Test
    fun todayUnloggedIsNotCountedAsMissedAndPreservesStreak() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", true),
                completion("2026-12-02", true),
            ),
            asOfDate = "2026-12-03",
        )
        assertEquals(2, stats.daily?.eligibleScheduledDays)
        assertEquals(0, stats.daily?.missedScheduledDays)
        assertEquals(2, stats.daily?.currentStreak)
        assertEquals(100.0, stats.completionRatePercent)
    }

    @Test
    fun todaySuccessExtendsCurrentStreak() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", true),
                completion("2026-12-02", true),
                completion("2026-12-03", true),
            ),
            asOfDate = "2026-12-03",
        )
        assertEquals(3, stats.daily?.currentStreak)
        assertEquals(3, stats.daily?.longestStreak)
    }

    @Test
    fun avoidanceSuccessAndSlipSemanticsAreRespected() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(isAvoidance = true),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", isCompleted = true, value = 0.0), // avoided
                completion("2026-12-02", isCompleted = false, value = 1.0), // slip
                completion("2026-12-03", isCompleted = true, value = 0.0), // avoided
            ),
            asOfDate = "2026-12-03",
        )
        assertEquals(2, stats.totalSuccessfulCompletions)
        assertEquals(1, stats.totalUnsuccessfulCompletions)
        assertEquals(1, stats.daily?.currentStreak)
        assertEquals(1, stats.daily?.longestStreak)
    }

    @Test
    fun timesPerWeekProgressAndConsecutiveWeeklyStreaks() {
        // Week 1: Mon 2026-12-07..Sun 13 -> 2/2 met
        // Week 2: Mon 2026-12-14..Sun 20 -> 3/2 met
        // Week 3 (current): Mon 2026-12-21..Sun 27 -> 1/2 in progress (grace rule)
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.TIMES_PER_WEEK,
                timesPerWeek = 2,
                startDate = "2026-12-07",
            ),
            completions = listOf(
                completion("2026-12-07", true),
                completion("2026-12-10", true),
                completion("2026-12-14", true),
                completion("2026-12-16", true),
                completion("2026-12-19", true),
                completion("2026-12-22", true),
            ),
            asOfDate = "2026-12-23",
        )
        assertNull(stats.daily)
        val weekly = assertNotNull(stats.weekly)
        assertEquals(2, weekly.weeklyTarget)
        assertEquals("2026-12-21", weekly.currentWeekStart)
        assertEquals(1, weekly.currentWeekSuccesses)
        assertEquals(50.0, weekly.currentWeekProgressPercent)
        assertFalse(weekly.currentWeekTargetMet)
        assertEquals(2, weekly.completedWeeks)
        assertEquals(2, weekly.evaluatedWeeks)
        assertEquals(2, weekly.currentWeeklyStreak)
        assertEquals(2, weekly.longestWeeklyStreak)
        assertEquals(100.0, stats.completionRatePercent)
    }

    @Test
    fun leapYearAndMonthYearBoundariesWorkCorrectly() {
        val leap = IsoDate.parse("2024-02-28").plusDays(1)
        assertEquals("2024-02-29", leap.toIsoString())
        assertEquals("2024-03-01", leap.plusDays(1).toIsoString())

        val nonLeap = IsoDate.parse("2026-02-28").plusDays(1)
        assertEquals("2026-03-01", nonLeap.toIsoString())

        val yearRoll = IsoDate.parse("2025-12-31").plusDays(1)
        assertEquals("2026-01-01", yearRoll.toIsoString())
        assertEquals("2025-12-31", yearRoll.minusDays(1).toIsoString())

        // Known Monday check: 2026-12-21 is Monday (1), 2026-12-27 is Sunday (7)
        assertEquals(1, IsoDate.parse("2026-12-21").dayOfWeekIso())
        assertEquals(7, IsoDate.parse("2026-12-27").dayOfWeekIso())
    }

    @Test
    fun duplicateDatesUseLatestUpdatedAtAndInvalidDatesThrow() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", isCompleted = false, updatedAt = 10L),
                completion("2026-12-01", isCompleted = true, updatedAt = 20L),
            ),
            asOfDate = "2026-12-01",
        )
        assertEquals(1, stats.totalRecordedDays)
        assertEquals(1, stats.totalSuccessfulCompletions)
        assertEquals(0, stats.totalUnsuccessfulCompletions)
        assertEquals(100.0, stats.completionRatePercent)

        assertFailsWith<IllegalArgumentException> {
            HabitStatisticsCalculator.calculate(
                habit = habit(),
                schedule = schedule(startDate = "2026-12-01"),
                completions = listOf(completion("2026-02-31", true)),
                asOfDate = "2026-12-01",
            )
        }
    }

    @Test
    fun pausedHabitRetainsHistoryAndSetsLimitationNote() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(status = HabitStatus.PAUSED),
            schedule = schedule(startDate = "2026-12-01"),
            completions = listOf(
                completion("2026-12-01", true),
                completion("2026-12-02", true),
            ),
            asOfDate = "2026-12-02",
        )
        assertEquals(2, stats.totalSuccessfulCompletions)
        assertNotNull(stats.pauseHistoryNote)
        assertTrue(stats.pauseHistoryNote.isNotBlank())
    }

    @Test
    fun outOfRangeCompletionsExcludedFromOverallTotals() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-05", endDate = "2026-12-08"),
            completions = listOf(
                completion("2026-12-04", true),  // before startDate
                completion("2026-12-05", true),  // in range
                completion("2026-12-06", false), // in range
                completion("2026-12-09", true),  // after endDate
                completion("2026-12-15", false), // after asOfDate
            ),
            asOfDate = "2026-12-10",
        )
        assertEquals(2, stats.totalRecordedDays)
        assertEquals(1, stats.totalSuccessfulCompletions)
        assertEquals(1, stats.totalUnsuccessfulCompletions)
    }

    @Test
    fun asOfDateBeforeStartDateReturnsZeroTotals() {
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-10"),
            completions = listOf(
                completion("2026-12-08", true),
                completion("2026-12-11", false),
            ),
            asOfDate = "2026-12-09",
        )
        assertEquals(0, stats.totalRecordedDays)
        assertEquals(0, stats.totalSuccessfulCompletions)
        assertEquals(0, stats.totalUnsuccessfulCompletions)
        assertNull(stats.completionRatePercent)
    }

    @Test
    fun partialBoundaryWeekUsesFullTimesPerWeekTarget() {
        // 2026-12-11 is Friday (partial first week: Fri–Sun, only 3 days, target = 4/week).
        val stats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.TIMES_PER_WEEK,
                timesPerWeek = 4,
                startDate = "2026-12-11",
            ),
            completions = listOf(
                completion("2026-12-11", true),
                completion("2026-12-12", true),
                completion("2026-12-13", true),
            ),
            asOfDate = "2026-12-15", // next week in progress
        )
        val weekly = assertNotNull(stats.weekly)
        assertEquals(1, weekly.evaluatedWeeks)
        assertEquals(0, weekly.completedWeeks)
        assertEquals(0, weekly.currentWeeklyStreak)
        assertEquals(0.0, stats.completionRatePercent)
    }

    @Test
    fun customDaysSupportsSundayAndEmptyListIsSafe() {
        // 2026-12-27 is Sunday (ISO weekday 7)
        val sundayStats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.CUSTOM_DAYS,
                daysOfWeek = listOf(7),
                startDate = "2026-12-21",
            ),
            completions = listOf(
                completion("2026-12-27", true),
            ),
            asOfDate = "2026-12-27",
        )
        assertEquals(1, sundayStats.daily?.eligibleScheduledDays)
        assertEquals(1, sundayStats.daily?.currentStreak)
        assertEquals(100.0, sundayStats.completionRatePercent)

        val emptyStats = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.CUSTOM_DAYS,
                daysOfWeek = emptyList(),
                startDate = "2026-12-21",
            ),
            completions = listOf(completion("2026-12-22", true)),
            asOfDate = "2026-12-23",
        )
        assertEquals(0, emptyStats.daily?.eligibleScheduledDays)
        assertNull(emptyStats.completionRatePercent)
        // Overall recorded totals still reflect valid in-range records on unscheduled days.
        assertEquals(1, emptyStats.totalRecordedDays)
        assertEquals(1, emptyStats.totalSuccessfulCompletions)
    }

    @Test
    fun habitEndingTodayAndEndingBeforeAsOfWithMissedFinalDay() {
        val endingToday = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01", endDate = "2026-12-02"),
            completions = listOf(completion("2026-12-01", true)),
            asOfDate = "2026-12-02",
        )
        assertEquals(1, endingToday.daily?.eligibleScheduledDays)
        assertEquals(0, endingToday.daily?.missedScheduledDays)
        assertEquals(1, endingToday.daily?.currentStreak)

        val endedWithMiss = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(startDate = "2026-12-01", endDate = "2026-12-02"),
            completions = listOf(completion("2026-12-01", true)),
            asOfDate = "2026-12-05",
        )
        assertEquals(2, endedWithMiss.daily?.eligibleScheduledDays)
        assertEquals(1, endedWithMiss.daily?.missedScheduledDays)
        assertEquals(0, endedWithMiss.daily?.currentStreak)
        assertEquals(1, endedWithMiss.daily?.longestStreak)
    }

    @Test
    fun weeklyStreakResetsAfterFailedPreviousWeekAndHandlesMondaySundayAsOf() {
        // Week 1 (Dec 7–13): 2/2 met; Week 2 (Dec 14–20): 1/2 failed; Week 3 (Dec 21–27): 1/2 in progress
        val statsMonday = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.TIMES_PER_WEEK,
                timesPerWeek = 2,
                startDate = "2026-12-07",
            ),
            completions = listOf(
                completion("2026-12-07", true),
                completion("2026-12-09", true),
                completion("2026-12-15", true),
                completion("2026-12-21", true),
            ),
            asOfDate = "2026-12-21", // Monday
        )
        assertEquals(0, statsMonday.weekly?.currentWeeklyStreak)
        assertEquals(1, statsMonday.weekly?.longestWeeklyStreak)
        assertEquals("2026-12-21", statsMonday.weekly?.currentWeekStart)

        val statsSunday = HabitStatisticsCalculator.calculate(
            habit = habit(),
            schedule = schedule(
                frequency = HabitFrequency.TIMES_PER_WEEK,
                timesPerWeek = 2,
                startDate = "2026-12-07",
            ),
            completions = listOf(
                completion("2026-12-07", true),
                completion("2026-12-09", true),
                completion("2026-12-15", true),
                completion("2026-12-21", true),
                completion("2026-12-27", true),
                completion("2026-12-26", true), // 3/2 raw = 150.0%
            ),
            asOfDate = "2026-12-27", // Sunday of same week
        )
        assertEquals("2026-12-21", statsSunday.weekly?.currentWeekStart)
        assertEquals(1, statsSunday.weekly?.currentWeeklyStreak)
        assertEquals(150.0, statsSunday.weekly?.currentWeekProgressPercent)
    }

    @Test
    fun gregorianCenturyYearOneAndNewYearWeekBoundaries() {
        assertFalse(IsoDate.isLeapYear(1900))
        assertTrue(IsoDate.isLeapYear(2000))
        assertFailsWith<IllegalArgumentException> { IsoDate.parse("1900-02-29") }
        assertEquals("2000-02-29", IsoDate.parse("2000-02-29").toIsoString())

        val yearOne = IsoDate.parse("0001-01-01")
        assertEquals("0001-01-01", IsoDate.fromEpochDay(yearOne.toEpochDay()).toIsoString())

        // 2025-12-31 is Wednesday; ISO week starts Monday 2025-12-29; 2026-01-01 is Thursday of same week
        assertEquals("2025-12-29", IsoDate.parse("2025-12-31").startOfWeekMonday().toIsoString())
        assertEquals("2025-12-29", IsoDate.parse("2026-01-01").startOfWeekMonday().toIsoString())
    }
}

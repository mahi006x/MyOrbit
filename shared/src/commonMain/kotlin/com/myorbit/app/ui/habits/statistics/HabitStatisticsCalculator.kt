package com.myorbit.app.ui.habits.statistics

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus

/**
 * Pure, deterministic statistics calculation engine for MyOrbit habits.
 *
 * Policies:
 * - **Success semantics:** Relies directly on `HabitCompletion.isCompleted`, which already
 *   encodes positive vs avoidance semantics (avoidance success = `true`, slip = `false`).
 * - **Duplicate dates:** If multiple records share the same date, the record with the
 *   highest `updatedAt` wins (ties broken by later position in the input list).
 * - **Invalid dates:** Any malformed or impossible calendar date throws [IllegalArgumentException].
 * - **Today grace rule:** An unlogged scheduled day equal to [asOfDate] is NOT counted as
 *   missed and does NOT break `currentStreak` before the day ends.
 * - **Weekly grace rule (`TIMES_PER_WEEK`):** An in-progress current week that has not yet
 *   reached `timesPerWeek` does NOT break `currentWeeklyStreak`.
 * - **Partial `TIMES_PER_WEEK` week policy:** Every evaluated calendar week (including a
 *   partial first or last week within the effective date range) is evaluated against the
 *   full `timesPerWeek` target. Partial weeks are intentionally not prorated or excluded.
 * - **Raw weekly progress:** `HabitWeeklyStatistics.currentWeekProgressPercent` is uncapped
 *   raw progress (`currentWeekSuccesses / weeklyTarget * 100.0`) and may exceed `100.0`.
 *   UI progress indicators should clamp their visual fraction separately.
 * - **Date-range totals:** `totalRecordedDays`, `totalSuccessfulCompletions`, and
 *   `totalUnsuccessfulCompletions` count only deduplicated records within
 *   `effectiveStartDate..effectiveEndDate` (including records on unscheduled weekdays),
 *   and are zero when the effective range is empty.
 * - **Pause history limitation:** Because the current schema does not persist historical
 *   pause intervals, paused habits retain their full historical record window and expose
 *   [HabitStatistics.pauseHistoryNote].
 */
object HabitStatisticsCalculator {

    private const val PAUSE_LIMITATION_NOTE =
        "Pause history is not stored; historical dates are not excluded for currently paused habits."

    fun calculate(
        habit: Habit,
        schedule: HabitSchedule?,
        completions: List<HabitCompletion>,
        asOfDate: String,
    ): HabitStatistics {
        val asOf = IsoDate.parse(asOfDate)

        // Filter to this habit, validate dates, and deduplicate by date keeping latest updatedAt.
        val dedupedByDate = LinkedHashMap<IsoDate, HabitCompletion>()
        for (completion in completions) {
            if (completion.habitId != habit.id) continue
            val parsedDate = IsoDate.parse(completion.date)
            val existing = dedupedByDate[parsedDate]
            if (existing == null || completion.updatedAt >= existing.updatedAt) {
                dedupedByDate[parsedDate] = completion
            }
        }

        val scheduleStart = schedule?.startDate?.let(IsoDate::parse)
        val scheduleEnd = schedule?.endDate?.let(IsoDate::parse)
        if (scheduleStart != null && scheduleEnd != null) {
            require(scheduleStart <= scheduleEnd) {
                "Schedule startDate (${schedule.startDate}) must not be after endDate (${schedule.endDate})."
            }
        }

        val effectiveStart = scheduleStart ?: dedupedByDate.keys.minOrNull()
        val effectiveEnd = when {
            scheduleEnd != null && scheduleEnd < asOf -> scheduleEnd
            else -> asOf
        }

        val pauseNote = if (habit.status == HabitStatus.PAUSED) PAUSE_LIMITATION_NOTE else null

        if (effectiveStart == null || effectiveStart > effectiveEnd) {
            val emptyWeekly = if (schedule?.frequency == HabitFrequency.TIMES_PER_WEEK) {
                val target = schedule.timesPerWeek ?: 0
                HabitWeeklyStatistics(
                    weeklyTarget = target,
                    currentWeekStart = asOf.startOfWeekMonday().toIsoString(),
                    currentWeekSuccesses = 0,
                    currentWeekProgressPercent = if (target > 0) 0.0 else null,
                    currentWeekTargetMet = false,
                    currentWeeklyStreak = 0,
                    longestWeeklyStreak = 0,
                    completedWeeks = 0,
                    evaluatedWeeks = 0,
                )
            } else {
                null
            }
            val emptyDaily = if (schedule?.frequency != HabitFrequency.TIMES_PER_WEEK) {
                HabitDailyStatistics(
                    eligibleScheduledDays = 0,
                    successfulScheduledDays = 0,
                    missedScheduledDays = 0,
                    currentStreak = 0,
                    longestStreak = 0,
                )
            } else {
                null
            }
            return HabitStatistics(
                habitId = habit.id,
                asOfDate = asOf.toIsoString(),
                effectiveStartDate = effectiveStart?.toIsoString(),
                effectiveEndDate = effectiveEnd.toIsoString(),
                totalRecordedDays = 0,
                totalSuccessfulCompletions = 0,
                totalUnsuccessfulCompletions = 0,
                completionRatePercent = null,
                daily = emptyDaily,
                weekly = emptyWeekly,
                pauseHistoryNote = pauseNote,
            )
        }

        val inRangeCompletions = dedupedByDate.filterKeys { date ->
            date >= effectiveStart && date <= effectiveEnd
        }
        val totalRecordedDays = inRangeCompletions.size
        val totalSuccessful = inRangeCompletions.values.count { it.isCompleted }
        val totalUnsuccessful = totalRecordedDays - totalSuccessful

        val frequency = schedule?.frequency ?: HabitFrequency.DAILY

        return if (frequency == HabitFrequency.TIMES_PER_WEEK) {
            val weekly = calculateWeekly(
                schedule = schedule!!,
                completionsByDate = inRangeCompletions,
                effectiveStart = effectiveStart,
                effectiveEnd = effectiveEnd,
                asOf = asOf,
            )
            val rate = if (weekly.evaluatedWeeks == 0) {
                null
            } else {
                (weekly.completedWeeks.toDouble() / weekly.evaluatedWeeks) * 100.0
            }
            HabitStatistics(
                habitId = habit.id,
                asOfDate = asOf.toIsoString(),
                effectiveStartDate = effectiveStart.toIsoString(),
                effectiveEndDate = effectiveEnd.toIsoString(),
                totalRecordedDays = totalRecordedDays,
                totalSuccessfulCompletions = totalSuccessful,
                totalUnsuccessfulCompletions = totalUnsuccessful,
                completionRatePercent = rate,
                daily = null,
                weekly = weekly,
                pauseHistoryNote = pauseNote,
            )
        } else {
            val daily = calculateDaily(
                schedule = schedule,
                completionsByDate = inRangeCompletions,
                effectiveStart = effectiveStart,
                effectiveEnd = effectiveEnd,
                asOf = asOf,
            )
            val rate = if (daily.eligibleScheduledDays == 0) {
                null
            } else {
                (daily.successfulScheduledDays.toDouble() / daily.eligibleScheduledDays) * 100.0
            }
            HabitStatistics(
                habitId = habit.id,
                asOfDate = asOf.toIsoString(),
                effectiveStartDate = effectiveStart.toIsoString(),
                effectiveEndDate = effectiveEnd.toIsoString(),
                totalRecordedDays = totalRecordedDays,
                totalSuccessfulCompletions = totalSuccessful,
                totalUnsuccessfulCompletions = totalUnsuccessful,
                completionRatePercent = rate,
                daily = daily,
                weekly = null,
                pauseHistoryNote = pauseNote,
            )
        }
    }

    private fun calculateDaily(
        schedule: HabitSchedule?,
        completionsByDate: Map<IsoDate, HabitCompletion>,
        effectiveStart: IsoDate,
        effectiveEnd: IsoDate,
        asOf: IsoDate,
    ): HabitDailyStatistics {
        var eligibleDays = 0
        var successfulDays = 0
        var missedDays = 0
        var runningStreak = 0
        var longestStreak = 0

        var cursor = effectiveStart
        while (cursor <= effectiveEnd) {
            if (isScheduledDay(cursor, schedule)) {
                val record = completionsByDate[cursor]
                when {
                    record != null && record.isCompleted -> {
                        eligibleDays++
                        successfulDays++
                        runningStreak++
                        if (runningStreak > longestStreak) longestStreak = runningStreak
                    }
                    record != null && !record.isCompleted -> {
                        eligibleDays++
                        runningStreak = 0
                    }
                    cursor < asOf -> {
                        eligibleDays++
                        missedDays++
                        runningStreak = 0
                    }
                    else -> {
                        // Today (cursor == asOf) unlogged: do not count as missed or break streak yet.
                    }
                }
            }
            cursor = cursor.plusDays(1L)
        }

        // Compute current streak walking backwards from effectiveEnd down to effectiveStart.
        var currentStreak = 0
        var back = effectiveEnd
        while (back >= effectiveStart) {
            if (isScheduledDay(back, schedule)) {
                val record = completionsByDate[back]
                when {
                    record != null && record.isCompleted -> currentStreak++
                    record == null && back == asOf -> {
                        // Today is still in progress; skip without breaking the streak.
                    }
                    else -> break
                }
            }
            back = back.minusDays(1L)
        }

        return HabitDailyStatistics(
            eligibleScheduledDays = eligibleDays,
            successfulScheduledDays = successfulDays,
            missedScheduledDays = missedDays,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
        )
    }

    private fun calculateWeekly(
        schedule: HabitSchedule,
        completionsByDate: Map<IsoDate, HabitCompletion>,
        effectiveStart: IsoDate,
        effectiveEnd: IsoDate,
        asOf: IsoDate,
    ): HabitWeeklyStatistics {
        val target = schedule.timesPerWeek ?: 0
        val currentWeekStart = asOf.startOfWeekMonday()

        val successesByWeek = mutableMapOf<IsoDate, Int>()
        for ((date, record) in completionsByDate) {
            if (date in effectiveStart..effectiveEnd && record.isCompleted) {
                val weekStart = date.startOfWeekMonday()
                successesByWeek[weekStart] = (successesByWeek[weekStart] ?: 0) + 1
            }
        }

        val currentWeekSuccesses = successesByWeek[currentWeekStart] ?: 0
        val currentWeekTargetMet = target > 0 && currentWeekSuccesses >= target
        val currentWeekProgress = if (target > 0) {
            (currentWeekSuccesses.toDouble() / target) * 100.0
        } else {
            null
        }

        val firstWeek = effectiveStart.startOfWeekMonday()
        val lastWeek = effectiveEnd.startOfWeekMonday()

        var evaluatedWeeks = 0
        var completedWeeks = 0
        var runningWeeklyStreak = 0
        var longestWeeklyStreak = 0

        var weekCursor = firstWeek
        while (weekCursor <= lastWeek) {
            val count = successesByWeek[weekCursor] ?: 0
            val met = target > 0 && count >= target
            when {
                met -> {
                    evaluatedWeeks++
                    completedWeeks++
                    runningWeeklyStreak++
                    if (runningWeeklyStreak > longestWeeklyStreak) {
                        longestWeeklyStreak = runningWeeklyStreak
                    }
                }
                weekCursor < currentWeekStart -> {
                    evaluatedWeeks++
                    runningWeeklyStreak = 0
                }
                else -> {
                    // Current in-progress week has not yet ended; do not count as missed.
                }
            }
            weekCursor = weekCursor.plusDays(7L)
        }

        var currentWeeklyStreak = 0
        var backWeek = lastWeek
        while (backWeek >= firstWeek) {
            val count = successesByWeek[backWeek] ?: 0
            val met = target > 0 && count >= target
            when {
                met -> currentWeeklyStreak++
                backWeek == currentWeekStart -> {
                    // In-progress week does not break the current weekly streak.
                }
                else -> break
            }
            backWeek = backWeek.minusDays(7L)
        }

        return HabitWeeklyStatistics(
            weeklyTarget = target,
            currentWeekStart = currentWeekStart.toIsoString(),
            currentWeekSuccesses = currentWeekSuccesses,
            currentWeekProgressPercent = currentWeekProgress,
            currentWeekTargetMet = currentWeekTargetMet,
            currentWeeklyStreak = currentWeeklyStreak,
            longestWeeklyStreak = longestWeeklyStreak,
            completedWeeks = completedWeeks,
            evaluatedWeeks = evaluatedWeeks,
        )
    }

    private fun isScheduledDay(date: IsoDate, schedule: HabitSchedule?): Boolean =
        when (schedule?.frequency ?: HabitFrequency.DAILY) {
            HabitFrequency.DAILY -> true
            HabitFrequency.WEEKDAYS -> date.dayOfWeekIso() in 1..5
            HabitFrequency.CUSTOM_DAYS -> date.dayOfWeekIso() in schedule!!.daysOfWeek
            HabitFrequency.TIMES_PER_WEEK -> false
        }
}

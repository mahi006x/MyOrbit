package com.myorbit.app.ui.habits

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.today.isHabitScheduledOnDate

enum class HabitsViewMode(val label: String) {
    LIST("List"),
    CALENDAR("Calendar"),
}

enum class CalendarDayStatus {
    COMPLETED,
    PARTIAL,
    MISSED,
    SCHEDULED_TODAY,
    FUTURE,
    UNSCHEDULED,
}

data class HabitCalendarDay(
    val date: IsoDate,
    val status: CalendarDayStatus,
    val scheduledCount: Int,
    val completedCount: Int,
) {
    val isoString: String get() = date.toIsoString()
}

data class CalendarScheduledHabitEntry(
    val habit: Habit,
    val schedule: HabitSchedule?,
    val completion: HabitCompletion?,
) {
    val isCompleted: Boolean get() = completion?.isCompleted == true
}

data class CalendarWeeklyHabitProgress(
    val habit: Habit,
    val schedule: HabitSchedule,
    val weeklyTarget: Int,
    val weeklyCompleted: Int,
    val completedOnSelectedDate: Boolean,
) {
    val progressPercent: Double
        get() = if (weeklyTarget <= 0) 0.0 else (weeklyCompleted.toDouble() / weeklyTarget) * 100.0
}

/**
 * Pure KMP calendar calculation engine reusing existing [Habit], [HabitSchedule],
 * [HabitCompletion], and [isHabitScheduledOnDate].
 *
 * - Never marks unscheduled days as [CalendarDayStatus.MISSED].
 * - Keeps `TIMES_PER_WEEK` habits in weekly progress rather than inventing daily occurrences.
 */
object HabitCalendarCalculator {

    fun computeMonthDays(
        year: Int,
        month: Int,
        today: IsoDate,
        habits: List<Habit>,
        schedulesByHabitId: Map<String, HabitSchedule?>,
        completionsByDate: Map<String, List<HabitCompletion>>,
    ): List<HabitCalendarDay> {
        val activeHabits = habits.filter { it.status == HabitStatus.ACTIVE }
        val totalDays = IsoDate.daysInMonth(year, month)

        return (1..totalDays).map { day ->
            val date = IsoDate(year, month, day)
            val iso = date.toIsoString()
            val scheduled = activeHabits.filter { habit ->
                isHabitScheduledOnDate(habit, schedulesByHabitId[habit.id], date)
            }
            val dayCompletions = completionsByDate[iso].orEmpty().associateBy { it.habitId }
            val completedCount = scheduled.count { dayCompletions[it.id]?.isCompleted == true }

            val status = when {
                scheduled.isEmpty() -> CalendarDayStatus.UNSCHEDULED
                date > today -> CalendarDayStatus.FUTURE
                completedCount == scheduled.size -> CalendarDayStatus.COMPLETED
                completedCount > 0 -> CalendarDayStatus.PARTIAL
                date == today -> CalendarDayStatus.SCHEDULED_TODAY
                else -> CalendarDayStatus.MISSED
            }

            HabitCalendarDay(
                date = date,
                status = status,
                scheduledCount = scheduled.size,
                completedCount = completedCount,
            )
        }
    }

    fun computeScheduledForDate(
        date: IsoDate,
        habits: List<Habit>,
        schedulesByHabitId: Map<String, HabitSchedule?>,
        completionsForDate: List<HabitCompletion>,
    ): List<CalendarScheduledHabitEntry> {
        val activeHabits = habits.filter { it.status == HabitStatus.ACTIVE }
        val byHabitId = completionsForDate.associateBy { it.habitId }

        return activeHabits
            .filter { isHabitScheduledOnDate(it, schedulesByHabitId[it.id], date) }
            .map { habit ->
                CalendarScheduledHabitEntry(
                    habit = habit,
                    schedule = schedulesByHabitId[habit.id],
                    completion = byHabitId[habit.id],
                )
            }
    }

    fun computeWeeklyTargetsForDate(
        date: IsoDate,
        habits: List<Habit>,
        schedulesByHabitId: Map<String, HabitSchedule?>,
        allCompletions: List<HabitCompletion>,
    ): List<CalendarWeeklyHabitProgress> {
        val weekStart = date.minusDays((date.dayOfWeekIso() - 1).toLong())
        val weekEnd = weekStart.plusDays(6)
        val dateIso = date.toIsoString()

        return habits
            .filter { it.status == HabitStatus.ACTIVE }
            .mapNotNull { habit ->
                val schedule = schedulesByHabitId[habit.id] ?: return@mapNotNull null
                if (schedule.frequency != HabitFrequency.TIMES_PER_WEEK) return@mapNotNull null

                val start = runCatching { IsoDate.parse(schedule.startDate) }.getOrNull()
                val end = schedule.endDate?.let { runCatching { IsoDate.parse(it) }.getOrNull() }
                if ((start != null && date < start) || (end != null && date > end)) return@mapNotNull null

                val weekLogs = allCompletions.filter { c ->
                    if (c.habitId != habit.id) return@filter false
                    val cDate = runCatching { IsoDate.parse(c.date) }.getOrNull() ?: return@filter false
                    cDate >= weekStart && cDate <= weekEnd
                }
                val weeklyCompleted = weekLogs.count { it.isCompleted }
                val completedToday = weekLogs.any { it.date == dateIso && it.isCompleted }

                CalendarWeeklyHabitProgress(
                    habit = habit,
                    schedule = schedule,
                    weeklyTarget = schedule.timesPerWeek ?: 1,
                    weeklyCompleted = weeklyCompleted,
                    completedOnSelectedDate = completedToday,
                )
            }
    }

    fun stepMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val totalMonths = (year * 12 + (month - 1)) + deltaMonths
        val newYear = totalMonths / 12
        val newMonth = (totalMonths % 12) + 1
        return if (newMonth <= 0) {
            (newYear - 1) to (newMonth + 12)
        } else {
            newYear to newMonth
        }
    }
}

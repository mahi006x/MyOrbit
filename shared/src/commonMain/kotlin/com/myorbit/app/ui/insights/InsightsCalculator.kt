package com.myorbit.app.ui.insights

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.TaskCompletion
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.ui.habits.statistics.HabitStatisticsCalculator
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.today.isHabitScheduledOnDate

enum class InsightsRange(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
}

data class InsightsDayPoint(
    val label: String,
    val date: IsoDate,
    val completed: Int,
    val total: Int,
    val percent: Double?,
    val isFuture: Boolean,
)

data class HabitInsightRow(
    val habitId: String,
    val title: String,
    val category: String,
    val isAvoidance: Boolean,
    val isWeeklyTarget: Boolean,
    val completionPercent: Double?,
    val currentStreak: Int,
    val bestStreak: Int,
    val completedCount: Int,
    val totalCount: Int,
)

data class CategoryTaskBreakdown(
    val category: String,
    val total: Int,
    val completed: Int,
) {
    val percent: Double get() = if (total == 0) 0.0 else (completed.toDouble() / total) * 100.0
}

data class PriorityTaskBreakdown(
    val priority: TaskPriority,
    val total: Int,
    val completed: Int,
) {
    val percent: Double get() = if (total == 0) 0.0 else (completed.toDouble() / total) * 100.0
}

data class InsightsSnapshot(
    val range: InsightsRange,
    val startDate: IsoDate,
    val endDate: IsoDate,
    val overallCompletionPercent: Double?,
    val habitsCompleted: Int,
    val habitsTotal: Int,
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val trendPoints: List<InsightsDayPoint>,
    val heatmapDays: List<InsightsDayPoint>,
    val habitRows: List<HabitInsightRow>,
    val tasksByCategory: List<CategoryTaskBreakdown>,
    val tasksByPriority: List<PriorityTaskBreakdown>,
) {
    val hasAnyData: Boolean
        get() = habitsTotal > 0 || tasksTotal > 0 || habitRows.isNotEmpty()
}

/**
 * Pure KMP analytics engine for the MyOrbit Insights screen.
 * Reuses [HabitStatisticsCalculator] and [isHabitScheduledOnDate] with zero mock data.
 *
 * Rules:
 * - Unscheduled days are never counted as missed.
 * - Future days (`date > asOfDate`) never count against progress.
 * - Paused and archived habits are excluded from active completion totals.
 * - `TIMES_PER_WEEK` habits contribute by weekly target (`completed / weeklyTarget`).
 */
object InsightsCalculator {

    fun dateBoundsFor(range: InsightsRange, asOf: IsoDate): Pair<IsoDate, IsoDate> = when (range) {
        InsightsRange.WEEK -> {
            val start = asOf.startOfWeekMonday()
            start to start.plusDays(6)
        }
        InsightsRange.MONTH -> {
            val start = IsoDate(asOf.year, asOf.month, 1)
            val end = IsoDate(asOf.year, asOf.month, IsoDate.daysInMonth(asOf.year, asOf.month))
            start to end
        }
        InsightsRange.YEAR -> {
            IsoDate(asOf.year, 1, 1) to IsoDate(asOf.year, 12, 31)
        }
    }

    fun calculate(
        range: InsightsRange,
        asOfDate: IsoDate,
        habits: List<Habit>,
        schedulesByHabitId: Map<String, HabitSchedule?>,
        habitCompletions: List<HabitCompletion>,
        tasks: List<TaskItem>,
        taskCompletions: List<TaskCompletion>,
    ): InsightsSnapshot {
        val (rangeStart, rangeEnd) = dateBoundsFor(range, asOfDate)
        val effectiveEnd = if (rangeEnd > asOfDate) asOfDate else rangeEnd
        val asOfIso = asOfDate.toIsoString()

        val activeHabits = habits.filter { it.status == HabitStatus.ACTIVE }
        val hCompByDate = habitCompletions.groupBy { it.date }
        val tCompByDate = taskCompletions.groupBy { it.completedDate }

        // Per-day points for range (and heatmap)
        val allRangeDays = generateDates(rangeStart, rangeEnd).map { d ->
            val iso = d.toIsoString()
            if (d > asOfDate) {
                InsightsDayPoint(
                    label = pointLabel(range, d),
                    date = d,
                    completed = 0,
                    total = 0,
                    percent = null,
                    isFuture = true,
                )
            } else {
                val hForDay = activeHabits.filter { isHabitScheduledOnDate(it, schedulesByHabitId[it.id], d) }
                val hLogs = hCompByDate[iso].orEmpty().associateBy { it.habitId }
                val hDone = hForDay.count { hLogs[it.id]?.isCompleted == true }

                val tForDay = tasks.filter { it.isScheduledOn(d) }
                val tLogs = tCompByDate[iso].orEmpty().associateBy { it.taskId }
                val tDone = tForDay.count { task ->
                    if (task.recurrence == TaskRecurrence.NONE) task.isCompleted
                    else tLogs[task.id]?.isCompleted == true
                }

                val dayTotal = hForDay.size + tForDay.size
                val dayDone = hDone + tDone
                InsightsDayPoint(
                    label = pointLabel(range, d),
                    date = d,
                    completed = dayDone,
                    total = dayTotal,
                    percent = if (dayTotal == 0) null else (dayDone.toDouble() / dayTotal) * 100.0,
                    isFuture = false,
                )
            }
        }

        // Aggregate trend points for YEAR by month (12 clean bars instead of 365)
        val trendPoints = if (range == InsightsRange.YEAR) {
            (1..12).map { m ->
                val monthDays = allRangeDays.filter { it.date.month == m }
                val nonFuture = monthDays.filterNot { it.isFuture }
                val tot = nonFuture.sumOf { it.total }
                val done = nonFuture.sumOf { it.completed }
                InsightsDayPoint(
                    label = monthShort(m),
                    date = IsoDate(asOfDate.year, m, 1),
                    completed = done,
                    total = tot,
                    percent = if (tot == 0) null else (done.toDouble() / tot) * 100.0,
                    isFuture = nonFuture.isEmpty(),
                )
            }
        } else {
            allRangeDays
        }

        // Heatmap always displays up to current month grid (for Week/Month) or last 35 days (for Year)
        val heatmapDays = when (range) {
            InsightsRange.MONTH -> allRangeDays
            InsightsRange.WEEK -> {
                val mStart = IsoDate(asOfDate.year, asOfDate.month, 1)
                val mEnd = IsoDate(asOfDate.year, asOfDate.month, IsoDate.daysInMonth(asOfDate.year, asOfDate.month))
                computeSimpleDayPoints(mStart, mEnd, asOfDate, activeHabits, schedulesByHabitId, hCompByDate, tasks, tCompByDate)
            }
            InsightsRange.YEAR -> {
                val hStart = asOfDate.minusDays(34)
                computeSimpleDayPoints(hStart, asOfDate, asOfDate, activeHabits, schedulesByHabitId, hCompByDate, tasks, tCompByDate)
            }
        }

        // Per-habit breakdown & totals (including TIMES_PER_WEEK by weekly target!)
        var totalHabitsEligible = 0
        var totalHabitsDone = 0
        var bestCurrentStreak = 0
        var bestAllTimeStreak = 0

        val habitRows = activeHabits.map { habit ->
            val sched = schedulesByHabitId[habit.id]
            val logs = habitCompletions.filter { it.habitId == habit.id }
            val stats = HabitStatisticsCalculator.calculate(
                habit = habit,
                schedule = sched,
                completions = logs,
                asOfDate = asOfIso,
            )
            val cStreak = stats.daily?.currentStreak ?: stats.weekly?.currentWeeklyStreak ?: 0
            val bStreak = stats.daily?.longestStreak ?: stats.weekly?.longestWeeklyStreak ?: 0
            if (cStreak > bestCurrentStreak) bestCurrentStreak = cStreak
            if (bStreak > bestAllTimeStreak) bestAllTimeStreak = bStreak

            val isWeekly = sched?.frequency == HabitFrequency.TIMES_PER_WEEK
            val (hDone, hTot) = if (isWeekly) {
                val target = sched.timesPerWeek ?: 1
                val schedStart = runCatching { IsoDate.parse(sched.startDate) }.getOrNull() ?: rangeStart
                val schedEnd = sched.endDate?.let { runCatching { IsoDate.parse(it) }.getOrNull() } ?: effectiveEnd
                val habitStart = if (schedStart > rangeStart) schedStart else rangeStart
                val habitEnd = if (schedEnd < effectiveEnd) schedEnd else effectiveEnd
                if (habitStart > habitEnd) {
                    0 to 0
                } else {
                    val weeksInRange = countWeeksIntersecting(habitStart, habitEnd)
                    val eligible = target * weeksInRange
                    val done = logs.count { c ->
                        val cd = runCatching { IsoDate.parse(c.date) }.getOrNull() ?: return@count false
                        cd >= habitStart && cd <= habitEnd && c.isCompleted
                    }
                    done to eligible
                }
            } else {
                val days = if (rangeStart <= effectiveEnd) generateDates(rangeStart, effectiveEnd) else emptyList()
                val scheduledDays = days.filter { isHabitScheduledOnDate(habit, sched, it) }
                val logsByDate = logs.associateBy { it.date }
                val done = scheduledDays.count { logsByDate[it.toIsoString()]?.isCompleted == true }
                done to scheduledDays.size
            }

            totalHabitsEligible += hTot
            totalHabitsDone += hDone

            HabitInsightRow(
                habitId = habit.id,
                title = habit.title,
                category = habit.category,
                isAvoidance = habit.isAvoidance,
                isWeeklyTarget = isWeekly,
                completionPercent = if (hTot == 0) null else (hDone.toDouble() / hTot) * 100.0,
                currentStreak = cStreak,
                bestStreak = bStreak,
                completedCount = hDone,
                totalCount = hTot,
            )
        }.sortedWith(
            compareByDescending<HabitInsightRow> { it.completionPercent ?: -1.0 }
                .thenByDescending { it.currentStreak }
                .thenBy { it.title.lowercase() },
        )

        // Task totals & breakdowns for range (up to asOfDate so future tasks don't penalize progress)
        val pastDays = if (rangeStart <= effectiveEnd) generateDates(rangeStart, effectiveEnd) else emptyList()
        var tasksTotal = 0
        var tasksCompleted = 0
        val categoryTotals = mutableMapOf<String, Int>()
        val categoryDone = mutableMapOf<String, Int>()
        val priorityTotals = mutableMapOf<TaskPriority, Int>()
        val priorityDone = mutableMapOf<TaskPriority, Int>()

        for (d in pastDays) {
            val iso = d.toIsoString()
            val tLogs = tCompByDate[iso].orEmpty().associateBy { it.taskId }
            for (task in tasks) {
                if (!task.isScheduledOn(d)) continue
                val done = if (task.recurrence == TaskRecurrence.NONE) task.isCompleted
                else tLogs[task.id]?.isCompleted == true
                tasksTotal++
                if (done) tasksCompleted++
                val cat = task.category.trim().ifEmpty { "General" }
                categoryTotals[cat] = (categoryTotals[cat] ?: 0) + 1
                if (done) categoryDone[cat] = (categoryDone[cat] ?: 0) + 1
                priorityTotals[task.priority] = (priorityTotals[task.priority] ?: 0) + 1
                if (done) priorityDone[task.priority] = (priorityDone[task.priority] ?: 0) + 1
            }
        }

        val overallDenom = totalHabitsEligible + tasksTotal
        val overallNum = totalHabitsDone + tasksCompleted
        val overallPct = if (overallDenom == 0) null else (overallNum.toDouble() / overallDenom) * 100.0

        return InsightsSnapshot(
            range = range,
            startDate = rangeStart,
            endDate = rangeEnd,
            overallCompletionPercent = overallPct,
            habitsCompleted = totalHabitsDone,
            habitsTotal = totalHabitsEligible,
            tasksCompleted = tasksCompleted,
            tasksTotal = tasksTotal,
            currentStreak = bestCurrentStreak,
            bestStreak = bestAllTimeStreak,
            trendPoints = trendPoints,
            heatmapDays = heatmapDays,
            habitRows = habitRows,
            tasksByCategory = categoryTotals.entries
                .map { (cat, tot) -> CategoryTaskBreakdown(cat, tot, categoryDone[cat] ?: 0) }
                .sortedByDescending { it.total },
            tasksByPriority = listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW)
                .map { p -> PriorityTaskBreakdown(p, priorityTotals[p] ?: 0, priorityDone[p] ?: 0) },
        )
    }

    private fun computeSimpleDayPoints(
        start: IsoDate,
        end: IsoDate,
        asOf: IsoDate,
        activeHabits: List<Habit>,
        schedulesByHabitId: Map<String, HabitSchedule?>,
        hCompByDate: Map<String, List<HabitCompletion>>,
        tasks: List<TaskItem>,
        tCompByDate: Map<String, List<TaskCompletion>>,
    ): List<InsightsDayPoint> = generateDates(start, end).map { d ->
        val iso = d.toIsoString()
        if (d > asOf) {
            InsightsDayPoint(d.day.toString(), d, 0, 0, null, isFuture = true)
        } else {
            val hForDay = activeHabits.filter { isHabitScheduledOnDate(it, schedulesByHabitId[it.id], d) }
            val hLogs = hCompByDate[iso].orEmpty().associateBy { it.habitId }
            val hDone = hForDay.count { hLogs[it.id]?.isCompleted == true }

            val tForDay = tasks.filter { it.isScheduledOn(d) }
            val tLogs = tCompByDate[iso].orEmpty().associateBy { it.taskId }
            val tDone = tForDay.count { task ->
                if (task.recurrence == TaskRecurrence.NONE) task.isCompleted
                else tLogs[task.id]?.isCompleted == true
            }
            val tot = hForDay.size + tForDay.size
            val done = hDone + tDone
            InsightsDayPoint(d.day.toString(), d, done, tot, if (tot == 0) null else (done.toDouble() / tot) * 100.0, false)
        }
    }

    private fun generateDates(start: IsoDate, end: IsoDate): List<IsoDate> {
        if (start > end) return emptyList()
        val list = mutableListOf<IsoDate>()
        var curr = start
        while (curr <= end) {
            list.add(curr)
            curr = curr.plusDays(1)
        }
        return list
    }

    private fun countWeeksIntersecting(start: IsoDate, end: IsoDate): Int {
        if (start > end) return 0
        var count = 0
        var curr = start.startOfWeekMonday()
        val endMonday = end.startOfWeekMonday()
        while (curr <= endMonday) {
            count++
            curr = curr.plusDays(7)
        }
        return count
    }

    private fun pointLabel(range: InsightsRange, date: IsoDate): String = when (range) {
        InsightsRange.WEEK -> when (date.dayOfWeekIso()) {
            1 -> "Mon"
            2 -> "Tue"
            3 -> "Wed"
            4 -> "Thu"
            5 -> "Fri"
            6 -> "Sat"
            7 -> "Sun"
            else -> ""
        }
        InsightsRange.MONTH -> date.day.toString()
        InsightsRange.YEAR -> monthShort(date.month)
    }

    private fun monthShort(m: Int): String = when (m) {
        1 -> "J"; 2 -> "F"; 3 -> "M"; 4 -> "A"; 5 -> "M"; 6 -> "J"
        7 -> "J"; 8 -> "A"; 9 -> "S"; 10 -> "O"; 11 -> "N"; 12 -> "D"
        else -> ""
    }
}

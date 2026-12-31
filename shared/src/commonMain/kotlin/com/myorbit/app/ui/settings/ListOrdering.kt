package com.myorbit.app.ui.settings

import com.myorbit.app.data.model.CompletedBehavior
import com.myorbit.app.data.model.ListSortRule
import com.myorbit.app.data.model.SortCriterion
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.ui.today.TodayHabitItem
import com.myorbit.app.ui.today.TodayTaskItem

private fun priorityRank(raw: String): Int = when (raw.uppercase()) {
    "HIGH" -> 0
    "MEDIUM" -> 1
    "LOW" -> 2
    else -> 1
}

private fun priorityRank(priority: TaskPriority): Int = when (priority) {
    TaskPriority.HIGH -> 0
    TaskPriority.MEDIUM -> 1
    TaskPriority.LOW -> 2
}

private fun compareByCriterion(
    criterion: SortCriterion,
    aPriority: Int,
    bPriority: Int,
    aTime: String?,
    bTime: String?,
    aTitle: String,
    bTitle: String,
): Int = when (criterion) {
    SortCriterion.PRIORITY -> aPriority.compareTo(bPriority)
    SortCriterion.TIME -> {
        val aMissing = aTime.isNullOrBlank()
        val bMissing = bTime.isNullOrBlank()
        when {
            aMissing && bMissing -> 0
            aMissing -> 1
            bMissing -> -1
            else -> aTime.compareTo(bTime)
        }
    }
    SortCriterion.ALPHABETICAL -> aTitle.lowercase().compareTo(bTitle.lowercase())
    SortCriterion.NONE -> 0
}

fun applyTodayHabitSettings(
    habits: List<TodayHabitItem>,
    sortRule: ListSortRule,
    completedBehavior: CompletedBehavior,
): List<TodayHabitItem> {
    val visible = if (completedBehavior == CompletedBehavior.HIDE) {
        habits.filterNot { it.isCompletedOnDate }
    } else {
        habits
    }

    val sorted = visible.sortedWith { a, b ->
        val first = compareByCriterion(
            criterion = sortRule.first,
            aPriority = priorityRank(a.uiItem.category.let { aPriorityOrDefault(a) }),
            bPriority = priorityRank(b.uiItem.category.let { aPriorityOrDefault(b) }),
            aTime = a.schedule?.reminderTime,
            bTime = b.schedule?.reminderTime,
            aTitle = a.uiItem.title,
            bTitle = b.uiItem.title,
        )
        if (first != 0) first
        else compareByCriterion(
            criterion = sortRule.second,
            aPriority = priorityRank(aPriorityOrDefault(a)),
            bPriority = priorityRank(aPriorityOrDefault(b)),
            aTime = a.schedule?.reminderTime,
            bTime = b.schedule?.reminderTime,
            aTitle = a.uiItem.title,
            bTitle = b.uiItem.title,
        )
    }

    return if (completedBehavior == CompletedBehavior.SEND_TO_BOTTOM) {
        sorted.sortedBy { if (it.isCompletedOnDate) 1 else 0 }
    } else {
        sorted
    }
}

private fun aPriorityOrDefault(item: TodayHabitItem): String = "MEDIUM"

fun applyTodayTaskSettings(
    tasks: List<TodayTaskItem>,
    oneTimeSort: ListSortRule,
    recurringSort: ListSortRule,
    completedBehavior: CompletedBehavior,
): List<TodayTaskItem> {
    val visible = if (completedBehavior == CompletedBehavior.HIDE) {
        tasks.filterNot { it.isCompletedOnDate }
    } else {
        tasks
    }

    val oneTime = visible
        .filter { it.recurrence == TaskRecurrence.NONE }
        .sortedWith { a, b -> compareTasks(a, b, oneTimeSort) }
    val recurring = visible
        .filter { it.recurrence != TaskRecurrence.NONE }
        .sortedWith { a, b -> compareTasks(a, b, recurringSort) }

    val combined = oneTime + recurring
    return if (completedBehavior == CompletedBehavior.SEND_TO_BOTTOM) {
        combined.sortedBy { if (it.isCompletedOnDate) 1 else 0 }
    } else {
        combined
    }
}

private fun compareTasks(a: TodayTaskItem, b: TodayTaskItem, rule: ListSortRule): Int {
    val first = compareByCriterion(
        criterion = rule.first,
        aPriority = priorityRank(a.priority),
        bPriority = priorityRank(b.priority),
        aTime = a.dueTime,
        bTime = b.dueTime,
        aTitle = a.title,
        bTitle = b.title,
    )
    if (first != 0) return first
    return compareByCriterion(
        criterion = rule.second,
        aPriority = priorityRank(a.priority),
        bPriority = priorityRank(b.priority),
        aTime = a.dueTime,
        bTime = b.dueTime,
        aTitle = a.title,
        bTitle = b.title,
    )
}

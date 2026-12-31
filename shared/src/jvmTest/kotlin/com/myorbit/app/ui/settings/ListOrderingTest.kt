package com.myorbit.app.ui.settings

import com.myorbit.app.data.model.CompletedBehavior
import com.myorbit.app.data.model.ListSortRule
import com.myorbit.app.data.model.SortCriterion
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.ui.today.TodayTaskItem
import kotlin.test.Test
import kotlin.test.assertEquals

class ListOrderingTest {

    private fun task(
        id: String,
        title: String,
        priority: TaskPriority,
        dueTime: String? = null,
        recurrence: TaskRecurrence = TaskRecurrence.NONE,
        completed: Boolean = false,
    ) = TodayTaskItem(
        task = TaskItem(
            id = id,
            title = title,
            scheduledDate = "2026-12-31",
            dueTime = dueTime,
            priority = priority,
            recurrence = recurrence,
            isCompleted = completed,
            createdAt = 1L,
            updatedAt = 1L,
        ),
        isCompletedOnDate = completed,
    )

    @Test
    fun sortsTasksByPriorityThenTime() {
        val items = listOf(
            task("t1", "Low task", TaskPriority.LOW, "08:00"),
            task("t2", "High late", TaskPriority.HIGH, "15:00"),
            task("t3", "High early", TaskPriority.HIGH, "09:00"),
        )
        val sorted = applyTodayTaskSettings(
            tasks = items,
            oneTimeSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.TIME),
            recurringSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
            completedBehavior = CompletedBehavior.KEEP_IN_PLACE,
        )
        assertEquals(listOf("t3", "t2", "t1"), sorted.map { it.id })
    }

    @Test
    fun completedBehaviorSendToBottomAndHide() {
        val items = listOf(
            task("done", "Alpha", TaskPriority.HIGH, completed = true),
            task("open", "Beta", TaskPriority.LOW, completed = false),
        )
        val bottom = applyTodayTaskSettings(
            tasks = items,
            oneTimeSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
            recurringSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
            completedBehavior = CompletedBehavior.SEND_TO_BOTTOM,
        )
        assertEquals(listOf("open", "done"), bottom.map { it.id })

        val hidden = applyTodayTaskSettings(
            tasks = items,
            oneTimeSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
            recurringSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
            completedBehavior = CompletedBehavior.HIDE,
        )
        assertEquals(listOf("open"), hidden.map { it.id })
    }

    @Test
    fun recurringTasksSortAlphabeticallyWithinPriority() {
        val items = listOf(
            task("r1", "Zeta", TaskPriority.MEDIUM, recurrence = TaskRecurrence.DAILY),
            task("r2", "Alpha", TaskPriority.MEDIUM, recurrence = TaskRecurrence.DAILY),
        )
        val sorted = applyTodayTaskSettings(
            tasks = items,
            oneTimeSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.TIME),
            recurringSort = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
            completedBehavior = CompletedBehavior.KEEP_IN_PLACE,
        )
        assertEquals(listOf("r2", "r1"), sorted.map { it.id })
    }
}

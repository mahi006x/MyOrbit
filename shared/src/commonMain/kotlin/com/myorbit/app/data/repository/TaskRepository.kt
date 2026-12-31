package com.myorbit.app.data.repository

import com.myorbit.app.data.model.TaskCompletion
import com.myorbit.app.data.model.TaskItem
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeAllTasks(): Flow<List<TaskItem>>

    fun observeTaskCompletionsForDate(date: String): Flow<List<TaskCompletion>>

    suspend fun getTaskById(id: String): TaskItem?

    suspend fun createTask(task: TaskItem)

    suspend fun updateTask(task: TaskItem)

    suspend fun deleteTask(id: String)

    /**
     * Marks [taskId] completed or incomplete on [date].
     *
     * For non-recurring tasks (`NONE`), updates the task row directly.
     * For recurring tasks (`DAILY`, `WEEKDAYS`, `WEEKLY`), upserts a per-date
     * [TaskCompletion] record so other dates are unaffected.
     */
    suspend fun setTaskCompleted(
        taskId: String,
        date: String,
        isCompleted: Boolean,
        completionId: String,
        timestamp: Long,
    )

    suspend fun getTaskCompletionsForDate(date: String): List<TaskCompletion>
}

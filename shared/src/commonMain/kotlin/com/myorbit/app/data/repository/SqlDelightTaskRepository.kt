package com.myorbit.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.myorbit.app.data.model.TaskCompletion
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.db.MyOrbitDatabase
import com.myorbit.app.db.Task
import com.myorbit.app.db.Task_completion
import com.myorbit.app.ui.habits.statistics.IsoDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightTaskRepository(
    private val database: MyOrbitDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TaskRepository {

    private val queries = database.taskQueries

    override fun observeAllTasks(): Flow<List<TaskItem>> =
        queries.selectAllTasks()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeTaskCompletionsForDate(date: String): Flow<List<TaskCompletion>> =
        queries.selectTaskCompletionsForDate(date)
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getTaskById(id: String): TaskItem? = withContext(ioDispatcher) {
        queries.selectTaskById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun createTask(task: TaskItem): Unit = withContext(ioDispatcher) {
        validateTask(task)
        val cleanTitle = task.title.trim()
        val cleanDescription = task.description.trim()
        val cleanCategory = task.category.trim().ifEmpty { "General" }
        val cleanDueTime = task.dueTime?.trim()?.takeIf { it.isNotEmpty() }

        queries.insertTask(
            id = task.id,
            title = cleanTitle,
            description = cleanDescription,
            scheduled_date = task.scheduledDate,
            due_time = cleanDueTime,
            priority = task.priority.name,
            category = cleanCategory,
            category_id = task.categoryId,
            recurrence_type = task.recurrence.name,
            is_completed = if (task.isCompleted) 1L else 0L,
            completed_at = task.completedAt,
            created_at = task.createdAt,
            updated_at = task.updatedAt,
        )
    }

    override suspend fun updateTask(task: TaskItem): Unit = withContext(ioDispatcher) {
        validateTask(task)
        val existing = queries.selectTaskById(task.id).executeAsOneOrNull()
            ?: throw IllegalArgumentException("Task '${task.id}' not found.")

        val cleanTitle = task.title.trim()
        val cleanDescription = task.description.trim()
        val cleanCategory = task.category.trim().ifEmpty { "General" }
        val cleanDueTime = task.dueTime?.trim()?.takeIf { it.isNotEmpty() }

        queries.updateTask(
            title = cleanTitle,
            description = cleanDescription,
            scheduled_date = task.scheduledDate,
            due_time = cleanDueTime,
            priority = task.priority.name,
            category = cleanCategory,
            category_id = task.categoryId,
            recurrence_type = task.recurrence.name,
            updated_at = task.updatedAt,
            id = existing.id,
        )
    }

    override suspend fun deleteTask(id: String): Unit = withContext(ioDispatcher) {
        queries.deleteTaskById(id)
    }

    override suspend fun setTaskCompleted(
        taskId: String,
        date: String,
        isCompleted: Boolean,
        completionId: String,
        timestamp: Long,
    ): Unit = withContext(ioDispatcher) {
        requireValidIsoDate(date)
        val existing = queries.selectTaskById(taskId).executeAsOneOrNull()
            ?: throw IllegalArgumentException("Task '$taskId' not found.")
        val recurrence = TaskRecurrence.fromStorage(existing.recurrence_type)
        val completedAt = if (isCompleted) timestamp else null

        if (recurrence == TaskRecurrence.NONE) {
            queries.updateTaskCompletion(
                is_completed = if (isCompleted) 1L else 0L,
                completed_at = completedAt,
                updated_at = timestamp,
                id = taskId,
            )
        } else {
            queries.upsertTaskCompletion(
                id = completionId,
                task_id = taskId,
                completed_date = date,
                is_completed = if (isCompleted) 1L else 0L,
                completed_at = completedAt,
                created_at = timestamp,
                updated_at = timestamp,
            )
        }
    }

    override suspend fun getTaskCompletionsForDate(date: String): List<TaskCompletion> =
        withContext(ioDispatcher) {
            requireValidIsoDate(date)
            queries.selectTaskCompletionsForDate(date).executeAsList().map { it.toDomain() }
        }

    private fun validateTask(task: TaskItem) {
        require(task.id.isNotBlank()) { "Task id must not be blank." }
        require(task.title.trim().isNotEmpty()) { "Task title is required." }
        requireValidIsoDate(task.scheduledDate)
        task.dueTime?.trim()?.takeIf { it.isNotEmpty() }?.let { time ->
            require(isValidTime(time)) { "Due time must use HH:mm format (e.g. 09:30)." }
        }
    }

    private fun requireValidIsoDate(value: String) {
        try {
            IsoDate.parse(value)
        } catch (e: Throwable) {
            throw IllegalArgumentException("Date '$value' must be a valid YYYY-MM-DD date.", e)
        }
    }

    private fun isValidTime(value: String): Boolean {
        val parts = value.split(":")
        if (parts.size != 2) return false
        if (parts[0].length != 2 || parts[1].length != 2) return false
        val hour = parts[0].toIntOrNull() ?: return false
        val minute = parts[1].toIntOrNull() ?: return false
        return hour in 0..23 && minute in 0..59
    }

    private fun Task.toDomain(): TaskItem = TaskItem(
        id = id,
        title = title,
        description = description,
        scheduledDate = scheduled_date,
        dueTime = due_time,
        priority = TaskPriority.fromStorage(priority),
        category = category,
        categoryId = category_id,
        recurrence = TaskRecurrence.fromStorage(recurrence_type),
        isCompleted = is_completed != 0L,
        completedAt = completed_at,
        createdAt = created_at,
        updatedAt = updated_at,
    )

    private fun Task_completion.toDomain(): TaskCompletion = TaskCompletion(
        id = id,
        taskId = task_id,
        completedDate = completed_date,
        isCompleted = is_completed != 0L,
        completedAt = completed_at,
        createdAt = created_at,
        updatedAt = updated_at,
    )
}

package com.myorbit.app.ui.today

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.model.TaskCompletion
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.habits.model.HabitUiMessage
import com.myorbit.app.ui.habits.model.toUiItem
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.util.currentTimeMillis
import com.myorbit.app.util.generateId
import com.myorbit.app.util.getCurrentDateTimeInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Date-aware ViewModel driving the MyOrbit Today dashboard.
 *
 * Uses [selectedDate] as the single source of truth for scheduled habits,
 * applicable tasks, completion logs, and daily progress calculations — with zero fake/mock data.
 */
class TodayViewModel(
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository? = null,
    private val todayDateProvider: () -> String = { getCurrentDateTimeInfo().isoDate },
    coroutineScope: CoroutineScope? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val nowMillisProvider: () -> Long = { currentTimeMillis() },
    private val idProvider: () -> String = { generateId() },
) {
    private val ownsScope: Boolean = coroutineScope == null
    private val scope: CoroutineScope = coroutineScope ?: CoroutineScope(SupervisorJob() + dispatcher)

    private val initialToday = todayDateProvider()
    private val _uiState = MutableStateFlow(
        TodayUiState(
            todayDate = initialToday,
            selectedDate = initialToday,
            isLoading = true,
        ),
    )
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var loadToken: Long = 0L
    private var nextMessageId: Long = 1L
    private var latestHabits: List<Habit> = emptyList()
    private var latestTasks: List<TaskItem> = emptyList()
    private var latestTaskCompletions: List<TaskCompletion> = emptyList()

    init {
        startObserving()
    }

    fun selectDate(isoDate: String) {
        val parsed = runCatching { IsoDate.parse(isoDate) }.getOrNull() ?: return
        val normalized = parsed.toIsoString()
        if (normalized == _uiState.value.selectedDate) return

        _uiState.update { current ->
            current.copy(
                selectedDate = normalized,
                isLoading = true,
                errorMessage = null,
                showDatePicker = false,
            )
        }
        startObserving()
    }

    fun stepDate(days: Long) {
        val current = runCatching { IsoDate.parse(_uiState.value.selectedDate) }.getOrNull() ?: return
        selectDate(current.plusDays(days).toIsoString())
    }

    fun goToToday() {
        val actualToday = todayDateProvider()
        _uiState.update { it.copy(todayDate = actualToday) }
        selectDate(actualToday)
    }

    fun openDatePicker() {
        _uiState.update { it.copy(showDatePicker = true) }
    }

    fun dismissDatePicker() {
        _uiState.update { it.copy(showDatePicker = false) }
    }

    fun retry() {
        startObserving()
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    // -------------------------------------------------------------------------
    // Task CRUD
    // -------------------------------------------------------------------------

    fun openAddTaskDialog() {
        val targetDate = _uiState.value.selectedDate.ifEmpty { todayDateProvider() }
        _uiState.update { it.copy(taskFormState = TaskFormDialogState.forNew(targetDate)) }
    }

    fun openEditTaskDialog(item: TodayTaskItem) {
        _uiState.update { it.copy(taskFormState = TaskFormDialogState.forEdit(item.task)) }
    }

    fun dismissTaskFormDialog() {
        if (_uiState.value.taskFormState.isSaving) return
        _uiState.update { it.copy(taskFormState = TaskFormDialogState()) }
    }

    fun updateTaskTitle(value: String) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(title = value, titleError = null, submitError = null))
        }
    }

    fun updateTaskDescription(value: String) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(description = value, submitError = null))
        }
    }

    fun updateTaskDate(value: String) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(scheduledDate = value, dateError = null, submitError = null))
        }
    }

    fun updateTaskDueTime(value: String) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(dueTime = value, timeError = null, submitError = null))
        }
    }

    fun updateTaskPriority(priority: TaskPriority) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(priority = priority, submitError = null))
        }
    }

    fun updateTaskCategory(category: String) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(category = category, submitError = null))
        }
    }

    fun updateTaskRecurrence(recurrence: TaskRecurrence) {
        _uiState.update { current ->
            val form = current.taskFormState
            if (!form.isVisible || form.isSaving) current
            else current.copy(taskFormState = form.copy(recurrence = recurrence, submitError = null))
        }
    }

    fun saveTaskForm() {
        val repo = taskRepository ?: return
        val form = _uiState.value.taskFormState
        if (!form.isVisible || form.isSaving) return

        val cleanTitle = form.title.trim()
        val cleanDate = form.scheduledDate.trim()
        val cleanTime = form.dueTime.trim()

        val titleError = if (cleanTitle.isEmpty()) "Task title is required." else null
        val dateError = if (runCatching { IsoDate.parse(cleanDate) }.isFailure) {
            "Use YYYY-MM-DD format."
        } else null
        val timeError = if (cleanTime.isNotEmpty() && !isValidTime(cleanTime)) {
            "Use 24-hour HH:mm format."
        } else null

        if (titleError != null || dateError != null || timeError != null) {
            _uiState.update {
                it.copy(
                    taskFormState = form.copy(
                        titleError = titleError,
                        dateError = dateError,
                        timeError = timeError,
                    ),
                )
            }
            return
        }

        _uiState.update { it.copy(taskFormState = form.copy(isSaving = true, submitError = null)) }

        scope.launch {
            try {
                val now = nowMillisProvider()
                val existingId = form.editingTaskId
                if (existingId == null) {
                    repo.createTask(
                        TaskItem(
                            id = idProvider(),
                            title = cleanTitle,
                            description = form.description.trim(),
                            scheduledDate = cleanDate,
                            dueTime = cleanTime.takeIf { it.isNotEmpty() },
                            priority = form.priority,
                            category = form.category.trim().ifEmpty { "General" },
                            recurrence = form.recurrence,
                            isCompleted = false,
                            completedAt = null,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                    _uiState.update { it.copy(taskFormState = TaskFormDialogState()) }
                    emitMessage("Task created.", HabitMessageType.SUCCESS)
                } else {
                    val existing = repo.getTaskById(existingId)
                        ?: throw IllegalStateException("Task no longer exists.")
                    repo.updateTask(
                        existing.copy(
                            title = cleanTitle,
                            description = form.description.trim(),
                            scheduledDate = cleanDate,
                            dueTime = cleanTime.takeIf { it.isNotEmpty() },
                            priority = form.priority,
                            category = form.category.trim().ifEmpty { "General" },
                            recurrence = form.recurrence,
                            updatedAt = now,
                        ),
                    )
                    _uiState.update { it.copy(taskFormState = TaskFormDialogState()) }
                    emitMessage("Task updated.", HabitMessageType.SUCCESS)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        taskFormState = it.taskFormState.copy(
                            isSaving = false,
                            submitError = error.message ?: "Failed to save task.",
                        ),
                    )
                }
            }
        }
    }

    fun toggleTaskCompletion(item: TodayTaskItem) {
        val repo = taskRepository ?: return
        val targetDate = _uiState.value.selectedDate
        val nextCompleted = !item.isCompletedOnDate

        scope.launch {
            try {
                repo.setTaskCompleted(
                    taskId = item.id,
                    date = targetDate,
                    isCompleted = nextCompleted,
                    completionId = idProvider(),
                    timestamp = nowMillisProvider(),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                emitMessage(error.message ?: "Failed to update task.", HabitMessageType.ERROR)
            }
        }
    }

    fun deleteTask(taskId: String) {
        val repo = taskRepository ?: return
        scope.launch {
            try {
                repo.deleteTask(taskId)
                _uiState.update { current ->
                    if (current.taskFormState.editingTaskId == taskId) {
                        current.copy(taskFormState = TaskFormDialogState())
                    } else {
                        current
                    }
                }
                emitMessage("Task deleted.", HabitMessageType.SUCCESS)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                emitMessage(error.message ?: "Failed to delete task.", HabitMessageType.ERROR)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Habit Quick Action & Log Dialog
    // -------------------------------------------------------------------------

    fun onHabitQuickAction(item: TodayHabitItem) {
        val ui = item.uiItem
        if (ui.type == HabitType.BOOLEAN && !ui.isAvoidance) {
            val targetDate = _uiState.value.selectedDate
            val nextValue = if (ui.isCompletedToday) 0.0 else 1.0
            scope.launch {
                try {
                    habitRepository.saveDailyCompletion(
                        id = idProvider(),
                        habitId = ui.id,
                        date = targetDate,
                        value = nextValue,
                        timestamp = nowMillisProvider(),
                        note = ui.todayNote,
                    )
                    if (_uiState.value.selectedDate == targetDate) {
                        reloadForDate(
                            dateString = targetDate,
                            activeToken = loadToken,
                            allHabits = latestHabits,
                            allTasks = latestTasks,
                            taskCompletions = latestTaskCompletions,
                        )
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    emitMessage(error.message ?: "Failed to update habit.", HabitMessageType.ERROR)
                }
            }
        } else {
            openLogDialog(item)
        }
    }

    fun openLogDialog(item: TodayHabitItem) {
        val targetDate = _uiState.value.selectedDate
        _uiState.update { current ->
            current.copy(
                logDialogState = HabitLogDialogState.forHabit(
                    item = item.uiItem,
                    todayIsoDate = targetDate,
                ),
            )
        }
    }

    fun updateLogBoolean(isSuccess: Boolean) {
        _uiState.update { current ->
            val log = current.logDialogState
            if (!log.isVisible || log.isSaving) current
            else current.copy(logDialogState = log.copy(booleanSuccessSelected = isSuccess, submitError = null))
        }
    }

    fun updateLogValue(value: String) {
        _uiState.update { current ->
            val log = current.logDialogState
            if (!log.isVisible || log.isSaving) current
            else current.copy(logDialogState = log.copy(valueInput = value, valueError = null, submitError = null))
        }
    }

    fun updateLogNote(note: String) {
        _uiState.update { current ->
            val log = current.logDialogState
            if (!log.isVisible || log.isSaving) current
            else current.copy(logDialogState = log.copy(note = note, submitError = null))
        }
    }

    fun dismissLogDialog() {
        if (_uiState.value.logDialogState.isSaving) return
        _uiState.update { it.copy(logDialogState = HabitLogDialogState()) }
    }

    fun saveLog() {
        val snapshot = _uiState.value.logDialogState
        val habit = snapshot.habit ?: return
        if (!snapshot.isVisible || snapshot.isSaving) return

        val resolvedValue = if (habit.type == HabitType.BOOLEAN) {
            if (habit.isAvoidance) {
                if (snapshot.booleanSuccessSelected) 0.0 else 1.0
            } else {
                if (snapshot.booleanSuccessSelected) 1.0 else 0.0
            }
        } else {
            val parsed = snapshot.valueInput.trim().toDoubleOrNull()
            when {
                parsed == null || !parsed.isFinite() -> {
                    _uiState.update {
                        it.copy(logDialogState = it.logDialogState.copy(valueError = "Enter a valid number."))
                    }
                    return
                }
                parsed < 0.0 -> {
                    _uiState.update {
                        it.copy(logDialogState = it.logDialogState.copy(valueError = "Value cannot be negative."))
                    }
                    return
                }
                habit.type == HabitType.COUNT && parsed % 1.0 != 0.0 -> {
                    _uiState.update {
                        it.copy(logDialogState = it.logDialogState.copy(valueError = "Enter a whole number."))
                    }
                    return
                }
                else -> parsed
            }
        }

        _uiState.update {
            it.copy(logDialogState = it.logDialogState.copy(isSaving = true, valueError = null, submitError = null))
        }

        scope.launch {
            try {
                val saved = habitRepository.saveDailyCompletion(
                    id = idProvider(),
                    habitId = habit.id,
                    date = snapshot.date,
                    value = resolvedValue,
                    timestamp = nowMillisProvider(),
                    note = snapshot.note.trim().takeIf { it.isNotEmpty() },
                )
                if (_uiState.value.selectedDate == snapshot.date) {
                    reloadForDate(
                        dateString = snapshot.date,
                        activeToken = loadToken,
                        allHabits = latestHabits,
                        allTasks = latestTasks,
                        taskCompletions = latestTaskCompletions,
                    )
                }
                _uiState.update { it.copy(logDialogState = HabitLogDialogState()) }
                val feedback = when {
                    habit.isAvoidance && saved.isCompleted -> "Logged as avoided."
                    habit.isAvoidance -> "Slip logged."
                    saved.isCompleted -> "Completion saved."
                    else -> "Progress saved."
                }
                emitMessage(feedback, HabitMessageType.SUCCESS)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        logDialogState = it.logDialogState.copy(
                            isSaving = false,
                            submitError = error.message ?: "Failed to save log.",
                        ),
                    )
                }
            }
        }
    }

    fun clear() {
        loadToken++
        observeJob?.cancel()
        observeJob = null
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun startObserving() {
        observeJob?.cancel()
        val activeToken = ++loadToken
        val targetDate = _uiState.value.selectedDate

        val tasksFlow = taskRepository?.observeAllTasks() ?: flowOf(emptyList())
        val taskCompletionsFlow = taskRepository?.observeTaskCompletionsForDate(targetDate)
            ?: flowOf(emptyList())

        observeJob = scope.launch {
            combine(
                habitRepository.observeAllHabits(),
                tasksFlow,
                taskCompletionsFlow,
            ) { allHabits, allTasks, taskCompletions ->
                Triple(allHabits, allTasks, taskCompletions)
            }
                .catch { error ->
                    if (error is CancellationException) throw error
                    if (activeToken != loadToken) return@catch
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load today's dashboard.",
                        )
                    }
                }
                .collect { (allHabits, allTasks, taskCompletions) ->
                    latestHabits = allHabits
                    latestTasks = allTasks
                    latestTaskCompletions = taskCompletions
                    try {
                        reloadForDate(targetDate, activeToken, allHabits, allTasks, taskCompletions)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Throwable) {
                        if (activeToken != loadToken) return@collect
                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                errorMessage = error.message ?: "Failed to load today's dashboard.",
                            )
                        }
                    }
                }
        }
    }

    private suspend fun reloadForDate(
        dateString: String,
        activeToken: Long,
        allHabits: List<Habit>,
        allTasks: List<TaskItem>,
        taskCompletions: List<TaskCompletion>,
    ) {
        val targetDate = IsoDate.parse(dateString)
        val activeHabits = allHabits.filter { it.status == HabitStatus.ACTIVE }

        val completionsByHabitId = habitRepository
            .getCompletionsInRange(habitId = null, startDate = dateString, endDate = dateString)
            .associateBy { it.habitId }

        val scheduledItems = mutableListOf<TodayHabitItem>()
        val weeklyItems = mutableListOf<TodayHabitItem>()

        for (habit in activeHabits) {
            val schedule = habitRepository.getSchedulesForHabit(habit.id).firstOrNull()
            val uiItem = habit.toUiItem(todayCompletion = completionsByHabitId[habit.id])
            val entry = TodayHabitItem(uiItem = uiItem, schedule = schedule)

            when {
                schedule?.frequency == HabitFrequency.TIMES_PER_WEEK -> {
                    val start = runCatching { IsoDate.parse(schedule.startDate) }.getOrNull()
                    val end = schedule.endDate?.let { runCatching { IsoDate.parse(it) }.getOrNull() }
                    val inRange = (start == null || targetDate >= start) && (end == null || targetDate <= end)
                    if (inRange) weeklyItems.add(entry)
                }
                isHabitScheduledOnDate(habit, schedule, targetDate) -> {
                    scheduledItems.add(entry)
                }
            }
        }

        val taskCompletionByTaskId = taskCompletions.associateBy { it.taskId }
        val scheduledTasks = allTasks
            .filter { it.isScheduledOn(targetDate) }
            .sortedWith(
                compareBy<TaskItem>(
                    { it.dueTime == null },
                    { it.dueTime.orEmpty() },
                    {
                        when (it.priority) {
                            TaskPriority.HIGH -> 0
                            TaskPriority.MEDIUM -> 1
                            TaskPriority.LOW -> 2
                        }
                    },
                    { it.createdAt },
                ),
            )
            .map { task ->
                val completed = if (task.recurrence == TaskRecurrence.NONE) {
                    task.isCompleted
                } else {
                    taskCompletionByTaskId[task.id]?.isCompleted == true
                }
                TodayTaskItem(task = task, isCompletedOnDate = completed)
            }

        if (activeToken != loadToken) return

        val totalHabits = scheduledItems.size
        val completedHabits = scheduledItems.count { it.isCompletedOnDate }
        val totalTasks = scheduledTasks.size
        val completedTasks = scheduledTasks.count { it.isCompletedOnDate }

        val habitProgress = if (totalHabits == 0) null else (completedHabits.toDouble() / totalHabits) * 100.0
        val taskProgress = if (totalTasks == 0) null else (completedTasks.toDouble() / totalTasks) * 100.0
        val totalApplicable = totalHabits + totalTasks
        val overallProgress = if (totalApplicable == 0) {
            null
        } else {
            ((completedHabits + completedTasks).toDouble() / totalApplicable) * 100.0
        }

        _uiState.update { current ->
            current.copy(
                isLoading = false,
                scheduledHabits = scheduledItems,
                weeklyHabits = weeklyItems,
                scheduledTasks = scheduledTasks,
                completedHabitCount = completedHabits,
                totalHabitCount = totalHabits,
                completedTaskCount = completedTasks,
                totalTaskCount = totalTasks,
                habitProgressPercent = habitProgress,
                taskProgressPercent = taskProgress,
                overallProgressPercent = overallProgress,
                errorMessage = null,
            )
        }
    }

    private fun isValidTime(value: String): Boolean {
        val parts = value.split(":")
        if (parts.size != 2 || parts[0].length != 2 || parts[1].length != 2) return false
        val hour = parts[0].toIntOrNull() ?: return false
        val minute = parts[1].toIntOrNull() ?: return false
        return hour in 0..23 && minute in 0..59
    }

    private fun emitMessage(text: String, type: HabitMessageType) {
        _uiState.update { current ->
            current.copy(message = HabitUiMessage(id = nextMessageId++, text = text, type = type))
        }
    }
}

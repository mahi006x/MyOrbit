package com.myorbit.app.ui.habits

import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.ui.habits.model.HabitFilter
import com.myorbit.app.ui.habits.model.HabitFormFieldErrors
import com.myorbit.app.ui.habits.model.HabitFormState
import com.myorbit.app.ui.habits.model.HabitFormValidator
import com.myorbit.app.ui.habits.model.HabitHistoryDialogState
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.habits.model.HabitStatisticsDialogState
import com.myorbit.app.ui.habits.model.HabitUiItem
import com.myorbit.app.ui.habits.model.HabitUiMessage
import com.myorbit.app.ui.habits.model.HabitUiState
import com.myorbit.app.ui.habits.model.toUiItem
import com.myorbit.app.ui.habits.statistics.HabitStatisticsCalculator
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Platform-independent presentation controller for the Habit module.
 *
 * Uses [StateFlow] and a constructor-injected [HabitRepository] with no AndroidX
 * ViewModel or Koin dependency so it runs identically on Android and Windows Desktop.
 *
 * Lifecycle note:
 * - If [coroutineScope] is omitted, this ViewModel creates and owns a [SupervisorJob]
 *   scope that **must** be released by calling [clear].
 * - If an external [coroutineScope] is passed (for example in tests or a lifecycle owner),
 *   [clear] cancels only the active observation job and leaves the caller's scope intact.
 */
class HabitViewModel(
    private val habitRepository: HabitRepository,
    private val todayDateProvider: () -> String = { getCurrentDateTimeInfo().isoDate },
    coroutineScope: CoroutineScope? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val nowMillisProvider: () -> Long = { currentTimeMillis() },
    private val idProvider: () -> String = { generateId() },
) {
    private val ownsScope: Boolean = coroutineScope == null
    private val scope: CoroutineScope = coroutineScope ?: CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow(HabitUiState(isLoading = true))
    val uiState: StateFlow<HabitUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(HabitFormState())
    val formState: StateFlow<HabitFormState> = _formState.asStateFlow()

    private val _logDialogState = MutableStateFlow(HabitLogDialogState())
    val logDialogState: StateFlow<HabitLogDialogState> = _logDialogState.asStateFlow()

    private val _historyDialogState = MutableStateFlow(HabitHistoryDialogState())
    val historyDialogState: StateFlow<HabitHistoryDialogState> = _historyDialogState.asStateFlow()

    private val _statisticsDialogState = MutableStateFlow(HabitStatisticsDialogState())
    val statisticsDialogState: StateFlow<HabitStatisticsDialogState> = _statisticsDialogState.asStateFlow()

    private var observeJob: Job? = null
    private var observationToken: Long = 0L
    private var historyToken: Long = 0L
    private var statisticsToken: Long = 0L
    private var nextMessageId: Long = 1L

    init {
        startObserving()
    }

    /**
     * Switches the active filter purely in memory without triggering any database queries.
     */
    fun selectFilter(filter: HabitFilter) {
        _uiState.update { current ->
            if (current.selectedFilter == filter) current
            else current.copy(selectedFilter = filter)
        }
    }

    /**
     * Retries loading habits and today's completions after an error state.
     */
    fun retry() {
        startObserving()
    }

    /**
     * Dismisses the currently displayed feedback banner/snackbar message.
     */
    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun pauseHabit(id: String, updatedAt: Long) {
        performAction(
            action = { habitRepository.pauseHabit(id, updatedAt) },
            successMessage = "Habit paused.",
            fallbackError = "Failed to pause habit.",
        )
    }

    fun resumeHabit(id: String, updatedAt: Long) {
        performAction(
            action = { habitRepository.resumeHabit(id, updatedAt) },
            successMessage = "Habit resumed.",
            fallbackError = "Failed to resume habit.",
        )
    }

    fun archiveHabit(id: String, archivedAt: Long) {
        performAction(
            action = { habitRepository.archiveHabit(id, archivedAt) },
            successMessage = "Habit archived.",
            fallbackError = "Failed to archive habit.",
        )
    }

    fun deleteHabit(id: String) {
        performAction(
            action = { habitRepository.deleteHabit(id) },
            successMessage = "Habit deleted.",
            fallbackError = "Failed to delete habit.",
        )
    }

    // ---- Habit Creation & Editing Form API (Phase 4.2.4.1) ----

    fun openCreateForm() {
        _formState.value = HabitFormState.forCreate(todayIsoDate = todayDateProvider())
    }

    fun openEditForm(habitId: String) {
        _formState.value = HabitFormState(
            isVisible = true,
            isEditing = true,
            isLoadingInitial = true,
            editingHabitId = habitId,
        )
        scope.launch {
            try {
                val habit = habitRepository.getHabitById(habitId)
                if (habit == null) {
                    _formState.value = HabitFormState()
                    emitMessage("Habit not found.", HabitMessageType.ERROR)
                    return@launch
                }
                val schedule = habitRepository.getSchedulesForHabit(habitId).firstOrNull()
                _formState.value = HabitFormState.forEdit(
                    habit = habit,
                    schedule = schedule,
                    todayIsoDate = todayDateProvider(),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _formState.value = HabitFormState()
                emitMessage(error.message ?: "Failed to load habit details.", HabitMessageType.ERROR)
            }
        }
    }

    fun updateFormTitle(value: String) = updateForm {
        copy(title = value, fieldErrors = fieldErrors.copy(title = null), submitError = null)
    }

    fun updateFormDescription(value: String) = updateForm {
        copy(description = value, submitError = null)
    }

    fun updateFormCategory(value: String) = updateForm {
        copy(category = value, submitError = null)
    }

    fun updateFormType(type: HabitType) = updateForm {
        val nextTarget = when {
            type == HabitType.BOOLEAN -> if (isAvoidance) "0" else "1"
            this.type == HabitType.BOOLEAN -> if (isAvoidance) "0" else "1"
            else -> targetValueInput
        }
        copy(
            type = type,
            targetValueInput = nextTarget,
            fieldErrors = fieldErrors.copy(targetValue = null),
            submitError = null,
        )
    }

    fun updateFormIsAvoidance(isAvoidance: Boolean) = updateForm {
        val nextTarget = when {
            type == HabitType.BOOLEAN -> if (isAvoidance) "0" else "1"
            isAvoidance && targetValueInput == "1" -> "0"
            !isAvoidance && targetValueInput == "0" -> "1"
            else -> targetValueInput
        }
        copy(
            isAvoidance = isAvoidance,
            targetValueInput = nextTarget,
            fieldErrors = fieldErrors.copy(targetValue = null),
            submitError = null,
        )
    }

    fun updateFormTargetValue(value: String) = updateForm {
        copy(targetValueInput = value, fieldErrors = fieldErrors.copy(targetValue = null), submitError = null)
    }

    fun updateFormUnit(value: String) = updateForm {
        copy(unit = value, submitError = null)
    }

    fun updateFormColorKey(colorKey: String) = updateForm {
        copy(colorKey = colorKey, submitError = null)
    }

    fun updateFormIconKey(iconKey: String) = updateForm {
        copy(iconKey = iconKey, submitError = null)
    }

    fun updateFormFrequency(frequency: HabitFrequency) = updateForm {
        val adjustedDays = when (frequency) {
            HabitFrequency.WEEKDAYS -> daysOfWeek.filter { it in 1..5 }.toSet()
            else -> daysOfWeek
        }
        copy(
            frequency = frequency,
            daysOfWeek = adjustedDays,
            fieldErrors = fieldErrors.copy(daysOfWeek = null, timesPerWeek = null),
            submitError = null,
        )
    }

    fun toggleFormDayOfWeek(day: Int) = updateForm {
        if (day !in 1..7) return@updateForm this
        val nextDays = if (day in daysOfWeek) daysOfWeek - day else daysOfWeek + day
        copy(daysOfWeek = nextDays, fieldErrors = fieldErrors.copy(daysOfWeek = null), submitError = null)
    }

    fun updateFormTimesPerWeek(value: String) = updateForm {
        copy(timesPerWeekInput = value, fieldErrors = fieldErrors.copy(timesPerWeek = null), submitError = null)
    }

    fun updateFormReminderTime(value: String) = updateForm {
        copy(reminderTime = value, fieldErrors = fieldErrors.copy(reminderTime = null), submitError = null)
    }

    fun updateFormPriority(priority: String) = updateForm {
        copy(priority = priority, submitError = null)
    }

    fun updateFormStartDate(value: String) = updateForm {
        copy(startDate = value, fieldErrors = fieldErrors.copy(startDate = null, endDate = null), submitError = null)
    }

    fun updateFormEndDate(value: String) = updateForm {
        copy(endDate = value, fieldErrors = fieldErrors.copy(endDate = null), submitError = null)
    }

    fun requestCloseForm() {
        val current = _formState.value
        if (current.isSaving) return
        if (current.hasUnsavedChanges) {
            _formState.update { it.copy(showDiscardConfirmation = true) }
        } else {
            _formState.value = HabitFormState()
        }
    }

    fun dismissDiscardConfirmation() = updateForm {
        copy(showDiscardConfirmation = false)
    }

    fun confirmDiscardForm() {
        _formState.value = HabitFormState()
    }

    fun saveForm() {
        val snapshot = _formState.value
        if (!snapshot.isVisible || snapshot.isLoadingInitial || snapshot.isSaving) return

        val errors = HabitFormValidator.validate(snapshot)
        if (errors.hasErrors) {
            _formState.update { it.copy(fieldErrors = errors, submitError = null) }
            return
        }

        _formState.update { it.copy(isSaving = true, fieldErrors = HabitFormFieldErrors(), submitError = null) }

        scope.launch {
            try {
                val now = nowMillisProvider()
                val habit = HabitFormValidator.buildHabit(
                    state = snapshot,
                    id = idProvider(),
                    timestamp = now,
                )
                val schedule = HabitFormValidator.buildSchedule(
                    state = snapshot,
                    scheduleId = idProvider(),
                    habitId = habit.id,
                    timestamp = now,
                )

                if (snapshot.isEditing) {
                    // Repository executes habit update + schedule upsert atomically in one transaction.
                    habitRepository.updateHabitWithSchedule(habit = habit, schedule = schedule)
                    _formState.value = HabitFormState()
                    emitMessage("Habit updated.", HabitMessageType.SUCCESS)
                } else {
                    // Repository executes habit + schedule insert atomically in one transaction.
                    habitRepository.createHabit(habit = habit, schedule = schedule)
                    _formState.value = HabitFormState()
                    emitMessage("Habit created.", HabitMessageType.SUCCESS)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _formState.update { current ->
                    current.copy(
                        isSaving = false,
                        submitError = error.message ?: "Failed to save habit.",
                    )
                }
            }
        }
    }

    // ---- Daily Completion Logging & History API (Phase 4.2.4.2) ----

    fun openLogDialog(item: HabitUiItem) {
        _logDialogState.value = HabitLogDialogState.forHabit(
            item = item,
            todayIsoDate = todayDateProvider(),
        )
    }

    fun updateLogBoolean(isSuccess: Boolean) {
        _logDialogState.update { current ->
            if (!current.isVisible || current.isSaving) current
            else current.copy(booleanSuccessSelected = isSuccess, submitError = null)
        }
    }

    fun updateLogValue(value: String) {
        _logDialogState.update { current ->
            if (!current.isVisible || current.isSaving) current
            else current.copy(valueInput = value, valueError = null, submitError = null)
        }
    }

    fun updateLogNote(note: String) {
        _logDialogState.update { current ->
            if (!current.isVisible || current.isSaving) current
            else current.copy(note = note, submitError = null)
        }
    }

    fun dismissLogDialog() {
        if (_logDialogState.value.isSaving) return
        _logDialogState.value = HabitLogDialogState()
    }

    fun saveLog() {
        val snapshot = _logDialogState.value
        val habit = snapshot.habit ?: return
        if (!snapshot.isVisible || snapshot.isSaving) return

        val resolvedValue = if (habit.type == HabitType.BOOLEAN) {
            if (habit.isAvoidance) {
                // Avoidance boolean: 0.0 = avoided (success), 1.0 = slip logged (not success)
                if (snapshot.booleanSuccessSelected) 0.0 else 1.0
            } else {
                // Positive boolean: 1.0 = completed, 0.0 = not completed
                if (snapshot.booleanSuccessSelected) 1.0 else 0.0
            }
        } else {
            val parsed = snapshot.valueInput.trim().toDoubleOrNull()
            when {
                parsed == null || !parsed.isFinite() -> {
                    _logDialogState.update { it.copy(valueError = "Enter a valid number.") }
                    return
                }
                parsed < 0.0 -> {
                    _logDialogState.update { it.copy(valueError = "Value cannot be negative.") }
                    return
                }
                habit.type == HabitType.COUNT && parsed % 1.0 != 0.0 -> {
                    _logDialogState.update { it.copy(valueError = "Enter a whole number.") }
                    return
                }
                else -> parsed
            }
        }

        _logDialogState.update { it.copy(isSaving = true, valueError = null, submitError = null) }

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
                refreshTodayCompletionsForDate(snapshot.date)
                _logDialogState.value = HabitLogDialogState()
                val feedback = when {
                    habit.isAvoidance && saved.isCompleted -> "Logged as avoided today."
                    habit.isAvoidance -> "Slip logged for today."
                    saved.isCompleted -> "Completion saved."
                    else -> "Progress saved."
                }
                emitMessage(feedback, HabitMessageType.SUCCESS)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _logDialogState.update { current ->
                    current.copy(
                        isSaving = false,
                        submitError = error.message ?: "Failed to save completion.",
                    )
                }
            }
        }
    }

    fun openHistoryDialog(item: HabitUiItem) {
        val activeToken = ++historyToken
        _historyDialogState.value = HabitHistoryDialogState(
            isVisible = true,
            isLoading = true,
            habitId = item.id,
            habitTitle = item.title,
            habitType = item.type,
            isAvoidance = item.isAvoidance,
            unit = item.unit,
        )
        scope.launch {
            try {
                val entries = habitRepository.getCompletionHistory(item.id)
                if (activeToken != historyToken) return@launch
                _historyDialogState.update { current ->
                    current.copy(isLoading = false, entries = entries, errorMessage = null)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (activeToken != historyToken) return@launch
                _historyDialogState.update { current ->
                    current.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load completion history.",
                    )
                }
            }
        }
    }

    fun dismissHistoryDialog() {
        historyToken++
        _historyDialogState.value = HabitHistoryDialogState()
    }

    // ---- On-Demand Habit Statistics API (Phase 4.2.5.2.1) ----

    fun openStatisticsDialog(item: HabitUiItem) {
        loadStatistics(
            habitId = item.id,
            habitTitle = item.title,
            habitType = item.type,
            isAvoidance = item.isAvoidance,
            unit = item.unit,
        )
    }

    fun retryStatistics() {
        val current = _statisticsDialogState.value
        val habitId = current.habitId ?: return
        if (!current.isVisible) return

        loadStatistics(
            habitId = habitId,
            habitTitle = current.habitTitle,
            habitType = current.habitType,
            isAvoidance = current.isAvoidance,
            unit = current.unit,
        )
    }

    fun dismissStatisticsDialog() {
        statisticsToken++
        _statisticsDialogState.value = HabitStatisticsDialogState()
    }

    private fun loadStatistics(
        habitId: String,
        habitTitle: String,
        habitType: HabitType,
        isAvoidance: Boolean,
        unit: String?,
    ) {
        val activeToken = ++statisticsToken
        _statisticsDialogState.value = HabitStatisticsDialogState(
            isVisible = true,
            isLoading = true,
            habitId = habitId,
            habitTitle = habitTitle,
            habitType = habitType,
            isAvoidance = isAvoidance,
            unit = unit,
            statistics = null,
            errorMessage = null,
        )

        scope.launch {
            try {
                val habit = habitRepository.getHabitById(habitId)
                if (activeToken != statisticsToken) return@launch
                if (habit == null) {
                    _statisticsDialogState.update { current ->
                        current.copy(
                            isLoading = false,
                            statistics = null,
                            errorMessage = "Habit not found.",
                        )
                    }
                    return@launch
                }

                // Follow the existing schedule selection convention used in openEditForm().
                val schedule = habitRepository.getSchedulesForHabit(habitId).firstOrNull()
                if (activeToken != statisticsToken) return@launch

                val completions = habitRepository.getCompletionHistory(habitId)
                if (activeToken != statisticsToken) return@launch

                val statistics = HabitStatisticsCalculator.calculate(
                    habit = habit,
                    schedule = schedule,
                    completions = completions,
                    asOfDate = todayDateProvider(),
                )
                if (activeToken != statisticsToken) return@launch

                _statisticsDialogState.update { current ->
                    current.copy(
                        isLoading = false,
                        statistics = statistics,
                        errorMessage = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (activeToken != statisticsToken) return@launch
                _statisticsDialogState.update { current ->
                    current.copy(
                        isLoading = false,
                        statistics = null,
                        errorMessage = error.message ?: "Failed to load habit statistics.",
                    )
                }
            }
        }
    }

    private suspend fun refreshTodayCompletionsForDate(date: String) {
        val completionsByHabitId = habitRepository
            .getCompletionsInRange(
                habitId = null,
                startDate = date,
                endDate = date,
            )
            .associateBy { it.habitId }

        _uiState.update { current ->
            current.copy(
                habits = current.habits.map { item ->
                    val completion = completionsByHabitId[item.id]
                    item.copy(
                        todayValue = completion?.value,
                        isCompletedToday = completion?.isCompleted == true,
                        todayNote = completion?.note,
                    )
                },
            )
        }
    }

    private fun updateForm(transform: HabitFormState.() -> HabitFormState) {
        _formState.update { current ->
            if (!current.isVisible || current.isSaving) current else current.transform()
        }
    }

    /**
     * Releases active observation work. If this ViewModel created its own default scope,
     * the scope itself is cancelled as well.
     */
    fun clear() {
        observationToken++
        historyToken++
        statisticsToken++
        _statisticsDialogState.value = HabitStatisticsDialogState()
        observeJob?.cancel()
        observeJob = null
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun startObserving() {
        observeJob?.cancel()
        val activeToken = ++observationToken
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        observeJob = scope.launch {
            habitRepository.observeAllHabits()
                .catch { error ->
                    if (error is CancellationException) throw error
                    if (activeToken != observationToken) return@catch
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load habits.",
                        )
                    }
                }
                .collect { allHabits ->
                    try {
                        val today = todayDateProvider()
                        // Single batch query for all completions on today's date (avoids N+1 reads).
                        val completionsByHabitId = habitRepository
                            .getCompletionsInRange(
                                habitId = null,
                                startDate = today,
                                endDate = today,
                            )
                            .associateBy { it.habitId }

                        if (activeToken != observationToken) return@collect

                        val uiItems = allHabits.map { habit ->
                            habit.toUiItem(todayCompletion = completionsByHabitId[habit.id])
                        }

                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                habits = uiItems,
                                errorMessage = null,
                            )
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Throwable) {
                        if (activeToken != observationToken) return@collect
                        _uiState.update { current ->
                            current.copy(
                                isLoading = false,
                                errorMessage = error.message ?: "Failed to load habits.",
                            )
                        }
                    }
                }
        }
    }

    private fun performAction(
        action: suspend () -> Unit,
        successMessage: String,
        fallbackError: String,
    ) {
        scope.launch {
            try {
                action()
                emitMessage(successMessage, HabitMessageType.SUCCESS)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                emitMessage(error.message ?: fallbackError, HabitMessageType.ERROR)
            }
        }
    }

    private fun emitMessage(text: String, type: HabitMessageType) {
        val message = HabitUiMessage(
            id = nextMessageId++,
            text = text,
            type = type,
        )
        _uiState.update { it.copy(message = message) }
    }
}

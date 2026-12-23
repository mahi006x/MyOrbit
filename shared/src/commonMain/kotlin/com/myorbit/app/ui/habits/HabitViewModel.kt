package com.myorbit.app.ui.habits

import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.ui.habits.model.HabitFilter
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.habits.model.HabitUiMessage
import com.myorbit.app.ui.habits.model.HabitUiState
import com.myorbit.app.ui.habits.model.toUiItem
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
) {
    private val ownsScope: Boolean = coroutineScope == null
    private val scope: CoroutineScope = coroutineScope ?: CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow(HabitUiState(isLoading = true))
    val uiState: StateFlow<HabitUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var observationToken: Long = 0L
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

    /**
     * Releases active observation work. If this ViewModel created its own default scope,
     * the scope itself is cancelled as well.
     */
    fun clear() {
        observationToken++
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

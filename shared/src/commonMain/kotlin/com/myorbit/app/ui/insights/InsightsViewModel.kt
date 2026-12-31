package com.myorbit.app.ui.insights

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.TaskCompletion
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.habits.statistics.IsoDate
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InsightsUiState(
    val isLoading: Boolean = true,
    val selectedRange: InsightsRange = InsightsRange.WEEK,
    val snapshot: InsightsSnapshot? = null,
    val errorMessage: String? = null,
)

class InsightsViewModel(
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val todayDateProvider: () -> String = { getCurrentDateTimeInfo().isoDate },
    coroutineScope: CoroutineScope? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) {
    private val ownsScope = coroutineScope == null
    private val scope = coroutineScope ?: CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObserving(InsightsRange.WEEK)
    }

    fun selectRange(range: InsightsRange) {
        if (range == _uiState.value.selectedRange && !_uiState.value.isLoading) return
        _uiState.update { it.copy(selectedRange = range, isLoading = true, errorMessage = null) }
        startObserving(range)
    }

    fun clear() {
        observeJob?.cancel()
        observeJob = null
        if (ownsScope) scope.cancel()
    }

    private fun startObserving(range: InsightsRange) {
        observeJob?.cancel()
        observeJob = scope.launch {
            combine(
                habitRepository.observeAllHabits(),
                taskRepository.observeAllTasks(),
            ) { habits, tasks -> habits to tasks }
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Failed to load insights.")
                    }
                }
                .collect { (habits, tasks) ->
                    try {
                        val today = IsoDate.parse(todayDateProvider())
                        val snapshot = loadSnapshot(range, today, habits, tasks)
                        _uiState.update {
                            it.copy(isLoading = false, snapshot = snapshot, errorMessage = null)
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Throwable) {
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = error.message ?: "Failed to calculate insights.")
                        }
                    }
                }
        }
    }

    private suspend fun loadSnapshot(
        range: InsightsRange,
        today: IsoDate,
        habits: List<Habit>,
        tasks: List<TaskItem>,
    ): InsightsSnapshot {
        val (rangeStart, rangeEnd) = InsightsCalculator.dateBoundsFor(range, today)
        val queryStart = minOf(rangeStart, today.minusDays(35)).toIsoString()
        val queryEnd = maxOf(rangeEnd, today).toIsoString()

        val schedules = mutableMapOf<String, HabitSchedule?>()
        for (h in habits) {
            schedules[h.id] = habitRepository.getSchedulesForHabit(h.id).firstOrNull()
        }

        val habitCompletions = habitRepository.getCompletionsInRange(
            habitId = null,
            startDate = queryStart,
            endDate = queryEnd,
        )

        val taskCompletions = mutableListOf<TaskCompletion>()
        var d = IsoDate.parse(queryStart)
        val endD = IsoDate.parse(queryEnd)
        while (d <= endD && d <= today) {
            taskCompletions.addAll(taskRepository.getTaskCompletionsForDate(d.toIsoString()))
            d = d.plusDays(1)
        }

        return InsightsCalculator.calculate(
            range = range,
            asOfDate = today,
            habits = habits,
            schedulesByHabitId = schedules,
            habitCompletions = habitCompletions,
            tasks = tasks,
            taskCompletions = taskCompletions,
        )
    }
}

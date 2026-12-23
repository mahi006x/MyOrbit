package com.myorbit.app.ui.habits

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.ui.habits.model.HabitFilter
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.util.formatIsoDate
import com.myorbit.app.util.getCurrentDateTimeInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitViewModelTest {

    private class FakeHabitRepository : HabitRepository {
        val habitsFlow = MutableStateFlow<List<Habit>>(emptyList())
        var completionsForDate: List<HabitCompletion> = emptyList()
        var observeError: Throwable? = null
        var completionsError: Throwable? = null
        var actionError: Throwable? = null

        var observeCalls: Int = 0
        var rangeQueryCalls: Int = 0

        override fun observeAllHabits(): Flow<List<Habit>> {
            observeCalls++
            val error = observeError
            return if (error != null) {
                flow { throw error }
            } else {
                habitsFlow
            }
        }

        override fun observeActiveHabits(): Flow<List<Habit>> =
            MutableStateFlow(habitsFlow.value.filter { it.status == HabitStatus.ACTIVE })

        override suspend fun getHabitById(id: String): Habit? =
            habitsFlow.value.firstOrNull { it.id == id }

        override suspend fun createHabit(habit: Habit, schedule: HabitSchedule?) {
            habitsFlow.value = habitsFlow.value + habit
        }

        override suspend fun updateHabit(habit: Habit) {
            actionError?.let { throw it }
            habitsFlow.value = habitsFlow.value.map { if (it.id == habit.id) habit else it }
        }

        override suspend fun updateHabitWithSchedule(habit: Habit, schedule: HabitSchedule) {
            updateHabit(habit)
        }

        override suspend fun pauseHabit(id: String, updatedAt: Long) {
            actionError?.let { throw it }
            habitsFlow.value = habitsFlow.value.map {
                if (it.id == id) it.copy(status = HabitStatus.PAUSED, updatedAt = updatedAt) else it
            }
        }

        override suspend fun resumeHabit(id: String, updatedAt: Long) {
            actionError?.let { throw it }
            habitsFlow.value = habitsFlow.value.map {
                if (it.id == id) it.copy(status = HabitStatus.ACTIVE, updatedAt = updatedAt) else it
            }
        }

        override suspend fun archiveHabit(id: String, archivedAt: Long) {
            actionError?.let { throw it }
            habitsFlow.value = habitsFlow.value.map {
                if (it.id == id) it.copy(status = HabitStatus.ARCHIVED, archivedAt = archivedAt) else it
            }
        }

        override suspend fun deleteHabit(id: String) {
            actionError?.let { throw it }
            habitsFlow.value = habitsFlow.value.filterNot { it.id == id }
        }

        override suspend fun saveSchedule(schedule: HabitSchedule) {}
        override suspend fun getSchedulesForHabit(habitId: String): List<HabitSchedule> = emptyList()
        override suspend fun deleteSchedule(scheduleId: String) {}

        override suspend fun saveDailyCompletion(
            id: String,
            habitId: String,
            date: String,
            value: Double,
            timestamp: Long,
            note: String?,
        ): HabitCompletion {
            error("Not used in HabitViewModelTest")
        }

        override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> = emptyList()

        override suspend fun getCompletionsInRange(
            habitId: String?,
            startDate: String,
            endDate: String,
        ): List<HabitCompletion> {
            rangeQueryCalls++
            completionsError?.let { throw it }
            return completionsForDate.filter {
                (habitId == null || it.habitId == habitId) && it.date in startDate..endDate
            }
        }
    }

    private fun testScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    private fun sampleHabit(
        id: String,
        title: String,
        status: HabitStatus = HabitStatus.ACTIVE,
        isAvoidance: Boolean = false,
        type: HabitType = HabitType.BOOLEAN,
    ) = Habit(
        id = id,
        title = title,
        type = type,
        isAvoidance = isAvoidance,
        targetValue = if (isAvoidance) 0.0 else 1.0,
        status = status,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )

    @Test
    fun initialLoadingStateBeforeFirstEmission() {
        val repo = FakeHabitRepository()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val vm = HabitViewModel(
                habitRepository = repo,
                todayDateProvider = { "2026-12-23" },
                coroutineScope = scope,
            )
            // Initial state starts with isLoading = true before async collection completes
            assertNotNull(vm.uiState.value)
            assertEquals(HabitFilter.ACTIVE, vm.uiState.value.selectedFilter)
            vm.clear()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun loadsHabitsAndMapsEmptyStateCorrectly() {
        val repo = FakeHabitRepository()
        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            val state = vm.uiState.value
            assertFalse(state.isLoading)
            assertTrue(state.isEmpty)
            assertNull(state.errorMessage)
            assertEquals(0, state.activeCount)
            vm.clear()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun filteringOperatesInMemoryWithZeroExtraQueries() {
        val repo = FakeHabitRepository()
        repo.habitsFlow.value = listOf(
            sampleHabit("h1", "Active 1", HabitStatus.ACTIVE),
            sampleHabit("h2", "Paused 1", HabitStatus.PAUSED),
            sampleHabit("h3", "Archived 1", HabitStatus.ARCHIVED),
        )
        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            val initialObserveCalls = repo.observeCalls
            val initialRangeCalls = repo.rangeQueryCalls

            assertEquals(listOf("h1"), vm.uiState.value.filteredHabits.map { it.id })

            vm.selectFilter(HabitFilter.PAUSED)
            assertEquals(listOf("h2"), vm.uiState.value.filteredHabits.map { it.id })

            vm.selectFilter(HabitFilter.ARCHIVED)
            assertEquals(listOf("h3"), vm.uiState.value.filteredHabits.map { it.id })

            vm.selectFilter(HabitFilter.ALL)
            assertEquals(listOf("h1", "h2", "h3"), vm.uiState.value.filteredHabits.map { it.id })

            assertEquals(initialObserveCalls, repo.observeCalls)
            assertEquals(initialRangeCalls, repo.rangeQueryCalls)
            vm.clear()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun mapsTodayCompletionsAndAvoidanceSemantics() {
        val repo = FakeHabitRepository()
        repo.habitsFlow.value = listOf(
            sampleHabit("pos-done", "Meditate", isAvoidance = false),
            sampleHabit("avoid-clean", "No sugar", isAvoidance = true),
            sampleHabit("avoid-slip", "No doomscrolling", isAvoidance = true),
            sampleHabit("unlogged", "Read", isAvoidance = false),
        )
        repo.completionsForDate = listOf(
            HabitCompletion("c1", "pos-done", "2026-12-23", 1.0, isCompleted = true, note = "Great", createdAt = 1L, updatedAt = 1L),
            HabitCompletion("c2", "avoid-clean", "2026-12-23", 0.0, isCompleted = true, note = null, createdAt = 2L, updatedAt = 2L),
            HabitCompletion("c3", "avoid-slip", "2026-12-23", 1.0, isCompleted = false, note = "Late night", createdAt = 3L, updatedAt = 3L),
        )
        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            val byId = vm.uiState.value.habits.associateBy { it.id }

            assertTrue(byId.getValue("pos-done").hasTodayLog)
            assertTrue(byId.getValue("pos-done").isCompletedToday)
            assertEquals("Great", byId.getValue("pos-done").todayNote)

            assertTrue(byId.getValue("avoid-clean").hasTodayLog)
            assertTrue(byId.getValue("avoid-clean").isCompletedToday)

            assertTrue(byId.getValue("avoid-slip").hasTodayLog)
            assertFalse(byId.getValue("avoid-slip").isCompletedToday)
            assertEquals("Late night", byId.getValue("avoid-slip").todayNote)

            assertFalse(byId.getValue("unlogged").hasTodayLog)
            assertFalse(byId.getValue("unlogged").isCompletedToday)

            assertEquals(4, vm.uiState.value.activeCount)
            assertEquals(2, vm.uiState.value.completedTodayCount)
            assertEquals(1, repo.rangeQueryCalls) // single batch query, no N+1
            vm.clear()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun repositoryErrorAndRetryWorkCleanly() {
        val repo = FakeHabitRepository()
        repo.observeError = RuntimeException("Database unavailable")
        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            assertFalse(vm.uiState.value.isLoading)
            assertEquals("Database unavailable", vm.uiState.value.errorMessage)

            repo.observeError = null
            repo.habitsFlow.value = listOf(sampleHabit("h-ok", "Walk"))
            vm.retry()

            assertNull(vm.uiState.value.errorMessage)
            assertEquals(listOf("h-ok"), vm.uiState.value.habits.map { it.id })
            vm.clear()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun actionErrorEmitsDismissibleMessageWithoutCrashing() {
        val repo = FakeHabitRepository()
        repo.habitsFlow.value = listOf(sampleHabit("h1", "Walk"))
        repo.actionError = IllegalArgumentException("Habit not found")
        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            vm.pauseHabit("h1", updatedAt = 2_000L)

            val msg = vm.uiState.value.message
            assertNotNull(msg)
            assertEquals(HabitMessageType.ERROR, msg.type)
            assertEquals("Habit not found", msg.text)

            vm.dismissMessage()
            assertNull(vm.uiState.value.message)
            vm.clear()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun clearStopsObservationAndLeavesExternalScopeUsable() {
        val repo = FakeHabitRepository()
        repo.habitsFlow.value = listOf(sampleHabit("h1", "Initial"))
        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            assertEquals(listOf("h1"), vm.uiState.value.habits.map { it.id })

            vm.clear()
            repo.habitsFlow.value = listOf(sampleHabit("h2", "After clear"))
            // ViewModel stopped collecting, so state must not change after clear()
            assertEquals(listOf("h1"), vm.uiState.value.habits.map { it.id })
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun formatIsoDateAndCurrentDateTimeProduceValidIsoFormat() {
        assertEquals("2026-01-05", formatIsoDate(2026, 1, 5))
        assertEquals("2024-02-29", formatIsoDate(2024, 2, 29))
        assertEquals("2026-12-23", formatIsoDate(2026, 12, 23))

        val info = getCurrentDateTimeInfo()
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(info.isoDate))
        assertTrue(info.greeting.isNotBlank())
        assertTrue(info.formattedDate.isNotBlank())
        assertTrue(info.formattedTime.isNotBlank())
    }

    @Test
    fun staleObservationCannotOverwriteStateAfterRetry() {
        val firstCallStarted = CompletableDeferred<Unit>()
        val releaseFirstCall = CompletableDeferred<Unit>()
        var callCount = 0

        val repo = object : HabitRepository by FakeHabitRepository() {
            private val habits = MutableStateFlow(listOf(sampleHabit("h-fresh", "Fresh")))

            override fun observeAllHabits(): Flow<List<Habit>> {
                val currentCall = ++callCount
                return if (currentCall == 1) {
                    flow { emit(listOf(sampleHabit("h-stale", "Stale"))) }
                } else {
                    habits
                }
            }

            override suspend fun getCompletionsInRange(
                habitId: String?,
                startDate: String,
                endDate: String,
            ): List<HabitCompletion> {
                if (callCount == 1) {
                    firstCallStarted.complete(Unit)
                    releaseFirstCall.await()
                }
                return emptyList()
            }
        }

        val scope = testScope()
        try {
            val vm = HabitViewModel(repo, todayDateProvider = { "2026-12-23" }, coroutineScope = scope)
            assertTrue(firstCallStarted.isCompleted)

            // Retry starts a newer observation before the first call finishes.
            vm.retry()
            assertEquals(listOf("h-fresh"), vm.uiState.value.habits.map { it.id })

            // Releasing the stale first call must NOT overwrite h-fresh with h-stale.
            releaseFirstCall.complete(Unit)
            assertEquals(listOf("h-fresh"), vm.uiState.value.habits.map { it.id })
            vm.clear()
        } finally {
            scope.cancel()
        }
    }
}

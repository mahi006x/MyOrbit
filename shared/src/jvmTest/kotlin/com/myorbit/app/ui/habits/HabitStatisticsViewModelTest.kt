package com.myorbit.app.ui.habits

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.SqlDelightHabitRepository
import com.myorbit.app.db.MyOrbitDatabase
import com.myorbit.app.ui.habits.model.toUiItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitStatisticsViewModelTest {

    private lateinit var driver: SqlDriver
    private lateinit var repository: SqlDelightHabitRepository
    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setup() {
        driver = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY).createDriver()
        repository = SqlDelightHabitRepository(
            database = MyOrbitDatabase(driver),
            ioDispatcher = Dispatchers.Unconfined,
        )
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @AfterTest
    fun teardown() {
        scope.cancel()
        driver.close()
    }

    private fun createViewModel(
        repo: HabitRepository = repository,
        today: String = "2026-12-23",
    ) = HabitViewModel(
        habitRepository = repo,
        todayDateProvider = { today },
        coroutineScope = scope,
    )

    private fun habit(
        id: String = "h1",
        title: String = "Read",
        type: HabitType = HabitType.BOOLEAN,
        isAvoidance: Boolean = false,
        unit: String? = null,
        status: HabitStatus = HabitStatus.ACTIVE,
    ) = Habit(
        id = id,
        title = title,
        type = type,
        isAvoidance = isAvoidance,
        targetValue = if (isAvoidance) 0.0 else 1.0,
        unit = unit,
        status = status,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun schedule(
        id: String = "s1",
        habitId: String = "h1",
        frequency: HabitFrequency = HabitFrequency.DAILY,
        timesPerWeek: Int? = null,
        startDate: String = "2026-12-21",
    ) = HabitSchedule(
        id = id,
        habitId = habitId,
        frequency = frequency,
        timesPerWeek = timesPerWeek,
        startDate = startDate,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun loadsDailyStatisticsAndPreservesDisplayMetadata(): Unit = runBlocking {
        val h = habit(id = "h-daily", title = "Walk", type = HabitType.DURATION, isAvoidance = false, unit = "min")
        repository.createHabit(h, schedule(habitId = h.id, startDate = "2026-12-21"))
        repository.saveDailyCompletion("c1", h.id, "2026-12-21", 1.0, 10L)
        repository.saveDailyCompletion("c2", h.id, "2026-12-22", 1.0, 20L)

        val vm = createViewModel(today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())

        val state = vm.statisticsDialogState.value
        assertTrue(state.isVisible)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals("h-daily", state.habitId)
        assertEquals("Walk", state.habitTitle)
        assertEquals(HabitType.DURATION, state.habitType)
        assertFalse(state.isAvoidance)
        assertEquals("min", state.unit)

        val stats = assertNotNull(state.statistics)
        assertEquals(100.0, stats.completionRatePercent)
        assertEquals(2, stats.daily?.currentStreak)
        assertEquals(2, stats.daily?.longestStreak)
        vm.clear()
    }

    @Test
    fun loadsTimesPerWeekStatistics(): Unit = runBlocking {
        val h = habit(id = "h-week", title = "Gym", type = HabitType.BOOLEAN)
        repository.createHabit(
            h,
            schedule(habitId = h.id, frequency = HabitFrequency.TIMES_PER_WEEK, timesPerWeek = 2, startDate = "2026-12-14"),
        )
        repository.saveDailyCompletion("w1", h.id, "2026-12-14", 1.0, 10L)
        repository.saveDailyCompletion("w2", h.id, "2026-12-17", 1.0, 20L)
        repository.saveDailyCompletion("w3", h.id, "2026-12-22", 1.0, 30L)

        val vm = createViewModel(today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())

        val stats = assertNotNull(vm.statisticsDialogState.value.statistics)
        assertNull(stats.daily)
        val weekly = assertNotNull(stats.weekly)
        assertEquals(2, weekly.weeklyTarget)
        assertEquals(1, weekly.currentWeekSuccesses)
        assertEquals(1, weekly.currentWeeklyStreak)
        vm.clear()
    }

    @Test
    fun missingHabitDisplaysErrorAndStopsLoading(): Unit = runBlocking {
        val vm = createViewModel()
        vm.openStatisticsDialog(habit(id = "missing", title = "Ghost").toUiItem())

        val state = vm.statisticsDialogState.value
        assertTrue(state.isVisible)
        assertFalse(state.isLoading)
        assertNull(state.statistics)
        assertEquals("Habit not found.", state.errorMessage)
        vm.clear()
    }

    @Test
    fun missingScheduleFollowsCalculatorFallback(): Unit = runBlocking {
        val h = habit(id = "h-nosched", title = "Stretch")
        repository.createHabit(h, schedule = null)
        repository.saveDailyCompletion("ns1", h.id, "2026-12-22", 1.0, 10L)

        val vm = createViewModel(today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())

        val stats = assertNotNull(vm.statisticsDialogState.value.statistics)
        assertEquals(1, stats.daily?.eligibleScheduledDays)
        assertEquals(1, stats.daily?.currentStreak)
        assertEquals(100.0, stats.completionRatePercent)
        vm.clear()
    }

    @Test
    fun emptyCompletionHistoryProducesNullableRate(): Unit = runBlocking {
        val h = habit(id = "h-empty", title = "Meditate")
        repository.createHabit(h, schedule(habitId = h.id, startDate = "2026-12-23"))

        val vm = createViewModel(today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())

        val stats = assertNotNull(vm.statisticsDialogState.value.statistics)
        assertEquals(0, stats.totalRecordedDays)
        assertNull(stats.completionRatePercent)
        vm.clear()
    }

    @Test
    fun repositoryFailureDisplaysErrorAndRetryRecoversSameHabit(): Unit = runBlocking {
        val h = habit(id = "h-retry", title = "Journal")
        repository.createHabit(h, schedule(habitId = h.id, startDate = "2026-12-22"))
        repository.saveDailyCompletion("r1", h.id, "2026-12-22", 1.0, 10L)

        var shouldFail = true
        val flakyRepo = object : HabitRepository by repository {
            override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> {
                if (shouldFail) throw RuntimeException("SQLite read error")
                return repository.getCompletionHistory(habitId)
            }
        }

        val vm = createViewModel(repo = flakyRepo, today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())

        val failedState = vm.statisticsDialogState.value
        assertTrue(failedState.isVisible)
        assertFalse(failedState.isLoading)
        assertEquals("h-retry", failedState.habitId)
        assertEquals("SQLite read error", failedState.errorMessage)

        shouldFail = false
        vm.retryStatistics()

        val recovered = vm.statisticsDialogState.value
        assertTrue(recovered.isVisible)
        assertFalse(recovered.isLoading)
        assertNull(recovered.errorMessage)
        assertEquals("h-retry", recovered.habitId)
        assertNotNull(recovered.statistics)
        assertEquals(1, recovered.statistics.totalSuccessfulCompletions)
        vm.clear()
    }

    @Test
    fun switchingHabitsMidRequestDiscardsStaleResult(): Unit = runBlocking {
        val h1 = habit(id = "h1", title = "First")
        val h2 = habit(id = "h2", title = "Second")
        repository.createHabit(h1, schedule(id = "s1", habitId = "h1", startDate = "2026-12-22"))
        repository.createHabit(h2, schedule(id = "s2", habitId = "h2", startDate = "2026-12-22"))
        repository.saveDailyCompletion("c1", "h1", "2026-12-22", 1.0, 10L)

        val h1Started = CompletableDeferred<Unit>()
        val releaseH1 = CompletableDeferred<Unit>()

        val controlledRepo = object : HabitRepository by repository {
            override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> {
                if (habitId == "h1") {
                    h1Started.complete(Unit)
                    releaseH1.await()
                }
                return repository.getCompletionHistory(habitId)
            }
        }

        val vm = createViewModel(repo = controlledRepo, today = "2026-12-23")
        vm.openStatisticsDialog(h1.toUiItem())
        assertTrue(h1Started.isCompleted)

        // Switch to h2 while h1 is suspended.
        vm.openStatisticsDialog(h2.toUiItem())
        assertEquals("h2", vm.statisticsDialogState.value.habitId)
        assertEquals("Second", vm.statisticsDialogState.value.habitTitle)
        assertEquals(0, vm.statisticsDialogState.value.statistics?.totalRecordedDays)

        // Releasing stale h1 must NOT overwrite h2.
        releaseH1.complete(Unit)
        assertEquals("h2", vm.statisticsDialogState.value.habitId)
        assertEquals(0, vm.statisticsDialogState.value.statistics?.totalRecordedDays)
        vm.clear()
    }

    @Test
    fun dismissingWhileLoadingPreventsReopeningDialog(): Unit = runBlocking {
        val h = habit(id = "h-dim", title = "Reading")
        repository.createHabit(h, schedule(habitId = h.id, startDate = "2026-12-22"))

        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val controlledRepo = object : HabitRepository by repository {
            override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> {
                started.complete(Unit)
                release.await()
                return emptyList()
            }
        }

        val vm = createViewModel(repo = controlledRepo, today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())
        assertTrue(started.isCompleted)
        assertTrue(vm.statisticsDialogState.value.isLoading)

        vm.dismissStatisticsDialog()
        assertFalse(vm.statisticsDialogState.value.isVisible)

        release.complete(Unit)
        assertFalse(vm.statisticsDialogState.value.isVisible)
        assertNull(vm.statisticsDialogState.value.statistics)
        vm.clear()
    }

    @Test
    fun clearInvalidatesOutstandingStatisticsRequest(): Unit = runBlocking {
        val h = habit(id = "h-clr", title = "Focus")
        repository.createHabit(h, schedule(habitId = h.id, startDate = "2026-12-22"))

        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val controlledRepo = object : HabitRepository by repository {
            override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> {
                started.complete(Unit)
                release.await()
                return emptyList()
            }
        }

        val vm = createViewModel(repo = controlledRepo, today = "2026-12-23")
        vm.openStatisticsDialog(h.toUiItem())
        assertTrue(started.isCompleted)

        vm.clear()
        release.complete(Unit)

        assertFalse(vm.statisticsDialogState.value.isVisible)
        assertNull(vm.statisticsDialogState.value.statistics)
    }

    @Test
    fun pausedHabitPreservesPauseHistoryNoteAndArchivedHabitLoads(): Unit = runBlocking {
        val paused = habit(id = "h-paused", title = "Paused", status = HabitStatus.PAUSED, isAvoidance = true)
        val archived = habit(id = "h-archived", title = "Archived", status = HabitStatus.ARCHIVED)
        repository.createHabit(paused, schedule(id = "sp", habitId = paused.id, startDate = "2026-12-22"))
        repository.createHabit(archived, schedule(id = "sa", habitId = archived.id, startDate = "2026-12-22"))
        repository.saveDailyCompletion("cp", paused.id, "2026-12-22", 0.0, 10L)
        repository.saveDailyCompletion("ca", archived.id, "2026-12-22", 1.0, 20L)

        val vm = createViewModel(today = "2026-12-23")
        vm.openStatisticsDialog(paused.toUiItem())
        assertTrue(vm.statisticsDialogState.value.isAvoidance)
        assertNotNull(vm.statisticsDialogState.value.statistics?.pauseHistoryNote)

        vm.openStatisticsDialog(archived.toUiItem())
        val archStats = assertNotNull(vm.statisticsDialogState.value.statistics)
        assertEquals("h-archived", archStats.habitId)
        assertEquals(1, archStats.totalSuccessfulCompletions)
        assertNull(archStats.pauseHistoryNote)
        vm.clear()
    }
}

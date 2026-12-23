package com.myorbit.app.ui.habits

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.SqlDelightHabitRepository
import com.myorbit.app.db.MyOrbitDatabase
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

class HabitCompletionLoggingTest {

    private lateinit var driver: SqlDriver
    private lateinit var repository: SqlDelightHabitRepository
    private lateinit var scope: CoroutineScope
    private var idCounter = 0

    @BeforeTest
    fun setup() {
        driver = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY).createDriver()
        repository = SqlDelightHabitRepository(
            database = MyOrbitDatabase(driver),
            ioDispatcher = Dispatchers.Unconfined,
        )
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        idCounter = 0
    }

    @AfterTest
    fun teardown() {
        scope.cancel()
        driver.close()
    }

    private fun createViewModel() = HabitViewModel(
        habitRepository = repository,
        todayDateProvider = { "2026-12-23" },
        coroutineScope = scope,
        nowMillisProvider = { 5_000L },
        idProvider = { "log-${++idCounter}" },
    )

    @Test
    fun booleanPositiveHabitLogsCompletedAndIncomplete(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-bool", title = "Read daily", type = HabitType.BOOLEAN, createdAt = 1L, updatedAt = 1L),
        )
        val vm = createViewModel()
        val item = vm.uiState.value.habits.single()

        vm.openLogDialog(item)
        vm.updateLogBoolean(true)
        vm.updateLogNote("Finished chapter 3")
        vm.saveLog()

        var updated = vm.uiState.value.habits.single()
        assertTrue(updated.hasTodayLog)
        assertTrue(updated.isCompletedToday)
        assertEquals(1.0, updated.todayValue)
        assertEquals("Finished chapter 3", updated.todayNote)
        assertEquals(1, vm.uiState.value.completedTodayCount)

        // Update same day to not completed and clear note
        vm.openLogDialog(updated)
        vm.updateLogBoolean(false)
        vm.updateLogNote("")
        vm.saveLog()

        updated = vm.uiState.value.habits.single()
        assertTrue(updated.hasTodayLog)
        assertFalse(updated.isCompletedToday)
        assertEquals(0.0, updated.todayValue)
        assertNull(updated.todayNote)
        assertEquals(1, repository.getCompletionHistory("h-bool").size) // no duplicates
        vm.clear()
    }

    @Test
    fun avoidanceBooleanLogsCleanDayAndSlipAccurately(): Unit = runBlocking {
        repository.createHabit(
            Habit(
                id = "h-avoid",
                title = "Avoid junk food",
                type = HabitType.BOOLEAN,
                isAvoidance = true,
                targetValue = 0.0,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        val vm = createViewModel()

        // Clean day (avoided) -> 0.0, isCompleted = true
        vm.openLogDialog(vm.uiState.value.habits.single())
        vm.updateLogBoolean(true)
        vm.saveLog()
        var item = vm.uiState.value.habits.single()
        assertTrue(item.hasTodayLog)
        assertTrue(item.isCompletedToday)
        assertEquals(0.0, item.todayValue)

        // Slip logged -> 1.0, isCompleted = false
        vm.openLogDialog(item)
        vm.updateLogBoolean(false)
        vm.updateLogNote("Ate chips")
        vm.saveLog()
        item = vm.uiState.value.habits.single()
        assertTrue(item.hasTodayLog)
        assertFalse(item.isCompletedToday)
        assertEquals(1.0, item.todayValue)
        assertEquals("Ate chips", item.todayNote)
        assertEquals(1, repository.getCompletionHistory("h-avoid").size)
        vm.clear()
    }

    @Test
    fun numericCountAndDurationRejectInvalidValuesAndCheckTargets(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-num", title = "Water", type = HabitType.NUMERIC, targetValue = 3.0, unit = "L", createdAt = 1L, updatedAt = 1L),
        )
        val vm = createViewModel()

        vm.openLogDialog(vm.uiState.value.habits.single())
        vm.updateLogValue("-1")
        vm.saveLog()
        assertNotNull(vm.logDialogState.value.valueError)
        assertTrue(vm.logDialogState.value.isVisible)

        vm.updateLogValue("abc")
        vm.saveLog()
        assertNotNull(vm.logDialogState.value.valueError)

        vm.updateLogValue("2.5")
        vm.saveLog()
        var item = vm.uiState.value.habits.single()
        assertTrue(item.hasTodayLog)
        assertFalse(item.isCompletedToday)
        assertEquals(2.5, item.todayValue)

        vm.openLogDialog(item)
        vm.updateLogValue("3")
        vm.saveLog()
        item = vm.uiState.value.habits.single()
        assertTrue(item.isCompletedToday)
        assertEquals(3.0, item.todayValue)
        vm.clear()
    }

    @Test
    fun historyLoadsOnDemandAndHandlesEmptyState(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-hist", title = "Study", type = HabitType.DURATION, targetValue = 60.0, unit = "min", createdAt = 1L, updatedAt = 1L),
        )
        val vm = createViewModel()
        val item = vm.uiState.value.habits.single()

        // Empty history
        vm.openHistoryDialog(item)
        assertTrue(vm.historyDialogState.value.isVisible)
        assertFalse(vm.historyDialogState.value.isLoading)
        assertTrue(vm.historyDialogState.value.entries.isEmpty())
        vm.dismissHistoryDialog()

        // Seed history across dates
        repository.saveDailyCompletion("c1", "h-hist", "2026-12-21", 45.0, 100L)
        repository.saveDailyCompletion("c2", "h-hist", "2026-12-22", 60.0, 200L, note = "Solid")

        vm.openHistoryDialog(item)
        val entries = vm.historyDialogState.value.entries
        assertEquals(listOf("2026-12-22", "2026-12-21"), entries.map { it.date })
        assertTrue(entries[0].isCompleted)
        assertFalse(entries[1].isCompleted)
        assertEquals("Solid", entries[0].note)
        vm.dismissHistoryDialog()
        assertFalse(vm.historyDialogState.value.isVisible)
        vm.clear()
    }

    @Test
    fun numericAvoidanceCoversBelowEqualAboveAndZeroTolerance(): Unit = runBlocking {
        repository.createHabit(
            Habit(
                id = "h-limit",
                title = "Caffeine",
                type = HabitType.NUMERIC,
                isAvoidance = true,
                targetValue = 2.0,
                unit = "cups",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        repository.createHabit(
            Habit(
                id = "h-zero",
                title = "Sugar",
                type = HabitType.NUMERIC,
                isAvoidance = true,
                targetValue = 0.0,
                unit = "g",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        val vm = createViewModel()

        // value < target -> success
        vm.openLogDialog(vm.uiState.value.habits.first { it.id == "h-limit" })
        vm.updateLogValue("1.5")
        vm.saveLog()
        var limit = vm.uiState.value.habits.first { it.id == "h-limit" }
        assertEquals(1.5, limit.todayValue)
        assertTrue(limit.isCompletedToday)

        // value == target -> success
        vm.openLogDialog(limit)
        vm.updateLogValue("2")
        vm.saveLog()
        limit = vm.uiState.value.habits.first { it.id == "h-limit" }
        assertEquals(2.0, limit.todayValue)
        assertTrue(limit.isCompletedToday)

        // value > target -> slip
        vm.openLogDialog(limit)
        vm.updateLogValue("2.5")
        vm.saveLog()
        limit = vm.uiState.value.habits.first { it.id == "h-limit" }
        assertEquals(2.5, limit.todayValue)
        assertFalse(limit.isCompletedToday)

        // target == 0, value == 0 -> success
        vm.openLogDialog(vm.uiState.value.habits.first { it.id == "h-zero" })
        vm.updateLogValue("0")
        vm.saveLog()
        var zero = vm.uiState.value.habits.first { it.id == "h-zero" }
        assertEquals(0.0, zero.todayValue)
        assertTrue(zero.isCompletedToday)

        // target == 0, value > 0 -> slip
        vm.openLogDialog(zero)
        vm.updateLogValue("0.5")
        vm.saveLog()
        zero = vm.uiState.value.habits.first { it.id == "h-zero" }
        assertEquals(0.5, zero.todayValue)
        assertFalse(zero.isCompletedToday)
        vm.clear()
    }

    @Test
    fun countAcceptsWholeNumbersAndRejectsFractionsWithoutSaving(): Unit = runBlocking {
        repository.createHabit(
            Habit(
                id = "h-count",
                title = "Solve problems",
                type = HabitType.COUNT,
                targetValue = 2.0,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        val vm = createViewModel()
        val initial = vm.uiState.value.habits.single()

        vm.openLogDialog(initial)
        listOf("2.5", "1.25", "NaN", "Infinity", "-1", "abc").forEach { invalid ->
            vm.updateLogValue(invalid)
            vm.saveLog()
            assertNotNull(vm.logDialogState.value.valueError, "Expected rejection for: $invalid")
            assertTrue(vm.logDialogState.value.isVisible)
        }
        assertTrue(repository.getCompletionHistory("h-count").isEmpty())

        // Zero is a valid whole number
        vm.updateLogValue("0")
        vm.saveLog()
        var updated = vm.uiState.value.habits.single()
        assertEquals(0.0, updated.todayValue)
        assertFalse(updated.isCompletedToday)

        // Whole number meeting target succeeds
        vm.openLogDialog(updated)
        vm.updateLogValue("3")
        vm.saveLog()
        updated = vm.uiState.value.habits.single()
        assertEquals(3.0, updated.todayValue)
        assertTrue(updated.isCompletedToday)
        assertEquals(1, repository.getCompletionHistory("h-count").size)
        vm.clear()
    }

    @Test
    fun durationAndNumericAcceptFractionalValues(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-dur", title = "Walk", type = HabitType.DURATION, targetValue = 1.5, unit = "hrs", createdAt = 1L, updatedAt = 1L),
        )
        repository.createHabit(
            Habit(id = "h-num", title = "Water", type = HabitType.NUMERIC, targetValue = 2.5, unit = "L", createdAt = 1L, updatedAt = 1L),
        )
        val vm = createViewModel()

        vm.openLogDialog(vm.uiState.value.habits.first { it.id == "h-dur" })
        vm.updateLogValue("1.5")
        vm.saveLog()
        val dur = vm.uiState.value.habits.first { it.id == "h-dur" }
        assertEquals(1.5, dur.todayValue)
        assertTrue(dur.isCompletedToday)

        vm.openLogDialog(vm.uiState.value.habits.first { it.id == "h-num" })
        vm.updateLogValue("2.25")
        vm.saveLog()
        val num = vm.uiState.value.habits.first { it.id == "h-num" }
        assertEquals(2.25, num.todayValue)
        assertFalse(num.isCompletedToday)
        vm.clear()
    }

    @Test
    fun whitespaceOnlyNoteClearsStoredNoteWithoutDuplicateRows(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-note", title = "Journal", type = HabitType.BOOLEAN, createdAt = 1L, updatedAt = 1L),
        )
        val vm = createViewModel()

        vm.openLogDialog(vm.uiState.value.habits.single())
        vm.updateLogBoolean(true)
        vm.updateLogNote("Great focus today")
        vm.saveLog()
        assertEquals("Great focus today", vm.uiState.value.habits.single().todayNote)

        vm.openLogDialog(vm.uiState.value.habits.single())
        vm.updateLogNote("   ")
        vm.saveLog()

        val after = vm.uiState.value.habits.single()
        assertNull(after.todayNote)
        assertEquals(1, repository.getCompletionHistory("h-note").size)
        vm.clear()
    }

    @Test
    fun duplicateSaveLogIgnoredWhileFirstSaveIsSuspended(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-dup", title = "Read", type = HabitType.BOOLEAN, createdAt = 1L, updatedAt = 1L),
        )

        val saveStarted = CompletableDeferred<Unit>()
        val releaseSave = CompletableDeferred<Unit>()
        var saveCalls = 0

        val controlledRepo = object : HabitRepository by repository {
            override suspend fun saveDailyCompletion(
                id: String,
                habitId: String,
                date: String,
                value: Double,
                timestamp: Long,
                note: String?,
            ): HabitCompletion {
                saveCalls++
                saveStarted.complete(Unit)
                releaseSave.await()
                return repository.saveDailyCompletion(id, habitId, date, value, timestamp, note)
            }
        }

        val vm = HabitViewModel(
            habitRepository = controlledRepo,
            todayDateProvider = { "2026-12-23" },
            coroutineScope = scope,
            nowMillisProvider = { 5_000L },
            idProvider = { "log-${++idCounter}" },
        )

        vm.openLogDialog(vm.uiState.value.habits.single())
        vm.updateLogBoolean(true)
        vm.saveLog()
        assertTrue(saveStarted.isCompleted)
        assertTrue(vm.logDialogState.value.isSaving)

        // Second click while first save is suspended must be ignored.
        vm.saveLog()
        assertEquals(1, saveCalls)

        releaseSave.complete(Unit)
        assertFalse(vm.logDialogState.value.isVisible)
        assertEquals(1, saveCalls)
        vm.clear()
    }

    @Test
    fun dismissingHistoryMidQueryPreventsStaleResultRestore(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-stale-hist", title = "Study", type = HabitType.BOOLEAN, createdAt = 1L, updatedAt = 1L),
        )
        val queryStarted = CompletableDeferred<Unit>()
        val releaseQuery = CompletableDeferred<Unit>()
        val fakeEntry = HabitCompletion("c-stale", "h-stale-hist", "2026-12-20", 1.0, true, "Old", 1L, 1L)

        val controlledRepo = object : HabitRepository by repository {
            override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> {
                queryStarted.complete(Unit)
                releaseQuery.await()
                return listOf(fakeEntry)
            }
        }

        val vm = HabitViewModel(
            habitRepository = controlledRepo,
            todayDateProvider = { "2026-12-23" },
            coroutineScope = scope,
        )

        vm.openHistoryDialog(vm.uiState.value.habits.single())
        assertTrue(queryStarted.isCompleted)
        assertTrue(vm.historyDialogState.value.isLoading)

        vm.dismissHistoryDialog()
        assertFalse(vm.historyDialogState.value.isVisible)

        releaseQuery.complete(Unit)
        assertFalse(vm.historyDialogState.value.isVisible)
        assertTrue(vm.historyDialogState.value.entries.isEmpty())
        vm.clear()
    }

    @Test
    fun dismissingAndReopeningLogDialogResetsStaleErrors(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-err", title = "Run", type = HabitType.NUMERIC, targetValue = 5.0, createdAt = 1L, updatedAt = 1L),
        )
        val vm = createViewModel()
        val item = vm.uiState.value.habits.single()

        vm.openLogDialog(item)
        vm.updateLogValue("-2")
        vm.saveLog()
        assertNotNull(vm.logDialogState.value.valueError)

        vm.dismissLogDialog()
        assertFalse(vm.logDialogState.value.isVisible)

        vm.openLogDialog(item)
        assertNull(vm.logDialogState.value.valueError)
        assertNull(vm.logDialogState.value.submitError)
        assertFalse(vm.logDialogState.value.isSaving)
        vm.clear()
    }

    @Test
    fun clearInvalidatesOutstandingHistoryWork(): Unit = runBlocking {
        repository.createHabit(
            Habit(id = "h-clear-hist", title = "Focus", type = HabitType.BOOLEAN, createdAt = 1L, updatedAt = 1L),
        )
        val queryStarted = CompletableDeferred<Unit>()
        val releaseQuery = CompletableDeferred<Unit>()
        val fakeEntry = HabitCompletion("c-late", "h-clear-hist", "2026-12-21", 1.0, true, null, 1L, 1L)

        val controlledRepo = object : HabitRepository by repository {
            override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> {
                queryStarted.complete(Unit)
                releaseQuery.await()
                return listOf(fakeEntry)
            }
        }

        val vm = HabitViewModel(
            habitRepository = controlledRepo,
            todayDateProvider = { "2026-12-23" },
            coroutineScope = scope,
        )

        vm.openHistoryDialog(vm.uiState.value.habits.single())
        assertTrue(queryStarted.isCompleted)

        vm.clear()
        releaseQuery.complete(Unit)

        assertTrue(vm.historyDialogState.value.entries.isEmpty())
    }
}

package com.myorbit.app.ui.habits

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.repository.SqlDelightHabitRepository
import com.myorbit.app.db.MyOrbitDatabase
import com.myorbit.app.ui.habits.model.HabitMessageType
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

class HabitFormTest {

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

    private fun createViewModel(now: Long = 10_000L): HabitViewModel = HabitViewModel(
        habitRepository = repository,
        todayDateProvider = { "2026-12-23" },
        coroutineScope = scope,
        nowMillisProvider = { now },
        idProvider = { "id-${++idCounter}" },
    )

    @Test
    fun createPositiveQuantitativeHabitWithCustomSchedule(): Unit = runBlocking {
        val vm = createViewModel(now = 5_000L)
        vm.openCreateForm()
        vm.updateFormTitle("Drink water")
        vm.updateFormCategory("Health")
        vm.updateFormType(HabitType.NUMERIC)
        vm.updateFormTargetValue("3")
        vm.updateFormUnit("litres")
        vm.updateFormFrequency(HabitFrequency.CUSTOM_DAYS)
        vm.toggleFormDayOfWeek(1)
        vm.toggleFormDayOfWeek(3)
        vm.toggleFormDayOfWeek(5)
        vm.updateFormReminderTime("08:30")
        vm.saveForm()

        assertFalse(vm.formState.value.isVisible)
        assertEquals(HabitMessageType.SUCCESS, vm.uiState.value.message?.type)

        val savedHabit = repository.getHabitById("id-1")
        assertNotNull(savedHabit)
        assertEquals("Drink water", savedHabit.title)
        assertEquals("Health", savedHabit.category)
        assertEquals(HabitType.NUMERIC, savedHabit.type)
        assertFalse(savedHabit.isAvoidance)
        assertEquals(3.0, savedHabit.targetValue)
        assertEquals("litres", savedHabit.unit)

        val savedSchedule = repository.getSchedulesForHabit("id-1").single()
        assertEquals(HabitFrequency.CUSTOM_DAYS, savedSchedule.frequency)
        assertEquals(listOf(1, 3, 5), savedSchedule.daysOfWeek)
        assertEquals("08:30", savedSchedule.reminderTime)
        assertEquals("2026-12-23", savedSchedule.startDate)
        vm.clear()
    }

    @Test
    fun createAvoidanceBooleanHabit(): Unit = runBlocking {
        val vm = createViewModel()
        vm.openCreateForm()
        vm.updateFormTitle("Avoid junk food")
        vm.updateFormIsAvoidance(true)
        vm.updateFormType(HabitType.BOOLEAN)
        vm.saveForm()

        val saved = repository.getHabitById("id-1")
        assertNotNull(saved)
        assertTrue(saved.isAvoidance)
        assertEquals(HabitType.BOOLEAN, saved.type)
        assertEquals(0.0, saved.targetValue)
        vm.clear()
    }

    @Test
    fun validatesRequiredNameAndTypeSpecificTargets(): Unit = runBlocking {
        val vm = createViewModel()
        vm.openCreateForm()
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.title)
        assertTrue(repository.getHabitById("id-1") == null)

        vm.updateFormTitle("Exercise")
        vm.updateFormType(HabitType.DURATION)
        vm.updateFormTargetValue("0")
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.targetValue)

        vm.updateFormTargetValue("-10")
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.targetValue)

        vm.updateFormTargetValue("30")
        vm.updateFormUnit("minutes")
        vm.saveForm()
        assertFalse(vm.formState.value.isVisible)
        assertEquals(30.0, repository.getHabitById("id-1")?.targetValue)
        vm.clear()
    }

    @Test
    fun validatesScheduleCustomDaysTimesPerWeekReminderAndDates(): Unit = runBlocking {
        val vm = createViewModel()
        vm.openCreateForm()
        vm.updateFormTitle("Study")

        vm.updateFormFrequency(HabitFrequency.CUSTOM_DAYS)
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.daysOfWeek)

        vm.updateFormFrequency(HabitFrequency.TIMES_PER_WEEK)
        vm.updateFormTimesPerWeek("9")
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.timesPerWeek)

        vm.updateFormTimesPerWeek("4")
        vm.updateFormReminderTime("25:00")
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.reminderTime)

        vm.updateFormReminderTime("19:00")
        vm.updateFormStartDate("2026-12-20")
        vm.updateFormEndDate("2026-12-10")
        vm.saveForm()
        assertNotNull(vm.formState.value.fieldErrors.endDate)

        vm.updateFormEndDate("2026-12-31")
        vm.saveForm()
        assertFalse(vm.formState.value.isVisible)
        val schedule = repository.getSchedulesForHabit("id-1").single()
        assertEquals(HabitFrequency.TIMES_PER_WEEK, schedule.frequency)
        assertEquals(4, schedule.timesPerWeek)
        assertEquals("19:00", schedule.reminderTime)
        vm.clear()
    }

    @Test
    fun editHabitPreservesCreatedAtStatusAndHistoricalCompletions(): Unit = runBlocking {
        var now = 1_000L
        val vm = HabitViewModel(
            habitRepository = repository,
            todayDateProvider = { "2026-12-23" },
            coroutineScope = scope,
            nowMillisProvider = { now },
            idProvider = { "id-${++idCounter}" },
        )

        // Create and pause habit + record a historical completion
        vm.openCreateForm()
        vm.updateFormTitle("Coding")
        vm.updateFormType(HabitType.COUNT)
        vm.updateFormTargetValue("2")
        vm.saveForm()

        repository.pauseHabit("id-1", updatedAt = 1_500L)
        repository.saveDailyCompletion("c-1", "id-1", "2026-12-22", 2.0, 1_600L)

        // Edit habit at a later timestamp
        now = 9_000L
        vm.openEditForm("id-1")
        assertTrue(vm.formState.value.isEditing)
        assertEquals("Coding", vm.formState.value.title)

        vm.updateFormTitle("Solve DSA problems")
        vm.updateFormTargetValue("5")
        vm.updateFormIsAvoidance(true)
        vm.saveForm()

        val updated = repository.getHabitById("id-1")
        assertNotNull(updated)
        assertEquals("Solve DSA problems", updated.title)
        assertEquals(5.0, updated.targetValue)
        assertTrue(updated.isAvoidance)
        assertEquals(HabitStatus.PAUSED, updated.status) // preserved
        assertEquals(1_000L, updated.createdAt) // preserved
        assertEquals(9_000L, updated.updatedAt) // updated

        val schedule = repository.getSchedulesForHabit("id-1").single()
        assertEquals(1_000L, schedule.createdAt) // preserved
        assertEquals(9_000L, schedule.updatedAt)

        // Historical completion remains untouched
        val history = repository.getCompletionHistory("id-1").single()
        assertEquals(2.0, history.value)
        assertTrue(history.isCompleted)
        vm.clear()
    }

    @Test
    fun discardConfirmationProtectsUnsavedEdits(): Unit = runBlocking {
        val vm = createViewModel()
        vm.openCreateForm()
        assertFalse(vm.formState.value.hasUnsavedChanges)

        vm.requestCloseForm()
        assertFalse(vm.formState.value.isVisible)

        vm.openCreateForm()
        vm.updateFormTitle("Draft habit")
        assertTrue(vm.formState.value.hasUnsavedChanges)

        vm.requestCloseForm()
        assertTrue(vm.formState.value.showDiscardConfirmation)
        assertTrue(vm.formState.value.isVisible)

        vm.dismissDiscardConfirmation()
        assertFalse(vm.formState.value.showDiscardConfirmation)
        assertTrue(vm.formState.value.isVisible)

        vm.requestCloseForm()
        vm.confirmDiscardForm()
        assertFalse(vm.formState.value.isVisible)
        vm.clear()
    }

    @Test
    fun updateHabitWithScheduleRollsBackWhenScheduleFailsInTransaction(): Unit = runBlocking {
        val vm = createViewModel(now = 1_000L)
        vm.openCreateForm()
        vm.updateFormTitle("Original Title")
        vm.updateFormCategory("Health")
        vm.saveForm()

        val originalHabit = repository.getHabitById("id-1")!!
        val originalSchedule = repository.getSchedulesForHabit("id-1").single()

        // Install a SQLite trigger that forces habit_schedule UPDATE to abort inside the transaction.
        driver.execute(
            identifier = null,
            sql = """
                CREATE TRIGGER fail_schedule_update
                BEFORE UPDATE ON habit_schedule
                BEGIN
                    SELECT RAISE(ABORT, 'simulated schedule failure');
                END;
            """.trimIndent(),
            parameters = 0,
        )

        val editedHabit = originalHabit.copy(
            title = "Should Roll Back",
            category = "Career",
            updatedAt = 9_999L,
        )
        val editedSchedule = originalSchedule.copy(
            reminderTime = "09:15",
            updatedAt = 9_999L,
        )

        var threw = false
        try {
            repository.updateHabitWithSchedule(editedHabit, editedSchedule)
        } catch (_: Throwable) {
            threw = true
        }
        assertTrue(threw)

        // Both habit and schedule must remain completely unchanged (atomic rollback).
        val afterHabit = repository.getHabitById("id-1")!!
        assertEquals("Original Title", afterHabit.title)
        assertEquals("Health", afterHabit.category)
        assertEquals(1_000L, afterHabit.updatedAt)

        val afterSchedule = repository.getSchedulesForHabit("id-1").single()
        assertEquals(1_000L, afterSchedule.createdAt)
        assertEquals(originalSchedule.reminderTime, afterSchedule.reminderTime)
        vm.clear()
    }
}

package com.myorbit.app.ui.today

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.data.repository.SqlDelightHabitRepository
import com.myorbit.app.data.repository.SqlDelightTaskRepository
import com.myorbit.app.db.MyOrbitDatabase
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

class TodayViewModelTest {

    private lateinit var driver: SqlDriver
    private lateinit var repository: SqlDelightHabitRepository
    private lateinit var taskRepository: SqlDelightTaskRepository
    private lateinit var scope: CoroutineScope
    private var idCounter = 0

    // Known calendar anchor: 2026-12-31 is Thursday (ISO day 4)
    // 2026-12-30 = Wednesday (3), 2027-01-01 = Friday (5)
    // 2027-01-02 = Saturday (6), 2027-01-03 = Sunday (7)
    private val thursday = "2026-12-31"
    private val wednesday = "2026-12-30"
    private val friday = "2027-01-01"
    private val saturday = "2027-01-02"
    private val sunday = "2027-01-03"

    @BeforeTest
    fun setup() {
        driver = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY).createDriver()
        val db = MyOrbitDatabase(driver)
        repository = SqlDelightHabitRepository(
            database = db,
            ioDispatcher = Dispatchers.Unconfined,
        )
        taskRepository = SqlDelightTaskRepository(
            database = db,
            ioDispatcher = Dispatchers.Unconfined,
        )
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        idCounter = 0
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        driver.close()
    }

    private fun createViewModel(today: String = thursday): TodayViewModel = TodayViewModel(
        habitRepository = repository,
        taskRepository = taskRepository,
        todayDateProvider = { today },
        coroutineScope = scope,
        dispatcher = Dispatchers.Unconfined,
        nowMillisProvider = { 1000L + idCounter },
        idProvider = { "id-${++idCounter}" },
    )

    private suspend fun insertHabit(
        id: String,
        title: String = id,
        type: HabitType = HabitType.BOOLEAN,
        isAvoidance: Boolean = false,
        targetValue: Double = 1.0,
        status: HabitStatus = HabitStatus.ACTIVE,
        frequency: HabitFrequency = HabitFrequency.DAILY,
        daysOfWeek: List<Int> = emptyList(),
        timesPerWeek: Int? = null,
        startDate: String = "2026-12-01",
        endDate: String? = null,
    ) {
        val habit = Habit(
            id = id,
            title = title,
            type = type,
            isAvoidance = isAvoidance,
            targetValue = targetValue,
            status = status,
            createdAt = 1L,
            updatedAt = 1L,
        )
        val schedule = HabitSchedule(
            id = "sched-$id",
            habitId = id,
            frequency = frequency,
            daysOfWeek = daysOfWeek,
            timesPerWeek = timesPerWeek,
            startDate = startDate,
            endDate = endDate,
            createdAt = 1L,
            updatedAt = 1L,
        )
        repository.createHabit(habit, schedule)
    }

    @Test
    fun emptyDateHasNullProgressAndNoDivideByZero(): Unit = runBlocking {
        val vm = createViewModel()
        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.scheduledHabits.isEmpty())
        assertEquals(0, state.totalHabitCount)
        assertEquals(0, state.completedHabitCount)
        assertNull(state.habitProgressPercent)
        assertNull(state.overallProgressPercent)
        assertFalse(state.hasApplicableItems)
        vm.clear()
    }

    @Test
    fun dailyHabitAppearsEveryDayAndUnloggedCountsIncomplete(): Unit = runBlocking {
        insertHabit("daily-1", frequency = HabitFrequency.DAILY)
        val vm = createViewModel(today = thursday)

        assertEquals(1, vm.uiState.value.scheduledHabits.size)
        assertEquals(0, vm.uiState.value.completedHabitCount)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)

        vm.selectDate(saturday)
        assertEquals(1, vm.uiState.value.scheduledHabits.size)
        assertEquals(0, vm.uiState.value.completedHabitCount)
        vm.clear()
    }

    @Test
    fun weekdayHabitExcludesSaturdayAndSunday(): Unit = runBlocking {
        insertHabit("wk-1", frequency = HabitFrequency.WEEKDAYS)
        val vm = createViewModel(today = thursday)
        assertEquals(1, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(friday)
        assertEquals(1, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(saturday)
        assertEquals(0, vm.uiState.value.scheduledHabits.size)
        assertNull(vm.uiState.value.overallProgressPercent)

        vm.selectDate(sunday)
        assertEquals(0, vm.uiState.value.scheduledHabits.size)
        vm.clear()
    }

    @Test
    fun customDaysHabitIncludesSundayWhenConfigured(): Unit = runBlocking {
        insertHabit("custom-sun", frequency = HabitFrequency.CUSTOM_DAYS, daysOfWeek = listOf(4, 7))
        val vm = createViewModel(today = thursday)

        assertEquals(1, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(friday)
        assertEquals(0, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(sunday)
        assertEquals(1, vm.uiState.value.scheduledHabits.size)
        vm.clear()
    }

    @Test
    fun completedYesterdayDoesNotCountForTodayOrFuture(): Unit = runBlocking {
        insertHabit("h1")
        repository.saveDailyCompletion("c1", "h1", wednesday, 1.0, 100L)

        val vm = createViewModel(today = thursday)
        assertEquals(0, vm.uiState.value.completedHabitCount)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)

        // Historical date shows completion
        vm.selectDate(wednesday)
        assertEquals(1, vm.uiState.value.completedHabitCount)
        assertEquals(100.0, vm.uiState.value.overallProgressPercent)

        // Future date does not inherit completion
        vm.selectDate(friday)
        assertEquals(0, vm.uiState.value.completedHabitCount)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)
        vm.clear()
    }

    @Test
    fun archivedAndPausedHabitsAreExcluded(): Unit = runBlocking {
        insertHabit("active-1", status = HabitStatus.ACTIVE)
        insertHabit("paused-1", status = HabitStatus.PAUSED)
        insertHabit("archived-1", status = HabitStatus.ARCHIVED)

        val vm = createViewModel(today = thursday)
        val ids = vm.uiState.value.scheduledHabits.map { it.id }
        assertEquals(listOf("active-1"), ids)
        assertEquals(1, vm.uiState.value.totalHabitCount)
        vm.clear()
    }

    @Test
    fun timesPerWeekHabitExcludedFromDailyCountAndShownSeparately(): Unit = runBlocking {
        insertHabit("daily-1", frequency = HabitFrequency.DAILY)
        insertHabit("weekly-1", frequency = HabitFrequency.TIMES_PER_WEEK, timesPerWeek = 3)

        val vm = createViewModel(today = thursday)
        assertEquals(listOf("daily-1"), vm.uiState.value.scheduledHabits.map { it.id })
        assertEquals(listOf("weekly-1"), vm.uiState.value.weeklyHabits.map { it.id })
        assertEquals(1, vm.uiState.value.totalHabitCount)
        vm.clear()
    }

    @Test
    fun quickBooleanTogglePersistsToDatabaseAndUpdatesProgress(): Unit = runBlocking {
        insertHabit("h1")
        insertHabit("h2")
        val vm = createViewModel(today = thursday)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)

        val item = vm.uiState.value.scheduledHabits.first { it.id == "h1" }
        vm.onHabitQuickAction(item)

        assertEquals(1, vm.uiState.value.completedHabitCount)
        assertEquals(50.0, vm.uiState.value.overallProgressPercent)
        val saved = repository.getCompletionsInRange("h1", thursday, thursday)
        assertEquals(1, saved.size)
        assertTrue(saved.first().isCompleted)

        // Toggle back to incomplete
        val updatedItem = vm.uiState.value.scheduledHabits.first { it.id == "h1" }
        vm.onHabitQuickAction(updatedItem)
        assertEquals(0, vm.uiState.value.completedHabitCount)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)
        vm.clear()
    }

    @Test
    fun scheduleDateBoundsAreRespected(): Unit = runBlocking {
        insertHabit("bounded", startDate = thursday, endDate = friday)
        val vm = createViewModel(today = thursday)

        assertEquals(1, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(wednesday)
        assertEquals(0, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(friday)
        assertEquals(1, vm.uiState.value.scheduledHabits.size)

        vm.selectDate(saturday)
        assertEquals(0, vm.uiState.value.scheduledHabits.size)
        vm.clear()
    }

    @Test
    fun goToTodayReturnsToActualToday(): Unit = runBlocking {
        val vm = createViewModel(today = thursday)
        assertTrue(vm.uiState.value.isViewingToday)

        vm.stepDate(-2L)
        assertFalse(vm.uiState.value.isViewingToday)
        assertEquals("2026-12-29", vm.uiState.value.selectedDate)

        vm.goToToday()
        assertTrue(vm.uiState.value.isViewingToday)
        assertEquals(thursday, vm.uiState.value.selectedDate)
        vm.clear()
    }

    @Test
    fun logDialogSavesCompletionForSelectedHistoricalDate(): Unit = runBlocking {
        insertHabit("water", type = HabitType.NUMERIC, targetValue = 3.0)
        val vm = createViewModel(today = thursday)

        vm.selectDate(wednesday)
        val item = vm.uiState.value.scheduledHabits.first()
        vm.openLogDialog(item)
        assertEquals(wednesday, vm.uiState.value.logDialogState.date)

        vm.updateLogValue("3")
        vm.updateLogNote("Hydrated")
        vm.saveLog()

        assertFalse(vm.uiState.value.logDialogState.isVisible)
        assertEquals(1, vm.uiState.value.completedHabitCount)
        assertEquals(100.0, vm.uiState.value.overallProgressPercent)

        val wedLog = repository.getCompletionsInRange("water", wednesday, wednesday).firstOrNull()
        assertNotNull(wedLog)
        assertTrue(wedLog.isCompleted)
        assertEquals("Hydrated", wedLog.note)

        val thuLog = repository.getCompletionsInRange("water", thursday, thursday)
        assertTrue(thuLog.isEmpty())
        vm.clear()
    }

    @Test
    fun taskCrudCreateEditCompleteUndoAndDelete(): Unit = runBlocking {
        val vm = createViewModel(today = thursday)

        // Create
        vm.openAddTaskDialog()
        vm.updateTaskTitle("Submit report")
        vm.updateTaskDescription("Q4 summary")
        vm.updateTaskDueTime("14:30")
        vm.updateTaskPriority(TaskPriority.HIGH)
        vm.updateTaskCategory("Work")
        vm.saveTaskForm()

        assertFalse(vm.uiState.value.taskFormState.isVisible)
        assertEquals(1, vm.uiState.value.scheduledTasks.size)
        val created = vm.uiState.value.scheduledTasks.first()
        assertEquals("Submit report", created.title)
        assertEquals("14:30", created.dueTime)
        assertEquals(TaskPriority.HIGH, created.priority)
        assertEquals(0, vm.uiState.value.completedTaskCount)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)

        // Complete
        vm.toggleTaskCompletion(created)
        assertEquals(1, vm.uiState.value.completedTaskCount)
        assertEquals(100.0, vm.uiState.value.overallProgressPercent)

        // Undo completion
        val completedItem = vm.uiState.value.scheduledTasks.first()
        assertTrue(completedItem.isCompletedOnDate)
        vm.toggleTaskCompletion(completedItem)
        assertEquals(0, vm.uiState.value.completedTaskCount)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)

        // Edit
        vm.openEditTaskDialog(vm.uiState.value.scheduledTasks.first())
        vm.updateTaskTitle("Submit final report")
        vm.saveTaskForm()
        assertEquals("Submit final report", vm.uiState.value.scheduledTasks.first().title)

        // Delete
        vm.deleteTask(created.id)
        assertTrue(vm.uiState.value.scheduledTasks.isEmpty())
        assertNull(vm.uiState.value.overallProgressPercent)
        vm.clear()
    }

    @Test
    fun taskFormValidationRejectsBlankTitleAndBadTime(): Unit = runBlocking {
        val vm = createViewModel(today = thursday)
        vm.openAddTaskDialog()
        vm.updateTaskTitle("   ")
        vm.updateTaskDueTime("25:99")
        vm.saveTaskForm()

        assertTrue(vm.uiState.value.taskFormState.isVisible)
        assertNotNull(vm.uiState.value.taskFormState.titleError)
        assertNotNull(vm.uiState.value.taskFormState.timeError)
        assertTrue(vm.uiState.value.scheduledTasks.isEmpty())
        vm.clear()
    }

    @Test
    fun oneTimeTaskAppearsOnlyOnScheduledDate(): Unit = runBlocking {
        taskRepository.createTask(
            TaskItem(
                id = "t1",
                title = "Dentist",
                scheduledDate = thursday,
                recurrence = TaskRecurrence.NONE,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        val vm = createViewModel(today = thursday)
        assertEquals(1, vm.uiState.value.scheduledTasks.size)

        vm.selectDate(friday)
        assertTrue(vm.uiState.value.scheduledTasks.isEmpty())

        vm.selectDate(wednesday)
        assertTrue(vm.uiState.value.scheduledTasks.isEmpty())
        vm.clear()
    }

    @Test
    fun recurringTaskRulesAndPerDateCompletionIsolation(): Unit = runBlocking {
        taskRepository.createTask(
            TaskItem(
                id = "daily-t",
                title = "Check email",
                scheduledDate = thursday,
                recurrence = TaskRecurrence.DAILY,
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        taskRepository.createTask(
            TaskItem(
                id = "weekday-t",
                title = "Standup",
                scheduledDate = thursday,
                recurrence = TaskRecurrence.WEEKDAYS,
                createdAt = 2L,
                updatedAt = 2L,
            ),
        )
        taskRepository.createTask(
            TaskItem(
                id = "weekly-t",
                title = "Weekly review",
                scheduledDate = thursday,
                recurrence = TaskRecurrence.WEEKLY,
                createdAt = 3L,
                updatedAt = 3L,
            ),
        )

        val vm = createViewModel(today = thursday)
        // Thursday: all 3 apply
        assertEquals(3, vm.uiState.value.scheduledTasks.size)

        // Complete daily task on Thursday
        val dailyThu = vm.uiState.value.scheduledTasks.first { it.id == "daily-t" }
        vm.toggleTaskCompletion(dailyThu)
        assertEquals(1, vm.uiState.value.completedTaskCount)

        // Friday: daily + weekday apply (weekly is Thursday only); daily is NOT completed on Friday
        vm.selectDate(friday)
        assertEquals(listOf("daily-t", "weekday-t"), vm.uiState.value.scheduledTasks.map { it.id })
        assertEquals(0, vm.uiState.value.completedTaskCount)

        // Saturday: only daily applies
        vm.selectDate(saturday)
        assertEquals(listOf("daily-t"), vm.uiState.value.scheduledTasks.map { it.id })

        // Back to Thursday: daily completion is preserved
        vm.selectDate(thursday)
        assertEquals(1, vm.uiState.value.completedTaskCount)
        assertTrue(vm.uiState.value.scheduledTasks.first { it.id == "daily-t" }.isCompletedOnDate)
        vm.clear()
    }

    @Test
    fun combinedOverallProgressUsesHabitsPlusTasks(): Unit = runBlocking {
        // 2 habits + 2 tasks = 4 applicable items
        insertHabit("h1")
        insertHabit("h2")
        taskRepository.createTask(
            TaskItem(id = "t1", title = "Task 1", scheduledDate = thursday, createdAt = 1L, updatedAt = 1L),
        )
        taskRepository.createTask(
            TaskItem(id = "t2", title = "Task 2", scheduledDate = thursday, createdAt = 2L, updatedAt = 2L),
        )

        val vm = createViewModel(today = thursday)
        assertEquals(0.0, vm.uiState.value.overallProgressPercent)

        // Complete 1 habit -> 1/4 = 25%
        vm.onHabitQuickAction(vm.uiState.value.scheduledHabits.first { it.id == "h1" })
        assertEquals(1, vm.uiState.value.completedHabitCount)
        assertEquals(0, vm.uiState.value.completedTaskCount)
        assertEquals(50.0, vm.uiState.value.habitProgressPercent)
        assertEquals(0.0, vm.uiState.value.taskProgressPercent)
        assertEquals(25.0, vm.uiState.value.overallProgressPercent)

        // Complete 2 tasks -> 3/4 = 75%
        vm.toggleTaskCompletion(vm.uiState.value.scheduledTasks.first { it.id == "t1" })
        vm.toggleTaskCompletion(vm.uiState.value.scheduledTasks.first { it.id == "t2" })
        assertEquals(2, vm.uiState.value.completedTaskCount)
        assertEquals(100.0, vm.uiState.value.taskProgressPercent)
        assertEquals(75.0, vm.uiState.value.overallProgressPercent)
        vm.clear()
    }
}

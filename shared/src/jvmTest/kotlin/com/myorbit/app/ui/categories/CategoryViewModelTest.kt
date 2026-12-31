package com.myorbit.app.ui.categories

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.DefaultCategories
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.repository.SqlDelightCategoryRepository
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

class CategoryViewModelTest {

    private lateinit var driver: SqlDriver
    private lateinit var categoryRepo: SqlDelightCategoryRepository
    private lateinit var habitRepo: SqlDelightHabitRepository
    private lateinit var taskRepo: SqlDelightTaskRepository
    private lateinit var scope: CoroutineScope
    private var idCounter = 0

    @BeforeTest
    fun setup() {
        driver = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY).createDriver()
        val db = MyOrbitDatabase(driver)
        categoryRepo = SqlDelightCategoryRepository(db, ioDispatcher = Dispatchers.Unconfined)
        habitRepo = SqlDelightHabitRepository(db, ioDispatcher = Dispatchers.Unconfined)
        taskRepo = SqlDelightTaskRepository(db, ioDispatcher = Dispatchers.Unconfined)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        idCounter = 0
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        driver.close()
    }

    private fun createViewModel(): CategoryViewModel = CategoryViewModel(
        categoryRepository = categoryRepo,
        habitRepository = habitRepo,
        taskRepository = taskRepo,
        coroutineScope = scope,
        dispatcher = Dispatchers.Unconfined,
        nowMillisProvider = { 1000L + idCounter },
        idProvider = { "cat-${++idCounter}" },
    )

    @Test
    fun seedsDefaultCategoriesIdempotentlyWithStableIds(): Unit = runBlocking {
        val vm1 = createViewModel()
        assertFalse(vm1.uiState.value.isLoading)
        assertTrue(vm1.uiState.value.customCategories.isEmpty())
        assertEquals(DefaultCategories.entries.size, vm1.uiState.value.defaultCategories.size)
        assertEquals(
            DefaultCategories.entries.map { it.id }.toSet(),
            vm1.uiState.value.defaultCategories.map { it.id }.toSet(),
        )
        vm1.clear()

        // Re-opening does not duplicate defaults
        val vm2 = createViewModel()
        assertEquals(DefaultCategories.entries.size, vm2.uiState.value.defaultCategories.size)
        vm2.clear()
    }

    @Test
    fun customCategoryCreateEditAndDelete(): Unit = runBlocking {
        val vm = createViewModel()

        vm.openNewCategoryDialog()
        vm.updateFormName("Coding")
        vm.updateFormIcon("graduation")
        vm.updateFormColor("#448AFF")
        vm.saveForm()

        assertFalse(vm.uiState.value.formState.isVisible)
        assertEquals(1, vm.uiState.value.customCategories.size)
        val created = vm.uiState.value.customCategories.first()
        assertEquals("Coding", created.name)
        assertFalse(created.category.isDefault)

        // Edit
        vm.openEditCategoryDialog(created.category)
        vm.updateFormName("Programming")
        vm.saveForm()
        assertEquals("Programming", vm.uiState.value.customCategories.first().name)

        // Detail selection & delete clears selection
        vm.selectCategory(created.id)
        assertNotNull(vm.uiState.value.selectedCategory)
        vm.deleteCategory(vm.uiState.value.customCategories.first().category)
        assertTrue(vm.uiState.value.customCategories.isEmpty())
        assertNull(vm.uiState.value.selectedCategory)
        vm.clear()
    }

    @Test
    fun duplicateNameValidationBlocksDefaultAndCustomDuplicates(): Unit = runBlocking {
        val vm = createViewModel()

        // Conflicts with built-in "Work" (case-insensitive)
        vm.openNewCategoryDialog()
        vm.updateFormName("work")
        vm.saveForm()
        assertTrue(vm.uiState.value.formState.isVisible)
        assertNotNull(vm.uiState.value.formState.nameError)
        assertTrue(vm.uiState.value.customCategories.isEmpty())

        // Create valid custom category
        vm.updateFormName("Reading")
        vm.saveForm()
        assertEquals(1, vm.uiState.value.customCategories.size)

        // Conflicts with custom "Reading"
        vm.openNewCategoryDialog()
        vm.updateFormName("READING")
        vm.saveForm()
        assertTrue(vm.uiState.value.formState.isVisible)
        assertNotNull(vm.uiState.value.formState.nameError)
        assertEquals(1, vm.uiState.value.customCategories.size)
        vm.clear()
    }

    @Test
    fun defaultCategoriesCannotBeDeleted(): Unit = runBlocking {
        val vm = createViewModel()
        val work = vm.uiState.value.defaultCategories.first { it.id == "default-work" }.category
        vm.deleteCategory(work)
        assertEquals(DefaultCategories.entries.size, vm.uiState.value.defaultCategories.size)
        vm.clear()
    }

    @Test
    fun entryCountsComeFromActualDatabaseHabitsAndTasks(): Unit = runBlocking {
        habitRepo.createHabit(
            habit = Habit(id = "h1", title = "Run", category = "Health", createdAt = 1L, updatedAt = 1L),
            schedule = HabitSchedule(
                id = "s1",
                habitId = "h1",
                frequency = HabitFrequency.DAILY,
                startDate = "2026-12-01",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        taskRepo.createTask(
            TaskItem(id = "t1", title = "Buy groceries", category = "Health", scheduledDate = "2026-12-31", createdAt = 1L, updatedAt = 1L),
        )
        taskRepo.createTask(
            TaskItem(id = "t2", title = "Review MyOrbit", category = "General", scheduledDate = "2026-12-31", createdAt = 2L, updatedAt = 2L),
        )

        val vm = createViewModel()
        val health = vm.uiState.value.defaultCategories.first { it.id == "default-health" }
        assertEquals(1, health.habits.size)
        assertEquals(1, health.tasks.size)
        assertEquals(2, health.entryCount)

        val other = vm.uiState.value.defaultCategories.first { it.id == "default-other" }
        assertEquals(1, other.tasks.size)
        assertEquals(1, other.entryCount)
        vm.clear()
    }

    @Test
    fun deletingCustomCategorySafelyReassignsAssociatedHabitsAndTasks(): Unit = runBlocking {
        val vm = createViewModel()
        vm.openNewCategoryDialog()
        vm.updateFormName("Deep Work")
        vm.saveForm()
        val deepWork = vm.uiState.value.customCategories.first()

        habitRepo.createHabit(
            habit = Habit(
                id = "h-dw",
                title = "Focus block",
                category = "Deep Work",
                categoryId = deepWork.id,
                createdAt = 1L,
                updatedAt = 1L,
            ),
            schedule = HabitSchedule(
                id = "s-dw",
                habitId = "h-dw",
                frequency = HabitFrequency.DAILY,
                startDate = "2026-12-01",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        taskRepo.createTask(
            TaskItem(
                id = "t-dw",
                title = "Write spec",
                category = "Deep Work",
                categoryId = deepWork.id,
                scheduledDate = "2026-12-31",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )

        // Matched by stable categoryId
        val beforeDelete = vm.uiState.value.customCategories.first { it.id == deepWork.id }
        assertEquals(2, beforeDelete.entryCount)

        // Deleting custom category preserves both records under default-other
        vm.deleteCategory(deepWork.category)
        assertTrue(vm.uiState.value.customCategories.isEmpty())

        val reassignedHabit = habitRepo.getHabitById("h-dw")
        assertNotNull(reassignedHabit)
        assertEquals("default-other", reassignedHabit.categoryId)
        assertEquals("Other", reassignedHabit.category)

        val reassignedTask = taskRepo.getTaskById("t-dw")
        assertNotNull(reassignedTask)
        assertEquals("default-other", reassignedTask.categoryId)
        assertEquals("Other", reassignedTask.category)

        val otherAfter = vm.uiState.value.defaultCategories.first { it.id == "default-other" }
        assertEquals(2, otherAfter.entryCount)
        vm.clear()
    }
}

package com.myorbit.app.data.backup

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.OrbitAccentOption
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.repository.SqlDelightHabitRepository
import com.myorbit.app.data.repository.SqlDelightSettingsRepository
import com.myorbit.app.data.repository.SqlDelightTaskRepository
import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackupManagerTest {

    private lateinit var driver: SqlDriver
    private lateinit var db: MyOrbitDatabase
    private lateinit var manager: BackupManager
    private lateinit var habitRepo: SqlDelightHabitRepository
    private lateinit var taskRepo: SqlDelightTaskRepository
    private lateinit var settingsRepo: SqlDelightSettingsRepository

    @BeforeTest
    fun setup() {
        driver = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY).createDriver()
        db = MyOrbitDatabase(driver)
        manager = BackupManager(db, ioDispatcher = Dispatchers.Unconfined)
        habitRepo = SqlDelightHabitRepository(db, ioDispatcher = Dispatchers.Unconfined)
        taskRepo = SqlDelightTaskRepository(db, ioDispatcher = Dispatchers.Unconfined)
        settingsRepo = SqlDelightSettingsRepository(db, ioDispatcher = Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun backupAndRestoreRoundTripPreservesAllDataAndSettings(): Unit = runBlocking {
        settingsRepo.setAccent(OrbitAccentOption.TEAL, 10L)
        habitRepo.createHabit(
            habit = Habit(id = "h1", title = "Read, daily", description = "Line 1\nLine 2", priority = "HIGH", createdAt = 1L, updatedAt = 1L),
            schedule = HabitSchedule(id = "s1", habitId = "h1", frequency = HabitFrequency.DAILY, startDate = "2026-12-01", createdAt = 1L, updatedAt = 1L),
        )
        taskRepo.createTask(
            TaskItem(id = "t1", title = "Ship backup", priority = TaskPriority.HIGH, scheduledDate = "2026-12-31", createdAt = 1L, updatedAt = 1L),
        )

        val backup = manager.createBackup(exportedAtMillis = 999L)
        val validation = manager.validateBackup(backup)
        assertTrue(validation.isSuccess)
        assertEquals(1, validation.getOrThrow().habitCount)
        assertEquals(1, validation.getOrThrow().taskCount)

        // Wipe and restore into empty database
        habitRepo.deleteHabit("h1")
        taskRepo.deleteTask("t1")
        settingsRepo.setAccent(OrbitAccentOption.RED, 20L)

        val restore = manager.importBackupAtomic(backup)
        assertTrue(restore.isSuccess)
        assertEquals(OrbitAccentOption.TEAL, settingsRepo.getSettings().accent)
        assertEquals("Read, daily", habitRepo.getHabitById("h1")?.title)
        assertEquals("HIGH", habitRepo.getHabitById("h1")?.priority)
        assertEquals("Ship backup", taskRepo.getTaskById("t1")?.title)
    }

    @Test
    fun invalidBackupLeavesExistingDataUnchanged(): Unit = runBlocking {
        taskRepo.createTask(
            TaskItem(id = "keep", title = "Do not lose", scheduledDate = "2026-12-31", createdAt = 1L, updatedAt = 1L),
        )
        val result = manager.importBackupAtomic("CORRUPT GARBAGE DATA")
        assertTrue(result.isFailure)
        assertEquals("Do not lose", taskRepo.getTaskById("keep")?.title)
    }

    @Test
    fun csvExportQuotesCommasCorrectly(): Unit = runBlocking {
        habitRepo.createHabit(
            habit = Habit(id = "h1", title = "Read, write", createdAt = 1L, updatedAt = 1L),
            schedule = null,
        )
        val csv = manager.exportHabitsCsv()
        assertTrue(csv.startsWith("id,title,"))
        assertTrue(csv.contains("\"Read, write\""))
    }
}

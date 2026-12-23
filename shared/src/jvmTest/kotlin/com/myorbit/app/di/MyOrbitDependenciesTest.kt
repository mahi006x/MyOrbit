package com.myorbit.app.di

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class MyOrbitDependenciesTest {

    @Test
    fun containerCreatesUsableDatabaseAndRepository(): Unit = runBlocking {
        val dependencies = MyOrbitDependencies.create(
            driverFactory = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY),
            ioDispatcher = Dispatchers.Unconfined,
        )
        try {
            assertNotNull(dependencies.database)
            assertNotNull(dependencies.habitRepository)

            val habit = Habit(
                id = "dep-habit-1",
                title = "Read",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            )
            dependencies.habitRepository.createHabit(habit)

            val fetched = dependencies.habitRepository.getHabitById(habit.id)
            assertNotNull(fetched)
            assertEquals("Read", fetched.title)
        } finally {
            dependencies.close()
        }
    }

    @Test
    fun containerReusesSingleDatabaseAndRepositoryInstance() {
        val dependencies = MyOrbitDependencies.create(
            driverFactory = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY),
            ioDispatcher = Dispatchers.Unconfined,
        )
        try {
            assertSame(dependencies.database, dependencies.database)
            assertSame(dependencies.habitRepository, dependencies.habitRepository)
        } finally {
            dependencies.close()
        }
    }

    @Test
    fun desktopDefaultDatabasePathUsesMyOrbitFilename() {
        val file = DatabaseDriverFactory.defaultDesktopDatabaseFile()
        assertEquals("myorbit.db", file.name)
        assertNotNull(file.parentFile)
    }

    @Test
    fun initializationFailureReportsClearError() {
        // Using a path that points to an existing directory causes SQLite JDBC to fail opening a file DB.
        val tempDir = java.nio.file.Files.createTempDirectory("myorbit-invalid-db").toFile()
        try {
            val error = assertFailsWith<IllegalStateException> {
                MyOrbitDependencies.create(
                    driverFactory = DatabaseDriverFactory(databasePath = tempDir.absolutePath),
                )
            }
            assertNotNull(error.message)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}

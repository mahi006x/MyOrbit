package com.myorbit.app.data.repository

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.model.OrbitAccentOption
import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsRepositoryTest {

    private lateinit var driver: SqlDriver
    private lateinit var repository: SqlDelightSettingsRepository

    @BeforeTest
    fun setup() {
        driver = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY).createDriver()
        repository = SqlDelightSettingsRepository(
            database = MyOrbitDatabase(driver),
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun defaultAccentIsPink(): Unit = runBlocking {
        assertEquals(OrbitAccentOption.PINK, repository.getSettings().accent)
    }

    @Test
    fun persistsEveryAccentOption(): Unit = runBlocking {
        OrbitAccentOption.entries.forEachIndexed { idx, option ->
            repository.setAccent(option, timestamp = 100L + idx)
            assertEquals(option, repository.getSettings().accent)
            assertEquals(option, repository.observeSettings().first().accent)
        }
    }

    @Test
    fun persistsDailySummarySetting(): Unit = runBlocking {
        val initial = repository.getSettings()
        assertEquals(false, initial.dailySummaryEnabled)
        assertEquals("08:00", initial.dailySummaryTime)

        repository.setDailySummary(enabled = true, time = "07:30", timestamp = 500L)
        val updated = repository.getSettings()
        assertEquals(true, updated.dailySummaryEnabled)
        assertEquals("07:30", updated.dailySummaryTime)
    }
}

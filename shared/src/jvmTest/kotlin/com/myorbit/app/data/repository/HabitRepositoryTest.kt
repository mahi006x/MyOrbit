package com.myorbit.app.data.repository

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.db.MyOrbitDatabaseProvider
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitRepositoryTest {

    private lateinit var driver: SqlDriver
    private lateinit var repository: SqlDelightHabitRepository

    @BeforeTest
    fun setup() {
        val factory = DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY)
        driver = factory.createDriver()
        val database = com.myorbit.app.db.MyOrbitDatabase(driver)
        repository = SqlDelightHabitRepository(
            database = database,
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @AfterTest
    fun teardown() {
        driver.close()
    }

    private fun sampleHabit(
        id: String = "habit-1",
        title: String = "Morning Run",
        type: HabitType = HabitType.BOOLEAN,
        isAvoidance: Boolean = false,
        targetValue: Double = if (isAvoidance) 0.0 else 1.0,
        status: HabitStatus = HabitStatus.ACTIVE,
        sortOrder: Int = 0,
        createdAt: Long = 1_000L,
    ) = Habit(
        id = id,
        title = title,
        description = "Daily habit",
        category = "Health",
        type = type,
        isAvoidance = isAvoidance,
        targetValue = targetValue,
        unit = if (type == HabitType.DURATION) "min" else null,
        colorKey = "teal",
        iconKey = "flame",
        status = status,
        sortOrder = sortOrder,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    @Test
    fun createAndRetrieveHabit() = runBlocking {
        val habit = sampleHabit()
        repository.createHabit(habit)

        val fetched = repository.getHabitById(habit.id)
        assertNotNull(fetched)
        assertEquals("Morning Run", fetched.title)
        assertEquals(HabitType.BOOLEAN, fetched.type)
        assertFalse(fetched.isAvoidance)
        assertEquals(HabitStatus.ACTIVE, fetched.status)
    }

    @Test
    fun updateHabit() = runBlocking {
        val habit = sampleHabit()
        repository.createHabit(habit)

        val updated = habit.copy(
            title = "Evening Run",
            type = HabitType.DURATION,
            targetValue = 30.0,
            unit = "min",
            updatedAt = 2_000L,
        )
        repository.updateHabit(updated)

        val fetched = repository.getHabitById(habit.id)
        assertNotNull(fetched)
        assertEquals("Evening Run", fetched.title)
        assertEquals(HabitType.DURATION, fetched.type)
        assertEquals(30.0, fetched.targetValue)
        assertEquals("min", fetched.unit)
        assertEquals(2_000L, fetched.updatedAt)
    }

    @Test
    fun observeAllHabitsViaFlow() = runBlocking {
        val first = sampleHabit(id = "h1", title = "Hydrate", sortOrder = 0)
        val second = sampleHabit(id = "h2", title = "Read", sortOrder = 1)

        assertTrue(repository.observeAllHabits().first().isEmpty())

        repository.createHabit(first)
        repository.createHabit(second)

        val emitted = repository.observeAllHabits().first()
        assertEquals(listOf("h1", "h2"), emitted.map { it.id })
    }

    @Test
    fun filterActiveHabitsOnly() = runBlocking {
        repository.createHabit(sampleHabit(id = "h-active", status = HabitStatus.ACTIVE))
        repository.createHabit(sampleHabit(id = "h-paused", status = HabitStatus.PAUSED))
        repository.createHabit(sampleHabit(id = "h-archived", status = HabitStatus.ARCHIVED))

        val active = repository.observeActiveHabits().first()
        assertEquals(listOf("h-active"), active.map { it.id })
    }

    @Test
    fun pauseAndResumeHabit() = runBlocking {
        val habit = sampleHabit(id = "h-toggle")
        repository.createHabit(habit)

        repository.pauseHabit(habit.id, updatedAt = 2_000L)
        assertEquals(HabitStatus.PAUSED, repository.getHabitById(habit.id)?.status)
        assertTrue(repository.observeActiveHabits().first().isEmpty())

        repository.resumeHabit(habit.id, updatedAt = 3_000L)
        val resumed = repository.getHabitById(habit.id)
        assertEquals(HabitStatus.ACTIVE, resumed?.status)
        assertNull(resumed?.archivedAt)
        assertEquals(1, repository.observeActiveHabits().first().size)
    }

    @Test
    fun archiveHabit() = runBlocking {
        val habit = sampleHabit(id = "h-arch")
        repository.createHabit(habit)

        repository.archiveHabit(habit.id, archivedAt = 5_000L)

        val archived = repository.getHabitById(habit.id)
        assertEquals(HabitStatus.ARCHIVED, archived?.status)
        assertEquals(5_000L, archived?.archivedAt)
        assertTrue(repository.observeActiveHabits().first().isEmpty())
    }

    @Test
    fun deleteHabit() = runBlocking {
        val habit = sampleHabit(id = "h-del")
        repository.createHabit(habit)
        assertNotNull(repository.getHabitById(habit.id))

        repository.deleteHabit(habit.id)
        assertNull(repository.getHabitById(habit.id))
    }

    @Test
    fun createAndRetrieveSchedule() = runBlocking {
        val habit = sampleHabit(id = "h-sched")
        val schedule = HabitSchedule(
            id = "s-1",
            habitId = habit.id,
            frequency = HabitFrequency.CUSTOM_DAYS,
            daysOfWeek = listOf(5, 1, 3),
            reminderTime = "07:30",
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )

        repository.createHabit(habit, schedule = schedule)

        val fetched = repository.getSchedulesForHabit(habit.id)
        assertEquals(1, fetched.size)
        assertEquals(HabitFrequency.CUSTOM_DAYS, fetched.first().frequency)
        assertEquals(listOf(1, 3, 5), fetched.first().daysOfWeek)
        assertEquals("07:30", fetched.first().reminderTime)
    }

    @Test
    fun saveDailyCompletion() = runBlocking {
        val habit = sampleHabit(
            id = "h-num",
            title = "Water",
            type = HabitType.COUNT,
            targetValue = 8.0,
        )
        repository.createHabit(habit)

        val saved = repository.saveDailyCompletion(
            id = "c-1",
            habitId = habit.id,
            date = "2026-12-23",
            value = 8.0,
            timestamp = 1_500L,
            note = "Hit hydration target",
        )

        assertEquals(8.0, saved.value)
        assertTrue(saved.isCompleted)
        assertEquals("Hit hydration target", saved.note)
    }

    @Test
    fun updateExistingDailyCompletionWithoutDuplicates() = runBlocking {
        val habit = sampleHabit(
            id = "h-dur",
            title = "Study",
            type = HabitType.DURATION,
            targetValue = 60.0,
        )
        repository.createHabit(habit)

        val first = repository.saveDailyCompletion(
            id = "c-first",
            habitId = habit.id,
            date = "2026-12-23",
            value = 30.0,
            timestamp = 1_000L,
        )
        assertFalse(first.isCompleted)

        val updated = repository.saveDailyCompletion(
            id = "c-second",
            habitId = habit.id,
            date = "2026-12-23",
            value = 75.0,
            timestamp = 2_000L,
            note = "Extended session",
        )

        val history = repository.getCompletionHistory(habit.id)
        assertEquals(1, history.size)
        assertEquals("c-first", updated.id) // original row updated in place
        assertEquals(75.0, updated.value)
        assertTrue(updated.isCompleted)
        assertEquals("Extended session", updated.note)
    }

    @Test
    fun retrieveCompletionHistoryAndDateRange() = runBlocking {
        val habit = sampleHabit(id = "h-hist", type = HabitType.NUMERIC, targetValue = 5.0)
        repository.createHabit(habit)

        repository.saveDailyCompletion("c1", habit.id, "2026-12-20", 5.0, 1_000L)
        repository.saveDailyCompletion("c2", habit.id, "2026-12-21", 3.0, 2_000L)
        repository.saveDailyCompletion("c3", habit.id, "2026-12-22", 6.0, 3_000L)
        repository.saveDailyCompletion("c4", habit.id, "2026-12-23", 5.0, 4_000L)

        val history = repository.getCompletionHistory(habit.id)
        assertEquals(
            listOf("2026-12-23", "2026-12-22", "2026-12-21", "2026-12-20"),
            history.map { it.date },
        )

        val range = repository.getCompletionsInRange(
            habitId = habit.id,
            startDate = "2026-12-21",
            endDate = "2026-12-22",
        )
        assertEquals(listOf("2026-12-21", "2026-12-22"), range.map { it.date })
    }

    @Test
    fun cascadeDeleteRemovesSchedulesAndCompletions() = runBlocking {
        val habit = sampleHabit(id = "h-cascade")
        val schedule = HabitSchedule(
            id = "s-cascade",
            habitId = habit.id,
            frequency = HabitFrequency.DAILY,
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        repository.createHabit(habit, schedule = schedule)
        repository.saveDailyCompletion("c-cascade", habit.id, "2026-12-23", 1.0, 2_000L)

        repository.deleteHabit(habit.id)

        assertTrue(repository.getSchedulesForHabit(habit.id).isEmpty())
        assertTrue(repository.getCompletionHistory(habit.id).isEmpty())
    }

    @Test
    fun positiveAndAvoidanceHabitSemantics() = runBlocking {
        val positiveHabit = sampleHabit(
            id = "h-pos",
            title = "Meditate",
            type = HabitType.BOOLEAN,
            isAvoidance = false,
            targetValue = 1.0,
        )
        val avoidanceBoolHabit = sampleHabit(
            id = "h-avoid-bool",
            title = "No junk food",
            type = HabitType.BOOLEAN,
            isAvoidance = true,
            targetValue = 0.0,
        )
        val avoidanceLimitHabit = sampleHabit(
            id = "h-avoid-limit",
            title = "Limit caffeine",
            type = HabitType.COUNT,
            isAvoidance = true,
            targetValue = 2.0,
        )

        repository.createHabit(positiveHabit)
        repository.createHabit(avoidanceBoolHabit)
        repository.createHabit(avoidanceLimitHabit)

        // Positive habit: 0.0 = not completed, 1.0 = completed
        assertFalse(repository.saveDailyCompletion("p1", positiveHabit.id, "2026-12-22", 0.0, 1L).isCompleted)
        assertTrue(repository.saveDailyCompletion("p2", positiveHabit.id, "2026-12-23", 1.0, 2L).isCompleted)

        // Avoidance boolean habit: 0.0 = avoided (success), 1.0 = slip (NOT success)
        assertTrue(repository.saveDailyCompletion("a1", avoidanceBoolHabit.id, "2026-12-22", 0.0, 3L).isCompleted)
        assertFalse(repository.saveDailyCompletion("a2", avoidanceBoolHabit.id, "2026-12-23", 1.0, 4L).isCompleted)

        // Avoidance numeric/count limit: <= 2.0 = success, 3.0 = exceeded limit (NOT success)
        assertTrue(repository.saveDailyCompletion("l1", avoidanceLimitHabit.id, "2026-12-22", 2.0, 5L).isCompleted)
        assertFalse(repository.saveDailyCompletion("l2", avoidanceLimitHabit.id, "2026-12-23", 3.0, 6L).isCompleted)
    }

    @Test
    fun providerCreatesUsableDatabaseFromFactory(): Unit = runBlocking {
        val db = MyOrbitDatabaseProvider.createDatabase(
            DatabaseDriverFactory(databasePath = JdbcSqliteDriver.IN_MEMORY),
        )
        val repo = SqlDelightHabitRepository(db, ioDispatcher = Dispatchers.Unconfined)
        repo.createHabit(sampleHabit(id = "h-prov"))
        assertNotNull(repo.getHabitById("h-prov"))
    }

    @Test
    fun customDaysScheduleRequiresAtLeastOneDay(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-empty-days")
        repository.createHabit(habit)

        val invalid = HabitSchedule(
            id = "s-empty",
            habitId = habit.id,
            frequency = HabitFrequency.CUSTOM_DAYS,
            daysOfWeek = emptyList(),
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(invalid) }
    }

    @Test
    fun scheduleRejectsInvalidDaysOfWeek(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-bad-days")
        repository.createHabit(habit)

        val base = HabitSchedule(
            id = "s-bad-day",
            habitId = habit.id,
            frequency = HabitFrequency.CUSTOM_DAYS,
            daysOfWeek = listOf(0, 3),
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base) }
        assertFailsWith<IllegalArgumentException> {
            repository.saveSchedule(base.copy(daysOfWeek = listOf(1, 8)))
        }
        assertFailsWith<IllegalArgumentException> {
            repository.saveSchedule(
                base.copy(frequency = HabitFrequency.WEEKDAYS, daysOfWeek = listOf(1, 6)),
            )
        }
    }

    @Test
    fun timesPerWeekScheduleValidation(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-tpw")
        repository.createHabit(habit)

        val base = HabitSchedule(
            id = "s-tpw",
            habitId = habit.id,
            frequency = HabitFrequency.TIMES_PER_WEEK,
            timesPerWeek = null,
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base) }
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base.copy(timesPerWeek = 0)) }
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base.copy(timesPerWeek = 8)) }

        repository.saveSchedule(base.copy(timesPerWeek = 4))
        assertEquals(4, repository.getSchedulesForHabit(habit.id).first().timesPerWeek)
    }

    @Test
    fun scheduleRejectsInvalidReminderTime(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-rem")
        repository.createHabit(habit)

        val base = HabitSchedule(
            id = "s-rem",
            habitId = habit.id,
            frequency = HabitFrequency.DAILY,
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base.copy(reminderTime = "24:00")) }
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base.copy(reminderTime = "9:05")) }
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base.copy(reminderTime = "12:60")) }
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(base.copy(reminderTime = "abc")) }

        repository.saveSchedule(base.copy(reminderTime = "23:59"))
        assertEquals("23:59", repository.getSchedulesForHabit(habit.id).first().reminderTime)
    }

    @Test
    fun rejectsImpossibleCalendarDatesAndAcceptsLeapYears(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-dates")
        repository.createHabit(habit)

        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("d1", habit.id, "2026-02-31", 1.0, 1L)
        }
        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("d2", habit.id, "2026-99-99", 1.0, 1L)
        }
        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("d3", habit.id, "2026-02-29", 1.0, 1L)
        }
        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("d4", habit.id, "1900-02-29", 1.0, 1L)
        }

        // Valid leap-year dates (divisible by 4, and divisible by 400)
        val leap2024 = repository.saveDailyCompletion("d5", habit.id, "2024-02-29", 1.0, 1L)
        val leap2000 = repository.saveDailyCompletion("d6", habit.id, "2000-02-29", 1.0, 2L)
        assertEquals("2024-02-29", leap2024.date)
        assertEquals("2000-02-29", leap2000.date)
    }

    @Test
    fun scheduleRejectsInvertedDateRange(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-inv-range")
        repository.createHabit(habit)

        val inverted = HabitSchedule(
            id = "s-inv",
            habitId = habit.id,
            frequency = HabitFrequency.DAILY,
            startDate = "2026-12-20",
            endDate = "2026-12-10",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        assertFailsWith<IllegalArgumentException> { repository.saveSchedule(inverted) }
    }

    @Test
    fun scheduleUpdatePreservesCreatedAt(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-sched-upd")
        val original = HabitSchedule(
            id = "s-upd",
            habitId = habit.id,
            frequency = HabitFrequency.DAILY,
            reminderTime = "07:00",
            startDate = "2026-12-01",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        repository.createHabit(habit, schedule = original)

        val updated = original.copy(
            frequency = HabitFrequency.CUSTOM_DAYS,
            daysOfWeek = listOf(4, 2, 2),
            reminderTime = "08:30",
            createdAt = 9_999L, // must NOT overwrite original created_at
            updatedAt = 5_000L,
        )
        repository.saveSchedule(updated)

        val fetched = repository.getSchedulesForHabit(habit.id).single()
        assertEquals(1_000L, fetched.createdAt)
        assertEquals(5_000L, fetched.updatedAt)
        assertEquals(HabitFrequency.CUSTOM_DAYS, fetched.frequency)
        assertEquals(listOf(2, 4), fetched.daysOfWeek)
        assertEquals("08:30", fetched.reminderTime)
    }

    @Test
    fun completionNoteSemanticsExplicitlyClearOnNull(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-note")
        repository.createHabit(habit)

        val first = repository.saveDailyCompletion(
            id = "n1",
            habitId = habit.id,
            date = "2026-12-23",
            value = 1.0,
            timestamp = 1_000L,
            note = "Initial note",
        )
        assertEquals("Initial note", first.note)

        val cleared = repository.saveDailyCompletion(
            id = "n2",
            habitId = habit.id,
            date = "2026-12-23",
            value = 1.0,
            timestamp = 2_000L,
            note = null,
        )
        assertNull(cleared.note)
    }

    @Test
    fun positiveQuantitativeHabitsRejectZeroOrInvalidTargets(): Unit = runBlocking {
        listOf(HabitType.NUMERIC, HabitType.COUNT, HabitType.DURATION).forEachIndexed { idx, type ->
            assertFailsWith<IllegalArgumentException> {
                repository.createHabit(
                    sampleHabit(id = "h-zero-$idx", type = type, isAvoidance = false, targetValue = 0.0),
                )
            }
        }
        assertFailsWith<IllegalArgumentException> {
            repository.createHabit(sampleHabit(id = "h-neg", type = HabitType.NUMERIC, targetValue = -1.0))
        }
        assertFailsWith<IllegalArgumentException> {
            repository.createHabit(sampleHabit(id = "h-nan", type = HabitType.NUMERIC, targetValue = Double.NaN))
        }
        assertFailsWith<IllegalArgumentException> {
            repository.createHabit(sampleHabit(id = "h-inf", type = HabitType.NUMERIC, targetValue = Double.POSITIVE_INFINITY))
        }

        // Avoidance habit zero-tolerance target remains valid
        repository.createHabit(
            sampleHabit(id = "h-avoid-zero", type = HabitType.COUNT, isAvoidance = true, targetValue = 0.0),
        )
        assertNotNull(repository.getHabitById("h-avoid-zero"))
    }

    @Test
    fun missingHabitIdOperationsThrow(): Unit = runBlocking {
        val missing = sampleHabit(id = "does-not-exist")
        assertFailsWith<IllegalArgumentException> { repository.updateHabit(missing) }
        assertFailsWith<IllegalArgumentException> { repository.pauseHabit("does-not-exist", 1L) }
        assertFailsWith<IllegalArgumentException> { repository.resumeHabit("does-not-exist", 1L) }
        assertFailsWith<IllegalArgumentException> { repository.archiveHabit("does-not-exist", 1L) }
        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("c-miss", "does-not-exist", "2026-12-23", 1.0, 1L)
        }
    }

    @Test
    fun invalidCompletionValuesAreRejected(): Unit = runBlocking {
        val habit = sampleHabit(id = "h-val")
        repository.createHabit(habit)

        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("v1", habit.id, "2026-12-23", -0.5, 1L)
        }
        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("v2", habit.id, "2026-12-23", Double.NaN, 1L)
        }
        assertFailsWith<IllegalArgumentException> {
            repository.saveDailyCompletion("v3", habit.id, "2026-12-23", Double.POSITIVE_INFINITY, 1L)
        }
    }

    @Test
    fun historicalCompletionsRemainUnchangedAfterHabitUpdate(): Unit = runBlocking {
        val habit = sampleHabit(
            id = "h-history-stable",
            type = HabitType.COUNT,
            isAvoidance = false,
            targetValue = 5.0,
        )
        repository.createHabit(habit)

        val saved = repository.saveDailyCompletion("hist-1", habit.id, "2026-12-20", 5.0, 1_000L)
        assertTrue(saved.isCompleted)

        // Raising target or flipping to avoidance must NOT rewrite past completion rows
        repository.updateHabit(
            habit.copy(isAvoidance = true, targetValue = 0.0, updatedAt = 2_000L),
        )

        val afterUpdate = repository.getCompletionHistory(habit.id).single()
        assertEquals(5.0, afterUpdate.value)
        assertTrue(afterUpdate.isCompleted)
    }
}

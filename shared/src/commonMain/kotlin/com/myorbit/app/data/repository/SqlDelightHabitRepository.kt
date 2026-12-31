package com.myorbit.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.db.Habit as DbHabit
import com.myorbit.app.db.Habit_completion as DbHabitCompletion
import com.myorbit.app.db.Habit_schedule as DbHabitSchedule
import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightHabitRepository(
    private val database: MyOrbitDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : HabitRepository {

    private val queries get() = database.habitQueries

    override fun observeAllHabits(): Flow<List<Habit>> =
        queries.selectAllHabits()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeActiveHabits(): Flow<List<Habit>> =
        queries.selectActiveHabits()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getHabitById(id: String): Habit? = withContext(ioDispatcher) {
        if (id.isBlank()) return@withContext null
        queries.selectHabitById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun createHabit(
        habit: Habit,
        schedule: HabitSchedule?,
    ) = withContext(ioDispatcher) {
        require(habit.id.isNotBlank()) { "Habit id must not be blank." }
        require(habit.title.isNotBlank()) { "Habit title must not be blank." }
        validateHabitTarget(habit)
        if (schedule != null) {
            validateSchedule(schedule)
            require(schedule.habitId == habit.id) {
                "Schedule habitId (${schedule.habitId}) must match habit id (${habit.id})."
            }
        }

        database.transaction {
            queries.insertHabit(
                id = habit.id,
                title = habit.title.trim(),
                description = habit.description,
                category = habit.category.trim().ifBlank { "General" },
                category_id = habit.categoryId,
                priority = habit.priority.uppercase().ifBlank { "MEDIUM" },
                habit_type = habit.type.name,
                is_avoidance = if (habit.isAvoidance) 1L else 0L,
                target_value = habit.targetValue,
                unit = habit.unit?.trim()?.takeIf { it.isNotEmpty() },
                color_key = habit.colorKey,
                icon_key = habit.iconKey,
                status = habit.status.name,
                sort_order = habit.sortOrder.toLong(),
                created_at = habit.createdAt,
                updated_at = habit.updatedAt,
                archived_at = habit.archivedAt,
            )

            if (schedule != null) {
                upsertScheduleRow(schedule)
            }
        }
    }

    /**
     * Updates mutable habit properties without touching historical [HabitCompletion] rows.
     * Throws [IllegalArgumentException] if no habit exists for [Habit.id].
     */
    override suspend fun updateHabit(habit: Habit): Unit = withContext(ioDispatcher) {
        require(habit.id.isNotBlank()) { "Habit id must not be blank." }
        require(habit.title.isNotBlank()) { "Habit title must not be blank." }
        validateHabitTarget(habit)

        database.transaction {
            requireHabitExists(habit.id)
            queries.updateHabit(
                title = habit.title.trim(),
                description = habit.description,
                category = habit.category.trim().ifBlank { "General" },
                category_id = habit.categoryId,
                priority = habit.priority.uppercase().ifBlank { "MEDIUM" },
                habit_type = habit.type.name,
                is_avoidance = if (habit.isAvoidance) 1L else 0L,
                target_value = habit.targetValue,
                unit = habit.unit?.trim()?.takeIf { it.isNotEmpty() },
                color_key = habit.colorKey,
                icon_key = habit.iconKey,
                sort_order = habit.sortOrder.toLong(),
                updated_at = habit.updatedAt,
                id = habit.id,
            )
        }
    }

    /**
     * Atomically updates mutable habit fields and saves [schedule] in one SQLDelight
     * transaction, rolling back both writes if either fails.
     * Historical [HabitCompletion] records are intentionally left untouched.
     */
    override suspend fun updateHabitWithSchedule(
        habit: Habit,
        schedule: HabitSchedule,
    ): Unit = withContext(ioDispatcher) {
        require(habit.id.isNotBlank()) { "Habit id must not be blank." }
        require(habit.title.isNotBlank()) { "Habit title must not be blank." }
        validateHabitTarget(habit)
        validateSchedule(schedule)
        require(schedule.habitId == habit.id) {
            "Schedule habitId (${schedule.habitId}) must match habit id (${habit.id})."
        }

        database.transaction {
            requireHabitExists(habit.id)
            queries.updateHabit(
                title = habit.title.trim(),
                description = habit.description,
                category = habit.category.trim().ifBlank { "General" },
                category_id = habit.categoryId,
                priority = habit.priority.uppercase().ifBlank { "MEDIUM" },
                habit_type = habit.type.name,
                is_avoidance = if (habit.isAvoidance) 1L else 0L,
                target_value = habit.targetValue,
                unit = habit.unit?.trim()?.takeIf { it.isNotEmpty() },
                color_key = habit.colorKey,
                icon_key = habit.iconKey,
                sort_order = habit.sortOrder.toLong(),
                updated_at = habit.updatedAt,
                id = habit.id,
            )
            upsertScheduleRow(schedule)
        }
    }

    override suspend fun pauseHabit(id: String, updatedAt: Long): Unit = withContext(ioDispatcher) {
        require(id.isNotBlank()) { "Habit id must not be blank." }
        database.transaction {
            requireHabitExists(id)
            queries.updateHabitStatus(
                status = HabitStatus.PAUSED.name,
                updated_at = updatedAt,
                archived_at = null,
                id = id,
            )
        }
    }

    override suspend fun resumeHabit(id: String, updatedAt: Long): Unit = withContext(ioDispatcher) {
        require(id.isNotBlank()) { "Habit id must not be blank." }
        database.transaction {
            requireHabitExists(id)
            queries.updateHabitStatus(
                status = HabitStatus.ACTIVE.name,
                updated_at = updatedAt,
                archived_at = null,
                id = id,
            )
        }
    }

    override suspend fun archiveHabit(id: String, archivedAt: Long): Unit = withContext(ioDispatcher) {
        require(id.isNotBlank()) { "Habit id must not be blank." }
        database.transaction {
            requireHabitExists(id)
            queries.updateHabitStatus(
                status = HabitStatus.ARCHIVED.name,
                updated_at = archivedAt,
                archived_at = archivedAt,
                id = id,
            )
        }
    }

    override suspend fun deleteHabit(id: String): Unit = withContext(ioDispatcher) {
        require(id.isNotBlank()) { "Habit id must not be blank." }
        queries.deleteHabitById(id)
    }

    override suspend fun saveSchedule(schedule: HabitSchedule) = withContext(ioDispatcher) {
        validateSchedule(schedule)
        upsertScheduleRow(schedule)
    }

    override suspend fun getSchedulesForHabit(habitId: String): List<HabitSchedule> =
        withContext(ioDispatcher) {
            if (habitId.isBlank()) return@withContext emptyList()
            queries.selectSchedulesForHabit(habitId).executeAsList().map { it.toDomain() }
        }

    override suspend fun deleteSchedule(scheduleId: String): Unit = withContext(ioDispatcher) {
        require(scheduleId.isNotBlank()) { "Schedule id must not be blank." }
        queries.deleteScheduleById(scheduleId)
    }

    override suspend fun saveDailyCompletion(
        id: String,
        habitId: String,
        date: String,
        value: Double,
        timestamp: Long,
        note: String?,
    ): HabitCompletion = withContext(ioDispatcher) {
        require(id.isNotBlank()) { "Completion id must not be blank." }
        require(habitId.isNotBlank()) { "Habit id must not be blank." }
        validateIsoDate(date, "date")
        require(value.isFinite() && value >= 0.0) {
            "Completion value must be a finite non-negative number."
        }

        database.transactionWithResult {
            val habit = queries.selectHabitById(habitId).executeAsOneOrNull()?.toDomain()
                ?: throw IllegalArgumentException("Habit not found for id: $habitId")

            val isCompleted = evaluateHabitCompletion(habit, value)

            queries.upsertCompletion(
                id = id,
                habit_id = habitId,
                completed_date = date,
                value_ = value,
                is_completed = if (isCompleted) 1L else 0L,
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                created_at = timestamp,
                updated_at = timestamp,
            )

            queries.selectCompletionForHabitOnDate(habitId, date)
                .executeAsOne()
                .toDomain()
        }
    }

    override suspend fun getCompletionHistory(habitId: String): List<HabitCompletion> =
        withContext(ioDispatcher) {
            if (habitId.isBlank()) return@withContext emptyList()
            queries.selectCompletionsForHabit(habitId).executeAsList().map { it.toDomain() }
        }

    override suspend fun getCompletionsInRange(
        habitId: String?,
        startDate: String,
        endDate: String,
    ): List<HabitCompletion> = withContext(ioDispatcher) {
        validateIsoDate(startDate, "startDate")
        validateIsoDate(endDate, "endDate")
        require(startDate <= endDate) {
            "startDate ($startDate) must not be after endDate ($endDate)."
        }

        val rows = if (habitId == null) {
            queries.selectAllCompletionsInRange(startDate, endDate).executeAsList()
        } else {
            if (habitId.isBlank()) return@withContext emptyList()
            queries.selectCompletionsForHabitInRange(habitId, startDate, endDate).executeAsList()
        }

        rows.map { it.toDomain() }
    }

    private fun upsertScheduleRow(schedule: HabitSchedule) {
        queries.upsertSchedule(
            id = schedule.id,
            habit_id = schedule.habitId,
            frequency_type = schedule.frequency.name,
            days_of_week = schedule.daysOfWeek
                .distinct()
                .sorted()
                .takeIf { it.isNotEmpty() }
                ?.joinToString(","),
            times_per_week = schedule.timesPerWeek?.toLong(),
            reminder_time = schedule.reminderTime?.trim()?.takeIf { it.isNotEmpty() },
            start_date = schedule.startDate,
            end_date = schedule.endDate,
            created_at = schedule.createdAt,
            updated_at = schedule.updatedAt,
        )
    }

    private fun requireHabitExists(id: String) {
        if (queries.selectHabitById(id).executeAsOneOrNull() == null) {
            throw IllegalArgumentException("Habit not found for id: $id")
        }
    }

    private fun validateHabitTarget(habit: Habit) {
        require(habit.targetValue.isFinite() && habit.targetValue >= 0.0) {
            "Habit targetValue must be a finite non-negative number."
        }
        val isQuantitative = habit.type == HabitType.NUMERIC ||
            habit.type == HabitType.COUNT ||
            habit.type == HabitType.DURATION
        if (!habit.isAvoidance && isQuantitative) {
            require(habit.targetValue > 0.0) {
                "Positive ${habit.type.name} habits must have targetValue > 0."
            }
        }
    }

    private fun validateSchedule(schedule: HabitSchedule) {
        require(schedule.id.isNotBlank()) { "Schedule id must not be blank." }
        require(schedule.habitId.isNotBlank()) { "Schedule habitId must not be blank." }
        validateIsoDate(schedule.startDate, "startDate")
        if (schedule.endDate != null) {
            validateIsoDate(schedule.endDate, "endDate")
            require(schedule.startDate <= schedule.endDate) {
                "Schedule startDate (${schedule.startDate}) must not be after endDate (${schedule.endDate})."
            }
        }
        require(schedule.daysOfWeek.all { it in 1..7 }) {
            "daysOfWeek entries must be in range 1..7 (Monday..Sunday)."
        }
        if (schedule.timesPerWeek != null) {
            require(schedule.timesPerWeek in 1..7) {
                "timesPerWeek must be in range 1..7."
            }
        }

        when (schedule.frequency) {
            HabitFrequency.CUSTOM_DAYS -> {
                require(schedule.daysOfWeek.isNotEmpty()) {
                    "CUSTOM_DAYS schedule must contain at least one day (1..7)."
                }
            }
            HabitFrequency.TIMES_PER_WEEK -> {
                require(schedule.timesPerWeek != null) {
                    "TIMES_PER_WEEK schedule must specify timesPerWeek between 1 and 7."
                }
            }
            HabitFrequency.WEEKDAYS -> {
                require(schedule.daysOfWeek.none { it == 6 || it == 7 }) {
                    "WEEKDAYS schedule must not include weekend days (6 or 7)."
                }
            }
            HabitFrequency.DAILY -> {
                // DAILY requires no custom days.
            }
        }

        if (schedule.reminderTime != null) {
            val trimmed = schedule.reminderTime.trim()
            require(REMINDER_TIME_REGEX.matches(trimmed)) {
                "reminderTime must use strict 24-hour HH:mm format, got: ${schedule.reminderTime}"
            }
        }
    }

    private fun validateIsoDate(value: String, fieldName: String) {
        require(ISO_DATE_REGEX.matches(value)) {
            "$fieldName must use ISO format YYYY-MM-DD, got: $value"
        }
        val year = value.substring(0, 4).toInt()
        val month = value.substring(5, 7).toInt()
        val day = value.substring(8, 10).toInt()

        require(month in 1..12) {
            "$fieldName has invalid month ($month): $value"
        }
        val maxDay = daysInMonth(year, month)
        require(day in 1..maxDay) {
            "$fieldName has invalid day ($day) for $year-${month.toString().padStart(2, '0')}: $value"
        }
    }

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    private fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    private companion object {
        val ISO_DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
        val REMINDER_TIME_REGEX = Regex("""^([01]\d|2[0-3]):[0-5]\d$""")
    }
}

/**
 * Computes whether a daily [value] counts as a successful completion for [habit].
 *
 * - Positive habit (`isAvoidance == false`):
 *   - `BOOLEAN`: success when `value >= 1.0`.
 *   - `NUMERIC` / `COUNT` / `DURATION`: success when `value >= targetValue`.
 * - Avoidance habit (`isAvoidance == true`):
 *   - `BOOLEAN`: `value == 0.0` means stayed clean (success); any `value > 0.0` is a slip (failure).
 *   - `NUMERIC` / `COUNT` / `DURATION`: success when `value <= targetValue`
 *     (for zero-tolerance avoidance, set `targetValue = 0.0`).
 */
internal fun evaluateHabitCompletion(habit: Habit, value: Double): Boolean =
    if (habit.isAvoidance) {
        when (habit.type) {
            HabitType.BOOLEAN -> value == 0.0
            HabitType.NUMERIC,
            HabitType.COUNT,
            HabitType.DURATION,
            -> value <= habit.targetValue
        }
    } else {
        when (habit.type) {
            HabitType.BOOLEAN -> value >= 1.0
            HabitType.NUMERIC,
            HabitType.COUNT,
            HabitType.DURATION,
            -> value >= habit.targetValue
        }
    }

private fun DbHabit.toDomain(): Habit = Habit(
    id = id,
    title = title,
    description = description,
    category = category,
    categoryId = category_id,
    priority = priority,
    type = HabitType.fromStorageValue(habit_type),
    isAvoidance = is_avoidance != 0L,
    targetValue = target_value,
    unit = unit,
    colorKey = color_key,
    iconKey = icon_key,
    status = HabitStatus.fromStorageValue(status),
    sortOrder = sort_order.toInt(),
    createdAt = created_at,
    updatedAt = updated_at,
    archivedAt = archived_at,
)

private fun DbHabitSchedule.toDomain(): HabitSchedule = HabitSchedule(
    id = id,
    habitId = habit_id,
    frequency = HabitFrequency.fromStorageValue(frequency_type),
    daysOfWeek = days_of_week
        ?.split(",")
        ?.mapNotNull { it.trim().toIntOrNull() }
        .orEmpty(),
    timesPerWeek = times_per_week?.toInt(),
    reminderTime = reminder_time,
    startDate = start_date,
    endDate = end_date,
    createdAt = created_at,
    updatedAt = updated_at,
)

private fun DbHabitCompletion.toDomain(): HabitCompletion = HabitCompletion(
    id = id,
    habitId = habit_id,
    date = completed_date,
    value = value_,
    isCompleted = is_completed != 0L,
    note = note,
    createdAt = created_at,
    updatedAt = updated_at,
)

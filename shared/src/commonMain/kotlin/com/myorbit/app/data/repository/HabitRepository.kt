package com.myorbit.app.data.repository

import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitSchedule
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    fun observeAllHabits(): Flow<List<Habit>>
    fun observeActiveHabits(): Flow<List<Habit>>

    suspend fun getHabitById(id: String): Habit?

    suspend fun createHabit(
        habit: Habit,
        schedule: HabitSchedule? = null,
    )

    /**
     * Updates mutable habit properties.
     *
     * Throws [IllegalArgumentException] if no habit exists for [Habit.id].
     * Editing [Habit.targetValue], [Habit.type], or [Habit.isAvoidance] intentionally
     * does NOT retroactively rewrite historical completion records.
     */
    suspend fun updateHabit(habit: Habit)

    /**
     * Atomically updates mutable habit properties and its associated [schedule]
     * inside a single database transaction.
     *
     * Throws [IllegalArgumentException] if no habit exists for [Habit.id],
     * if [schedule.habitId] does not match [Habit.id], or if validation fails.
     * Editing [Habit.targetValue], [Habit.type], or [Habit.isAvoidance] intentionally
     * does NOT retroactively rewrite historical completion records.
     */
    suspend fun updateHabitWithSchedule(
        habit: Habit,
        schedule: HabitSchedule,
    )

    /**
     * Marks the habit as paused and clears any archived timestamp.
     * Throws [IllegalArgumentException] if no habit exists for [id].
     */
    suspend fun pauseHabit(id: String, updatedAt: Long)

    /**
     * Marks the habit as active and clears any archived timestamp.
     * Throws [IllegalArgumentException] if no habit exists for [id].
     */
    suspend fun resumeHabit(id: String, updatedAt: Long)

    /**
     * Marks the habit as archived.
     * Throws [IllegalArgumentException] if no habit exists for [id].
     */
    suspend fun archiveHabit(id: String, archivedAt: Long)

    suspend fun deleteHabit(id: String)

    suspend fun saveSchedule(schedule: HabitSchedule)
    suspend fun getSchedulesForHabit(habitId: String): List<HabitSchedule>
    suspend fun deleteSchedule(scheduleId: String)

    /**
     * Inserts or updates the single daily aggregate record for [habitId] on [date] (`YYYY-MM-DD`).
     * The completion flag is derived from the habit's type, target value, and positive/avoidance semantics.
     *
     * Note semantics (explicit update API):
     * - Passing a non-blank [note] sets or replaces the note.
     * - Passing `null` or a blank [note] explicitly clears any existing note on that date.
     *
     * Throws [IllegalArgumentException] if no habit exists for [habitId] or if inputs are invalid.
     */
    suspend fun saveDailyCompletion(
        id: String,
        habitId: String,
        date: String,
        value: Double,
        timestamp: Long,
        note: String? = null,
    ): HabitCompletion

    suspend fun getCompletionHistory(habitId: String): List<HabitCompletion>

    suspend fun getCompletionsInRange(
        habitId: String? = null,
        startDate: String,
        endDate: String,
    ): List<HabitCompletion>
}

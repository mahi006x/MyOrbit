package com.myorbit.app.data.model

/**
 * Immutable domain model for a personal habit.
 *
 * When [isAvoidance] is `false` (positive habit), reaching or exceeding [targetValue]
 * counts as a successful daily completion.
 * When [isAvoidance] is `true` (avoidance habit), recorded values represent occurrences
 * of the undesirable behavior; staying at `0.0` (for [HabitType.BOOLEAN]) or at/below
 * [targetValue] (for numeric/count/duration limits) counts as success.
 */
data class Habit(
    val id: String,
    val title: String,
    val description: String = "",
    val category: String = "General",
    val categoryId: String? = null,
    val priority: String = "MEDIUM",
    val type: HabitType = HabitType.BOOLEAN,
    val isAvoidance: Boolean = false,
    val targetValue: Double = if (isAvoidance) 0.0 else 1.0,
    val unit: String? = null,
    val colorKey: String = "indigo",
    val iconKey: String = "flame",
    val status: HabitStatus = HabitStatus.ACTIVE,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val archivedAt: Long? = null,
)

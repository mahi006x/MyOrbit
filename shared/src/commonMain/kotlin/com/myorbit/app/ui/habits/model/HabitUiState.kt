package com.myorbit.app.ui.habits.model

import com.myorbit.app.data.model.HabitStatus

/**
 * Immutable UI state snapshot designed to be exposed via `StateFlow<HabitUiState>`
 * from a platform-independent `HabitViewModel` in Phase 4.2.2.
 */
data class HabitUiState(
    val isLoading: Boolean = true,
    val selectedFilter: HabitFilter = HabitFilter.ACTIVE,
    val habits: List<HabitUiItem> = emptyList(),
    val errorMessage: String? = null,
    val message: HabitUiMessage? = null,
) {
    val filteredHabits: List<HabitUiItem>
        get() = habits.filter { selectedFilter.matches(it.status) }

    val isEmpty: Boolean
        get() = !isLoading && filteredHabits.isEmpty()

    val activeCount: Int
        get() = habits.count { it.status == HabitStatus.ACTIVE }

    val completedTodayCount: Int
        get() = habits.count { it.status == HabitStatus.ACTIVE && it.isCompletedToday }
}

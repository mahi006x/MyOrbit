package com.myorbit.app.data.repository

import com.myorbit.app.data.model.CompletedBehavior
import com.myorbit.app.data.model.ListSortRule
import com.myorbit.app.data.model.MyOrbitSettings
import com.myorbit.app.data.model.OrbitAccentOption
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<MyOrbitSettings>

    suspend fun getSettings(): MyOrbitSettings

    suspend fun setAccent(accent: OrbitAccentOption, timestamp: Long)

    suspend fun setTaskSort(rule: ListSortRule, timestamp: Long)

    suspend fun setHabitSort(rule: ListSortRule, timestamp: Long)

    suspend fun setRecurringTaskSort(rule: ListSortRule, timestamp: Long)

    suspend fun setCompletedBehavior(behavior: CompletedBehavior, timestamp: Long)

    suspend fun setDailySummary(enabled: Boolean, time: String, timestamp: Long)

    suspend fun getAllRaw(): Map<String, String>

    suspend fun restoreRaw(entries: Map<String, String>, timestamp: Long)
}

package com.myorbit.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.myorbit.app.data.model.CompletedBehavior
import com.myorbit.app.data.model.ListSortRule
import com.myorbit.app.data.model.MyOrbitSettings
import com.myorbit.app.data.model.OrbitAccentOption
import com.myorbit.app.data.model.SortCriterion
import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Persists user settings inside SQLite's existing `app_metadata` key-value table.
 */
class SqlDelightSettingsRepository(
    private val database: MyOrbitDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SettingsRepository {

    private val queries = database.appMetadataQueries

    override fun observeSettings(): Flow<MyOrbitSettings> =
        queries.selectAllMetadata()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> decode(rows.associate { it.key to it.value_ }) }

    override suspend fun getSettings(): MyOrbitSettings = withContext(ioDispatcher) {
        decode(getAllRaw())
    }

    override suspend fun setAccent(accent: OrbitAccentOption, timestamp: Long): Unit =
        upsert(KEY_ACCENT, accent.name, timestamp)

    override suspend fun setTaskSort(rule: ListSortRule, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            database.transaction {
                queries.upsertMetadata(KEY_TASK_SORT_1, rule.first.name, timestamp)
                queries.upsertMetadata(KEY_TASK_SORT_2, rule.second.name, timestamp)
            }
        }

    override suspend fun setHabitSort(rule: ListSortRule, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            database.transaction {
                queries.upsertMetadata(KEY_HABIT_SORT_1, rule.first.name, timestamp)
                queries.upsertMetadata(KEY_HABIT_SORT_2, rule.second.name, timestamp)
            }
        }

    override suspend fun setRecurringTaskSort(rule: ListSortRule, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            database.transaction {
                queries.upsertMetadata(KEY_REC_TASK_SORT_1, rule.first.name, timestamp)
                queries.upsertMetadata(KEY_REC_TASK_SORT_2, rule.second.name, timestamp)
            }
        }

    override suspend fun setCompletedBehavior(behavior: CompletedBehavior, timestamp: Long): Unit =
        upsert(KEY_COMPLETED_BEHAVIOR, behavior.name, timestamp)

    override suspend fun setDailySummary(enabled: Boolean, time: String, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            database.transaction {
                queries.upsertMetadata(KEY_SUMMARY_ENABLED, enabled.toString(), timestamp)
                queries.upsertMetadata(KEY_SUMMARY_TIME, time, timestamp)
            }
        }

    override suspend fun getAllRaw(): Map<String, String> = withContext(ioDispatcher) {
        queries.selectAllMetadata().executeAsList().associate { it.key to it.value_ }
    }

    override suspend fun restoreRaw(entries: Map<String, String>, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            database.transaction {
                for ((k, v) in entries) {
                    if (k.startsWith(PREFIX)) {
                        queries.upsertMetadata(key = k, value_ = v, updated_at = timestamp)
                    }
                }
            }
        }

    private suspend fun upsert(key: String, value: String, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            queries.upsertMetadata(key = key, value_ = value, updated_at = timestamp)
        }

    private fun decode(map: Map<String, String>): MyOrbitSettings = MyOrbitSettings(
        accent = OrbitAccentOption.fromStorage(map[KEY_ACCENT]),
        taskSort = ListSortRule(
            first = SortCriterion.fromStorage(map[KEY_TASK_SORT_1], SortCriterion.PRIORITY),
            second = SortCriterion.fromStorage(map[KEY_TASK_SORT_2], SortCriterion.TIME),
        ),
        habitSort = ListSortRule(
            first = SortCriterion.fromStorage(map[KEY_HABIT_SORT_1], SortCriterion.PRIORITY),
            second = SortCriterion.fromStorage(map[KEY_HABIT_SORT_2], SortCriterion.ALPHABETICAL),
        ),
        recurringTaskSort = ListSortRule(
            first = SortCriterion.fromStorage(map[KEY_REC_TASK_SORT_1], SortCriterion.PRIORITY),
            second = SortCriterion.fromStorage(map[KEY_REC_TASK_SORT_2], SortCriterion.ALPHABETICAL),
        ),
        completedBehavior = CompletedBehavior.fromStorage(map[KEY_COMPLETED_BEHAVIOR]),
        dailySummaryEnabled = map[KEY_SUMMARY_ENABLED]?.toBooleanStrictOrNull() ?: false,
        dailySummaryTime = map[KEY_SUMMARY_TIME]?.takeIf { it.isNotBlank() } ?: "08:00",
    )

    companion object {
        const val PREFIX = "settings."
        const val KEY_ACCENT = "settings.accent"
        const val KEY_TASK_SORT_1 = "settings.sort.task.first"
        const val KEY_TASK_SORT_2 = "settings.sort.task.second"
        const val KEY_HABIT_SORT_1 = "settings.sort.habit.first"
        const val KEY_HABIT_SORT_2 = "settings.sort.habit.second"
        const val KEY_REC_TASK_SORT_1 = "settings.sort.recurring.first"
        const val KEY_REC_TASK_SORT_2 = "settings.sort.recurring.second"
        const val KEY_COMPLETED_BEHAVIOR = "settings.completed.behavior"
        const val KEY_SUMMARY_ENABLED = "settings.notifications.summary.enabled"
        const val KEY_SUMMARY_TIME = "settings.notifications.summary.time"
    }
}

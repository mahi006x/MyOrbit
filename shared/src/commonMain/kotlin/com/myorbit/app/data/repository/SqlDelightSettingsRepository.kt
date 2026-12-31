package com.myorbit.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.myorbit.app.data.model.MyOrbitSettings
import com.myorbit.app.data.model.OrbitAccentOption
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
            .map { rows ->
                val map = rows.associate { it.key to it.value_ }
                decode(map)
            }

    override suspend fun getSettings(): MyOrbitSettings = withContext(ioDispatcher) {
        decode(getAllRaw())
    }

    override suspend fun setAccent(accent: OrbitAccentOption, timestamp: Long): Unit =
        withContext(ioDispatcher) {
            queries.upsertMetadata(
                key = KEY_ACCENT,
                value_ = accent.name,
                updated_at = timestamp,
            )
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

    private fun decode(map: Map<String, String>): MyOrbitSettings = MyOrbitSettings(
        accent = OrbitAccentOption.fromStorage(map[KEY_ACCENT]),
    )

    companion object {
        const val PREFIX = "settings."
        const val KEY_ACCENT = "settings.accent"
    }
}

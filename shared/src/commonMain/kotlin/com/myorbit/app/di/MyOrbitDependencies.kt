package com.myorbit.app.di

import app.cash.sqldelight.db.SqlDriver
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.data.backup.BackupManager
import com.myorbit.app.data.repository.CategoryRepository
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.SettingsRepository
import com.myorbit.app.data.repository.SqlDelightCategoryRepository
import com.myorbit.app.data.repository.SqlDelightHabitRepository
import com.myorbit.app.data.repository.SqlDelightSettingsRepository
import com.myorbit.app.data.repository.SqlDelightTaskRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * Lightweight, process-scoped dependency container for MyOrbit.
 *
 * Holds a single [SqlDriver], [MyOrbitDatabase], and [HabitRepository] instance
 * created outside Compose UI so connections are never recreated during recomposition.
 *
 * Call [close] when shutting down a desktop process or finishing tests to release
 * the underlying database driver cleanly.
 */
class MyOrbitDependencies private constructor(
    private val driver: SqlDriver,
    val database: MyOrbitDatabase,
    val habitRepository: HabitRepository,
    val taskRepository: TaskRepository,
    val categoryRepository: CategoryRepository,
    val settingsRepository: SettingsRepository,
    val backupManager: BackupManager,
) {
    fun close() {
        driver.close()
    }

    companion object {
        /**
         * Creates a new [MyOrbitDependencies] instance using the provided [driverFactory].
         * Throws an [IllegalStateException] with context if database initialization fails.
         */
        fun create(
            driverFactory: DatabaseDriverFactory,
            ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
        ): MyOrbitDependencies {
            var openedDriver: SqlDriver? = null
            try {
                val driver = driverFactory.createDriver()
                openedDriver = driver
                val database = MyOrbitDatabase(driver = driver)
                val habitRepository: HabitRepository = SqlDelightHabitRepository(
                    database = database,
                    ioDispatcher = ioDispatcher,
                )
                val taskRepository: TaskRepository = SqlDelightTaskRepository(
                    database = database,
                    ioDispatcher = ioDispatcher,
                )
                val categoryRepository: CategoryRepository = SqlDelightCategoryRepository(
                    database = database,
                    ioDispatcher = ioDispatcher,
                )
                val settingsRepository: SettingsRepository = SqlDelightSettingsRepository(
                    database = database,
                    ioDispatcher = ioDispatcher,
                )
                val backupManager = BackupManager(
                    database = database,
                    ioDispatcher = ioDispatcher,
                )
                return MyOrbitDependencies(
                    driver = driver,
                    database = database,
                    habitRepository = habitRepository,
                    taskRepository = taskRepository,
                    categoryRepository = categoryRepository,
                    settingsRepository = settingsRepository,
                    backupManager = backupManager,
                )
            } catch (e: Throwable) {
                try {
                    openedDriver?.close()
                } catch (closeError: Throwable) {
                    // Attach cleanup failure without hiding the original initialization error.
                    e.addSuppressed(closeError)
                }
                throw IllegalStateException(
                    "Failed to initialize MyOrbit database: ${e.message ?: e::class.simpleName}",
                    e,
                )
            }
        }
    }
}

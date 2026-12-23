package com.myorbit.app.data.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.myorbit.app.db.MyOrbitDatabase
import java.io.File
import java.util.Properties

actual class DatabaseDriverFactory(
    private val databasePath: String? = null,
) {
    actual fun createDriver(): SqlDriver {
        val jdbcUrl = resolveJdbcUrl()
        val properties = Properties().apply {
            put("foreign_keys", "true")
        }

        // Delegate PRAGMA user_version, Schema.create, and Schema.migrate directly
        // to SQLDelight 2.4.1's JdbcSqliteDriver lifecycle to avoid duplicate migration logic.
        return JdbcSqliteDriver(
            url = jdbcUrl,
            properties = properties,
            schema = MyOrbitDatabase.Schema,
        )
    }

    private fun resolveJdbcUrl(): String {
        if (databasePath == JdbcSqliteDriver.IN_MEMORY) {
            return JdbcSqliteDriver.IN_MEMORY
        }

        val dbFile = if (!databasePath.isNullOrBlank()) {
            File(databasePath)
        } else {
            defaultDesktopDatabaseFile()
        }

        dbFile.parentFile?.let { parent ->
            if (!parent.exists()) {
                parent.mkdirs()
            }
        }

        return "jdbc:sqlite:${dbFile.absolutePath}"
    }

    companion object {
        /**
         * Resolves the local Windows/Desktop database path:
         * 1. %LOCALAPPDATA%\MyOrbit\myorbit.db
         * 2. %APPDATA%\MyOrbit\myorbit.db
         * 3. <user.home>/.myorbit/myorbit.db
         */
        fun defaultDesktopDatabaseFile(): File {
            val localAppData = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
            val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
            val baseDir = when {
                localAppData != null -> File(localAppData, "MyOrbit")
                appData != null -> File(appData, "MyOrbit")
                else -> File(System.getProperty("user.home"), ".myorbit")
            }
            return File(baseDir, MYORBIT_DATABASE_NAME)
        }
    }
}

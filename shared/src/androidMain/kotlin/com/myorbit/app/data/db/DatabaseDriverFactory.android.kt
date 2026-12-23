package com.myorbit.app.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.myorbit.app.db.MyOrbitDatabase

actual class DatabaseDriverFactory(context: Context) {
    private val appContext: Context = context.applicationContext

    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = MyOrbitDatabase.Schema,
            context = appContext,
            name = MYORBIT_DATABASE_NAME,
            callback = object : AndroidSqliteDriver.Callback(MyOrbitDatabase.Schema) {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    db.setForeignKeyConstraintsEnabled(true)
                }
            },
        )
    }
}

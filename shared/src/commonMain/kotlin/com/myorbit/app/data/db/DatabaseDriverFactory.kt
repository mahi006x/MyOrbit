package com.myorbit.app.data.db

import app.cash.sqldelight.db.SqlDriver

const val MYORBIT_DATABASE_NAME = "myorbit.db"

expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

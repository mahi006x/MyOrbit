package com.myorbit.app.data.db

import com.myorbit.app.db.MyOrbitDatabase

/**
 * Shared entry point for constructing [MyOrbitDatabase] from a platform [DatabaseDriverFactory].
 * Kept stateless so Koin or app startup code can manage the single database instance cleanly.
 */
object MyOrbitDatabaseProvider {
    fun createDatabase(driverFactory: DatabaseDriverFactory): MyOrbitDatabase {
        return MyOrbitDatabase(driver = driverFactory.createDriver())
    }
}

package com.myorbit.app

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.di.MyOrbitDependencies

fun main() {
    // Initialize the single process-scoped database and repository outside Compose UI.
    val dependencies = try {
        MyOrbitDependencies.create(
            driverFactory = DatabaseDriverFactory(),
        )
    } catch (e: Throwable) {
        System.err.println("MyOrbit database initialization failed: ${e.message}")
        e.printStackTrace()
        throw e
    }

    application {
        Window(
            onCloseRequest = {
                try {
                    dependencies.close()
                } catch (closeError: Throwable) {
                    System.err.println("Failed to close MyOrbit database: ${closeError.message}")
                }
                exitApplication()
            },
            title = "MyOrbit",
        ) {
            App(dependencies = dependencies)
        }
    }
}

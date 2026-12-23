package com.myorbit.app

import android.app.Application
import android.util.Log
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.di.MyOrbitDependencies
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Android process entry point responsible for initializing [MyOrbitDependencies]
 * exactly once using [getApplicationContext], off the main thread.
 */
class MyOrbitApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _dependencies = MutableStateFlow<MyOrbitDependencies?>(null)
    val dependencies: StateFlow<MyOrbitDependencies?> = _dependencies.asStateFlow()

    @Volatile
    private var initializedInstance: MyOrbitDependencies? = null

    @Volatile
    private var initializationError: Throwable? = null

    override fun onCreate() {
        super.onCreate()
        // Warm up the SQLite database off the main thread once per process.
        appScope.launch {
            runCatching { getOrCreateDependencies() }
                .onFailure { error ->
                    initializationError = error
                    Log.e(TAG, "MyOrbit database initialization failed.", error)
                }
        }
    }

    /**
     * Returns the single process-scoped [MyOrbitDependencies] instance.
     * Safe against repeated or concurrent calls from multiple threads.
     */
    fun getOrCreateDependencies(): MyOrbitDependencies {
        initializedInstance?.let { return it }
        return synchronized(this) {
            initializedInstance?.let { return it }
            val created = MyOrbitDependencies.create(
                driverFactory = DatabaseDriverFactory(applicationContext),
            )
            initializedInstance = created
            _dependencies.value = created
            created
        }
    }

    fun getInitializationError(): Throwable? = initializationError

    private companion object {
        const val TAG = "MyOrbitApplication"
    }
}

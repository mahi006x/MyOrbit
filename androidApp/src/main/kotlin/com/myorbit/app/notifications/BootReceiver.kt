package com.myorbit.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.di.MyOrbitDependencies
import kotlinx.coroutines.runBlocking

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            val deps = MyOrbitDependencies.create(DatabaseDriverFactory(context.applicationContext))
            try {
                val settings = runBlocking { deps.settingsRepository.getSettings() }
                if (settings.dailySummaryEnabled) {
                    NotificationScheduler.scheduleDailySummary(context, settings.dailySummaryTime)
                }
            } finally {
                deps.close()
            }
        } catch (_: Throwable) {
            // Never crash on boot if database cannot be opened.
        }
    }
}

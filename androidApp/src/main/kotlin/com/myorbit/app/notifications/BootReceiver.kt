package com.myorbit.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.di.MyOrbitDependencies

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            val deps = MyOrbitDependencies.create(DatabaseDriverFactory(context.applicationContext))
            try {
                NotificationScheduler.syncAll(context.applicationContext, deps.database)
            } finally {
                deps.close()
            }
        } catch (_: Throwable) {
            // Never crash on boot if database cannot be opened.
        }
    }
}

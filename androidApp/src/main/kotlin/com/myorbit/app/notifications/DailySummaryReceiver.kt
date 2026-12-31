package com.myorbit.app.notifications

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class DailySummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val title = intent?.getStringExtra(NotificationScheduler.EXTRA_TITLE) ?: "MyOrbit Daily Summary"
        val body = intent?.getStringExtra(NotificationScheduler.EXTRA_BODY) ?: "Check today's scheduled habits and tasks."
        val notifId = intent?.getIntExtra(NotificationScheduler.EXTRA_NOTIFICATION_ID, NotificationScheduler.SUMMARY_REQUEST_CODE)
            ?: NotificationScheduler.SUMMARY_REQUEST_CODE

        NotificationScheduler.ensureChannel(context)
        val notification = NotificationCompat.Builder(context, NotificationScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notifId, notification)
    }
}

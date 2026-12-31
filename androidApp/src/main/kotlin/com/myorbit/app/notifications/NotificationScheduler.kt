package com.myorbit.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.myorbit.app.db.MyOrbitDatabase
import java.util.Calendar

object NotificationScheduler {
    const val CHANNEL_ID = "myorbit_reminders"
    const val SUMMARY_REQUEST_CODE = 4200
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_TIME_HH_MM = "extra_time_hh_mm"
    private const val PREFS_NAME = "myorbit_reminder_codes"
    private const val KEY_CODES = "scheduled_codes"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "MyOrbit Reminders",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Daily program summaries and habit/task reminders"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Cancels previously scheduled alarms and schedules fresh exact alarms for:
     * 1. Daily summary (if enabled)
     * 2. Active incomplete tasks with a dueTime (HH:mm)
     * 3. Active habits whose schedule has a reminderTime (HH:mm)
     */
    fun syncAll(context: Context, database: MyOrbitDatabase) {
        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previousCodes = prefs.getStringSet(KEY_CODES, emptySet()).orEmpty()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel all previously scheduled alarms cleanly
        for (codeStr in previousCodes) {
            codeStr.toIntOrNull()?.let { cancelCode(context, alarmManager, it) }
        }

        val newCodes = mutableSetOf<String>()

        // 1. Daily summary
        val meta = database.appMetadataQueries.selectAllMetadata().executeAsList()
            .associate { it.key to it.value_ }
        val summaryEnabled = meta["settings.notifications.summary.enabled"]?.toBooleanStrictOrNull() ?: false
        val summaryTime = meta["settings.notifications.summary.time"]?.takeIf { it.isNotBlank() } ?: "08:00"
        if (summaryEnabled) {
            if (scheduleExactDaily(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = SUMMARY_REQUEST_CODE,
                    timeHhMm = summaryTime,
                    title = "MyOrbit Daily Summary",
                    body = "Check today's scheduled habits and tasks.",
                )
            ) {
                newCodes.add(SUMMARY_REQUEST_CODE.toString())
            }
        }

        // 2. Active incomplete tasks with dueTime
        val tasks = database.taskQueries.selectAllTasks().executeAsList()
        for (t in tasks) {
            val time = t.due_time?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            if (t.is_completed != 0L && t.recurrence_type == "NONE") continue
            val code = ("task:${t.id}".hashCode() and 0x7FFFFFFF).coerceAtLeast(5000)
            if (scheduleExactDaily(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = code,
                    timeHhMm = time,
                    title = "Task: ${t.title}",
                    body = "Reminder scheduled for $time",
                )
            ) {
                newCodes.add(code.toString())
            }
        }

        // 3. Active habits with reminderTime
        val habits = database.habitQueries.selectActiveHabits().executeAsList()
        for (h in habits) {
            val sched = database.habitQueries.selectSchedulesForHabit(h.id).executeAsList().firstOrNull()
            val time = sched?.reminder_time?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val code = ("habit:${h.id}".hashCode() and 0x7FFFFFFF).coerceAtLeast(5000)
            if (scheduleExactDaily(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = code,
                    timeHhMm = time,
                    title = "Habit: ${h.title}",
                    body = "Time for your habit ($time)",
                )
            ) {
                newCodes.add(code.toString())
            }
        }

        prefs.edit().putStringSet(KEY_CODES, newCodes).apply()
    }

    /**
     * Schedules an exact alarm for the next occurrence of [timeHhMm] (local time).
     * Uses `setExactAndAllowWhileIdle` when exact alarms are allowed, and safely
     * falls back to `setAndAllowWhileIdle` if denied by Android 12+ policy.
     */
    fun scheduleExactDaily(
        context: Context,
        alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager,
        requestCode: Int,
        timeHhMm: String,
        title: String,
        body: String,
        forceNextDay: Boolean = false,
    ): Boolean {
        val parts = timeHhMm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: return false
        val minute = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: return false

        val intent = Intent(context, DailySummaryReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_TIME_HH_MM, timeHhMm)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        return try {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    pendingIntent,
                )
            }
            true
        } catch (_: SecurityException) {
            // Safe fallback if exact alarm permission is revoked at runtime
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                pendingIntent,
            )
            true
        }
    }

    private fun cancelCode(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, DailySummaryReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pendingIntent)
    }
}

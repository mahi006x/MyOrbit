package com.myorbit.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

actual fun getCurrentDateTimeInfo(): CurrentDateTimeInfo {
    val calendar = Calendar.getInstance()
    val locale = Locale.getDefault()
    val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", locale)
    val timeFormat = SimpleDateFormat("h:mm a", locale)

    return CurrentDateTimeInfo(
        greeting = greetingForHour(calendar.get(Calendar.HOUR_OF_DAY)),
        formattedDate = dateFormat.format(calendar.time),
        formattedTime = timeFormat.format(calendar.time),
    )
}

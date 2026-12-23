package com.myorbit.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

actual fun getCurrentDateTimeInfo(): CurrentDateTimeInfo {
    val calendar = Calendar.getInstance()
    val locale = Locale.getDefault()
    val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", locale)
    val timeFormat = SimpleDateFormat("h:mm a", locale)

    val isoDate = formatIsoDate(
        year = calendar.get(Calendar.YEAR),
        monthOneBased = calendar.get(Calendar.MONTH) + 1,
        dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
    )

    return CurrentDateTimeInfo(
        greeting = greetingForHour(calendar.get(Calendar.HOUR_OF_DAY)),
        formattedDate = dateFormat.format(calendar.time),
        formattedTime = timeFormat.format(calendar.time),
        isoDate = isoDate,
    )
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

package com.myorbit.app.util

data class CurrentDateTimeInfo(
    val greeting: String,
    val formattedDate: String,
    val formattedTime: String,
    val isoDate: String,
)

fun greetingForHour(hourOfDay: Int): String = when (hourOfDay) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}

/**
 * Formats a calendar date as a locale-independent ISO-8601 string (`YYYY-MM-DD`).
 * Uses ASCII digit padding so output is unaffected by device locale numerals.
 */
fun formatIsoDate(year: Int, monthOneBased: Int, dayOfMonth: Int): String {
    val y = year.toString().padStart(4, '0')
    val m = monthOneBased.toString().padStart(2, '0')
    val d = dayOfMonth.toString().padStart(2, '0')
    return "$y-$m-$d"
}

expect fun getCurrentDateTimeInfo(): CurrentDateTimeInfo

/**
 * Returns the current epoch timestamp in milliseconds using the platform clock.
 */
expect fun currentTimeMillis(): Long

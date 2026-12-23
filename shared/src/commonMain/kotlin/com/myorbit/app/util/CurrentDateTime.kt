package com.myorbit.app.util

data class CurrentDateTimeInfo(
    val greeting: String,
    val formattedDate: String,
    val formattedTime: String,
)

fun greetingForHour(hourOfDay: Int): String = when (hourOfDay) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}

expect fun getCurrentDateTimeInfo(): CurrentDateTimeInfo

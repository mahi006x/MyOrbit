package com.myorbit.app.ui.habits.statistics

import com.myorbit.app.util.formatIsoDate

/**
 * Pure Kotlin Multiplatform Gregorian calendar date (`yyyy-MM-dd`).
 *
 * Uses Howard Hinnant's exact civil-date / epoch-day conversion algorithms so all
 * arithmetic (leap years, month/year boundaries, Monday-based ISO weekdays) works
 * identically on Android and JVM Desktop with zero external dependencies.
 */
data class IsoDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<IsoDate> {

    init {
        require(month in 1..12) { "Invalid month ($month) in date $year-$month-$day" }
        val maxDay = daysInMonth(year, month)
        require(day in 1..maxDay) { "Invalid day ($day) for $year-${month.toString().padStart(2, '0')}" }
    }

    override fun compareTo(other: IsoDate): Int =
        compareValuesBy(this, other, IsoDate::year, IsoDate::month, IsoDate::day)

    fun toEpochDay(): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0L) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val mp = month.toLong() + if (month > 2) -3L else 9L
        val doy = (153L * mp + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146_097L + doe - 719_468L
    }

    fun plusDays(days: Long): IsoDate = fromEpochDay(toEpochDay() + days)

    fun minusDays(days: Long): IsoDate = fromEpochDay(toEpochDay() - days)

    /**
     * Returns ISO-8601 weekday number matching `HabitSchedule.daysOfWeek`:
     * `1` = Monday, `2` = Tuesday, ..., `7` = Sunday.
     */
    fun dayOfWeekIso(): Int {
        // 1970-01-01 (epochDay 0) was Thursday (4).
        val zeroBased = (((toEpochDay() + 3L) % 7L) + 7L) % 7L
        return (zeroBased + 1L).toInt()
    }

    /**
     * Returns the Monday starting this date's ISO calendar week.
     */
    fun startOfWeekMonday(): IsoDate = minusDays((dayOfWeekIso() - 1).toLong())

    fun toIsoString(): String = formatIsoDate(year, month, day)

    override fun toString(): String = toIsoString()

    companion object {
        private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

        fun parse(value: String): IsoDate {
            require(ISO_DATE_REGEX.matches(value)) {
                "Date must use strict yyyy-MM-dd format, got: $value"
            }
            val year = value.substring(0, 4).toInt()
            val month = value.substring(5, 7).toInt()
            val day = value.substring(8, 10).toInt()
            return IsoDate(year, month, day)
        }

        fun fromEpochDay(epochDay: Long): IsoDate {
            val z = epochDay + 719_468L
            val era = (if (z >= 0L) z else z - 146_096L) / 146_097L
            val doe = z - era * 146_097L
            val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
            val y = yoe + era * 400L
            val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
            val mp = (5L * doy + 2L) / 153L
            val d = doy - (153L * mp + 2L) / 5L + 1L
            val m = mp + if (mp < 10L) 3L else -9L
            val finalYear = y + if (m <= 2L) 1L else 0L
            return IsoDate(finalYear.toInt(), m.toInt(), d.toInt())
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 0
        }
    }
}

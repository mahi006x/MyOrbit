package com.myorbit.app.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitPill
import kotlin.math.roundToInt

@Composable
fun HabitCalendarSection(
    displayYear: Int,
    displayMonth: Int,
    today: IsoDate,
    selectedDate: IsoDate,
    monthDays: List<HabitCalendarDay>,
    scheduledEntries: List<CalendarScheduledHabitEntry>,
    weeklyProgress: List<CalendarWeeklyHabitProgress>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (IsoDate) -> Unit,
    onHabitClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val firstOfMonth = IsoDate(displayYear, displayMonth, 1)
    val leadingBlanks = firstOfMonth.dayOfWeekIso() - 1
    val totalCells = ((leadingBlanks + monthDays.size + 6) / 7) * 7

    val selectedCompleted = scheduledEntries.count { it.isCompleted }
    val selectedPercent = if (scheduledEntries.isEmpty()) {
        null
    } else {
        (selectedCompleted.toDouble() / scheduledEntries.size * 100.0).roundToInt()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OrbitCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevMonth) {
                    Text("‹", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                }
                Text(
                    text = "${calendarMonthName(displayMonth)} $displayYear",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                IconButton(onClick = onNextMonth) {
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.mutedText,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            for (week in 0 until totalCells / 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    for (dow in 0..6) {
                        val dayIndex = week * 7 + dow - leadingBlanks
                        if (dayIndex in monthDays.indices) {
                            val cell = monthDays[dayIndex]
                            val isSelected = cell.date == selectedDate
                            val isToday = cell.date == today
                            val dotColor = when (cell.status) {
                                CalendarDayStatus.COMPLETED -> colors.success
                                CalendarDayStatus.PARTIAL -> colors.warning
                                CalendarDayStatus.MISSED -> colors.error
                                CalendarDayStatus.SCHEDULED_TODAY -> colors.primaryAccent
                                CalendarDayStatus.FUTURE -> colors.mutedText.copy(alpha = 0.4f)
                                CalendarDayStatus.UNSCHEDULED -> Color.Transparent
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> colors.primaryAccent
                                            isToday -> colors.accentSubtle
                                            else -> Color.Transparent
                                        },
                                    )
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(1.dp, colors.primaryAccent, RoundedCornerShape(10.dp))
                                        } else Modifier,
                                    )
                                    .clickable { onSelectDate(cell.date) }
                                    .padding(vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = cell.date.day.toString(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = when {
                                        isSelected -> colors.onAccent
                                        cell.status == CalendarDayStatus.UNSCHEDULED -> colors.mutedText
                                        else -> colors.primaryText
                                    },
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected && cell.status != CalendarDayStatus.UNSCHEDULED) colors.onAccent else dotColor),
                                )
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f).height(42.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.divider)
            Spacer(Modifier.height(10.dp))

            // Compact legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                LegendDot("Done", colors.success)
                LegendDot("Partial", colors.warning)
                LegendDot("Missed", colors.error)
                LegendDot("Scheduled", colors.primaryAccent)
            }
        }

        // Selected date habits card
        OrbitCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDate.toIsoString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = if (scheduledEntries.isEmpty()) {
                            "No daily habits scheduled for this date."
                        } else {
                            "$selectedCompleted / ${scheduledEntries.size} completed"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
                OrbitPill(
                    text = selectedPercent?.let { "$it%" } ?: "—",
                    containerColor = colors.accentSubtle,
                    contentColor = colors.primaryAccent,
                )
            }

            if (scheduledEntries.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                scheduledEntries.forEachIndexed { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onHabitClick(entry.habit.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.habit.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.habit.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                            )
                        }
                        val statusColor = when {
                            entry.isCompleted -> colors.success
                            selectedDate > today -> colors.mutedText
                            selectedDate == today -> colors.primaryAccent
                            else -> colors.error
                        }
                        val statusLabel = when {
                            entry.isCompleted -> if (entry.habit.isAvoidance) "Avoided" else "Done"
                            selectedDate > today -> "Scheduled"
                            selectedDate == today -> "Pending"
                            else -> "Missed"
                        }
                        OrbitPill(
                            text = statusLabel,
                            containerColor = statusColor.copy(alpha = 0.16f),
                            contentColor = statusColor,
                        )
                    }
                    if (index < scheduledEntries.lastIndex) {
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }

        // Separate weekly target progress for TIMES_PER_WEEK habits
        if (weeklyProgress.isNotEmpty()) {
            OrbitCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Weekly Targets",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                Text(
                    text = "Progress for the week containing ${selectedDate.toIsoString()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText,
                )
                Spacer(Modifier.height(10.dp))
                weeklyProgress.forEachIndexed { index, wp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onHabitClick(wp.habit.id) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wp.habit.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.primaryText,
                            )
                            Text(
                                text = "${wp.weeklyCompleted} / ${wp.weeklyTarget} this week",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                            )
                        }
                        OrbitPill(
                            text = "${wp.progressPercent.roundToInt()}%",
                            containerColor = if (wp.weeklyCompleted >= wp.weeklyTarget) colors.successContainer else colors.elevatedSurface,
                            contentColor = if (wp.weeklyCompleted >= wp.weeklyTarget) colors.success else colors.secondaryText,
                        )
                    }
                    if (index < weeklyProgress.lastIndex) {
                        HorizontalDivider(color = colors.divider)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val colors = MyOrbitThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedText,
        )
    }
}

private fun calendarMonthName(month: Int): String = when (month) {
    1 -> "January"
    2 -> "February"
    3 -> "March"
    4 -> "April"
    5 -> "May"
    6 -> "June"
    7 -> "July"
    8 -> "August"
    9 -> "September"
    10 -> "October"
    11 -> "November"
    12 -> "December"
    else -> ""
}

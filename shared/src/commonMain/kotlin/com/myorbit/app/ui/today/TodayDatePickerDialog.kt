package com.myorbit.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.theme.MyOrbitThemeTokens

/**
 * Pure Kotlin Multiplatform monthly calendar date picker dialog.
 * Works identically on Android and Windows Desktop with zero platform dependencies.
 */
@Composable
fun TodayDatePickerDialog(
    selectedIsoDate: String,
    todayIsoDate: String,
    onSelectDate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val selected = remember(selectedIsoDate) { runCatching { IsoDate.parse(selectedIsoDate) }.getOrNull() }
    val today = remember(todayIsoDate) { runCatching { IsoDate.parse(todayIsoDate) }.getOrNull() }
    val initialMonth = selected ?: today ?: return

    var displayYear by remember { mutableStateOf(initialMonth.year) }
    var displayMonth by remember { mutableStateOf(initialMonth.month) }

    val firstOfMonth = IsoDate(displayYear, displayMonth, 1)
    val leadingBlanks = firstOfMonth.dayOfWeekIso() - 1
    val daysInMonth = IsoDate.daysInMonth(displayYear, displayMonth)
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 380.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.cardBackground,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 1) {
                                displayYear--
                                displayMonth = 12
                            } else {
                                displayMonth--
                            }
                        },
                    ) {
                        Text("‹", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                    }
                    Text(
                        text = "${monthName(displayMonth)} $displayYear",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    IconButton(
                        onClick = {
                            if (displayMonth == 12) {
                                displayYear++
                                displayMonth = 1
                            } else {
                                displayMonth++
                            }
                        },
                    ) {
                        Text("›", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
                    }
                }

                HorizontalDivider(color = colors.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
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

                    Spacer(Modifier.height(2.dp))

                    for (week in 0 until totalCells / 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            for (dow in 0..6) {
                                val cellIndex = week * 7 + dow
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = IsoDate(displayYear, displayMonth, dayNum)
                                    val isSelected = cellDate == selected
                                    val isToday = cellDate == today

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(2.dp)
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> colors.primaryAccent
                                                    isToday -> colors.accentSubtle
                                                    else -> Color.Transparent
                                                },
                                            )
                                            .clickable { onSelectDate(cellDate.toIsoString()) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = when {
                                                isSelected -> colors.onAccent
                                                isToday -> colors.primaryAccent
                                                else -> colors.primaryText
                                            },
                                        )
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f).size(38.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = { onSelectDate(todayIsoDate) },
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent),
                    ) {
                        Text("Today")
                    }
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

private fun monthName(month: Int): String = when (month) {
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

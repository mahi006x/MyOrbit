package com.myorbit.app.ui.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.ui.habits.model.HabitStatisticsDialogState
import com.myorbit.app.ui.habits.statistics.HabitDailyStatistics
import com.myorbit.app.ui.habits.statistics.HabitStatistics
import com.myorbit.app.ui.habits.statistics.HabitWeeklyStatistics
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitPill
import kotlin.math.roundToInt

@Composable
fun HabitStatisticsDialog(
    state: HabitStatisticsDialogState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    if (!state.isVisible) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.cardBackground,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Habit Statistics",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = state.habitTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (state.isAvoidance) {
                            OrbitPill(
                                text = "Avoidance",
                                containerColor = colors.warningContainer,
                                contentColor = colors.warning,
                            )
                        }
                    }
                    val metaParts = buildList {
                        add(state.habitType.displayName())
                        state.unit?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryAccent,
                    )
                }

                HorizontalDivider(color = colors.divider)

                // Body
                when {
                    state.isLoading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.primaryAccent,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Calculating statistics...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.secondaryText,
                            )
                        }
                    }

                    state.errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = colors.errorContainer,
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.error,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                            FilledTonalButton(onClick = onRetry) {
                                Text("Retry")
                            }
                        }
                    }

                    state.statistics == null -> {
                        Text(
                            text = "No statistics available yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(20.dp),
                        )
                    }

                    else -> {
                        StatisticsContent(
                            statistics = state.statistics,
                            isAvoidance = state.isAvoidance,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                        )
                    }
                }

                HorizontalDivider(color = colors.divider)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent),
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsContent(
    statistics: HabitStatistics,
    isAvoidance: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val successLabel = if (isAvoidance) "Avoided" else "Successful"
    val unsuccessfulLabel = if (isAvoidance) "Slips" else "Unsuccessful"
    val rateText = formatPercentOrDash(statistics.completionRatePercent)

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Overall Summary",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = "Completion rate",
                value = rateText,
                valueColor = colors.primaryAccent,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Recorded days",
                value = statistics.totalRecordedDays.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = successLabel,
                value = statistics.totalSuccessfulCompletions.toString(),
                valueColor = colors.success,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = unsuccessfulLabel,
                value = statistics.totalUnsuccessfulCompletions.toString(),
                valueColor = if (statistics.totalUnsuccessfulCompletions > 0) colors.error else colors.primaryText,
                modifier = Modifier.weight(1f),
            )
        }

        if (statistics.completionRatePercent == null) {
            Text(
                text = "Not enough eligible data yet to compute a completion rate.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }

        statistics.daily?.let { daily ->
            DailyStatisticsSection(daily = daily, isAvoidance = isAvoidance)
        }

        statistics.weekly?.let { weekly ->
            WeeklyStatisticsSection(weekly = weekly)
        }

        statistics.pauseHistoryNote?.let { note ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = colors.accentSubtle,
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun DailyStatisticsSection(
    daily: HabitDailyStatistics,
    isAvoidance: Boolean,
) {
    val colors = MyOrbitThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = colors.divider)
        Text(
            text = "Daily Schedule & Streaks",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = "Current streak",
                value = "${daily.currentStreak}d",
                valueColor = colors.primaryAccent,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Longest streak",
                value = "${daily.longestStreak}d",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = "Eligible days",
                value = daily.eligibleScheduledDays.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = if (isAvoidance) "Avoided days" else "Completed days",
                value = daily.successfulScheduledDays.toString(),
                valueColor = colors.success,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Missed days",
                value = daily.missedScheduledDays.toString(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeeklyStatisticsSection(
    weekly: HabitWeeklyStatistics,
) {
    val colors = MyOrbitThemeTokens.colors
    val rawProgressPercent = weekly.currentWeekProgressPercent
    val progressLabel = formatPercentOrDash(rawProgressPercent)
    // Clamp ONLY the visual progress fraction; raw percentage text remains uncapped.
    val clampedFraction = rawProgressPercent?.let { (it / 100.0).toFloat().coerceIn(0f, 1f) } ?: 0f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalDivider(color = colors.divider)
        Text(
            text = "Weekly Target (${weekly.weeklyTarget} / week)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = colors.elevatedSurface,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "This week (${weekly.currentWeekStart})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                    )
                    Text(
                        text = "${weekly.currentWeekSuccesses}/${weekly.weeklyTarget} ($progressLabel)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryAccent,
                    )
                }
                LinearProgressIndicator(
                    progress = { clampedFraction },
                    color = colors.primaryAccent,
                    trackColor = colors.cardBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricTile(
                label = "Weekly streak",
                value = "${weekly.currentWeeklyStreak}w",
                valueColor = colors.primaryAccent,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Longest streak",
                value = "${weekly.longestWeeklyStreak}w",
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Weeks met",
                value = "${weekly.completedWeeks}/${weekly.evaluatedWeeks}",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MyOrbitThemeTokens.colors.primaryText,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = colors.elevatedSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
    }
}

private fun formatPercentOrDash(value: Double?): String {
    if (value == null || !value.isFinite()) return "—"
    val rounded = value.roundToInt()
    return "$rounded%"
}

private fun HabitType.displayName(): String = when (this) {
    HabitType.BOOLEAN -> "Yes / No"
    HabitType.NUMERIC -> "Numeric"
    HabitType.COUNT -> "Count"
    HabitType.DURATION -> "Duration"
}

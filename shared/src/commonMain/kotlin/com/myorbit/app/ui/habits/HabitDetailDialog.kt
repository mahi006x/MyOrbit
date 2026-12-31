package com.myorbit.app.ui.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill

/**
 * Rich habit detail dialog displaying description, category, schedule,
 * current & best streak, recent completion history, and Edit / Archive actions.
 */
@Composable
fun HabitDetailDialog(
    habit: Habit,
    summary: HabitCardSummary?,
    recentCompletions: List<HabitCompletion>,
    onEdit: () -> Unit,
    onArchiveOrResume: () -> Unit,
    onOpenStatistics: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val badgeColor = if (habit.isAvoidance) colors.warning else OrbitCategoryColors.forCategory(habit.category)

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OrbitIconBadge(
                        icon = if (habit.isAvoidance) MyOrbitIcons.Target else MyOrbitIcons.Flame,
                        tint = badgeColor,
                        contentDescription = habit.title,
                        size = 46.dp,
                        iconSize = 22.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryText,
                        )
                        Text(
                            text = buildString {
                                append(habit.category)
                                if (summary != null) {
                                    append(" · ")
                                    append(summary.scheduleLabel)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                }

                HorizontalDivider(color = colors.divider)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (habit.description.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Description", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                            Text(habit.description, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                        }
                    }

                    if (summary != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DetailStatBox(
                                label = "Current Streak",
                                value = "${summary.currentStreak}d",
                                modifier = Modifier.weight(1f),
                            )
                            DetailStatBox(
                                label = "Best Streak",
                                value = "${summary.bestStreak}d",
                                modifier = Modifier.weight(1f),
                            )
                            DetailStatBox(
                                label = "This Week",
                                value = "${summary.weeklyCompleted}/${summary.weeklyTarget}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recent History",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText,
                            )
                            TextButton(onClick = onOpenStatistics) {
                                Text("Full Stats →", color = colors.primaryAccent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (recentCompletions.isEmpty()) {
                            Text(
                                text = "No completion logs yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedText,
                            )
                        } else {
                            recentCompletions.take(10).forEachIndexed { index, log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = log.date,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.primaryText,
                                    )
                                    val label = when {
                                        habit.isAvoidance && log.isCompleted -> "Avoided"
                                        habit.isAvoidance -> "Slip"
                                        log.isCompleted -> "Completed"
                                        else -> "Logged"
                                    }
                                    val pillColor = if (log.isCompleted) colors.success else colors.error
                                    OrbitPill(
                                        text = label,
                                        containerColor = pillColor.copy(alpha = 0.16f),
                                        contentColor = pillColor,
                                    )
                                }
                                if (index < recentCompletions.take(10).lastIndex) {
                                    HorizontalDivider(color = colors.divider)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.divider)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onArchiveOrResume,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (habit.status == HabitStatus.ARCHIVED) colors.success else colors.warning,
                        ),
                    ) {
                        Text(if (habit.status == HabitStatus.ARCHIVED) "Restore" else "Archive")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = onDismiss,
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
                        ) {
                            Text("Close")
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = onEdit,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = colors.onAccent,
                            ),
                        ) {
                            Text("Edit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.elevatedSurface,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedText,
            )
        }
    }
}

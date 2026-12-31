package com.myorbit.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.HabitType
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.model.TaskRecurrence
import com.myorbit.app.ui.habits.TodayStatusKind
import com.myorbit.app.ui.habits.formatHabitTargetSummary
import com.myorbit.app.ui.habits.resolveTodayStatusBadge
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill
import com.myorbit.app.ui.today.TodayHabitItem
import com.myorbit.app.ui.today.TodayTaskItem
import com.myorbit.app.util.CurrentDateTimeInfo
import kotlin.math.roundToInt

@Composable
fun TodayHeader(
    dateTimeInfo: CurrentDateTimeInfo,
    selectedIsoDate: String,
    isViewingToday: Boolean,
    isDarkTheme: Boolean,
    onOpenDatePicker: () -> Unit,
    onGoToToday: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val subtitle = remember(selectedIsoDate, isViewingToday, dateTimeInfo.formattedDate) {
        if (isViewingToday) {
            dateTimeInfo.formattedDate
        } else {
            formatReadableIsoDate(selectedIsoDate)
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
                if (!isViewingToday) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accentSubtle,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onGoToToday),
                    ) {
                        Text(
                            text = "Jump to Today",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primaryAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isViewingToday) dateTimeInfo.greeting else "Viewing selected date",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.secondaryText,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderIconAction(
                icon = MyOrbitIcons.Plan,
                contentDescription = "Pick date",
                tint = if (!isViewingToday) colors.primaryAccent else colors.secondaryText,
                onClick = onOpenDatePicker,
            )
            HeaderIconAction(
                icon = if (isDarkTheme) MyOrbitIcons.Sun else MyOrbitIcons.Moon,
                contentDescription = if (isDarkTheme) "Switch to light theme" else "Switch to dark theme",
                tint = if (isDarkTheme) colors.warning else colors.primaryAccent,
                onClick = onToggleTheme,
            )
        }
    }
}

@Composable
private fun HeaderIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = MyOrbitThemeTokens.colors.secondaryText,
    onClick: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.cardBackground,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Horizontal 7-day selector with previous/next day stepping and pink selected pill.
 */
@Composable
fun TodayDateSelector(
    todayIsoDate: String,
    selectedIsoDate: String,
    onSelectDate: (String) -> Unit,
    onStepDate: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val dates = remember(selectedIsoDate, todayIsoDate) {
        val center = runCatching { IsoDate.parse(selectedIsoDate) }.getOrNull()
            ?: runCatching { IsoDate.parse(todayIsoDate) }.getOrNull()
        if (center == null) emptyList()
        else (-3L..3L).map { offset -> center.plusDays(offset) }
    }

    if (dates.isEmpty()) return

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(
            onClick = { onStepDate(-1L) },
            modifier = Modifier.size(30.dp),
        ) {
            Text(
                text = "‹",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.secondaryText,
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            dates.forEach { date ->
                val iso = date.toIsoString()
                val isSelected = iso == selectedIsoDate
                val isToday = iso == todayIsoDate
                val bg by animateColorAsState(
                    targetValue = if (isSelected) colors.primaryAccent else colors.cardBackground,
                    animationSpec = tween(durationMillis = 180),
                    label = "DateStripBg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent else colors.primaryText,
                    animationSpec = tween(durationMillis = 180),
                    label = "DateStripText",
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent.copy(alpha = 0.88f) else colors.mutedText,
                    animationSpec = tween(durationMillis = 180),
                    label = "DateStripLabel",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .clickable { onSelectDate(iso) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = shortWeekday(date.dayOfWeekIso()),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        maxLines = 1,
                    )
                    Text(
                        text = date.day.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isToday && isSelected -> colors.onAccent
                                    isToday -> colors.primaryAccent
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }

        IconButton(
            onClick = { onStepDate(1L) },
            modifier = Modifier.size(30.dp),
        ) {
            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
fun DailyProgressCard(
    overallProgressPercent: Double?,
    completedHabits: Int,
    totalHabits: Int,
    completedTasks: Int,
    totalTasks: Int,
    hasApplicableItems: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val targetFraction = if (overallProgressPercent == null) {
        0f
    } else {
        (overallProgressPercent.coerceIn(0.0, 100.0) / 100.0).toFloat()
    }
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 360f,
        animationSpec = tween(durationMillis = 600),
        label = "DailyProgressSweep",
    )
    val percentLabel = overallProgressPercent?.roundToInt()?.let { "$it%" } ?: "—"

    val trackColor = colors.elevatedSurface
    val arcColor = colors.primaryAccent

    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(96.dp)) {
                    val strokeWidth = 10.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    if (animatedSweep > 0f) {
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = percentLabel,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = if (hasApplicableItems) "done" else "no items",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Daily Progress",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                if (hasApplicableItems) {
                    val remaining = (totalHabits + totalTasks) - (completedHabits + completedTasks)
                    Text(
                        text = if (remaining == 0) {
                            "All scheduled items completed for this day."
                        } else {
                            "$remaining item${if (remaining == 1) "" else "s"} remaining to finish this day."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                } else {
                    Text(
                        text = "No scheduled habits or tasks for this date yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Habits: $completedHabits / $totalHabits completed",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (totalHabits > 0) colors.primaryAccent else colors.mutedText,
                    maxLines = 1,
                )
                Text(
                    text = if (totalTasks > 0) {
                        "Tasks: $completedTasks / $totalTasks completed"
                    } else {
                        "Tasks: 0 / 0 planned"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (totalTasks > 0) colors.secondaryText else colors.mutedText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun TodayHabitsSection(
    habits: List<TodayHabitItem>,
    completedCount: Int,
    onQuickAction: (TodayHabitItem) -> Unit,
    onOpenLog: (TodayHabitItem) -> Unit,
    onOpenTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors

    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Today's Habits",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            if (habits.isNotEmpty()) {
                OrbitPill(
                    text = "$completedCount/${habits.size}",
                    containerColor = colors.accentSubtle,
                    contentColor = colors.primaryAccent,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (habits.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "No habits scheduled for this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                )
                TextButton(
                    onClick = onOpenTrack,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Manage habits in Track →",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryAccent,
                    )
                }
            }
        } else {
            habits.forEachIndexed { index, item ->
                TodayHabitRow(
                    item = item,
                    onQuickAction = { onQuickAction(item) },
                    onOpenLog = { onOpenLog(item) },
                )
                if (index < habits.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.divider,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayHabitRow(
    item: TodayHabitItem,
    onQuickAction: () -> Unit,
    onOpenLog: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val ui = item.uiItem
    val badge = resolveTodayStatusBadge(ui)
    val badgeColor = when (badge.kind) {
        TodayStatusKind.SUCCESS -> colors.success
        TodayStatusKind.IN_PROGRESS -> colors.warning
        TodayStatusKind.SLIP_LOGGED -> colors.error
        TodayStatusKind.NOT_LOGGED -> colors.mutedText
    }
    val isBooleanPositive = ui.type == HabitType.BOOLEAN && !ui.isAvoidance

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenLog)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isBooleanPositive) {
            Checkbox(
                checked = ui.isCompletedToday,
                onCheckedChange = { onQuickAction() },
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.primaryAccent,
                    uncheckedColor = colors.mutedText,
                    checkmarkColor = colors.onAccent,
                ),
            )
        } else {
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        when (badge.kind) {
                            TodayStatusKind.SUCCESS -> colors.successContainer
                            TodayStatusKind.SLIP_LOGGED -> colors.errorContainer
                            TodayStatusKind.IN_PROGRESS -> colors.warningContainer
                            TodayStatusKind.NOT_LOGGED -> colors.elevatedSurface
                        },
                    )
                    .clickable(onClick = onOpenLog),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (ui.isAvoidance) MyOrbitIcons.Target else MyOrbitIcons.Flame,
                    contentDescription = "Log habit",
                    tint = badgeColor,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = ui.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (ui.isCompletedToday && !ui.isAvoidance) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                ),
                color = if (ui.isCompletedToday && !ui.isAvoidance) colors.mutedText else colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                )
                Text(
                    text = "${formatHabitTargetSummary(ui)} · ${badge.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TextButton(
            onClick = onOpenLog,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = if (ui.hasTodayLog) "Edit" else "Log",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryAccent,
            )
        }
    }
}

@Composable
fun WeeklyTargetsCard(
    habits: List<TodayHabitItem>,
    onOpenLog: (TodayHabitItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Weekly Targets",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            OrbitPill(
                text = "Not in daily %",
                containerColor = colors.elevatedSurface,
                contentColor = colors.secondaryText,
            )
        }
        Spacer(Modifier.height(6.dp))
        habits.forEachIndexed { index, item ->
            val targetPerWeek = item.schedule?.timesPerWeek ?: 1
            val badge = resolveTodayStatusBadge(item.uiItem)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLog(item) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.uiItem.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${targetPerWeek}x per week · ${badge.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                    )
                }
                Text(
                    text = if (item.hasLogOnDate) "Edit" else "Log",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primaryAccent,
                )
            }
            if (index < habits.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.divider,
                )
            }
        }
    }
}

@Composable
fun TodayTasksSection(
    tasks: List<TodayTaskItem>,
    completedCount: Int,
    onToggleTask: (TodayTaskItem) -> Unit,
    onEditTask: (TodayTaskItem) -> Unit,
    onAddTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Today's Tasks",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                if (tasks.isNotEmpty()) {
                    OrbitPill(
                        text = "$completedCount/${tasks.size}",
                        containerColor = colors.accentSubtle,
                        contentColor = colors.primaryAccent,
                    )
                }
            }
            TextButton(
                onClick = onAddTask,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryAccent,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (tasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Nothing planned for this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                )
                TextButton(
                    onClick = onAddTask,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Add a task →",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryAccent,
                    )
                }
            }
        } else {
            tasks.forEachIndexed { index, item ->
                TodayTaskRow(
                    item = item,
                    onToggle = { onToggleTask(item) },
                    onEdit = { onEditTask(item) },
                )
                if (index < tasks.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.divider,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayTaskRow(
    item: TodayTaskItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val priorityColor = when (item.priority) {
        TaskPriority.HIGH -> colors.error
        TaskPriority.MEDIUM -> colors.warning
        TaskPriority.LOW -> colors.success
    }
    val metaParts = buildList {
        item.dueTime?.takeIf { it.isNotBlank() }?.let { add(it) }
        add(item.category)
        if (item.recurrence != TaskRecurrence.NONE) add(item.recurrence.label)
    }.joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.isCompletedOnDate,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = colors.primaryAccent,
                uncheckedColor = colors.mutedText,
                checkmarkColor = colors.onAccent,
            ),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (item.isCompletedOnDate) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (item.isCompletedOnDate) colors.mutedText else colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(priorityColor),
                )
                Text(
                    text = metaParts,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(
            onClick = onEdit,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = "Edit",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
            )
        }
    }
}

private fun shortWeekday(isoDay: Int): String = when (isoDay) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    7 -> "Sun"
    else -> ""
}

private fun formatReadableIsoDate(isoDate: String): String {
    val parsed = runCatching { IsoDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val weekday = when (parsed.dayOfWeekIso()) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> ""
    }
    val month = when (parsed.month) {
        1 -> "Jan"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Apr"
        5 -> "May"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Aug"
        9 -> "Sep"
        10 -> "Oct"
        11 -> "Nov"
        12 -> "Dec"
        else -> ""
    }
    return "$weekday, $month ${parsed.day}, ${parsed.year}"
}

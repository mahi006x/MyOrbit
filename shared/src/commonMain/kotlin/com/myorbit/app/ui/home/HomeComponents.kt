package com.myorbit.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.navigation.MyOrbitDestination
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill
import com.myorbit.app.ui.theme.OrbitSectionHeader
import com.myorbit.app.util.CurrentDateTimeInfo

@Composable
fun HomeHeader(
    dateTimeInfo: CurrentDateTimeInfo,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenTrack: () -> Unit,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Today",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = dateTimeInfo.greeting,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.secondaryText,
                maxLines = 1,
            )
            Text(
                text = dateTimeInfo.formattedDate,
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderIconAction(
                icon = MyOrbitIcons.Filter,
                contentDescription = "Open habits",
                onClick = onOpenTrack,
            )
            HeaderIconAction(
                icon = MyOrbitIcons.Plan,
                contentDescription = "Open plan",
                onClick = onOpenPlan,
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

@Composable
fun TodayDateStrip(
    todayIsoDate: String,
    selectedIsoDate: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val dates = remember(todayIsoDate) {
        val center = runCatching { IsoDate.parse(todayIsoDate) }.getOrNull()
        if (center == null) emptyList()
        else (-3L..3L).map { offset -> center.plusDays(offset) }
    }

    if (dates.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                targetValue = if (isSelected) colors.onAccent.copy(alpha = 0.85f) else colors.mutedText,
                animationSpec = tween(durationMillis = 180),
                label = "DateStripLabel",
            )

            Column(
                modifier = Modifier
                    .width(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .clickable { onSelectDate(iso) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = shortWeekday(date.dayOfWeekIso()),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    maxLines = 1,
                )
                Text(
                    text = date.day.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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

@Composable
fun DemoDataBadge(
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitPill(
        text = "Demo summary · Live date & local habits in Track",
        containerColor = colors.warningContainer,
        contentColor = colors.warning,
        modifier = modifier,
    )
}

@Composable
fun DailyProgressCard(
    progressPercent: Int,
    habitsSummary: String,
    tasksSummary: String,
    studyHours: String,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val clampedProgress = (progressPercent.coerceIn(0, 100)) / 100f
    val animatedSweep by animateFloatAsState(
        targetValue = clampedProgress * 360f,
        animationSpec = tween(durationMillis = 700),
        label = "DailyProgressSweep",
    )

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
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = "done",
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
                Text(
                    text = "Stay focused today. Complete 2 more items to keep your momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$habitsSummary habits · $tasksSummary tasks · $studyHours",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primaryAccent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun DailyStatsRow(
    habitsCompleted: Int,
    habitsTotal: Int,
    tasksCompleted: Int,
    tasksTotal: Int,
    studyHours: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatCard(
            label = "Habits",
            value = "$habitsCompleted/$habitsTotal",
            icon = MyOrbitIcons.Flame,
            accentColor = OrbitCategoryColors.Art,
            modifier = Modifier.weight(1f),
        )
        StatCard(
            label = "Tasks",
            value = "$tasksCompleted/$tasksTotal",
            icon = MyOrbitIcons.CheckSquare,
            accentColor = OrbitCategoryColors.Work,
            modifier = Modifier.weight(1f),
        )
        StatCard(
            label = "Study",
            value = studyHours,
            icon = MyOrbitIcons.Clock,
            accentColor = OrbitCategoryColors.Study,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
    ) {
        OrbitIconBadge(
            icon = icon,
            tint = accentColor,
            contentDescription = label,
            size = 36.dp,
            iconSize = 18.dp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.primaryText,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
            maxLines = 1,
        )
    }
}

@Composable
fun PriorityChecklistCard(
    priorities: List<PriorityItem>,
    onTogglePriority: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val completedCount = priorities.count { it.isCompleted }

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
                text = "Today's Activities",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            OrbitPill(
                text = "$completedCount/${priorities.size}",
                containerColor = colors.accentSubtle,
                contentColor = colors.primaryAccent,
            )
        }

        Spacer(Modifier.height(8.dp))

        priorities.forEachIndexed { index, item ->
            PriorityRow(
                item = item,
                onToggle = { onTogglePriority(item.id) },
            )
            if (index < priorities.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = colors.divider,
                )
            }
        }
    }
}

@Composable
private fun PriorityRow(
    item: PriorityItem,
    onToggle: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val categoryColor = OrbitCategoryColors.forCategory(item.category)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.isCompleted,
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
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (item.isCompleted) colors.mutedText else colors.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(categoryColor),
                )
                Text(
                    text = item.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
fun ModuleGridSection(
    modules: List<ModuleTile>,
    onModuleClick: (MyOrbitDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OrbitSectionHeader(
            title = "Categories & Modules",
            trailing = {
                Text(
                    text = "Tap to open",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText,
                )
            },
        )

        val rows = modules.chunked(3)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { module ->
                    ModuleCard(
                        module = module,
                        onClick = { onModuleClick(module.destination) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(
    module: ModuleTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val iconColor = OrbitCategoryColors.forCategory(module.title)

    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        OrbitIconBadge(
            icon = module.icon,
            tint = iconColor,
            contentDescription = module.title,
            size = 38.dp,
            iconSize = 19.dp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = module.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = module.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

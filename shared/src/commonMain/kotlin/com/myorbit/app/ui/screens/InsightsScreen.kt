package com.myorbit.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.TaskPriority
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.insights.CategoryTaskBreakdown
import com.myorbit.app.ui.insights.HabitInsightRow
import com.myorbit.app.ui.insights.InsightsDayPoint
import com.myorbit.app.ui.insights.InsightsRange
import com.myorbit.app.ui.insights.InsightsUiState
import com.myorbit.app.ui.insights.InsightsViewModel
import com.myorbit.app.ui.insights.PriorityTaskBreakdown
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill
import kotlin.math.roundToInt

@Composable
fun InsightsScreen(
    isExpandedWidth: Boolean,
    habitRepository: HabitRepository? = null,
    taskRepository: TaskRepository? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors

    val viewModel = remember(habitRepository, taskRepository) {
        if (habitRepository != null && taskRepository != null) {
            InsightsViewModel(habitRepository = habitRepository, taskRepository = taskRepository)
        } else {
            null
        }
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel?.clear() }
    }

    val fallbackState = remember { InsightsUiState(isLoading = false) }
    val uiState by (viewModel?.uiState?.collectAsState()
        ?: remember(fallbackState) { mutableStateOf(fallbackState) })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.primaryBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1020.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 20.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OrbitIconBadge(
                    icon = MyOrbitIcons.ChartCombined,
                    tint = colors.primaryAccent,
                    contentDescription = "Insights",
                    size = 46.dp,
                    iconSize = 23.dp,
                )
                Column {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = "Habit & task progress, streaks and breakdowns",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }

            // Range selector: Week (default) | Month | Year
            InsightsRangeSelector(
                selected = uiState.selectedRange,
                onSelect = { viewModel?.selectRange(it) },
            )

            val snapshot = uiState.snapshot
            when {
                uiState.isLoading -> {
                    OrbitCard(contentPadding = PaddingValues(32.dp)) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.primaryAccent, strokeWidth = 3.dp)
                        }
                    }
                }
                uiState.errorMessage != null -> {
                    OrbitCard(containerColor = colors.errorContainer, contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = uiState.errorMessage ?: "Unable to load insights.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error,
                        )
                    }
                }
                snapshot == null || !snapshot.hasAnyData -> {
                    OrbitCard(contentPadding = PaddingValues(28.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OrbitIconBadge(
                                icon = MyOrbitIcons.ChartCombined,
                                tint = colors.primaryAccent,
                                contentDescription = "No data",
                                size = 48.dp,
                                iconSize = 24.dp,
                            )
                            Text(
                                text = "No data for this range yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryText,
                            )
                            Text(
                                text = "Add habits or tasks and complete them to see real analytics here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }
                else -> {
                    // Summary cards
                    val overallLabel = snapshot.overallCompletionPercent?.roundToInt()?.let { "$it%" } ?: "—"
                    if (isExpandedWidth) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InsightStatCard("Overall", overallLabel, Modifier.weight(1f), accent = true)
                            InsightStatCard("Habits", "${snapshot.habitsCompleted}/${snapshot.habitsTotal}", Modifier.weight(1f))
                            InsightStatCard("Tasks", "${snapshot.tasksCompleted}/${snapshot.tasksTotal}", Modifier.weight(1f))
                            InsightStatCard("Current", "${snapshot.currentStreak}d", Modifier.weight(1f))
                            InsightStatCard("Best", "${snapshot.bestStreak}d", Modifier.weight(1f))
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InsightStatCard("Overall", overallLabel, Modifier.weight(1f), accent = true)
                            InsightStatCard("Habits", "${snapshot.habitsCompleted}/${snapshot.habitsTotal}", Modifier.weight(1f))
                            InsightStatCard("Tasks", "${snapshot.tasksCompleted}/${snapshot.tasksTotal}", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InsightStatCard("Current Streak", "${snapshot.currentStreak}d", Modifier.weight(1f))
                            InsightStatCard("Best Streak", "${snapshot.bestStreak}d", Modifier.weight(1f))
                        }
                    }

                    // Trend Chart + Heatmap
                    if (isExpandedWidth) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            CompletionTrendCard(snapshot.trendPoints, Modifier.weight(1f))
                            CalendarHeatmapCard(snapshot.heatmapDays, snapshot.range, Modifier.weight(1f))
                        }
                    } else {
                        CompletionTrendCard(snapshot.trendPoints)
                        CalendarHeatmapCard(snapshot.heatmapDays, snapshot.range)
                    }

                    // Per-habit breakdown
                    HabitBreakdownCard(snapshot.habitRows)

                    // Task breakdown by category and priority
                    if (isExpandedWidth) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            TaskCategoryCard(snapshot.tasksByCategory, Modifier.weight(1f))
                            TaskPriorityCard(snapshot.tasksByPriority, Modifier.weight(1f))
                        }
                    } else {
                        TaskCategoryCard(snapshot.tasksByCategory)
                        TaskPriorityCard(snapshot.tasksByPriority)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsRangeSelector(
    selected: InsightsRange,
    onSelect: (InsightsRange) -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardBackground)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        InsightsRange.entries.forEach { range ->
            val active = range == selected
            val bg by animateColorAsState(
                targetValue = if (active) colors.primaryAccent else Color.Transparent,
                animationSpec = tween(180),
                label = "InsightsRangeBg",
            )
            val fg by animateColorAsState(
                targetValue = if (active) colors.onAccent else colors.secondaryText,
                animationSpec = tween(180),
                label = "InsightsRangeFg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .clickable { onSelect(range) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = range.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = fg,
                )
            }
        }
    }
}

@Composable
private fun InsightStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = if (accent) colors.primaryAccent else colors.primaryText,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompletionTrendCard(
    points: List<InsightsDayPoint>,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val barColor = colors.primaryAccent
    val trackColor = colors.elevatedSurface

    OrbitCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Completion Trend",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Spacer(Modifier.height(14.dp))
        if (points.isEmpty()) {
            Text("No data points.", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
            ) {
                val count = points.size
                val slotWidth = size.width / count.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.58f).coerceIn(4f, 34f)
                val corner = CornerRadius(6f, 6f)

                points.forEachIndexed { idx, p ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner,
                    )
                    val pct = (p.percent ?: 0.0).coerceIn(0.0, 100.0).toFloat() / 100f
                    if (!p.isFuture && pct > 0f) {
                        val h = (size.height * pct).coerceAtLeast(6f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = corner,
                        )
                    }
                }
            }
            if (points.size <= 12) {
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    points.forEach { p ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.mutedText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarHeatmapCard(
    days: List<InsightsDayPoint>,
    range: InsightsRange,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = if (range == InsightsRange.YEAR) "Yearly Heatmap" else "Daily Heatmap",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Spacer(Modifier.height(12.dp))
        if (range == InsightsRange.YEAR && days.isNotEmpty()) {
            YearlyHeatmapGrid(days = days)
        } else {
            val rows = days.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEach { d ->
                            val cellColor = heatmapCellColor(d, colors)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cellColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = d.date.day.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!d.isFuture && (d.percent ?: 0.0) >= 60.0) colors.onAccent else colors.mutedText,
                                )
                            }
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun heatmapCellColor(
    d: InsightsDayPoint,
    colors: com.myorbit.app.ui.theme.MyOrbitColors,
): Color = when {
    d.isFuture || d.total == 0 -> colors.elevatedSurface
    (d.percent ?: 0.0) >= 100.0 -> colors.primaryAccent
    (d.percent ?: 0.0) >= 60.0 -> colors.primaryAccent.copy(alpha = 0.65f)
    (d.percent ?: 0.0) > 0.0 -> colors.primaryAccent.copy(alpha = 0.35f)
    else -> colors.errorContainer
}

@Composable
private fun YearlyHeatmapGrid(days: List<InsightsDayPoint>) {
    val colors = MyOrbitThemeTokens.colors
    val firstDayOffset = remember(days) {
        days.firstOrNull()?.date?.dayOfWeekIso()?.minus(1) ?: 0
    }
    val totalCols = remember(days, firstDayOffset) {
        ((firstDayOffset + days.size + 6) / 7).coerceAtLeast(1)
    }
    val monthMarkers = remember(days, firstDayOffset) {
        val seen = mutableSetOf<Int>()
        buildList {
            days.forEachIndexed { idx, point ->
                if (seen.add(point.date.month)) {
                    val col = (firstDayOffset + idx) / 7
                    add(col to point.label)
                }
            }
        }
    }
    val cellColors = days.map { heatmapCellColor(it, colors) }
    val gapDp = 2.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellSizeDp = ((maxWidth - gapDp * (totalCols - 1)) / totalCols).coerceAtLeast(2.dp)
        val gridHeightDp = cellSizeDp * 7 + gapDp * 6
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
            ) {
                monthMarkers.forEach { (col, label) ->
                    val xOffset = (cellSizeDp + gapDp) * col
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        modifier = Modifier.offset(x = xOffset),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeightDp),
            ) {
                val gapPx = gapDp.toPx()
                val cellPx = ((size.width - gapPx * (totalCols - 1)) / totalCols).coerceAtLeast(1f)
                val corner = CornerRadius((cellPx * 0.25f).coerceIn(1f, 3f))
                cellColors.forEachIndexed { idx, color ->
                    val slot = firstDayOffset + idx
                    val col = slot / 7
                    val row = slot % 7
                    val x = col * (cellPx + gapPx)
                    val y = row * (cellPx + gapPx)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitBreakdownCard(rows: List<HabitInsightRow>) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Habit Breakdown",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Spacer(Modifier.height(8.dp))
        if (rows.isEmpty()) {
            Text("No active habits yet.", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
        } else {
            rows.forEachIndexed { idx, row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${row.category} · Streak ${row.currentStreak}d (Best ${row.bestStreak}d) · ${row.completedCount}/${row.totalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                            )
                        }
                        OrbitPill(
                            text = row.completionPercent?.roundToInt()?.let { "$it%" } ?: "—",
                            containerColor = colors.accentSubtle,
                            contentColor = colors.primaryAccent,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ((row.completionPercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat() },
                        color = colors.primaryAccent,
                        trackColor = colors.elevatedSurface,
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = colors.divider)
                }
            }
        }
    }
}

@Composable
private fun TaskCategoryCard(
    categories: List<CategoryTaskBreakdown>,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Tasks by Category",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Spacer(Modifier.height(8.dp))
        if (categories.isEmpty()) {
            Text("No tasks in this range.", style = MaterialTheme.typography.bodySmall, color = colors.mutedText)
        } else {
            categories.forEachIndexed { idx, cat ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(cat.category, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = colors.primaryText)
                        Text("${cat.completed}/${cat.total}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    LinearProgressIndicator(
                        progress = { (cat.percent / 100.0).coerceIn(0.0, 1.0).toFloat() },
                        color = colors.primaryAccent,
                        trackColor = colors.elevatedSurface,
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
                if (idx < categories.lastIndex) HorizontalDivider(color = colors.divider)
            }
        }
    }
}

@Composable
private fun TaskPriorityCard(
    priorities: List<PriorityTaskBreakdown>,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = "Tasks by Priority",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        Spacer(Modifier.height(8.dp))
        priorities.forEachIndexed { idx, p ->
            val tint = when (p.priority) {
                TaskPriority.HIGH -> colors.error
                TaskPriority.MEDIUM -> colors.warning
                TaskPriority.LOW -> colors.success
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(p.priority.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tint)
                    Text("${p.completed}/${p.total}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                LinearProgressIndicator(
                    progress = { (p.percent / 100.0).coerceIn(0.0, 1.0).toFloat() },
                    color = tint,
                    trackColor = colors.elevatedSurface,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }
            if (idx < priorities.lastIndex) HorizontalDivider(color = colors.divider)
        }
    }
}

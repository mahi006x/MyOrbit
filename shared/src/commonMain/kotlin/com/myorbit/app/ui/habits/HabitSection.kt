package com.myorbit.app.ui.habits

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.ui.habits.model.HabitFilter
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.habits.model.HabitUiItem
import com.myorbit.app.ui.habits.model.HabitUiMessage
import com.myorbit.app.ui.habits.model.HabitUiState
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill

@Composable
fun HabitsSection(
    uiState: HabitUiState,
    onSelectFilter: (HabitFilter) -> Unit,
    onRetry: () -> Unit,
    onDismissMessage: () -> Unit,
    onAddHabit: () -> Unit,
    onLogHabit: (HabitUiItem) -> Unit,
    onShowHistory: (HabitUiItem) -> Unit,
    onShowStatistics: (HabitUiItem) -> Unit,
    onEditHabit: (String) -> Unit,
    onPauseHabit: (String) -> Unit,
    onResumeHabit: (String) -> Unit,
    onArchiveHabit: (String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    scheduleSummaries: Map<String, HabitCardSummary> = emptyMap(),
    onOpenDetail: ((HabitUiItem) -> Unit)? = null,
    overrideFilteredHabits: List<HabitUiItem>? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    var pendingDeleteHabit by remember { mutableStateOf<HabitUiItem?>(null) }

    pendingDeleteHabit?.let { habitToDelete ->
        DeleteHabitConfirmationDialog(
            habitTitle = habitToDelete.title,
            onConfirm = {
                pendingDeleteHabit = null
                onDeleteHabit(habitToDelete.id)
            },
            onDismiss = { pendingDeleteHabit = null },
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Habits",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                if (!uiState.isLoading && uiState.errorMessage == null && uiState.habits.isNotEmpty()) {
                    OrbitPill(
                        text = "${uiState.completedTodayCount}/${uiState.activeCount} today",
                        containerColor = colors.accentSubtle,
                        contentColor = colors.primaryAccent,
                    )
                }
            }
            Button(
                onClick = onAddHabit,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text(
                    text = "+ Add Habit",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }

        HabitFilterRow(
            selectedFilter = uiState.selectedFilter,
            onSelectFilter = onSelectFilter,
        )

        uiState.message?.let { message ->
            HabitMessageBanner(
                message = message,
                onDismiss = onDismissMessage,
            )
        }

        when {
            uiState.isLoading -> {
                HabitsLoadingCard()
            }

            uiState.errorMessage != null -> {
                HabitsErrorCard(
                    errorMessage = uiState.errorMessage,
                    onRetry = onRetry,
                )
            }

            uiState.habits.isEmpty() -> {
                HabitsEmptyCard(
                    title = "No habits yet",
                    subtitle = "Build positive routines or track habits to avoid. Everything stays stored privately on your device.",
                    actionLabel = "+ Create First Habit",
                    onAction = onAddHabit,
                )
            }

            uiState.isEmpty -> {
                HabitsEmptyCard(
                    title = "No ${uiState.selectedFilter.label.lowercase()} habits",
                    subtitle = "Switch filters to view habits in another status.",
                    actionLabel = "Show all",
                    onAction = { onSelectFilter(HabitFilter.ALL) },
                )
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val itemsToShow = overrideFilteredHabits ?: uiState.filteredHabits
                    itemsToShow.forEach { item ->
                        HabitItemCard(
                            item = item,
                            summary = scheduleSummaries[item.id],
                            onClick = onOpenDetail?.let { cb -> { cb(item) } },
                            onLog = { onLogHabit(item) },
                            onHistory = { onShowHistory(item) },
                            onStatistics = { onShowStatistics(item) },
                            onEdit = { onEditHabit(item.id) },
                            onPause = { onPauseHabit(item.id) },
                            onResume = { onResumeHabit(item.id) },
                            onArchive = { onArchiveHabit(item.id) },
                            onRequestDelete = { pendingDeleteHabit = item },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitFilterRow(
    selectedFilter: HabitFilter,
    onSelectFilter: (HabitFilter) -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HabitFilter.entries.forEach { filter ->
            val selected = filter == selectedFilter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                shape = RoundedCornerShape(12.dp),
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.cardBackground,
                    labelColor = colors.secondaryText,
                    selectedContainerColor = colors.accentSubtle,
                    selectedLabelColor = colors.primaryAccent,
                ),
                border = null,
            )
        }
    }
}

@Composable
private fun HabitMessageBanner(
    message: HabitUiMessage,
    onDismiss: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val (containerColor, contentColor) = when (message.type) {
        HabitMessageType.ERROR -> colors.errorContainer to colors.error
        HabitMessageType.SUCCESS -> colors.successContainer to colors.success
        HabitMessageType.INFO -> colors.accentSubtle to colors.primaryAccent
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Dismiss",
                    color = contentColor,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun HabitsLoadingCard() {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(contentPadding = PaddingValues(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = colors.primaryAccent,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Loading habits...",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun HabitsErrorCard(
    errorMessage: String,
    onRetry: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(
        containerColor = colors.errorContainer,
        contentPadding = PaddingValues(18.dp),
    ) {
        Text(
            text = "Unable to load habits",
            style = MaterialTheme.typography.titleMedium,
            color = colors.error,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = colors.primaryText,
        )
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(onClick = onRetry) {
            Text("Retry")
        }
    }
}

@Composable
private fun HabitsEmptyCard(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    val colors = MyOrbitThemeTokens.colors
    OrbitCard(contentPadding = PaddingValues(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OrbitIconBadge(
                icon = MyOrbitIcons.Flame,
                tint = colors.primaryAccent,
                contentDescription = title,
                size = 52.dp,
                iconSize = 26.dp,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

data class HabitCardSummary(
    val scheduleLabel: String,
    val currentStreak: Int,
    val bestStreak: Int,
    val weeklyCompleted: Int,
    val weeklyTarget: Int,
)

@Composable
private fun HabitItemCard(
    item: HabitUiItem,
    summary: HabitCardSummary? = null,
    onClick: (() -> Unit)? = null,
    onLog: () -> Unit,
    onHistory: () -> Unit,
    onStatistics: () -> Unit,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onArchive: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    val todayBadge = resolveTodayStatusBadge(item)
    val (todayContainer, todayContent) = when (todayBadge.kind) {
        TodayStatusKind.SUCCESS -> colors.successContainer to colors.success
        TodayStatusKind.SLIP_LOGGED -> colors.errorContainer to colors.error
        TodayStatusKind.IN_PROGRESS -> colors.warningContainer to colors.warning
        TodayStatusKind.NOT_LOGGED -> colors.elevatedSurface to colors.secondaryText
    }

    val statusLabel = when (item.status) {
        HabitStatus.ACTIVE -> "Active"
        HabitStatus.PAUSED -> "Paused"
        HabitStatus.ARCHIVED -> "Archived"
    }

    val badgeColor = if (item.isAvoidance) {
        colors.warning
    } else {
        OrbitCategoryColors.forCategory(item.category)
    }

    OrbitCard(
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            OrbitIconBadge(
                icon = if (item.isAvoidance) MyOrbitIcons.Target else MyOrbitIcons.Flame,
                tint = badgeColor,
                contentDescription = item.title,
                size = 42.dp,
                iconSize = 20.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(item.category)
                        if (summary != null) {
                            append(" · ")
                            append(summary.scheduleLabel)
                        }
                        append(" · ")
                        append(formatHabitTargetSummary(item))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                if (summary != null) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Streak: ${summary.currentStreak}d",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (summary.currentStreak > 0) colors.primaryAccent else colors.mutedText,
                        )
                        Text(
                            text = "Week: ${summary.weeklyCompleted}/${summary.weeklyTarget}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                        )
                    }
                }
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbitPill(
                text = todayBadge.label,
                containerColor = todayContainer,
                contentColor = todayContent,
            )
            OrbitPill(
                text = statusLabel,
                containerColor = colors.elevatedSurface,
                contentColor = colors.secondaryText,
            )
            if (item.isAvoidance) {
                OrbitPill(
                    text = "Avoidance",
                    containerColor = colors.warningContainer,
                    contentColor = colors.warning,
                )
            }
        }

        if (!item.todayNote.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Note: ${item.todayNote}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = colors.divider)
        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onLog,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent),
            ) {
                Text(if (item.hasTodayLog) "Update log" else "Log today")
            }
            TextButton(onClick = onHistory) { Text("History", color = colors.secondaryText) }
            TextButton(onClick = onStatistics) { Text("Stats", color = colors.secondaryText) }
            TextButton(onClick = onEdit) { Text("Edit", color = colors.secondaryText) }
            when (item.status) {
                HabitStatus.ACTIVE -> {
                    TextButton(onClick = onPause) { Text("Pause", color = colors.secondaryText) }
                    TextButton(onClick = onArchive) { Text("Archive", color = colors.secondaryText) }
                }
                HabitStatus.PAUSED -> {
                    TextButton(onClick = onResume) { Text("Resume", color = colors.success) }
                    TextButton(onClick = onArchive) { Text("Archive", color = colors.secondaryText) }
                }
                HabitStatus.ARCHIVED -> {
                    TextButton(onClick = onResume) { Text("Resume", color = colors.success) }
                }
            }
            TextButton(
                onClick = onRequestDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
            ) {
                Text("Delete")
            }
        }
    }
}

@Composable
private fun DeleteHabitConfirmationDialog(
    habitTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(text = "Delete habit?") },
        text = {
            Text(
                text = "Deleting \"$habitTitle\" will permanently remove it along with its associated schedule and completion history. This cannot be undone.",
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.secondaryText),
            ) {
                Text("Cancel")
            }
        },
    )
}

package com.myorbit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.ui.habits.HabitFormDialog
import com.myorbit.app.ui.habits.HabitHistoryDialog
import com.myorbit.app.ui.habits.HabitLogDialog
import com.myorbit.app.ui.habits.HabitStatisticsDialog
import com.myorbit.app.ui.habits.HabitViewModel
import com.myorbit.app.ui.habits.HabitsSection
import com.myorbit.app.ui.habits.model.HabitFormState
import com.myorbit.app.ui.habits.model.HabitHistoryDialogState
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.habits.model.HabitStatisticsDialogState
import com.myorbit.app.ui.habits.model.HabitUiState
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill
import com.myorbit.app.util.currentTimeMillis

@Composable
fun TrackScreen(
    isExpandedWidth: Boolean,
    habitRepository: HabitRepository? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val viewModel = remember(habitRepository) {
        habitRepository?.let { repository ->
            HabitViewModel(habitRepository = repository)
        }
    }

    DisposableEffect(viewModel) {
        onDispose {
            viewModel?.clear()
        }
    }

    val uiState = if (viewModel != null) {
        val state by viewModel.uiState.collectAsState()
        state
    } else {
        HabitUiState(isLoading = true)
    }

    val formState = if (viewModel != null) {
        val state by viewModel.formState.collectAsState()
        state
    } else {
        HabitFormState()
    }

    val logDialogState = if (viewModel != null) {
        val state by viewModel.logDialogState.collectAsState()
        state
    } else {
        HabitLogDialogState()
    }

    val historyDialogState = if (viewModel != null) {
        val state by viewModel.historyDialogState.collectAsState()
        state
    } else {
        HabitHistoryDialogState()
    }

    val statisticsDialogState = if (viewModel != null) {
        val state by viewModel.statisticsDialogState.collectAsState()
        state
    } else {
        HabitStatisticsDialogState()
    }

    if (viewModel != null) {
        HabitLogDialog(
            state = logDialogState,
            onBooleanSelectionChange = viewModel::updateLogBoolean,
            onValueChange = viewModel::updateLogValue,
            onNoteChange = viewModel::updateLogNote,
            onSave = viewModel::saveLog,
            onDismiss = viewModel::dismissLogDialog,
        )
        HabitHistoryDialog(
            state = historyDialogState,
            onDismiss = viewModel::dismissHistoryDialog,
        )
        HabitStatisticsDialog(
            state = statisticsDialogState,
            onDismiss = viewModel::dismissStatisticsDialog,
            onRetry = viewModel::retryStatistics,
        )
        HabitFormDialog(
            state = formState,
            onTitleChange = viewModel::updateFormTitle,
            onDescriptionChange = viewModel::updateFormDescription,
            onCategoryChange = viewModel::updateFormCategory,
            onTypeChange = viewModel::updateFormType,
            onAvoidanceChange = viewModel::updateFormIsAvoidance,
            onTargetValueChange = viewModel::updateFormTargetValue,
            onUnitChange = viewModel::updateFormUnit,
            onColorKeyChange = viewModel::updateFormColorKey,
            onIconKeyChange = viewModel::updateFormIconKey,
            onFrequencyChange = viewModel::updateFormFrequency,
            onToggleDayOfWeek = viewModel::toggleFormDayOfWeek,
            onTimesPerWeekChange = viewModel::updateFormTimesPerWeek,
            onReminderTimeChange = viewModel::updateFormReminderTime,
            onStartDateChange = viewModel::updateFormStartDate,
            onEndDateChange = viewModel::updateFormEndDate,
            onSave = viewModel::saveForm,
            onRequestClose = viewModel::requestCloseForm,
            onDismissDiscardConfirmation = viewModel::dismissDiscardConfirmation,
            onConfirmDiscard = viewModel::confirmDiscardForm,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 980.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OrbitIconBadge(
                    icon = MyOrbitIcons.Track,
                    tint = colors.primaryAccent,
                    contentDescription = "Track",
                    size = 46.dp,
                    iconSize = 23.dp,
                )
                Column {
                    Text(
                        text = "Track",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = "Habits, tasks, routines & focus timer",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }

            HabitsSection(
                uiState = uiState,
                onSelectFilter = { filter -> viewModel?.selectFilter(filter) },
                onRetry = { viewModel?.retry() },
                onDismissMessage = { viewModel?.dismissMessage() },
                onAddHabit = { viewModel?.openCreateForm() },
                onLogHabit = { item -> viewModel?.openLogDialog(item) },
                onShowHistory = { item -> viewModel?.openHistoryDialog(item) },
                onShowStatistics = { item -> viewModel?.openStatisticsDialog(item) },
                onEditHabit = { id -> viewModel?.openEditForm(id) },
                onPauseHabit = { id -> viewModel?.pauseHabit(id, updatedAt = currentTimeMillis()) },
                onResumeHabit = { id -> viewModel?.resumeHabit(id, updatedAt = currentTimeMillis()) },
                onArchiveHabit = { id -> viewModel?.archiveHabit(id, archivedAt = currentTimeMillis()) },
                onDeleteHabit = { id -> viewModel?.deleteHabit(id) },
            )

            // Preserved Tasks & Focus planned modules
            OrbitCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Tasks & Focus",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    OrbitPill(
                        text = "Coming soon",
                        containerColor = colors.accentSubtle,
                        contentColor = colors.primaryAccent,
                    )
                }
                Spacer(Modifier.height(12.dp))
                PlannedTrackItem(
                    title = "Tasks & Subtasks",
                    description = "Priorities, time blocking, and daily execution lists.",
                    accent = OrbitCategoryColors.Work,
                )
                Spacer(Modifier.height(8.dp))
                PlannedTrackItem(
                    title = "Study & Focus Timer",
                    description = "Pomodoro sessions, DSA roadmap, and subject tracking.",
                    accent = OrbitCategoryColors.Study,
                )
            }
        }
    }
}

@Composable
private fun PlannedTrackItem(
    title: String,
    description: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    val colors = MyOrbitThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.elevatedSurface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OrbitIconBadge(
            icon = if (title.startsWith("Tasks")) MyOrbitIcons.CheckSquare else MyOrbitIcons.Clock,
            tint = accent,
            contentDescription = title,
            size = 36.dp,
            iconSize = 18.dp,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
}

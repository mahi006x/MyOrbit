package com.myorbit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.ui.habits.HabitFormDialog
import com.myorbit.app.ui.habits.HabitHistoryDialog
import com.myorbit.app.ui.habits.HabitLogDialog
import com.myorbit.app.ui.habits.HabitViewModel
import com.myorbit.app.ui.habits.HabitsSection
import com.myorbit.app.ui.habits.model.HabitFormState
import com.myorbit.app.ui.habits.model.HabitHistoryDialogState
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.habits.model.HabitUiState
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.util.currentTimeMillis

@Composable
fun TrackScreen(
    isExpandedWidth: Boolean,
    habitRepository: HabitRepository? = null,
    modifier: Modifier = Modifier,
) {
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
                .widthIn(max = 920.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MyOrbitIcons.Track,
                        contentDescription = "Track",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column {
                    Text(
                        text = "Track",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Habits, tasks, routines & focus timer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                onEditHabit = { id -> viewModel?.openEditForm(id) },
                onPauseHabit = { id -> viewModel?.pauseHabit(id, updatedAt = currentTimeMillis()) },
                onResumeHabit = { id -> viewModel?.resumeHabit(id, updatedAt = currentTimeMillis()) },
                onArchiveHabit = { id -> viewModel?.archiveHabit(id, archivedAt = currentTimeMillis()) },
                onDeleteHabit = { id -> viewModel?.deleteHabit(id) },
            )

            // Preserve planned Tasks and Focus sections
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "Coming in next phases",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "Tasks & Focus",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    PlannedTrackItem(
                        title = "Tasks & Subtasks",
                        description = "Priorities, time blocking, and daily execution lists.",
                    )
                    PlannedTrackItem(
                        title = "Study & Focus Timer",
                        description = "Pomodoro sessions, DSA roadmap, and subject tracking.",
                    )
                }
            }
        }
    }
}

@Composable
private fun PlannedTrackItem(
    title: String,
    description: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

package com.myorbit.app.ui.home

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.MyOrbitSettings
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.habits.HabitLogDialog
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.navigation.MyOrbitDestination
import com.myorbit.app.ui.settings.applyTodayHabitSettings
import com.myorbit.app.ui.settings.applyTodayTaskSettings
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.today.TaskFormDialog
import com.myorbit.app.ui.today.TodayDatePickerDialog
import com.myorbit.app.ui.today.TodayUiState
import com.myorbit.app.ui.today.TodayViewModel
import com.myorbit.app.util.CurrentDateTimeInfo

@Composable
fun HomeScreen(
    dateTimeInfo: CurrentDateTimeInfo,
    isExpandedWidth: Boolean,
    onOpenSettings: () -> Unit,
    onNavigate: (MyOrbitDestination) -> Unit,
    habitRepository: HabitRepository? = null,
    taskRepository: TaskRepository? = null,
    settings: MyOrbitSettings = MyOrbitSettings(),
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val scrollState = rememberScrollState()

    val viewModel = remember(habitRepository, taskRepository) {
        habitRepository?.let { TodayViewModel(habitRepository = it, taskRepository = taskRepository) }
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel?.clear() }
    }

    val fallbackState = remember(dateTimeInfo.isoDate) {
        TodayUiState(
            todayDate = dateTimeInfo.isoDate,
            selectedDate = dateTimeInfo.isoDate,
            isLoading = false,
        )
    }
    val uiState by (viewModel?.uiState?.collectAsState()
        ?: remember(fallbackState) { androidx.compose.runtime.mutableStateOf(fallbackState) })

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1020.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 20.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TodayHeader(
                dateTimeInfo = dateTimeInfo,
                selectedIsoDate = uiState.selectedDate.ifEmpty { dateTimeInfo.isoDate },
                isViewingToday = uiState.isViewingToday || uiState.selectedDate.isEmpty(),
                onOpenDatePicker = { viewModel?.openDatePicker() },
                onGoToToday = { viewModel?.goToToday() },
                onOpenSettings = onOpenSettings,
            )

            TodayDateSelector(
                todayIsoDate = uiState.todayDate.ifEmpty { dateTimeInfo.isoDate },
                selectedIsoDate = uiState.selectedDate.ifEmpty { dateTimeInfo.isoDate },
                onSelectDate = { viewModel?.selectDate(it) },
                onStepDate = { viewModel?.stepDate(it) },
            )

            uiState.message?.let { msg ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = when (msg.type) {
                        HabitMessageType.SUCCESS -> colors.successContainer
                        HabitMessageType.ERROR -> colors.errorContainer
                        HabitMessageType.INFO -> colors.elevatedSurface
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = when (msg.type) {
                                HabitMessageType.SUCCESS -> colors.success
                                HabitMessageType.ERROR -> colors.error
                                HabitMessageType.INFO -> colors.primaryText
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel?.dismissMessage() }) {
                            Text("Dismiss", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            uiState.errorMessage?.let { error ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = colors.errorContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel?.retry() }) {
                            Text("Retry", style = MaterialTheme.typography.labelSmall, color = colors.error)
                        }
                    }
                }
            }

            DailyProgressCard(
                overallProgressPercent = uiState.overallProgressPercent,
                completedHabits = uiState.completedHabitCount,
                totalHabits = uiState.totalHabitCount,
                completedTasks = uiState.completedTaskCount,
                totalTasks = uiState.totalTaskCount,
                hasApplicableItems = uiState.hasApplicableItems,
            )

            val displayHabits = remember(uiState.scheduledHabits, settings.habitSort, settings.completedBehavior) {
                applyTodayHabitSettings(uiState.scheduledHabits, settings.habitSort, settings.completedBehavior)
            }
            val displayTasks = remember(uiState.scheduledTasks, settings.taskSort, settings.recurringTaskSort, settings.completedBehavior) {
                applyTodayTaskSettings(uiState.scheduledTasks, settings.taskSort, settings.recurringTaskSort, settings.completedBehavior)
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = colors.primaryAccent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp),
                    )
                }
            } else if (isExpandedWidth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        TodayHabitsSection(
                            habits = displayHabits,
                            completedCount = uiState.completedHabitCount,
                            onQuickAction = { viewModel?.onHabitQuickAction(it) },
                            onOpenLog = { viewModel?.openLogDialog(it) },
                            onOpenTrack = { onNavigate(MyOrbitDestination.Habits) },
                        )
                        if (uiState.weeklyHabits.isNotEmpty()) {
                            WeeklyTargetsCard(
                                habits = uiState.weeklyHabits,
                                onOpenLog = { viewModel?.openLogDialog(it) },
                            )
                        }
                    }
                    TodayTasksSection(
                        tasks = displayTasks,
                        completedCount = uiState.completedTaskCount,
                        onToggleTask = { viewModel?.toggleTaskCompletion(it) },
                        onEditTask = { viewModel?.openEditTaskDialog(it) },
                        onAddTask = { viewModel?.openAddTaskDialog() },
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                TodayHabitsSection(
                    habits = displayHabits,
                    completedCount = uiState.completedHabitCount,
                    onQuickAction = { viewModel?.onHabitQuickAction(it) },
                    onOpenLog = { viewModel?.openLogDialog(it) },
                    onOpenTrack = { onNavigate(MyOrbitDestination.Habits) },
                )
                if (uiState.weeklyHabits.isNotEmpty()) {
                    WeeklyTargetsCard(
                        habits = uiState.weeklyHabits,
                        onOpenLog = { viewModel?.openLogDialog(it) },
                    )
                }
                TodayTasksSection(
                    tasks = displayTasks,
                    completedCount = uiState.completedTaskCount,
                    onToggleTask = { viewModel?.toggleTaskCompletion(it) },
                    onEditTask = { viewModel?.openEditTaskDialog(it) },
                    onAddTask = { viewModel?.openAddTaskDialog() },
                )
            }

            Spacer(Modifier.height(4.dp))
        }

        FloatingActionButton(
            onClick = {
                if (viewModel != null && taskRepository != null) {
                    viewModel.openAddTaskDialog()
                } else {
                    onNavigate(MyOrbitDestination.Habits)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = colors.primaryAccent,
            contentColor = colors.onAccent,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 4.dp,
                pressedElevation = 6.dp,
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            Icon(
                imageVector = MyOrbitIcons.Plus,
                contentDescription = "Add task",
                modifier = Modifier.size(24.dp),
            )
        }
    }

    if (uiState.taskFormState.isVisible && viewModel != null) {
        TaskFormDialog(
            state = uiState.taskFormState,
            onTitleChange = viewModel::updateTaskTitle,
            onDescriptionChange = viewModel::updateTaskDescription,
            onDateChange = viewModel::updateTaskDate,
            onDueTimeChange = viewModel::updateTaskDueTime,
            onPriorityChange = viewModel::updateTaskPriority,
            onCategoryChange = viewModel::updateTaskCategory,
            onRecurrenceChange = viewModel::updateTaskRecurrence,
            onSave = viewModel::saveTaskForm,
            onDelete = uiState.taskFormState.editingTaskId?.let { id ->
                { viewModel.deleteTask(id) }
            },
            onDismiss = viewModel::dismissTaskFormDialog,
        )
    }

    if (uiState.showDatePicker && viewModel != null) {
        TodayDatePickerDialog(
            selectedIsoDate = uiState.selectedDate.ifEmpty { dateTimeInfo.isoDate },
            todayIsoDate = uiState.todayDate.ifEmpty { dateTimeInfo.isoDate },
            onSelectDate = { viewModel.selectDate(it) },
            onDismiss = { viewModel.dismissDatePicker() },
        )
    }

    if (uiState.logDialogState.isVisible && viewModel != null) {
        HabitLogDialog(
            state = uiState.logDialogState,
            onBooleanSelectionChange = viewModel::updateLogBoolean,
            onValueChange = viewModel::updateLogValue,
            onNoteChange = viewModel::updateLogNote,
            onSave = viewModel::saveLog,
            onDismiss = viewModel::dismissLogDialog,
        )
    }
}

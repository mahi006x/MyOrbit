package com.myorbit.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.HabitCompletion
import com.myorbit.app.data.model.HabitFrequency
import com.myorbit.app.data.model.HabitSchedule
import com.myorbit.app.data.model.HabitStatus
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.ui.habits.HabitCalendarCalculator
import com.myorbit.app.ui.habits.HabitCalendarSection
import com.myorbit.app.ui.habits.HabitCardSummary
import com.myorbit.app.ui.habits.HabitDetailDialog
import com.myorbit.app.ui.habits.HabitFormDialog
import com.myorbit.app.ui.habits.HabitHistoryDialog
import com.myorbit.app.ui.habits.HabitLogDialog
import com.myorbit.app.ui.habits.HabitStatisticsDialog
import com.myorbit.app.ui.habits.HabitViewModel
import com.myorbit.app.ui.habits.HabitsSection
import com.myorbit.app.ui.habits.HabitsViewMode
import com.myorbit.app.ui.habits.model.HabitFormState
import com.myorbit.app.ui.habits.model.HabitHistoryDialogState
import com.myorbit.app.ui.habits.model.HabitLogDialogState
import com.myorbit.app.ui.habits.model.HabitStatisticsDialogState
import com.myorbit.app.ui.habits.model.HabitUiState
import com.myorbit.app.ui.habits.statistics.HabitStatisticsCalculator
import com.myorbit.app.ui.habits.statistics.IsoDate
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.util.currentTimeMillis
import com.myorbit.app.util.getCurrentDateTimeInfo

@Composable
fun TrackScreen(
    isExpandedWidth: Boolean,
    habitRepository: HabitRepository? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val todayIso = remember {
        runCatching { IsoDate.parse(getCurrentDateTimeInfo().isoDate) }.getOrNull() ?: IsoDate(2026, 1, 1)
    }

    // List View is ALWAYS the default when Habits opens.
    var viewMode by remember { mutableStateOf(HabitsViewMode.LIST) }
    var displayYear by remember { mutableStateOf(todayIso.year) }
    var displayMonth by remember { mutableStateOf(todayIso.month) }
    var selectedDate by remember { mutableStateOf(todayIso) }
    var detailHabitId by remember { mutableStateOf<String?>(null) }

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

    // Reactive domain snapshot for summaries, DAILY/WEEKLY filters, Calendar & Detail views
    val domainHabits by (remember(habitRepository) { habitRepository?.observeAllHabits() }
        ?.collectAsState(initial = emptyList())
        ?: remember { mutableStateOf(emptyList<Habit>()) })

    var schedulesByHabitId by remember { mutableStateOf<Map<String, HabitSchedule?>>(emptyMap()) }
    var monthCompletions by remember { mutableStateOf<List<HabitCompletion>>(emptyList()) }
    var detailHistory by remember { mutableStateOf<List<HabitCompletion>>(emptyList()) }

    LaunchedEffect(habitRepository, domainHabits, displayYear, displayMonth, uiState.message?.id) {
        val repo = habitRepository ?: return@LaunchedEffect
        val scheduleMap = mutableMapOf<String, HabitSchedule?>()
        for (h in domainHabits) {
            scheduleMap[h.id] = repo.getSchedulesForHabit(h.id).firstOrNull()
        }
        schedulesByHabitId = scheduleMap

        val firstOfMonth = IsoDate(displayYear, displayMonth, 1)
        val lastOfMonth = IsoDate(displayYear, displayMonth, IsoDate.daysInMonth(displayYear, displayMonth))
        val queryStart = firstOfMonth.minusDays(6).toIsoString()
        val queryEnd = lastOfMonth.plusDays(6).toIsoString()
        monthCompletions = repo.getCompletionsInRange(habitId = null, startDate = queryStart, endDate = queryEnd)
    }

    LaunchedEffect(habitRepository, detailHabitId, uiState.message?.id) {
        val repo = habitRepository ?: return@LaunchedEffect
        val id = detailHabitId ?: return@LaunchedEffect
        detailHistory = repo.getCompletionHistory(id)
    }

    val cardSummaries = remember(domainHabits, schedulesByHabitId, monthCompletions, todayIso) {
        val weekStart = todayIso.minusDays((todayIso.dayOfWeekIso() - 1).toLong())
        val weekEnd = weekStart.plusDays(6)
        val todayStr = todayIso.toIsoString()

        domainHabits.associate { habit ->
            val schedule = schedulesByHabitId[habit.id]
            val habitLogs = monthCompletions.filter { it.habitId == habit.id }
            val stats = HabitStatisticsCalculator.calculate(
                habit = habit,
                schedule = schedule,
                completions = habitLogs,
                asOfDate = todayStr,
            )
            val weekCompleted = habitLogs.count { c ->
                val d = runCatching { IsoDate.parse(c.date) }.getOrNull() ?: return@count false
                d >= weekStart && d <= weekEnd && c.isCompleted
            }
            val weekTarget = when (schedule?.frequency) {
                HabitFrequency.TIMES_PER_WEEK -> schedule.timesPerWeek ?: 1
                HabitFrequency.WEEKDAYS -> 5
                HabitFrequency.CUSTOM_DAYS -> schedule.daysOfWeek.size.coerceAtLeast(1)
                else -> 7
            }
            val scheduleLabel = when (schedule?.frequency) {
                HabitFrequency.DAILY, null -> "Daily"
                HabitFrequency.WEEKDAYS -> "Weekdays"
                HabitFrequency.CUSTOM_DAYS -> "${schedule.daysOfWeek.size} days/wk"
                HabitFrequency.TIMES_PER_WEEK -> "${schedule.timesPerWeek ?: 1}×/week"
            }
            habit.id to HabitCardSummary(
                scheduleLabel = scheduleLabel,
                currentStreak = stats.daily?.currentStreak ?: stats.weekly?.currentWeeklyStreak ?: 0,
                bestStreak = stats.daily?.longestStreak ?: stats.weekly?.longestWeeklyStreak ?: 0,
                weeklyCompleted = weekCompleted,
                weeklyTarget = weekTarget,
            )
        }
    }

    val detailHabit = detailHabitId?.let { id -> domainHabits.firstOrNull { it.id == id } }
    if (detailHabit != null && viewModel != null) {
        HabitDetailDialog(
            habit = detailHabit,
            summary = cardSummaries[detailHabit.id],
            recentCompletions = detailHistory,
            onEdit = {
                val id = detailHabit.id
                detailHabitId = null
                viewModel.openEditForm(id)
            },
            onArchiveOrResume = {
                val id = detailHabit.id
                if (detailHabit.status == HabitStatus.ARCHIVED) {
                    viewModel.resumeHabit(id, updatedAt = currentTimeMillis())
                } else {
                    viewModel.archiveHabit(id, archivedAt = currentTimeMillis())
                }
                detailHabitId = null
            },
            onOpenStatistics = {
                val item = uiState.habits.firstOrNull { it.id == detailHabit.id }
                detailHabitId = null
                if (item != null) viewModel.openStatisticsDialog(item)
            },
            onDismiss = { detailHabitId = null },
        )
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
            onPriorityChange = viewModel::updateFormPriority,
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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OrbitIconBadge(
                    icon = MyOrbitIcons.Repeat,
                    tint = colors.primaryAccent,
                    contentDescription = "Habits",
                    size = 46.dp,
                    iconSize = 23.dp,
                )
                Column {
                    Text(
                        text = "Habits",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = "Build consistency with List & Calendar views",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }

            // Segmented control: List (default) | Calendar
            HabitsViewModeSwitcher(
                selectedMode = viewMode,
                onSelectMode = { viewMode = it },
            )

            when (viewMode) {
                HabitsViewMode.LIST -> {
                    val filteredWithSchedule = remember(uiState.habits, uiState.selectedFilter, schedulesByHabitId) {
                        uiState.habits.filter { item ->
                            uiState.selectedFilter.matches(item.status, schedulesByHabitId[item.id])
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
                        scheduleSummaries = cardSummaries,
                        onOpenDetail = { item -> detailHabitId = item.id },
                        overrideFilteredHabits = filteredWithSchedule,
                    )
                }

                HabitsViewMode.CALENDAR -> {
                    val completionsByDate = remember(monthCompletions) {
                        monthCompletions.groupBy { it.date }
                    }
                    val monthDays = remember(displayYear, displayMonth, todayIso, domainHabits, schedulesByHabitId, completionsByDate) {
                        HabitCalendarCalculator.computeMonthDays(
                            year = displayYear,
                            month = displayMonth,
                            today = todayIso,
                            habits = domainHabits,
                            schedulesByHabitId = schedulesByHabitId,
                            completionsByDate = completionsByDate,
                        )
                    }
                    val scheduledForSelected = remember(selectedDate, domainHabits, schedulesByHabitId, completionsByDate) {
                        HabitCalendarCalculator.computeScheduledForDate(
                            date = selectedDate,
                            habits = domainHabits,
                            schedulesByHabitId = schedulesByHabitId,
                            completionsForDate = completionsByDate[selectedDate.toIsoString()].orEmpty(),
                        )
                    }
                    val weeklyForSelected = remember(selectedDate, domainHabits, schedulesByHabitId, monthCompletions) {
                        HabitCalendarCalculator.computeWeeklyTargetsForDate(
                            date = selectedDate,
                            habits = domainHabits,
                            schedulesByHabitId = schedulesByHabitId,
                            allCompletions = monthCompletions,
                        )
                    }

                    HabitCalendarSection(
                        displayYear = displayYear,
                        displayMonth = displayMonth,
                        today = todayIso,
                        selectedDate = selectedDate,
                        monthDays = monthDays,
                        scheduledEntries = scheduledForSelected,
                        weeklyProgress = weeklyForSelected,
                        onPrevMonth = {
                            val (y, m) = HabitCalendarCalculator.stepMonth(displayYear, displayMonth, -1)
                            displayYear = y
                            displayMonth = m
                        },
                        onNextMonth = {
                            val (y, m) = HabitCalendarCalculator.stepMonth(displayYear, displayMonth, 1)
                            displayYear = y
                            displayMonth = m
                        },
                        onSelectDate = { selectedDate = it },
                        onHabitClick = { habitId -> detailHabitId = habitId },
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitsViewModeSwitcher(
    selectedMode: HabitsViewMode,
    onSelectMode: (HabitsViewMode) -> Unit,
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
        HabitsViewMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val bg by animateColorAsState(
                targetValue = if (selected) colors.primaryAccent else Color.Transparent,
                animationSpec = tween(durationMillis = 180),
                label = "HabitsModeBg",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) colors.onAccent else colors.secondaryText,
                animationSpec = tween(durationMillis = 180),
                label = "HabitsModeText",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .clickable { onSelectMode(mode) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = textColor,
                )
            }
        }
    }
}

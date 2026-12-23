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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.myorbit.app.ui.navigation.MyOrbitDestination
import com.myorbit.app.util.CurrentDateTimeInfo

@Composable
fun HomeScreen(
    state: HomeDashboardState,
    dateTimeInfo: CurrentDateTimeInfo,
    isDarkTheme: Boolean,
    isExpandedWidth: Boolean,
    onToggleTheme: () -> Unit,
    onTogglePriority: (String) -> Unit,
    onNavigate: (MyOrbitDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 980.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HomeHeader(
                dateTimeInfo = dateTimeInfo,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
            )

            DemoDataBadge()

            DailyProgressCard(
                progressPercent = state.initialProgressPercent,
                habitsSummary = "${state.habitsCompleted}/${state.habitsTotal}",
                tasksSummary = "${state.tasksCompleted}/${state.tasksTotal}",
                studyHours = state.studyHours,
            )

            DailyStatsRow(
                habitsCompleted = state.habitsCompleted,
                habitsTotal = state.habitsTotal,
                tasksCompleted = state.tasksCompleted,
                tasksTotal = state.tasksTotal,
                studyHours = state.studyHours,
            )

            if (isExpandedWidth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    PriorityChecklistCard(
                        priorities = state.priorities,
                        onTogglePriority = onTogglePriority,
                        modifier = Modifier.weight(1f),
                    )
                    ModuleGridSection(
                        modules = state.modules,
                        onModuleClick = onNavigate,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                PriorityChecklistCard(
                    priorities = state.priorities,
                    onTogglePriority = onTogglePriority,
                )
                ModuleGridSection(
                    modules = state.modules,
                    onModuleClick = onNavigate,
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

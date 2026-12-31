package com.myorbit.app.ui.screens

import androidx.compose.runtime.Composable
import com.myorbit.app.ui.theme.MyOrbitIcons

@Composable
fun InsightsScreen(isExpandedWidth: Boolean) {
    PlaceholderScreen(
        title = "Insights",
        subtitle = "Cross-module analytics, heatmaps & reports",
        icon = MyOrbitIcons.ChartCombined,
        isExpandedWidth = isExpandedWidth,
        plannedItems = listOf(
            "Consistency Heatmaps" to "Visualize daily streaks and completion density across months.",
            "Progress Trends" to "Weekly and monthly rollups for habits, tasks, and study hours.",
            "Cross-Module Correlation" to "See how sleep, health, and routines impact your focus.",
        ),
    )
}

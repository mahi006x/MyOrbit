package com.myorbit.app.ui.screens

import androidx.compose.runtime.Composable
import com.myorbit.app.ui.theme.MyOrbitIcons

@Composable
fun TrackScreen(isExpandedWidth: Boolean) {
    PlaceholderScreen(
        title = "Track",
        subtitle = "Habits, tasks, routines & focus timer",
        icon = MyOrbitIcons.Track,
        isExpandedWidth = isExpandedWidth,
        plannedItems = listOf(
            "Habits & Routines" to "Boolean, numeric, count, and duration habits with habit stacking.",
            "Tasks & Subtasks" to "Priorities, time blocking, and daily execution lists.",
            "Study & Focus Timer" to "Pomodoro sessions, DSA roadmap, and subject tracking.",
        ),
    )
}

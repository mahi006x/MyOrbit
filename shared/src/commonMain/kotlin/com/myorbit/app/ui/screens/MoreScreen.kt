package com.myorbit.app.ui.screens

import androidx.compose.runtime.Composable
import com.myorbit.app.ui.theme.MyOrbitIcons

@Composable
fun MoreScreen(isExpandedWidth: Boolean) {
    PlaceholderScreen(
        title = "More",
        subtitle = "Personal life modules & settings",
        icon = MyOrbitIcons.More,
        isExpandedWidth = isExpandedWidth,
        plannedItems = listOf(
            "Personal Finance" to "Manual income, expenses, budgets, and savings goals.",
            "Health & Fitness" to "Water intake, weight, workouts, nutrition, and meditation.",
            "Learning & Reading" to "Books, reading sessions, courses, and certificates.",
            "Journal & Mood" to "Daily diary, mood tracking, gratitude, and reflections.",
            "Sleep & Screen Time" to "Sleep logs and future Android Usage Access insights.",
            "Backup & Settings" to "Local-first storage, encrypted export/import, and customization.",
        ),
    )
}

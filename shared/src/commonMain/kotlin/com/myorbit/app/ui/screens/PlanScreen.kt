package com.myorbit.app.ui.screens

import androidx.compose.runtime.Composable
import com.myorbit.app.ui.theme.MyOrbitIcons

@Composable
fun PlanScreen(isExpandedWidth: Boolean) {
    PlaceholderScreen(
        title = "Plan",
        subtitle = "Calendar, goals & scheduling",
        icon = MyOrbitIcons.Plan,
        isExpandedWidth = isExpandedWidth,
        plannedItems = listOf(
            "Calendar & Time Blocks" to "Plan weeks and days with structured focus blocks.",
            "Goals & Milestones" to "Hierarchical goals linked directly to your habits and tasks.",
            "Career Roadmap" to "Projects, milestones, and job application tracking.",
        ),
    )
}

package com.myorbit.app.ui.home

import androidx.compose.ui.graphics.vector.ImageVector
import com.myorbit.app.ui.navigation.MyOrbitDestination
import com.myorbit.app.ui.theme.MyOrbitIcons

enum class ModuleAccent {
    Indigo,
    Teal,
    Amber,
}

data class PriorityItem(
    val id: String,
    val title: String,
    val category: String,
    val isCompleted: Boolean,
)

data class ModuleTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val destination: MyOrbitDestination,
    val accent: ModuleAccent,
    val icon: ImageVector,
)

data class HomeDashboardState(
    val initialProgressPercent: Int = 72,
    val habitsCompleted: Int = 6,
    val habitsTotal: Int = 8,
    val tasksCompleted: Int = 4,
    val tasksTotal: Int = 6,
    val studyHours: String = "3.5 hrs",
    val priorities: List<PriorityItem> = DemoHomeData.defaultPriorities,
    val modules: List<ModuleTile> = DemoHomeData.defaultModules,
) {
    val completedPrioritiesCount: Int
        get() = priorities.count { it.isCompleted }
}

/**
 * Demonstration data only — not persisted to a database yet.
 * Persistence will be introduced with SQLDelight in a later phase.
 */
object DemoHomeData {
    val defaultPriorities = listOf(
        PriorityItem(
            id = "p1",
            title = "Complete 2 DSA graph problems",
            category = "Study",
            isCompleted = true,
        ),
        PriorityItem(
            id = "p2",
            title = "Morning workout & hydration",
            category = "Habits",
            isCompleted = true,
        ),
        PriorityItem(
            id = "p3",
            title = "Finish MyOrbit Phase 2 layout review",
            category = "Tasks",
            isCompleted = false,
        ),
        PriorityItem(
            id = "p4",
            title = "Read 20 pages before sleep",
            category = "Learning",
            isCompleted = false,
        ),
        PriorityItem(
            id = "p5",
            title = "Log daily expenses & evening reflection",
            category = "Journal",
            isCompleted = false,
        ),
    )

    val defaultModules = listOf(
        ModuleTile(
            id = "habits",
            title = "Habits",
            subtitle = "6/8 done",
            destination = MyOrbitDestination.Habits,
            accent = ModuleAccent.Teal,
            icon = MyOrbitIcons.Flame,
        ),
        ModuleTile(
            id = "tasks",
            title = "Tasks",
            subtitle = "4/6 done",
            destination = MyOrbitDestination.Habits,
            accent = ModuleAccent.Indigo,
            icon = MyOrbitIcons.CheckSquare,
        ),
        ModuleTile(
            id = "study",
            title = "Study",
            subtitle = "3.5 hrs",
            destination = MyOrbitDestination.Habits,
            accent = ModuleAccent.Amber,
            icon = MyOrbitIcons.GraduationCap,
        ),
        ModuleTile(
            id = "goals",
            title = "Goals",
            subtitle = "Milestones",
            destination = MyOrbitDestination.Tasks,
            accent = ModuleAccent.Indigo,
            icon = MyOrbitIcons.Target,
        ),
        ModuleTile(
            id = "finance",
            title = "Finance",
            subtitle = "Budgets",
            destination = MyOrbitDestination.Categories,
            accent = ModuleAccent.Amber,
            icon = MyOrbitIcons.Wallet,
        ),
        ModuleTile(
            id = "health",
            title = "Health",
            subtitle = "Wellness",
            destination = MyOrbitDestination.Categories,
            accent = ModuleAccent.Teal,
            icon = MyOrbitIcons.Heart,
        ),
        ModuleTile(
            id = "learning",
            title = "Reading",
            subtitle = "Books",
            destination = MyOrbitDestination.Categories,
            accent = ModuleAccent.Indigo,
            icon = MyOrbitIcons.Book,
        ),
        ModuleTile(
            id = "journal",
            title = "Journal",
            subtitle = "Mood log",
            destination = MyOrbitDestination.Categories,
            accent = ModuleAccent.Amber,
            icon = MyOrbitIcons.Journal,
        ),
        ModuleTile(
            id = "insights",
            title = "Insights",
            subtitle = "Trends",
            destination = MyOrbitDestination.Insights,
            accent = ModuleAccent.Teal,
            icon = MyOrbitIcons.Insights,
        ),
    )
}

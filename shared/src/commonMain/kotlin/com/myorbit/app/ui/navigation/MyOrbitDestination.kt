package com.myorbit.app.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.myorbit.app.ui.theme.MyOrbitIcons

/**
 * The five primary navigation destinations for MyOrbit.
 * Every destination uses a unique, distinct icon.
 */
enum class MyOrbitDestination(
    val label: String,
    val icon: ImageVector,
) {
    Today(label = "Today", icon = MyOrbitIcons.Sun),
    Habits(label = "Habits", icon = MyOrbitIcons.Repeat),
    Tasks(label = "Tasks", icon = MyOrbitIcons.CheckSquare),
    Categories(label = "Categories", icon = MyOrbitIcons.More),
    Insights(label = "Insights", icon = MyOrbitIcons.ChartCombined),
}

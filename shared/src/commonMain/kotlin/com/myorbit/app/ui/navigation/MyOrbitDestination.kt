package com.myorbit.app.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.myorbit.app.ui.theme.MyOrbitIcons

enum class MyOrbitDestination(
    val label: String,
    val icon: ImageVector,
) {
    Home(label = "Home", icon = MyOrbitIcons.Home),
    Track(label = "Track", icon = MyOrbitIcons.Track),
    Plan(label = "Plan", icon = MyOrbitIcons.Plan),
    Insights(label = "Insights", icon = MyOrbitIcons.Insights),
    More(label = "More", icon = MyOrbitIcons.More),
}

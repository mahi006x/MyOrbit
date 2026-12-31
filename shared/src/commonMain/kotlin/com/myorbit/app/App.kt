package com.myorbit.app

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.myorbit.app.di.MyOrbitDependencies
import com.myorbit.app.ui.home.HomeDashboardState
import com.myorbit.app.ui.home.HomeScreen
import com.myorbit.app.ui.navigation.MyOrbitDestination
import com.myorbit.app.ui.navigation.MyOrbitNavigationShell
import com.myorbit.app.ui.screens.InsightsScreen
import com.myorbit.app.ui.screens.MoreScreen
import com.myorbit.app.ui.screens.PlanScreen
import com.myorbit.app.ui.screens.TrackScreen
import com.myorbit.app.ui.theme.MyOrbitTheme
import com.myorbit.app.util.getCurrentDateTimeInfo
import kotlinx.coroutines.delay

@Composable
@Preview
fun App(
    dependencies: MyOrbitDependencies? = null,
) {
    // Dark obsidian theme with magenta/pink accents is the default MyOrbit appearance.
    var isDarkTheme by remember { mutableStateOf(true) }
    var selectedDestination by remember { mutableStateOf(MyOrbitDestination.Home) }
    var dashboardState by remember { mutableStateOf(HomeDashboardState()) }
    var dateTimeInfo by remember { mutableStateOf(getCurrentDateTimeInfo()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            dateTimeInfo = getCurrentDateTimeInfo()
        }
    }

    MyOrbitTheme(darkTheme = isDarkTheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            MyOrbitNavigationShell(
                selectedDestination = selectedDestination,
                onDestinationSelected = { selectedDestination = it },
            ) { isExpandedWidth ->
                Crossfade(
                    targetState = selectedDestination,
                    animationSpec = tween(durationMillis = 180),
                    label = "DestinationCrossfade",
                ) { destination ->
                    when (destination) {
                        MyOrbitDestination.Home -> HomeScreen(
                            state = dashboardState,
                            dateTimeInfo = dateTimeInfo,
                            isDarkTheme = isDarkTheme,
                            isExpandedWidth = isExpandedWidth,
                            onToggleTheme = { isDarkTheme = !isDarkTheme },
                            onTogglePriority = { id ->
                                dashboardState = dashboardState.copy(
                                    priorities = dashboardState.priorities.map { item ->
                                        if (item.id == id) {
                                            item.copy(isCompleted = !item.isCompleted)
                                        } else {
                                            item
                                        }
                                    },
                                )
                            },
                            onNavigate = { target -> selectedDestination = target },
                        )

                        MyOrbitDestination.Track -> TrackScreen(
                            isExpandedWidth = isExpandedWidth,
                            habitRepository = dependencies?.habitRepository,
                        )
                        MyOrbitDestination.Plan -> PlanScreen(isExpandedWidth = isExpandedWidth)
                        MyOrbitDestination.Insights -> InsightsScreen(isExpandedWidth = isExpandedWidth)
                        MyOrbitDestination.More -> MoreScreen(
                            isExpandedWidth = isExpandedWidth,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { isDarkTheme = !isDarkTheme },
                        )
                    }
                }
            }
        }
    }
}

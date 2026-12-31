package com.myorbit.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens

private val CompactBreakpoint = 680.dp

@Composable
fun MyOrbitNavigationShell(
    selectedDestination: MyOrbitDestination,
    onDestinationSelected: (MyOrbitDestination) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (isExpandedWidth: Boolean) -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= CompactBreakpoint

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.primaryBackground),
            ) {
                MyOrbitNavigationRail(
                    selectedDestination = selectedDestination,
                    onDestinationSelected = onDestinationSelected,
                )
                VerticalDivider(color = colors.divider)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    content(true)
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.primaryBackground,
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.navigationBackground),
                    ) {
                        HorizontalDivider(color = colors.divider)
                        MyOrbitBottomBar(
                            selectedDestination = selectedDestination,
                            onDestinationSelected = onDestinationSelected,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    content(false)
                }
            }
        }
    }
}

@Composable
private fun MyOrbitBottomBar(
    selectedDestination: MyOrbitDestination,
    onDestinationSelected: (MyOrbitDestination) -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MyOrbitDestination.entries.forEach { destination ->
            val selected = destination == selectedDestination
            val pillColor by animateColorAsState(
                targetValue = if (selected) colors.accentSubtle else Color.Transparent,
                animationSpec = tween(durationMillis = 180),
                label = "BottomNavPill",
            )
            val tintColor by animateColorAsState(
                targetValue = if (selected) colors.primaryAccent else colors.mutedText,
                animationSpec = tween(durationMillis = 180),
                label = "BottomNavTint",
            )
            val interactionSource = remember { MutableInteractionSource() }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onDestinationSelected(destination) },
                    )
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillColor)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                        tint = tintColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = tintColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MyOrbitNavigationRail(
    selectedDestination: MyOrbitDestination,
    onDestinationSelected: (MyOrbitDestination) -> Unit,
) {
    val colors = MyOrbitThemeTokens.colors

    Column(
        modifier = Modifier
            .width(92.dp)
            .fillMaxHeight()
            .background(colors.navigationBackground)
            .padding(horizontal = 10.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.accentSubtle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MyOrbitIcons.Orbit,
                contentDescription = "MyOrbit",
                tint = colors.primaryAccent,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = "MyOrbit",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )

        Spacer(Modifier.height(16.dp))

        MyOrbitDestination.entries.forEach { destination ->
            val selected = destination == selectedDestination
            val pillColor by animateColorAsState(
                targetValue = if (selected) colors.accentSubtle else Color.Transparent,
                animationSpec = tween(durationMillis = 180),
                label = "RailNavPill",
            )
            val tintColor by animateColorAsState(
                targetValue = if (selected) colors.primaryAccent else colors.mutedText,
                animationSpec = tween(durationMillis = 180),
                label = "RailNavTint",
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(pillColor)
                    .clickable(onClick = { onDestinationSelected(destination) })
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = tintColor,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = tintColor,
                    maxLines = 1,
                )
            }
        }
    }
}

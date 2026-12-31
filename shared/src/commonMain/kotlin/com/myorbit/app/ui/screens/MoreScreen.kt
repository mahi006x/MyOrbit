package com.myorbit.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myorbit.app.ui.theme.MyOrbitIcons
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill
import com.myorbit.app.ui.theme.OrbitSectionHeader
import com.myorbit.app.ui.theme.OrbitSettingsRow

@Composable
fun MoreScreen(
    isExpandedWidth: Boolean,
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isExpandedWidth) 28.dp else 16.dp)
                .padding(top = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OrbitIconBadge(
                    icon = MyOrbitIcons.More,
                    tint = colors.primaryAccent,
                    contentDescription = "More & Settings",
                    size = 46.dp,
                    iconSize = 23.dp,
                )
                Column {
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = "Categories, life modules & settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }

            // Appearance group
            OrbitSectionHeader(title = "Appearance")
            OrbitCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Palette,
                    title = "Dark theme",
                    subtitle = if (isDarkTheme) "Obsidian dark with pink accent" else "Light companion theme",
                    iconTint = colors.primaryAccent,
                    onClick = onToggleTheme,
                    trailing = {
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = { onToggleTheme() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.primaryAccent,
                                uncheckedThumbColor = colors.secondaryText,
                                uncheckedTrackColor = colors.elevatedSurface,
                            ),
                        )
                    },
                )
            }

            // Planned Life OS modules
            OrbitSectionHeader(
                title = "Life OS Modules",
                trailing = {
                    OrbitPill(
                        text = "Planned",
                        containerColor = colors.accentSubtle,
                        contentColor = colors.primaryAccent,
                    )
                },
            )
            OrbitCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Wallet,
                    title = "Personal Finance",
                    subtitle = "Income, expenses, budgets & savings goals",
                    iconTint = OrbitCategoryColors.Finance,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Heart,
                    title = "Health & Fitness",
                    subtitle = "Water, weight, workouts, nutrition & meditation",
                    iconTint = OrbitCategoryColors.Health,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Book,
                    title = "Learning & Reading",
                    subtitle = "Books, reading sessions & courses",
                    iconTint = OrbitCategoryColors.Study,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Journal,
                    title = "Journal & Mood",
                    subtitle = "Daily diary, mood tracking & reflections",
                    iconTint = OrbitCategoryColors.Art,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Clock,
                    title = "Sleep & Screen Time",
                    subtitle = "Sleep logs and future usage insights",
                    iconTint = OrbitCategoryColors.Sports,
                )
            }

            // General / About group
            OrbitSectionHeader(title = "General")
            OrbitCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Bell,
                    title = "Reminders & Notifications",
                    subtitle = "Per-habit schedules stored locally",
                    iconTint = OrbitCategoryColors.Home,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = colors.divider)
                OrbitSettingsRow(
                    icon = MyOrbitIcons.Info,
                    title = "About MyOrbit",
                    subtitle = "Offline-first personal Life OS · v1.0",
                    iconTint = colors.secondaryText,
                )
            }
        }
    }
}

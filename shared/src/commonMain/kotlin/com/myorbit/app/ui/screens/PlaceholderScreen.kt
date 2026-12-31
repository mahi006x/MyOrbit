package com.myorbit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myorbit.app.ui.theme.MyOrbitThemeTokens
import com.myorbit.app.ui.theme.OrbitCard
import com.myorbit.app.ui.theme.OrbitCategoryColors
import com.myorbit.app.ui.theme.OrbitIconBadge
import com.myorbit.app.ui.theme.OrbitPill

@Composable
fun PlaceholderScreen(
    title: String,
    subtitle: String,
    icon: ImageVector,
    plannedItems: List<Pair<String, String>>,
    isExpandedWidth: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MyOrbitThemeTokens.colors
    val headerAccent = when (title.lowercase()) {
        "plan" -> OrbitCategoryColors.Sports
        "insights" -> OrbitCategoryColors.Finance
        else -> colors.primaryAccent
    }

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
                    icon = icon,
                    tint = headerAccent,
                    contentDescription = title,
                    size = 46.dp,
                    iconSize = 23.dp,
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryText,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }

            OrbitCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Planned modules",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryText,
                    )
                    OrbitPill(
                        text = "Coming soon",
                        containerColor = colors.accentSubtle,
                        contentColor = colors.primaryAccent,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plannedItems.forEachIndexed { index, (itemTitle, itemDescription) ->
                        val accentPalette = listOf(
                            OrbitCategoryColors.Work,
                            OrbitCategoryColors.Study,
                            OrbitCategoryColors.Finance,
                            OrbitCategoryColors.Home,
                            OrbitCategoryColors.Art,
                            OrbitCategoryColors.Outdoor,
                        )
                        val itemAccent = accentPalette[index % accentPalette.size]
                        val itemIcon = when {
                            itemTitle.contains("Calendar", ignoreCase = true) -> com.myorbit.app.ui.theme.MyOrbitIcons.Plan
                            itemTitle.contains("Goal", ignoreCase = true) -> com.myorbit.app.ui.theme.MyOrbitIcons.Target
                            itemTitle.contains("Career", ignoreCase = true) -> com.myorbit.app.ui.theme.MyOrbitIcons.GraduationCap
                            itemTitle.contains("Heatmap", ignoreCase = true) -> com.myorbit.app.ui.theme.MyOrbitIcons.Flame
                            itemTitle.contains("Trend", ignoreCase = true) -> com.myorbit.app.ui.theme.MyOrbitIcons.Insights
                            itemTitle.contains("Correlation", ignoreCase = true) -> com.myorbit.app.ui.theme.MyOrbitIcons.Heart
                            else -> icon
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.elevatedSurface)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OrbitIconBadge(
                                icon = itemIcon,
                                tint = itemAccent,
                                contentDescription = itemTitle,
                                size = 34.dp,
                                iconSize = 17.dp,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = itemTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primaryText,
                                )
                                Text(
                                    text = itemDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

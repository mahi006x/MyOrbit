package com.myorbit.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val MyOrbitLightColorScheme = lightColorScheme(
    primary = OrbitIndigo,
    onPrimary = Color.White,
    primaryContainer = OrbitIndigoContainerLight,
    onPrimaryContainer = OrbitIndigoDark,
    secondary = OrbitTeal,
    onSecondary = Color.White,
    secondaryContainer = OrbitTealContainerLight,
    onSecondaryContainer = OrbitTealDark,
    tertiary = OrbitAmber,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = OrbitAmberContainerLight,
    onTertiaryContainer = OrbitAmberDark,
    error = OrbitErrorLight,
    onError = Color.White,
    errorContainer = OrbitErrorContainerLight,
    onErrorContainer = Color(0xFF991B1B),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

val MyOrbitDarkColorScheme = darkColorScheme(
    primary = OrbitIndigoLight,
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = OrbitIndigoContainerDark,
    onPrimaryContainer = OrbitIndigoContainerLight,
    secondary = OrbitTealLight,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = OrbitTealContainerDark,
    onSecondaryContainer = OrbitTealContainerLight,
    tertiary = OrbitAmberLight,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = OrbitAmberContainerDark,
    onTertiaryContainer = OrbitAmberContainerLight,
    error = OrbitErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = OrbitErrorContainerDark,
    onErrorContainer = OrbitErrorContainerLight,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

val MyOrbitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyOrbitTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MyOrbitDarkColorScheme else MyOrbitLightColorScheme

    SystemBarAppearance(isDarkTheme = darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MyOrbitTypography,
        shapes = MyOrbitShapes,
        content = content,
    )
}

package com.myorbit.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val MyOrbitDarkColorScheme = darkColorScheme(
    primary = OrbitPink,
    onPrimary = Color.White,
    primaryContainer = OrbitPinkSoftDark,
    onPrimaryContainer = Color(0xFFFFB2C8),
    secondary = OrbitSuccess,
    onSecondary = Color.White,
    secondaryContainer = OrbitSuccessContainerDark,
    onSecondaryContainer = Color(0xFF7AF0D5),
    tertiary = OrbitWarning,
    onTertiary = Color(0xFF1A1200),
    tertiaryContainer = OrbitWarningContainerDark,
    onTertiaryContainer = Color(0xFFFFDF80),
    error = OrbitError,
    onError = Color.White,
    errorContainer = OrbitErrorContainerDark,
    onErrorContainer = Color(0xFFFFB4AE),
    background = ObsidianBackground,
    onBackground = DarkPrimaryText,
    surface = ObsidianCard,
    onSurface = DarkPrimaryText,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = DarkSecondaryText,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSecondaryBackground,
    surfaceContainer = ObsidianNavigation,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianDivider,
)

val MyOrbitLightColorScheme = lightColorScheme(
    primary = OrbitPink,
    onPrimary = Color.White,
    primaryContainer = OrbitPinkSoftLight,
    onPrimaryContainer = OrbitPinkDark,
    secondary = Color(0xFF009677),
    onSecondary = Color.White,
    secondaryContainer = OrbitSuccessContainerLight,
    onSecondaryContainer = Color(0xFF005C48),
    tertiary = Color(0xFFC98C00),
    onTertiary = Color.White,
    tertiaryContainer = OrbitWarningContainerLight,
    onTertiaryContainer = Color(0xFF6B4A00),
    error = Color(0xFFD32F2F),
    onError = Color.White,
    errorContainer = OrbitErrorContainerLight,
    onErrorContainer = Color(0xFF8C1D18),
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightCard,
    onSurface = LightPrimaryText,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightNavigation,
    surfaceContainerHigh = LightCard,
    surfaceContainerHighest = LightElevated,
    outline = LightOutline,
    outlineVariant = LightDivider,
)

val MyOrbitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private val LocalMyOrbitColors = staticCompositionLocalOf { DarkMyOrbitColors }

object MyOrbitThemeTokens {
    val colors: MyOrbitColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMyOrbitColors.current
}

@Composable
fun MyOrbitTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MyOrbitDarkColorScheme else MyOrbitLightColorScheme
    val orbitColors = if (darkTheme) DarkMyOrbitColors else LightMyOrbitColors

    SystemBarAppearance(isDarkTheme = darkTheme)

    CompositionLocalProvider(LocalMyOrbitColors provides orbitColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MyOrbitTypography,
            shapes = MyOrbitShapes,
            content = content,
        )
    }
}

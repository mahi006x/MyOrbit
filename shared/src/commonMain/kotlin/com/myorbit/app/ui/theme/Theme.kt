package com.myorbit.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.myorbit.app.data.model.OrbitAccentOption

fun myOrbitDarkColorScheme(accent: OrbitAccentOption = OrbitAccentOption.PINK): ColorScheme =
    darkColorScheme(
        primary = accent.primaryColor,
        onPrimary = accent.onAccentColor,
        primaryContainer = accent.subtleColor,
        onPrimaryContainer = accent.primaryColor,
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

fun myOrbitDarkColors(accent: OrbitAccentOption = OrbitAccentOption.PINK): MyOrbitColors =
    DarkMyOrbitColors.copy(
        primaryAccent = accent.primaryColor,
        secondaryAccent = accent.secondaryColor,
        accentSubtle = accent.subtleColor,
        onAccent = accent.onAccentColor,
    )

val MyOrbitDarkColorScheme = myOrbitDarkColorScheme(OrbitAccentOption.PINK)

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

/**
 * Always uses MyOrbit's black obsidian dark palette with the user-selected [accent] color.
 */
@Composable
fun MyOrbitTheme(
    darkTheme: Boolean = true,
    accent: OrbitAccentOption = OrbitAccentOption.PINK,
    content: @Composable () -> Unit,
) {
    val colorScheme = myOrbitDarkColorScheme(accent)
    val orbitColors = myOrbitDarkColors(accent)

    SystemBarAppearance(isDarkTheme = true)

    CompositionLocalProvider(LocalMyOrbitColors provides orbitColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MyOrbitTypography,
            shapes = MyOrbitShapes,
            content = content,
        )
    }
}

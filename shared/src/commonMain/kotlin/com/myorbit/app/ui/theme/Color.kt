package com.myorbit.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Reference Dark Palette
val ObsidianBackground = Color(0xFF101010)
val ObsidianSecondaryBackground = Color(0xFF151515)
val ObsidianNavigation = Color(0xFF1C1C1C)
val ObsidianCard = Color(0xFF202020)
val ObsidianElevated = Color(0xFF252525)
val ObsidianDivider = Color(0xFF292929)
val ObsidianOutline = Color(0xFF333333)

// Primary Brand Accents (Pink / Magenta)
val OrbitPink = Color(0xFFE91E63)
val OrbitPinkDark = Color(0xFFC2185B)
val OrbitPinkSoftDark = Color(0xFF3A1624)
val OrbitPinkSoftLight = Color(0xFFFCE4EC)

// Semantic Colors
val OrbitSuccess = Color(0xFF00B894)
val OrbitSuccessContainerDark = Color(0xFF0D2F28)
val OrbitSuccessContainerLight = Color(0xFFD5F5EC)

val OrbitWarning = Color(0xFFFFB300)
val OrbitWarningContainerDark = Color(0xFF332707)
val OrbitWarningContainerLight = Color(0xFFFFF3CC)

val OrbitError = Color(0xFFF44336)
val OrbitErrorContainerDark = Color(0xFF3A1614)
val OrbitErrorContainerLight = Color(0xFFFDE8E6)

// Text Neutrals — Dark
val DarkPrimaryText = Color(0xFFFFFFFF)
val DarkSecondaryText = Color(0xFFAAAAAA)
val DarkMutedText = Color(0xFF777777)

// Light Companion Palette (preserved for optional light theme toggle)
val LightBackground = Color(0xFFF6F6F8)
val LightSecondaryBackground = Color(0xFFEEEEF2)
val LightNavigation = Color(0xFFFFFFFF)
val LightCard = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFF2F2F6)
val LightDivider = Color(0xFFE4E4EA)
val LightOutline = Color(0xFFD2D2DC)
val LightPrimaryText = Color(0xFF141418)
val LightSecondaryText = Color(0xFF5C5C68)
val LightMutedText = Color(0xFF8A8A96)

/**
 * Colorful rounded-square category accent palette matching the MyOrbit redesign.
 */
object OrbitCategoryColors {
    val Work = Color(0xFF2ECC71)
    val Study = Color(0xFF9B59B6)
    val Health = Color(0xFFA3E635)
    val Finance = Color(0xFF00B894)
    val Art = Color(0xFFE91E63)
    val Sports = Color(0xFF3B82F6)
    val Nutrition = Color(0xFFF97316)
    val Home = Color(0xFFFFB300)
    val Outdoor = Color(0xFFFF5722)
    val Other = Color(0xFFF44336)

    fun forCategory(name: String): Color = when (name.trim().lowercase()) {
        "work", "tasks", "career", "projects" -> Work
        "study", "dsa", "learning", "reading", "books" -> Study
        "health", "fitness", "wellness", "sleep" -> Health
        "finance", "money", "budget", "budgets" -> Finance
        "art", "creative", "journal", "mood" -> Art
        "sports", "workout", "exercise" -> Sports
        "nutrition", "food", "water", "hydration" -> Nutrition
        "home", "routine", "habits" -> Home
        "outdoor", "walk", "run" -> Outdoor
        "other" -> Other
        else -> OrbitPink
    }
}

/**
 * Centralized semantic color tokens consumed across all MyOrbit screens.
 */
@Immutable
data class MyOrbitColors(
    val primaryBackground: Color,
    val secondaryBackground: Color,
    val navigationBackground: Color,
    val cardBackground: Color,
    val elevatedSurface: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val accentSubtle: Color,
    val onAccent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val divider: Color,
    val outline: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color,
)

val DarkMyOrbitColors = MyOrbitColors(
    primaryBackground = ObsidianBackground,
    secondaryBackground = ObsidianSecondaryBackground,
    navigationBackground = ObsidianNavigation,
    cardBackground = ObsidianCard,
    elevatedSurface = ObsidianElevated,
    primaryAccent = OrbitPink,
    secondaryAccent = OrbitPinkDark,
    accentSubtle = OrbitPinkSoftDark,
    onAccent = Color.White,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    mutedText = DarkMutedText,
    divider = ObsidianDivider,
    outline = ObsidianOutline,
    success = OrbitSuccess,
    successContainer = OrbitSuccessContainerDark,
    warning = OrbitWarning,
    warningContainer = OrbitWarningContainerDark,
    error = OrbitError,
    errorContainer = OrbitErrorContainerDark,
)

val LightMyOrbitColors = MyOrbitColors(
    primaryBackground = LightBackground,
    secondaryBackground = LightSecondaryBackground,
    navigationBackground = LightNavigation,
    cardBackground = LightCard,
    elevatedSurface = LightElevated,
    primaryAccent = OrbitPink,
    secondaryAccent = OrbitPinkDark,
    accentSubtle = OrbitPinkSoftLight,
    onAccent = Color.White,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    mutedText = LightMutedText,
    divider = LightDivider,
    outline = LightOutline,
    success = Color(0xFF007F65),
    successContainer = OrbitSuccessContainerLight,
    warning = Color(0xFF8A5D00),
    warningContainer = OrbitWarningContainerLight,
    error = Color(0xFFC62828),
    errorContainer = OrbitErrorContainerLight,
)

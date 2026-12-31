package com.myorbit.app.data.model

import androidx.compose.ui.graphics.Color

/**
 * User-selectable accent palettes for MyOrbit's dark obsidian interface.
 * Every option defines an accessible [onAccent] text/icon color with high contrast.
 */
enum class OrbitAccentOption(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val subtleHex: Long,
    val onAccentHex: Long,
) {
    PINK("Pink", 0xFFE91E63, 0xFFC2185B, 0xFF3A1624, 0xFFFFFFFF),
    RED("Red", 0xFFE53935, 0xFFC62828, 0xFF3A1614, 0xFFFFFFFF),
    ORANGE("Orange", 0xFFFF7043, 0xFFE64A19, 0xFF3A1E12, 0xFF141414),
    AMBER("Amber", 0xFFFFB300, 0xFFF59E0B, 0xFF332707, 0xFF141414),
    GREEN("Green", 0xFF2ECC71, 0xFF22A95B, 0xFF123222, 0xFF141414),
    TEAL("Teal", 0xFF14B8A6, 0xFF0D9488, 0xFF0D2F2B, 0xFF141414),
    BLUE("Blue", 0xFF3B82F6, 0xFF2563EB, 0xFF132542, 0xFFFFFFFF),
    PURPLE("Purple", 0xFFA855F7, 0xFF7E22CE, 0xFF2C1642, 0xFFFFFFFF);

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val subtleColor: Color get() = Color(subtleHex)
    val onAccentColor: Color get() = Color(onAccentHex)

    companion object {
        fun fromStorage(raw: String?): OrbitAccentOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PINK
    }
}

enum class SortCriterion(val label: String) {
    PRIORITY("Priority"),
    TIME("Time"),
    ALPHABETICAL("Alphabetical"),
    NONE("None");

    companion object {
        fun fromStorage(raw: String?, fallback: SortCriterion): SortCriterion =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback
    }
}

enum class CompletedBehavior(val label: String) {
    KEEP_IN_PLACE("Keep in place"),
    SEND_TO_BOTTOM("Send to bottom"),
    HIDE("Hide");

    companion object {
        fun fromStorage(raw: String?): CompletedBehavior =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SEND_TO_BOTTOM
    }
}

data class ListSortRule(
    val first: SortCriterion,
    val second: SortCriterion,
)

/**
 * Immutable snapshot of persisted MyOrbit user settings.
 */
data class MyOrbitSettings(
    val accent: OrbitAccentOption = OrbitAccentOption.PINK,
    val taskSort: ListSortRule = ListSortRule(SortCriterion.PRIORITY, SortCriterion.TIME),
    val habitSort: ListSortRule = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
    val recurringTaskSort: ListSortRule = ListSortRule(SortCriterion.PRIORITY, SortCriterion.ALPHABETICAL),
    val completedBehavior: CompletedBehavior = CompletedBehavior.SEND_TO_BOTTOM,
    val dailySummaryEnabled: Boolean = false,
    val dailySummaryTime: String = "08:00",
)

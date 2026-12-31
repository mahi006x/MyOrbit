package com.myorbit.app.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.myorbit.app.ui.theme.MyOrbitIcons

/**
 * Immutable domain model representing a habit/task category persisted in SQLite.
 */
data class CategoryItem(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val isDefault: Boolean,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/**
 * Stable predefined category definitions seeded once into SQLite via INSERT OR IGNORE.
 */
object DefaultCategories {
    val entries: List<CategoryItem> = listOf(
        CategoryItem("default-quit", "Quit a bad habit", "target", "#E53935", isDefault = true, sortOrder = 0),
        CategoryItem("default-art", "Art", "palette", "#FF3B5C", isDefault = true, sortOrder = 1),
        CategoryItem("default-task", "Task", "clock", "#E91E63", isDefault = true, sortOrder = 2),
        CategoryItem("default-meditation", "Meditation", "orbit", "#D81B9C", isDefault = true, sortOrder = 3),
        CategoryItem("default-study", "Study", "graduation", "#9575CD", isDefault = true, sortOrder = 4),
        CategoryItem("default-sports", "Sports", "flame", "#448AFF", isDefault = true, sortOrder = 5),
        CategoryItem("default-entertainment", "Entertainment", "search", "#00ACC1", isDefault = true, sortOrder = 6),
        CategoryItem("default-social", "Social", "bell", "#00B894", isDefault = true, sortOrder = 7),
        CategoryItem("default-finance", "Finance", "wallet", "#00A86B", isDefault = true, sortOrder = 8),
        CategoryItem("default-health", "Health", "heart", "#7CB342", isDefault = true, sortOrder = 9),
        CategoryItem("default-work", "Work", "check_square", "#8BC34A", isDefault = true, sortOrder = 10),
        CategoryItem("default-nutrition", "Nutrition", "sun", "#FF9800", isDefault = true, sortOrder = 11),
        CategoryItem("default-home", "Home", "home", "#F57C00", isDefault = true, sortOrder = 12),
        CategoryItem("default-outdoor", "Outdoor", "moon", "#D85D2A", isDefault = true, sortOrder = 13),
        CategoryItem("default-other", "Other", "more", "#E64A19", isDefault = true, sortOrder = 14),
    )
}

/**
 * Curated icon options mapped to existing [MyOrbitIcons] vector assets.
 */
object CategoryVisuals {
    val iconOptions: List<Pair<String, ImageVector>> = listOf(
        "target" to MyOrbitIcons.Target,
        "palette" to MyOrbitIcons.Palette,
        "clock" to MyOrbitIcons.Clock,
        "orbit" to MyOrbitIcons.Orbit,
        "graduation" to MyOrbitIcons.GraduationCap,
        "flame" to MyOrbitIcons.Flame,
        "search" to MyOrbitIcons.Search,
        "book" to MyOrbitIcons.Book,
        "wallet" to MyOrbitIcons.Wallet,
        "heart" to MyOrbitIcons.Heart,
        "check_square" to MyOrbitIcons.CheckSquare,
        "home" to MyOrbitIcons.Home,
        "journal" to MyOrbitIcons.Journal,
        "bell" to MyOrbitIcons.Bell,
        "sun" to MyOrbitIcons.Sun,
        "moon" to MyOrbitIcons.Moon,
        "more" to MyOrbitIcons.More,
    )

    val colorOptions: List<String> = listOf(
        "#E53935",
        "#FF3B5C",
        "#E91E63",
        "#D81B9C",
        "#9575CD",
        "#448AFF",
        "#00ACC1",
        "#00B894",
        "#00A86B",
        "#7CB342",
        "#8BC34A",
        "#FF9800",
        "#F57C00",
        "#D85D2A",
        "#E64A19",
    )

    fun resolveIcon(iconKey: String): ImageVector =
        iconOptions.firstOrNull { it.first == iconKey }?.second ?: MyOrbitIcons.More

    fun parseColor(hex: String, fallback: Color = Color(0xFFE91E63)): Color {
        val cleaned = hex.trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { Color(0xFF000000L or it) } ?: fallback
            8 -> cleaned.toLongOrNull(16)?.let { Color(it) } ?: fallback
            else -> fallback
        }
    }
}

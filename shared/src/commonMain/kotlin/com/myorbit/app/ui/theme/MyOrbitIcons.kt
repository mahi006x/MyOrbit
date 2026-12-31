package com.myorbit.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight Material-style vector icons defined in commonMain so MyOrbit
 * requires zero extra icon artifact dependencies on Android or Desktop.
 */
object MyOrbitIcons {

    private fun outlineIcon(
        name: String,
        strokeWidth: Float = 2f,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private val strokeColor = SolidColor(Color.Black)

    // Navigation destinations
    val Home: ImageVector by lazy {
        outlineIcon("Home") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5f, 9.5f)
                verticalLineTo(20f)
                horizontalLineTo(10f)
                verticalLineTo(14.5f)
                horizontalLineTo(14f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(9.5f)
            }
        }
    }

    val Track: ImageVector by lazy {
        outlineIcon("Track") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Check circle
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, -18f)
                moveTo(8.5f, 12.5f)
                lineTo(11f, 15f)
                lineTo(15.5f, 9.5f)
            }
        }
    }

    val Plan: ImageVector by lazy {
        outlineIcon("Plan") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Calendar
                moveTo(5f, 5f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 10f)
                horizontalLineTo(19f)
                moveTo(8.5f, 3f)
                verticalLineTo(6.5f)
                moveTo(15.5f, 3f)
                verticalLineTo(6.5f)
                moveTo(9f, 14f)
                horizontalLineTo(11f)
                moveTo(13f, 14f)
                horizontalLineTo(15f)
            }
        }
    }

    val Insights: ImageVector by lazy {
        outlineIcon("Insights") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 20f)
                horizontalLineTo(20f)
                moveTo(6.5f, 16f)
                verticalLineTo(12f)
                moveTo(12f, 16f)
                verticalLineTo(7f)
                moveTo(17.5f, 16f)
                verticalLineTo(10f)
            }
        }
    }

    val More: ImageVector by lazy {
        outlineIcon("More") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    // Theme toggle icons
    val Sun: ImageVector by lazy {
        outlineIcon("Sun") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 8f)
                arcToRelative(4f, 4f, 0f, true, false, 0f, 8f)
                arcToRelative(4f, 4f, 0f, true, false, 0f, -8f)
                moveTo(12f, 2.5f)
                verticalLineTo(4.5f)
                moveTo(12f, 19.5f)
                verticalLineTo(21.5f)
                moveTo(4.5f, 12f)
                horizontalLineTo(2.5f)
                moveTo(21.5f, 12f)
                horizontalLineTo(19.5f)
                moveTo(5.6f, 5.6f)
                lineTo(7f, 7f)
                moveTo(17f, 17f)
                lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f)
                lineTo(17f, 7f)
                moveTo(7f, 17f)
                lineTo(5.6f, 18.4f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        outlineIcon("Moon") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20.5f, 14.2f)
                arcToRelative(8.5f, 8.5f, 0f, true, true, -10.7f, -10.7f)
                arcToRelative(6.5f, 6.5f, 0f, false, false, 10.7f, 10.7f)
                close()
            }
        }
    }

    // Dashboard & module icons
    val Flame: ImageVector by lazy {
        outlineIcon("Flame") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                curveTo(12f, 3f, 17.5f, 7.5f, 17.5f, 13f)
                arcToRelative(5.5f, 5.5f, 0f, true, true, -11f, 0f)
                curveTo(6.5f, 10.2f, 8.2f, 8f, 9.5f, 6.8f)
                curveTo(9.5f, 8.5f, 10.5f, 9.5f, 11f, 9.5f)
                curveTo(11.5f, 7f, 12f, 3f, 12f, 3f)
                close()
            }
        }
    }

    val CheckSquare: ImageVector by lazy {
        outlineIcon("CheckSquare") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(8f, 12.5f)
                lineTo(10.8f, 15.2f)
                lineTo(16f, 9.5f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        outlineIcon("Clock") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, -18f)
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val Book: ImageVector by lazy {
        outlineIcon("Book") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 5.5f)
                curveTo(4f, 4.7f, 4.7f, 4f, 5.5f, 4f)
                horizontalLineTo(10.5f)
                curveTo(11.3f, 4f, 12f, 4.7f, 12f, 5.5f)
                verticalLineTo(19.5f)
                curveTo(11.5f, 18.8f, 10.7f, 18.5f, 9.8f, 18.5f)
                horizontalLineTo(4f)
                close()
                moveTo(20f, 5.5f)
                curveTo(20f, 4.7f, 19.3f, 4f, 18.5f, 4f)
                horizontalLineTo(13.5f)
                curveTo(12.7f, 4f, 12f, 4.7f, 12f, 5.5f)
                verticalLineTo(19.5f)
                curveTo(12.5f, 18.8f, 13.3f, 18.5f, 14.2f, 18.5f)
                horizontalLineTo(20f)
                close()
            }
        }
    }

    val Target: ImageVector by lazy {
        outlineIcon("Target") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, -18f)
                moveTo(12f, 7.5f)
                arcToRelative(4.5f, 4.5f, 0f, true, false, 0f, 9f)
                arcToRelative(4.5f, 4.5f, 0f, true, false, 0f, -9f)
                moveTo(12f, 11.5f)
                arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, 1f)
                arcToRelative(0.5f, 0.5f, 0f, true, false, 0f, -1f)
            }
        }
    }

    val Wallet: ImageVector by lazy {
        outlineIcon("Wallet") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 7f)
                lineTo(17f, 4.5f)
                verticalLineTo(7f)
                moveTo(15f, 13f)
                horizontalLineTo(20f)
            }
        }
    }

    val Heart: ImageVector by lazy {
        outlineIcon("Heart") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 20f)
                curveTo(12f, 20f, 4f, 14.8f, 4f, 9.2f)
                curveTo(4f, 6.4f, 6.1f, 4.5f, 8.6f, 4.5f)
                curveTo(10.2f, 4.5f, 11.4f, 5.4f, 12f, 6.6f)
                curveTo(12.6f, 5.4f, 13.8f, 4.5f, 15.4f, 4.5f)
                curveTo(17.9f, 4.5f, 20f, 6.4f, 20f, 9.2f)
                curveTo(20f, 14.8f, 12f, 20f, 12f, 20f)
                close()
            }
        }
    }

    val Journal: ImageVector by lazy {
        outlineIcon("Journal") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 3.5f)
                horizontalLineTo(18f)
                verticalLineTo(20.5f)
                horizontalLineTo(6f)
                close()
                moveTo(9.5f, 8f)
                horizontalLineTo(14.5f)
                moveTo(9.5f, 12f)
                horizontalLineTo(14.5f)
                moveTo(9.5f, 16f)
                horizontalLineTo(12.5f)
            }
        }
    }

    val GraduationCap: ImageVector by lazy {
        outlineIcon("GraduationCap") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.5f, 9.5f)
                lineTo(12f, 5f)
                lineTo(21.5f, 9.5f)
                lineTo(12f, 14f)
                close()
                moveTo(6.5f, 11.5f)
                verticalLineTo(16.5f)
                curveTo(6.5f, 16.5f, 9f, 19f, 12f, 19f)
                curveTo(15f, 19f, 17.5f, 16.5f, 17.5f, 16.5f)
                verticalLineTo(11.5f)
            }
        }
    }

    val Orbit: ImageVector by lazy {
        outlineIcon("Orbit") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 9.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, 5f)
                arcToRelative(2.5f, 2.5f, 0f, true, false, 0f, -5f)
                moveTo(3.5f, 12f)
                arcToRelative(8.5f, 3.6f, -20f, true, false, 17f, 0f)
                arcToRelative(8.5f, 3.6f, -20f, true, false, -17f, 0f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        outlineIcon("Plus") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Search: ImageVector by lazy {
        outlineIcon("Search") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(11f, 4f)
                arcToRelative(7f, 7f, 0f, true, false, 0f, 14f)
                arcToRelative(7f, 7f, 0f, true, false, 0f, -14f)
                moveTo(20f, 20f)
                lineTo(16.2f, 16.2f)
            }
        }
    }

    val Filter: ImageVector by lazy {
        outlineIcon("Filter") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                moveTo(7f, 12f)
                horizontalLineTo(17f)
                moveTo(10f, 18f)
                horizontalLineTo(14f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        outlineIcon("Palette") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                curveTo(13.2f, 21f, 14f, 20.1f, 14f, 19f)
                curveTo(14f, 18.4f, 13.8f, 17.9f, 13.5f, 17.5f)
                curveTo(13.2f, 17.1f, 13f, 16.6f, 13f, 16f)
                curveTo(13f, 14.9f, 13.9f, 14f, 15f, 14f)
                horizontalLineTo(17.5f)
                curveTo(19.4f, 14f, 21f, 12.4f, 21f, 10.5f)
                curveTo(21f, 6.4f, 17f, 3f, 12f, 3f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        outlineIcon("Bell") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 16f)
                verticalLineTo(11f)
                arcToRelative(6f, 6f, 0f, true, true, 12f, 0f)
                verticalLineTo(16f)
                lineTo(20f, 18f)
                horizontalLineTo(4f)
                close()
                moveTo(10f, 21f)
                horizontalLineTo(14f)
            }
        }
    }

    val Info: ImageVector by lazy {
        outlineIcon("Info") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, 18f)
                arcToRelative(9f, 9f, 0f, true, false, 0f, -18f)
                moveTo(12f, 11f)
                verticalLineTo(16f)
                moveTo(12f, 8f)
                verticalLineTo(8.1f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        outlineIcon("Repeat") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(17f, 2f)
                lineTo(21f, 6f)
                lineTo(17f, 10f)
                moveTo(3f, 11f)
                verticalLineTo(9f)
                arcToRelative(3f, 3f, 0f, false, true, 3f, -3f)
                horizontalLineTo(21f)
                moveTo(7f, 22f)
                lineTo(3f, 18f)
                lineTo(7f, 14f)
                moveTo(21f, 13f)
                verticalLineTo(15f)
                arcToRelative(3f, 3f, 0f, false, true, -3f, 3f)
                horizontalLineTo(3f)
            }
        }
    }

    val ChartCombined: ImageVector by lazy {
        outlineIcon("ChartCombined") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 19f)
                verticalLineTo(15f)
                moveTo(9f, 19f)
                verticalLineTo(13f)
                moveTo(14f, 19f)
                verticalLineTo(11f)
                moveTo(19f, 19f)
                verticalLineTo(9f)
                moveTo(3f, 11f)
                lineTo(9f, 6f)
                lineTo(14f, 9f)
                lineTo(21f, 4f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        outlineIcon("Settings") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 9f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, 6f)
                arcToRelative(3f, 3f, 0f, true, false, 0f, -6f)
                moveTo(19.4f, 15f)
                lineTo(21f, 12f)
                lineTo(19.4f, 9f)
                lineTo(19.8f, 6.2f)
                lineTo(17.1f, 4.6f)
                lineTo(14.5f, 5.5f)
                lineTo(12f, 3.5f)
                lineTo(9.5f, 5.5f)
                lineTo(6.9f, 4.6f)
                lineTo(4.2f, 6.2f)
                lineTo(4.6f, 9f)
                lineTo(3f, 12f)
                lineTo(4.6f, 15f)
                lineTo(4.2f, 17.8f)
                lineTo(6.9f, 19.4f)
                lineTo(9.5f, 18.5f)
                lineTo(12f, 20.5f)
                lineTo(14.5f, 18.5f)
                lineTo(17.1f, 19.4f)
                lineTo(19.8f, 17.8f)
                close()
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        outlineIcon("ChevronRight") {
            path(
                stroke = strokeColor,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }
}

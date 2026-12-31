package com.myorbit.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Pure Compose rendering of `design/myorbit-icon.svg`.
 * The orbital ring and core follow [accentColor] (defaulting to the selected theme accent),
 * while the satellite remains white and the background stays dark (`#1E1E1E`).
 */
@Composable
fun MyOrbitLogo(
    modifier: Modifier = Modifier,
    accentColor: Color = MyOrbitThemeTokens.colors.primaryAccent,
    backgroundColor: Color = MyOrbitLogoBackground,
    satelliteColor: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h) / 512f
        val offsetX = (w - 512f * s) / 2f
        val offsetY = (h - 512f * s) / 2f
        val center = Offset(offsetX + 256f * s, offsetY + 256f * s)

        // Background rounded square: rect(0, 0, 512, 512, rx=112)
        drawRoundRect(
            color = backgroundColor,
            topLeft = Offset(offsetX, offsetY),
            size = Size(512f * s, 512f * s),
            cornerRadius = CornerRadius(112f * s, 112f * s),
        )

        // Orbit ellipse: cx=256, cy=256, rx=170, ry=72, rotate(-28), strokeWidth=28
        rotate(degrees = -28f, pivot = center) {
            drawOval(
                color = accentColor,
                topLeft = Offset(center.x - 170f * s, center.y - 72f * s),
                size = Size(340f * s, 144f * s),
                style = Stroke(width = 28f * s),
            )
        }

        // Planet core circle: cx=256, cy=256, r=50
        drawCircle(
            color = accentColor,
            radius = 50f * s,
            center = center,
        )

        // Satellite circle: cx=406, cy=176, r=34, fill=#FFFFFF, stroke=#1E1E1E, strokeWidth=14
        val satCenter = Offset(offsetX + 406f * s, offsetY + 176f * s)
        drawCircle(
            color = satelliteColor,
            radius = 34f * s,
            center = satCenter,
        )
        drawCircle(
            color = backgroundColor,
            radius = 34f * s,
            center = satCenter,
            style = Stroke(width = 14f * s),
        )
    }
}

private val MyOrbitLogoBackground = Color(0xFF1E1E1E)

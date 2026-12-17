package com.example.ui.welcome.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CharterBlueStart
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.MoonWhite
import com.example.ui.theme.NightBase
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyTop

private data class SkyStar(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val alpha: Float,
)

private data class SkylineBlock(
    val xFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val hasAmberLights: Boolean,
)

@Composable
fun NightHighwayBackdrop(
    modifier: Modifier = Modifier,
) {
    val stars = remember {
        listOf(
            SkyStar(0.08f, 0.06f, 1.4f, 0.45f),
            SkyStar(0.15f, 0.13f, 2.0f, 0.65f),
            SkyStar(0.22f, 0.05f, 1.2f, 0.40f),
            SkyStar(0.29f, 0.19f, 1.6f, 0.55f),
            SkyStar(0.36f, 0.08f, 1.1f, 0.35f),
            SkyStar(0.45f, 0.23f, 2.2f, 0.70f),
            SkyStar(0.56f, 0.06f, 1.3f, 0.45f),
            SkyStar(0.64f, 0.16f, 1.7f, 0.50f),
            SkyStar(0.72f, 0.25f, 1.2f, 0.40f),
            SkyStar(0.89f, 0.07f, 1.5f, 0.55f),
            SkyStar(0.93f, 0.21f, 2.1f, 0.60f),
            SkyStar(0.11f, 0.29f, 1.8f, 0.50f),
            SkyStar(0.84f, 0.31f, 1.4f, 0.45f),
            SkyStar(0.41f, 0.34f, 1.9f, 0.40f),
            SkyStar(0.68f, 0.37f, 1.5f, 0.35f),
        )
    }

    val skyline = remember {
        listOf(
            SkylineBlock(0.00f, 0.12f, 0.11f, true),
            SkylineBlock(0.10f, 0.11f, 0.15f, false),
            SkylineBlock(0.20f, 0.14f, 0.09f, true),
            SkylineBlock(0.33f, 0.10f, 0.13f, true),
            SkylineBlock(0.42f, 0.15f, 0.08f, false),
            SkylineBlock(0.56f, 0.12f, 0.14f, true),
            SkylineBlock(0.67f, 0.13f, 0.10f, false),
            SkylineBlock(0.79f, 0.11f, 0.16f, true),
            SkylineBlock(0.89f, 0.12f, 0.12f, true),
        )
    }

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to SkyTop,
                    0.28f to SkyMid,
                    0.56f to NightBase,
                    1.0f to NightBase,
                ),
            ),
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Nocturnal gradient sky fading to deep obsidian
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to SkyTop,
                        0.28f to SkyMid,
                        0.56f to NightBase,
                        1.0f to NightBase,
                    ),
                ),
            )

            // Soft glowing moon in upper-right sky
            val moonCenter = Offset(x = w * 0.82f, y = h * 0.13f)
            val moonRadius = (w * 0.072f).coerceIn(22.dp.toPx(), 34.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MoonWhite.copy(alpha = 0.22f),
                        MoonWhite.copy(alpha = 0.07f),
                        Color.Transparent,
                    ),
                    center = moonCenter,
                    radius = moonRadius * 3.4f,
                ),
                center = moonCenter,
                radius = moonRadius * 3.4f,
            )
            drawCircle(
                color = MoonWhite.copy(alpha = 0.92f),
                center = moonCenter,
                radius = moonRadius,
            )
            // Subtle moon craters
            drawCircle(
                color = SkyTop.copy(alpha = 0.14f),
                center = moonCenter + Offset(-moonRadius * 0.28f, -moonRadius * 0.18f),
                radius = moonRadius * 0.22f,
            )
            drawCircle(
                color = SkyTop.copy(alpha = 0.11f),
                center = moonCenter + Offset(moonRadius * 0.30f, moonRadius * 0.24f),
                radius = moonRadius * 0.16f,
            )
            drawCircle(
                color = SkyTop.copy(alpha = 0.09f),
                center = moonCenter + Offset(moonRadius * 0.16f, -moonRadius * 0.38f),
                radius = moonRadius * 0.10f,
            )

            // Twinkling stars
            stars.forEach { star ->
                drawCircle(
                    color = MoonWhite.copy(alpha = star.alpha),
                    center = Offset(w * star.xFraction, h * star.yFraction),
                    radius = star.radiusDp.dp.toPx(),
                )
            }

            // Subtle distant city & highway silhouette along the bottom edge
            skyline.forEach { block ->
                val bx = w * block.xFraction
                val bw = w * block.widthFraction
                val bh = h * block.heightFraction
                val by = h - bh
                drawRect(
                    color = Color(0xFF11161E),
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh),
                )
                // Tiny warm/cool lit windows
                val windowSize = 3.dp.toPx()
                val cols = 2
                val rows = 3
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val wx = bx + bw * (0.24f + c * 0.42f)
                        val wy = by + bh * (0.18f + r * 0.22f)
                        val windowColor = if ((r + c) % 2 == 0 && block.hasAmberLights) {
                            HighwayGold.copy(alpha = 0.24f)
                        } else {
                            ElectricCyan.copy(alpha = 0.16f)
                        }
                        drawRoundRect(
                            color = windowColor,
                            topLeft = Offset(wx, wy),
                            size = Size(windowSize, windowSize),
                            cornerRadius = CornerRadius(1.dp.toPx()),
                        )
                    }
                }
            }

            // Subtle distant highway ribbon glow at the very bottom
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        CharterBlueStart.copy(alpha = 0.06f),
                        NightBase.copy(alpha = 0.85f),
                    ),
                    startY = h * 0.84f,
                    endY = h,
                ),
                topLeft = Offset(0f, h * 0.84f),
                size = Size(w, h * 0.16f),
            )
        }
    }
}

/**
 * Custom geometric segmented gold Highway Trucker emblem inspired by the
 * clean stacked chevron silhouette in the reference styling.
 */
@Composable
fun HighwayEmblem(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(76.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Outer twin-lane perspective highway chevron
        val outerPath = Path().apply {
            moveTo(cx, h * 0.06f)
            lineTo(w * 0.90f, h * 0.92f)
            lineTo(w * 0.64f, h * 0.92f)
            lineTo(cx, h * 0.48f)
            lineTo(w * 0.36f, h * 0.92f)
            lineTo(w * 0.10f, h * 0.92f)
            close()
        }
        drawPath(
            path = outerPath,
            color = HighwayGold,
        )

        // Clean horizontal cut lines matching the segmented geometric badge look
        val cutColor = Color(0xFF1A2630)
        val cutHeight = h * 0.032f
        listOf(0.32f, 0.54f, 0.74f).forEach { yFraction ->
            drawRect(
                color = cutColor,
                topLeft = Offset(0f, h * yFraction),
                size = Size(w, cutHeight),
            )
        }

        // Crisp center highway dash markers inside the inner chevron gap
        drawRoundRect(
            color = HighwayGold,
            topLeft = Offset(cx - w * 0.025f, h * 0.62f),
            size = Size(w * 0.05f, h * 0.11f),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
        drawRoundRect(
            color = HighwayGold,
            topLeft = Offset(cx - w * 0.028f, h * 0.78f),
            size = Size(w * 0.056f, h * 0.14f),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}

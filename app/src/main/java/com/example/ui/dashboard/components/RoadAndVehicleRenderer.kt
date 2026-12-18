package com.example.ui.dashboard.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import kotlin.math.sin

enum class VehicleKind {
    SEDAN,
    SUV,
    BUS,
    SEMI_TRUCK,
}

enum class TravelDirection(val angleDeg: Float) {
    NORTH(-90f),
    SOUTH(90f),
    EAST(0f),
    WEST(180f),
}

enum class SignalPhase {
    NS_GREEN,
    NS_AMBER,
    EW_GREEN,
    EW_AMBER,
}

enum class RoofStyle {
    TAR_MEMBRANE,
    CORRUGATED_STEEL,
    PITCHED_SLATE,
    GLASS_ATRIUM,
    CONCRETE_TERRACE,
}

/**
 * Draws realistic nocturnal ocean water with bathymetric depth, gentle wave crests,
 * moonlit water shimmer, and shoreline wake.
 */
fun DrawScope.drawRealisticWaterBackground(
    canvasWidth: Float,
    canvasHeight: Float,
    waterPhase: Float,
    scale: Float,
) {
    // Deep-to-coastal bathymetric ocean gradient
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF15364A),
                Color(0xFF0E2535),
                Color(0xFF081622),
            ),
            center = Offset(canvasWidth * 0.5f, canvasHeight * 0.5f),
            radius = maxOf(canvasWidth, canvasHeight) * 0.72f,
        ),
    )

    // Subtle organic rolling wave crests across the water
    val waveCount = 26
    for (i in 0 until waveCount) {
        val baseY = (i / waveCount.toFloat()) * canvasHeight
        val driftX = ((waterPhase * 42f * scale) + i * 37f) % (canvasWidth * 0.35f)
        val segmentW = (28f + (i % 4) * 14f) * scale
        for (col in 0..4) {
            val sx = (col * canvasWidth * 0.24f + driftX + (i % 3) * 29f) % (canvasWidth + segmentW) - segmentW
            val waveOffsetY = sin((waterPhase * 6.283f + i + col).toDouble()).toFloat() * 2.2f * scale
            drawLine(
                color = Color(0xFF38BDF8).copy(alpha = if ((i + col) % 3 == 0) 0.14f else 0.07f),
                start = Offset(sx, baseY + waveOffsetY),
                end = Offset(sx + segmentW, baseY + waveOffsetY + 1.5f * scale),
                strokeWidth = 1.4f * scale,
            )
        }
    }
}

/**
 * Draws an ultra-realistic architectural building rooftop with multi-pass soft directional
 * drop shadows, 2.5D extruded facade skirt, parapet inner-wall ambient occlusion,
 * surface textures (corrugated steel ribs & skylights, hipped/gabled slate, tar-membrane
 * seams & vents, specular glass atrium, or concrete terrace with solar arrays),
 * and rooftop mechanical details.
 */
fun DrawScope.drawTexturedBuildingRoof(
    topLeft: Offset,
    size: Size,
    baseColor: Color,
    style: RoofStyle,
    scale: Float,
    accentTrim: Color? = null,
    addHvac: Boolean = true,
    elevation: Float = 1f,
    hasSolarPanels: Boolean = false,
) {
    val cr = CornerRadius(3.2f * scale)
    val elev = elevation.coerceIn(0.6f, 2.2f)
    val shadowDx = 3.2f * scale * elev
    val shadowDy = 4.2f * scale * elev

    // 1. Multi-pass soft penumbra drop shadow (south-east directional light)
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(topLeft.x + shadowDx * 1.45f, topLeft.y + shadowDy * 1.45f),
        size = Size(size.width + 2.2f * scale, size.height + 2.2f * scale),
        cornerRadius = CornerRadius(5f * scale),
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.26f),
        topLeft = Offset(topLeft.x + shadowDx * 1.05f, topLeft.y + shadowDy * 1.05f),
        size = Size(size.width + 0.8f * scale, size.height + 0.8f * scale),
        cornerRadius = CornerRadius(4f * scale),
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(topLeft.x + shadowDx * 0.55f, topLeft.y + shadowDy * 0.55f),
        size = size,
        cornerRadius = cr,
    )

    // 2. 2.5D Extruded Facade Skirt (gives real top-down height/volume)
    val skirtH = (2.6f * scale * elev).coerceAtMost(8f * scale)
    drawRoundRect(
        color = Color(0xFF0F141C),
        topLeft = Offset(topLeft.x + 1.0f * scale, topLeft.y + skirtH),
        size = size,
        cornerRadius = cr,
    )
    drawRoundRect(
        color = baseColor.copy(alpha = 0.55f),
        topLeft = Offset(topLeft.x + 0.5f * scale, topLeft.y + skirtH * 0.65f),
        size = size,
        cornerRadius = cr,
    )

    // 3. Base Roof Deck with subtle directional light gradient (NW lit -> SE shaded)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.08f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.16f),
            ),
            start = topLeft,
            end = Offset(topLeft.x + size.width, topLeft.y + size.height),
        ),
        topLeft = topLeft,
        size = size,
        cornerRadius = cr,
    )
    drawRoundRect(
        color = baseColor.copy(alpha = 0.92f),
        topLeft = topLeft,
        size = size,
        cornerRadius = cr,
    )

    // 4. Material-specific roof architecture
    when (style) {
        RoofStyle.TAR_MEMBRANE -> {
            val inset = 2.8f * scale
            val innerW = (size.width - inset * 2f).coerceAtLeast(1f)
            val innerH = (size.height - inset * 2f).coerceAtLeast(1f)
            // Recessed gravel-ballast deck
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = Size(innerW, innerH),
                cornerRadius = CornerRadius(2f * scale),
            )
            // Parapet inner-wall AO (top & left edges)
            drawLine(
                color = Color.Black.copy(alpha = 0.32f),
                start = Offset(topLeft.x + inset, topLeft.y + inset),
                end = Offset(topLeft.x + inset + innerW, topLeft.y + inset),
                strokeWidth = 1.4f * scale,
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.26f),
                start = Offset(topLeft.x + inset, topLeft.y + inset),
                end = Offset(topLeft.x + inset, topLeft.y + inset + innerH),
                strokeWidth = 1.4f * scale,
            )
            // Waterproofing membrane roll seams
            val cols = 4
            for (c in 1 until cols) {
                val sx = topLeft.x + size.width * (c / cols.toFloat())
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(sx, topLeft.y + inset),
                    end = Offset(sx, topLeft.y + size.height - inset),
                    strokeWidth = 0.9f * scale,
                )
            }
            // Roof access hatch + exhaust vent pipes
            if (size.width > 20f * scale && size.height > 16f * scale) {
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(topLeft.x + size.width * 0.16f, topLeft.y + size.height * 0.22f),
                    size = Size(4.2f * scale, 3.6f * scale),
                    cornerRadius = CornerRadius(0.8f * scale),
                )
                drawCircle(
                    color = Color(0xFF94A3B8).copy(alpha = 0.7f),
                    radius = 1.3f * scale,
                    center = Offset(topLeft.x + size.width * 0.28f, topLeft.y + size.height * 0.72f),
                )
            }
        }

        RoofStyle.CORRUGATED_STEEL -> {
            val ribs = ((size.width / (4.8f * scale)).toInt()).coerceIn(5, 22)
            for (r in 1 until ribs) {
                val rx = topLeft.x + size.width * (r / ribs.toFloat())
                drawLine(
                    color = if (r % 2 == 0) Color.Black.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.09f),
                    start = Offset(rx, topLeft.y + 2f * scale),
                    end = Offset(rx, topLeft.y + size.height - 2f * scale),
                    strokeWidth = 1.0f * scale,
                )
            }
            // Central ridge cap + translucent skylights on larger warehouses
            if (size.height > 16f * scale) {
                val midY = topLeft.y + size.height * 0.5f
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(topLeft.x + 2f * scale, midY),
                    end = Offset(topLeft.x + size.width - 2f * scale, midY),
                    strokeWidth = 1.3f * scale,
                )
                if (size.width > 26f * scale) {
                    val skyW = size.width * 0.14f
                    val skyH = size.height * 0.18f
                    listOf(0.22f, 0.52f).forEach { fx ->
                        drawRoundRect(
                            color = Color(0xFF38BDF8).copy(alpha = 0.24f),
                            topLeft = Offset(topLeft.x + size.width * fx, topLeft.y + size.height * 0.20f),
                            size = Size(skyW, skyH),
                            cornerRadius = CornerRadius(1f * scale),
                        )
                    }
                }
            }
        }

        RoofStyle.PITCHED_SLATE -> {
            val isWide = size.width >= size.height
            if (isWide) {
                drawRect(
                    color = Color.White.copy(alpha = 0.09f),
                    topLeft = topLeft,
                    size = Size(size.width, size.height * 0.5f),
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.22f),
                    topLeft = Offset(topLeft.x, topLeft.y + size.height * 0.5f),
                    size = Size(size.width, size.height * 0.5f),
                )
                // Shingle courses
                val courses = 3
                for (c in 1..courses) {
                    val yTop = topLeft.y + (size.height * 0.5f) * (c / (courses + 1f))
                    val yBot = topLeft.y + size.height * 0.5f + (size.height * 0.5f) * (c / (courses + 1f))
                    drawLine(Color.Black.copy(alpha = 0.12f), Offset(topLeft.x + 2f * scale, yTop), Offset(topLeft.x + size.width - 2f * scale, yTop), 0.7f * scale)
                    drawLine(Color.Black.copy(alpha = 0.16f), Offset(topLeft.x + 2f * scale, yBot), Offset(topLeft.x + size.width - 2f * scale, yBot), 0.7f * scale)
                }
                // Ridge beam
                drawLine(
                    color = Color(0xFFE2E8F0).copy(alpha = 0.34f),
                    start = Offset(topLeft.x + 3f * scale, topLeft.y + size.height * 0.5f),
                    end = Offset(topLeft.x + size.width - 3f * scale, topLeft.y + size.height * 0.5f),
                    strokeWidth = 1.8f * scale,
                )
            } else {
                drawRect(
                    color = Color.White.copy(alpha = 0.09f),
                    topLeft = topLeft,
                    size = Size(size.width * 0.5f, size.height),
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.22f),
                    topLeft = Offset(topLeft.x + size.width * 0.5f, topLeft.y),
                    size = Size(size.width * 0.5f, size.height),
                )
                drawLine(
                    color = Color(0xFFE2E8F0).copy(alpha = 0.34f),
                    start = Offset(topLeft.x + size.width * 0.5f, topLeft.y + 3f * scale),
                    end = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height - 3f * scale),
                    strokeWidth = 1.8f * scale,
                )
            }
        }

        RoofStyle.GLASS_ATRIUM -> {
            val inset = 3.6f * scale
            val glassRectSize = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f))
            val glassTopLeft = Offset(topLeft.x + inset, topLeft.y + inset)
            // Specular skylight gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        (accentTrim ?: ElectricCyan).copy(alpha = 0.36f),
                        Color(0xFF0F172A).copy(alpha = 0.85f),
                        (accentTrim ?: ElectricCyan).copy(alpha = 0.18f),
                    ),
                    start = glassTopLeft,
                    end = Offset(glassTopLeft.x + glassRectSize.width, glassTopLeft.y + glassRectSize.height),
                ),
                topLeft = glassTopLeft,
                size = glassRectSize,
                cornerRadius = CornerRadius(2.5f * scale),
            )
            // Diagonal moonlight reflection sheen
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(glassTopLeft.x + glassRectSize.width * 0.15f, glassTopLeft.y + glassRectSize.height * 0.85f),
                end = Offset(glassTopLeft.x + glassRectSize.width * 0.85f, glassTopLeft.y + glassRectSize.height * 0.15f),
                strokeWidth = 3.2f * scale,
            )
            // Structural mullion grid
            for (i in 1..3) {
                val gx = glassTopLeft.x + glassRectSize.width * (i * 0.25f)
                drawLine(Color.White.copy(alpha = 0.16f), Offset(gx, glassTopLeft.y), Offset(gx, glassTopLeft.y + glassRectSize.height), 0.9f * scale)
            }
            for (j in 1..2) {
                val gy = glassTopLeft.y + glassRectSize.height * (j * 0.33f)
                drawLine(Color.White.copy(alpha = 0.16f), Offset(glassTopLeft.x, gy), Offset(glassTopLeft.x + glassRectSize.width, gy), 0.9f * scale)
            }
        }

        RoofStyle.CONCRETE_TERRACE -> {
            val inset = 3f * scale
            val innerSize = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = innerSize,
                cornerRadius = CornerRadius(2f * scale),
                style = Stroke(1.2f * scale),
            )
            // Stepped mechanical penthouse core on larger concrete roofs
            if (size.width > 24f * scale && size.height > 18f * scale) {
                val phW = size.width * 0.34f
                val phH = size.height * 0.34f
                val phPos = Offset(topLeft.x + size.width * 0.18f, topLeft.y + size.height * 0.22f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(phPos.x + 1.8f * scale, phPos.y + 2.2f * scale),
                    size = Size(phW, phH),
                    cornerRadius = CornerRadius(1.5f * scale),
                )
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = phPos,
                    size = Size(phW, phH),
                    cornerRadius = CornerRadius(1.5f * scale),
                )
            }
        }
    }

    // Optional rooftop solar panel array
    if (hasSolarPanels && size.width > 24f * scale && size.height > 16f * scale) {
        val panelW = size.width * 0.30f
        val panelH = size.height * 0.22f
        val panelPos = Offset(topLeft.x + size.width * 0.14f, topLeft.y + size.height * 0.62f)
        drawRoundRect(
            color = Color(0xFF0F294A),
            topLeft = panelPos,
            size = Size(panelW, panelH),
            cornerRadius = CornerRadius(1.2f * scale),
        )
        drawRoundRect(
            color = Color(0xFF38BDF8).copy(alpha = 0.45f),
            topLeft = panelPos,
            size = Size(panelW, panelH),
            cornerRadius = CornerRadius(1.2f * scale),
            style = Stroke(0.8f * scale),
        )
    }

    // 5. Raised parapet coping border + NW sunward rim highlight
    drawRoundRect(
        color = (accentTrim ?: Color(0xFF94A3B8)).copy(alpha = if (accentTrim != null) 0.52f else 0.32f),
        topLeft = topLeft,
        size = size,
        cornerRadius = cr,
        style = Stroke(width = 1.4f * scale),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.22f),
        start = Offset(topLeft.x + 2f * scale, topLeft.y + 0.8f * scale),
        end = Offset(topLeft.x + size.width - 2f * scale, topLeft.y + 0.8f * scale),
        strokeWidth = 0.9f * scale,
    )

    if (addHvac && size.width > 18f * scale && size.height > 14f * scale) {
        drawRooftopHvac(
            topLeft = Offset(topLeft.x + size.width * 0.72f, topLeft.y + size.height * 0.18f),
            size = Size(minOf(9f * scale, size.width * 0.20f), minOf(6.5f * scale, size.height * 0.24f)),
            scale = scale,
        )
    }
}

/**
 * Draws a realistic striped asphalt parking lot with optional parked cars.
 */
fun DrawScope.drawStripedParkingLot(
    topLeft: Offset,
    size: Size,
    stallsCount: Int,
    verticalStalls: Boolean,
    scale: Float,
    parkedCarIndices: List<Int> = emptyList(),
) {
    drawRoundRect(
        color = Color(0xFF1F2630),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(3f * scale),
    )

    val lineColor = Color.White.copy(alpha = 0.34f)
    val carPalette = listOf(Color(0xFFE2E8F0), Color(0xFF60A5FA), Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFF34D399))

    if (verticalStalls) {
        val step = size.width / stallsCount.toFloat()
        for (i in 1 until stallsCount) {
            val sx = topLeft.x + step * i
            drawLine(lineColor, Offset(sx, topLeft.y + 2f * scale), Offset(sx, topLeft.y + size.height - 2f * scale), 1f * scale)
        }
        parkedCarIndices.forEach { idx ->
            if (idx in 0 until stallsCount) {
                val cx = topLeft.x + step * (idx + 0.5f)
                val cy = topLeft.y + size.height * 0.5f
                drawRealisticVehicle(
                    center = Offset(cx, cy),
                    direction = TravelDirection.NORTH,
                    kind = if (idx % 2 == 0) VehicleKind.SEDAN else VehicleKind.SUV,
                    bodyColor = carPalette[idx % carPalette.size],
                    scale = scale * 0.58f,
                    alpha = 0.92f,
                )
            }
        }
    } else {
        val step = size.height / stallsCount.toFloat()
        for (i in 1 until stallsCount) {
            val sy = topLeft.y + step * i
            drawLine(lineColor, Offset(topLeft.x + 2f * scale, sy), Offset(topLeft.x + size.width - 2f * scale, sy), 1f * scale)
        }
        parkedCarIndices.forEach { idx ->
            if (idx in 0 until stallsCount) {
                val cx = topLeft.x + size.width * 0.5f
                val cy = topLeft.y + step * (idx + 0.5f)
                drawRealisticVehicle(
                    center = Offset(cx, cy),
                    direction = TravelDirection.WEST,
                    kind = VehicleKind.SEDAN,
                    bodyColor = carPalette[idx % carPalette.size],
                    scale = scale * 0.58f,
                    alpha = 0.92f,
                )
            }
        }
    }
}

/**
 * Draws realistic top-down vehicles rotated cleanly in their travel direction.
 * Base drawing faces EAST (0 degrees: front on +X, rear on -X).
 */
fun DrawScope.drawRealisticVehicle(
    center: Offset,
    direction: TravelDirection,
    kind: VehicleKind,
    bodyColor: Color,
    trailerColor: Color = Color(0xFFD8E0EA),
    scale: Float,
    alpha: Float = 1f,
    isBraking: Boolean = false,
) {
    if (alpha <= 0.02f) return

    rotate(degrees = direction.angleDeg, pivot = center) {
        when (kind) {
            VehicleKind.SEDAN -> drawSedanTopDown(center, bodyColor, scale, alpha, isBraking)
            VehicleKind.SUV -> drawSuvTopDown(center, bodyColor, scale, alpha, isBraking)
            VehicleKind.BUS -> drawBusTopDown(center, bodyColor, scale, alpha, isBraking)
            VehicleKind.SEMI_TRUCK -> drawSemiTruckTopDown(center, bodyColor, trailerColor, scale, alpha, isBraking)
        }
    }
}

private fun DrawScope.drawSedanTopDown(
    c: Offset,
    bodyColor: Color,
    scale: Float,
    alpha: Float,
    isBraking: Boolean,
) {
    val len = 13.5f * scale
    val wid = 7.0f * scale
    val left = c.x - len / 2f
    val top = c.y - wid / 2f

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.42f * alpha),
        topLeft = Offset(left + 1.1f * scale, top + 1.4f * scale),
        size = Size(len, wid),
        cornerRadius = CornerRadius(2.4f * scale),
    )
    val wheelColor = Color(0xFF0F1319).copy(alpha = alpha)
    drawRect(wheelColor, Offset(left + len * 0.16f, top - 0.7f * scale), Size(2.4f * scale, 0.9f * scale))
    drawRect(wheelColor, Offset(left + len * 0.64f, top - 0.7f * scale), Size(2.4f * scale, 0.9f * scale))
    drawRect(wheelColor, Offset(left + len * 0.16f, top + wid - 0.2f * scale), Size(2.4f * scale, 0.9f * scale))
    drawRect(wheelColor, Offset(left + len * 0.64f, top + wid - 0.2f * scale), Size(2.4f * scale, 0.9f * scale))

    drawRoundRect(
        color = bodyColor.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(len, wid),
        cornerRadius = CornerRadius(2.5f * scale),
    )
    drawRect(bodyColor.copy(alpha = alpha), Offset(left + len * 0.56f, top - 0.9f * scale), Size(1.2f * scale, 1.1f * scale))
    drawRect(bodyColor.copy(alpha = alpha), Offset(left + len * 0.56f, top + wid - 0.2f * scale), Size(1.2f * scale, 1.1f * scale))

    drawRoundRect(
        color = Color(0xFF131B26).copy(alpha = 0.92f * alpha),
        topLeft = Offset(left + len * 0.22f, top + wid * 0.14f),
        size = Size(len * 0.46f, wid * 0.72f),
        cornerRadius = CornerRadius(1.5f * scale),
    )
    drawRoundRect(
        color = bodyColor.copy(alpha = 0.95f * alpha),
        topLeft = Offset(left + len * 0.31f, top + wid * 0.19f),
        size = Size(len * 0.25f, wid * 0.62f),
        cornerRadius = CornerRadius(1.2f * scale),
    )
    drawCarLights(left, top, len, wid, scale, alpha, isBraking)
}

private fun DrawScope.drawSuvTopDown(
    c: Offset,
    bodyColor: Color,
    scale: Float,
    alpha: Float,
    isBraking: Boolean,
) {
    val len = 15.5f * scale
    val wid = 7.8f * scale
    val left = c.x - len / 2f
    val top = c.y - wid / 2f

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f * alpha),
        topLeft = Offset(left + 1.2f * scale, top + 1.5f * scale),
        size = Size(len, wid),
        cornerRadius = CornerRadius(2.4f * scale),
    )
    drawRoundRect(
        color = bodyColor.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(len, wid),
        cornerRadius = CornerRadius(2.2f * scale),
    )
    drawRoundRect(
        color = Color(0xFF121923).copy(alpha = 0.92f * alpha),
        topLeft = Offset(left + len * 0.12f, top + wid * 0.13f),
        size = Size(len * 0.58f, wid * 0.74f),
        cornerRadius = CornerRadius(1.4f * scale),
    )
    drawRoundRect(
        color = bodyColor.copy(alpha = 0.96f * alpha),
        topLeft = Offset(left + len * 0.18f, top + wid * 0.18f),
        size = Size(len * 0.38f, wid * 0.64f),
        cornerRadius = CornerRadius(1.2f * scale),
    )
    drawLine(Color(0xFF94A3B8).copy(alpha = 0.6f * alpha), Offset(left + len * 0.20f, top + wid * 0.24f), Offset(left + len * 0.52f, top + wid * 0.24f), 0.9f * scale)
    drawLine(Color(0xFF94A3B8).copy(alpha = 0.6f * alpha), Offset(left + len * 0.20f, top + wid * 0.76f), Offset(left + len * 0.52f, top + wid * 0.76f), 0.9f * scale)
    drawCarLights(left, top, len, wid, scale, alpha, isBraking)
}

private fun DrawScope.drawBusTopDown(
    c: Offset,
    bodyColor: Color,
    scale: Float,
    alpha: Float,
    isBraking: Boolean,
) {
    val len = 26f * scale
    val wid = 8.8f * scale
    val left = c.x - len / 2f
    val top = c.y - wid / 2f

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f * alpha),
        topLeft = Offset(left + 1.4f * scale, top + 1.6f * scale),
        size = Size(len, wid),
        cornerRadius = CornerRadius(2.4f * scale),
    )
    drawRoundRect(
        color = bodyColor.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(len, wid),
        cornerRadius = CornerRadius(2.2f * scale),
    )
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.92f * alpha),
        topLeft = Offset(left + len * 0.85f, top + wid * 0.12f),
        size = Size(len * 0.11f, wid * 0.76f),
        cornerRadius = CornerRadius(1.2f * scale),
    )
    listOf(0.24f, 0.55f).forEach { rx ->
        drawRoundRect(
            color = Color(0xFFCBD5E1).copy(alpha = 0.75f * alpha),
            topLeft = Offset(left + len * rx, top + wid * 0.22f),
            size = Size(len * 0.16f, wid * 0.56f),
            cornerRadius = CornerRadius(1.2f * scale),
        )
    }
    drawCarLights(left, top, len, wid, scale, alpha, isBraking)
}

private fun DrawScope.drawSemiTruckTopDown(
    c: Offset,
    cabColor: Color,
    trailerColor: Color,
    scale: Float,
    alpha: Float,
    isBraking: Boolean,
) {
    val totalLen = 32f * scale
    val wid = 8.8f * scale
    val left = c.x - totalLen / 2f
    val top = c.y - wid / 2f

    val trailerLen = totalLen * 0.66f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.45f * alpha),
        topLeft = Offset(left + 1.4f * scale, top + 1.6f * scale),
        size = Size(trailerLen, wid),
        cornerRadius = CornerRadius(1.6f * scale),
    )
    drawRoundRect(
        color = trailerColor.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(trailerLen, wid),
        cornerRadius = CornerRadius(1.4f * scale),
    )
    for (i in 1..4) {
        val rx = left + trailerLen * (i * 0.20f)
        drawLine(Color(0xFF64748B).copy(alpha = 0.38f * alpha), Offset(rx, top + 1f * scale), Offset(rx, top + wid - 1f * scale), 1f * scale)
    }
    drawRect(
        color = Color(0xFF1E293B).copy(alpha = alpha),
        topLeft = Offset(left + trailerLen - 0.5f * scale, c.y - 1.5f * scale),
        size = Size(2.6f * scale, 3.0f * scale),
    )

    val cabLeft = left + trailerLen + 1.4f * scale
    val cabLen = totalLen * 0.29f
    val cabTop = top + 0.4f * scale
    val cabWid = wid - 0.8f * scale
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.42f * alpha),
        topLeft = Offset(cabLeft + 1.2f * scale, cabTop + 1.4f * scale),
        size = Size(cabLen, cabWid),
        cornerRadius = CornerRadius(2.0f * scale),
    )
    drawRoundRect(
        color = cabColor.copy(alpha = alpha),
        topLeft = Offset(cabLeft, cabTop),
        size = Size(cabLen, cabWid),
        cornerRadius = CornerRadius(2.0f * scale),
    )
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.95f * alpha),
        topLeft = Offset(cabLeft + cabLen * 0.56f, cabTop + cabWid * 0.14f),
        size = Size(cabLen * 0.20f, cabWid * 0.72f),
        cornerRadius = CornerRadius(1.0f * scale),
    )
    drawCircle(Color(0xFF94A3B8).copy(alpha = alpha), 0.85f * scale, Offset(cabLeft + cabLen * 0.18f, cabTop + 1.0f * scale))
    drawCircle(Color(0xFF94A3B8).copy(alpha = alpha), 0.85f * scale, Offset(cabLeft + cabLen * 0.18f, cabTop + cabWid - 1.0f * scale))

    val headX = cabLeft + cabLen
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.95f * alpha), 1.1f * scale, Offset(headX, cabTop + cabWid * 0.22f))
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.95f * alpha), 1.1f * scale, Offset(headX, cabTop + cabWid * 0.78f))
    val cone = Path().apply {
        moveTo(headX, cabTop + cabWid * 0.16f)
        lineTo(headX + 13f * scale, cabTop - 2.2f * scale)
        lineTo(headX + 13f * scale, cabTop + cabWid + 2.2f * scale)
        lineTo(headX, cabTop + cabWid * 0.84f)
        close()
    }
    drawPath(
        path = cone,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFF3C4).copy(alpha = 0.25f * alpha), Color.Transparent),
            startX = headX,
            endX = headX + 13f * scale,
        ),
    )

    val tailAlpha = if (isBraking) 0.98f else 0.72f
    val tailRadius = if (isBraking) 1.6f * scale else 1.0f * scale
    drawCircle(Color(0xFFFF2E43).copy(alpha = tailAlpha * alpha), tailRadius, Offset(left, top + wid * 0.20f))
    drawCircle(Color(0xFFFF2E43).copy(alpha = tailAlpha * alpha), tailRadius, Offset(left, top + wid * 0.80f))
}

private fun DrawScope.drawCarLights(
    left: Float,
    top: Float,
    len: Float,
    wid: Float,
    scale: Float,
    alpha: Float,
    isBraking: Boolean,
) {
    val headX = left + len
    val cone = Path().apply {
        moveTo(headX, top + wid * 0.15f)
        lineTo(headX + 10f * scale, top - 1.8f * scale)
        lineTo(headX + 10f * scale, top + wid + 1.8f * scale)
        lineTo(headX, top + wid * 0.85f)
        close()
    }
    drawPath(
        path = cone,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFF6D6).copy(alpha = 0.22f * alpha), Color.Transparent),
            startX = headX,
            endX = headX + 10f * scale,
        ),
    )
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.95f * alpha), 0.95f * scale, Offset(headX, top + wid * 0.22f))
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.95f * alpha), 0.95f * scale, Offset(headX, top + wid * 0.78f))

    val tailAlpha = if (isBraking) 0.98f else 0.70f
    val tailRadius = if (isBraking) 1.4f * scale else 0.95f * scale
    drawCircle(Color(0xFFFF2E43).copy(alpha = tailAlpha * alpha), tailRadius, Offset(left, top + wid * 0.22f))
    drawCircle(Color(0xFFFF2E43).copy(alpha = tailAlpha * alpha), tailRadius, Offset(left, top + wid * 0.78f))
}

fun DrawScope.drawStreetLamp(
    pos: Offset,
    scale: Float,
    warmColor: Color = Color(0xFFFFC96B),
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                warmColor.copy(alpha = 0.24f),
                warmColor.copy(alpha = 0.06f),
                Color.Transparent,
            ),
            center = pos,
            radius = 15f * scale,
        ),
        center = pos,
        radius = 15f * scale,
    )
    drawCircle(Color(0xFF94A3B8), 1.9f * scale, pos)
    drawCircle(Color(0xFFFFF3C4), 1.1f * scale, pos)
}

fun DrawScope.drawIntersectionTrafficLights(
    center: Offset,
    roadHalfW: Float,
    phase: SignalPhase,
    scale: Float,
) {
    val nsColor = when (phase) {
        SignalPhase.NS_GREEN -> Color(0xFF22C55E)
        SignalPhase.NS_AMBER -> Color(0xFFF59E0B)
        SignalPhase.EW_GREEN, SignalPhase.EW_AMBER -> Color(0xFFEF4444)
    }
    val ewColor = when (phase) {
        SignalPhase.EW_GREEN -> Color(0xFF22C55E)
        SignalPhase.EW_AMBER -> Color(0xFFF59E0B)
        SignalPhase.NS_GREEN, SignalPhase.NS_AMBER -> Color(0xFFEF4444)
    }

    val cornerOffset = roadHalfW + 3.2f * scale
    drawSignalHousing(Offset(center.x - cornerOffset, center.y + cornerOffset), Offset(center.x - roadHalfW * 0.48f, center.y + cornerOffset), nsColor, scale)
    drawSignalHousing(Offset(center.x + cornerOffset, center.y - cornerOffset), Offset(center.x + roadHalfW * 0.48f, center.y - cornerOffset), nsColor, scale)
    drawSignalHousing(Offset(center.x - cornerOffset, center.y - cornerOffset), Offset(center.x - cornerOffset, center.y - roadHalfW * 0.48f), ewColor, scale)
    drawSignalHousing(Offset(center.x + cornerOffset, center.y + cornerOffset), Offset(center.x + cornerOffset, center.y + roadHalfW * 0.48f), ewColor, scale)
}

private fun DrawScope.drawSignalHousing(
    pole: Offset,
    armEnd: Offset,
    lightColor: Color,
    scale: Float,
) {
    drawLine(Color(0xFF64748B), pole, armEnd, 1.5f * scale)
    drawCircle(Color(0xFF475569), 1.7f * scale, pole)
    drawCircle(Color(0xFF0F172A), 2.8f * scale, armEnd)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(lightColor.copy(alpha = 0.55f), Color.Transparent),
            center = armEnd,
            radius = 6.5f * scale,
        ),
        center = armEnd,
        radius = 6.5f * scale,
    )
    drawCircle(lightColor, 1.8f * scale, armEnd)
}

fun DrawScope.drawLaneArrow(
    center: Offset,
    direction: TravelDirection,
    scale: Float,
) {
    rotate(degrees = direction.angleDeg, pivot = center) {
        val color = Color.White.copy(alpha = 0.44f)
        val path = Path().apply {
            moveTo(center.x + 5.2f * scale, center.y)
            lineTo(center.x + 1.0f * scale, center.y - 2.5f * scale)
            lineTo(center.x + 1.0f * scale, center.y + 2.5f * scale)
            close()
        }
        drawLine(color, Offset(center.x - 4.8f * scale, center.y), Offset(center.x + 1.6f * scale, center.y), 1.5f * scale)
        drawPath(path, color = color)
    }
}

fun DrawScope.drawRooftopHvac(
    topLeft: Offset,
    size: Size,
    scale: Float,
) {
    drawRoundRect(Color(0xFF64748B), topLeft, size, CornerRadius(1.5f * scale))
    drawRoundRect(
        Color(0xFF475569),
        Offset(topLeft.x + size.width * 0.14f, topLeft.y + size.height * 0.14f),
        Size(size.width * 0.72f, size.height * 0.72f),
        CornerRadius(1f * scale),
    )
    drawCircle(
        Color(0xFF1E293B),
        minOf(size.width, size.height) * 0.28f,
        Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.5f),
    )
}

fun DrawScope.drawParkedSemiRig(
    center: Offset,
    direction: TravelDirection,
    cabColor: Color = HighwayGold,
    trailerColor: Color = Color(0xFFE2E8F0),
    scale: Float,
) {
    drawRealisticVehicle(center, direction, VehicleKind.SEMI_TRUCK, cabColor, trailerColor, scale, alpha = 0.96f)
}

fun DrawScope.drawParkedTractorCabOnly(
    center: Offset,
    direction: TravelDirection,
    cabColor: Color = ElectricCyan,
    scale: Float,
) {
    rotate(degrees = direction.angleDeg, pivot = center) {
        val len = 10.5f * scale
        val wid = 8.0f * scale
        val left = center.x - len / 2f
        val top = center.y - wid / 2f
        drawRoundRect(Color.Black.copy(alpha = 0.35f), Offset(left + 1f * scale, top + 1.2f * scale), Size(len, wid), CornerRadius(1.8f * scale))
        drawRoundRect(cabColor, Offset(left, top), Size(len, wid), CornerRadius(1.8f * scale))
        drawRoundRect(Color(0xFF0F172A), Offset(left + len * 0.58f, top + wid * 0.14f), Size(len * 0.22f, wid * 0.72f), CornerRadius(1f * scale))
    }
}

fun DrawScope.drawParkedTrailerOnly(
    center: Offset,
    direction: TravelDirection,
    trailerColor: Color = Color(0xFFE2E8F0),
    isTanker: Boolean = false,
    scale: Float,
) {
    rotate(degrees = direction.angleDeg, pivot = center) {
        val len = 21.5f * scale
        val wid = 8.2f * scale
        val left = center.x - len / 2f
        val top = center.y - wid / 2f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(left + 1.1f * scale, top + 1.3f * scale),
            size = Size(len, wid),
            cornerRadius = CornerRadius(if (isTanker) 3.4f * scale else 1.4f * scale),
        )
        drawRoundRect(
            color = trailerColor,
            topLeft = Offset(left, top),
            size = Size(len, wid),
            cornerRadius = CornerRadius(if (isTanker) 3.4f * scale else 1.4f * scale),
        )
        if (isTanker) {
            drawLine(
                color = Color.White.copy(alpha = 0.42f),
                start = Offset(left + 2.5f * scale, center.y),
                end = Offset(left + len - 2.5f * scale, center.y),
                strokeWidth = 1.6f * scale,
            )
        } else {
            for (i in 1..4) {
                val rx = left + len * (i * 0.20f)
                drawLine(Color(0xFF64748B).copy(alpha = 0.38f), Offset(rx, top + 1f * scale), Offset(rx, top + wid - 1f * scale), 0.9f * scale)
            }
        }
    }
}

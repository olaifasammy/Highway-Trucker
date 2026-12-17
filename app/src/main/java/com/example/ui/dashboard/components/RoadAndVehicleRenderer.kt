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
 * Draws a realistic architectural building rooftop with parapet coping, drop shadow,
 * surface texture (corrugated steel ribs, pitched roof ridge, tar-membrane seams, or glass),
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
) {
    val cr = CornerRadius(3.5f * scale)

    // Ambient ground drop shadow (south-east directional sun/moon shadow)
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.46f),
        topLeft = Offset(topLeft.x + 3.5f * scale, topLeft.y + 4.5f * scale),
        size = size,
        cornerRadius = cr,
    )

    // Base roof surface
    drawRoundRect(
        color = baseColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = cr,
    )

    when (style) {
        RoofStyle.TAR_MEMBRANE -> {
            // Subtle darker gravel-ballast inset + membrane roll seams
            val inset = 2.6f * scale
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.18f),
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(2f * scale),
            )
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
        }

        RoofStyle.CORRUGATED_STEEL -> {
            val ribs = ((size.width / (5.5f * scale)).toInt()).coerceIn(4, 18)
            for (r in 1 until ribs) {
                val rx = topLeft.x + size.width * (r / ribs.toFloat())
                drawLine(
                    color = if (r % 2 == 0) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
                    start = Offset(rx, topLeft.y + 2f * scale),
                    end = Offset(rx, topLeft.y + size.height - 2f * scale),
                    strokeWidth = 1.1f * scale,
                )
            }
        }

        RoofStyle.PITCHED_SLATE -> {
            val isWide = size.width >= size.height
            if (isWide) {
                // Upper lit slope, lower shaded slope + ridge beam
                drawRect(
                    color = Color.White.copy(alpha = 0.07f),
                    topLeft = topLeft,
                    size = Size(size.width, size.height * 0.5f),
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.18f),
                    topLeft = Offset(topLeft.x, topLeft.y + size.height * 0.5f),
                    size = Size(size.width, size.height * 0.5f),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(topLeft.x + 2f * scale, topLeft.y + size.height * 0.5f),
                    end = Offset(topLeft.x + size.width - 2f * scale, topLeft.y + size.height * 0.5f),
                    strokeWidth = 1.6f * scale,
                )
            } else {
                drawRect(
                    color = Color.White.copy(alpha = 0.07f),
                    topLeft = topLeft,
                    size = Size(size.width * 0.5f, size.height),
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.18f),
                    topLeft = Offset(topLeft.x + size.width * 0.5f, topLeft.y),
                    size = Size(size.width * 0.5f, size.height),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(topLeft.x + size.width * 0.5f, topLeft.y + 2f * scale),
                    end = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height - 2f * scale),
                    strokeWidth = 1.6f * scale,
                )
            }
        }

        RoofStyle.GLASS_ATRIUM -> {
            val inset = 4f * scale
            val glassRectSize = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f))
            drawRoundRect(
                color = (accentTrim ?: ElectricCyan).copy(alpha = 0.22f),
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = glassRectSize,
                cornerRadius = CornerRadius(2.5f * scale),
            )
            // Glass mullion grid
            for (i in 1..3) {
                val gx = topLeft.x + inset + glassRectSize.width * (i * 0.25f)
                drawLine(Color.White.copy(alpha = 0.14f), Offset(gx, topLeft.y + inset), Offset(gx, topLeft.y + inset + glassRectSize.height), 0.9f * scale)
            }
            for (j in 1..2) {
                val gy = topLeft.y + inset + glassRectSize.height * (j * 0.33f)
                drawLine(Color.White.copy(alpha = 0.14f), Offset(topLeft.x + inset, gy), Offset(topLeft.x + inset + glassRectSize.width, gy), 0.9f * scale)
            }
        }

        RoofStyle.CONCRETE_TERRACE -> {
            val inset = 3f * scale
            drawRoundRect(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(2f * scale),
                style = Stroke(1.2f * scale),
            )
        }
    }

    // Raised parapet coping border
    drawRoundRect(
        color = (accentTrim ?: Color(0xFF94A3B8)).copy(alpha = if (accentTrim != null) 0.45f else 0.28f),
        topLeft = topLeft,
        size = size,
        cornerRadius = cr,
        style = Stroke(width = 1.4f * scale),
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

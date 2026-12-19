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
 * Draws realistic sunlit daytime ocean water with coastal shallows,
 * deeper shipping channel bathymetry, and crisp sunlit wave ripples.
 */
fun DrawScope.drawRealisticWaterBackground(
    canvasWidth: Float,
    canvasHeight: Float,
    waterPhase: Float,
    scale: Float,
) {
    // Sunlit coastal-to-channel bathymetric ocean gradient
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF3A8EAE),
                Color(0xFF266D8B),
                Color(0xFF1A526B),
            ),
            center = Offset(canvasWidth * 0.44f, canvasHeight * 0.48f),
            radius = maxOf(canvasWidth, canvasHeight) * 0.78f,
        ),
    )

    // Subtle deep-water shipping channel trench along west harbor approach
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF154257),
                Color(0xFF1C5670).copy(alpha = 0.80f),
                Color.Transparent,
            ),
            startX = 0f,
            endX = canvasWidth * 0.20f,
        ),
        topLeft = Offset.Zero,
        size = Size(canvasWidth * 0.20f, canvasHeight),
    )

    // Organic rolling wave crests & sunlit surface ripples across the water
    val waveCount = 30
    for (i in 0 until waveCount) {
        val baseY = (i / waveCount.toFloat()) * canvasHeight
        val driftX = ((waterPhase * 38f * scale) + i * 41f) % (canvasWidth * 0.36f)
        val segmentW = (24f + (i % 5) * 12f) * scale
        for (col in 0..4) {
            val sx = (col * canvasWidth * 0.24f + driftX + (i % 3) * 29f) % (canvasWidth + segmentW) - segmentW
            val waveOffsetY = sin((waterPhase * 6.283f + i * 0.8f + col).toDouble()).toFloat() * 1.8f * scale
            drawLine(
                color = Color(0xFFE0F2FE).copy(alpha = if ((i + col) % 3 == 0) 0.16f else 0.08f),
                start = Offset(sx, baseY + waveOffsetY),
                end = Offset(sx + segmentW, baseY + waveOffsetY + 1.1f * scale),
                strokeWidth = 1.15f * scale,
            )
        }
    }
}

/**
 * Draws a true-proportion top-down Panamax container vessel moored along the quay,
 * complete with pointed bulbous bow, flared hull, aft bridge superstructure,
 * radar mast, lifeboats, and multi-row ISO container bays.
 */
fun DrawScope.drawPanamaxContainerShip(
    center: Offset,
    lengthPx: Float,
    beamPx: Float,
    scale: Float,
    waterPhase: Float,
) {
    val halfL = lengthPx * 0.5f
    val halfB = beamPx * 0.5f
    val bowTipY = center.y - halfL
    val sternY = center.y + halfL

    // Subtle harbor water wake / hull disturbance around vessel
    val wakeAlpha = 0.12f + 0.05f * sin((waterPhase * 6.283f).toDouble()).toFloat()
    val wakePath = Path().apply {
        moveTo(center.x, bowTipY - 6f * scale)
        cubicTo(
            center.x + halfB * 0.9f, bowTipY + lengthPx * 0.10f,
            center.x + halfB + 4f * scale, bowTipY + lengthPx * 0.28f,
            center.x + halfB + 3.5f * scale, sternY + 3f * scale,
        )
        lineTo(center.x - halfB - 3.5f * scale, sternY + 3f * scale)
        cubicTo(
            center.x - halfB - 4f * scale, bowTipY + lengthPx * 0.28f,
            center.x - halfB * 0.9f, bowTipY + lengthPx * 0.10f,
            center.x, bowTipY - 6f * scale,
        )
        close()
    }
    drawPath(wakePath, color = Color(0xFF7DD3FC).copy(alpha = wakeAlpha))

    // Underwater hull shadow on port basin
    val shadowPath = Path().apply {
        moveTo(center.x + 3f * scale, bowTipY + 3f * scale)
        cubicTo(
            center.x + halfB + 4f * scale, bowTipY + lengthPx * 0.16f,
            center.x + halfB + 4f * scale, sternY - lengthPx * 0.08f,
            center.x + halfB * 0.72f + 3f * scale, sternY + 4f * scale,
        )
        lineTo(center.x - halfB * 0.72f + 3f * scale, sternY + 4f * scale)
        cubicTo(
            center.x - halfB + 3f * scale, sternY - lengthPx * 0.08f,
            center.x - halfB + 3f * scale, bowTipY + lengthPx * 0.16f,
            center.x + 3f * scale, bowTipY + 3f * scale,
        )
        close()
    }
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.42f))

    // Main steel hull silhouette (pointed bow, parallel midship, tapered stern)
    val hullPath = Path().apply {
        moveTo(center.x, bowTipY)
        cubicTo(
            center.x + halfB * 0.88f, bowTipY + lengthPx * 0.10f,
            center.x + halfB, bowTipY + lengthPx * 0.23f,
            center.x + halfB, bowTipY + lengthPx * 0.30f,
        )
        lineTo(center.x + halfB, sternY - lengthPx * 0.10f)
        quadraticTo(
            center.x + halfB * 0.96f, sternY,
            center.x + halfB * 0.65f, sternY,
        )
        lineTo(center.x - halfB * 0.65f, sternY)
        quadraticTo(
            center.x - halfB * 0.96f, sternY,
            center.x - halfB, sternY - lengthPx * 0.10f,
        )
        lineTo(center.x - halfB, bowTipY + lengthPx * 0.30f)
        cubicTo(
            center.x - halfB, bowTipY + lengthPx * 0.23f,
            center.x - halfB * 0.88f, bowTipY + lengthPx * 0.10f,
            center.x, bowTipY,
        )
        close()
    }
    // Red-oxide boot-topping rim + dark slate hull deck
    drawPath(hullPath, color = Color(0xFF991B1B))
    drawPath(hullPath, color = Color(0xFF1E293B), style = Stroke(width = 1.6f * scale))

    val innerDeckPath = Path().apply {
        val inset = 1.8f * scale
        val ib = (halfB - inset).coerceAtLeast(4f)
        moveTo(center.x, bowTipY + inset * 1.4f)
        cubicTo(
            center.x + ib * 0.84f, bowTipY + lengthPx * 0.11f,
            center.x + ib, bowTipY + lengthPx * 0.23f,
            center.x + ib, bowTipY + lengthPx * 0.30f,
        )
        lineTo(center.x + ib, sternY - lengthPx * 0.10f)
        quadraticTo(center.x + ib * 0.92f, sternY - inset, center.x + ib * 0.62f, sternY - inset)
        lineTo(center.x - ib * 0.62f, sternY - inset)
        quadraticTo(center.x - ib * 0.92f, sternY - inset, center.x - ib, sternY - lengthPx * 0.10f)
        lineTo(center.x - ib, bowTipY + lengthPx * 0.30f)
        cubicTo(
            center.x - ib, bowTipY + lengthPx * 0.23f,
            center.x - ib * 0.84f, bowTipY + lengthPx * 0.11f,
            center.x, bowTipY + inset * 1.4f,
        )
        close()
    }
    drawPath(innerDeckPath, color = Color(0xFF283548))

    // Forecastle deck anchor windlass & mooring lines to quay
    drawCircle(Color(0xFF94A3B8), 1.4f * scale, Offset(center.x - halfB * 0.24f, bowTipY + lengthPx * 0.12f))
    drawCircle(Color(0xFF94A3B8), 1.4f * scale, Offset(center.x + halfB * 0.24f, bowTipY + lengthPx * 0.12f))
    drawLine(Color(0xFFE2E8F0).copy(alpha = 0.45f), Offset(center.x + halfB * 0.6f, bowTipY + lengthPx * 0.14f), Offset(center.x + halfB + 9f * scale, bowTipY + lengthPx * 0.10f), 0.9f * scale)
    drawLine(Color(0xFFE2E8F0).copy(alpha = 0.45f), Offset(center.x + halfB * 0.7f, sternY - lengthPx * 0.08f), Offset(center.x + halfB + 9f * scale, sternY - lengthPx * 0.04f), 0.9f * scale)

    // 4-bay x 3-column ISO Container stacks across midship deck
    val containerPalette = listOf(
        Color(0xFF0284C7),
        Color(0xFFD97706),
        Color(0xFF059669),
        Color(0xFFDC2626),
        Color(0xFF475569),
        Color(0xFF0EA5E9),
    )
    val bayTopY = bowTipY + lengthPx * 0.22f
    val bayTotalH = lengthPx * 0.50f
    val bayCount = 5
    val colCount = 3
    val bayGap = 2.0f * scale
    val colGap = 1.2f * scale
    val deckW = beamPx * 0.78f
    val deckLeft = center.x - deckW * 0.5f
    val contW = (deckW - colGap * (colCount - 1)) / colCount
    val contH = (bayTotalH - bayGap * (bayCount - 1)) / bayCount

    for (b in 0 until bayCount) {
        for (c in 0 until colCount) {
            val cx = deckLeft + c * (contW + colGap)
            val cy = bayTopY + b * (contH + bayGap)
            val col = containerPalette[(b * 3 + c * 2) % containerPalette.size]
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.28f),
                topLeft = Offset(cx + 0.8f * scale, cy + 1.0f * scale),
                size = Size(contW, contH),
                cornerRadius = CornerRadius(0.8f * scale),
            )
            drawRoundRect(
                color = col,
                topLeft = Offset(cx, cy),
                size = Size(contW, contH),
                cornerRadius = CornerRadius(0.8f * scale),
            )
            // Subtle corrugated container rib highlight
            drawLine(
                color = Color.White.copy(alpha = 0.20f),
                start = Offset(cx + 0.8f * scale, cy + contH * 0.5f),
                end = Offset(cx + contW - 0.8f * scale, cy + contH * 0.5f),
                strokeWidth = 0.7f * scale,
            )
        }
    }

    // Aft White Bridge Superstructure & Bridge Wings
    val bridgeTop = bowTipY + lengthPx * 0.755f
    val bridgeH = lengthPx * 0.135f
    val bridgeW = beamPx * 0.86f
    val bridgeLeft = center.x - bridgeW * 0.5f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(bridgeLeft + 1.2f * scale, bridgeTop + 1.5f * scale),
        size = Size(bridgeW, bridgeH),
        cornerRadius = CornerRadius(2f * scale),
    )
    drawRoundRect(
        color = Color(0xFFF1F5F9),
        topLeft = Offset(bridgeLeft, bridgeTop),
        size = Size(bridgeW, bridgeH),
        cornerRadius = CornerRadius(2f * scale),
    )
    // Bridge wing windows & funnel stack
    drawRect(
        color = Color(0xFF0F172A),
        topLeft = Offset(bridgeLeft + 1.5f * scale, bridgeTop + 1.2f * scale),
        size = Size(bridgeW - 3f * scale, bridgeH * 0.24f),
    )
    drawRoundRect(
        color = Color(0xFFEA580C),
        topLeft = Offset(center.x - beamPx * 0.14f, bridgeTop + bridgeH * 0.52f),
        size = Size(beamPx * 0.28f, bridgeH * 0.42f),
        cornerRadius = CornerRadius(1.5f * scale),
    )
    // Orange enclosed lifeboats on port & starboard davits
    drawRoundRect(Color(0xFFF97316), Offset(bridgeLeft - 1.2f * scale, bridgeTop + bridgeH * 0.42f), Size(2.0f * scale, 4.5f * scale), CornerRadius(1f * scale))
    drawRoundRect(Color(0xFFF97316), Offset(bridgeLeft + bridgeW - 0.8f * scale, bridgeTop + bridgeH * 0.42f), Size(2.0f * scale, 4.5f * scale), CornerRadius(1f * scale))
}

/**
 * Draws a true-proportion top-down Bulk Fuel / Crude Tanker ship moored at Berth 2,
 * with cargo manifold piping, central catwalk, pump room, and aft tanker bridge.
 */
fun DrawScope.drawBulkTankerShip(
    center: Offset,
    lengthPx: Float,
    beamPx: Float,
    scale: Float,
    waterPhase: Float,
) {
    val halfL = lengthPx * 0.5f
    val halfB = beamPx * 0.5f
    val bowTipY = center.y - halfL
    val sternY = center.y + halfL

    val wakeAlpha = 0.11f + 0.04f * sin((waterPhase * 6.283f + 1.4f).toDouble()).toFloat()
    val wakePath = Path().apply {
        moveTo(center.x, bowTipY - 5f * scale)
        cubicTo(
            center.x + halfB * 0.9f, bowTipY + lengthPx * 0.12f,
            center.x + halfB + 3.5f * scale, bowTipY + lengthPx * 0.30f,
            center.x + halfB + 3f * scale, sternY + 2.5f * scale,
        )
        lineTo(center.x - halfB - 3f * scale, sternY + 2.5f * scale)
        cubicTo(
            center.x - halfB - 3.5f * scale, bowTipY + lengthPx * 0.30f,
            center.x - halfB * 0.9f, bowTipY + lengthPx * 0.12f,
            center.x, bowTipY - 5f * scale,
        )
        close()
    }
    drawPath(wakePath, color = Color(0xFF7DD3FC).copy(alpha = wakeAlpha))

    val hullPath = Path().apply {
        moveTo(center.x, bowTipY)
        cubicTo(
            center.x + halfB * 0.86f, bowTipY + lengthPx * 0.12f,
            center.x + halfB, bowTipY + lengthPx * 0.25f,
            center.x + halfB, bowTipY + lengthPx * 0.32f,
        )
        lineTo(center.x + halfB, sternY - lengthPx * 0.12f)
        quadraticTo(center.x + halfB * 0.94f, sternY, center.x + halfB * 0.60f, sternY)
        lineTo(center.x - halfB * 0.60f, sternY)
        quadraticTo(center.x - halfB * 0.94f, sternY, center.x - halfB, sternY - lengthPx * 0.12f)
        lineTo(center.x - halfB, bowTipY + lengthPx * 0.32f)
        cubicTo(
            center.x - halfB, bowTipY + lengthPx * 0.25f,
            center.x - halfB * 0.86f, bowTipY + lengthPx * 0.12f,
            center.x, bowTipY,
        )
        close()
    }
    drawPath(hullPath, color = Color(0xFF7F1D1D))
    drawPath(hullPath, color = Color(0xFF1E293B), style = Stroke(width = 1.5f * scale))

    // Crimson coated steel tanker main deck
    val deckInset = 1.6f * scale
    val ib = (halfB - deckInset).coerceAtLeast(3.5f)
    val deckPath = Path().apply {
        moveTo(center.x, bowTipY + deckInset * 1.4f)
        cubicTo(center.x + ib * 0.84f, bowTipY + lengthPx * 0.13f, center.x + ib, bowTipY + lengthPx * 0.25f, center.x + ib, bowTipY + lengthPx * 0.32f)
        lineTo(center.x + ib, sternY - lengthPx * 0.12f)
        quadraticTo(center.x + ib * 0.90f, sternY - deckInset, center.x + ib * 0.56f, sternY - deckInset)
        lineTo(center.x - ib * 0.56f, sternY - deckInset)
        quadraticTo(center.x - ib * 0.90f, sternY - deckInset, center.x - ib, sternY - lengthPx * 0.12f)
        lineTo(center.x - ib, bowTipY + lengthPx * 0.32f)
        cubicTo(center.x - ib, bowTipY + lengthPx * 0.25f, center.x - ib * 0.84f, bowTipY + lengthPx * 0.13f, center.x, bowTipY + deckInset * 1.4f)
        close()
    }
    drawPath(deckPath, color = Color(0xFF475569))

    // Longitudinal deck manifold pipes & raised safety catwalk
    val pipeTop = bowTipY + lengthPx * 0.20f
    val pipeBot = bowTipY + lengthPx * 0.72f
    drawLine(Color(0xFFF59E0B), Offset(center.x, pipeTop), Offset(center.x, pipeBot), 1.6f * scale)
    drawLine(Color(0xFFCBD5E1), Offset(center.x - ib * 0.34f, pipeTop + 3f * scale), Offset(center.x - ib * 0.34f, pipeBot), 0.9f * scale)
    drawLine(Color(0xFFCBD5E1), Offset(center.x + ib * 0.34f, pipeTop + 3f * scale), Offset(center.x + ib * 0.34f, pipeBot), 0.9f * scale)

    // Cross-deck manifold & loading arm flanges connecting starboard side to quay
    for (m in 0..3) {
        val my = pipeTop + (pipeBot - pipeTop) * (0.20f + m * 0.22f)
        drawLine(Color(0xFF94A3B8), Offset(center.x - ib * 0.65f, my), Offset(center.x + halfB + 6f * scale, my), 1.1f * scale)
        drawCircle(Color(0xFFEF6820), 1.4f * scale, Offset(center.x - ib * 0.34f, my))
        drawCircle(Color(0xFFEF6820), 1.4f * scale, Offset(center.x + ib * 0.34f, my))
    }

    // Mooring lines to Berth 2 quay
    drawLine(Color(0xFFE2E8F0).copy(alpha = 0.45f), Offset(center.x + halfB * 0.55f, bowTipY + lengthPx * 0.14f), Offset(center.x + halfB + 9f * scale, bowTipY + lengthPx * 0.08f), 0.9f * scale)
    drawLine(Color(0xFFE2E8F0).copy(alpha = 0.45f), Offset(center.x + halfB * 0.65f, sternY - lengthPx * 0.09f), Offset(center.x + halfB + 9f * scale, sternY - lengthPx * 0.03f), 0.9f * scale)

    // White aft accommodation block & red funnel
    val bridgeTop = bowTipY + lengthPx * 0.74f
    val bridgeH = lengthPx * 0.14f
    val bridgeW = beamPx * 0.82f
    val bridgeLeft = center.x - bridgeW * 0.5f
    drawRoundRect(Color(0xFFF1F5F9), Offset(bridgeLeft, bridgeTop), Size(bridgeW, bridgeH), CornerRadius(2f * scale))
    drawRect(Color(0xFF0F172A), Offset(bridgeLeft + 1.4f * scale, bridgeTop + 1.1f * scale), Size(bridgeW - 2.8f * scale, bridgeH * 0.25f))
    drawRoundRect(Color(0xFFDC2626), Offset(center.x - beamPx * 0.13f, bridgeTop + bridgeH * 0.50f), Size(beamPx * 0.26f, bridgeH * 0.40f), CornerRadius(1.4f * scale))
}

/**
 * Draws an assisting harbor tugboat with bow fenders and twin-screw wake.
 */
fun DrawScope.drawHarborTugboat(
    center: Offset,
    direction: TravelDirection,
    scale: Float,
) {
    rotate(degrees = direction.angleDeg, pivot = center) {
        val len = 18f * scale
        val wid = 8.4f * scale
        val left = center.x - len * 0.5f
        val top = center.y - wid * 0.5f
        // Foam wake
        drawLine(Color(0xFFBAE6FD).copy(alpha = 0.26f), Offset(left - 8f * scale, center.y - 2.0f * scale), Offset(left, center.y - 1.2f * scale), 1.4f * scale)
        drawLine(Color(0xFFBAE6FD).copy(alpha = 0.26f), Offset(left - 8f * scale, center.y + 2.0f * scale), Offset(left, center.y + 1.2f * scale), 1.4f * scale)
        // Red tug hull + black tire fender rim
        drawRoundRect(Color(0xFF0F172A), Offset(left - 0.8f * scale, top - 0.8f * scale), Size(len + 1.6f * scale, wid + 1.6f * scale), CornerRadius(4f * scale))
        drawRoundRect(Color(0xFFDC2626), Offset(left, top), Size(len, wid), CornerRadius(3.5f * scale))
        // White wheelhouse
        drawRoundRect(Color(0xFFF8FAFC), Offset(left + len * 0.42f, top + wid * 0.18f), Size(len * 0.34f, wid * 0.64f), CornerRadius(1.5f * scale))
        drawRect(Color(0xFF0F172A), Offset(left + len * 0.64f, top + wid * 0.22f), Size(len * 0.08f, wid * 0.56f))
    }
}

/**
 * Draws a realistic Ship-to-Shore (STS) port gantry crane with steel legs on the quay
 * and an articulated cantilever boom extending horizontally over the moored ship.
 */
fun DrawScope.drawStsGantryCrane(
    quayEdgeX: Float,
    centerY: Float,
    boomReachLeft: Float,
    backReachRight: Float,
    scale: Float,
    craneColor: Color = Color(0xFFEA580C),
) {
    val spanHalfY = 5.2f * scale
    // Cast shadow onto quay and vessel
    drawRect(
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(quayEdgeX - boomReachLeft + 3f * scale, centerY - 2.2f * scale + 4f * scale),
        size = Size(boomReachLeft + backReachRight, 4.4f * scale),
    )

    // Twin crane portal legs straddling quay crane rail
    drawRect(craneColor.copy(alpha = 0.88f), Offset(quayEdgeX + 2f * scale, centerY - spanHalfY), Size(12f * scale, 2.4f * scale))
    drawRect(craneColor.copy(alpha = 0.88f), Offset(quayEdgeX + 2f * scale, centerY + spanHalfY - 2.4f * scale), Size(12f * scale, 2.4f * scale))

    // Main horizontal cantilever boom reaching out over ship
    drawRect(
        color = craneColor,
        topLeft = Offset(quayEdgeX - boomReachLeft, centerY - 2.2f * scale),
        size = Size(boomReachLeft + backReachRight, 4.4f * scale),
    )
    // Structural truss cross-bracing along boom
    drawLine(Color.White.copy(alpha = 0.55f), Offset(quayEdgeX - boomReachLeft, centerY - 2.0f * scale), Offset(quayEdgeX + backReachRight, centerY - 2.0f * scale), 0.8f * scale)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(quayEdgeX - boomReachLeft, centerY + 2.0f * scale), Offset(quayEdgeX + backReachRight, centerY + 2.0f * scale), 0.8f * scale)

    // Operator trolley cab suspended over ship bay
    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(quayEdgeX - boomReachLeft * 0.58f, centerY - 3.0f * scale),
        size = Size(6.5f * scale, 6.0f * scale),
        cornerRadius = CornerRadius(1.2f * scale),
    )
    // Apex A-frame machinery house
    drawRoundRect(
        color = Color(0xFFF1F5F9),
        topLeft = Offset(quayEdgeX + 4.5f * scale, centerY - 3.8f * scale),
        size = Size(7.5f * scale, 7.6f * scale),
        cornerRadius = CornerRadius(1.2f * scale),
    )
}

/**
 * Draws a freight railroad spur (ballast bed, wooden ties, twin steel rails)
 * plus optional intermodal container well-cars.
 */
fun DrawScope.drawRailSpurWithCars(
    x: Float,
    topY: Float,
    bottomY: Float,
    scale: Float,
    carCenterYs: List<Float> = emptyList(),
) {
    val trackW = 8.5f * scale
    // Gravel ballast bed
    drawRect(
        color = Color(0xFF282E38),
        topLeft = Offset(x - trackW * 0.72f, topY),
        size = Size(trackW * 1.44f, bottomY - topY),
    )
    // Wooden crossties
    val tieStep = 4.2f * scale
    var ty = topY + 2f * scale
    while (ty < bottomY - 2f * scale) {
        drawLine(Color(0xFF4B3F36), Offset(x - trackW * 0.58f, ty), Offset(x + trackW * 0.58f, ty), 1.3f * scale)
        ty += tieStep
    }
    // Dual steel rails
    drawLine(Color(0xFF94A3B8), Offset(x - trackW * 0.34f, topY), Offset(x - trackW * 0.34f, bottomY), 1.1f * scale)
    drawLine(Color(0xFF94A3B8), Offset(x + trackW * 0.34f, topY), Offset(x + trackW * 0.34f, bottomY), 1.1f * scale)

    // Intermodal railcars carrying 40' containers
    val carColors = listOf(Color(0xFF0284C7), Color(0xFFD97706), Color(0xFF059669), Color(0xFFDC2626))
    carCenterYs.forEachIndexed { idx, cy ->
        val carW = 6.2f * scale
        val carH = 21f * scale
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.4f),
            topLeft = Offset(x - carW * 0.5f + 1.1f * scale, cy - carH * 0.5f + 1.3f * scale),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(1.2f * scale),
        )
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(x - carW * 0.5f, cy - carH * 0.5f),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(1.2f * scale),
        )
        drawRoundRect(
            color = carColors[idx % carColors.size],
            topLeft = Offset(x - carW * 0.42f, cy - carH * 0.44f),
            size = Size(carW * 0.84f, carH * 0.88f),
            cornerRadius = CornerRadius(0.9f * scale),
        )
    }
}

/**
 * Draws a cylindrical bulk fuel / chemical storage tank with containment shadow & catwalk rim.
 */
fun DrawScope.drawBulkFuelTank(
    center: Offset,
    radius: Float,
    scale: Float,
    tankColor: Color = Color(0xFFE2E8F0),
) {
    drawCircle(Color.Black.copy(alpha = 0.38f), radius, Offset(center.x + 2.2f * scale, center.y + 2.8f * scale))
    drawCircle(tankColor, radius, center)
    drawCircle(Color(0xFF94A3B8), radius * 0.72f, center, style = Stroke(0.9f * scale))
    drawCircle(Color(0xFF334155), radius * 0.20f, center)
    drawLine(Color(0xFF64748B), Offset(center.x, center.y), Offset(center.x + radius * 0.85f, center.y), 1.1f * scale)
}

/**
 * Draws a landscaped green urban park with tree canopies, walking paths, and shade shadows.
 */
fun DrawScope.drawLandscapedPark(
    topLeft: Offset,
    size: Size,
    scale: Float,
    treeOffsets: List<Pair<Float, Float>>,
) {
    drawRoundRect(
        color = Color(0xFF6EA15D),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(5f * scale),
    )
    drawRoundRect(
        color = Color(0xFF538246).copy(alpha = 0.55f),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(5f * scale),
        style = Stroke(1.0f * scale),
    )
    // Winding sunlit stone park footpath
    drawLine(
        color = Color(0xFFD5DCE2),
        start = Offset(topLeft.x + size.width * 0.12f, topLeft.y + size.height * 0.75f),
        end = Offset(topLeft.x + size.width * 0.88f, topLeft.y + size.height * 0.25f),
        strokeWidth = 2.4f * scale,
    )
    treeOffsets.forEach { (fx, fy) ->
        val tc = Offset(topLeft.x + size.width * fx, topLeft.y + size.height * fy)
        // Soft SE cast shadow
        drawCircle(Color(0xFF0F172A).copy(alpha = 0.16f), 4.7f * scale, Offset(tc.x + 1.8f * scale, tc.y + 2.2f * scale))
        drawCircle(Color(0xFF3E7B3B), 4.4f * scale, tc)
        drawCircle(Color(0xFF64AD57), 2.8f * scale, Offset(tc.x - 0.7f * scale, tc.y - 0.7f * scale))
    }
}

/**
 * Draws a rooftop or pad helipad with crisp safety ring and H marking.
 */
fun DrawScope.drawHelipad(
    center: Offset,
    radius: Float,
    scale: Float,
) {
    drawCircle(Color(0xFF1E293B), radius, center)
    drawCircle(HighwayGold.copy(alpha = 0.78f), radius * 0.85f, center, style = Stroke(1.2f * scale))
    val hHalf = radius * 0.40f
    drawLine(Color.White.copy(alpha = 0.85f), Offset(center.x - hHalf, center.y - hHalf), Offset(center.x - hHalf, center.y + hHalf), 1.3f * scale)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(center.x + hHalf, center.y - hHalf), Offset(center.x + hHalf, center.y + hHalf), 1.3f * scale)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(center.x - hHalf, center.y), Offset(center.x + hHalf, center.y), 1.3f * scale)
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
    val shadowDx = 3.4f * scale * elev
    val shadowDy = 4.4f * scale * elev

    // 1. Soft daytime penumbra cast shadow (afternoon sun from NW -> SE)
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.08f),
        topLeft = Offset(topLeft.x + shadowDx * 1.45f, topLeft.y + shadowDy * 1.45f),
        size = Size(size.width + 2.0f * scale, size.height + 2.0f * scale),
        cornerRadius = CornerRadius(5f * scale),
    )
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.14f),
        topLeft = Offset(topLeft.x + shadowDx * 1.0f, topLeft.y + shadowDy * 1.0f),
        size = Size(size.width + 0.6f * scale, size.height + 0.6f * scale),
        cornerRadius = CornerRadius(4f * scale),
    )
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.20f),
        topLeft = Offset(topLeft.x + shadowDx * 0.50f, topLeft.y + shadowDy * 0.50f),
        size = size,
        cornerRadius = cr,
    )

    // 2. 2.5D Extruded Facade Skirt (sunlit daytime masonry/steel wall)
    val skirtH = (2.6f * scale * elev).coerceAtMost(8f * scale)
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(topLeft.x + 1.0f * scale, topLeft.y + skirtH),
        size = size,
        cornerRadius = cr,
    )
    drawRoundRect(
        color = baseColor.copy(alpha = 0.72f),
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
        color = Color(0xFF545D68),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(3f * scale),
    )

    val lineColor = Color.White.copy(alpha = 0.62f)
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
    val totalLen = 34.5f * scale
    val wid = 8.8f * scale
    val left = c.x - totalLen / 2f
    val top = c.y - wid / 2f

    // 1. Coupled 53' Semi-Trailer with drop shadow, panel ribs & tail lamps
    val trailerLen = totalLen * 0.61f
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
        drawLine(Color(0xFF64748B).copy(alpha = 0.36f * alpha), Offset(rx, top + 1f * scale), Offset(rx, top + wid - 1f * scale), 0.9f * scale)
    }

    // 2. Fifth-Wheel Coupling Frame Bridge
    drawRect(
        color = Color(0xFF1E293B).copy(alpha = alpha),
        topLeft = Offset(left + trailerLen - 0.5f * scale, c.y - 1.7f * scale),
        size = Size(3.0f * scale, 3.4f * scale),
    )

    // 3. American Long-Hood Class 8 Tractor (Fifth-Wheel Rear Deck -> 72" Sleeper -> Cab -> Tapered Long Hood -> Chrome Grille)
    val tractorLeft = left + trailerLen + 1.0f * scale
    val tractorLen = totalLen * 0.35f
    val cabWid = wid - 0.8f * scale
    val cabTop = top + 0.4f * scale

    drawAmericanLongHoodTractorBody(
        left = tractorLeft,
        top = cabTop,
        len = tractorLen,
        wid = cabWid,
        cabColor = cabColor,
        scale = scale,
        alpha = alpha,
        includeFrameDeck = true,
    )

    val headX = tractorLeft + tractorLen
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.95f * alpha), 1.05f * scale, Offset(headX, cabTop + cabWid * 0.20f))
    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.95f * alpha), 1.05f * scale, Offset(headX, cabTop + cabWid * 0.80f))
    val cone = Path().apply {
        moveTo(headX, cabTop + cabWid * 0.14f)
        lineTo(headX + 13f * scale, cabTop - 2.2f * scale)
        lineTo(headX + 13f * scale, cabTop + cabWid + 2.2f * scale)
        lineTo(headX, cabTop + cabWid * 0.86f)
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

/**
 * Draws an American long-hood tractor top-down facing EAST (+X).
 * Geometry features fifth-wheel tandem deck, twin chrome stacks, contoured sleeper roof,
 * split wrap-around windshield, sculpted tapered hood flanked by steer fenders, and chrome bumper/grille.
 */
private fun DrawScope.drawAmericanLongHoodTractorBody(
    left: Float,
    top: Float,
    len: Float,
    wid: Float,
    cabColor: Color,
    scale: Float,
    alpha: Float,
    includeFrameDeck: Boolean,
) {
    val cy = top + wid * 0.5f
    val sleeveStart = if (includeFrameDeck) left + len * 0.20f else left + len * 0.14f
    val hoodStart = left + len * 0.62f

    // Exposed rear chassis frame deck & tandem tires behind sleeper
    if (includeFrameDeck) {
        drawRoundRect(
            color = Color(0xFF1E293B).copy(alpha = alpha),
            topLeft = Offset(left, cy - wid * 0.24f),
            size = Size(len * 0.28f, wid * 0.48f),
            cornerRadius = CornerRadius(1.0f * scale),
        )
        val tireColor = Color(0xFF0F1319).copy(alpha = alpha)
        drawRect(tireColor, Offset(left + len * 0.03f, top + 0.2f * scale), Size(2.2f * scale, 1.3f * scale))
        drawRect(tireColor, Offset(left + len * 0.15f, top + 0.2f * scale), Size(2.2f * scale, 1.3f * scale))
        drawRect(tireColor, Offset(left + len * 0.03f, top + wid - 1.5f * scale), Size(2.2f * scale, 1.3f * scale))
        drawRect(tireColor, Offset(left + len * 0.15f, top + wid - 1.5f * scale), Size(2.2f * scale, 1.3f * scale))
        // Fifth wheel plate
        drawCircle(Color(0xFF475569).copy(alpha = alpha), 1.3f * scale, Offset(left + len * 0.10f, cy))
    }

    // Cast ground shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.42f * alpha),
        topLeft = Offset(sleeveStart + 1.1f * scale, top + 1.3f * scale),
        size = Size((left + len) - sleeveStart, wid),
        cornerRadius = CornerRadius(2.0f * scale),
    )

    // Steer-axle sculpted fenders flanking the tapered hood
    val fenderColor = cabColor.copy(alpha = alpha * 0.88f)
    drawRoundRect(
        color = fenderColor,
        topLeft = Offset(hoodStart - 0.5f * scale, top + 0.15f * scale),
        size = Size(len * 0.34f, wid * 0.22f),
        cornerRadius = CornerRadius(1.4f * scale),
    )
    drawRoundRect(
        color = fenderColor,
        topLeft = Offset(hoodStart - 0.5f * scale, top + wid * 0.78f - 0.15f * scale),
        size = Size(len * 0.34f, wid * 0.22f),
        cornerRadius = CornerRadius(1.4f * scale),
    )

    // 72" Sleeper & main cab shell
    drawRoundRect(
        color = cabColor.copy(alpha = alpha),
        topLeft = Offset(sleeveStart, top),
        size = Size(hoodStart - sleeveStart + 1.0f * scale, wid),
        cornerRadius = CornerRadius(1.8f * scale),
    )

    // Tapered American Long-Hood polygon extending to chrome bullnose grille
    val hoodTopOuter = top + wid * 0.15f
    val hoodBotOuter = top + wid * 0.85f
    val noseTop = top + wid * 0.22f
    val noseBot = top + wid * 0.78f
    val noseX = left + len - 1.1f * scale
    val hoodPath = Path().apply {
        moveTo(hoodStart, hoodTopOuter)
        lineTo(noseX, noseTop)
        lineTo(noseX, noseBot)
        lineTo(hoodStart, hoodBotOuter)
        close()
    }
    drawPath(hoodPath, color = cabColor.copy(alpha = alpha))

    // Center raised hood crown & aero air-intake crease
    drawLine(
        color = Color.White.copy(alpha = 0.28f * alpha),
        start = Offset(hoodStart + 0.8f * scale, cy),
        end = Offset(noseX - 0.6f * scale, cy),
        strokeWidth = 1.2f * scale,
    )

    // Sleeper roof aerodynamic ridge & subtle wind deflector
    drawRoundRect(
        color = Color.White.copy(alpha = 0.14f * alpha),
        topLeft = Offset(sleeveStart + 1.0f * scale, top + wid * 0.18f),
        size = Size((hoodStart - sleeveStart) * 0.48f, wid * 0.64f),
        cornerRadius = CornerRadius(1.1f * scale),
    )

    // Black raked split windshield at cab front
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.96f * alpha),
        topLeft = Offset(hoodStart - len * 0.12f, top + wid * 0.12f),
        size = Size(len * 0.11f, wid * 0.76f),
        cornerRadius = CornerRadius(1.0f * scale),
    )

    // Dual Chrome Vertical Exhaust Stacks tucked behind cab corners
    drawCircle(Color(0xFFCBD5E1).copy(alpha = alpha), 0.95f * scale, Offset(sleeveStart + (hoodStart - sleeveStart) * 0.46f, top + 0.9f * scale))
    drawCircle(Color(0xFFCBD5E1).copy(alpha = alpha), 0.95f * scale, Offset(sleeveStart + (hoodStart - sleeveStart) * 0.46f, top + wid - 0.9f * scale))

    // Chrome Radiator Grille Crown & Heavy Front Bumper
    drawRoundRect(
        color = Color(0xFFE2E8F0).copy(alpha = 0.95f * alpha),
        topLeft = Offset(noseX - 0.4f * scale, top + wid * 0.12f),
        size = Size(1.5f * scale, wid * 0.76f),
        cornerRadius = CornerRadius(0.7f * scale),
    )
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
    // Subtle daytime running lamps (no night headlight cones)
    drawCircle(Color(0xFFFFFFFF).copy(alpha = 0.72f * alpha), 0.75f * scale, Offset(headX, top + wid * 0.22f))
    drawCircle(Color(0xFFFFFFFF).copy(alpha = 0.72f * alpha), 0.75f * scale, Offset(headX, top + wid * 0.78f))

    val tailAlpha = if (isBraking) 0.95f else 0.48f
    val tailRadius = if (isBraking) 1.25f * scale else 0.80f * scale
    drawCircle(Color(0xFFDC2626).copy(alpha = tailAlpha * alpha), tailRadius, Offset(left, top + wid * 0.22f))
    drawCircle(Color(0xFFDC2626).copy(alpha = tailAlpha * alpha), tailRadius, Offset(left, top + wid * 0.78f))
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
        val len = 12.2f * scale
        val wid = 8.0f * scale
        val left = center.x - len / 2f
        val top = center.y - wid / 2f
        drawAmericanLongHoodTractorBody(
            left = left,
            top = top,
            len = len,
            wid = wid,
            cabColor = cabColor,
            scale = scale,
            alpha = 0.98f,
            includeFrameDeck = true,
        )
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

/**
 * Draws a fenced industrial or logistics yard with concrete pad, subtle perimeter fence,
 * gate opening, and soft SE cast shadow.
 */
fun DrawScope.drawFencedYardPad(
    topLeft: Offset,
    size: Size,
    scale: Float,
    padColor: Color = Color(0xFFA4AEB8),
    fenceColor: Color = Color(0xFF64748B),
    accentBorder: Color? = null,
) {
    val cr = CornerRadius(4f * scale)
    drawRoundRect(padColor, topLeft, size, cr)
    drawRoundRect(
        color = accentBorder ?: fenceColor.copy(alpha = 0.75f),
        topLeft = topLeft,
        size = size,
        cornerRadius = cr,
        style = Stroke(width = 1.2f * scale),
    )
    // Subtle expansion-joint lines on concrete yard
    val midX = topLeft.x + size.width * 0.5f
    val midY = topLeft.y + size.height * 0.5f
    drawLine(Color.Black.copy(alpha = 0.06f), Offset(midX, topLeft.y + 3f * scale), Offset(midX, topLeft.y + size.height - 3f * scale), 0.8f * scale)
    drawLine(Color.Black.copy(alpha = 0.06f), Offset(topLeft.x + 3f * scale, midY), Offset(topLeft.x + size.width - 3f * scale, midY), 0.8f * scale)
}

/**
 * Draws a stack of wooden freight pallets / crates with soft cast shadow.
 */
fun DrawScope.drawPalletStack(
    topLeft: Offset,
    size: Size,
    scale: Float,
    crateColor: Color = Color(0xFFD97706),
) {
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.16f),
        topLeft = Offset(topLeft.x + 1.4f * scale, topLeft.y + 1.8f * scale),
        size = size,
        cornerRadius = CornerRadius(1.2f * scale),
    )
    drawRoundRect(
        color = crateColor,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(1.2f * scale),
    )
    drawLine(
        color = Color(0xFF78350F).copy(alpha = 0.45f),
        start = Offset(topLeft.x + size.width * 0.5f, topLeft.y + 1f * scale),
        end = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height - 1f * scale),
        strokeWidth = 0.8f * scale,
    )
}

/**
 * Draws a commercial waste dumpster or hazmat drum bin with soft shadow.
 */
fun DrawScope.drawYardDumpster(
    topLeft: Offset,
    scale: Float,
    color: Color = Color(0xFF15803D),
) {
    val w = 5.4f * scale
    val h = 3.6f * scale
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.18f),
        topLeft = Offset(topLeft.x + 1.0f * scale, topLeft.y + 1.3f * scale),
        size = Size(w, h),
        cornerRadius = CornerRadius(0.8f * scale),
    )
    drawRoundRect(color, topLeft, Size(w, h), CornerRadius(0.8f * scale))
    drawRect(Color(0xFF1E293B), Offset(topLeft.x + 0.6f * scale, topLeft.y + 0.5f * scale), Size(w - 1.2f * scale, h * 0.45f))
}

/**
 * Draws a covered fuel/teller canopy with bright roof and cast shadow.
 */
fun DrawScope.drawCanopyStructure(
    topLeft: Offset,
    size: Size,
    scale: Float,
    canopyColor: Color = Color(0xFFF1F5F9),
    trimColor: Color = Color(0xFFEA580C),
) {
    val cr = CornerRadius(2.2f * scale)
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.20f),
        topLeft = Offset(topLeft.x + 2.2f * scale, topLeft.y + 2.8f * scale),
        size = size,
        cornerRadius = cr,
    )
    drawRoundRect(canopyColor, topLeft, size, cr)
    drawRoundRect(trimColor, topLeft, size, cr, style = Stroke(1.3f * scale))
}

/**
 * Draws a landscaped courtyard planter bed with green shrubs/trees.
 */
fun DrawScope.drawCourtyardPlanter(
    topLeft: Offset,
    size: Size,
    scale: Float,
) {
    drawRoundRect(Color(0xFF6EA15D), topLeft, size, CornerRadius(2.5f * scale))
    drawRoundRect(Color(0xFFCBD5E1), topLeft, size, CornerRadius(2.5f * scale), style = Stroke(0.9f * scale))
    val c = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.5f)
    drawCircle(Color(0xFF0F172A).copy(alpha = 0.14f), 2.8f * scale, Offset(c.x + 1.0f * scale, c.y + 1.2f * scale))
    drawCircle(Color(0xFF3E7B3B), 2.6f * scale, c)
    drawCircle(Color(0xFF64AD57), 1.6f * scale, Offset(c.x - 0.4f * scale, c.y - 0.4f * scale))
}

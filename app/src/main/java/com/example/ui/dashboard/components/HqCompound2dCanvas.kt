package com.example.ui.dashboard.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.HqBuilding
import com.example.ui.dashboard.HqBuildingType
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

private data class HqRoadVehicle(
    val direction: TravelDirection,
    val roadCenterNorm: Float,
    val isHighway: Boolean,
    val laneIndex: Int,
    var progress: Float,
    val speedPerSec: Float,
    val kind: VehicleKind,
    val bodyColor: Color,
    val trailerColor: Color = Color(0xFFE2E8F0),
    var isBraking: Boolean = false,
)

/**
 * Realistic 2D top-down Trucking HQ Terminal Compound connected via a bold
 * left-hand-drive city arterial road directly to a 4-lane Interstate Highway
 * along the coastal edge.
 */
@Composable
fun HqCompound2dCanvas(
    buildings: List<HqBuilding>,
    selectedBuilding: HqBuilding?,
    cameraResetTick: Int,
    onBuildingClick: (HqBuilding) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(cameraResetTick) {
        if (cameraResetTick > 0) {
            scale = 1f
            panOffset = Offset.Zero
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hq_2d_pulse")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hq_building_pulse",
    )
    val waterPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hq_water_phase",
    )

    val arterialRoadY = 0.775f
    val highwayCenterX = 0.905f
    val gateJunctionX = 0.49f

    var signalPhase by remember { mutableStateOf(SignalPhase.EW_GREEN) }
    var frameTick by remember { mutableIntStateOf(0) }

    val roadVehicles = remember {
        mutableStateListOf(
            // 4-Lane Left-Hand-Drive Interstate Highway (Northbound left, Southbound right)
            HqRoadVehicle(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.18f, speedPerSec = 0.023f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold, trailerColor = Color(0xFFE2E8F0)),
            HqRoadVehicle(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.64f, speedPerSec = 0.030f, kind = VehicleKind.SUV, bodyColor = Color(0xFF38BDF8)),
            HqRoadVehicle(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.35f, speedPerSec = 0.022f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF0EA5E9), trailerColor = Color(0xFFCBD5E1)),
            HqRoadVehicle(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.80f, speedPerSec = 0.029f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFACC15)),

            // Front LHT City Arterial Road (Eastbound = top lane, Westbound = bottom lane)
            HqRoadVehicle(TravelDirection.EAST, arterialRoadY, isHighway = false, laneIndex = 0, progress = 0.16f, speedPerSec = 0.016f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF17B26A), trailerColor = Color(0xFFF1F5F9)),
            HqRoadVehicle(TravelDirection.EAST, arterialRoadY, isHighway = false, laneIndex = 0, progress = 0.62f, speedPerSec = 0.019f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
            HqRoadVehicle(TravelDirection.WEST, arterialRoadY, isHighway = false, laneIndex = 0, progress = 0.76f, speedPerSec = 0.017f, kind = VehicleKind.BUS, bodyColor = Color(0xFF0284C7)),
            HqRoadVehicle(TravelDirection.WEST, arterialRoadY, isHighway = false, laneIndex = 0, progress = 0.28f, speedPerSec = 0.018f, kind = VehicleKind.SUV, bodyColor = Color(0xFFF87171)),
        )
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var signalTimer = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                signalTimer = (signalTimer + dt) % 14f
                signalPhase = when {
                    signalTimer < 6.0f -> SignalPhase.EW_GREEN
                    signalTimer < 7.5f -> SignalPhase.EW_AMBER
                    signalTimer < 12.5f -> SignalPhase.NS_GREEN
                    else -> SignalPhase.NS_AMBER
                }

                for (i in roadVehicles.indices) {
                    val v = roadVehicles[i]
                    var stop = false
                    if (!v.isHighway && (signalPhase == SignalPhase.NS_GREEN || signalPhase == SignalPhase.NS_AMBER || signalPhase == SignalPhase.EW_AMBER)) {
                        stop = when (v.direction) {
                            TravelDirection.EAST -> v.progress in (gateJunctionX - 0.055f)..(gateJunctionX - 0.030f)
                            TravelDirection.WEST -> v.progress in (gateJunctionX + 0.030f)..(gateJunctionX + 0.055f)
                            else -> false
                        }
                    }
                    v.isBraking = stop
                    if (!stop) {
                        val delta = v.speedPerSec * dt
                        var next = when (v.direction) {
                            TravelDirection.SOUTH, TravelDirection.EAST -> v.progress + delta
                            TravelDirection.NORTH, TravelDirection.WEST -> v.progress - delta
                        }
                        val minB = if (v.isHighway) 0.0f else 0.02f
                        val maxB = if (v.isHighway) 1.0f else 0.83f
                        if (next > maxB) next = minB
                        if (next < minB) next = maxB
                        v.progress = next
                    }
                }
                frameTick++
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF081622))
            .testTag("hq_compound_2d_canvas")
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.85f, 2.3f)
                    val maxPanX = size.width * 0.45f * newScale
                    val maxPanY = size.height * 0.35f * newScale
                    val scaledPan = (panOffset - centroid) * (newScale / scale) + centroid + pan
                    scale = newScale
                    panOffset = Offset(
                        x = scaledPan.x.coerceIn(-maxPanX, maxPanX),
                        y = scaledPan.y.coerceIn(-maxPanY, maxPanY),
                    )
                }
            },
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val worldW = widthPx * 1.06f
        val worldH = heightPx * 1.02f
        val baseOriginX = (widthPx - worldW) / 2f
        val baseOriginY = (heightPx - worldH) / 2f
        val dpBase = (widthPx / 412f).coerceAtLeast(1f)

        fun toScreen(nx: Float, ny: Float): Offset = Offset(
            x = (baseOriginX + nx * worldW) * scale + panOffset.x,
            y = (baseOriginY + ny * worldH) * scale + panOffset.y,
        )

        fun buildingRect(b: HqBuilding): Rect {
            val tlPt = toScreen(b.normX, b.normY)
            val brPt = toScreen(b.normX + b.normW, b.normY + b.normH)
            return Rect(tlPt.x, tlPt.y, brPt.x, brPt.y)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(buildings, scale, panOffset) {
                    detectTapGestures { tapOffset ->
                        val hit = buildings.firstOrNull { b ->
                            buildingRect(b).inflate(10f).contains(tapOffset)
                        }
                        if (hit != null) {
                            onBuildingClick(hit)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = frameTick
                if (tick < 0) return@Canvas

                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val uiScale = scale * dpBase
                val tl = toScreen(0f, 0f)
                val br = toScreen(1f, 1f)
                val mapW = br.x - tl.x
                val mapH = br.y - tl.y

                // 1. Realistic Animated Water along right coastal corridor & outer margins
                drawRealisticWaterBackground(w, h, waterPhase, uiScale)

                // Industrial Urban Land District (x: 0.0..0.84, y: 0.14..0.88) + Seawall
                val landW = mapW * 0.840f
                drawRoundRect(
                    color = Color(0xFF1F536E).copy(alpha = 0.4f),
                    topLeft = Offset(0f, tl.y + mapH * 0.13f),
                    size = Size(tl.x + landW + 8f * uiScale, mapH * 0.76f),
                    cornerRadius = CornerRadius(12f * uiScale),
                )
                drawRect(
                    color = Color(0xFF131922),
                    topLeft = Offset(0f, tl.y + mapH * 0.14f),
                    size = Size(tl.x + landW, mapH * 0.74f),
                )
                drawLine(
                    color = Color(0xFF475569),
                    start = Offset(tl.x + landW, tl.y + mapH * 0.14f),
                    end = Offset(tl.x + landW, tl.y + mapH * 0.88f),
                    strokeWidth = 2.4f * uiScale,
                )

                // Random Neighboring City / Industrial Buildings around HQ so compound feels embedded in city!
                drawNeighboringUrbanBlocks(tl, mapW, mapH, uiScale)

                // 2. Main Fenced Trucking Terminal Compound Yard (x: 0.09..0.83, y: 0.19..0.72)
                val yardLeft = tl.x + mapW * 0.09f
                val yardTop = tl.y + mapH * 0.19f
                val yardW = mapW * 0.74f
                val yardH = mapH * 0.53f

                drawRoundRect(Color(0xFF1D232C), Offset(yardLeft, yardTop), Size(yardW, yardH), CornerRadius(10f * uiScale))
                // Heavy concrete maintenance & loading aprons
                drawRoundRect(Color(0xFF28303C), Offset(tl.x + mapW * 0.115f, tl.y + mapH * 0.21f), Size(mapW * 0.705f, mapH * 0.16f), CornerRadius(6f * uiScale))
                drawRoundRect(Color(0xFF262D38), Offset(tl.x + mapW * 0.56f, tl.y + mapH * 0.53f), Size(mapW * 0.26f, mapH * 0.17f), CornerRadius(6f * uiScale))

                // 3. One-Way Counter-Clockwise Truck Circulation Loop & Trailer Staging Bays
                drawYardCirculationAndBays(tl, mapW, mapH, uiScale)

                // 4. Segregated Employee & Visitor Car Lot (Front-Left outside heavy truck flow!)
                drawStripedParkingLot(
                    topLeft = Offset(tl.x + mapW * 0.13f, tl.y + mapH * 0.672f),
                    size = Size(mapW * 0.24f, mapH * 0.036f),
                    stallsCount = 6,
                    verticalStalls = true,
                    scale = uiScale,
                    parkedCarIndices = listOf(0, 1, 3, 4),
                )

                // 5. Main Gatehouse & Weighbridge Scale Pad
                drawGatehouseAndScale(tl, mapW, mapH, uiScale)

                // 6. Bold LHT City Arterial Road + 4-Lane Interstate Highway
                val roadThick = 22f * uiScale
                val hwW = 46f * uiScale
                drawCompoundArterialAndHighway(
                    tl = tl,
                    mapW = mapW,
                    mapH = mapH,
                    h = h,
                    arterialRoadY = arterialRoadY,
                    highwayCenterX = highwayCenterX,
                    gateJunctionX = gateJunctionX,
                    roadThick = roadThick,
                    hwW = hwW,
                    signalPhase = signalPhase,
                    scale = uiScale,
                )

                // 7. Parked Realistic Semi-Trucks & Solo Tractors in Yard Staging Bays & Fuel Apron
                drawParkedSemiRig(Offset(tl.x + mapW * 0.43f, tl.y + mapH * 0.44f), TravelDirection.NORTH, HighwayGold, Color(0xFFE2E8F0), uiScale * 0.78f)
                drawParkedSemiRig(Offset(tl.x + mapW * 0.49f, tl.y + mapH * 0.44f), TravelDirection.NORTH, ElectricCyan, Color(0xFFCBD5E1), uiScale * 0.78f)
                drawParkedSemiRig(Offset(tl.x + mapW * 0.55f, tl.y + mapH * 0.44f), TravelDirection.NORTH, Color(0xFF17B26A), Color(0xFFF1F5F9), uiScale * 0.78f)
                drawParkedTractorCabOnly(Offset(tl.x + mapW * 0.66f, tl.y + mapH * 0.415f), TravelDirection.NORTH, Color(0xFFF79009), uiScale * 0.82f)
                drawParkedSemiRig(Offset(tl.x + mapW * 0.695f, tl.y + mapH * 0.688f), TravelDirection.EAST, Color(0xFF0EA5E9), Color(0xFFE2E8F0), uiScale * 0.74f)

                // 8. Realistic Textured 2D Rooftop HQ Buildings (occupying their yard zones cleanly)
                buildings.forEach { building ->
                    val isSelected = selectedBuilding?.type == building.type
                    drawRealisticHqBuildingRooftop(
                        building = building,
                        tl = tl,
                        mapW = mapW,
                        mapH = mapH,
                        isSelected = isSelected,
                        glowPulse = glowPulse,
                        scale = uiScale,
                    )
                }

                // 9. Perimeter Security Fence & High-Mast LED Yard Floodlights
                drawRoundRect(
                    color = Color(0xFF64748B).copy(alpha = 0.78f),
                    topLeft = Offset(yardLeft, yardTop),
                    size = Size(yardW, yardH),
                    cornerRadius = CornerRadius(10f * uiScale),
                    style = Stroke(width = 2.0f * uiScale),
                )
                listOf(
                    0.11f to 0.21f, 0.50f to 0.21f, 0.82f to 0.21f,
                    0.11f to 0.54f, 0.53f to 0.47f, 0.82f to 0.70f,
                ).forEach { (lx, ly) ->
                    drawStreetLamp(Offset(tl.x + mapW * lx, tl.y + mapH * ly), uiScale * 0.92f, Color(0xFFE0F2FE))
                }

                // 10. Live LHT Vehicles Locked Strictly to Pixel-Exact Lanes!
                roadVehicles.forEach { v ->
                    val aveLaneOffset = roadThick * 0.25f
                    val pos = if (v.isHighway) {
                        val laneOffset = when {
                            v.direction == TravelDirection.NORTH && v.laneIndex == 0 -> -hwW * 0.36f
                            v.direction == TravelDirection.NORTH -> -hwW * 0.16f
                            v.direction == TravelDirection.SOUTH && v.laneIndex == 0 -> hwW * 0.36f
                            else -> hwW * 0.16f
                        }
                        val pt = toScreen(v.roadCenterNorm, v.progress)
                        Offset(pt.x + laneOffset, pt.y)
                    } else {
                        val pt = toScreen(v.progress, v.roadCenterNorm)
                        when (v.direction) {
                            TravelDirection.EAST -> Offset(pt.x, pt.y - aveLaneOffset)
                            TravelDirection.WEST -> Offset(pt.x, pt.y + aveLaneOffset)
                            else -> pt
                        }
                    }

                    val edgeAlpha = if (v.isHighway) {
                        when {
                            v.progress < 0.14f -> (v.progress / 0.14f).coerceIn(0f, 1f)
                            v.progress > 0.86f -> ((1f - v.progress) / 0.14f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                    } else {
                        when {
                            v.progress < 0.08f -> (v.progress / 0.08f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                    }

                    drawRealisticVehicle(
                        center = pos,
                        direction = v.direction,
                        kind = v.kind,
                        bodyColor = v.bodyColor,
                        trailerColor = v.trailerColor,
                        scale = uiScale * 0.78f,
                        alpha = edgeAlpha,
                        isBraking = v.isBraking,
                    )
                }

                // 11. Top & Bottom Atmospheric Fog Fade so Highway Disappears Smoothly
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF081622), Color(0xFF081622).copy(alpha = 0.72f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.16f,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, h * 0.16f),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, NightBase.copy(alpha = 0.82f), NightBase),
                        startY = h * 0.84f,
                        endY = h,
                    ),
                    topLeft = Offset(0f, h * 0.84f),
                    size = Size(w, h * 0.16f),
                )
            }

            buildings.forEach { building ->
                val badgePos = toScreen(
                    building.normX + building.normW * 0.5f,
                    building.normY - 0.015f,
                )
                val isSelected = selectedBuilding?.type == building.type
                Box(
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (badgePos.x - with(density) { 56.dp.toPx() }).roundToInt(),
                            y = (badgePos.y - with(density) { 26.dp.toPx() }).roundToInt(),
                        )
                    },
                ) {
                    HqBuildingTagPill(
                        building = building,
                        isSelected = isSelected,
                        onClick = { onBuildingClick(building) },
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawNeighboringUrbanBlocks(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
) {
    fun pos(nx: Float, ny: Float) = Offset(tl.x + mapW * nx, tl.y + mapH * ny)
    fun sz(nw: Float, nh: Float) = Size(mapW * nw, mapH * nh)

    // North bordering industrial sheds & greenery
    drawTexturedBuildingRoof(pos(0.10f, 0.148f), sz(0.18f, 0.032f), Color(0xFF334155), RoofStyle.CORRUGATED_STEEL, scale, addHvac = false)
    drawTexturedBuildingRoof(pos(0.34f, 0.148f), sz(0.16f, 0.032f), Color(0xFF3B4352), RoofStyle.TAR_MEMBRANE, scale, addHvac = false)
    drawTexturedBuildingRoof(pos(0.56f, 0.148f), sz(0.22f, 0.032f), Color(0xFF475569), RoofStyle.PITCHED_SLATE, scale, addHvac = false)

    // South across arterial road: commercial shops, parking lot & apartment blocks
    drawTexturedBuildingRoof(pos(0.08f, 0.818f), sz(0.17f, 0.050f), Color(0xFF475569), RoofStyle.PITCHED_SLATE, scale)
    drawStripedParkingLot(pos(0.265f, 0.818f), sz(0.14f, 0.050f), stallsCount = 5, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2, 4))
    drawTexturedBuildingRoof(pos(0.42f, 0.818f), sz(0.19f, 0.050f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale)
    drawTexturedBuildingRoof(pos(0.63f, 0.818f), sz(0.18f, 0.050f), Color(0xFF384152), RoofStyle.CORRUGATED_STEEL, scale)

    // Street trees along yard perimeter
    listOf(0.05f to 0.24f, 0.05f to 0.40f, 0.05f to 0.58f, 0.05f to 0.70f).forEach { (tx, ty) ->
        drawCircle(Color(0xFF1A3A2E), 7f * scale, pos(tx, ty))
        drawCircle(Color(0xFF234D3C), 4.2f * scale, pos(tx, ty))
    }
}

private fun DrawScope.drawYardCirculationAndBays(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
) {
    drawLaneArrow(Offset(tl.x + mapW * 0.51f, tl.y + mapH * 0.525f), TravelDirection.EAST, scale * 0.85f)
    drawLaneArrow(Offset(tl.x + mapW * 0.79f, tl.y + mapH * 0.445f), TravelDirection.NORTH, scale * 0.85f)
    drawLaneArrow(Offset(tl.x + mapW * 0.51f, tl.y + mapH * 0.375f), TravelDirection.WEST, scale * 0.85f)
    drawLaneArrow(Offset(tl.x + mapW * 0.38f, tl.y + mapH * 0.465f), TravelDirection.SOUTH, scale * 0.85f)

    // Trailer Staging Grid (3 semi bays at 0.43, 0.49, 0.55)
    val stallColor = HighwayGold.copy(alpha = 0.48f)
    for (i in 0..3) {
        val sx = tl.x + mapW * (0.40f + i * 0.06f)
        drawLine(stallColor, Offset(sx, tl.y + mapH * 0.405f), Offset(sx, tl.y + mapH * 0.48f), 1.1f * scale)
    }
    drawLine(stallColor, Offset(tl.x + mapW * 0.40f, tl.y + mapH * 0.405f), Offset(tl.x + mapW * 0.58f, tl.y + mapH * 0.405f), 1.1f * scale)
}

private fun DrawScope.drawGatehouseAndScale(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
) {
    val gateLeft = tl.x + mapW * 0.435f
    val gateTop = tl.y + mapH * 0.68f
    val gateW = mapW * 0.11f
    val gateH = mapH * 0.075f
    drawRect(Color(0xFF252D39), Offset(gateLeft, gateTop), Size(gateW, gateH))

    // Weighbridge Scale Platform
    drawRoundRect(Color(0xFF475569), Offset(tl.x + mapW * 0.445f, tl.y + mapH * 0.692f), Size(mapW * 0.036f, mapH * 0.042f), CornerRadius(2f * scale))
    drawRoundRect(HighwayGold.copy(alpha = 0.65f), Offset(tl.x + mapW * 0.445f, tl.y + mapH * 0.692f), Size(mapW * 0.036f, mapH * 0.042f), CornerRadius(2f * scale), style = Stroke(1.1f * scale))

    // Gatehouse security booth
    drawRoundRect(Color(0xFF3B4758), Offset(tl.x + mapW * 0.486f, tl.y + mapH * 0.704f), Size(mapW * 0.014f, mapH * 0.022f), CornerRadius(2f * scale))
    drawLine(HighwayGold, Offset(tl.x + mapW * 0.44f, tl.y + mapH * 0.716f), Offset(tl.x + mapW * 0.48f, tl.y + mapH * 0.716f), 1.6f * scale)
    drawLine(HighwayGold, Offset(tl.x + mapW * 0.505f, tl.y + mapH * 0.716f), Offset(tl.x + mapW * 0.545f, tl.y + mapH * 0.716f), 1.6f * scale)
}

private fun DrawScope.drawCompoundArterialAndHighway(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    h: Float,
    arterialRoadY: Float,
    highwayCenterX: Float,
    gateJunctionX: Float,
    roadThick: Float,
    hwW: Float,
    signalPhase: SignalPhase,
    scale: Float,
) {
    val roadY = tl.y + mapH * arterialRoadY
    val sidewalkThick = roadThick + 6f * scale
    val hwX = tl.x + mapW * highwayCenterX
    val roadEndX = hwX - hwW * 0.48f

    // Bold LHT Arterial Road
    drawRect(Color(0xFF3E4754), Offset(0f, roadY - sidewalkThick * 0.5f), Size(roadEndX, sidewalkThick))
    drawRect(Color(0xFF232A35), Offset(0f, roadY - roadThick * 0.5f), Size(roadEndX, roadThick))
    drawLine(HighwayGold.copy(alpha = 0.68f), Offset(0f, roadY - 0.8f * scale), Offset(roadEndX, roadY - 0.8f * scale), 1.0f * scale)
    drawLine(HighwayGold.copy(alpha = 0.68f), Offset(0f, roadY + 0.8f * scale), Offset(roadEndX, roadY + 0.8f * scale), 1.0f * scale)

    // LHT Stop Bars, Directional Arrows & Traffic Lights at Gate Junction
    val jx = tl.x + mapW * gateJunctionX
    drawLine(Color.White.copy(alpha = 0.68f), Offset(jx - 18f * scale, roadY - roadThick * 0.46f), Offset(jx - 18f * scale, roadY - 1.5f * scale), 1.6f * scale)
    drawLine(Color.White.copy(alpha = 0.68f), Offset(jx + 18f * scale, roadY + 1.5f * scale), Offset(jx + 18f * scale, roadY + roadThick * 0.46f), 1.6f * scale)
    drawLaneArrow(Offset(jx - 26f * scale, roadY - roadThick * 0.25f), TravelDirection.EAST, scale * 0.85f)
    drawLaneArrow(Offset(jx + 26f * scale, roadY + roadThick * 0.25f), TravelDirection.WEST, scale * 0.85f)
    drawIntersectionTrafficLights(Offset(jx, roadY), roadThick * 0.54f, signalPhase, scale * 0.82f)

    listOf(0.12f, 0.28f, 0.40f, 0.62f, 0.75f).forEach { lx ->
        drawStreetLamp(Offset(tl.x + mapW * lx, roadY - sidewalkThick * 0.46f), scale * 0.82f)
    }

    // Bold 4-Lane LHT Interstate Highway
    drawRect(Color(0xFF475569), Offset(hwX - hwW * 0.56f, 0f), Size(hwW * 1.12f, h))
    drawRect(Color(0xFF1E242E), Offset(hwX - hwW * 0.50f, 0f), Size(hwW, h))
    drawRect(Color(0xFF64748B), Offset(hwX - 1.6f * scale, 0f), Size(3.2f * scale, h))
    drawLine(HighwayGold.copy(alpha = 0.85f), Offset(hwX - 2.3f * scale, 0f), Offset(hwX - 2.3f * scale, h), 1.0f * scale)
    drawLine(HighwayGold.copy(alpha = 0.85f), Offset(hwX + 2.3f * scale, 0f), Offset(hwX + 2.3f * scale, h), 1.0f * scale)
    drawLine(Color.White.copy(alpha = 0.45f), Offset(hwX - hwW * 0.25f, 0f), Offset(hwX - hwW * 0.25f, h), 1.0f * scale, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * scale, 10f * scale), 0f))
    drawLine(Color.White.copy(alpha = 0.45f), Offset(hwX + hwW * 0.25f, 0f), Offset(hwX + hwW * 0.25f, h), 1.0f * scale, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * scale, 10f * scale), 0f))

    // Merge ramp into highway
    drawRect(Color(0xFF232A35), Offset(roadEndX - 8f * scale, roadY - roadThick * 0.5f), Size(14f * scale, roadThick))
    for (i in 1..7) {
        drawStreetLamp(Offset(hwX, tl.y + mapH * (i * 0.13f)), scale * 0.82f)
    }
}

private fun DrawScope.drawRealisticHqBuildingRooftop(
    building: HqBuilding,
    tl: Offset,
    mapW: Float,
    mapH: Float,
    isSelected: Boolean,
    glowPulse: Float,
    scale: Float,
) {
    val left = tl.x + mapW * building.normX
    val top = tl.y + mapH * building.normY
    val bw = mapW * building.normW
    val bh = mapH * building.normH
    val pos = Offset(left, top)
    val sz = Size(bw, bh)

    when (building.type) {
        HqBuildingType.DISPATCH_OFFICE -> {
            drawTexturedBuildingRoof(pos, sz, Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, accentTrim = ElectricCyan)
            drawRoundRect(ElectricCyan.copy(alpha = 0.28f), Offset(left + bw * 0.34f, top + bh * 0.24f), Size(bw * 0.32f, bh * 0.48f), CornerRadius(2.5f * scale))
            for (c in 0..1) {
                drawRoundRect(Color(0xFF1E3A5F), Offset(left + bw * (0.08f + c * 0.11f), top + bh * 0.22f), Size(bw * 0.09f, bh * 0.56f), CornerRadius(1.2f * scale))
            }
        }

        HqBuildingType.HEAVY_GARAGE -> {
            drawTexturedBuildingRoof(pos, sz, Color(0xFF3B4352), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = HighwayGold)
            drawLine(Color(0xFF94A3B8).copy(alpha = 0.45f), Offset(left + 3f * scale, top + bh * 0.5f), Offset(left + bw - 3f * scale, top + bh * 0.5f), 1.5f * scale)
            for (i in 0..3) {
                val bx = left + bw * (0.07f + i * 0.23f)
                drawRoundRect(HighwayGold.copy(alpha = 0.26f), Offset(bx, top + bh * 0.62f), Size(bw * 0.16f, bh * 0.22f), CornerRadius(1.5f * scale))
                drawLine(HighwayGold.copy(alpha = 0.6f), Offset(bx, top + bh + 1.5f * scale), Offset(bx + bw * 0.16f, top + bh + 1.5f * scale), 1.8f * scale)
            }
        }

        HqBuildingType.SERVICE_WORKSHOP -> {
            drawTexturedBuildingRoof(pos, sz, Color(0xFF47403C), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = Color(0xFFF79009))
            drawRoundRect(Color(0xFFF79009).copy(alpha = 0.28f), Offset(left + bw * 0.12f, top + bh * 0.22f), Size(bw * 0.44f, bh * 0.18f), CornerRadius(1.5f * scale))
            drawRoundRect(Color(0xFFF79009).copy(alpha = 0.28f), Offset(left + bw * 0.12f, top + bh * 0.60f), Size(bw * 0.44f, bh * 0.18f), CornerRadius(1.5f * scale))
            listOf(0.28f, 0.52f, 0.74f).forEach { vy ->
                drawCircle(Color(0xFF1F242B), 2.8f * scale, Offset(left + bw * 0.76f, top + bh * vy))
                drawCircle(Color(0xFF94A3B8), 1.4f * scale, Offset(left + bw * 0.76f, top + bh * vy))
            }
        }

        HqBuildingType.PARTS_WAREHOUSE -> {
            drawTexturedBuildingRoof(pos, sz, Color(0xFF383C54), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = Color(0xFF6E5BF7))
            drawRoundRect(Color(0xFF818CF8).copy(alpha = 0.30f), Offset(left + bw * 0.18f, top + bh * 0.28f), Size(bw * 0.38f, bh * 0.44f), CornerRadius(2.0f * scale))
        }

        HqBuildingType.FUEL_WASH_BAY -> {
            drawTexturedBuildingRoof(pos, sz, Color(0xFF1F4037), RoofStyle.CONCRETE_TERRACE, scale, accentTrim = Color(0xFF17B26A), addHvac = false)
            drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(left + bw * 0.20f, top + bh * 0.30f), Size(bw * 0.22f, bh * 0.40f), CornerRadius(1.5f * scale))
            drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(left + bw * 0.56f, top + bh * 0.30f), Size(bw * 0.22f, bh * 0.40f), CornerRadius(1.5f * scale))
        }

        HqBuildingType.FREIGHT_DOCK -> {
            drawTexturedBuildingRoof(pos, sz, Color(0xFF334155), RoofStyle.CONCRETE_TERRACE, scale, accentTrim = Color(0xFF38BDF8))
            drawRoundRect(Color(0xFF38BDF8).copy(alpha = 0.25f), Offset(left + bw * 0.15f, top + bh * 0.25f), Size(bw * 0.70f, bh * 0.50f), CornerRadius(2.0f * scale))
        }
    }

    if (isSelected) {
        drawRoundRect(
            color = building.accentColor.copy(alpha = 0.55f + 0.45f * glowPulse),
            topLeft = Offset(left - 2.5f * scale, top - 2.5f * scale),
            size = Size(bw + 5f * scale, bh + 5f * scale),
            cornerRadius = CornerRadius(6f * scale),
            style = Stroke(width = 2.2f * scale),
        )
    }
}

@Composable
private fun HqBuildingTagPill(
    building: HqBuilding,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("hq_building_${building.type.name.lowercase()}"),
        shape = RoundedCornerShape(50),
        color = if (isSelected) Color(0xF0182230) else Color(0xDE11161E),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) building.accentColor else Color(0xFF333D4B),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(building.accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = hqBuildingIcon(building.type),
                    contentDescription = building.name,
                    tint = building.accentColor,
                    modifier = Modifier.size(11.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = building.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.2.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

private fun hqBuildingIcon(type: HqBuildingType): ImageVector = when (type) {
    HqBuildingType.DISPATCH_OFFICE -> Icons.Rounded.Business
    HqBuildingType.HEAVY_GARAGE -> Icons.Rounded.Garage
    HqBuildingType.SERVICE_WORKSHOP -> Icons.Rounded.Build
    HqBuildingType.PARTS_WAREHOUSE -> Icons.Rounded.Inventory2
    HqBuildingType.FUEL_WASH_BAY -> Icons.Rounded.LocalGasStation
    HqBuildingType.FREIGHT_DOCK -> Icons.Rounded.Business
}

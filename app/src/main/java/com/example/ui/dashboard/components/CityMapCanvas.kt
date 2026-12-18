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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.RvHookup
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.CityBuilding
import com.example.ui.dashboard.CityBuildingType
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.TextPrimary
import kotlin.math.roundToInt

private data class CityTrafficAgent(
    val direction: TravelDirection,
    val roadCenterNorm: Float, // Exact road centerline (X for N/S roads, Y for E/W roads)
    val isHighway: Boolean,
    val laneIndex: Int, // For 4-lane highway: 0 = slow/outer, 1 = fast/inner. For 2-lane avenue: 0
    var progress: Float,
    val speedPerSec: Float,
    val kind: VehicleKind,
    val bodyColor: Color,
    val trailerColor: Color = Color(0xFFE2E8F0),
    var isBraking: Boolean = false,
)

@Composable
fun CityMapCanvas(
    buildings: List<CityBuilding>,
    selectedBuilding: CityBuilding?,
    cameraResetTick: Int,
    onBuildingClick: (CityBuilding) -> Unit,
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

    val infiniteTransition = rememberInfiniteTransition(label = "city_pulse")
    val hqPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hq_pulse",
    )
    val waterPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "water_phase",
    )

    // Exact city road grid centerlines
    val hAvenues = remember { listOf(0.21f, 0.365f, 0.545f, 0.725f) }
    val vAvenues = remember { listOf(0.235f, 0.755f) }
    val highwayCenterX = 0.49f

    var signalPhase by remember { mutableStateOf(SignalPhase.NS_GREEN) }
    var frameTick by remember { mutableIntStateOf(0) }

    // Every agent binds directly to its road's exact centerline; pixel lane offset is computed from road width!
    val agents = remember {
        mutableStateListOf(
            // 4-Lane Left-Hand-Drive Interstate Highway (Northbound = Left/West lanes, Southbound = Right/East lanes)
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.14f, speedPerSec = 0.024f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold, trailerColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.62f, speedPerSec = 0.024f, kind = VehicleKind.BUS, bodyColor = Color(0xFF0284C7)),
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.35f, speedPerSec = 0.031f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.84f, speedPerSec = 0.030f, kind = VehicleKind.SUV, bodyColor = Color(0xFF38BDF8)),

            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.24f, speedPerSec = 0.023f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFFDC2626), trailerColor = Color(0xFFCBD5E1)),
            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.76f, speedPerSec = 0.023f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF0EA5E9), trailerColor = Color(0xFFF1F5F9)),
            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.09f, speedPerSec = 0.030f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFACC15)),
            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.52f, speedPerSec = 0.031f, kind = VehicleKind.SUV, bodyColor = Color(0xFF34D399)),

            // Vertical City Avenues (bound strictly within 0.19..0.80 so cars stay on city asphalt!)
            CityTrafficAgent(TravelDirection.NORTH, 0.235f, isHighway = false, laneIndex = 0, progress = 0.30f, speedPerSec = 0.017f, kind = VehicleKind.SUV, bodyColor = Color(0xFF93C5FD)),
            CityTrafficAgent(TravelDirection.SOUTH, 0.235f, isHighway = false, laneIndex = 0, progress = 0.62f, speedPerSec = 0.016f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold),
            CityTrafficAgent(TravelDirection.NORTH, 0.755f, isHighway = false, laneIndex = 0, progress = 0.45f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFCA5A5)),
            CityTrafficAgent(TravelDirection.SOUTH, 0.755f, isHighway = false, laneIndex = 0, progress = 0.27f, speedPerSec = 0.017f, kind = VehicleKind.BUS, bodyColor = Color(0xFF10B981)),

            // Horizontal City Avenues (bound strictly within 0.10..0.93 city peninsula!)
            CityTrafficAgent(TravelDirection.EAST, 0.21f, isHighway = false, laneIndex = 0, progress = 0.18f, speedPerSec = 0.017f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.WEST, 0.21f, isHighway = false, laneIndex = 0, progress = 0.68f, speedPerSec = 0.017f, kind = VehicleKind.SUV, bodyColor = Color(0xFF60A5FA)),

            CityTrafficAgent(TravelDirection.EAST, 0.365f, isHighway = false, laneIndex = 0, progress = 0.34f, speedPerSec = 0.015f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF00C8FF), trailerColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.WEST, 0.365f, isHighway = false, laneIndex = 0, progress = 0.82f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFBBF24)),

            CityTrafficAgent(TravelDirection.EAST, 0.545f, isHighway = false, laneIndex = 0, progress = 0.16f, speedPerSec = 0.018f, kind = VehicleKind.SUV, bodyColor = Color(0xFFF87171)),
            CityTrafficAgent(TravelDirection.WEST, 0.545f, isHighway = false, laneIndex = 0, progress = 0.60f, speedPerSec = 0.016f, kind = VehicleKind.BUS, bodyColor = Color(0xFF38BDF8)),

            CityTrafficAgent(TravelDirection.EAST, 0.725f, isHighway = false, laneIndex = 0, progress = 0.41f, speedPerSec = 0.016f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFFF97316)),
            CityTrafficAgent(TravelDirection.WEST, 0.725f, isHighway = false, laneIndex = 0, progress = 0.86f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
        )
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var signalElapsed = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                signalElapsed = (signalElapsed + dt) % 14f
                signalPhase = when {
                    signalElapsed < 5.5f -> SignalPhase.NS_GREEN
                    signalElapsed < 7.0f -> SignalPhase.NS_AMBER
                    signalElapsed < 12.5f -> SignalPhase.EW_GREEN
                    else -> SignalPhase.EW_AMBER
                }

                for (i in agents.indices) {
                    val agent = agents[i]
                    var shouldStop = false

                    if (!agent.isHighway) {
                        val isNs = agent.direction == TravelDirection.NORTH || agent.direction == TravelDirection.SOUTH
                        val redForMe = if (isNs) {
                            signalPhase == SignalPhase.EW_GREEN || signalPhase == SignalPhase.EW_AMBER || signalPhase == SignalPhase.NS_AMBER
                        } else {
                            signalPhase == SignalPhase.NS_GREEN || signalPhase == SignalPhase.NS_AMBER || signalPhase == SignalPhase.EW_AMBER
                        }
                        if (redForMe) {
                            val junctions = if (isNs) hAvenues else vAvenues
                            shouldStop = junctions.any { j ->
                                when (agent.direction) {
                                    TravelDirection.SOUTH -> agent.progress in (j - 0.044f)..(j - 0.024f)
                                    TravelDirection.NORTH -> agent.progress in (j + 0.024f)..(j + 0.044f)
                                    TravelDirection.EAST -> agent.progress in (j - 0.048f)..(j - 0.028f)
                                    TravelDirection.WEST -> agent.progress in (j + 0.028f)..(j + 0.048f)
                                }
                            }
                        }
                    }

                    agent.isBraking = shouldStop
                    if (!shouldStop) {
                        val delta = agent.speedPerSec * dt
                        var next = when (agent.direction) {
                            TravelDirection.SOUTH, TravelDirection.EAST -> agent.progress + delta
                            TravelDirection.NORTH, TravelDirection.WEST -> agent.progress - delta
                        }
                        val (minBound, maxBound) = when {
                            agent.isHighway -> 0.0f to 1.0f
                            agent.direction == TravelDirection.EAST || agent.direction == TravelDirection.WEST -> 0.11f to 0.93f
                            else -> 0.19f to 0.80f
                        }
                        if (next > maxBound) next = minBound
                        if (next < minBound) next = maxBound
                        agent.progress = next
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
            .testTag("city_map_canvas")
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.85f, 2.3f)
                    val maxPanX = size.width * 0.45f * newScale
                    val maxPanY = size.height * 0.38f * newScale
                    val scaledPan = if (scale != 0f) {
                        val factor = newScale / scale
                        (panOffset - centroid) * factor + centroid + pan
                    } else {
                        panOffset + pan
                    }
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

        val worldW = widthPx * 1.08f
        val worldH = heightPx * 1.04f
        val baseOriginX = (widthPx - worldW) / 2f
        val baseOriginY = (heightPx - worldH) / 2f
        val dpBase = (widthPx / 412f).coerceAtLeast(1f)

        fun toScreen(nx: Float, ny: Float): Offset {
            val wx = baseOriginX + nx * worldW
            val wy = baseOriginY + ny * worldH
            return Offset(
                x = wx * scale + panOffset.x,
                y = wy * scale + panOffset.y,
            )
        }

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

            // 1. Realistic Animated Coastal Ocean Water
            drawRealisticWaterBackground(w, h, waterPhase, uiScale)

            // 2. City Mainland Island Base + Coastal Seawalls + Shoreline Foam
            val cityLeft = tl.x + mapW * 0.08f
            val cityTop = tl.y + mapH * 0.17f
            val cityRight = tl.x + mapW * 0.96f
            val cityBottom = tl.y + mapH * 0.82f
            val cityRectW = cityRight - cityLeft
            val cityRectH = cityBottom - cityTop

            // Shoreline shallow water halo + white sea-foam trim around peninsula
            drawRoundRect(
                color = Color(0xFF1F536E).copy(alpha = 0.45f),
                topLeft = Offset(cityLeft - 8f * uiScale, cityTop - 8f * uiScale),
                size = Size(cityRectW + 16f * uiScale, cityRectH + 16f * uiScale),
                cornerRadius = CornerRadius(14f * uiScale),
            )
            drawRoundRect(
                color = Color(0xFF7DD3FC).copy(alpha = 0.22f),
                topLeft = Offset(cityLeft - 2.5f * uiScale, cityTop - 2.5f * uiScale),
                size = Size(cityRectW + 5f * uiScale, cityRectH + 5f * uiScale),
                cornerRadius = CornerRadius(12f * uiScale),
                style = Stroke(1.8f * uiScale),
            )

            // Moored cargo ship & tug wake in left harbor channel
            drawMooredCargoShip(tl, mapW, mapH, uiScale)

            // 2.5 Harbor Infrastructure (Container Docks & Industrial Quay)
            drawHarborInfrastructure(toScreen(0.01f, 0.35f), toScreen(0.18f, 0.65f), uiScale)

            // Urban Peninsula Asphalt/Concrete Slab + Concrete Seawall Rim
            drawRoundRect(
                color = Color(0xFF181E27),
                topLeft = Offset(cityLeft, cityTop),
                size = Size(cityRectW, cityRectH),
                cornerRadius = CornerRadius(10f * uiScale),
            )
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(cityLeft, cityTop),
                size = Size(cityRectW, cityRectH),
                cornerRadius = CornerRadius(10f * uiScale),
                style = Stroke(2.0f * uiScale),
            )

            // 3. Detailed Real-Life Rooftop City Buildings + Parking Lots + Random Filler Urban Blocks
            drawRealisticCityRooftopsAndFillers(tl, mapW, mapH, uiScale, hqPulse)

            // 4. Bolder City Road Grid (22dp wide avenues + sidewalks + street lamps)
            val roadColor = Color(0xFF242B36)
            val sidewalkColor = Color(0xFF3E4754)
            val roadThick = 22f * uiScale
            val sidewalkThick = roadThick + 6f * uiScale

            hAvenues.forEach { ny ->
                val y = tl.y + mapH * ny
                drawRect(sidewalkColor, Offset(cityLeft, y - sidewalkThick * 0.5f), Size(cityRectW, sidewalkThick))
                drawRect(roadColor, Offset(cityLeft, y - roadThick * 0.5f), Size(cityRectW, roadThick))
                // Double yellow/gold center line
                drawLine(HighwayGold.copy(alpha = 0.62f), Offset(cityLeft + 4f * uiScale, y - 0.8f * uiScale), Offset(cityRight - 4f * uiScale, y - 0.8f * uiScale), 1.0f * uiScale)
                drawLine(HighwayGold.copy(alpha = 0.62f), Offset(cityLeft + 4f * uiScale, y + 0.8f * uiScale), Offset(cityRight - 4f * uiScale, y + 0.8f * uiScale), 1.0f * uiScale)
                listOf(0.15f, 0.32f, 0.405f, 0.585f, 0.68f, 0.86f).forEach { lx ->
                    drawStreetLamp(Offset(tl.x + mapW * lx, y - sidewalkThick * 0.46f), uiScale * 0.82f)
                }
            }

            vAvenues.forEach { nx ->
                val x = tl.x + mapW * nx
                drawRect(sidewalkColor, Offset(x - sidewalkThick * 0.5f, cityTop), Size(sidewalkThick, cityRectH))
                drawRect(roadColor, Offset(x - roadThick * 0.5f, cityTop), Size(roadThick, cityRectH))
                drawLine(HighwayGold.copy(alpha = 0.62f), Offset(x - 0.8f * uiScale, cityTop + 4f * uiScale), Offset(x - 0.8f * uiScale, cityBottom - 4f * uiScale), 1.0f * uiScale)
                drawLine(HighwayGold.copy(alpha = 0.62f), Offset(x + 0.8f * uiScale, cityTop + 4f * uiScale), Offset(x + 0.8f * uiScale, cityBottom - 4f * uiScale), 1.0f * uiScale)
                listOf(0.28f, 0.45f, 0.63f).forEach { ly ->
                    drawStreetLamp(Offset(x + sidewalkThick * 0.46f, tl.y + mapH * ly), uiScale * 0.82f)
                }
            }

            // 5. Bolder 4-Lane Left-Hand-Drive Interstate Highway (46dp wide, disappears smoothly at top & bottom)
            val hwX = tl.x + mapW * highwayCenterX
            val hwW = 46f * uiScale
            drawRect(Color(0xFF060A0F).copy(alpha = 0.70f), Offset(hwX - hwW * 0.62f, 0f), Size(hwW * 1.24f, h))
            drawRect(Color(0xFF475569), Offset(hwX - hwW * 0.56f, 0f), Size(hwW * 1.12f, h))
            drawRect(Color(0xFF1F2630), Offset(hwX - hwW * 0.50f, 0f), Size(hwW, h))

            // Concrete Jersey median barrier + yellow inner edge lines
            drawRect(Color(0xFF64748B), Offset(hwX - 1.6f * uiScale, 0f), Size(3.2f * uiScale, h))
            drawLine(HighwayGold.copy(alpha = 0.85f), Offset(hwX - 2.3f * uiScale, 0f), Offset(hwX - 2.3f * uiScale, h), 1.0f * uiScale)
            drawLine(HighwayGold.copy(alpha = 0.85f), Offset(hwX + 2.3f * uiScale, 0f), Offset(hwX + 2.3f * uiScale, h), 1.0f * uiScale)
            // Dashed lane lines separating fast & slow lanes in each direction
            drawLine(
                Color.White.copy(alpha = 0.45f),
                Offset(hwX - hwW * 0.25f, 0f),
                Offset(hwX - hwW * 0.25f, h),
                1.0f * uiScale,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * uiScale, 10f * uiScale), 0f),
            )
            drawLine(
                Color.White.copy(alpha = 0.45f),
                Offset(hwX + hwW * 0.25f, 0f),
                Offset(hwX + hwW * 0.25f, h),
                1.0f * uiScale,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * uiScale, 10f * uiScale), 0f),
            )
            for (i in 1..8) {
                drawStreetLamp(Offset(hwX, tl.y + mapH * (i * 0.11f)), uiScale * 0.84f)
            }
            listOf(0.14f, 0.84f).forEach { gy ->
                val y = tl.y + mapH * gy
                drawRect(Color(0xFF065F46), Offset(hwX - hwW * 0.48f, y - 2.5f * uiScale), Size(hwW * 0.44f, 5.0f * uiScale))
                drawRect(Color(0xFF065F46), Offset(hwX + hwW * 0.04f, y - 2.5f * uiScale), Size(hwW * 0.44f, 5.0f * uiScale))
                drawLine(Color(0xFF94A3B8), Offset(hwX - hwW * 0.56f, y), Offset(hwX + hwW * 0.56f, y), 1.4f * uiScale)
            }

            // 6. LHT Intersections: Crosswalks, Left-side Stop Bars, Directional Lane Arrows & Live Traffic Lights
            hAvenues.forEach { hy ->
                val iy = tl.y + mapH * hy
                vAvenues.forEach { vx ->
                    val ix = tl.x + mapW * vx
                    drawLhtIntersectionDeco(Offset(ix, iy), roadThick * 0.50f, uiScale * 0.85f)
                    drawIntersectionTrafficLights(Offset(ix, iy), roadThick * 0.54f, signalPhase, uiScale * 0.82f)
                }
            }

            // 7. Realistic Vehicles Locked Strictly to Pixel-Exact Left-Hand-Drive Lanes!
            agents.forEach { agent ->
                val aveLaneOffset = roadThick * 0.25f
                val pos = if (agent.isHighway) {
                    val laneOffset = when {
                        agent.direction == TravelDirection.NORTH && agent.laneIndex == 0 -> -hwW * 0.36f
                        agent.direction == TravelDirection.NORTH -> -hwW * 0.16f
                        agent.direction == TravelDirection.SOUTH && agent.laneIndex == 0 -> hwW * 0.36f
                        else -> hwW * 0.16f
                    }
                    val centerPt = toScreen(agent.roadCenterNorm, agent.progress)
                    Offset(centerPt.x + laneOffset, centerPt.y)
                } else {
                    when (agent.direction) {
                        // LHT: NORTH = left (-X), SOUTH = right (+X), EAST = top (-Y), WEST = bottom (+Y)
                        TravelDirection.NORTH -> {
                            val pt = toScreen(agent.roadCenterNorm, agent.progress)
                            Offset(pt.x - aveLaneOffset, pt.y)
                        }
                        TravelDirection.SOUTH -> {
                            val pt = toScreen(agent.roadCenterNorm, agent.progress)
                            Offset(pt.x + aveLaneOffset, pt.y)
                        }
                        TravelDirection.EAST -> {
                            val pt = toScreen(agent.progress, agent.roadCenterNorm)
                            Offset(pt.x, pt.y - aveLaneOffset)
                        }
                        TravelDirection.WEST -> {
                            val pt = toScreen(agent.progress, agent.roadCenterNorm)
                            Offset(pt.x, pt.y + aveLaneOffset)
                        }
                    }
                }

                val edgeAlpha = if (agent.isHighway) {
                    when {
                        agent.progress < 0.14f -> (agent.progress / 0.14f).coerceIn(0f, 1f)
                        agent.progress > 0.86f -> ((1f - agent.progress) / 0.14f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                } else {
                    1f
                }

                drawRealisticVehicle(
                    center = pos,
                    direction = agent.direction,
                    kind = agent.kind,
                    bodyColor = agent.bodyColor,
                    trailerColor = agent.trailerColor,
                    scale = uiScale * 0.78f,
                    alpha = edgeAlpha,
                    isBraking = agent.isBraking,
                )
            }

            // 8. Top & Bottom Horizon Fog Fade so Highway Disappears Smoothly
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF081622), Color(0xFF081622).copy(alpha = 0.72f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.18f,
                ),
                topLeft = Offset.Zero,
                size = Size(w, h * 0.18f),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, NightBase.copy(alpha = 0.80f), NightBase),
                    startY = h * 0.83f,
                    endY = h,
                ),
                topLeft = Offset(0f, h * 0.83f),
                size = Size(w, h * 0.17f),
            )
        }

        // Interactive City Building Drop-Pins
        buildings.forEach { building ->
            val pinPos = toScreen(building.mapX, building.mapY)
            val isSelected = selectedBuilding?.type == building.type
            val isHq = building.type == CityBuildingType.COMPANY_HQ

            Box(
                modifier = Modifier.offset {
                    IntOffset(
                        x = (pinPos.x - with(density) { 64.dp.toPx() }).roundToInt(),
                        y = (pinPos.y - with(density) { 54.dp.toPx() }).roundToInt(),
                    )
                },
            ) {
                CityBuildingPin(
                    building = building,
                    isSelected = isSelected,
                    isHqHighlighted = isHq,
                    hqPulseAlpha = hqPulse,
                    onClick = { onBuildingClick(building) },
                )
            }
        }
    }
}

private fun DrawScope.drawLhtIntersectionDeco(
    center: Offset,
    roadHalfW: Float,
    scale: Float,
) {
    drawRect(
        color = Color(0xFF242B36),
        topLeft = Offset(center.x - roadHalfW, center.y - roadHalfW),
        size = Size(roadHalfW * 2f, roadHalfW * 2f),
    )

    val stripeColor = Color.White.copy(alpha = 0.30f)
    val stopColor = Color.White.copy(alpha = 0.68f)
    val cwDist = roadHalfW + 2.5f * scale
    val stopDist = roadHalfW + 7.5f * scale

    for (i in -2..2) {
        val off = i * 4.0f * scale
        drawRect(stripeColor, Offset(center.x + off - 1.1f * scale, center.y - cwDist - 4f * scale), Size(2.2f * scale, 4f * scale))
        drawRect(stripeColor, Offset(center.x + off - 1.1f * scale, center.y + cwDist), Size(2.2f * scale, 4f * scale))
        drawRect(stripeColor, Offset(center.x - cwDist - 4f * scale, center.y + off - 1.1f * scale), Size(4f * scale, 2.2f * scale))
        drawRect(stripeColor, Offset(center.x + cwDist, center.y + off - 1.1f * scale), Size(4f * scale, 2.2f * scale))
    }

    // LHT White Stop Lines across the LEFT approach half of each arm
    drawLine(stopColor, Offset(center.x - roadHalfW + 1.5f * scale, center.y + stopDist), Offset(center.x - 1.2f * scale, center.y + stopDist), 1.8f * scale)
    drawLine(stopColor, Offset(center.x + 1.2f * scale, center.y - stopDist), Offset(center.x + roadHalfW - 1.5f * scale, center.y - stopDist), 1.8f * scale)
    drawLine(stopColor, Offset(center.x - stopDist, center.y - roadHalfW + 1.5f * scale), Offset(center.x - stopDist, center.y - 1.2f * scale), 1.8f * scale)
    drawLine(stopColor, Offset(center.x + stopDist, center.y + 1.2f * scale), Offset(center.x + stopDist, center.y + roadHalfW - 1.5f * scale), 1.8f * scale)

    // LHT Lane Arrows
    drawLaneArrow(Offset(center.x - roadHalfW * 0.5f, center.y + stopDist + 8.5f * scale), TravelDirection.NORTH, scale * 0.9f)
    drawLaneArrow(Offset(center.x + roadHalfW * 0.5f, center.y - stopDist - 8.5f * scale), TravelDirection.SOUTH, scale * 0.9f)
    drawLaneArrow(Offset(center.x - stopDist - 8.5f * scale, center.y - roadHalfW * 0.5f), TravelDirection.EAST, scale * 0.9f)
    drawLaneArrow(Offset(center.x + stopDist + 8.5f * scale, center.y + roadHalfW * 0.5f), TravelDirection.WEST, scale * 0.9f)
}

private fun DrawScope.drawMooredCargoShip(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
) {
    val sx = tl.x + mapW * 0.025f
    val sy = tl.y + mapH * 0.34f
    val sw = mapW * 0.048f
    val sh = mapH * 0.22f
    // Subtle wake around hull
    drawRoundRect(
        color = Color(0xFF7DD3FC).copy(alpha = 0.16f),
        topLeft = Offset(sx - 2.5f * scale, sy - 2.5f * scale),
        size = Size(sw + 5f * scale, sh + 5f * scale),
        cornerRadius = CornerRadius(10f * scale),
    )
    drawRoundRect(Color(0xFF334155), Offset(sx, sy), Size(sw, sh), CornerRadius(9f * scale))
    drawRoundRect(Color(0xFFE2E8F0), Offset(sx + sw * 0.15f, sy + sh * 0.78f), Size(sw * 0.70f, sh * 0.14f), CornerRadius(2.5f * scale))
    listOf(0.14f, 0.32f, 0.50f).forEachIndexed { idx, cy ->
        val c = if (idx % 2 == 0) Color(0xFF06AED4) else Color(0xFFEF6820)
        drawRoundRect(c, Offset(sx + sw * 0.18f, sy + sh * cy), Size(sw * 0.64f, sh * 0.12f), CornerRadius(1.5f * scale))
    }
}

private fun DrawScope.drawHarborInfrastructure(topLeft: Offset, bottomRight: Offset, scale: Float) {
    val harborHeight = bottomRight.y - topLeft.y

    // Quay Wall (Concrete/Steel)
    drawRect(
        color = Color(0xFF2D3748),
        topLeft = Offset(bottomRight.x - (25f * scale), topLeft.y),
        size = Size(25f * scale, harborHeight)
    )

    // Gantry Crane Rails
    for (i in 0 until 10) {
        val y = topLeft.y + (i * (harborHeight / 10f))
        drawLine(
            color = Color(0xFF4A5568),
            start = Offset(bottomRight.x - (60f * scale), y),
            end = Offset(bottomRight.x - (25f * scale), y),
            strokeWidth = 2f * scale
        )
    }

    // Static Container Stacks
    val containerColors = listOf(Color(0xFFE53E3E), Color(0xFF3182CE), Color(0xFF38A169), Color(0xFFD69E2E))
    for (row in 0 until 4) {
        for (col in 0 until 3) {
            drawRoundRect(
                color = containerColors[(row + col) % containerColors.size],
                topLeft = Offset(topLeft.x + (col * 35f * scale), topLeft.y + (row * 60f * scale) + 40f * scale),
                size = Size(30f * scale, 50f * scale),
                cornerRadius = CornerRadius(2f * scale, 2f * scale)
            )
        }
    }
}

private fun DrawScope.drawRealisticCityRooftopsAndFillers(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
    hqPulse: Float,
) {
    fun rectPos(nx: Float, ny: Float): Offset = Offset(tl.x + mapW * nx, tl.y + mapH * ny)
    fun rectSize(nw: Float, nh: Float): Size = Size(mapW * nw, mapH * nh)

    // --- NAMED CITY BLOCKS (occupying their parcels cleanly inside sidewalks!) ---

    // 1. HARBOR FREIGHT (West Quay: x 0.088..0.198, y 0.386..0.522)
    drawTexturedBuildingRoof(rectPos(0.128f, 0.390f), rectSize(0.070f, 0.102f), Color(0xFF334155), RoofStyle.CORRUGATED_STEEL, scale)
    drawStripedParkingLot(rectPos(0.128f, 0.498f), rectSize(0.070f, 0.022f), stallsCount = 4, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2))
    drawRoundRect(Color(0xFF06AED4), rectPos(0.092f, 0.396f), rectSize(0.028f, 0.024f), CornerRadius(2f * scale))
    drawRoundRect(Color(0xFFE4B444), rectPos(0.092f, 0.430f), rectSize(0.028f, 0.024f), CornerRadius(2f * scale))
    drawRoundRect(Color(0xFFEF6820), rectPos(0.092f, 0.464f), rectSize(0.028f, 0.024f), CornerRadius(2f * scale))
    drawLine(HighwayGold, rectPos(0.068f, 0.41f), rectPos(0.122f, 0.41f), 2.0f * scale)
    drawLine(HighwayGold, rectPos(0.068f, 0.48f), rectPos(0.122f, 0.48f), 2.0f * scale)

    // 2. CITY HALL (Civic Square: x 0.272..0.425, y 0.232..0.342)
    drawRoundRect(Color(0xFF1F3027), rectPos(0.272f, 0.232f), rectSize(0.153f, 0.110f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.282f, 0.240f), rectSize(0.100f, 0.088f), Color(0xFF4B5563), RoofStyle.CONCRETE_TERRACE, scale, addHvac = true)
    drawCircle(Color(0xFF2D6A66), 7.5f * scale, rectPos(0.332f, 0.284f))
    drawCircle(Color(0xFF4EA89E), 4.2f * scale, rectPos(0.332f, 0.284f))
    drawStripedParkingLot(rectPos(0.388f, 0.240f), rectSize(0.032f, 0.088f), stallsCount = 4, verticalStalls = false, scale = scale, parkedCarIndices = listOf(0, 1, 3))
    listOf(0.278f to 0.244f, 0.278f to 0.326f).forEach { (tx, ty) ->
        drawCircle(Color(0xFF2E614B), 4.0f * scale, rectPos(tx, ty))
    }

    // 3. GOV. TRANSPORT DEPT (x 0.554..0.718, y 0.232..0.342)
    drawRoundRect(Color(0xFF202733), rectPos(0.554f, 0.232f), rectSize(0.164f, 0.110f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.560f, 0.240f), rectSize(0.110f, 0.092f), Color(0xFF374151), RoofStyle.TAR_MEMBRANE, scale, accentTrim = Color(0xFF635BFF))
    drawCircle(Color(0xFF635BFF).copy(alpha = 0.7f), 5.5f * scale, rectPos(0.614f, 0.286f), style = Stroke(1.3f * scale))
    drawStripedParkingLot(rectPos(0.676f, 0.240f), rectSize(0.036f, 0.092f), stallsCount = 5, verticalStalls = false, scale = scale, parkedCarIndices = listOf(0, 2, 4))

    // 4. COMPANY HQ COMPOUND (Mid-West: x 0.272..0.425, y 0.388..0.522)
    val hqL = rectPos(0.272f, 0.388f)
    val hqS = rectSize(0.153f, 0.134f)
    drawRoundRect(Color(0xFF1D232C), hqL, hqS, CornerRadius(5f * scale))
    drawRoundRect(
        color = HighwayGold.copy(alpha = 0.48f + hqPulse * 0.35f),
        topLeft = hqL,
        size = hqS,
        cornerRadius = CornerRadius(5f * scale),
        style = Stroke(1.8f * scale),
    )
    drawTexturedBuildingRoof(rectPos(0.280f, 0.396f), rectSize(0.064f, 0.036f), Color(0xFF475569), RoofStyle.CORRUGATED_STEEL, scale, addHvac = false)
    drawTexturedBuildingRoof(rectPos(0.352f, 0.396f), rectSize(0.066f, 0.036f), Color(0xFF524943), RoofStyle.CORRUGATED_STEEL, scale, addHvac = false)
    drawTexturedBuildingRoof(rectPos(0.280f, 0.478f), rectSize(0.058f, 0.036f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, accentTrim = ElectricCyan, addHvac = false)
    drawTexturedBuildingRoof(rectPos(0.356f, 0.478f), rectSize(0.060f, 0.032f), Color(0xFF1E463B), RoofStyle.CONCRETE_TERRACE, scale, accentTrim = Color(0xFF17B26A), addHvac = false)
    drawParkedSemiRig(rectPos(0.348f, 0.454f), TravelDirection.EAST, HighwayGold, Color(0xFFE2E8F0), scale * 0.48f)

    // 5. METRO BANK (x 0.554..0.718, y 0.388..0.522)
    drawRoundRect(Color(0xFF1E2530), rectPos(0.554f, 0.388f), rectSize(0.164f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.562f, 0.396f), rectSize(0.108f, 0.114f), Color(0xFF1E293B), RoofStyle.GLASS_ATRIUM, scale, accentTrim = Color(0xFF17B26A))
    drawStripedParkingLot(rectPos(0.676f, 0.396f), rectSize(0.036f, 0.114f), stallsCount = 5, verticalStalls = false, scale = scale, parkedCarIndices = listOf(1, 2, 3))

    // 6. SPARE PARTS DEALER (x 0.272..0.425, y 0.568..0.702)
    drawRoundRect(Color(0xFF202732), rectPos(0.272f, 0.568f), rectSize(0.153f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.280f, 0.576f), rectSize(0.102f, 0.092f), Color(0xFF3E4756), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = Color(0xFFF79009))
    drawStripedParkingLot(rectPos(0.280f, 0.674f), rectSize(0.102f, 0.022f), stallsCount = 5, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2, 4))
    drawRoundRect(Color(0xFFF79009).copy(alpha = 0.78f), rectPos(0.392f, 0.585f), rectSize(0.025f, 0.024f), CornerRadius(1.5f * scale))
    drawRoundRect(Color(0xFFD97706).copy(alpha = 0.78f), rectPos(0.392f, 0.625f), rectSize(0.025f, 0.024f), CornerRadius(1.5f * scale))

    // 7. RIG DEALERSHIP (x 0.554..0.718, y 0.568..0.702)
    drawRoundRect(Color(0xFF1F2833), rectPos(0.554f, 0.568f), rectSize(0.164f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.562f, 0.576f), rectSize(0.100f, 0.068f), Color(0xFF2A3B4F), RoofStyle.GLASS_ATRIUM, scale, accentTrim = ElectricCyan, elevation = 1.25f)
    drawStripedParkingLot(rectPos(0.670f, 0.576f), rectSize(0.042f, 0.068f), stallsCount = 4, verticalStalls = false, scale = scale, parkedCarIndices = listOf(0, 2))
    listOf(0.578f, 0.614f, 0.650f, 0.686f).forEachIndexed { i, tx ->
        val cabCol = listOf(ElectricCyan, Color(0xFFE2E8F0), HighwayGold, Color(0xFFEF4444))[i]
        drawParkedTractorCabOnly(rectPos(tx, 0.676f), TravelDirection.SOUTH, cabCol, scale * 0.66f)
    }

    // 8. DIESEL TERMINAL (x 0.792..0.948, y 0.388..0.522)
    drawRoundRect(Color(0xFF212833), rectPos(0.792f, 0.388f), rectSize(0.156f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.800f, 0.398f), rectSize(0.102f, 0.058f), Color(0xFF475569), RoofStyle.CONCRETE_TERRACE, scale, accentTrim = Color(0xFFEF6820), addHvac = false, elevation = 1.15f)
    drawTexturedBuildingRoof(rectPos(0.802f, 0.472f), rectSize(0.084f, 0.040f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, hasSolarPanels = true)
    drawParkedSemiRig(rectPos(0.920f, 0.46f), TravelDirection.NORTH, Color(0xFFEF6820), Color(0xFFE2E8F0), scale * 0.48f)

    // --- RANDOM REALISTIC URBAN FILLER BUILDINGS (densifying the city blocks!) ---

    // North Edge Strip (y 0.175..0.192)
    drawTexturedBuildingRoof(rectPos(0.095f, 0.176f), rectSize(0.102f, 0.015f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, addHvac = false, elevation = 0.85f)
    drawTexturedBuildingRoof(rectPos(0.272f, 0.176f), rectSize(0.090f, 0.015f), Color(0xFF475569), RoofStyle.PITCHED_SLATE, scale, addHvac = false, elevation = 0.85f)
    drawTexturedBuildingRoof(rectPos(0.556f, 0.176f), rectSize(0.116f, 0.015f), Color(0xFF3B4352), RoofStyle.TAR_MEMBRANE, scale, addHvac = false, elevation = 0.9f)
    drawTexturedBuildingRoof(rectPos(0.794f, 0.176f), rectSize(0.120f, 0.015f), Color(0xFF3E4756), RoofStyle.CORRUGATED_STEEL, scale, addHvac = false, elevation = 0.9f)

    // Far-West Blocks (x 0.095..0.198)
    drawTexturedBuildingRoof(rectPos(0.095f, 0.232f), rectSize(0.103f, 0.052f), Color(0xFF384152), RoofStyle.CORRUGATED_STEEL, scale, elevation = 1.1f)
    drawTexturedBuildingRoof(rectPos(0.095f, 0.294f), rectSize(0.103f, 0.046f), Color(0xFF4B5563), RoofStyle.TAR_MEMBRANE, scale, hasSolarPanels = true)
    drawTexturedBuildingRoof(rectPos(0.095f, 0.570f), rectSize(0.103f, 0.062f), Color(0xFF3E4756), RoofStyle.CORRUGATED_STEEL, scale, elevation = 1.2f)
    drawTexturedBuildingRoof(rectPos(0.095f, 0.642f), rectSize(0.103f, 0.056f), Color(0xFF475569), RoofStyle.PITCHED_SLATE, scale, elevation = 0.95f)
    drawTexturedBuildingRoof(rectPos(0.095f, 0.748f), rectSize(0.103f, 0.058f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, hasSolarPanels = true)

    // Far-East Blocks (x 0.792..0.948)
    drawTexturedBuildingRoof(rectPos(0.794f, 0.232f), rectSize(0.088f, 0.056f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, elevation = 1.2f)
    drawTexturedBuildingRoof(rectPos(0.890f, 0.232f), rectSize(0.056f, 0.106f), Color(0xFF475569), RoofStyle.PITCHED_SLATE, scale, elevation = 1.1f)
    drawStripedParkingLot(rectPos(0.794f, 0.296f), rectSize(0.088f, 0.042f), stallsCount = 4, verticalStalls = true, scale = scale, parkedCarIndices = listOf(1, 3))

    // 9. TRAILER MARKET LOT (Far-East South Block: x 0.794..0.948, y 0.568..0.702)
    drawRoundRect(Color(0xFF1F2333), rectPos(0.794f, 0.568f), rectSize(0.154f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.802f, 0.576f), rectSize(0.068f, 0.044f), Color(0xFF2E3548), RoofStyle.GLASS_ATRIUM, scale, accentTrim = Color(0xFF8B7CFA), addHvac = false, elevation = 1.1f)
    drawStripedParkingLot(rectPos(0.878f, 0.576f), rectSize(0.062f, 0.044f), stallsCount = 3, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2))
    // Parked unhitched trailers staged across the sales apron
    drawParkedTrailerOnly(rectPos(0.822f, 0.664f), TravelDirection.SOUTH, Color(0xFFE2E8F0), isTanker = false, scale = scale * 0.64f)
    drawParkedTrailerOnly(rectPos(0.866f, 0.664f), TravelDirection.SOUTH, Color(0xFF38BDF8), isTanker = false, scale = scale * 0.64f)
    drawParkedTrailerOnly(rectPos(0.912f, 0.664f), TravelDirection.SOUTH, Color(0xFFCBD5E1), isTanker = true, scale = scale * 0.64f)

    // South Waterfront Commercial & BID HOUSE AUCTION YARD (y 0.748..0.808)
    drawTexturedBuildingRoof(rectPos(0.272f, 0.748f), rectSize(0.072f, 0.060f), Color(0xFF4B5563), RoofStyle.PITCHED_SLATE, scale, elevation = 0.9f)
    drawTexturedBuildingRoof(rectPos(0.352f, 0.748f), rectSize(0.074f, 0.060f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, hasSolarPanels = true)
    // Bid House & Used Yard (x 0.554..0.718, y 0.748..0.808)
    drawRoundRect(Color(0xFF212631), rectPos(0.554f, 0.748f), rectSize(0.164f, 0.060f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.562f, 0.754f), rectSize(0.076f, 0.048f), Color(0xFF3A4252), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = HighwayGold, elevation = 1.2f)
    drawParkedTractorCabOnly(rectPos(0.662f, 0.778f), TravelDirection.WEST, HighwayGold, scale * 0.60f)
    drawParkedTractorCabOnly(rectPos(0.696f, 0.778f), TravelDirection.WEST, Color(0xFF94A3B8), scale * 0.60f)
    drawTexturedBuildingRoof(rectPos(0.794f, 0.748f), rectSize(0.152f, 0.060f), Color(0xFF3E4756), RoofStyle.TAR_MEMBRANE, scale, elevation = 1.3f, hasSolarPanels = true)
}

@Composable
private fun CityBuildingPin(
    building: CityBuilding,
    isSelected: Boolean,
    isHqHighlighted: Boolean,
    hqPulseAlpha: Float,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("city_pin_${building.type.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isHqHighlighted) Color(0xEB1C222D) else Color(0xDE12161E),
            border = BorderStroke(
                width = 1.dp,
                color = if (isSelected || isHqHighlighted) building.pinColor.copy(alpha = 0.85f) else Color(0xFF2D3542),
            ),
        ) {
            Text(
                text = building.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.2.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Box(contentAlignment = Alignment.Center) {
            if (isHqHighlighted) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(HighwayGold.copy(alpha = 0.16f * hqPulseAlpha))
                        .border(1.5.dp, HighwayGold.copy(alpha = 0.52f * hqPulseAlpha), CircleShape),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 38.dp else 34.dp)
                            .clip(CircleShape)
                            .background(building.pinColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 2.dp,
                                color = if (isSelected) ElectricCyan else Color.White,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = cityBuildingIcon(building.type),
                            contentDescription = building.name,
                            tint = if (building.type == CityBuildingType.COMPANY_HQ) NightBase else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    if (building.hasNotification) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF5A1F))
                                .border(1.5.dp, Color.White, CircleShape),
                        )
                    }
                }

                Canvas(modifier = Modifier.size(width = 10.dp, height = 5.dp)) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width / 2f, size.height)
                        close()
                    }
                    drawPath(path, color = if (isSelected) ElectricCyan else Color.White)
                }
            }
        }
    }
}

private fun cityBuildingIcon(type: CityBuildingType): ImageVector = when (type) {
    CityBuildingType.COMPANY_HQ -> Icons.Rounded.Business
    CityBuildingType.DEALERSHIP -> Icons.Rounded.LocalShipping
    CityBuildingType.TRAILER_MARKET -> Icons.Rounded.RvHookup
    CityBuildingType.BANK -> Icons.Rounded.AccountBalanceWallet
    CityBuildingType.GOVERNMENT -> Icons.Rounded.AccountBalance
    CityBuildingType.SPARE_PARTS -> Icons.Rounded.Build
    CityBuildingType.CITY_HALL -> Icons.Rounded.Apartment
    CityBuildingType.FUEL_DEPOT -> Icons.Rounded.LocalGasStation
    CityBuildingType.FREIGHT_PORT -> Icons.Rounded.DirectionsBoat
    CityBuildingType.BID_HOUSE -> Icons.Rounded.Gavel
}

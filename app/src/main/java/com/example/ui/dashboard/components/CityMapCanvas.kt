package com.example.ui.dashboard.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.CityBuilding
import com.example.ui.dashboard.CityBuildingType
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.roundToInt

private data class CityTrafficAgent(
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

@Composable
fun CityMapCanvas(
    buildings: List<CityBuilding>,
    selectedBuilding: CityBuilding?,
    cameraResetTick: Int,
    activeDispatchCount: Int = 0,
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
        targetValue = 0.90f,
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

    // Closed 4-Sided City Perimeter Ring Road + Interior Grid (Zero dead-end city streets)
    val ringNorthY = 0.210f
    val ringSouthY = 0.810f
    val westRingX = 0.235f
    val eastRingX = 0.938f
    val hAvenues = remember { listOf(0.210f, 0.365f, 0.545f, 0.720f, 0.810f) }
    val vAvenues = remember { listOf(0.235f, 0.755f, 0.938f) }
    val highwayCenterX = 0.49f

    var signalPhase by remember { mutableStateOf(SignalPhase.NS_GREEN) }
    var frameTick by remember { mutableIntStateOf(0) }

    val agents = remember {
        mutableStateListOf(
            // 4-Lane LHT Interstate Highway (only road extending off-map north/south)
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.14f, speedPerSec = 0.024f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold, trailerColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.62f, speedPerSec = 0.024f, kind = VehicleKind.BUS, bodyColor = Color(0xFF0284C7)),
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.35f, speedPerSec = 0.031f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.NORTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.84f, speedPerSec = 0.030f, kind = VehicleKind.SUV, bodyColor = Color(0xFF38BDF8)),

            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.24f, speedPerSec = 0.023f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFFDC2626), trailerColor = Color(0xFFCBD5E1)),
            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 0, progress = 0.76f, speedPerSec = 0.023f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF0EA5E9), trailerColor = Color(0xFFF1F5F9)),
            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.09f, speedPerSec = 0.030f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFACC15)),
            CityTrafficAgent(TravelDirection.SOUTH, highwayCenterX, isHighway = true, laneIndex = 1, progress = 0.52f, speedPerSec = 0.031f, kind = VehicleKind.SUV, bodyColor = Color(0xFF34D399)),

            // Vertical City Ring & Interior Avenue
            CityTrafficAgent(TravelDirection.NORTH, 0.235f, isHighway = false, laneIndex = 0, progress = 0.30f, speedPerSec = 0.017f, kind = VehicleKind.SUV, bodyColor = Color(0xFF93C5FD)),
            CityTrafficAgent(TravelDirection.SOUTH, 0.235f, isHighway = false, laneIndex = 0, progress = 0.62f, speedPerSec = 0.016f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold),
            CityTrafficAgent(TravelDirection.NORTH, 0.755f, isHighway = false, laneIndex = 0, progress = 0.45f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFCA5A5)),
            CityTrafficAgent(TravelDirection.SOUTH, 0.755f, isHighway = false, laneIndex = 0, progress = 0.27f, speedPerSec = 0.017f, kind = VehicleKind.BUS, bodyColor = Color(0xFF10B981)),
            CityTrafficAgent(TravelDirection.NORTH, 0.938f, isHighway = false, laneIndex = 0, progress = 0.71f, speedPerSec = 0.017f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF38BDF8)),
            CityTrafficAgent(TravelDirection.SOUTH, 0.938f, isHighway = false, laneIndex = 0, progress = 0.38f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),

            // Horizontal City Ring & Interior Avenues
            CityTrafficAgent(TravelDirection.EAST, 0.210f, isHighway = false, laneIndex = 0, progress = 0.32f, speedPerSec = 0.017f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.WEST, 0.210f, isHighway = false, laneIndex = 0, progress = 0.72f, speedPerSec = 0.017f, kind = VehicleKind.SUV, bodyColor = Color(0xFF60A5FA)),

            CityTrafficAgent(TravelDirection.EAST, 0.365f, isHighway = false, laneIndex = 0, progress = 0.34f, speedPerSec = 0.015f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF00C8FF), trailerColor = Color(0xFFE2E8F0)),
            CityTrafficAgent(TravelDirection.WEST, 0.365f, isHighway = false, laneIndex = 0, progress = 0.82f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFBBF24)),

            CityTrafficAgent(TravelDirection.EAST, 0.545f, isHighway = false, laneIndex = 0, progress = 0.28f, speedPerSec = 0.018f, kind = VehicleKind.SUV, bodyColor = Color(0xFFF87171)),
            CityTrafficAgent(TravelDirection.WEST, 0.545f, isHighway = false, laneIndex = 0, progress = 0.64f, speedPerSec = 0.016f, kind = VehicleKind.BUS, bodyColor = Color(0xFF38BDF8)),

            CityTrafficAgent(TravelDirection.EAST, 0.720f, isHighway = false, laneIndex = 0, progress = 0.44f, speedPerSec = 0.016f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFFF97316)),
            CityTrafficAgent(TravelDirection.WEST, 0.720f, isHighway = false, laneIndex = 0, progress = 0.84f, speedPerSec = 0.018f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),

            CityTrafficAgent(TravelDirection.EAST, 0.810f, isHighway = false, laneIndex = 0, progress = 0.38f, speedPerSec = 0.017f, kind = VehicleKind.SUV, bodyColor = Color(0xFF34D399)),
            CityTrafficAgent(TravelDirection.WEST, 0.810f, isHighway = false, laneIndex = 0, progress = 0.79f, speedPerSec = 0.017f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold),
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
                            agent.direction == TravelDirection.EAST || agent.direction == TravelDirection.WEST -> westRingX to eastRingX
                            else -> ringNorthY to ringSouthY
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
            .background(Color(0xFF06131E))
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

            // 1. Deep-Water Ocean & Channel Bathymetry
            drawRealisticWaterBackground(w, h, waterPhase, uiScale)

            // 2. Sculpted Coastal Peninsula, Breakwater Jetty, Recessed Port Turning Basin & Seawall
            drawCoastalPeninsulaAndBasin(tl, mapW, mapH, uiScale, hqPulse)

            // 3. Real Panamax Container Ship, Tugboat & Deep-Water Quay Infrastructure
            drawRealisticHarborPort(tl, mapW, mapH, uiScale, waterPhase)

            // 4. Extended Intermodal Freight Rail Spur Running North-South Behind Both Port Berths
            drawRailSpurWithCars(
                x = tl.x + mapW * 0.212f,
                topY = tl.y + mapH * 0.285f,
                bottomY = tl.y + mapH * 0.770f,
                scale = uiScale,
                carCenterYs = listOf(
                    tl.y + mapH * 0.345f,
                    tl.y + mapH * 0.405f,
                    tl.y + mapH * 0.465f,
                    tl.y + mapH * 0.595f,
                    tl.y + mapH * 0.655f,
                ),
            )

            // 4b. City block pavement: each block between avenues gets its own tinted lot with a curb line
            drawBlockPavement(tl, mapW, mapH, uiScale, hAvenues, vAvenues, highwayCenterX)

            // 5. Realistic Multi-Tier Urban Districts, Parks, Fuel Tank Farm & Landmarks
            drawRealisticCityDistricts(tl, mapW, mapH, uiScale, hqPulse)

            // 6. Closed City Road Network: 4-Sided Perimeter Ring Boulevard + Harbor U-Loop (ZERO dead ends!)
            val roadColor = Color(0xFF212832)
            val sidewalkColor = Color(0xFF3A4350)
            val roadThick = 19.5f * uiScale
            val sidewalkThick = roadThick + 5.5f * uiScale
            val ringLeft = tl.x + mapW * westRingX
            val ringRight = tl.x + mapW * eastRingX
            val ringTop = tl.y + mapH * ringNorthY
            val ringBottom = tl.y + mapH * ringSouthY
            val ringW = ringRight - ringLeft
            val ringH = ringBottom - ringTop

            // Highway on/off interchange ramps connecting avenues (0.365 & 0.545) to Interstate (0.49)
            drawHighwayInterchangeRamps(tl, mapW, mapH, highwayCenterX, uiScale)

            // Harbor Apron Closed U-Loop Service Road connecting West Ring at 0.365 and 0.720 (no dead-end quay stubs)
            val portLoopX = tl.x + mapW * 0.190f
            val portTopY = tl.y + mapH * 0.365f
            val portBotY = tl.y + mapH * 0.720f
            val portRoadThick = 13.5f * uiScale
            val portPath = Path().apply {
                moveTo(ringLeft, portTopY)
                lineTo(portLoopX, portTopY)
                lineTo(portLoopX, portBotY)
                lineTo(ringLeft, portBotY)
            }
            drawPath(portPath, sidewalkColor, style = Stroke(width = portRoadThick + 4.5f * uiScale, join = androidx.compose.ui.graphics.StrokeJoin.Round, cap = StrokeCap.Round))
            drawPath(portPath, roadColor, style = Stroke(width = portRoadThick, join = androidx.compose.ui.graphics.StrokeJoin.Round, cap = StrokeCap.Round))
            drawPath(portPath, HighwayGold.copy(alpha = 0.55f), style = Stroke(width = 1.0f * uiScale, join = androidx.compose.ui.graphics.StrokeJoin.Round))

            // Perimeter Outer Ring Boulevard (continuous loop with smooth corner turns)
            val ringCorner = CornerRadius(12f * uiScale)
            drawRoundRect(
                color = sidewalkColor,
                topLeft = Offset(ringLeft - sidewalkThick * 0.5f, ringTop - sidewalkThick * 0.5f),
                size = Size(ringW + sidewalkThick, ringH + sidewalkThick),
                cornerRadius = ringCorner,
                style = Stroke(width = sidewalkThick),
            )
            drawRoundRect(
                color = roadColor,
                topLeft = Offset(ringLeft - roadThick * 0.5f, ringTop - roadThick * 0.5f),
                size = Size(ringW + roadThick, ringH + roadThick),
                cornerRadius = ringCorner,
                style = Stroke(width = roadThick),
            )

            // Draw all Horizontal Avenues strictly between westRingX and eastRingX (T-junctions on ring)
            hAvenues.forEach { ny ->
                val y = tl.y + mapH * ny
                drawRect(sidewalkColor, Offset(ringLeft, y - sidewalkThick * 0.5f), Size(ringW, sidewalkThick))
                drawRect(roadColor, Offset(ringLeft, y - roadThick * 0.5f), Size(ringW, roadThick))
                drawLine(HighwayGold.copy(alpha = 0.60f), Offset(ringLeft + 4f * uiScale, y - 0.8f * uiScale), Offset(ringRight - 4f * uiScale, y - 0.8f * uiScale), 1.0f * uiScale)
                drawLine(HighwayGold.copy(alpha = 0.60f), Offset(ringLeft + 4f * uiScale, y + 0.8f * uiScale), Offset(ringRight - 4f * uiScale, y + 0.8f * uiScale), 1.0f * uiScale)
                listOf(0.32f, 0.405f, 0.585f, 0.68f, 0.855f).forEach { lx ->
                    drawStreetLamp(Offset(tl.x + mapW * lx, y - sidewalkThick * 0.46f), uiScale * 0.82f)
                }
            }

            // Draw all Vertical Avenues (West Ring 0.235, Central East 0.755, East Ring 0.938) strictly between ringNorthY and ringSouthY
            vAvenues.forEach { nx ->
                val x = tl.x + mapW * nx
                drawRect(sidewalkColor, Offset(x - sidewalkThick * 0.5f, ringTop), Size(sidewalkThick, ringH))
                drawRect(roadColor, Offset(x - roadThick * 0.5f, ringTop), Size(roadThick, ringH))
                drawLine(HighwayGold.copy(alpha = 0.60f), Offset(x - 0.8f * uiScale, ringTop + 4f * uiScale), Offset(x - 0.8f * uiScale, ringBottom - 4f * uiScale), 1.0f * uiScale)
                drawLine(HighwayGold.copy(alpha = 0.60f), Offset(x + 0.8f * uiScale, ringTop + 4f * uiScale), Offset(x + 0.8f * uiScale, ringBottom - 4f * uiScale), 1.0f * uiScale)
                listOf(0.28f, 0.45f, 0.63f, 0.76f).forEach { ly ->
                    drawStreetLamp(Offset(x + sidewalkThick * 0.46f, tl.y + mapH * ly), uiScale * 0.82f)
                }
            }

            // Smooth corner asphalt caps at the 4 Ring Boulevard corners so corners stay completely seamless
            listOf(
                Offset(ringLeft, ringTop),
                Offset(ringRight, ringTop),
                Offset(ringLeft, ringBottom),
                Offset(ringRight, ringBottom),
            ).forEach { corner ->
                drawCircle(sidewalkColor, sidewalkThick * 0.56f, corner)
                drawCircle(roadColor, roadThick * 0.52f, corner)
            }

            // 7. 4-Lane LHT Interstate Highway + Overwater Bridge Spans & Overpass Piers (ONLY highway extends off-map)
            val hwX = tl.x + mapW * highwayCenterX
            val hwW = 46f * uiScale
            drawInterstateHighwayAndBridges(
                tl = tl,
                mapH = mapH,
                h = h,
                hwX = hwX,
                hwW = hwW,
                cityTop = tl.y + mapH * 0.172f,
                cityBottom = tl.y + mapH * 0.836f,
                hAvenues = hAvenues,
                scale = uiScale,
            )

            // 8. LHT Intersections: Crosswalks, Left-side Stop Bars & Live Traffic Signals
            hAvenues.forEach { hy ->
                val iy = tl.y + mapH * hy
                vAvenues.forEach { vx ->
                    val ix = tl.x + mapW * vx
                    drawLhtIntersectionDeco(Offset(ix, iy), roadThick * 0.50f, uiScale * 0.85f)
                    if (vx == 0.235f || vx == 0.755f) {
                        drawIntersectionTrafficLights(Offset(ix, iy), roadThick * 0.54f, signalPhase, uiScale * 0.82f)
                    }
                }
            }

            // 8b. Street trees along sidewalks
            drawStreetTrees(tl, mapW, mapH, uiScale, hAvenues, vAvenues, hwX, hwW * 0.5f)

            // 9. Live LHT Vehicles Locked Strictly to Pixel-Exact Lanes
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

            // 9b. Highlight active dispatched company semi-rigs with glowing Cyan/Gold telemetry halos
            if (activeDispatchCount > 0) {
                val fleetPhase = (waterPhase * 3.5f) % 1f
                for (dIdx in 0 until minOf(activeDispatchCount, 3)) {
                    val pNorm = (fleetPhase + dIdx * 0.31f) % 1f
                    val isNorth = dIdx % 2 == 0
                    val fleetPos = if (dIdx == 2) {
                        // Ring road patrol rig
                        val pt = toScreen(0.24f + pNorm * 0.68f, ringNorthY)
                        Offset(pt.x, pt.y - roadThick * 0.25f)
                    } else {
                        val pt = toScreen(highwayCenterX, if (isNorth) 1f - pNorm else pNorm)
                        Offset(pt.x + (if (isNorth) -hwW * 0.36f else hwW * 0.36f), pt.y)
                    }
                    drawCircle(ElectricCyan.copy(alpha = 0.28f * hqPulse), 16f * uiScale, fleetPos)
                    drawCircle(HighwayGold.copy(alpha = 0.72f), 9f * uiScale, fleetPos, style = Stroke(1.4f * uiScale))
                    drawRealisticVehicle(
                        center = fleetPos,
                        direction = if (dIdx == 2) TravelDirection.EAST else if (isNorth) TravelDirection.NORTH else TravelDirection.SOUTH,
                        kind = VehicleKind.SEMI_TRUCK,
                        bodyColor = HighwayGold,
                        trailerColor = ElectricCyan,
                        scale = uiScale * 0.84f,
                        alpha = 1f,
                    )
                }
            }

            // 10. Top & Bottom Atmospheric Vignette Fade
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF06131E), Color(0xFF06131E).copy(alpha = 0.70f), Color.Transparent),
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
            // 11. Exact roof anchor dots (selected / HQ get a soft halo)
            buildings.forEach { b ->
                val p = toScreen(b.mapX, b.mapY)
                val isSel = selectedBuilding?.type == b.type
                val isHq = b.type == CityBuildingType.COMPANY_HQ
                if (isSel || isHq) {
                    drawCircle(b.pinColor.copy(alpha = if (isSel) 0.30f else 0.10f + 0.22f * hqPulse), 10f * dpBase, p)
                }
                drawCircle(Color.Black.copy(alpha = 0.55f), 4.6f * dpBase, p)
                drawCircle(b.pinColor, 3.2f * dpBase, p)
            }
        }

        // City building pins: icon-only badges when zoomed out or crowded, full name pills when there is room
        val densityValue = density.density
        val anchors = buildings.associate { it.type to toScreen(it.mapX, it.mapY) }
        val fullLabelTypes = resolveFullLabels(
            buildings = buildings,
            anchors = anchors,
            selectedType = selectedBuilding?.type,
            zoom = scale,
            d = densityValue,
        )
        val drawOrder = buildings.sortedWith(
            compareBy<CityBuilding> { it.type == selectedBuilding?.type }
                .thenBy { it.type == CityBuildingType.COMPANY_HQ }
                .thenBy { it.hasNotification },
        )
        drawOrder.forEach { building ->
            key(building.type) {
                PositionedCityPin(
                    anchor = anchors.getValue(building.type),
                    building = building,
                    isSelected = selectedBuilding?.type == building.type,
                    isHq = building.type == CityBuildingType.COMPANY_HQ,
                    hqPulseAlpha = hqPulse,
                    showLabel = building.type in fullLabelTypes,
                    onClick = { onBuildingClick(building) },
                )
            }
        }
    }
}

private fun resolveFullLabels(
    buildings: List<CityBuilding>,
    anchors: Map<CityBuildingType, Offset>,
    selectedType: CityBuildingType?,
    zoom: Float,
    d: Float,
): Set<CityBuildingType> {
    val order = buildings.sortedWith(
        compareByDescending<CityBuilding> { it.type == selectedType }
            .thenByDescending { it.type == CityBuildingType.COMPANY_HQ }
            .thenByDescending { it.hasNotification },
    )
    val placed = mutableListOf<Rect>()
    val full = mutableSetOf<CityBuildingType>()
    for (b in order) {
        val a = anchors.getValue(b.type)
        val forced = b.type == selectedType || b.type == CityBuildingType.COMPANY_HQ
        if (zoom >= 0.95f || forced) {
            val wDp = (34f + b.name.length * 5.4f + if (b.hasNotification) 10f else 0f).coerceAtMost(176f)
            val fullRect = Rect(a.x - wDp * d / 2f, a.y - 38f * d, a.x + wDp * d / 2f, a.y)
            if (forced || placed.none { it.overlaps(fullRect) }) {
                full += b.type
                placed += fullRect
                continue
            }
        }
        val wDp = if (b.hasNotification) 42f else 30f
        placed += Rect(a.x - wDp * d / 2f, a.y - 38f * d, a.x + wDp * d / 2f, a.y)
    }
    return full
}

@Composable
private fun PositionedCityPin(
    anchor: Offset,
    building: CityBuilding,
    isSelected: Boolean,
    isHq: Boolean,
    hqPulseAlpha: Float,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (anchor.x - size.width / 2f).roundToInt(),
                    y = (anchor.y - size.height).roundToInt(),
                )
            }
            .onSizeChanged { size = it }
            .alpha(if (size == IntSize.Zero) 0f else 1f),
    ) {
        CityBuildingPin(
            building = building,
            isSelected = isSelected,
            isHqHighlighted = isHq,
            hqPulseAlpha = hqPulseAlpha,
            showLabel = showLabel,
            onClick = onClick,
        )
    }
}

private fun DrawScope.drawBlockPavement(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
    hAvenues: List<Float>,
    vAvenues: List<Float>,
    highwayCenterX: Float,
) {
    val inset = 12.5f * scale
    val xBounds = listOf(vAvenues[0], highwayCenterX, vAvenues[1], vAvenues[2])
    val tints = listOf(Color(0xFF18212C), Color(0xFF162231), Color(0xFF1D1F26))
    for (xi in 0 until xBounds.size - 1) {
        for (yi in 0 until hAvenues.size - 1) {
            val left = tl.x + mapW * xBounds[xi] + if (xi != 1) inset else 0f
            val right = tl.x + mapW * xBounds[xi + 1] - if (xi != 0) inset else 0f
            val top = tl.y + mapH * hAvenues[yi] + inset
            val bottom = tl.y + mapH * hAvenues[yi + 1] - inset
            if (right <= left || bottom <= top) continue
            val topLeft = Offset(left, top)
            val sz = Size(right - left, bottom - top)
            drawRoundRect(tints[xi], topLeft, sz, CornerRadius(4f * scale))
            drawRoundRect(Color.White.copy(alpha = 0.07f), topLeft, sz, CornerRadius(4f * scale), style = Stroke(1.1f * scale))
            drawRoundRect(
                Color.Black.copy(alpha = 0.22f),
                Offset(left + 2.2f * scale, top + 2.2f * scale),
                Size(sz.width - 4.4f * scale, sz.height - 4.4f * scale),
                CornerRadius(3f * scale),
                style = Stroke(1.0f * scale),
            )
        }
    }
}

private fun DrawScope.drawStreetTrees(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
    hAvenues: List<Float>,
    vAvenues: List<Float>,
    hwX: Float,
    hwHalf: Float,
) {
    val sideOffset = 11.1f * scale
    val clear = 20f * scale
    val step = 15f * scale
    val r = 2.1f * scale
    val vxPx = vAvenues.map { tl.x + mapW * it }
    val hyPx = hAvenues.map { tl.y + mapH * it }
    val left = tl.x + mapW * vAvenues.first()
    val right = tl.x + mapW * vAvenues.last()
    val top = tl.y + mapH * hAvenues.first()
    val bottom = tl.y + mapH * hAvenues.last()

    fun tree(c: Offset) {
        drawCircle(Color.Black.copy(alpha = 0.30f), r * 1.05f, c + Offset(0.9f * scale, 1.1f * scale))
        drawCircle(Color(0xFF1F6B45), r, c)
        drawCircle(Color(0xFF34A06A).copy(alpha = 0.85f), r * 0.55f, c + Offset(-0.5f * scale, -0.5f * scale))
    }

    hyPx.forEach { y ->
        var x = left + clear
        while (x < right - clear) {
            val blocked = abs(x - hwX) < hwHalf + 6f * scale || vxPx.any { abs(x - it) < clear }
            if (!blocked) tree(Offset(x, y + sideOffset))
            x += step
        }
    }
    vxPx.forEach { x ->
        var y = top + clear
        while (y < bottom - clear) {
            val blocked = hyPx.any { abs(y - it) < clear }
            if (!blocked) tree(Offset(x - sideOffset, y))
            y += step
        }
    }
}

private fun DrawScope.drawCoastalPeninsulaAndBasin(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
    pulse: Float,
) {
    fun p(nx: Float, ny: Float) = Offset(tl.x + mapW * nx, tl.y + mapH * ny)

    // Northwest & Southwest stone breakwater jetties framing the expanded deep-water port channel
    val northJetty = Path().apply {
        moveTo(p(0.008f, 0.235f).x, p(0.008f, 0.235f).y)
        lineTo(p(0.095f, 0.180f).x, p(0.095f, 0.180f).y)
        lineTo(p(0.105f, 0.195f).x, p(0.105f, 0.195f).y)
        lineTo(p(0.018f, 0.250f).x, p(0.018f, 0.250f).y)
        close()
    }
    drawPath(northJetty, Color(0xFF475569))
    drawPath(northJetty, Color(0xFF1E293B), style = Stroke(1.4f * scale))

    val southJetty = Path().apply {
        moveTo(p(0.008f, 0.745f).x, p(0.008f, 0.745f).y)
        lineTo(p(0.098f, 0.795f).x, p(0.098f, 0.795f).y)
        lineTo(p(0.108f, 0.780f).x, p(0.108f, 0.780f).y)
        lineTo(p(0.018f, 0.730f).x, p(0.018f, 0.730f).y)
        close()
    }
    drawPath(southJetty, Color(0xFF475569))
    drawPath(southJetty, Color(0xFF1E293B), style = Stroke(1.4f * scale))

    // Harbor entrance lighthouse beacons (green starboard, red port)
    val nBeacon = p(0.013f, 0.242f)
    drawCircle(Color(0xFF22C55E).copy(alpha = 0.28f * pulse), 9.5f * scale, nBeacon)
    drawCircle(Color(0xFF4ADE80), 2.5f * scale, nBeacon)
    val sBeacon = p(0.013f, 0.738f)
    drawCircle(Color(0xFFEF4444).copy(alpha = 0.28f * pulse), 9.5f * scale, sBeacon)
    drawCircle(Color(0xFFF87171), 2.5f * scale, sBeacon)

    // Peninsula coastline with expanded West Deep-Water Harbor Basin (y = 0.265..0.735) and room for outer Ring Boulevard
    val coastPath = Path().apply {
        moveTo(p(0.115f, 0.168f).x, p(0.115f, 0.168f).y)
        lineTo(p(0.42f, 0.164f).x, p(0.42f, 0.164f).y)
        lineTo(p(0.56f, 0.164f).x, p(0.56f, 0.164f).y)
        lineTo(p(0.935f, 0.172f).x, p(0.935f, 0.172f).y)
        quadraticTo(p(0.972f, 0.178f).x, p(0.972f, 0.178f).y, p(0.972f, 0.222f).x, p(0.972f, 0.222f).y)
        lineTo(p(0.972f, 0.790f).x, p(0.972f, 0.790f).y)
        quadraticTo(p(0.968f, 0.836f).x, p(0.968f, 0.836f).y, p(0.918f, 0.838f).x, p(0.918f, 0.838f).y)
        lineTo(p(0.56f, 0.840f).x, p(0.56f, 0.840f).y)
        lineTo(p(0.42f, 0.840f).x, p(0.42f, 0.840f).y)
        lineTo(p(0.125f, 0.832f).x, p(0.125f, 0.832f).y)
        quadraticTo(p(0.090f, 0.828f).x, p(0.090f, 0.828f).y, p(0.090f, 0.778f).x, p(0.090f, 0.778f).y)
        // Expanded Harbor Turning Basin (South Liquid Slip + North Container Quay)
        lineTo(p(0.092f, 0.742f).x, p(0.092f, 0.742f).y)
        lineTo(p(0.112f, 0.728f).x, p(0.112f, 0.728f).y)
        lineTo(p(0.112f, 0.275f).x, p(0.112f, 0.275f).y)
        lineTo(p(0.090f, 0.258f).x, p(0.090f, 0.258f).y)
        lineTo(p(0.090f, 0.200f).x, p(0.090f, 0.200f).y)
        quadraticTo(p(0.092f, 0.172f).x, p(0.092f, 0.172f).y, p(0.115f, 0.168f).x, p(0.115f, 0.168f).y)
        close()
    }

    drawPath(coastPath, Color(0xFF1D4E68).copy(alpha = 0.54f), style = Stroke(width = 12f * scale))
    drawPath(coastPath, Color(0xFF7DD3FC).copy(alpha = 0.22f), style = Stroke(width = 3.5f * scale))
    drawPath(coastPath, Color(0xFF161D26))
    drawPath(coastPath, Color(0xFF475569), style = Stroke(width = 2.4f * scale))
}

private fun DrawScope.drawRealisticHarborPort(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
    waterPhase: Float,
) {
    fun p(nx: Float, ny: Float) = Offset(tl.x + mapW * nx, tl.y + mapH * ny)
    fun sz(nw: Float, nh: Float) = Size(mapW * nw, mapH * nh)

    // 1. Expanded Dual-Berth Deep-Water Concrete Quay Apron (x = 0.112..0.208, y = 0.275..0.728)
    val quayLeft = tl.x + mapW * 0.112f
    val quayTop = tl.y + mapH * 0.275f
    val quayW = mapW * 0.096f
    val quayH = mapH * 0.453f
    drawRect(Color(0xFF283240), Offset(quayLeft, quayTop), Size(quayW, quayH))

    // Full-length Seawall Coping + Yellow Safety Striping + Rubber Dock Fenders + Bollards
    drawRect(Color(0xFF64748B), Offset(quayLeft, quayTop), Size(4.5f * scale, quayH))
    drawLine(HighwayGold.copy(alpha = 0.65f), Offset(quayLeft + 5.5f * scale, quayTop + 4f * scale), Offset(quayLeft + 5.5f * scale, quayTop + quayH - 4f * scale), 1.2f * scale)
    for (b in 0..14) {
        val by = quayTop + quayH * (0.04f + b * 0.066f)
        drawRect(Color(0xFF0F172A), Offset(quayLeft - 2.2f * scale, by - 2.2f * scale), Size(2.4f * scale, 4.4f * scale))
        drawCircle(HighwayGold, 1.3f * scale, Offset(quayLeft + 2.2f * scale, by))
    }

    // Berth Divider Pier Finger Marker between Container Terminal (North) and Tanker Terminal (South)
    val dividerY = tl.y + mapH * 0.532f
    drawLine(HighwayGold.copy(alpha = 0.48f), Offset(quayLeft + 6f * scale, dividerY), Offset(quayLeft + quayW - 4f * scale, dividerY), 1.4f * scale)

    // Dual STS Crane Rails along Berth 1 (Container Quay)
    val railTop = tl.y + mapH * 0.285f
    val railBot = tl.y + mapH * 0.525f
    val rail1X = quayLeft + 9f * scale
    val rail2X = quayLeft + 21f * scale
    drawLine(Color(0xFF94A3B8), Offset(rail1X, railTop), Offset(rail1X, railBot), 1.3f * scale)
    drawLine(Color(0xFF94A3B8), Offset(rail2X, railTop), Offset(rail2X, railBot), 1.3f * scale)

    // BERTH 1 (North & Mid): Full Panamax Container Ship moored beside Quay 1-2
    drawPanamaxContainerShip(
        center = p(0.064f, 0.405f),
        lengthPx = mapH * 0.235f,
        beamPx = mapW * 0.068f,
        scale = scale,
        waterPhase = waterPhase,
    )

    // BERTH 2 (South): Ocean Bulk Fuel / Chemical Tanker Ship moored beside Tanker Berth
    drawBulkTankerShip(
        center = p(0.064f, 0.635f),
        lengthPx = mapH * 0.175f,
        beamPx = mapW * 0.062f,
        scale = scale,
        waterPhase = waterPhase,
    )

    // Twin Harbor Assisting Tugboats (North channel & South turning basin)
    drawHarborTugboat(center = p(0.028f, 0.285f), direction = TravelDirection.EAST, scale = scale * 0.86f)
    drawHarborTugboat(center = p(0.028f, 0.720f), direction = TravelDirection.NORTH, scale = scale * 0.82f)

    // Four Ship-to-Shore (STS) Gantry Cranes over Berth 1 Container Ship
    val boomReach = mapW * 0.072f
    val backReach = mapW * 0.028f
    listOf(0.335f, 0.383f, 0.431f, 0.479f).forEach { cy ->
        drawStsGantryCrane(
            quayEdgeX = quayLeft,
            centerY = tl.y + mapH * cy,
            boomReachLeft = boomReach,
            backReachRight = backReach,
            scale = scale * 0.92f,
        )
    }

    // Berth 1 Marine Customs Office & Expanded ISO Container Yard Stacks (5 rows x 2 cols)
    drawTexturedBuildingRoof(
        topLeft = p(0.144f, 0.286f),
        size = sz(0.044f, 0.044f),
        baseColor = Color(0xFF334155),
        style = RoofStyle.CORRUGATED_STEEL,
        scale = scale,
        accentTrim = Color(0xFF06AED4),
        addHvac = false,
    )
    val yardColors = listOf(Color(0xFF0284C7), Color(0xFFD97706), Color(0xFF059669), Color(0xFFDC2626), Color(0xFF0EA5E9))
    for (row in 0 until 5) {
        for (col in 0 until 2) {
            val cx = tl.x + mapW * (0.140f + col * 0.024f)
            val cy = tl.y + mapH * (0.382f + row * 0.026f)
            val cw = mapW * 0.020f
            val ch = mapH * 0.018f
            val c = yardColors[(row * 2 + col) % yardColors.size]
            drawRoundRect(Color.Black.copy(alpha = 0.3f), Offset(cx + 1f * scale, cy + 1.2f * scale), Size(cw, ch), CornerRadius(1.2f * scale))
            drawRoundRect(c, Offset(cx, cy), Size(cw, ch), CornerRadius(1.2f * scale))
            drawLine(Color.White.copy(alpha = 0.2f), Offset(cx + 1f * scale, cy + ch * 0.5f), Offset(cx + cw - 1f * scale, cy + ch * 0.5f), 0.7f * scale)
        }
    }

    // Berth 2 Shore Marine Bunker Storage Tanks & Transfer Pump House
    drawTexturedBuildingRoof(
        topLeft = p(0.142f, 0.546f),
        size = sz(0.036f, 0.032f),
        baseColor = Color(0xFF374151),
        style = RoofStyle.TAR_MEMBRANE,
        scale = scale,
        accentTrim = Color(0xFFEF6820),
        addHvac = false,
    )
    val bunkerR = 6.2f * scale
    listOf(0.158f to 0.608f, 0.158f to 0.648f, 0.158f to 0.688f).forEach { (tx, ty) ->
        drawBulkFuelTank(p(tx, ty), bunkerR, scale, tankColor = Color(0xFFCBD5E1))
        drawLine(Color(0xFF94A3B8), p(0.115f, ty), p(tx, ty), 1.3f * scale)
    }
}

private fun DrawScope.drawHighwayInterchangeRamps(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    highwayCenterX: Float,
    scale: Float,
) {
    val rampW = 10.5f * scale
    val rampColor = Color(0xFF1F2631)
    val shoulderColor = Color(0xFF3E4754)
    val hwX = tl.x + mapW * highwayCenterX

    // Curved diamond ramps linking Interstate (x=0.49) to Civic Ave (0.365) & Central Ave (0.545)
    listOf(0.365f, 0.545f).forEach { aveYNorm ->
        val ay = tl.y + mapH * aveYNorm
        val rampSpecs = listOf(
            // NW, NE, SW, SE curved loop connectors
            Pair(Offset(hwX - 24f * scale, ay - 34f * scale), Offset(hwX - 58f * scale, ay)),
            Pair(Offset(hwX + 24f * scale, ay - 34f * scale), Offset(hwX + 58f * scale, ay)),
            Pair(Offset(hwX - 24f * scale, ay + 34f * scale), Offset(hwX - 58f * scale, ay)),
            Pair(Offset(hwX + 24f * scale, ay + 34f * scale), Offset(hwX + 58f * scale, ay)),
        )
        rampSpecs.forEach { (startPt, endPt) ->
            val ctrl = Offset(startPt.x, endPt.y)
            val pth = Path().apply {
                moveTo(startPt.x, startPt.y)
                quadraticTo(ctrl.x, ctrl.y, endPt.x, endPt.y)
            }
            drawPath(pth, shoulderColor, style = Stroke(width = rampW + 3f * scale, cap = StrokeCap.Round))
            drawPath(pth, rampColor, style = Stroke(width = rampW, cap = StrokeCap.Round))
            drawPath(
                pth,
                Color.White.copy(alpha = 0.25f),
                style = Stroke(width = 0.9f * scale, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f * scale, 5f * scale), 0f)),
            )
        }
    }
}

private fun DrawScope.drawInterstateHighwayAndBridges(
    tl: Offset,
    mapH: Float,
    h: Float,
    hwX: Float,
    hwW: Float,
    cityTop: Float,
    cityBottom: Float,
    hAvenues: List<Float>,
    scale: Float,
) {
    // Bridge pier shadows in water north & south of peninsula
    val bridgePiers = listOf(0.055f, 0.115f, 0.875f, 0.935f)
    bridgePiers.forEach { pyNorm ->
        val py = tl.y + mapH * pyNorm
        drawRoundRect(
            color = Color(0xFF0F172A).copy(alpha = 0.72f),
            topLeft = Offset(hwX - hwW * 0.64f, py - 4f * scale),
            size = Size(hwW * 1.28f, 8f * scale),
            cornerRadius = CornerRadius(2f * scale),
        )
        drawRoundRect(
            color = Color(0xFF475569),
            topLeft = Offset(hwX - hwW * 0.60f, py - 2.5f * scale),
            size = Size(hwW * 1.20f, 5f * scale),
            cornerRadius = CornerRadius(1.5f * scale),
        )
    }

    // Highway shadow & elevated bridge parapets
    drawRect(Color(0xFF050A10).copy(alpha = 0.75f), Offset(hwX - hwW * 0.64f, 0f), Size(hwW * 1.28f, h))
    drawRect(Color(0xFF475569), Offset(hwX - hwW * 0.56f, 0f), Size(hwW * 1.12f, h))
    drawRect(Color(0xFF1E2530), Offset(hwX - hwW * 0.50f, 0f), Size(hwW, h))

    // Overpass deck shadows where Interstate crosses city avenues
    hAvenues.forEach { hy ->
        val y = tl.y + mapH * hy
        drawRect(Color.Black.copy(alpha = 0.38f), Offset(hwX - hwW * 0.62f, y - 14f * scale), Size(6f * scale, 28f * scale))
        drawRect(Color.Black.copy(alpha = 0.38f), Offset(hwX + hwW * 0.54f, y - 14f * scale), Size(6f * scale, 28f * scale))
    }

    // Concrete bridge abutments at peninsula seawalls
    listOf(cityTop, cityBottom).forEach { edgeY ->
        drawRect(Color(0xFF64748B), Offset(hwX - hwW * 0.60f, edgeY - 3f * scale), Size(hwW * 1.20f, 6f * scale))
    }

    // Jersey median barrier + yellow inner lines + dashed lane lines
    drawRect(Color(0xFF64748B), Offset(hwX - 1.6f * scale, 0f), Size(3.2f * scale, h))
    drawLine(HighwayGold.copy(alpha = 0.85f), Offset(hwX - 2.3f * scale, 0f), Offset(hwX - 2.3f * scale, h), 1.0f * scale)
    drawLine(HighwayGold.copy(alpha = 0.85f), Offset(hwX + 2.3f * scale, 0f), Offset(hwX + 2.3f * scale, h), 1.0f * scale)
    drawLine(
        Color.White.copy(alpha = 0.45f),
        Offset(hwX - hwW * 0.25f, 0f),
        Offset(hwX - hwW * 0.25f, h),
        1.0f * scale,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * scale, 10f * scale), 0f),
    )
    drawLine(
        Color.White.copy(alpha = 0.45f),
        Offset(hwX + hwW * 0.25f, 0f),
        Offset(hwX + hwW * 0.25f, h),
        1.0f * scale,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * scale, 10f * scale), 0f),
    )
    for (i in 1..8) {
        drawStreetLamp(Offset(hwX, tl.y + mapH * (i * 0.11f)), scale * 0.84f)
    }
    // Bridge expansion joints
    listOf(0.09f, 0.17f, 0.82f, 0.91f).forEach { jy ->
        val y = tl.y + mapH * jy
        drawLine(Color(0xFF94A3B8).copy(alpha = 0.7f), Offset(hwX - hwW * 0.56f, y), Offset(hwX + hwW * 0.56f, y), 1.3f * scale)
    }
}

private fun DrawScope.drawRealisticCityDistricts(
    tl: Offset,
    mapW: Float,
    mapH: Float,
    scale: Float,
    hqPulse: Float,
) {
    fun rectPos(nx: Float, ny: Float): Offset = Offset(tl.x + mapW * nx, tl.y + mapH * ny)
    fun rectSize(nw: Float, nh: Float): Size = Size(mapW * nw, mapH * nh)

    // 1. CITY HALL & CIVIC PLAZA PARK (x 0.272..0.425, y 0.232..0.342)
    drawLandscapedPark(
        topLeft = rectPos(0.272f, 0.232f),
        size = rectSize(0.153f, 0.110f),
        scale = scale,
        treeOffsets = listOf(0.08f to 0.16f, 0.08f to 0.82f, 0.18f to 0.86f, 0.65f to 0.14f),
    )
    drawTexturedBuildingRoof(rectPos(0.288f, 0.242f), rectSize(0.096f, 0.084f), Color(0xFF475563), RoofStyle.CONCRETE_TERRACE, scale, addHvac = true, elevation = 1.25f)
    // Civic rotunda dome & reflecting pool
    drawCircle(Color(0xFF64748B), 8.2f * scale, rectPos(0.336f, 0.284f))
    drawCircle(Color(0xFF94A3B8).copy(alpha = 0.65f), 5.0f * scale, rectPos(0.336f, 0.284f))
    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.35f), 4.0f * scale, rectPos(0.365f, 0.312f))
    drawStripedParkingLot(rectPos(0.390f, 0.240f), rectSize(0.031f, 0.088f), stallsCount = 4, verticalStalls = false, scale = scale, parkedCarIndices = listOf(0, 1, 3))

    // 2. GOV. TRANSPORT DEPT & HELIPAD (x 0.554..0.718, y 0.232..0.342)
    drawRoundRect(Color(0xFF1F2733), rectPos(0.554f, 0.232f), rectSize(0.164f, 0.110f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.560f, 0.240f), rectSize(0.110f, 0.092f), Color(0xFF374151), RoofStyle.TAR_MEMBRANE, scale, accentTrim = Color(0xFF635BFF), elevation = 1.3f)
    drawHelipad(rectPos(0.614f, 0.286f), 8.2f * scale, scale)
    drawStripedParkingLot(rectPos(0.676f, 0.240f), rectSize(0.036f, 0.092f), stallsCount = 5, verticalStalls = false, scale = scale, parkedCarIndices = listOf(0, 2, 4))

    // 3. COMPANY HQ COMPOUND (x 0.272..0.425, y 0.388..0.522)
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

    // 4. METRO BANK FINANCIAL TOWER (x 0.554..0.718, y 0.388..0.522)
    drawRoundRect(Color(0xFF1D2430), rectPos(0.554f, 0.388f), rectSize(0.164f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.562f, 0.396f), rectSize(0.108f, 0.114f), Color(0xFF1E293B), RoofStyle.GLASS_ATRIUM, scale, accentTrim = Color(0xFF17B26A), elevation = 1.5f)
    drawTexturedBuildingRoof(rectPos(0.584f, 0.420f), rectSize(0.064f, 0.066f), Color(0xFF28374B), RoofStyle.GLASS_ATRIUM, scale, accentTrim = Color(0xFF34D399), addHvac = false, elevation = 1.6f)
    drawStripedParkingLot(rectPos(0.676f, 0.396f), rectSize(0.036f, 0.114f), stallsCount = 5, verticalStalls = false, scale = scale, parkedCarIndices = listOf(1, 2, 3))

    // 5. SPARE PARTS DEALER (x 0.272..0.425, y 0.568..0.702)
    drawRoundRect(Color(0xFF202732), rectPos(0.272f, 0.568f), rectSize(0.153f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.280f, 0.576f), rectSize(0.102f, 0.092f), Color(0xFF3E4756), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = Color(0xFFF79009))
    drawStripedParkingLot(rectPos(0.280f, 0.674f), rectSize(0.102f, 0.022f), stallsCount = 5, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2, 4))
    drawRoundRect(Color(0xFFF79009).copy(alpha = 0.78f), rectPos(0.392f, 0.585f), rectSize(0.025f, 0.024f), CornerRadius(1.5f * scale))
    drawRoundRect(Color(0xFFD97706).copy(alpha = 0.78f), rectPos(0.392f, 0.625f), rectSize(0.025f, 0.024f), CornerRadius(1.5f * scale))

    // 6. TRUCK DEALERSHIP (x 0.554..0.718, y 0.568..0.702)
    drawRoundRect(Color(0xFF1F2833), rectPos(0.554f, 0.568f), rectSize(0.164f, 0.134f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.562f, 0.576f), rectSize(0.100f, 0.068f), Color(0xFF2A3B4F), RoofStyle.GLASS_ATRIUM, scale, accentTrim = ElectricCyan, elevation = 1.25f)
    drawStripedParkingLot(rectPos(0.670f, 0.576f), rectSize(0.042f, 0.068f), stallsCount = 4, verticalStalls = false, scale = scale, parkedCarIndices = listOf(0, 2))
    listOf(0.578f, 0.614f, 0.650f, 0.686f).forEachIndexed { i, tx ->
        val cabCol = listOf(ElectricCyan, Color(0xFFE2E8F0), HighwayGold, Color(0xFFEF4444))[i]
        drawParkedTractorCabOnly(rectPos(tx, 0.676f), TravelDirection.SOUTH, cabCol, scale * 0.66f)
    }

    // 7. DIESEL FUEL TERMINAL WITH BULK STORAGE TANK FARM (x 0.786..0.914, y 0.388..0.522 — safely inside East Ring Road 0.938)
    drawRoundRect(Color(0xFF202732), rectPos(0.786f, 0.388f), rectSize(0.128f, 0.134f), CornerRadius(5f * scale))
    drawRoundRect(Color(0xFF181E27), rectPos(0.794f, 0.396f), rectSize(0.082f, 0.080f), CornerRadius(3f * scale))
    drawRoundRect(Color(0xFF64748B), rectPos(0.794f, 0.396f), rectSize(0.082f, 0.080f), CornerRadius(3f * scale), style = Stroke(1.0f * scale))
    val tankR = 6.8f * scale
    listOf(0.815f to 0.418f, 0.856f to 0.418f, 0.815f to 0.456f, 0.856f to 0.456f).forEach { (tx, ty) ->
        drawBulkFuelTank(rectPos(tx, ty), tankR, scale)
    }
    drawTexturedBuildingRoof(rectPos(0.796f, 0.484f), rectSize(0.076f, 0.028f), Color(0xFF334155), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = Color(0xFFEF6820), addHvac = false)
    drawParkedSemiRig(rectPos(0.896f, 0.460f), TravelDirection.NORTH, Color(0xFFEF6820), Color(0xFFE2E8F0), scale * 0.46f)

    // 8. TRAILER MARKET LOT (x 0.786..0.914, y 0.568..0.700)
    drawRoundRect(Color(0xFF1F2333), rectPos(0.786f, 0.568f), rectSize(0.128f, 0.132f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.794f, 0.576f), rectSize(0.056f, 0.042f), Color(0xFF2E3548), RoofStyle.GLASS_ATRIUM, scale, accentTrim = Color(0xFF8B7CFA), addHvac = false, elevation = 1.1f)
    drawStripedParkingLot(rectPos(0.858f, 0.576f), rectSize(0.050f, 0.042f), stallsCount = 3, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2))
    drawParkedTrailerOnly(rectPos(0.814f, 0.662f), TravelDirection.SOUTH, Color(0xFFE2E8F0), isTanker = false, scale = scale * 0.60f)
    drawParkedTrailerOnly(rectPos(0.852f, 0.662f), TravelDirection.SOUTH, Color(0xFF38BDF8), isTanker = false, scale = scale * 0.60f)
    drawParkedTrailerOnly(rectPos(0.890f, 0.662f), TravelDirection.SOUTH, Color(0xFFCBD5E1), isTanker = true, scale = scale * 0.60f)

    // 9. URBAN FILLER BLOCKS & WATERFRONT PARKS (Contained strictly inside the 4-sided Perimeter Ring Boulevard)
    drawLandscapedPark(
        topLeft = rectPos(0.118f, 0.194f),
        size = rectSize(0.088f, 0.054f),
        scale = scale,
        treeOffsets = listOf(0.24f to 0.36f, 0.58f to 0.62f, 0.80f to 0.30f),
    )
    drawLandscapedPark(
        topLeft = rectPos(0.118f, 0.744f),
        size = rectSize(0.088f, 0.068f),
        scale = scale,
        treeOffsets = listOf(0.22f to 0.30f, 0.52f to 0.68f, 0.78f to 0.32f),
    )

    // East Commercial & Residential Blocks (safely west of East Ring Road 0.938)
    drawTexturedBuildingRoof(rectPos(0.788f, 0.232f), rectSize(0.070f, 0.056f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, elevation = 1.2f)
    drawTexturedBuildingRoof(rectPos(0.866f, 0.232f), rectSize(0.048f, 0.106f), Color(0xFF475569), RoofStyle.PITCHED_SLATE, scale, elevation = 1.1f)
    drawStripedParkingLot(rectPos(0.788f, 0.296f), rectSize(0.070f, 0.042f), stallsCount = 3, verticalStalls = true, scale = scale, parkedCarIndices = listOf(0, 2))

    // South Waterfront & Bid House Auction Yard (between 0.720 Ave & 0.810 South Ring Road)
    drawTexturedBuildingRoof(rectPos(0.272f, 0.740f), rectSize(0.072f, 0.050f), Color(0xFF4B5563), RoofStyle.PITCHED_SLATE, scale, elevation = 0.9f)
    drawTexturedBuildingRoof(rectPos(0.352f, 0.740f), rectSize(0.074f, 0.050f), Color(0xFF334155), RoofStyle.TAR_MEMBRANE, scale, hasSolarPanels = true)
    drawRoundRect(Color(0xFF212631), rectPos(0.554f, 0.740f), rectSize(0.164f, 0.050f), CornerRadius(5f * scale))
    drawTexturedBuildingRoof(rectPos(0.562f, 0.745f), rectSize(0.076f, 0.040f), Color(0xFF3A4252), RoofStyle.CORRUGATED_STEEL, scale, accentTrim = HighwayGold, elevation = 1.2f)
    drawParkedTractorCabOnly(rectPos(0.662f, 0.766f), TravelDirection.WEST, HighwayGold, scale * 0.56f)
    drawParkedTractorCabOnly(rectPos(0.696f, 0.766f), TravelDirection.WEST, Color(0xFF94A3B8), scale * 0.56f)
    drawTexturedBuildingRoof(rectPos(0.788f, 0.740f), rectSize(0.126f, 0.050f), Color(0xFF3E4756), RoofStyle.TAR_MEMBRANE, scale, elevation = 1.3f, hasSolarPanels = true)
}

private fun DrawScope.drawLhtIntersectionDeco(
    center: Offset,
    roadHalfW: Float,
    scale: Float,
) {
    drawRect(
        color = Color(0xFF212832),
        topLeft = Offset(center.x - roadHalfW, center.y - roadHalfW),
        size = Size(roadHalfW * 2f, roadHalfW * 2f),
    )

    val stripeColor = Color.White.copy(alpha = 0.28f)
    val stopColor = Color.White.copy(alpha = 0.66f)
    val cwDist = roadHalfW + 2.5f * scale
    val stopDist = roadHalfW + 7.5f * scale

    for (i in -2..2) {
        val off = i * 4.0f * scale
        drawRect(stripeColor, Offset(center.x + off - 1.1f * scale, center.y - cwDist - 4f * scale), Size(2.2f * scale, 4f * scale))
        drawRect(stripeColor, Offset(center.x + off - 1.1f * scale, center.y + cwDist), Size(2.2f * scale, 4f * scale))
        drawRect(stripeColor, Offset(center.x - cwDist - 4f * scale, center.y + off - 1.1f * scale), Size(4f * scale, 2.2f * scale))
        drawRect(stripeColor, Offset(center.x + cwDist, center.y + off - 1.1f * scale), Size(4f * scale, 2.2f * scale))
    }

    drawLine(stopColor, Offset(center.x - roadHalfW + 1.5f * scale, center.y + stopDist), Offset(center.x - 1.2f * scale, center.y + stopDist), 1.8f * scale)
    drawLine(stopColor, Offset(center.x + 1.2f * scale, center.y - stopDist), Offset(center.x + roadHalfW - 1.5f * scale, center.y - stopDist), 1.8f * scale)
    drawLine(stopColor, Offset(center.x - stopDist, center.y - roadHalfW + 1.5f * scale), Offset(center.x - stopDist, center.y - 1.2f * scale), 1.8f * scale)
    drawLine(stopColor, Offset(center.x + stopDist, center.y + 1.2f * scale), Offset(center.x + stopDist, center.y + roadHalfW - 1.5f * scale), 1.8f * scale)

    drawLaneArrow(Offset(center.x - roadHalfW * 0.5f, center.y + stopDist + 8.5f * scale), TravelDirection.NORTH, scale * 0.9f)
    drawLaneArrow(Offset(center.x + roadHalfW * 0.5f, center.y - stopDist - 8.5f * scale), TravelDirection.SOUTH, scale * 0.9f)
    drawLaneArrow(Offset(center.x - stopDist - 8.5f * scale, center.y - roadHalfW * 0.5f), TravelDirection.EAST, scale * 0.9f)
    drawLaneArrow(Offset(center.x + stopDist + 8.5f * scale, center.y + roadHalfW * 0.5f), TravelDirection.WEST, scale * 0.9f)
}

@Composable
private fun CityBuildingPin(
    building: CityBuilding,
    isSelected: Boolean,
    isHqHighlighted: Boolean,
    hqPulseAlpha: Float,
    showLabel: Boolean,
    onClick: () -> Unit,
) {
    val accent = isSelected || isHqHighlighted
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("city_pin_${building.type.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isHqHighlighted) Color(0xF2141C28) else Color(0xEB0B121B),
            border = BorderStroke(
                width = if (accent) 1.4.dp else 0.8.dp,
                color = if (accent) building.pinColor.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.14f),
            ),
            shadowElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp, end = if (showLabel) 9.dp else 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(building.pinColor.copy(alpha = if (isHqHighlighted) 0.95f else 0.22f))
                        .border(1.dp, building.pinColor.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = cityBuildingIcon(building.type),
                        contentDescription = building.name,
                        tint = if (isHqHighlighted) NightBase else building.pinColor,
                        modifier = Modifier.size(13.dp),
                    )
                }
                AnimatedVisibility(
                    visible = showLabel,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally(),
                ) {
                    Text(
                        text = building.name,
                        modifier = Modifier.padding(start = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.1.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (building.hasNotification) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF6B2C).copy(alpha = if (isHqHighlighted) 0.7f + 0.3f * hqPulseAlpha else 1f)),
                    )
                }
            }
        }

        // Stem pointing to the exact roof coordinate
        Canvas(modifier = Modifier.size(width = 8.dp, height = 6.dp)) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path, color = if (accent) building.pinColor else Color(0xFF3B4757))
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

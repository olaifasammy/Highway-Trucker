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
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.dashboard.HqBuilding
import com.example.ui.dashboard.HqBuildingType
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Layout plan (all normalized map coordinates). Heavy Garage is gone: Outside Garages is the
// single truck-parking yard. Buildings are positioned here, not by the HqBuilding data.
// ---------------------------------------------------------------------------------------------

private const val YARD_L = 0.050f
private const val YARD_T = 0.130f
private const val YARD_R = 0.800f
private const val YARD_B = 0.835f
private const val ARTERIAL_Y = 0.872f
private const val HIGHWAY_X = 0.905f
private const val GATE_IN_X = 0.385f
private const val GATE_OUT_X = 0.455f
private const val GATE_MID_X = 0.420f

// Lane centre lines (left-hand traffic).
private const val ART_E = 0.866f
private const val ART_W = 0.878f
private const val RS_E = 0.591f
private const val RS_W = 0.604f
private const val RN_E = 0.2955f
private const val RN_W = 0.3045f
private const val WEST_NB = 0.0625f
private const val WEST_SB = 0.0825f
private const val RC_NB = 0.5625f
private const val RC_SB = 0.5825f
private const val AISLE1_E = 0.3764f
private const val AISLE1_W = 0.3856f

private fun hqRectNorm(type: HqBuildingType): Rect? = when (type) {
    HqBuildingType.PARTS_WAREHOUSE -> Rect(0.095f, 0.150f, 0.430f, 0.262f)
    HqBuildingType.SERVICE_WORKSHOP -> Rect(0.465f, 0.150f, 0.765f, 0.262f)
    HqBuildingType.OUTSIDE_GARAGES -> Rect(0.095f, 0.325f, 0.550f, 0.565f)
    HqBuildingType.FUEL_WASH_BAY -> Rect(0.595f, 0.312f, 0.765f, 0.565f)
    HqBuildingType.COMPANY_OFFICE -> Rect(0.085f, 0.630f, 0.270f, 0.722f)
    HqBuildingType.DISPATCH_TERMINAL -> Rect(0.500f, 0.640f, 0.740f, 0.722f)
    HqBuildingType.HEAVY_GARAGE -> null // removed: merged into Outside Garages
}

private val HqGrass = Color(0xFF7FA46B)
private val HqGrassDark = Color(0xFF678F55)
private val HqAsphalt = Color(0xFF59616C)
private val HqAsphaltDark = Color(0xFF4B525C)
private val HqConcrete = Color(0xFFA9B1BA)
private val HqConcreteJoint = Color(0xFF7F8893)
private val HqPaintWhite = Color.White.copy(alpha = 0.80f)
private val HqPaintYellow = Color(0xFFF2BE2B)
private val HqCabColors = listOf(
    HighwayGold, ElectricCyan, Color(0xFFDC2626), Color(0xFF1D4ED8),
    Color(0xFFF1F5F9), Color(0xFF16A34A), Color(0xFFF79009),
)
private val HqTrailerColors = listOf(
    Color(0xFFF1F5F9), Color(0xFFD5DCE4), Color(0xFFCBD5E1),
    Color(0xFFE8EDF2), Color(0xFFB9C4D0), Color(0xFFDBEAFE),
)

private class HqGeo(val tl: Offset, val mapW: Float, val mapH: Float, val s: Float) {
    fun p(nx: Float, ny: Float) = Offset(tl.x + mapW * nx, tl.y + mapH * ny)
    fun sz(nw: Float, nh: Float) = Size(mapW * nw, mapH * nh)
    fun pr(r: Rect) = p(r.left, r.top)
    fun sr(r: Rect) = sz(r.width, r.height)
}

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

private data class HqYardVehicle(
    val route: Int,
    var progress: Float,
    val speedPerSec: Float,
    val kind: VehicleKind,
    val isTractorOnly: Boolean,
    val bodyColor: Color,
    val trailerColor: Color = Color(0xFFE2E8F0),
    val fadeEdges: Boolean = true,
)

/** Raw route centre lines. Routes 0,1,2,5,6 enter from the arterial, drive through the gate and leave again. */
private fun hqYardRoutes(): List<List<Offset>> {
    val bayAx = 0.102f + 0.0245f * 5.5f
    val bayBx = 0.102f + 0.0245f * 11.5f
    return listOf(
        // 0: full circuit around Outside Garages, then out through the exit lane
        listOf(
            Offset(0.03f, ART_E), Offset(GATE_IN_X, ART_E), Offset(GATE_IN_X, RS_W), Offset(WEST_NB, RS_W),
            Offset(WEST_NB, RN_E), Offset(RC_SB, RN_E), Offset(RC_SB, RS_W), Offset(GATE_OUT_X, RS_W),
            Offset(GATE_OUT_X, ART_E), Offset(0.83f, ART_E),
        ),
        // 1: straight through the first parking aisle
        listOf(
            Offset(0.03f, ART_E), Offset(GATE_IN_X, ART_E), Offset(GATE_IN_X, RS_W), Offset(WEST_NB, RS_W),
            Offset(WEST_NB, AISLE1_E), Offset(RC_SB, AISLE1_E), Offset(RC_SB, RS_W), Offset(GATE_OUT_X, RS_W),
            Offset(GATE_OUT_X, ART_E), Offset(0.83f, ART_E),
        ),
        // 2: staff car -> staff lot aisle -> south strip -> out
        listOf(
            Offset(0.03f, ART_E), Offset(GATE_IN_X, ART_E), Offset(GATE_IN_X, 0.7716f), Offset(0.092f, 0.7716f),
            Offset(0.092f, 0.815f), Offset(GATE_OUT_X, 0.815f), Offset(GATE_OUT_X, ART_E), Offset(0.83f, ART_E),
        ),
        // 3: rig pulls out of a bay in bank A and leaves the yard
        listOf(
            Offset(bayAx, 0.3515f), Offset(bayAx, AISLE1_E), Offset(RC_SB, AISLE1_E), Offset(RC_SB, RS_W),
            Offset(GATE_OUT_X, RS_W), Offset(GATE_OUT_X, ART_E), Offset(0.83f, ART_E),
        ),
        // 4: rig arrives and backs into a bay in bank B
        listOf(
            Offset(0.03f, ART_E), Offset(GATE_IN_X, ART_E), Offset(GATE_IN_X, RS_W), Offset(WEST_NB, RS_W),
            Offset(WEST_NB, AISLE1_E), Offset(bayBx, AISLE1_E), Offset(bayBx, 0.4105f),
        ),
        // 5: delivery to the Parts Warehouse docks
        listOf(
            Offset(0.03f, ART_E), Offset(GATE_IN_X, ART_E), Offset(GATE_IN_X, RS_E), Offset(RC_NB, RS_E),
            Offset(RC_NB, RN_W), Offset(0.22f, RN_W),
        ),
        // 6: visitor / driver car -> dispatch lot -> out
        listOf(
            Offset(0.03f, ART_E), Offset(GATE_IN_X, ART_E), Offset(GATE_IN_X, 0.826f), Offset(0.755f, 0.826f),
            Offset(0.755f, 0.7716f), Offset(0.50f, 0.7716f), Offset(0.49f, 0.7716f), Offset(0.49f, 0.815f),
            Offset(GATE_OUT_X, 0.815f), Offset(GATE_OUT_X, ART_E), Offset(0.83f, ART_E),
        ),
        // 7: yard spotter bobtail circling the block (closed loop)
        listOf(
            Offset(0.30f, RN_E), Offset(RC_SB, RN_E), Offset(RC_SB, RS_W), Offset(WEST_NB, RS_W),
            Offset(WEST_NB, RN_E), Offset(0.30f, RN_E),
        ),
    )
}

/** Rounds corners with small quadratic arcs. [aspect] = mapH / mapW so corners stay circular in pixels. */
private fun smoothRoute(points: List<Offset>, r: Float, aspect: Float): List<Offset> {
    if (points.size < 3) return points
    fun len(a: Offset, b: Offset) = hypot(b.x - a.x, (b.y - a.y) * aspect)
    val out = ArrayList<Offset>()
    out.add(points.first())
    for (i in 1 until points.lastIndex) {
        val a = points[i - 1]
        val b = points[i]
        val c = points[i + 1]
        val lIn = len(a, b)
        val lOut = len(b, c)
        val tIn = if (lIn > 1e-5f) minOf(r, lIn * 0.45f) / lIn else 0f
        val tOut = if (lOut > 1e-5f) minOf(r, lOut * 0.45f) / lOut else 0f
        val p1 = Offset(b.x + (a.x - b.x) * tIn, b.y + (a.y - b.y) * tIn)
        val p2 = Offset(b.x + (c.x - b.x) * tOut, b.y + (c.y - b.y) * tOut)
        for (k in 0..4) {
            val t = k / 4f
            val u = 1f - t
            out.add(
                Offset(
                    u * u * p1.x + 2f * u * t * b.x + t * t * p2.x,
                    u * u * p1.y + 2f * u * t * b.y + t * t * p2.y,
                ),
            )
        }
    }
    out.add(points.last())
    return out
}

/**
 * Aerial 2D trucking HQ compound. Static scenery lives on its own canvas and only redraws on
 * pan / zoom; water, vehicles, signals and selection halos live on animated layers.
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

    val visibleBuildings = remember(buildings) { buildings.filter { hqRectNorm(it.type) != null } }

    var signalPhase by remember { mutableStateOf(SignalPhase.EW_GREEN) }
    var frameTick by remember { mutableIntStateOf(0) }

    val roadVehicles = remember {
        mutableStateListOf(
            HqRoadVehicle(TravelDirection.NORTH, HIGHWAY_X, isHighway = true, laneIndex = 0, progress = 0.18f, speedPerSec = 0.023f, kind = VehicleKind.SEMI_TRUCK, bodyColor = HighwayGold, trailerColor = Color(0xFFE2E8F0)),
            HqRoadVehicle(TravelDirection.NORTH, HIGHWAY_X, isHighway = true, laneIndex = 1, progress = 0.64f, speedPerSec = 0.030f, kind = VehicleKind.SUV, bodyColor = Color(0xFF38BDF8)),
            HqRoadVehicle(TravelDirection.SOUTH, HIGHWAY_X, isHighway = true, laneIndex = 0, progress = 0.35f, speedPerSec = 0.022f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF0EA5E9), trailerColor = Color(0xFFCBD5E1)),
            HqRoadVehicle(TravelDirection.SOUTH, HIGHWAY_X, isHighway = true, laneIndex = 1, progress = 0.80f, speedPerSec = 0.029f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFFACC15)),

            HqRoadVehicle(TravelDirection.EAST, ARTERIAL_Y, isHighway = false, laneIndex = 0, progress = 0.16f, speedPerSec = 0.016f, kind = VehicleKind.SEMI_TRUCK, bodyColor = Color(0xFF17B26A), trailerColor = Color(0xFFF1F5F9)),
            HqRoadVehicle(TravelDirection.EAST, ARTERIAL_Y, isHighway = false, laneIndex = 0, progress = 0.62f, speedPerSec = 0.019f, kind = VehicleKind.SEDAN, bodyColor = Color(0xFFE2E8F0)),
            HqRoadVehicle(TravelDirection.WEST, ARTERIAL_Y, isHighway = false, laneIndex = 0, progress = 0.76f, speedPerSec = 0.017f, kind = VehicleKind.BUS, bodyColor = Color(0xFF0284C7)),
            HqRoadVehicle(TravelDirection.WEST, ARTERIAL_Y, isHighway = false, laneIndex = 0, progress = 0.28f, speedPerSec = 0.018f, kind = VehicleKind.SUV, bodyColor = Color(0xFFF87171)),
        )
    }

    val yardVehicles = remember {
        mutableStateListOf(
            HqYardVehicle(0, 0.10f, 0.0115f, VehicleKind.SEMI_TRUCK, false, ElectricCyan, Color(0xFFE8EDF2)),
            HqYardVehicle(0, 0.58f, 0.0105f, VehicleKind.SEMI_TRUCK, false, Color(0xFFDC2626), Color(0xFFD5DCE4)),
            HqYardVehicle(1, 0.30f, 0.0115f, VehicleKind.SEMI_TRUCK, false, HighwayGold, Color(0xFFF1F5F9)),
            HqYardVehicle(2, 0.22f, 0.020f, VehicleKind.SUV, false, Color(0xFF3B82F6)),
            HqYardVehicle(2, 0.70f, 0.019f, VehicleKind.SEDAN, false, Color(0xFFE2E8F0)),
            HqYardVehicle(3, 0.05f, 0.012f, VehicleKind.SEMI_TRUCK, false, Color(0xFF16A34A), Color(0xFFCBD5E1)),
            HqYardVehicle(4, 0.35f, 0.011f, VehicleKind.SEMI_TRUCK, false, HighwayGold, Color(0xFFE8EDF2)),
            HqYardVehicle(5, 0.50f, 0.011f, VehicleKind.SEMI_TRUCK, false, Color(0xFFF79009), Color(0xFFDBEAFE)),
            HqYardVehicle(6, 0.15f, 0.019f, VehicleKind.SEDAN, false, Color(0xFFFACC15)),
            HqYardVehicle(7, 0.40f, 0.020f, VehicleKind.SEMI_TRUCK, true, Color(0xFFF79009), fadeEdges = false),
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
                            TravelDirection.EAST -> v.progress in (GATE_MID_X - 0.055f)..(GATE_MID_X - 0.030f)
                            TravelDirection.WEST -> v.progress in (GATE_MID_X + 0.030f)..(GATE_MID_X + 0.055f)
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

                for (i in yardVehicles.indices) {
                    val yv = yardVehicles[i]
                    yv.progress = (yv.progress + yv.speedPerSec * dt) % 1.0f
                }

                frameTick++
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A526B))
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
        val aspect = worldH / worldW

        val routes = remember(aspect) { hqYardRoutes().map { smoothRoute(it, 0.022f, aspect) } }

        fun toScreen(nx: Float, ny: Float): Offset = Offset(
            x = (baseOriginX + nx * worldW) * scale + panOffset.x,
            y = (baseOriginY + ny * worldH) * scale + panOffset.y,
        )

        fun buildingRect(b: HqBuilding): Rect? {
            val n = hqRectNorm(b.type) ?: return null
            val a = toScreen(n.left, n.top)
            val c = toScreen(n.right, n.bottom)
            return Rect(a.x, a.y, c.x, c.y)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(visibleBuildings, scale, panOffset) {
                    detectTapGestures { tapOffset ->
                        val hit = visibleBuildings.firstOrNull { b ->
                            buildingRect(b)?.inflate(10f)?.contains(tapOffset) == true
                        }
                        if (hit != null) onBuildingClick(hit)
                    }
                },
        ) {
            // Layer 1: animated sea (only visible east of the sea wall)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRealisticWaterBackground(size.width, size.height, waterPhase, scale * dpBase)
            }

            // Layer 2: static scenery - redraws only when the camera moves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas
                val tl = toScreen(0f, 0f)
                val br = toScreen(1f, 1f)
                val g = HqGeo(tl, br.x - tl.x, br.y - tl.y, scale * dpBase)
                drawHqStaticScene(g, w, h)
            }

            // Layer 3: moving traffic, signals, selection halo, fog
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = frameTick
                if (tick < 0) return@Canvas
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas
                val uiScale = scale * dpBase
                val tl = toScreen(0f, 0f)
                val br = toScreen(1f, 1f)
                val g = HqGeo(tl, br.x - tl.x, br.y - tl.y, uiScale)
                val roadThick = 22f * uiScale
                val hwW = 46f * uiScale

                // Selection halo
                selectedBuilding?.let { sb ->
                    hqRectNorm(sb.type)?.let { n ->
                        val o = g.pr(n)
                        val sz = g.sr(n)
                        drawRoundRect(
                            color = sb.accentColor.copy(alpha = 0.55f + 0.45f * glowPulse),
                            topLeft = Offset(o.x - 2.5f * uiScale, o.y - 2.5f * uiScale),
                            size = Size(sz.width + 5f * uiScale, sz.height + 5f * uiScale),
                            cornerRadius = CornerRadius(6f * uiScale),
                            style = Stroke(width = 2.2f * uiScale),
                        )
                    }
                }

                // Gate junction signals
                drawIntersectionTrafficLights(g.p(GATE_MID_X, ARTERIAL_Y), roadThick * 0.54f, signalPhase, uiScale * 0.82f)

                // Yard traffic
                yardVehicles.forEach { yv ->
                    val pose = samplePolylinePose(routes[yv.route], yv.progress, aspect)
                    val screenPos = toScreen(pose.pos.x, pose.pos.y)
                    val edgeAlpha = if (!yv.fadeEdges) 1f else when {
                        yv.progress < 0.04f -> (yv.progress / 0.04f).coerceIn(0f, 1f)
                        yv.progress > 0.95f -> ((1f - yv.progress) / 0.05f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    rotate(degrees = pose.angleDeg, pivot = screenPos) {
                        if (yv.kind == VehicleKind.SEMI_TRUCK && yv.isTractorOnly) {
                            drawParkedTractorCabOnly(
                                center = screenPos,
                                direction = TravelDirection.EAST,
                                cabColor = yv.bodyColor.copy(alpha = edgeAlpha),
                                scale = uiScale * 0.76f,
                            )
                        } else {
                            drawRealisticVehicle(
                                center = screenPos,
                                direction = TravelDirection.EAST,
                                kind = yv.kind,
                                bodyColor = yv.bodyColor,
                                trailerColor = yv.trailerColor,
                                scale = uiScale * 0.72f,
                                alpha = edgeAlpha,
                            )
                        }
                    }
                }

                // Arterial + highway traffic
                roadVehicles.forEach { v ->
                    val laneOff = roadThick * 0.25f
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
                            TravelDirection.EAST -> Offset(pt.x, pt.y - laneOff)
                            TravelDirection.WEST -> Offset(pt.x, pt.y + laneOff)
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
                        if (v.progress < 0.08f) (v.progress / 0.08f).coerceIn(0f, 1f) else 1f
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

                // Soft fades under the HUD and nav bar
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0B1B28).copy(alpha = 0.62f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.14f,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, h * 0.14f),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, NightBase.copy(alpha = 0.70f), NightBase),
                        startY = h * 0.86f,
                        endY = h,
                    ),
                    topLeft = Offset(0f, h * 0.86f),
                    size = Size(w, h * 0.14f),
                )
            }

            // Labels: one pill per building, centred on its top edge
            visibleBuildings.forEach { building ->
                val n = hqRectNorm(building.type) ?: return@forEach
                val anchor = toScreen((n.left + n.right) / 2f, n.top)
                key(building.type) {
                    PositionedHqTag(
                        anchor = anchor,
                        building = building,
                        isSelected = selectedBuilding?.type == building.type,
                        onClick = { onBuildingClick(building) },
                    )
                }
            }
        }
    }
}

private data class WaypointPose(
    val pos: Offset,
    val angleDeg: Float,
)

/** Walks a normalized polyline at constant pixel speed. [aspect] = mapH / mapW. */
private fun samplePolylinePose(
    waypoints: List<Offset>,
    progress: Float,
    aspect: Float,
): WaypointPose {
    if (waypoints.size < 2) return WaypointPose(waypoints.firstOrNull() ?: Offset.Zero, 0f)
    val segLens = FloatArray(waypoints.size - 1)
    var totalLen = 0f
    for (i in 0 until waypoints.lastIndex) {
        val d = hypot(waypoints[i + 1].x - waypoints[i].x, (waypoints[i + 1].y - waypoints[i].y) * aspect)
        segLens[i] = d
        totalLen += d
    }
    if (totalLen <= 1e-5f) return WaypointPose(waypoints.first(), 0f)
    var target = progress.coerceIn(0f, 1f) * totalLen
    for (i in segLens.indices) {
        val seg = segLens[i]
        if (target <= seg || i == segLens.lastIndex) {
            val t = if (seg > 1e-5f) (target / seg).coerceIn(0f, 1f) else 0f
            val a = waypoints[i]
            val b = waypoints[i + 1]
            val p = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            val ang = (atan2(((b.y - a.y) * aspect).toDouble(), (b.x - a.x).toDouble()) * (180.0 / PI)).toFloat()
            return WaypointPose(p, ang)
        }
        target -= seg
    }
    return WaypointPose(waypoints.last(), 0f)
}

private fun hqRand(i: Int, salt: Int): Float {
    val v = sin(i * 12.9898 + salt * 78.233) * 43758.5453
    return (v - floor(v)).toFloat()
}

// ---------------------------------------------------------------------------------------------
// Static scene
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawHqStaticScene(g: HqGeo, w: Float, h: Float) {
    drawHqLandAndShore(g, w, h)
    drawHqNeighbors(g)
    drawHqYardGround(g)
    drawHqRoadMarkings(g)
    drawHqOutsideGarages(g)
    drawHqPartsWarehouse(g)
    drawHqServiceWorkshop(g)
    drawHqFuelAndWash(g)
    drawHqOffice(g)
    drawHqDispatch(g)
    drawHqCarLot(g, Rect(0.085f, 0.745f, 0.270f, 0.790f), seed = 3, includeBus = false)
    drawHqCarLot(g, Rect(0.500f, 0.745f, 0.740f, 0.790f), seed = 8, includeBus = true)
    drawHqGateComplex(g)
    drawHqArterialAndHighway(g, h)
    drawHqFenceAndTrees(g)
}

private fun DrawScope.drawHqLandAndShore(g: HqGeo, w: Float, h: Float) {
    val s = g.s
    val left = g.tl.x - g.mapW * 0.3f
    val landRight = g.p(0.835f, 0f).x
    drawRect(HqGrass, Offset(left, 0f), Size(landRight - left, h))
    for (i in 0 until 90) {
        val c = g.p(hqRand(i, 1) * 0.84f, -0.05f + hqRand(i, 2) * 1.1f)
        val rr = (14f + hqRand(i, 3) * 40f) * s
        val col = if (i % 2 == 0) Color(0xFF8DAE78) else Color(0xFF6C9259)
        drawOval(col.copy(alpha = 0.16f), Offset(c.x - rr, c.y - rr * 0.6f), Size(rr * 2f, rr * 1.2f))
    }
    // Sea wall and shallow water edge
    drawRect(Color(0xFFBFE9F2).copy(alpha = 0.35f), Offset(landRight + 3f * s, 0f), Size(9f * s, h))
    drawRect(Color(0xFF7B8591), Offset(landRight - 3f * s, 0f), Size(7f * s, h))
    drawRect(HqConcrete, Offset(landRight - 3f * s, 0f), Size(4f * s, h))
}

private fun DrawScope.drawHqNeighbors(g: HqGeo) {
    val s = g.s
    drawHqTreeBelt(g, 0.015f, 0.02f, 0.03f, 0.95f, vertical = true)
    // North sheds
    drawTexturedBuildingRoof(g.p(0.10f, 0.088f), g.sz(0.20f, 0.026f), Color(0xFF8C95A1), RoofStyle.CORRUGATED_STEEL, s, addHvac = false)
    drawTexturedBuildingRoof(g.p(0.34f, 0.088f), g.sz(0.17f, 0.026f), Color(0xFF9AA2AD), RoofStyle.TAR_MEMBRANE, s, addHvac = false)
    drawTexturedBuildingRoof(g.p(0.55f, 0.088f), g.sz(0.23f, 0.026f), Color(0xFF8A939F), RoofStyle.PITCHED_SLATE, s, addHvac = false)
    // South of the arterial
    drawTexturedBuildingRoof(g.p(0.08f, 0.912f), g.sz(0.17f, 0.045f), Color(0xFF8A939F), RoofStyle.PITCHED_SLATE, s)
    drawStripedParkingLot(g.p(0.27f, 0.912f), g.sz(0.14f, 0.045f), 5, true, s, listOf(0, 2, 4))
    drawTexturedBuildingRoof(g.p(0.43f, 0.912f), g.sz(0.19f, 0.045f), Color(0xFF9AA2AD), RoofStyle.TAR_MEMBRANE, s)
    drawTexturedBuildingRoof(g.p(0.64f, 0.912f), g.sz(0.18f, 0.045f), Color(0xFF8C95A1), RoofStyle.CORRUGATED_STEEL, s)
}

private fun DrawScope.drawHqTree(c: Offset, r: Float, s: Float) {
    drawCircle(Color.Black.copy(alpha = 0.26f), r * 1.05f, Offset(c.x + 2.2f * s, c.y + 2.8f * s))
    drawCircle(Color(0xFF2F6B3C), r, c)
    drawCircle(Color(0xFF3F8A4B), r * 0.78f, Offset(c.x - r * 0.16f, c.y - r * 0.14f))
    drawCircle(Color(0xFF5FAE63), r * 0.52f, Offset(c.x + r * 0.16f, c.y - r * 0.18f))
    drawCircle(Color(0xFFA6E3A1).copy(alpha = 0.35f), r * 0.28f, Offset(c.x - r * 0.2f, c.y - r * 0.26f))
}

private fun DrawScope.drawHqTreeBelt(g: HqGeo, fixed: Float, from: Float, step: Float, to: Float, vertical: Boolean) {
    var v = from
    var i = 0
    while (v < to) {
        val mult = 0.75f + hqRand(i, 41) * 0.45f
        val c = if (vertical) g.p(fixed, v) else g.p(v, fixed)
        drawHqTree(c, 6.4f * g.s * mult, g.s)
        v += step * (0.85f + hqRand(i, 42) * 0.4f)
        i++
    }
}

private fun DrawScope.drawHqSlab(g: HqGeo, r: Rect, jointPx: Float = 46f, base: Color = HqConcrete) {
    val o = g.pr(r)
    val sz = g.sr(r)
    val step = jointPx * g.s
    drawRect(base, o, sz)
    var x = o.x + step
    while (x < o.x + sz.width - 1f) {
        drawLine(HqConcreteJoint.copy(alpha = 0.32f), Offset(x, o.y), Offset(x, o.y + sz.height), 0.8f * g.s)
        x += step
    }
    var y = o.y + step
    while (y < o.y + sz.height - 1f) {
        drawLine(HqConcreteJoint.copy(alpha = 0.32f), Offset(o.x, y), Offset(o.x + sz.width, y), 0.8f * g.s)
        y += step
    }
    drawRect(HqConcreteJoint.copy(alpha = 0.55f), o, sz, style = Stroke(1.0f * g.s))
}

private fun DrawScope.drawHqDashed(a: Offset, b: Offset, color: Color, widthPx: Float, s: Float, on: Float = 9f, off: Float = 8f) {
    drawLine(color, a, b, widthPx * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(on * s, off * s), 0f))
}

private fun DrawScope.drawHqLightPole(c: Offset, s: Float) {
    drawLine(Color.Black.copy(alpha = 0.16f), c, Offset(c.x + 6f * s, c.y + 7.5f * s), 1.2f * s)
    drawCircle(Color.Black.copy(alpha = 0.22f), 2.2f * s, Offset(c.x + 3.2f * s, c.y + 4.0f * s))
    drawCircle(Color(0xFF6B7683), 1.6f * s, c)
    drawCircle(Color(0xFFE8EDF2), 0.9f * s, c)
}

private fun DrawScope.drawHqYardGround(g: HqGeo) {
    val s = g.s
    drawRoundRect(HqGrassDark, g.p(YARD_L, YARD_T), g.sz(YARD_R - YARD_L, YARD_B - YARD_T), CornerRadius(8f * s))
    drawRoundRect(
        HqAsphalt,
        g.p(YARD_L + 0.008f, YARD_T + 0.0035f),
        g.sz(YARD_R - YARD_L - 0.016f, YARD_B - YARD_T - 0.007f),
        CornerRadius(5f * s),
    )
    // Weathered patches and tyre wear
    for (i in 0 until 46) {
        val nx = YARD_L + 0.02f + hqRand(i, 11) * (YARD_R - YARD_L - 0.04f)
        val ny = YARD_T + 0.01f + hqRand(i, 12) * (YARD_B - YARD_T - 0.02f)
        val c = if (i % 3 == 0) Color.White else Color.Black
        drawRoundRect(
            c.copy(alpha = 0.035f + hqRand(i, 15) * 0.03f),
            g.p(nx, ny),
            Size((30f + hqRand(i, 13) * 110f) * s, (10f + hqRand(i, 14) * 34f) * s),
            CornerRadius(6f * s),
        )
    }
    // Concrete aprons
    drawHqSlab(g, Rect(0.095f, 0.262f, 0.765f, 0.292f))
    drawHqSlab(g, Rect(0.600f, 0.392f, 0.765f, 0.566f))
    drawHqSlab(g, Rect(0.085f, 0.722f, 0.270f, 0.745f), jointPx = 34f)
    drawHqSlab(g, Rect(0.500f, 0.722f, 0.740f, 0.745f), jointPx = 34f)
}

private fun DrawScope.drawHqRoadMarkings(g: HqGeo) {
    val s = g.s
    val white = Color.White.copy(alpha = 0.70f)
    drawHqDashed(g.p(0.0725f, 0.5975f), g.p(0.765f, 0.5975f), white, 1.1f, s)
    drawHqDashed(g.p(0.0725f, 0.300f), g.p(0.0725f, 0.5975f), white, 1.1f, s)
    drawHqDashed(g.p(0.0725f, 0.300f), g.p(0.5725f, 0.300f), white, 1.1f, s)
    drawHqDashed(g.p(0.5725f, 0.300f), g.p(0.5725f, 0.5975f), white, 1.1f, s)
    // Gate road lane edges
    listOf(0.365f, 0.475f).forEach { x ->
        drawLine(white, g.p(x, 0.745f), g.p(x, 0.835f), 1.2f * s)
    }
    drawLaneArrow(g.p(GATE_IN_X, 0.790f), TravelDirection.NORTH, s * 0.9f)
    drawLaneArrow(g.p(GATE_OUT_X, 0.790f), TravelDirection.SOUTH, s * 0.9f)
    drawLaneArrow(g.p(GATE_IN_X, 0.660f), TravelDirection.NORTH, s * 0.9f)
    drawLaneArrow(g.p(GATE_OUT_X, 0.660f), TravelDirection.SOUTH, s * 0.9f)
    drawLaneArrow(g.p(0.20f, RS_E), TravelDirection.EAST, s * 0.82f)
    drawLaneArrow(g.p(0.34f, RS_W), TravelDirection.WEST, s * 0.82f)
    drawLaneArrow(g.p(0.64f, RS_E), TravelDirection.EAST, s * 0.82f)
    drawLaneArrow(g.p(0.20f, RN_E), TravelDirection.EAST, s * 0.82f)
    drawLaneArrow(g.p(0.40f, RN_W), TravelDirection.WEST, s * 0.82f)
    drawLaneArrow(g.p(WEST_NB, 0.45f), TravelDirection.NORTH, s * 0.82f)
    drawLaneArrow(g.p(WEST_SB, 0.50f), TravelDirection.SOUTH, s * 0.82f)
    drawLaneArrow(g.p(RC_NB, 0.45f), TravelDirection.NORTH, s * 0.82f)
    drawLaneArrow(g.p(RC_SB, 0.50f), TravelDirection.SOUTH, s * 0.82f)
}

private fun DrawScope.drawHqBank(
    g: HqGeo,
    left: Float,
    right: Float,
    top: Float,
    bottom: Float,
    bays: Int,
    facing: TravelDirection,
    semis: List<Int>,
    trailers: List<Int>,
    cabs: List<Int>,
    seed: Int,
) {
    val s = g.s
    val bayW = (right - left) / bays
    val a = g.p(left, top)
    val b = g.p(right, bottom)
    for (i in 0..bays) {
        val x = g.p(left + bayW * i, 0f).x
        drawLine(HqPaintWhite.copy(alpha = 0.78f), Offset(x, a.y), Offset(x, b.y), 1.1f * s)
    }
    val backY = if (facing == TravelDirection.NORTH) a.y else b.y
    drawLine(Color(0xFF6B7480), Offset(a.x, backY), Offset(b.x, backY), 1.8f * s)
    val midY = (a.y + b.y) / 2f
    semis.forEachIndexed { k, i ->
        val cx = g.p(left + bayW * (i + 0.5f), 0f).x
        drawParkedSemiRig(
            Offset(cx, midY),
            facing,
            HqCabColors[(i + seed + k) % HqCabColors.size],
            HqTrailerColors[(i * 3 + seed) % HqTrailerColors.size],
            s * 0.72f,
        )
    }
    val tOff = 10.6f * s
    trailers.forEach { i ->
        val cx = g.p(left + bayW * (i + 0.5f), 0f).x
        val cy = if (facing == TravelDirection.NORTH) a.y + tOff else b.y - tOff
        drawParkedTrailerOnly(
            Offset(cx, cy),
            facing,
            HqTrailerColors[(i + seed) % HqTrailerColors.size],
            isTanker = i % 7 == 3,
            scale = s * 0.78f,
        )
    }
    cabs.forEach { i ->
        val cx = g.p(left + bayW * (i + 0.5f), 0f).x
        drawParkedTractorCabOnly(Offset(cx, midY), facing, HqCabColors[(i + seed) % HqCabColors.size], s * 0.76f)
    }
}

private fun DrawScope.drawHqOutsideGarages(g: HqGeo) {
    val s = g.s
    val pad = hqRectNorm(HqBuildingType.OUTSIDE_GARAGES)!!
    drawHqSlab(g, pad, jointPx = 54f, base = Color(0xFF9CA5AF))

    // Drive aisles
    listOf(Rect(pad.left, 0.367f, pad.right, 0.395f), Rect(pad.left, 0.478f, pad.right, 0.506f)).forEach { a ->
        drawRect(HqAsphaltDark, g.pr(a), g.sr(a))
        val cy = (a.top + a.bottom) / 2f
        drawHqDashed(g.p(a.left + 0.004f, cy), g.p(a.right - 0.004f, cy), Color.White.copy(alpha = 0.55f), 1.0f, s)
        drawLaneArrow(g.p(0.20f, cy - 0.005f), TravelDirection.EAST, s * 0.8f)
        drawLaneArrow(g.p(0.45f, cy + 0.005f), TravelDirection.WEST, s * 0.8f)
    }
    // Median with planting and light poles
    val median = Rect(pad.left, 0.426f, pad.right, 0.447f)
    drawRect(Color(0xFFB7BEC6), g.pr(median), g.sr(median))
    drawRect(HqGrassDark, g.p(median.left + 0.006f, median.top + 0.004f), g.sz(median.width - 0.012f, median.height - 0.008f))
    for (i in 0 until 7) {
        val c = g.p(median.left + 0.03f + i * 0.068f, (median.top + median.bottom) / 2f)
        drawHqTree(c, 4.2f * s, s)
        drawHqLightPole(Offset(c.x + 0.034f * g.mapW, c.y), s)
    }

    val left = 0.102f
    val right = 0.543f
    drawHqBank(g, left, right, 0.336f, 0.367f, 18, TravelDirection.NORTH, listOf(0, 3, 9, 14), listOf(2, 7, 11, 16), listOf(12), seed = 1)
    drawHqBank(g, left, right, 0.395f, 0.426f, 18, TravelDirection.SOUTH, listOf(1, 5, 13), listOf(3, 8, 10, 15, 17), listOf(6), seed = 2)
    drawHqBank(g, left, right, 0.447f, 0.478f, 18, TravelDirection.NORTH, listOf(2, 7, 12), listOf(0, 4, 9, 16), listOf(14), seed = 3)
    drawHqBank(g, left, right, 0.506f, 0.537f, 18, TravelDirection.SOUTH, listOf(0, 6, 10, 16), listOf(2, 5, 12, 15), listOf(8), seed = 4)

    // Perimeter curb and south walkway lamps
    drawRect(Color(0xFF6B7480), g.pr(pad), g.sr(pad), style = Stroke(1.6f * s))
    for (i in 0 until 6) drawHqLightPole(g.p(0.13f + i * 0.08f, 0.552f), s)
}

private fun DrawScope.drawHqPartsWarehouse(g: HqGeo) {
    val s = g.s
    val r = hqRectNorm(HqBuildingType.PARTS_WAREHOUSE)!!
    val o = g.pr(r)
    val sz = g.sr(r)
    drawTexturedBuildingRoof(o, sz, Color(0xFF8C95A3), RoofStyle.CORRUGATED_STEEL, s, accentTrim = Color(0xFF6E5BF7), addHvac = true, elevation = 1.4f)
    for (k in 0..2) {
        drawRect(
            Color(0xFFDDEEFF).copy(alpha = 0.42f),
            Offset(o.x + sz.width * 0.08f, o.y + sz.height * (0.22f + k * 0.22f)),
            Size(sz.width * 0.84f, 5f * s),
        )
    }
    val doors = 9
    val pitch = sz.width / doors
    val bottom = o.y + sz.height
    val occupied = listOf(0, 2, 3, 5, 7)
    for (i in 0 until doors) {
        val cx = o.x + pitch * (i + 0.5f)
        val dw = pitch * 0.56f
        drawRect(Color(0xFF29303A), Offset(cx - dw / 2f, bottom - 1.2f * s), Size(dw, 3.6f * s))
        drawLine(Color.White.copy(alpha = 0.55f), Offset(o.x + pitch * i, bottom + 3f * s), Offset(o.x + pitch * i, bottom + 30f * s), 1.0f * s)
        if (i in occupied) {
            val ty = bottom + 3.6f * s + 8.4f * s
            drawParkedTrailerOnly(Offset(cx, ty), TravelDirection.SOUTH, HqTrailerColors[(i * 2) % HqTrailerColors.size], isTanker = false, scale = s * 0.78f)
            if (i == 5) {
                drawParkedTractorCabOnly(Offset(cx, ty + 8.4f * s + 6.2f * s), TravelDirection.SOUTH, HighwayGold, s * 0.76f)
            }
        }
    }
    drawPalletStack(Offset(o.x + sz.width - 44f * s, bottom + 34f * s), Size(11f * s, 8f * s), s)
    drawPalletStack(Offset(o.x + sz.width - 30f * s, bottom + 34f * s), Size(11f * s, 8f * s), s, Color(0xFFB45309))
    drawYardDumpster(Offset(o.x + sz.width - 18f * s, bottom + 34f * s), s)
}

private fun DrawScope.drawHqServiceWorkshop(g: HqGeo) {
    val s = g.s
    val r = hqRectNorm(HqBuildingType.SERVICE_WORKSHOP)!!
    val o = g.pr(r)
    val sz = g.sr(r)
    drawTexturedBuildingRoof(o, sz, Color(0xFF9A9188), RoofStyle.CORRUGATED_STEEL, s, accentTrim = Color(0xFFF79009), elevation = 1.35f)
    for (k in 0..1) {
        drawRect(
            Color(0xFFDDEEFF).copy(alpha = 0.40f),
            Offset(o.x + sz.width * 0.10f, o.y + sz.height * (0.28f + k * 0.28f)),
            Size(sz.width * 0.80f, 5f * s),
        )
    }
    val bottom = o.y + sz.height
    val centers = listOf(0.20f, 0.50f, 0.80f).map { o.x + sz.width * it }
    centers.forEach { cx ->
        val dw = sz.width * 0.22f
        drawRect(Color(0xFF29303A), Offset(cx - dw / 2f, bottom - 1.2f * s), Size(dw, 4f * s))
        drawRect(Color(0xFFF79009), Offset(cx - dw / 2f, bottom - 2.2f * s), Size(dw, 1.4f * s))
    }
    val rigY = bottom + 4f * s + 12.4f * s
    drawParkedSemiRig(Offset(centers[0], rigY), TravelDirection.NORTH, Color(0xFFDC2626), Color(0xFFE8EDF2), s * 0.72f)
    drawParkedTractorCabOnly(Offset(centers[1], bottom + 4f * s + 4.6f * s), TravelDirection.NORTH, ElectricCyan, s * 0.76f)
    drawParkedSemiRig(Offset(centers[2], rigY), TravelDirection.NORTH, Color(0xFF1D4ED8), Color(0xFFD5DCE4), s * 0.72f)
    // Tyre stacks, drums and a skip on the east side
    drawYardDumpster(Offset(o.x + sz.width - 16f * s, bottom + 10f * s), s, Color(0xFF1D4ED8))
    drawPalletStack(Offset(o.x + sz.width - 30f * s, bottom + 10f * s), Size(10f * s, 8f * s), s, Color(0xFF374151))
    drawPalletStack(Offset(o.x + sz.width - 30f * s, bottom + 22f * s), Size(10f * s, 8f * s), s, Color(0xFFD97706))
}

private fun DrawScope.drawHqFuelAndWash(g: HqGeo) {
    val s = g.s
    // Bunded tank farm
    val berm = Rect(0.600f, 0.318f, 0.760f, 0.388f)
    drawRect(Color(0xFFB4BCC4), g.pr(berm), g.sr(berm))
    drawRect(Color(0xFF6B7480), g.pr(berm), g.sr(berm), style = Stroke(2f * s))
    listOf(0.630f, 0.678f, 0.726f).forEach { tx ->
        drawBulkFuelTank(g.p(tx, 0.347f), 6.6f * s, s)
    }
    drawLine(Color(0xFF64748B), g.p(0.630f, 0.372f), g.p(0.726f, 0.372f), 1.6f * s)
    drawRect(Color(0xFF334155), g.p(0.664f, 0.376f), g.sz(0.028f, 0.008f))

    // Truck wash
    val wash = Rect(0.610f, 0.402f, 0.750f, 0.466f)
    val wo = g.pr(wash)
    val wsz = g.sr(wash)
    drawTexturedBuildingRoof(wo, wsz, Color(0xFF8791A0), RoofStyle.TAR_MEMBRANE, s, accentTrim = Color(0xFF38BDF8), elevation = 1.2f)
    val wBottom = wo.y + wsz.height
    listOf(0.27f, 0.73f).forEach { f ->
        val cx = wo.x + wsz.width * f
        drawRect(Color(0xFF1F2933), Offset(cx - 14f * s, wBottom - 1.2f * s), Size(28f * s, 4f * s))
        drawRect(Color(0xFF38BDF8).copy(alpha = 0.7f), Offset(cx - 14f * s, wBottom - 2.2f * s), Size(28f * s, 1.2f * s))
    }
    drawParkedSemiRig(Offset(wo.x + wsz.width * 0.27f, wBottom + 4f * s + 12.4f * s), TravelDirection.NORTH, Color(0xFF16A34A), Color(0xFFF1F5F9), s * 0.72f)

    // Fuel islands, rigs, then a translucent canopy over them
    val canopy = Rect(0.610f, 0.488f, 0.750f, 0.552f)
    val co = g.pr(canopy)
    val csz = g.sr(canopy)
    listOf(0.640f, 0.680f, 0.720f).forEach { ix ->
        val c = g.p(ix, 0f).x
        drawRoundRect(Color(0xFFC3CAD2), Offset(c - 4f * s, co.y + 6f * s), Size(8f * s, csz.height - 12f * s), CornerRadius(2f * s))
        drawRect(Color(0xFF334155), Offset(c - 2f * s, co.y + 14f * s), Size(4f * s, 5f * s))
        drawRect(Color(0xFF16A34A), Offset(c - 1.2f * s, co.y + 15f * s), Size(2.4f * s, 2.4f * s))
        drawRect(Color(0xFF334155), Offset(c - 2f * s, co.y + csz.height - 21f * s), Size(4f * s, 5f * s))
    }
    drawParkedSemiRig(g.p(0.660f, 0.520f), TravelDirection.NORTH, HighwayGold, Color(0xFFE8EDF2), s * 0.72f)
    drawParkedSemiRig(g.p(0.700f, 0.520f), TravelDirection.NORTH, Color(0xFFF79009), Color(0xFFD5DCE4), s * 0.72f)
    drawRoundRect(Color(0xFF0F172A).copy(alpha = 0.18f), Offset(co.x + 2.2f * s, co.y + 2.8f * s), csz, CornerRadius(2.2f * s))
    drawRoundRect(Color(0xFFF1F5F9).copy(alpha = 0.55f), co, csz, CornerRadius(2.2f * s))
    drawRoundRect(Color(0xFFEA580C), co, csz, CornerRadius(2.2f * s), style = Stroke(1.5f * s))
    for (i in 1..3) {
        val x = co.x + csz.width * i / 4f
        drawLine(Color(0xFF94A3B8).copy(alpha = 0.55f), Offset(x, co.y), Offset(x, co.y + csz.height), 0.9f * s)
    }
    listOf(co.x + 3f * s, co.x + csz.width - 3f * s).forEach { px ->
        drawCircle(Color(0xFF64748B), 1.6f * s, Offset(px, co.y + 3f * s))
        drawCircle(Color(0xFF64748B), 1.6f * s, Offset(px, co.y + csz.height - 3f * s))
    }
}

private fun DrawScope.drawHqOffice(g: HqGeo) {
    val s = g.s
    val r = hqRectNorm(HqBuildingType.COMPANY_OFFICE)!!
    val o = g.pr(r)
    val sz = g.sr(r)
    drawTexturedBuildingRoof(o, sz, Color(0xFF6B7D93), RoofStyle.GLASS_ATRIUM, s, accentTrim = ElectricCyan, elevation = 1.35f)
    val atTl = Offset(o.x + sz.width * 0.30f, o.y + sz.height * 0.26f)
    val atSz = Size(sz.width * 0.40f, sz.height * 0.48f)
    drawRoundRect(Color(0xFFBFE6F5).copy(alpha = 0.50f), atTl, atSz, CornerRadius(2.5f * s))
    drawRoundRect(Color.White.copy(alpha = 0.50f), atTl, atSz, CornerRadius(2.5f * s), style = Stroke(1f * s))
    val cw = sz.width * 0.22f
    drawCanopyStructure(Offset(o.x + sz.width * 0.5f - cw / 2f, o.y + sz.height + 2.5f * s), Size(cw, 5.5f * s), s, Color(0xFFE9EEF3), ElectricCyan)
    for (i in 0..2) {
        drawCourtyardPlanter(Offset(o.x + sz.width * (0.06f + i * 0.34f), o.y + sz.height + 11f * s), Size(18f * s, 6f * s), s)
    }
}

private fun DrawScope.drawHqDispatch(g: HqGeo) {
    val s = g.s
    val r = hqRectNorm(HqBuildingType.DISPATCH_TERMINAL)!!
    val o = g.pr(r)
    val sz = g.sr(r)
    drawTexturedBuildingRoof(o, sz, Color(0xFF7D8A9C), RoofStyle.TAR_MEMBRANE, s, accentTrim = Color(0xFF38BDF8), elevation = 1.25f)
    drawRoundRect(
        Color(0xFF9FD7F0).copy(alpha = 0.45f),
        Offset(o.x + sz.width * 0.12f, o.y + sz.height * 0.28f),
        Size(sz.width * 0.52f, sz.height * 0.30f),
        CornerRadius(2.5f * s),
    )
    val dish = Offset(o.x + sz.width * 0.82f, o.y + sz.height * 0.40f)
    drawCircle(Color.Black.copy(alpha = 0.22f), 4.2f * s, Offset(dish.x + 2.4f * s, dish.y + 3f * s))
    drawCircle(Color(0xFFCBD5E1), 4.2f * s, dish)
    drawCircle(Color(0xFF38BDF8), 1.8f * s, dish)
}

private fun DrawScope.drawHqCarLot(g: HqGeo, r: Rect, seed: Int, includeBus: Boolean) {
    val s = g.s
    val o = g.pr(r)
    val sz = g.sr(r)
    drawRoundRect(Color(0xFF4F5762), o, sz, CornerRadius(2.5f * s))
    drawRoundRect(Color(0xFF8F98A3), o, sz, CornerRadius(2.5f * s), style = Stroke(1.2f * s))
    val stallW = 11f * s
    val count = (sz.width / stallW).toInt().coerceAtLeast(2)
    val step = sz.width / count
    val bankH = minOf(11f * s, sz.height * 0.30f)
    val palette = listOf(Color(0xFFE2E8F0), Color(0xFF60A5FA), Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFF94A3B8))
    for (i in 0..count) {
        val x = o.x + step * i
        drawLine(HqPaintWhite.copy(alpha = 0.62f), Offset(x, o.y), Offset(x, o.y + bankH), 1f * s)
        drawLine(HqPaintWhite.copy(alpha = 0.62f), Offset(x, o.y + sz.height - bankH), Offset(x, o.y + sz.height), 1f * s)
    }
    for (i in 0 until count) {
        val cx = o.x + step * (i + 0.5f)
        if (hqRand(i, seed) > 0.42f) {
            drawRealisticVehicle(
                Offset(cx, o.y + bankH / 2f), TravelDirection.NORTH,
                if (i % 2 == 0) VehicleKind.SEDAN else VehicleKind.SUV,
                palette[(i + seed) % palette.size], scale = s * 0.62f, alpha = 0.95f,
            )
        }
        if (hqRand(i, seed + 50) > 0.50f) {
            if (includeBus && i == count - 2) {
                drawRealisticVehicle(Offset(cx, o.y + sz.height - bankH / 2f), TravelDirection.SOUTH, VehicleKind.BUS, Color(0xFF0284C7), scale = s * 0.50f, alpha = 0.95f)
            } else {
                drawRealisticVehicle(
                    Offset(cx, o.y + sz.height - bankH / 2f), TravelDirection.SOUTH,
                    if (i % 3 == 0) VehicleKind.SUV else VehicleKind.SEDAN,
                    palette[(i * 2 + seed) % palette.size], scale = s * 0.62f, alpha = 0.95f,
                )
            }
        }
    }
}

private fun DrawScope.drawHqGateComplex(g: HqGeo) {
    val s = g.s
    // Driveway out to the arterial
    drawRect(HqAsphalt, g.p(0.365f, 0.830f), g.sz(0.110f, 0.034f))
    // Centre island with booth
    val island = Rect(0.405f, 0.628f, 0.435f, 0.760f)
    drawRect(HqConcrete, g.pr(island), g.sr(island))
    drawRect(HqPaintYellow.copy(alpha = 0.85f), g.pr(island), g.sr(island), style = Stroke(1.2f * s))
    // Weighbridge deck on the inbound lane
    val deck = Rect(0.368f, 0.640f, 0.402f, 0.692f)
    drawRect(Color(0xFF8B95A0), g.pr(deck), g.sr(deck))
    drawRect(HqPaintYellow.copy(alpha = 0.85f), g.pr(deck), g.sr(deck), style = Stroke(1.3f * s))
    for (i in 1..5) {
        val y = g.p(0f, deck.top + deck.height * i / 6f).y
        drawLine(Color.Black.copy(alpha = 0.28f), Offset(g.p(deck.left, 0f).x, y), Offset(g.p(deck.right, 0f).x, y), 0.9f * s)
    }
    // Stop bars
    drawLine(Color.White, g.p(0.368f, 0.730f), g.p(0.402f, 0.730f), 2.2f * s)
    drawLine(Color.White, g.p(0.438f, 0.696f), g.p(0.472f, 0.696f), 2.2f * s)
    // Gate canopy over both lanes
    val canopy = Rect(0.355f, 0.700f, 0.485f, 0.722f)
    drawRoundRect(Color(0xFF0F172A).copy(alpha = 0.20f), g.p(canopy.left, canopy.top) + Offset(2.4f * s, 3f * s), g.sr(canopy), CornerRadius(2f * s))
    drawRoundRect(Color(0xFFD7DCE2).copy(alpha = 0.80f), g.pr(canopy), g.sr(canopy), CornerRadius(2f * s))
    drawRoundRect(Color(0xFF64748B), g.pr(canopy), g.sr(canopy), CornerRadius(2f * s), style = Stroke(1.2f * s))
    // Booth
    val booth = Rect(0.409f, 0.703f, 0.431f, 0.719f)
    drawRoundRect(Color(0xFF4B5563), g.pr(booth), g.sr(booth), CornerRadius(2f * s))
    drawRect(Color(0xFF9FD7F0), g.p(booth.left + 0.003f, booth.top + 0.003f), g.sz(booth.width - 0.006f, 0.004f))
    // Raised barrier arms
    drawLine(Color(0xFFDC2626), g.p(0.405f, 0.704f), g.p(0.405f, 0.676f), 2.2f * s)
    drawLine(Color.White.copy(alpha = 0.9f), g.p(0.405f, 0.704f), g.p(0.405f, 0.676f), 1.1f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * s, 4f * s), 0f))
    drawLine(Color(0xFFDC2626), g.p(0.435f, 0.718f), g.p(0.435f, 0.746f), 2.2f * s)
    drawLine(Color.White.copy(alpha = 0.9f), g.p(0.435f, 0.718f), g.p(0.435f, 0.746f), 1.1f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * s, 4f * s), 0f))
    // Bollards at island ends
    listOf(0.632f, 0.756f).forEach { y -> drawCircle(Color(0xFFEAB308), 1.5f * s, g.p(GATE_MID_X, y)) }
}

private fun DrawScope.drawHqArterialAndHighway(g: HqGeo, h: Float) {
    val s = g.s
    val roadThick = 22f * s
    val hwW = 46f * s
    val roadY = g.p(0f, ARTERIAL_Y).y
    val hwX = g.p(HIGHWAY_X, 0f).x
    val sidewalk = roadThick + 8f * s
    val roadEndX = hwX - hwW * 0.48f
    val roadStartX = g.tl.x - g.mapW * 0.3f

    drawRect(Color(0xFFB9BFC6), Offset(roadStartX, roadY - sidewalk / 2f), Size(roadEndX - roadStartX, sidewalk))
    drawRect(Color(0xFF454C57), Offset(roadStartX, roadY - roadThick / 2f), Size(roadEndX - roadStartX, roadThick))
    drawLine(HqPaintYellow.copy(alpha = 0.9f), Offset(roadStartX, roadY - 0.9f * s), Offset(roadEndX, roadY - 0.9f * s), 1.0f * s)
    drawLine(HqPaintYellow.copy(alpha = 0.9f), Offset(roadStartX, roadY + 0.9f * s), Offset(roadEndX, roadY + 0.9f * s), 1.0f * s)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(roadStartX, roadY - roadThick / 2f + 1.6f * s), Offset(roadEndX, roadY - roadThick / 2f + 1.6f * s), 0.9f * s)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(roadStartX, roadY + roadThick / 2f - 1.6f * s), Offset(roadEndX, roadY + roadThick / 2f - 1.6f * s), 0.9f * s)

    // Interstate on a bridge over the sea
    drawRect(Color(0xFF0F172A).copy(alpha = 0.28f), Offset(hwX - hwW * 0.50f + 4f * s, 0f), Size(hwW * 1.12f, h))
    drawRect(Color(0xFFB4BBC4), Offset(hwX - hwW * 0.56f, 0f), Size(hwW * 1.12f, h))
    drawRect(Color(0xFF3F4650), Offset(hwX - hwW * 0.50f, 0f), Size(hwW, h))
    drawRect(Color(0xFF8B95A0), Offset(hwX - 1.6f * s, 0f), Size(3.2f * s, h))
    drawLine(HqPaintYellow.copy(alpha = 0.9f), Offset(hwX - 2.3f * s, 0f), Offset(hwX - 2.3f * s, h), 1.0f * s)
    drawLine(HqPaintYellow.copy(alpha = 0.9f), Offset(hwX + 2.3f * s, 0f), Offset(hwX + 2.3f * s, h), 1.0f * s)
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f * s, 10f * s), 0f)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(hwX - hwW * 0.25f, 0f), Offset(hwX - hwW * 0.25f, h), 1.0f * s, pathEffect = dash)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(hwX + hwW * 0.25f, 0f), Offset(hwX + hwW * 0.25f, h), 1.0f * s, pathEffect = dash)
    // Arterial merges into the highway
    drawRect(Color(0xFF454C57), Offset(roadEndX - 8f * s, roadY - roadThick / 2f), Size(14f * s, roadThick))
}

private fun DrawScope.drawHqFenceAndTrees(g: HqGeo) {
    val s = g.s
    val fenceC = Color(0xFF59626E)
    val chain = Color.White.copy(alpha = 0.35f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(3f * s, 3f * s), 0f)
    fun seg(a: Offset, b: Offset) {
        drawLine(fenceC, a, b, 1.7f * s, cap = StrokeCap.Round)
        drawLine(chain, a, b, 0.6f * s, pathEffect = dash)
    }
    fun posts(a: Offset, b: Offset) {
        val len = hypot(b.x - a.x, b.y - a.y)
        val n = (len / (30f * s)).toInt().coerceAtLeast(1)
        for (i in 0..n) {
            val t = i / n.toFloat()
            drawCircle(Color(0xFF3F4752), 1.4f * s, Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
        }
    }
    val segs = listOf(
        g.p(YARD_L, YARD_T) to g.p(YARD_R, YARD_T),
        g.p(YARD_L, YARD_T) to g.p(YARD_L, YARD_B),
        g.p(YARD_R, YARD_T) to g.p(YARD_R, YARD_B),
        g.p(YARD_L, YARD_B) to g.p(0.365f, YARD_B),
        g.p(0.475f, YARD_B) to g.p(YARD_R, YARD_B),
    )
    segs.forEach { (a, b) -> seg(a, b); posts(a, b) }
    // Gate posts
    listOf(0.365f, 0.475f).forEach { x ->
        val c = g.p(x, YARD_B)
        drawRect(Color(0xFF3F4752), Offset(c.x - 2.2f * s, c.y - 2.2f * s), Size(4.4f * s, 4.4f * s))
    }

    // Tree belts: inside the fence line, outside the west edge, along the arterial verge
    var y = 0.17f
    var i = 0
    while (y < 0.82f) {
        val m = 0.7f + hqRand(i, 31) * 0.35f
        drawHqTree(g.p(0.0575f, y), 6.0f * s * m, s)
        drawHqTree(g.p(0.7925f, y), 6.0f * s * (0.7f + hqRand(i, 32) * 0.35f), s)
        y += 0.047f
        i++
    }
    var x = 0.09f
    while (x < 0.78f) {
        val m = 0.7f + hqRand(i, 33) * 0.35f
        drawHqTree(g.p(x, 0.1345f), 6.0f * s * m, s)
        if (x < 0.34f || x > 0.50f) drawHqTree(g.p(x, 0.8295f), 6.0f * s * m, s)
        x += 0.055f
        i++
    }
    drawHqTreeBelt(g, 0.020f, 0.10f, 0.045f, 0.95f, vertical = true)
    drawHqTreeBelt(g, 0.893f, 0.10f, 0.05f, 0.85f, vertical = true)
}

// ---------------------------------------------------------------------------------------------
// Labels
// ---------------------------------------------------------------------------------------------

@Composable
private fun PositionedHqTag(
    anchor: Offset,
    building: HqBuilding,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (anchor.x - size.width / 2f).roundToInt(),
                    y = (anchor.y - size.height / 2f).roundToInt(),
                )
            }
            .onSizeChanged { size = it }
            .alpha(if (size == IntSize.Zero) 0f else 1f),
    ) {
        HqBuildingTagPill(building = building, isSelected = isSelected, onClick = onClick)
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
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("hq_building_${building.type.name.lowercase()}"),
        shape = RoundedCornerShape(50),
        color = if (isSelected) Color(0xF0182230) else Color(0xE611161E),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) building.accentColor else Color(0xFF3A4554),
        ),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(building.accentColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = hqBuildingIcon(building.type),
                    contentDescription = building.name,
                    tint = building.accentColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = building.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 0.15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = TextPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun hqBuildingIcon(type: HqBuildingType): ImageVector = when (type) {
    HqBuildingType.COMPANY_OFFICE -> Icons.Rounded.Business
    HqBuildingType.DISPATCH_TERMINAL -> Icons.Rounded.Sensors
    HqBuildingType.OUTSIDE_GARAGES -> Icons.Rounded.LocalShipping
    HqBuildingType.HEAVY_GARAGE -> Icons.Rounded.Garage
    HqBuildingType.SERVICE_WORKSHOP -> Icons.Rounded.Build
    HqBuildingType.PARTS_WAREHOUSE -> Icons.Rounded.Inventory2
    HqBuildingType.FUEL_WASH_BAY -> Icons.Rounded.LocalGasStation
}

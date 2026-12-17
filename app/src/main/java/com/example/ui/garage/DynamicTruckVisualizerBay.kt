package com.example.ui.garage

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.PillBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Playrion-grade dynamic 2D truck showroom & mechanical engineering bay.
 *
 * Strictly locks sprite box width/height to the bitmap's exact [aspectRatio] so Canvas
 * hardware coordinates map 1:1 onto the truck across all screen widths and truck models.
 */
@Composable
internal fun DynamicTruckVisualizerBay(
    truckName: String,
    @DrawableRes drawableRes: Int,
    chassisType: TruckChassisType,
    aspectRatio: Float,
    cabWallRatio: Float,
    livery: VehicleLivery,
    tuningTier: TruckTuningTier,
    horsepower: Int,
    enginePowerBars: Int, // 1..3
    fuelTankGal: Int,
    fuelFillPercent: Int,
    axleConfig: AxleConfiguration,
    sleeperPackage: SleeperPackage,
    cablingPackage: CablingPackage,
    hasAeroSkirts: Boolean = sleeperPackage == SleeperPackage.HIGH_AERO,
    engineHealthPct: Int = 100,
    tireAxleHealthPct: Int = 100,
    cablingHealthPct: Int = 100,
    partHealths: Map<TruckPartType, Int> = emptyMap(),
    showHealthTint: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var cutawayMode by remember { mutableStateOf(false) }
    val spriteAlpha by animateFloatAsState(
        targetValue = if (cutawayMode) 0.28f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "truck_cutaway_alpha",
    )
    val spec = remember(chassisType) { chassisType.visualSpec() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dynamic_truck_visualizer_bay"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF151E2B), Color(0xFF10151E), Color(0xFF0A0D13)),
                    ),
                ),
        ) {
            val bayW = maxWidth
            val maxBoxW = minOf(bayW * 0.80f, 286.dp)
            val maxBoxH = 110.dp
            // Exact aspect-locked dimensions: zero horizontal or vertical letterboxing
            val imgH = minOf(maxBoxH, maxBoxW / aspectRatio)
            val imgW = imgH * aspectRatio

            // 1. Studio Showroom Backdrop & Asphalt Apron
            Canvas(modifier = Modifier.fillMaxSize()) {
                val floorY = size.height - 18.dp.toPx()

                if (cutawayMode) {
                    val step = 16.dp.toPx()
                    var gx = step
                    while (gx < size.width) {
                        drawLine(
                            color = ElectricCyan.copy(alpha = 0.08f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, floorY),
                            strokeWidth = 0.7.dp.toPx(),
                        )
                        gx += step
                    }
                    var gy = step
                    while (gy < floorY) {
                        drawLine(
                            color = ElectricCyan.copy(alpha = 0.08f),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 0.7.dp.toPx(),
                        )
                        gy += step
                    }
                }

                // Overhead studio softbox spotlight matched to truck livery
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            livery.accentColor.copy(alpha = if (cutawayMode) 0.10f else 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.54f, size.height * 0.42f),
                        radius = size.width * 0.50f,
                    ),
                    center = Offset(size.width * 0.54f, size.height * 0.42f),
                    radius = size.width * 0.50f,
                )

                // Dark epoxy workshop floor pad + yellow safety bay stripe
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF141A24), Color(0xFF0A0D12)),
                        startY = floorY,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, floorY),
                    size = Size(size.width, size.height - floorY),
                )
                drawLine(
                    color = Color(0xFF334155),
                    start = Offset(8.dp.toPx(), floorY),
                    end = Offset(size.width - 8.dp.toPx(), floorY),
                    strokeWidth = 1.4.dp.toPx(),
                )
                drawLine(
                    color = HighwayGold.copy(alpha = 0.34f),
                    start = Offset(14.dp.toPx(), floorY + 7.dp.toPx()),
                    end = Offset(size.width - 14.dp.toPx(), floorY + 7.dp.toPx()),
                    strokeWidth = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                )

                // Ground contact under-chassis elliptical shadow aligned 1:1 to exact truckWpx
                val truckWpx = imgW.toPx()
                val truckLeft = (size.width - truckWpx) / 2f
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(size.width * 0.5f, floorY + 1.dp.toPx()),
                        radius = truckWpx * 0.52f,
                    ),
                    topLeft = Offset(truckLeft - 6.dp.toPx(), floorY - 3.dp.toPx()),
                    size = Size(truckWpx + 12.dp.toPx(), 10.dp.toPx()),
                )
            }

            // 2. Calibrated Real Truck Silhouette with Metallic Fleet Coat
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = truckName,
                contentScale = ContentScale.FillBounds,
                colorFilter = livery.toColorFilter(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .size(width = imgW, height = imgH)
                    .alpha(spriteAlpha),
            )

            // 3. Integrated Exterior Truck Hardware OR Mechanical Cutaway X-Ray
            Canvas(modifier = Modifier.fillMaxSize()) {
                val floorY = size.height - 18.dp.toPx()
                val truckWpx = imgW.toPx()
                val truckHpx = imgH.toPx()
                val truckLeft = (size.width - truckWpx) / 2f
                val truckTop = floorY - truckHpx

                fun partColor(part: TruckPartType, fallbackHealth: Int = 100): Color {
                    val h = partHealths[part] ?: fallbackHealth
                    return when {
                        h < 75 -> Color(0xFFF87171)
                        h < 88 -> HighwayGold
                        else -> Color(0xFF34D399)
                    }
                }

                if (cutawayMode) {
                    drawMechanicalCutaway(
                        spec = spec,
                        truckLeft = truckLeft,
                        truckTop = truckTop,
                        truckW = truckWpx,
                        truckH = truckHpx,
                        floorY = floorY,
                        axleConfig = axleConfig,
                        cablingPackage = cablingPackage,
                        enginePowerBars = enginePowerBars,
                        showHealthTint = showHealthTint,
                        partColorFor = { part ->
                            val fallback = when (part.zone) {
                                TruckPartZone.POWERTRAIN -> engineHealthPct
                                TruckPartZone.CHASSIS_RUNNING -> tireAxleHealthPct
                                TruckPartZone.TANKS_CABLING -> cablingHealthPct
                            }
                            partColor(part, fallback)
                        },
                    )
                    return@Canvas
                }

                // --- EXTERIOR HARDWARE MODE ---

                // A. Chrome Vertical Exhaust Stack upgrade for Stage 2 / Stage 3 powertrains
                if (enginePowerBars >= 2) {
                    drawChromeExhaustStack(
                        spec = spec,
                        truckLeft = truckLeft,
                        truckTop = truckTop,
                        truckW = truckWpx,
                        truckH = truckHpx,
                        stage = enginePowerBars,
                    )
                }

                // B. Body-Matched Roof Aero Deflector & Composite Chassis Side Skirts
                if (hasAeroSkirts || sleeperPackage == SleeperPackage.HIGH_AERO) {
                    drawAeroFairingAndSkirts(
                        spec = spec,
                        truckLeft = truckLeft,
                        truckTop = truckTop,
                        truckW = truckWpx,
                        truckH = truckHpx,
                        coatColor = livery.bodyCoatColor,
                    )
                }

                // C. Brushed-Aluminum Saddle Fuel Tank (open frame) OR Flushed Skirt Gauge (full-skirted)
                val tankL = truckLeft + truckWpx * spec.tankStartX
                val tankR = truckLeft + truckWpx * spec.tankEndX
                val tankT = truckTop + truckHpx * spec.tankTopYRatio
                val tankH = (truckHpx * spec.tankHeightRatio).coerceIn(10.dp.toPx(), 17.dp.toPx())
                val tankHealthAccent = if (showHealthTint) {
                    partColor(TruckPartType.FUEL_TANKS_LINES, 100)
                } else {
                    null
                }
                drawBrushedSaddleTank(
                    left = tankL,
                    right = tankR,
                    top = tankT,
                    height = tankH,
                    fuelTankGal = fuelTankGal,
                    fuelFillPercent = fuelFillPercent,
                    tankHealthColor = tankHealthAccent,
                    enclosedInSkirt = spec.hasFactoryLowerSkirt,
                )

                // D. Helical Coiled Gladhand Pogo Lines behind cab wall terminating onto catwalk manifold
                val pogoX = truckLeft + truckWpx * spec.pogoMastX
                val pogoTopY = truckTop + truckHpx * spec.pogoTopYRatio
                val pogoBotY = truckTop + truckHpx * spec.pogoBottomYRatio
                val deckCouplerX = truckLeft + truckWpx * spec.deckCouplerX
                val cableHealthAccent = if (showHealthTint && cablingHealthPct < 88) {
                    partColor(TruckPartType.CABLING_AIR_LINES, cablingHealthPct)
                } else {
                    null
                }
                drawCoiledGladhandHoses(
                    pogoX = pogoX,
                    pogoTopY = pogoTopY,
                    pogoBottomY = pogoBotY,
                    deckCouplerX = deckCouplerX,
                    cablingPackage = cablingPackage,
                    cablingHealthColor = cableHealthAccent,
                )

                // E. Calibrated Alcoa Wheel & Axle Bogie Geometry (6x2 Lift, 6x4 Tandem, 8x4 Tridem)
                val wheelR = truckHpx * spec.wheelRadiusRatio
                val wheelCy = floorY - wheelR
                val tireHealthAccent = if (showHealthTint && tireAxleHealthPct < 88) {
                    partColor(TruckPartType.STEER_DRIVE_TIRES, tireAxleHealthPct)
                } else {
                    null
                }

                val primaryX = truckLeft + truckWpx * spec.rearPrimaryX
                val tandemX = truckLeft + truckWpx * spec.rearTandemX
                val tridemX = truckLeft + truckWpx * spec.rearTridemX

                when (axleConfig) {
                    AxleConfiguration.AXLE_6X2 -> {
                        if (spec.nativeRearAxles == 1) {
                            // Euro 4x2: keep rear drive axle; recess skirt & add raised lift-axle tag wheel
                            val liftX = truckLeft + truckWpx * (spec.rearTandemX - 0.012f)
                            val liftR = wheelR * 0.84f
                            val liftCy = wheelCy - wheelR * 0.28f
                            drawWheelWellRecess(cx = liftX, cy = liftCy, outerR = liftR)
                            drawRealisticAlcoaWheel(
                                cx = liftX,
                                cy = liftCy,
                                outerR = liftR,
                                withQuarterFender = true,
                                liftedMode = true,
                                healthColor = tireHealthAccent,
                            )
                        } else if (spec.nativeRearAxles == 2) {
                            // Native 6x4: fully mask the native forward drive tire & draw lifted tag wheel
                            drawChassisFrameBayMask(
                                maskLeft = tandemX - wheelR * 1.12f,
                                maskRight = tandemX + wheelR * 1.12f,
                                wheelCy = wheelCy,
                                wheelR = wheelR,
                                floorY = floorY,
                            )
                            drawRealisticAlcoaWheel(
                                cx = tandemX,
                                cy = wheelCy - wheelR * 0.28f,
                                outerR = wheelR * 0.84f,
                                withQuarterFender = false,
                                liftedMode = true,
                                healthColor = tireHealthAccent,
                            )
                        } else {
                            // Native 8x4 Tridem converted to 6x2: mask middle + forward tires, render lifted tag
                            drawChassisFrameBayMask(
                                maskLeft = tandemX - wheelR * 1.06f,
                                maskRight = tridemX + wheelR * 1.06f,
                                wheelCy = wheelCy,
                                wheelR = wheelR,
                                floorY = floorY,
                            )
                            drawRealisticAlcoaWheel(
                                cx = tandemX,
                                cy = wheelCy - wheelR * 0.28f,
                                outerR = wheelR * 0.84f,
                                withQuarterFender = false,
                                liftedMode = true,
                                healthColor = tireHealthAccent,
                            )
                        }
                    }

                    AxleConfiguration.AXLE_6X4 -> {
                        if (spec.nativeRearAxles == 1) {
                            // Euro 4x2 -> 6x4: carve dark wheel-well arch into skirt & fit matching drive wheel
                            drawWheelWellRecess(cx = tandemX, cy = wheelCy, outerR = wheelR)
                            drawRealisticAlcoaWheel(
                                cx = tandemX,
                                cy = wheelCy,
                                outerR = wheelR,
                                withQuarterFender = true,
                                liftedMode = false,
                                healthColor = tireHealthAccent,
                            )
                        } else if (spec.nativeRearAxles == 3) {
                            // Native 8x4 -> 6x4: cleanly mask out 3rd tridem wheel & draw frame rail
                            drawChassisFrameBayMask(
                                maskLeft = tridemX - wheelR * 1.06f,
                                maskRight = tridemX + wheelR * 1.08f,
                                wheelCy = wheelCy,
                                wheelR = wheelR,
                                floorY = floorY,
                            )
                        }
                        // Native 6x4 trucks keep their photorealistic sprite tandem wheels untouched
                    }

                    AxleConfiguration.AXLE_8X4 -> {
                        if (spec.nativeRearAxles == 1) {
                            // Euro 4x2 -> 8x4: keep native rear drive + carve arches & fit tandem + compact pusher
                            val (x1, x2, x3) = spec.tridemConversionCenters
                            val wx1 = truckLeft + truckWpx * x1
                            val wx2 = truckLeft + truckWpx * x2
                            val wx3 = truckLeft + truckWpx * x3
                            val pusherR = wheelR * 0.88f
                            drawWheelWellRecess(cx = wx2, cy = wheelCy, outerR = wheelR)
                            drawWheelWellRecess(cx = wx3, cy = floorY - pusherR, outerR = pusherR)
                            drawLine(
                                color = Color(0xFF334155),
                                start = Offset(wx1, wheelCy - wheelR * 0.34f),
                                end = Offset(wx3, wheelCy - wheelR * 0.34f),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawRealisticAlcoaWheel(
                                cx = wx2,
                                cy = wheelCy,
                                outerR = wheelR,
                                withQuarterFender = true,
                                healthColor = tireHealthAccent,
                            )
                            drawRealisticAlcoaWheel(
                                cx = wx3,
                                cy = floorY - pusherR,
                                outerR = pusherR,
                                withQuarterFender = true,
                                healthColor = tireHealthAccent,
                            )
                        } else if (spec.nativeRearAxles == 2) {
                            // Native 6x4 -> 8x4: mask native 2-wheel bogie bay cleanly & draw 3 evenly spaced tridem Alcoas
                            val (x1, x2, x3) = spec.tridemConversionCenters
                            val wx1 = truckLeft + truckWpx * x1
                            val wx2 = truckLeft + truckWpx * x2
                            val wx3 = truckLeft + truckWpx * x3
                            val triR = wheelR * 0.94f
                            val triCy = floorY - triR
                            val maskLeft = (wx1 - triR * 1.12f).coerceAtLeast(truckLeft + 2.dp.toPx())
                            val maskRight = maxOf(
                                truckLeft + truckWpx * spec.tridemMaskEndX,
                                wx3 + triR * 1.06f,
                            )
                            drawChassisFrameBayMask(
                                maskLeft = maskLeft,
                                maskRight = maskRight,
                                wheelCy = wheelCy,
                                wheelR = wheelR,
                                floorY = floorY,
                            )
                            // Heavy-duty tandem-to-tridem equalizer load beam
                            drawLine(
                                color = Color(0xFF475569),
                                start = Offset(wx1, triCy - triR * 0.35f),
                                end = Offset(wx3, triCy - triR * 0.35f),
                                strokeWidth = 3.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawRealisticAlcoaWheel(
                                cx = wx1,
                                cy = triCy,
                                outerR = triR,
                                withQuarterFender = true,
                                healthColor = tireHealthAccent,
                            )
                            drawRealisticAlcoaWheel(
                                cx = wx2,
                                cy = triCy,
                                outerR = triR,
                                withQuarterFender = true,
                                healthColor = tireHealthAccent,
                            )
                            drawRealisticAlcoaWheel(
                                cx = wx3,
                                cy = triCy,
                                outerR = triR,
                                withQuarterFender = true,
                                healthColor = tireHealthAccent,
                            )
                        }
                        // Native 8x4 Western Star Tridem keeps its photorealistic sprite tridem untouched
                    }
                }
            }

            // 4. Top-Left Livery Coat Pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xD90D131D),
                border = BorderStroke(1.dp, livery.accentColor.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = livery.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = livery.accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }

            // 5. Top-Right Interactive Exterior / Cutaway X-Ray Toggle + Tier Label
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xD90D131D),
                    border = BorderStroke(1.dp, tuningTier.accentColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "Stage ${tuningTier.level}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = tuningTier.accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }

                BayViewToggleChip(
                    label = "Exterior",
                    selected = !cutawayMode,
                    tag = "visualizer_mode_exterior",
                    onClick = { cutawayMode = false },
                )
                BayViewToggleChip(
                    label = "Cutaway",
                    selected = cutawayMode,
                    tag = "visualizer_mode_cutaway",
                    onClick = { cutawayMode = true },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Live Dynamic Hardware Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VisualSpecChip("ENG ${horsepower}HP", Color(0xFFF97316))
            VisualSpecChip("TANK ${fuelTankGal}g", Color(0xFF22D3EE))
            VisualSpecChip("AXLE ${axleConfig.storageKey}", HighwayGold)
            VisualSpecChip("CABLE ${cablingPackage.shortLabel}", cablingPackage.accentColor)
            VisualSpecChip(sleeperPackage.label, TextSecondary)
        }
    }
}

@Composable
private fun BayViewToggleChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (selected) ElectricCyan.copy(alpha = 0.22f) else Color(0xD90D131D),
            border = BorderStroke(
                width = 1.dp,
                color = if (selected) ElectricCyan else PillBorder,
            ),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (selected) ElectricCyan else TextSecondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun VisualSpecChip(
    label: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = accent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

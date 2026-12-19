package com.example.ui.dispatch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DispatchedJob
import com.example.ui.garage.GarageTruck
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.PillBorder
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val TelemetryEmerald = Color(0xFF34D399)
private val TelemetryAmber = Color(0xFFF59E0B)
private val TelemetryAlert = Color(0xFFF04438)

/**
 * Compact Active-Route Card with Toggleable 60 FPS Vehicle Telematics.
 * Collapsed by default; tapping the card toggles real-time drivetrain, fuel,
 * boost, coolant, oil pressure, and highway corridor telemetry.
 */
@Composable
fun LiveTelemetryRouteCard(
    route: DispatchedJob,
    truck: GarageTruck?,
    onCompleteNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var telematicsExpanded by rememberSaveable(route.id) { mutableStateOf(false) }

    // Sub-second frame clock synchronized to 1-second simulation engine ticks
    var frameElapsedSec by remember(route.id, route.lastTickAtMillis, route.progressFraction) {
        mutableFloatStateOf(0f)
    }

    LaunchedEffect(route.id, route.lastTickAtMillis, route.progressFraction) {
        var startNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (startNanos == 0L) startNanos = now
                frameElapsedSec = ((now - startNanos) / 1_000_000_000f).coerceIn(0f, 1.15f)
            }
        }
    }

    val totalEtaMin = route.etaMinutesTotal.coerceAtLeast(1)
    val baseProgress = route.progressFraction.coerceIn(0f, 1f)
    // 3x real-life speed = 3 sim-seconds per real second = 0.05 sim-minutes per real second
    val simMinutesPerWallSec = 0.05f
    val predictedProgressDelta = (frameElapsedSec * simMinutesPerWallSec) / totalEtaMin.toFloat()
    val liveProgress = (baseProgress + predictedProgressDelta).coerceIn(0f, 0.998f)

    val liveMiles = (route.distanceMiles * liveProgress).coerceIn(0f, route.distanceMiles.toFloat())
    val liveFuelBurnGal = (route.estimatedFuelBurnGal * liveProgress).coerceAtLeast(route.fuelBurnedSoFarGal)
    val liveEtaMinutes = ((1f - liveProgress) * totalEtaMin).coerceAtLeast(0f)

    // Real-time vehicle physics & drivetrain telematics driven by route distance (like truckgame trucks.journey.ts)
    val governorMph = (truck?.governorMph ?: 68).toFloat()
    val distanceRemainingMi = (route.distanceMiles - liveMiles).coerceAtLeast(0f)
    val zoneMiles = (route.distanceMiles * 0.05f).coerceIn(1.2f, 3.5f)

    // Deterministic rolling terrain based strictly on route mileage (no per-second sawtooth jumps)
    val terrainGradePct = (
        0.4f +
            sin((liveMiles / 5.5f).toDouble()).toFloat() * 1.1f +
            sin((liveMiles / 1.7f).toDouble()).toFloat() * 0.45f
        ).coerceIn(-2.5f, 3.5f)

    // Subtle continuous throttle breathing (~1-2%) using monotonic progress, never resetting per second
    val microBreath = sin((liveMiles * 18f).toDouble()).toFloat()

    val accelFactor = when {
        liveMiles < zoneMiles -> (0.38f + (liveMiles / zoneMiles) * 0.54f).coerceIn(0.38f, 0.92f)
        distanceRemainingMi < zoneMiles -> (0.42f + (distanceRemainingMi / zoneMiles) * 0.48f).coerceIn(0.42f, 0.90f)
        else -> (0.93f - (terrainGradePct * 0.018f)).coerceIn(0.84f, 0.98f)
    }
    val cruiseSpeedMph = (governorMph * accelFactor).coerceIn(18f, governorMph)
    val totalGears = 12
    val currentGear = ((cruiseSpeedMph / governorMph) * totalGears).roundToInt().coerceIn(1, totalGears)
    val baseThrottle = when {
        liveMiles < zoneMiles -> 82f
        distanceRemainingMi < zoneMiles -> 32f
        else -> 58f + (terrainGradePct * 7.5f)
    }
    val throttlePct = (baseThrottle + microBreath * 2f).roundToInt().coerceIn(12, 100)
    val engineRpm = (1050 + ((cruiseSpeedMph / 75f) * 480f) + (throttlePct * 2.1f)).roundToInt().coerceIn(950, 1950)
    val turboBoostPsi = (4.5f + (throttlePct / 100f) * 26.5f).coerceIn(2.0f, 34.0f)
    val coolantTempF = (186 + (throttlePct * 0.16f)).roundToInt().coerceIn(175, 214)
    val oilPressurePsi = (38 + (engineRpm / 2000f) * 22f).roundToInt().coerceIn(32, 68)
    val liveMpg = (route.estimatedMpg - terrainGradePct * 0.18f).coerceIn(3.5f, 11.5f)
    val fuelFlowGph = (cruiseSpeedMph / liveMpg).coerceIn(2.8f, 16.5f)

    val tankCapGal = (truck?.effectiveFuelCapacityGal ?: 240).toFloat()
    val startFuelGal = (truck?.fuelGallons ?: tankCapGal * 0.85f)
    val remainingFuelGal = (startFuelGal + route.enRouteRefuelGallons - liveFuelBurnGal).coerceIn(0f, tankCapGal)
    val tankReservePct = ((remainingFuelGal / tankCapGal.coerceAtLeast(1f)) * 100f).roundToInt().coerceIn(0, 100)

    val legPhase = when {
        liveProgress >= 0.985f -> "UNLOADING"
        liveMiles < zoneMiles -> "ACCELERATING"
        distanceRemainingMi < zoneMiles -> "APPROACHING"
        else -> "CRUISING"
    }
    val phaseColor = when (legPhase) {
        "UNLOADING", "APPROACHING" -> TelemetryEmerald
        "ACCELERATING" -> HighwayGold
        else -> ElectricCyan
    }

    val etaLabel = remember(liveEtaMinutes.roundToInt()) {
        val m = liveEtaMinutes.roundToInt()
        if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { telematicsExpanded = !telematicsExpanded }
            .testTag("live_telemetry_card_${route.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF101621),
        border = BorderStroke(1.dp, if (telematicsExpanded) ElectricCyan.copy(alpha = 0.55f) else PillBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Compact Header Row (always visible)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(phaseColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = phaseColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${route.truckUnit} · ${route.driverName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${route.origin} → ${route.destination} · ${route.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = phaseColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = "$legPhase · ${(liveProgress * 100f).toInt()}%",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = phaseColor,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "ETA $etaLabel · ${formatMoney(route.grossPayoutDollars)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = HighwayGold,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (telematicsExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (telematicsExpanded) "Hide Telematics" else "Show Telematics",
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Compact Progress Bar (always visible)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LinearProgressIndicator(
                    progress = { liveProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = phaseColor,
                    trackColor = Color(0xFF1D2636),
                )
                Text(
                    text = if (telematicsExpanded) "TELEMATICS ON" else "TAP FOR TELEMATICS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = if (telematicsExpanded) ElectricCyan else TextKicker,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (liveProgress >= 0.94f && !telematicsExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onCompleteNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TelemetryEmerald,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_route_${route.id}"),
                ) {
                    Text("Dock & Unload", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Toggleable Live Vehicle Telematics Drawer
            AnimatedVisibility(visible = telematicsExpanded) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${route.bolNumber} · ${route.source.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        val ratePerMile = route.grossPayoutDollars.toFloat() / route.distanceMiles.coerceAtLeast(1)
                        Text(
                            text = String.format(
                                Locale.US,
                                "%s lbs · $%.2f/mi",
                                NumberFormat.getNumberInstance(Locale.US).format(route.weightLbs),
                                ratePerMile,
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HighwayCorridorStrip(
                        origin = route.origin,
                        destination = route.destination,
                        progress = liveProgress,
                        accentColor = phaseColor,
                    )

                    // 4-Tile Digital Cockpit Instrument Cluster
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CockpitGaugeTile(
                            label = "SPEED / GEAR",
                            value = "${cruiseSpeedMph.roundToInt()} mph",
                            sub = "G$currentGear/$totalGears · $engineRpm RPM",
                            fillFraction = (cruiseSpeedMph / 80f).coerceIn(0f, 1f),
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f),
                        )
                        CockpitGaugeTile(
                            label = "ODOMETER",
                            value = String.format(Locale.US, "%.1f mi", liveMiles),
                            sub = "of ${route.distanceMiles} mi",
                            fillFraction = liveProgress,
                            accent = HighwayGold,
                            modifier = Modifier.weight(1f),
                        )
                        CockpitGaugeTile(
                            label = "FUEL FLOW",
                            value = String.format(Locale.US, "%.1f gph", fuelFlowGph),
                            sub = String.format(Locale.US, "%.1f MPG · %.1fg", liveMpg, liveFuelBurnGal),
                            fillFraction = (liveMpg / 10f).coerceIn(0f, 1f),
                            accent = TelemetryEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        val tankColor = when {
                            tankReservePct < 20 -> TelemetryAlert
                            tankReservePct < 40 -> TelemetryAmber
                            else -> TelemetryEmerald
                        }
                        CockpitGaugeTile(
                            label = "TANK RES.",
                            value = "$tankReservePct%",
                            sub = "${remainingFuelGal.roundToInt()} gal",
                            fillFraction = (tankReservePct / 100f).coerceIn(0f, 1f),
                            accent = tankColor,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Secondary Mechanical Telematics Strip
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CockpitGaugeTile(
                            label = "THROTTLE",
                            value = "$throttlePct%",
                            sub = "Pedal Load",
                            fillFraction = throttlePct / 100f,
                            accent = HighwayGold,
                            modifier = Modifier.weight(1f),
                        )
                        CockpitGaugeTile(
                            label = "TURBO BOOST",
                            value = String.format(Locale.US, "%.1f psi", turboBoostPsi),
                            sub = "Intake Manifold",
                            fillFraction = (turboBoostPsi / 35f).coerceIn(0f, 1f),
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f),
                        )
                        CockpitGaugeTile(
                            label = "COOLANT",
                            value = "${coolantTempF}°F",
                            sub = "Thermal Normal",
                            fillFraction = ((coolantTempF - 140f) / 90f).coerceIn(0f, 1f),
                            accent = TelemetryEmerald,
                            modifier = Modifier.weight(1f),
                        )
                        CockpitGaugeTile(
                            label = "OIL PRESS.",
                            value = "$oilPressurePsi psi",
                            sub = "Lubrication OK",
                            fillFraction = (oilPressurePsi / 75f).coerceIn(0f, 1f),
                            accent = TelemetryEmerald,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val estNet = (route.grossPayoutDollars - route.driverWageDollars - route.enRouteRefuelCostDollars).coerceAtLeast(0)
                            Text(
                                text = "ETA $etaLabel · Gross ${formatMoney(route.grossPayoutDollars)} · Net ~${formatMoney(estNet)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TelemetryEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (route.enRouteRefuelCostDollars > 0) {
                                    "Driver wage: -${formatMoney(route.driverWageDollars)} · Highway fuel: -$${route.enRouteRefuelCostDollars}"
                                } else {
                                    "Driver wage: -${formatMoney(route.driverWageDollars)} · Auto-settles at arrival"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextKicker,
                            )
                        }
                        if (liveProgress >= 0.94f) {
                            Button(
                                onClick = onCompleteNow,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TelemetryEmerald,
                                    contentColor = Color.Black,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("complete_route_${route.id}"),
                            ) {
                                Text("Dock & Unload", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElectricCyan.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = "IN TRANSIT",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighwayCorridorStrip(
    origin: String,
    destination: String,
    progress: Float,
    accentColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0A0F17),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
            ) {
                val trackY = size.height * 0.5f
                val padX = 8.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val markerX = padX + usableW * progress.coerceIn(0f, 1f)

                // Highway road bed
                drawRoundRect(
                    color = Color(0xFF1E2634),
                    topLeft = Offset(padX, trackY - 4.dp.toPx()),
                    size = Size(usableW, 8.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )

                // Center dashed highway stripe
                var dashX = padX + 6f
                while (dashX < padX + usableW - 6f) {
                    drawLine(
                        color = Color(0xFF64748B).copy(alpha = 0.45f),
                        start = Offset(dashX, trackY),
                        end = Offset((dashX + 8f).coerceAtMost(padX + usableW), trackY),
                        strokeWidth = 1.dp.toPx(),
                    )
                    dashX += 16f
                }

                // Completed illuminated telemetry trail
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.45f), accentColor),
                    ),
                    topLeft = Offset(padX, trackY - 3.dp.toPx()),
                    size = Size((markerX - padX).coerceAtLeast(4f), 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )

                // Origin & Destination milepost nodes
                drawCircle(Color(0xFF94A3B8), 3.5.dp.toPx(), Offset(padX, trackY))
                drawCircle(HighwayGold, 4.dp.toPx(), Offset(padX + usableW, trackY))

                // Moving semi-rig beacon puck
                drawCircle(accentColor.copy(alpha = 0.28f), 9.dp.toPx(), Offset(markerX, trackY))
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(markerX - 6.dp.toPx(), trackY - 4.dp.toPx()),
                    size = Size(12.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(2.5.dp.toPx()),
                )
                drawCircle(accentColor, 2.dp.toPx(), Offset(markerX + 3.dp.toPx(), trackY))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = origin,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = destination,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CockpitGaugeTile(
    label: String,
    value: String,
    sub: String,
    fillFraction: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0C121B),
        border = BorderStroke(1.dp, Color(0xFF1F2A3A)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = TextKicker,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
            LinearProgressIndicator(
                progress = { fillFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = Color(0xFF1D2636),
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatMoney(amount: Int): String =
    NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amount)

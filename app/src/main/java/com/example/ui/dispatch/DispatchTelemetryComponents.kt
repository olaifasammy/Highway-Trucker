package com.example.ui.dispatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Speed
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
 * Modern 60 FPS Live Active-Route Cockpit Telemetry Card.
 * Smoothly interpolates route progress, mileage odometer, fuel flow, engine RPM,
 * and remaining tank reserve every display frame between 1-second engine ticks.
 */
@Composable
fun LiveTelemetryRouteCard(
    route: DispatchedJob,
    truck: GarageTruck?,
    onCompleteNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Sub-second frame clock synchronized to route simulation updates
    var frameElapsedSec by remember(route.id, route.lastTickAtMillis, route.progressFraction) {
        mutableFloatStateOf(0f)
    }

    LaunchedEffect(route.id, route.lastTickAtMillis, route.progressFraction) {
        var startNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (startNanos == 0L) startNanos = now
                // Simulation advances 3 sim-minutes every 1.0s wall-clock
                frameElapsedSec = ((now - startNanos) / 1_000_000_000f).coerceIn(0f, 1.15f)
            }
        }
    }

    val totalEtaMin = route.etaMinutesTotal.coerceAtLeast(1)
    val baseProgress = route.progressFraction.coerceIn(0f, 1f)
    val simMinutesPerWallSec = 3.0f
    val predictedProgressDelta = (frameElapsedSec * simMinutesPerWallSec) / totalEtaMin.toFloat()
    val liveProgress = (baseProgress + predictedProgressDelta).coerceIn(0f, 0.998f)

    val liveMiles = (route.distanceMiles * liveProgress).coerceIn(0f, route.distanceMiles.toFloat())
    val liveFuelBurnGal = (route.estimatedFuelBurnGal * liveProgress).coerceAtLeast(route.fuelBurnedSoFarGal)
    val liveEtaMinutes = ((1f - liveProgress) * totalEtaMin).coerceAtLeast(0f)

    // Modulate speed & RPM realistically based on truck governor and terrain curve
    val governorMph = (truck?.governorMph ?: 68).toFloat()
    val gradeWave = sin((liveProgress * 4.5f * PI).toFloat() + frameElapsedSec * 0.9f)
    val cruiseSpeedMph = (governorMph * (0.91f + gradeWave * 0.038f)).coerceIn(38f, governorMph)
    val engineRpm = (1280 + ((cruiseSpeedMph / 75f) * 340f) + (-gradeWave * 75f)).roundToInt().coerceIn(1150, 1850)
    val liveMpg = (route.estimatedMpg + gradeWave * 0.25f).coerceIn(3.5f, 11.5f)
    val fuelFlowGph = (cruiseSpeedMph / liveMpg).coerceIn(4.2f, 16.5f)

    val tankCapGal = (truck?.effectiveFuelCapacityGal ?: 240).toFloat()
    val startFuelGal = (truck?.fuelGallons ?: tankCapGal * 0.85f)
    val remainingFuelGal = (startFuelGal + route.enRouteRefuelGallons - liveFuelBurnGal).coerceIn(0f, tankCapGal)
    val tankReservePct = ((remainingFuelGal / tankCapGal.coerceAtLeast(1f)) * 100f).roundToInt().coerceIn(0, 100)

    val legPhase = when {
        liveProgress < 0.09f -> "GATE DEPARTURE"
        liveProgress > 0.88f -> "FINAL APPROACH"
        gradeWave < -0.45f -> "GRADE CLIMB"
        else -> "HIGHWAY CRUISE"
    }
    val phaseColor = when (legPhase) {
        "FINAL APPROACH" -> TelemetryEmerald
        "GRADE CLIMB" -> HighwayGold
        else -> ElectricCyan
    }

    val etaLabel = remember(liveEtaMinutes.roundToInt()) {
        val m = liveEtaMinutes.roundToInt()
        if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_telemetry_card_${route.id}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF101621),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header row: BOL + source + smooth leg phase pill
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
                        text = "${route.bolNumber} · ${route.source.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${route.driverName} · ${route.truckUnit}" + (route.trailerUnit?.let { " + $it" } ?: ""),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = phaseColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "$legPhase · ${(liveProgress * 100f).toInt()}%",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = phaseColor,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = route.title,
                style = MaterialTheme.typography.bodySmall,
                color = HighwayGold,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // Smooth 60 FPS Highway Corridor Strip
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
                    label = "SPEED / RPM",
                    value = "${cruiseSpeedMph.roundToInt()} mph",
                    sub = "$engineRpm RPM",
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

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "ETA $etaLabel · Gross ${formatMoney(route.grossPayoutDollars)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TelemetryEmerald,
                        fontWeight = FontWeight.Bold,
                    )
                    if (route.enRouteRefuelCostDollars > 0) {
                        Text(
                            text = "Planned highway diesel stop: -$${route.enRouteRefuelCostDollars}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextKicker,
                        )
                    }
                }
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
                    Text("Settle Delivery", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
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

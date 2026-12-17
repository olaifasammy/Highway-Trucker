package com.example.ui.fuel

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Animated 2D cutaway rendering of the company's HQ Bulk Diesel Tank,
 * 15W-40 Synthetic Oil Reserve Tote, and High-Flow Fuel Island dispenser.
 */
@Composable
fun FuelStorageTankBayCanvas(
    storage: FuelStorageState,
    modifier: Modifier = Modifier,
) {
    val animatedDieselFraction by animateFloatAsState(
        targetValue = (storage.dieselGallons / storage.dieselCapacityGal.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "diesel_tank_level",
    )
    val animatedOilFraction by animateFloatAsState(
        targetValue = (storage.oilQuarts / storage.oilCapacityQuarts.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "oil_tank_level",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "fuel_slosh_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val numFmt = NumberFormat.getIntegerInstance(Locale.US)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fuel_storage_tank_canvas"),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = storage.dieselTankTier.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                        ),
                        color = HighwayGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${numFmt.format(storage.dieselGallons.roundToInt())} / ${numFmt.format(storage.dieselCapacityGal)} gal ULSD · ${numFmt.format(storage.oilQuarts.roundToInt())} / ${numFmt.format(storage.oilCapacityQuarts)} qt 15W-40",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (storage.isDieselLow) Color(0xFF3A1D12) else Color(0xFF12231B),
                    border = BorderStroke(
                        1.dp,
                        if (storage.isDieselLow) Color(0xFFF97316) else Color(0xFF17B26A).copy(alpha = 0.65f),
                    ),
                ) {
                    Text(
                        text = "${storage.dieselFillPercent}% FULL",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (storage.isDieselLow) Color(0xFFFB923C) else Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF131D2B), Color(0xFF0E141E), Color(0xFF090C11)),
                        ),
                    ),
            ) {
                val w = size.width
                val h = size.height
                val groundY = h - 20.dp.toPx()

                // Ambient bay canopy glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricCyan.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(w * 0.42f, h * 0.35f),
                        radius = w * 0.55f,
                    ),
                    center = Offset(w * 0.42f, h * 0.35f),
                    radius = w * 0.55f,
                )

                // Concrete dike slab & hazard apron
                drawRoundRect(
                    color = Color(0xFF1E2633),
                    topLeft = Offset(10.dp.toPx(), groundY - 4.dp.toPx()),
                    size = Size(w - 20.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                drawLine(
                    color = HighwayGold.copy(alpha = 0.42f),
                    start = Offset(16.dp.toPx(), groundY + 10.dp.toPx()),
                    end = Offset(w - 16.dp.toPx(), groundY + 10.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                )

                // --- 1. HORIZONTAL ABOVE-GROUND BULK DIESEL TANK (Left 52%) ---
                val tankLeft = w * 0.05f
                val tankWidth = w * 0.51f
                val tankHeight = h * 0.54f
                val tankTop = groundY - tankHeight - 16.dp.toPx()
                val tankRadius = tankHeight * 0.46f

                // Steel support cradles
                val cradleW = 10.dp.toPx()
                val cradleH = 16.dp.toPx()
                val leftCradleX = tankLeft + tankWidth * 0.22f
                val rightCradleX = tankLeft + tankWidth * 0.72f
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(leftCradleX, groundY - cradleH - 2.dp.toPx()),
                    size = Size(cradleW, cradleH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(rightCradleX, groundY - cradleH - 2.dp.toPx()),
                    size = Size(cradleW, cradleH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )

                // Top riser vent & delivery fill hatch
                drawRect(
                    color = Color(0xFF475569),
                    topLeft = Offset(tankLeft + tankWidth * 0.28f, tankTop - 12.dp.toPx()),
                    size = Size(8.dp.toPx(), 13.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(tankLeft + tankWidth * 0.56f, tankTop - 8.dp.toPx()),
                    size = Size(18.dp.toPx(), 9.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )

                // Double-wall tank outer hull
                val tankPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = tankLeft,
                            top = tankTop,
                            right = tankLeft + tankWidth,
                            bottom = tankTop + tankHeight,
                            cornerRadius = CornerRadius(tankRadius, tankRadius),
                        ),
                    )
                }
                drawPath(
                    path = tankPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF283447), Color(0xFF1A2230), Color(0xFF121822)),
                        startY = tankTop,
                        endY = tankTop + tankHeight,
                    ),
                )

                // Animated diesel fill inside cutaway tank
                if (animatedDieselFraction > 0.005f) {
                    clipPath(tankPath) {
                        val liquidHeight = tankHeight * animatedDieselFraction
                        val liquidTop = tankTop + tankHeight - liquidHeight
                        val wavePath = Path().apply {
                            moveTo(tankLeft, tankTop + tankHeight)
                            lineTo(tankLeft, liquidTop)
                            val steps = 28
                            for (i in 0..steps) {
                                val frac = i.toFloat() / steps
                                val px = tankLeft + tankWidth * frac
                                val wave = sin((frac * 3.5f * PI + wavePhase).toDouble()).toFloat() * 2.2.dp.toPx()
                                lineTo(px, (liquidTop + wave).coerceIn(tankTop, tankTop + tankHeight))
                            }
                            lineTo(tankLeft + tankWidth, tankTop + tankHeight)
                            close()
                        }
                        drawPath(
                            path = wavePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFFBBF24),
                                    Color(0xFFD97706),
                                    Color(0xFF92400E),
                                ),
                                startY = liquidTop,
                                endY = tankTop + tankHeight,
                            ),
                        )
                        // Surface meniscus highlight
                        drawLine(
                            color = Color(0xFFFEF08A).copy(alpha = 0.72f),
                            start = Offset(tankLeft + 8.dp.toPx(), liquidTop + 1.dp.toPx()),
                            end = Offset(tankLeft + tankWidth - 8.dp.toPx(), liquidTop + 1.dp.toPx()),
                            strokeWidth = 1.6.dp.toPx(),
                        )
                    }
                }

                // Tank perimeter shell & level ticks
                drawPath(
                    path = tankPath,
                    color = Color(0xFF64748B),
                    style = Stroke(width = 2.dp.toPx()),
                )
                val gaugeX = tankLeft + tankWidth * 0.5f
                listOf(0.25f, 0.5f, 0.75f).forEach { mark ->
                    val ty = tankTop + tankHeight * (1f - mark)
                    drawLine(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.45f),
                        start = Offset(gaugeX - 7.dp.toPx(), ty),
                        end = Offset(gaugeX + 7.dp.toPx(), ty),
                        strokeWidth = 1.2.dp.toPx(),
                    )
                }

                // Transfer manifold pipe connecting diesel tank -> fuel island
                val pipeY = groundY - 12.dp.toPx()
                drawLine(
                    color = Color(0xFF475569),
                    start = Offset(tankLeft + tankWidth, tankTop + tankHeight * 0.74f),
                    end = Offset(w * 0.78f, tankTop + tankHeight * 0.74f),
                    strokeWidth = 3.5.dp.toPx(),
                )
                drawLine(
                    color = ElectricCyan.copy(alpha = 0.35f),
                    start = Offset(tankLeft + tankWidth, pipeY),
                    end = Offset(w * 0.78f, pipeY),
                    strokeWidth = 2.dp.toPx(),
                )

                // --- 2. SYNTHETIC 15W-40 OIL RESERVE TOTE / DRUM (Center-Right) ---
                val oilLeft = w * 0.61f
                val oilWidth = w * 0.145f
                val oilHeight = h * 0.46f
                val oilTop = groundY - oilHeight - 6.dp.toPx()
                val oilPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = oilLeft,
                            top = oilTop,
                            right = oilLeft + oilWidth,
                            bottom = oilTop + oilHeight,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        ),
                    )
                }
                drawPath(
                    path = oilPath,
                    color = Color(0xFF17202D),
                )
                if (animatedOilFraction > 0.01f) {
                    clipPath(oilPath) {
                        val oFillH = oilHeight * animatedOilFraction
                        val oTop = oilTop + oilHeight - oFillH
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF34D399), Color(0xFF059669)),
                                startY = oTop,
                                endY = oilTop + oilHeight,
                            ),
                            topLeft = Offset(oilLeft, oTop),
                            size = Size(oilWidth, oFillH),
                        )
                    }
                }
                drawPath(
                    path = oilPath,
                    color = Color(0xFF64748B),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                // Drum ribs
                listOf(0.33f, 0.66f).forEach { ribFrac ->
                    val ry = oilTop + oilHeight * ribFrac
                    drawLine(
                        color = Color(0xFF94A3B8).copy(alpha = 0.55f),
                        start = Offset(oilLeft + 2.dp.toPx(), ry),
                        end = Offset(oilLeft + oilWidth - 2.dp.toPx(), ry),
                        strokeWidth = 1.3.dp.toPx(),
                    )
                }

                // --- 3. HIGH-FLOW COMMERCIAL FUEL ISLAND DISPENSER (Far Right) ---
                val pumpLeft = w * 0.80f
                val pumpW = w * 0.135f
                val pumpH = h * 0.50f
                val pumpTop = groundY - pumpH - 4.dp.toPx()

                // Canopy roof overhang
                drawRoundRect(
                    color = Color(0xFF222D3D),
                    topLeft = Offset(pumpLeft - 10.dp.toPx(), pumpTop - 16.dp.toPx()),
                    size = Size(pumpW + 20.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                drawLine(
                    color = ElectricCyan,
                    start = Offset(pumpLeft - 8.dp.toPx(), pumpTop - 10.dp.toPx()),
                    end = Offset(pumpLeft + pumpW + 8.dp.toPx(), pumpTop - 10.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx(),
                )

                // Dispenser cabinet
                drawRoundRect(
                    color = Color(0xFF1F2937),
                    topLeft = Offset(pumpLeft, pumpTop),
                    size = Size(pumpW, pumpH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(pumpLeft, pumpTop),
                    size = Size(pumpW, pumpH),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                // Illuminated LED price/meter LCD
                drawRoundRect(
                    color = Color(0xFF0A1F2E),
                    topLeft = Offset(pumpLeft + 4.dp.toPx(), pumpTop + 6.dp.toPx()),
                    size = Size(pumpW - 8.dp.toPx(), pumpH * 0.34f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                drawLine(
                    color = Color(0xFF38BDF8),
                    start = Offset(pumpLeft + 6.dp.toPx(), pumpTop + 12.dp.toPx()),
                    end = Offset(pumpLeft + pumpW - 7.dp.toPx(), pumpTop + 12.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Fuel hose loop hanging on side
                val hosePath = Path().apply {
                    moveTo(pumpLeft + pumpW, pumpTop + pumpH * 0.35f)
                    cubicTo(
                        pumpLeft + pumpW + 10.dp.toPx(),
                        pumpTop + pumpH * 0.45f,
                        pumpLeft + pumpW + 10.dp.toPx(),
                        pumpTop + pumpH * 0.85f,
                        pumpLeft + pumpW - 1.dp.toPx(),
                        pumpTop + pumpH * 0.72f,
                    )
                }
                drawPath(
                    path = hosePath,
                    color = Color(0xFF111827),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                )
                drawPath(
                    path = hosePath,
                    color = HighwayGold.copy(alpha = 0.65f),
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Bulk Diesel Avg: $${String.format(Locale.US, "%.2f", storage.dieselAvgCostPerGal)}/gal (vs $4.45 retail)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color(0xFF4ADE80),
                )
                Text(
                    text = "Oil Avg: $${String.format(Locale.US, "%.2f", storage.oilAvgCostPerQt)}/qt",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = TextKicker,
                )
            }
        }
    }
}

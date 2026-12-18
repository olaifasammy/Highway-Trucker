package com.example.ui.garage

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class ChassisVisualSpec(
    val isCabover: Boolean,
    val isTireFreeSprite: Boolean,
    val nativeRearAxles: Int, // 1 (4x2), 2 (6x4), 3 (8x4)
    val hasFactoryLowerSkirt: Boolean,
    val steerAxleX: Float,
    val rearPrimaryX: Float,
    val rearTandemX: Float,
    val rearTridemX: Float,
    // For native 6x4 -> 8x4 conversions, spaced cleanly behind cab wall without colliding
    val tridemConversionCenters: Triple<Float, Float, Float>,
    val tridemMaskEndX: Float,
    val wheelRadiusRatio: Float, // pixel-calibrated relative to truckHpx
    val tankStartX: Float,
    val tankEndX: Float,
    val tankTopYRatio: Float,
    val tankHeightRatio: Float,
    val pogoMastX: Float,
    val pogoTopYRatio: Float,
    val pogoBottomYRatio: Float,
    val deckCouplerX: Float,
    val engineLeftX: Float,
    val engineRightX: Float,
    val engineTopYRatio: Float,
    val engineBottomYRatio: Float,
    val grilleX: Float,
    val cabRoofBackX: Float,
    val cabRoofFrontX: Float,
    val cabRoofTopYRatio: Float,
    val skirtStartX: Float,
    val skirtEndX: Float,
    val skirtTopYRatio: Float,
    val skirtBottomYRatio: Float,
    val stackX: Float,
    val stackTopYRatio: Float,
    val stackBottomYRatio: Float,
)

internal fun TruckChassisType.visualSpec(): ChassisVisualSpec = when (this) {
    // 720x328 (ratio 2.195), tire-free American aero long-hood sprite -> crisp vector steer + 6x2/6x4/8x4 axles
    TruckChassisType.AERO_SLEEPER -> ChassisVisualSpec(
        isCabover = false,
        isTireFreeSprite = true,
        nativeRearAxles = 2,
        hasFactoryLowerSkirt = true,
        steerAxleX = 0.850f,
        rearPrimaryX = 0.092f,
        rearTandemX = 0.242f,
        rearTridemX = 0.338f,
        tridemConversionCenters = Triple(0.072f, 0.198f, 0.324f),
        tridemMaskEndX = 0.365f,
        wheelRadiusRatio = 0.145f,
        tankStartX = 0.375f,
        tankEndX = 0.445f,
        tankTopYRatio = 0.72f,
        tankHeightRatio = 0.170f,
        pogoMastX = 0.435f,
        pogoTopYRatio = 0.26f,
        pogoBottomYRatio = 0.68f,
        deckCouplerX = 0.355f,
        engineLeftX = 0.70f,
        engineRightX = 0.94f,
        engineTopYRatio = 0.46f,
        engineBottomYRatio = 0.77f,
        grilleX = 0.972f,
        cabRoofBackX = 0.495f,
        cabRoofFrontX = 0.71f,
        cabRoofTopYRatio = 0.09f,
        skirtStartX = 0.430f,
        skirtEndX = 0.755f,
        skirtTopYRatio = 0.715f,
        skirtBottomYRatio = 0.92f,
        stackX = 0.462f,
        stackTopYRatio = 0.055f,
        stackBottomYRatio = 0.68f,
    )

    // 720x350 (ratio 2.057), tire-free American classic long-hood heavy hauler -> crisp vector axles
    TruckChassisType.HEAVY_HAULER -> ChassisVisualSpec(
        isCabover = false,
        isTireFreeSprite = true,
        nativeRearAxles = 2,
        hasFactoryLowerSkirt = false,
        steerAxleX = 0.885f,
        rearPrimaryX = 0.092f,
        rearTandemX = 0.242f,
        rearTridemX = 0.336f,
        tridemConversionCenters = Triple(0.074f, 0.198f, 0.322f),
        tridemMaskEndX = 0.360f,
        wheelRadiusRatio = 0.148f,
        tankStartX = 0.405f,
        tankEndX = 0.595f,
        tankTopYRatio = 0.720f,
        tankHeightRatio = 0.165f,
        pogoMastX = 0.425f,
        pogoTopYRatio = 0.26f,
        pogoBottomYRatio = 0.68f,
        deckCouplerX = 0.355f,
        engineLeftX = 0.72f,
        engineRightX = 0.955f,
        engineTopYRatio = 0.41f,
        engineBottomYRatio = 0.74f,
        grilleX = 0.985f,
        cabRoofBackX = 0.455f,
        cabRoofFrontX = 0.68f,
        cabRoofTopYRatio = 0.16f,
        skirtStartX = 0.425f,
        skirtEndX = 0.785f,
        skirtTopYRatio = 0.73f,
        skirtBottomYRatio = 0.89f,
        stackX = 0.610f,
        stackTopYRatio = 0.015f,
        stackBottomYRatio = 0.68f,
    )

    // 720x341 (ratio 2.111), tire-free American extreme tridem heavy tractor -> crisp vector tridem/tandem/lift
    TruckChassisType.US_EXTREME_TRIDEM -> ChassisVisualSpec(
        isCabover = false,
        isTireFreeSprite = true,
        nativeRearAxles = 3,
        hasFactoryLowerSkirt = false,
        steerAxleX = 0.858f,
        rearPrimaryX = 0.088f,
        rearTandemX = 0.238f,
        rearTridemX = 0.352f,
        tridemConversionCenters = Triple(0.078f, 0.214f, 0.350f),
        tridemMaskEndX = 0.435f,
        wheelRadiusRatio = 0.146f,
        tankStartX = 0.492f,
        tankEndX = 0.602f,
        tankTopYRatio = 0.715f,
        tankHeightRatio = 0.165f,
        pogoMastX = 0.515f,
        pogoTopYRatio = 0.23f,
        pogoBottomYRatio = 0.68f,
        deckCouplerX = 0.420f,
        engineLeftX = 0.71f,
        engineRightX = 0.93f,
        engineTopYRatio = 0.42f,
        engineBottomYRatio = 0.74f,
        grilleX = 0.958f,
        cabRoofBackX = 0.535f,
        cabRoofFrontX = 0.705f,
        cabRoofTopYRatio = 0.11f,
        skirtStartX = 0.495f,
        skirtEndX = 0.755f,
        skirtTopYRatio = 0.72f,
        skirtBottomYRatio = 0.88f,
        stackX = 0.618f,
        stackTopYRatio = 0.015f,
        stackBottomYRatio = 0.68f,
    )

    // 580x353 (ratio 1.643), native 4x2 tires: 0.146, 0.761, r = 49.5px (0.140H)
    TruckChassisType.EURO_AERO_CABOVER -> ChassisVisualSpec(
        isCabover = true,
        isTireFreeSprite = false,
        nativeRearAxles = 1,
        hasFactoryLowerSkirt = true,
        steerAxleX = 0.761f,
        rearPrimaryX = 0.146f,
        rearTandemX = 0.332f,
        rearTridemX = 0.494f,
        tridemConversionCenters = Triple(0.146f, 0.326f, 0.494f),
        tridemMaskEndX = 0.235f,
        wheelRadiusRatio = 0.140f,
        tankStartX = 0.275f,
        tankEndX = 0.630f,
        tankTopYRatio = 0.735f,
        tankHeightRatio = 0.155f,
        pogoMastX = 0.524f,
        pogoTopYRatio = 0.40f,
        pogoBottomYRatio = 0.69f,
        deckCouplerX = 0.460f,
        engineLeftX = 0.66f,
        engineRightX = 0.90f,
        engineTopYRatio = 0.56f,
        engineBottomYRatio = 0.81f,
        grilleX = 0.975f,
        cabRoofBackX = 0.555f,
        cabRoofFrontX = 0.86f,
        cabRoofTopYRatio = 0.02f,
        skirtStartX = 0.240f,
        skirtEndX = 0.655f,
        skirtTopYRatio = 0.715f,
        skirtBottomYRatio = 0.93f,
        stackX = 0.542f,
        stackTopYRatio = 0.04f,
        stackBottomYRatio = 0.65f,
    )

    // 580x323 (ratio 1.796), native 4x2 tires: 0.172, 0.765, r = 45.0px (0.139H)
    TruckChassisType.EURO_SCANDI_V8 -> ChassisVisualSpec(
        isCabover = true,
        isTireFreeSprite = false,
        nativeRearAxles = 1,
        hasFactoryLowerSkirt = true,
        steerAxleX = 0.765f,
        rearPrimaryX = 0.172f,
        rearTandemX = 0.344f,
        rearTridemX = 0.504f,
        tridemConversionCenters = Triple(0.172f, 0.340f, 0.504f),
        tridemMaskEndX = 0.255f,
        wheelRadiusRatio = 0.139f,
        tankStartX = 0.370f,
        tankEndX = 0.650f,
        tankTopYRatio = 0.725f,
        tankHeightRatio = 0.160f,
        pogoMastX = 0.592f,
        pogoTopYRatio = 0.42f,
        pogoBottomYRatio = 0.68f,
        deckCouplerX = 0.525f,
        engineLeftX = 0.68f,
        engineRightX = 0.91f,
        engineTopYRatio = 0.55f,
        engineBottomYRatio = 0.80f,
        grilleX = 0.975f,
        cabRoofBackX = 0.62f,
        cabRoofFrontX = 0.90f,
        cabRoofTopYRatio = 0.01f,
        skirtStartX = 0.360f,
        skirtEndX = 0.670f,
        skirtTopYRatio = 0.72f,
        skirtBottomYRatio = 0.92f,
        stackX = 0.598f,
        stackTopYRatio = 0.06f,
        stackBottomYRatio = 0.66f,
    )

    // 580x326 (ratio 1.779), native 6x4 tires: 0.109, 0.292, 0.715, r = 48.5px (0.149H)
    TruckChassisType.ASIA_HIGHWAY_CABOVER -> ChassisVisualSpec(
        isCabover = true,
        isTireFreeSprite = false,
        nativeRearAxles = 2,
        hasFactoryLowerSkirt = false,
        steerAxleX = 0.715f,
        rearPrimaryX = 0.109f,
        rearTandemX = 0.292f,
        rearTridemX = 0.440f,
        tridemConversionCenters = Triple(0.095f, 0.268f, 0.440f),
        tridemMaskEndX = 0.382f,
        wheelRadiusRatio = 0.149f,
        tankStartX = 0.400f,
        tankEndX = 0.538f,
        tankTopYRatio = 0.73f,
        tankHeightRatio = 0.155f,
        pogoMastX = 0.578f,
        pogoTopYRatio = 0.34f,
        pogoBottomYRatio = 0.68f,
        deckCouplerX = 0.505f,
        engineLeftX = 0.64f,
        engineRightX = 0.86f,
        engineTopYRatio = 0.56f,
        engineBottomYRatio = 0.81f,
        grilleX = 0.91f,
        cabRoofBackX = 0.63f,
        cabRoofFrontX = 0.84f,
        cabRoofTopYRatio = 0.04f,
        skirtStartX = 0.388f,
        skirtEndX = 0.585f,
        skirtTopYRatio = 0.72f,
        skirtBottomYRatio = 0.91f,
        stackX = 0.585f,
        stackTopYRatio = 0.31f,
        stackBottomYRatio = 0.68f,
    )
}

internal fun ChassisVisualSpec.activeRearAxleRatios(axleConfig: AxleConfiguration): List<Float> =
    when (axleConfig) {
        AxleConfiguration.AXLE_6X2 -> listOf(
            rearPrimaryX,
            if (nativeRearAxles == 1) rearTandemX - 0.012f else rearTandemX,
        )
        AxleConfiguration.AXLE_6X4 -> listOf(rearPrimaryX, rearTandemX)
        AxleConfiguration.AXLE_8X4 -> listOf(
            tridemConversionCenters.first,
            tridemConversionCenters.second,
            tridemConversionCenters.third,
        )
    }

/**
 * Cleanly masks out native PNG tires in [maskLeft..maskRight] up to the chassis frame line
 * and draws the dark steel C-channel chassis frame rail so replaced or lifted axles have zero
 * ghost tires behind them.
 */
internal fun DrawScope.drawChassisFrameBayMask(
    maskLeft: Float,
    maskRight: Float,
    wheelCy: Float,
    wheelR: Float,
    floorY: Float,
) {
    val maskTop = wheelCy - wheelR * 1.08f
    val bayH = (floorY + 1.dp.toPx() - maskTop).coerceAtLeast(8.dp.toPx())
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF10151E), Color(0xFF0C1017), Color(0xFF0A0D13)),
            startY = maskTop,
            endY = maskTop + bayH,
        ),
        topLeft = Offset(maskLeft, maskTop),
        size = Size((maskRight - maskLeft).coerceAtLeast(4.dp.toPx()), bayH),
        cornerRadius = CornerRadius(4.dp.toPx()),
    )
    // Continuous dark-steel C-channel chassis frame rail running across masked wheel bay
    val railY = wheelCy - wheelR * 0.64f
    val railH = wheelR * 0.30f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A)),
            startY = railY,
            endY = railY + railH,
        ),
        topLeft = Offset(maskLeft, railY),
        size = Size((maskRight - maskLeft).coerceAtLeast(4.dp.toPx()), railH),
    )
    // Upper frame lip highlight
    drawLine(
        color = Color(0xFF64748B).copy(alpha = 0.6f),
        start = Offset(maskLeft, railY),
        end = Offset(maskRight, railY),
        strokeWidth = 1.dp.toPx(),
    )
}

/**
 * Carves a realistic dark semicircular wheel-well pocket when adding a new axle wheel over
 * a factory painted skirt (e.g. Euro 4x2 -> 6x4 / 8x4) so the tire integrates into the body.
 */
internal fun DrawScope.drawWheelWellRecess(
    cx: Float,
    cy: Float,
    outerR: Float,
) {
    val archR = outerR * 1.15f
    drawArc(
        color = Color(0xFF090D14),
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(cx - archR, cy - archR),
        size = Size(archR * 2f, archR * 2f),
    )
}

internal fun DrawScope.drawRealisticAlcoaWheel(
    cx: Float,
    cy: Float,
    outerR: Float,
    withQuarterFender: Boolean = false,
    liftedMode: Boolean = false,
    healthColor: Color? = null,
) {
    val fenderStroke = (outerR * 0.20f).coerceIn(1.1f, 3.4f * density)
    val fineStroke = (outerR * 0.06f).coerceIn(0.6f, 1.1f * density)
    val lugDot = (outerR * 0.055f).coerceIn(0.45f, 1.0f * density)

    // Ground contact shadow when planted on asphalt
    if (!liftedMode) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                center = Offset(cx, cy + outerR),
                radius = outerR * 1.15f,
            ),
            topLeft = Offset(cx - outerR * 1.1f, cy + outerR * 0.72f),
            size = Size(outerR * 2.2f, outerR * 0.55f),
        )
    } else {
        // Pneumatic lift-axle compressed bellows + steel lifting bracket above wheel
        val bagW = outerR * 0.64f
        val bagH = outerR * 0.40f
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(cx - bagW / 2f, cy - outerR - bagH * 0.85f),
            size = Size(bagW, bagH),
            cornerRadius = CornerRadius((outerR * 0.16f).coerceAtLeast(1f)),
        )
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(cx - outerR * 0.85f, cy - outerR * 0.70f),
            end = Offset(cx, cy),
            strokeWidth = (outerR * 0.14f).coerceIn(0.9f, 2.2f * density),
            cap = StrokeCap.Round,
        )
    }

    // Black polymer quarter-fender arch over upper tire
    if (withQuarterFender) {
        drawArc(
            color = Color(0xFF1B212C),
            startAngle = 198f,
            sweepAngle = 144f,
            useCenter = false,
            topLeft = Offset(cx - outerR * 1.14f, cy - outerR * 1.14f),
            size = Size(outerR * 2.28f, outerR * 2.28f),
            style = Stroke(width = fenderStroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color(0xFF64748B).copy(alpha = 0.5f),
            startAngle = 212f,
            sweepAngle = 116f,
            useCenter = false,
            topLeft = Offset(cx - outerR * 1.16f, cy - outerR * 1.16f),
            size = Size(outerR * 2.32f, outerR * 2.32f),
            style = Stroke(width = fineStroke),
        )
    }

    // Michelin rubber tire outer casing + sidewall shading
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0E1117), Color(0xFF222731), Color(0xFF12151B)),
            center = Offset(cx, cy),
            radius = outerR,
        ),
        radius = outerR,
        center = Offset(cx, cy),
    )
    drawCircle(
        color = Color(0xFF334155).copy(alpha = 0.45f),
        radius = outerR * 0.82f,
        center = Offset(cx, cy),
        style = Stroke(width = fineStroke),
    )

    // 10-lug Alcoa polished aluminum wheel rim
    val rimR = outerR * 0.56f
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFCBD5E1), Color(0xFF64748B), Color(0xFFE2E8F0)),
            start = Offset(cx - rimR, cy - rimR),
            end = Offset(cx + rimR, cy + rimR),
        ),
        radius = rimR,
        center = Offset(cx, cy),
    )
    // Recessed wheel dish
    drawCircle(
        color = Color(0xFF27303F),
        radius = rimR * 0.72f,
        center = Offset(cx, cy),
    )
    // Lug nut ring
    val lugR = rimR * 0.54f
    for (i in 0 until 8) {
        val ang = (i * (2.0 * PI / 8.0)).toFloat()
        drawCircle(
            color = Color(0xFFCBD5E1),
            radius = lugDot,
            center = Offset(cx + cos(ang) * lugR, cy + sin(ang) * lugR),
        )
    }
    // Planetary drive hub cap
    drawCircle(
        color = healthColor ?: Color(0xFF475569),
        radius = rimR * 0.30f,
        center = Offset(cx, cy),
    )
    drawCircle(
        color = Color(0xFFE2E8F0).copy(alpha = 0.7f),
        radius = rimR * 0.30f,
        center = Offset(cx, cy),
        style = Stroke(width = fineStroke),
    )
}

/**
 * Renders the crisp vector steer + active drive axle wheels (`6x2` Lift-Axle, `6x4` Tandem,
 * or `8x4` Tridem) for tire-free chassis PNG sprites without any opaque cover boxes.
 */
internal fun DrawScope.drawTireFreeChassisBogies(
    spec: ChassisVisualSpec,
    truckLeft: Float,
    truckW: Float,
    truckH: Float,
    floorY: Float,
    axleConfig: AxleConfiguration,
    tireHealthAccent: Color? = null,
) {
    val wheelR = truckH * spec.wheelRadiusRatio
    val wheelCy = floorY - wheelR
    val steerX = truckLeft + truckW * spec.steerAxleX

    // Front Steer Axle Wheel
    drawRealisticAlcoaWheel(
        cx = steerX,
        cy = wheelCy,
        outerR = wheelR,
        withQuarterFender = false,
        liftedMode = false,
        healthColor = tireHealthAccent,
    )

    // Rear Drive Bogie (6x2 / 6x4 / 8x4)
    val railHeight = (wheelR * 0.22f).coerceAtLeast(1.5f)
    val railY = wheelCy - wheelR * 0.56f
    when (axleConfig) {
        AxleConfiguration.AXLE_6X2 -> {
            val x1 = truckLeft + truckW * spec.rearPrimaryX
            val x2 = truckLeft + truckW * spec.rearTandemX
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(x1 - wheelR * 0.35f, railY),
                size = Size((x2 - x1) + wheelR * 0.85f, railHeight),
            )
            drawRealisticAlcoaWheel(
                cx = x1,
                cy = wheelCy,
                outerR = wheelR,
                withQuarterFender = true,
                liftedMode = false,
                healthColor = tireHealthAccent,
            )
            drawRealisticAlcoaWheel(
                cx = x2,
                cy = wheelCy - wheelR * 0.26f,
                outerR = wheelR * 0.86f,
                withQuarterFender = false,
                liftedMode = true,
                healthColor = tireHealthAccent,
            )
        }

        AxleConfiguration.AXLE_6X4 -> {
            val x1 = truckLeft + truckW * spec.rearPrimaryX
            val x2 = truckLeft + truckW * spec.rearTandemX
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(x1 - wheelR * 0.35f, railY),
                size = Size((x2 - x1) + wheelR * 0.85f, railHeight),
            )
            drawLine(
                color = Color(0xFF475569),
                start = Offset(x1, wheelCy - wheelR * 0.28f),
                end = Offset(x2, wheelCy - wheelR * 0.28f),
                strokeWidth = (wheelR * 0.16f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round,
            )
            drawRealisticAlcoaWheel(
                cx = x1,
                cy = wheelCy,
                outerR = wheelR,
                withQuarterFender = true,
                liftedMode = false,
                healthColor = tireHealthAccent,
            )
            drawRealisticAlcoaWheel(
                cx = x2,
                cy = wheelCy,
                outerR = wheelR,
                withQuarterFender = true,
                liftedMode = false,
                healthColor = tireHealthAccent,
            )
        }

        AxleConfiguration.AXLE_8X4 -> {
            val (c1, c2, c3) = spec.tridemConversionCenters
            val wx1 = truckLeft + truckW * c1
            val wx2 = truckLeft + truckW * c2
            val wx3 = truckLeft + truckW * c3
            val triR = wheelR * 0.94f
            val triCy = floorY - triR
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(wx1 - triR * 0.30f, railY),
                size = Size((wx3 - wx1) + triR * 0.70f, railHeight),
            )
            drawLine(
                color = Color(0xFF475569),
                start = Offset(wx1, triCy - triR * 0.32f),
                end = Offset(wx3, triCy - triR * 0.32f),
                strokeWidth = (triR * 0.18f).coerceAtLeast(1.4f),
                cap = StrokeCap.Round,
            )
            listOf(wx1, wx2, wx3).forEach { wx ->
                drawRealisticAlcoaWheel(
                    cx = wx,
                    cy = triCy,
                    outerR = triR,
                    withQuarterFender = true,
                    liftedMode = false,
                    healthColor = tireHealthAccent,
                )
            }
        }
    }
}

/**
 * Reusable side-profile truck renderer pairing the painted chassis sprite with crisp
 * vector steer + drive wheels/axles for tire-free American chassis artwork across
 * thumbnails, listings, showroom cards, and auctions.
 */
@Composable
internal fun TruckChassisSideView(
    chassisType: TruckChassisType,
    @DrawableRes drawableRes: Int,
    contentDescription: String,
    livery: VehicleLivery,
    axleConfig: AxleConfiguration,
    modifier: Modifier = Modifier,
    spriteAlpha: Float = 1f,
) {
    val spec = remember(chassisType) { chassisType.visualSpec() }
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.FillBounds,
            colorFilter = livery.toColorFilter(),
            modifier = Modifier
                .fillMaxSize()
                .alpha(spriteAlpha),
        )
        if (spec.isTireFreeSprite) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawTireFreeChassisBogies(
                    spec = spec,
                    truckLeft = 0f,
                    truckW = size.width,
                    truckH = size.height,
                    floorY = size.height,
                    axleConfig = axleConfig,
                )
            }
        }
    }
}

internal fun DrawScope.drawBrushedSaddleTank(
    left: Float,
    right: Float,
    top: Float,
    height: Float,
    fuelTankGal: Int,
    fuelFillPercent: Int,
    tankHealthColor: Color?,
    enclosedInSkirt: Boolean,
) {
    val bayW = (right - left).coerceAtLeast(14.dp.toPx())
    val tankScale = when {
        fuelTankGal >= 300 -> 1.00f
        fuelTankGal >= 220 -> 0.76f
        else -> 0.56f
    }
    val actualW = bayW * tankScale
    val tankRight = right
    val tankLeft = tankRight - actualW

    if (enclosedInSkirt) {
        // On full-skirted tractors (DAF, Scania, Aero), show integrated chrome filler neck + sight telemetry strip
        val capX = tankRight - actualW * 0.16f
        drawRoundRect(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(capX - 2.2.dp.toPx(), top - 1.5.dp.toPx()),
            size = Size(4.4.dp.toPx(), 2.6.dp.toPx()),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
        // Subtle recessed skirt telemetry fuel gauge bar
        val barTop = top + height * 0.25f
        val barH = (height * 0.52f).coerceAtLeast(5.dp.toPx())
        drawRoundRect(
            color = Color(0xFF090D14).copy(alpha = 0.82f),
            topLeft = Offset(tankLeft, barTop),
            size = Size(actualW, 3.2.dp.toPx()),
            cornerRadius = CornerRadius(1.5.dp.toPx()),
        )
        val fillFrac = (fuelFillPercent / 100f).coerceIn(0.08f, 1f)
        drawRoundRect(
            color = tankHealthColor ?: Color(0xFF22D3EE),
            topLeft = Offset(tankLeft + 0.6.dp.toPx(), barTop + 0.5.dp.toPx()),
            size = Size((actualW - 1.2.dp.toPx()) * fillFrac, 2.2.dp.toPx()),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
        if (tankHealthColor != null) {
            drawCircle(
                color = tankHealthColor,
                radius = (barH * 0.22f).coerceAtMost(2.5.dp.toPx()),
                center = Offset(capX, top + 1.dp.toPx()),
            )
        }
        return
    }

    // Exposed black steel air-brake reservoir cylinders when compact 180g tank leaves frame space
    if (tankScale < 0.80f && bayW - actualW > 7.dp.toPx()) {
        val airLeft = left + 1.5.dp.toPx()
        val airW = (tankLeft - airLeft - 2.5.dp.toPx()).coerceAtLeast(5.dp.toPx())
        for (row in 0..1) {
            val ay = top + 1.5.dp.toPx() + row * (height * 0.44f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF334155), Color(0xFF0F172A)),
                    startY = ay,
                    endY = ay + height * 0.36f,
                ),
                topLeft = Offset(airLeft, ay),
                size = Size(airW, height * 0.36f),
                cornerRadius = CornerRadius(height * 0.18f),
            )
        }
    }

    // Main brushed stainless/aluminum D-tank cylindrical body
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF475569),
                Color(0xFFCBD5E1),
                Color(0xFFF8FAFC),
                Color(0xFF94A3B8),
                Color(0xFF1E293B),
            ),
            startY = top,
            endY = top + height,
        ),
        topLeft = Offset(tankLeft, top),
        size = Size(actualW, height),
        cornerRadius = CornerRadius(height * 0.38f),
    )

    // Raised treaded step deck on 320 gal long-haul tanks
    if (fuelTankGal >= 300) {
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(tankLeft + actualW * 0.12f, top - 1.8.dp.toPx()),
            size = Size(actualW * 0.76f, 2.2.dp.toPx()),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
    }

    // Heavy black rubber-lined stainless mounting straps
    val strapCount = if (fuelTankGal >= 300) 3 else 2
    for (s in 0 until strapCount) {
        val sx = tankLeft + actualW * (if (strapCount == 3) (0.20f + s * 0.30f) else (0.28f + s * 0.44f))
        drawLine(
            color = Color(0xFF0F172A),
            start = Offset(sx, top - 0.5.dp.toPx()),
            end = Offset(sx, top + height + 0.5.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
        )
        drawLine(
            color = Color(0xFFCBD5E1).copy(alpha = 0.65f),
            start = Offset(sx + 0.7.dp.toPx(), top),
            end = Offset(sx + 0.7.dp.toPx(), top + height),
            strokeWidth = 0.6.dp.toPx(),
        )
    }

    // Chrome fuel filler cap on upper shoulder
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(tankRight - actualW * 0.24f, top - 2.dp.toPx()),
        size = Size(4.dp.toPx(), 2.4.dp.toPx()),
        cornerRadius = CornerRadius(1.dp.toPx()),
    )

    // Integrated vertical diesel sight-gauge along front tank end
    val gaugeX = tankRight - 4.5.dp.toPx()
    val gaugeTop = top + 2.dp.toPx()
    val gaugeH = (height - 4.dp.toPx()).coerceAtLeast(4.dp.toPx())
    drawRoundRect(
        color = Color(0xFF0B111A),
        topLeft = Offset(gaugeX, gaugeTop),
        size = Size(2.6.dp.toPx(), gaugeH),
        cornerRadius = CornerRadius(1.dp.toPx()),
    )
    val fillFrac = (fuelFillPercent / 100f).coerceIn(0.08f, 1f)
    val fillH = gaugeH * fillFrac
    drawRoundRect(
        color = tankHealthColor ?: Color(0xFF22D3EE),
        topLeft = Offset(gaugeX + 0.4.dp.toPx(), gaugeTop + (gaugeH - fillH)),
        size = Size(1.8.dp.toPx(), fillH),
        cornerRadius = CornerRadius(0.8.dp.toPx()),
    )
}

internal fun DrawScope.drawCoiledGladhandHoses(
    pogoX: Float,
    pogoTopY: Float,
    pogoBottomY: Float,
    deckCouplerX: Float,
    cablingPackage: CablingPackage,
    cablingHealthColor: Color?,
) {
    // Stainless steel pogo stick pole with top T-bracket
    drawLine(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF1F5F9), Color(0xFF64748B)),
            startY = pogoTopY,
            endY = pogoBottomY,
        ),
        start = Offset(pogoX, pogoBottomY),
        end = Offset(pogoX, pogoTopY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(pogoX - 3.5.dp.toPx(), pogoTopY + 1.dp.toPx()),
        end = Offset(pogoX + 1.5.dp.toPx(), pogoTopY + 1.dp.toPx()),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
    )

    val hoseColors = listOf(
        Color(0xFFDC2626), // Red Emergency Air Coil
        Color(0xFF2563EB), // Blue Service Air Coil
        Color(0xFF1F2937), // Heavy Black 7-Way ABS Harness
        Color(0xFF06B6D4), // High-Amp Reefer Aux Coil
        HighwayGold,       // Braided Hydraulic Wet-Kit + Smart Telemetry
    )

    for (i in 0 until cablingPackage.coilCount) {
        val startX = pogoX - (i % 2) * 1.3.dp.toPx()
        val startY = pogoTopY + (1.5 + i * 2.1).dp.toPx()
        val endX = deckCouplerX + (i * 2.1).dp.toPx()
        val endY = pogoBottomY

        val coilPath = Path().apply {
            moveTo(startX, startY)
            val steps = 38
            val coilLoops = 7.0f
            val amp = (1.7 + (i % 2) * 0.35).dp.toPx()
            for (s in 1..steps) {
                val t = s / steps.toFloat()
                val baseX = startX + (endX - startX) * t
                val sag = sin(t * PI).toFloat() * (10.0 + i * 2.0).dp.toPx()
                val baseY = startY + (endY - startY) * t + sag
                val spiralOffset = sin(t * coilLoops * 2f * PI.toFloat()) * amp * sin(t * PI).toFloat()
                lineTo(baseX + spiralOffset * 0.4f, baseY + spiralOffset)
            }
        }
        val wireColor = if (i == 0 && cablingHealthColor != null) cablingHealthColor else hoseColors[i]
        drawPath(
            path = coilPath,
            color = wireColor,
            style = Stroke(
                width = 1.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        drawCircle(
            color = wireColor,
            radius = 1.7.dp.toPx(),
            center = Offset(endX, endY),
        )
    }
}

internal fun DrawScope.drawAeroFairingAndSkirts(
    spec: ChassisVisualSpec,
    truckLeft: Float,
    truckTop: Float,
    truckW: Float,
    truckH: Float,
    coatColor: Color,
) {
    // 1. Cab-matched contoured roof aero deflector behind cab sleeper roof
    val roofBackX = truckLeft + truckW * spec.cabRoofBackX
    val roofFrontX = truckLeft + truckW * spec.cabRoofFrontX
    val roofTopY = truckTop + truckH * spec.cabRoofTopYRatio
    val fairingPath = Path().apply {
        moveTo(roofBackX - 3.dp.toPx(), roofTopY + truckH * 0.05f)
        quadraticTo(
            (roofBackX + roofFrontX) * 0.42f,
            roofTopY - 4.dp.toPx(),
            roofFrontX,
            roofTopY + 1.dp.toPx(),
        )
        lineTo(roofFrontX - 2.dp.toPx(), roofTopY + truckH * 0.07f)
        close()
    }
    drawPath(
        path = fairingPath,
        brush = Brush.verticalGradient(
            colors = listOf(coatColor.copy(alpha = 0.85f), coatColor.copy(alpha = 0.45f)),
            startY = roofTopY - 4.5.dp.toPx(),
            endY = roofTopY + truckH * 0.08f,
        ),
    )
    drawPath(
        path = fairingPath,
        color = Color.White.copy(alpha = 0.35f),
        style = Stroke(width = 0.8.dp.toPx()),
    )

    // 2. Lower composite aero chassis side-skirt panel ONLY on open-frame chassis (or LED markers on factory-skirted)
    val skLeft = truckLeft + truckW * spec.skirtStartX
    val skRight = truckLeft + truckW * spec.skirtEndX
    val skTop = truckTop + truckH * spec.skirtTopYRatio
    val skBottom = truckTop + truckH * spec.skirtBottomYRatio
    val skW = (skRight - skLeft).coerceAtLeast(12.dp.toPx())
    val skH = (skBottom - skTop).coerceAtLeast(8.dp.toPx())

    if (!spec.hasFactoryLowerSkirt) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    coatColor.copy(alpha = 0.88f),
                    coatColor.copy(alpha = 0.65f),
                    Color(0xFF0F172A),
                ),
                startY = skTop,
                endY = skBottom,
            ),
            topLeft = Offset(skLeft, skTop),
            size = Size(skW, skH),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        drawLine(
            color = Color(0xFF090D14),
            start = Offset(skLeft + 1.dp.toPx(), skBottom),
            end = Offset(skRight - 1.dp.toPx(), skBottom),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // 3 amber LED clearance lamps along the lower skirt edge
    for (m in 0..2) {
        val mx = skLeft + skW * (0.20f + m * 0.30f)
        val my = skTop + skH * 0.72f
        drawRoundRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(mx - 1.8.dp.toPx(), my),
            size = Size(3.6.dp.toPx(), 1.5.dp.toPx()),
            cornerRadius = CornerRadius(0.75.dp.toPx()),
        )
    }
}

internal fun DrawScope.drawChromeExhaustStack(
    spec: ChassisVisualSpec,
    truckLeft: Float,
    truckTop: Float,
    truckW: Float,
    truckH: Float,
    stage: Int,
) {
    val sx = truckLeft + truckW * spec.stackX
    val topY = truckTop + truckH * spec.stackTopYRatio
    val botY = truckTop + truckH * spec.stackBottomYRatio
    val stackW = (if (stage >= 3) 3.8 else 2.8).dp.toPx()

    val pipePath = Path().apply {
        moveTo(sx - 2.6.dp.toPx(), topY - 3.5.dp.toPx())
        quadraticTo(sx, topY - 3.5.dp.toPx(), sx, topY + 3.dp.toPx())
        lineTo(sx, botY)
    }
    drawPath(
        path = pipePath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF475569)),
            startX = sx - stackW,
            endX = sx + stackW,
        ),
        style = Stroke(width = stackW, cap = StrokeCap.Round),
    )

    val shieldTop = topY + (botY - topY) * 0.25f
    val shieldH = (botY - topY) * 0.56f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF64748B), Color(0xFFE2E8F0), Color(0xFF334155)),
            startX = sx - stackW * 0.85f,
            endX = sx + stackW * 0.85f,
        ),
        topLeft = Offset(sx - stackW * 0.72f, shieldTop),
        size = Size(stackW * 1.44f, shieldH),
        cornerRadius = CornerRadius(1.5.dp.toPx()),
    )
}

internal fun DrawScope.drawMechanicalCutaway(
    spec: ChassisVisualSpec,
    truckLeft: Float,
    truckTop: Float,
    truckW: Float,
    truckH: Float,
    floorY: Float,
    axleConfig: AxleConfiguration,
    cablingPackage: CablingPackage,
    enginePowerBars: Int,
    showHealthTint: Boolean,
    partColorFor: (TruckPartType) -> Color,
) {
    val engL = truckLeft + truckW * spec.engineLeftX
    val engR = truckLeft + truckW * spec.engineRightX
    val engT = truckTop + truckH * spec.engineTopYRatio
    val engB = truckTop + truckH * spec.engineBottomYRatio
    val engW = (engR - engL).coerceAtLeast(22.dp.toPx())
    val engH = (engB - engT).coerceAtLeast(16.dp.toPx())

    val blockColor = if (showHealthTint) partColorFor(TruckPartType.ENGINE_BLOCK) else Color(0xFFF97316)
    val turboColor = if (showHealthTint) partColorFor(TruckPartType.TURBO_INTERCOOLER) else ElectricCyan
    val transColor = if (showHealthTint) partColorFor(TruckPartType.TRANSMISSION_CLUTCH) else Color(0xFF60A5FA)
    val radColor = if (showHealthTint) partColorFor(TruckPartType.COOLING_EXHAUST) else Color(0xFF38BDF8)
    val brakeColor = if (showHealthTint) partColorFor(TruckPartType.AIR_BRAKES) else Color(0xFF94A3B8)
    val axleColor = if (showHealthTint) partColorFor(TruckPartType.AXLE_SUSPENSION) else HighwayGold
    val fuelColor = if (showHealthTint) partColorFor(TruckPartType.FUEL_TANKS_LINES) else Color(0xFF22D3EE)

    // 1. Frame rails running full length from rear bumper to front grille
    val railY = floorY - truckH * 0.25f
    drawLine(
        color = Color(0xFF94A3B8).copy(alpha = 0.7f),
        start = Offset(truckLeft + truckW * 0.04f, railY),
        end = Offset(truckLeft + truckW * spec.grilleX, railY),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // 2. Front Aluminum Radiator & Charge-Air Intercooler Core behind grille
    val radX = truckLeft + truckW * (spec.grilleX - 0.032f)
    drawRoundRect(
        color = radColor.copy(alpha = 0.28f),
        topLeft = Offset(radX, engT),
        size = Size(5.dp.toPx(), engH * 0.85f),
        cornerRadius = CornerRadius(1.5.dp.toPx()),
    )
    drawRoundRect(
        color = radColor,
        topLeft = Offset(radX, engT),
        size = Size(5.dp.toPx(), engH * 0.85f),
        cornerRadius = CornerRadius(1.5.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx()),
    )

    // 3. Diesel Engine Block + Valve Cover Ribs
    val blockLeft = engL + engW * 0.22f
    val blockW = engW * 0.56f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(blockColor.copy(alpha = 0.85f), Color(0xFF1E293B)),
            startY = engT + engH * 0.12f,
            endY = engB,
        ),
        topLeft = Offset(blockLeft, engT + engH * 0.16f),
        size = Size(blockW, engH * 0.62f),
        cornerRadius = CornerRadius(3.dp.toPx()),
    )
    drawRoundRect(
        color = blockColor,
        topLeft = Offset(blockLeft, engT + engH * 0.16f),
        size = Size(blockW, engH * 0.62f),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx()),
    )
    val cylCount = if (enginePowerBars >= 3) 6 else 4
    for (c in 0 until cylCount) {
        val cx = blockLeft + blockW * ((c + 0.6f) / (cylCount + 0.2f))
        drawLine(
            color = Color(0xFFF8FAFC).copy(alpha = 0.8f),
            start = Offset(cx, engT + engH * 0.19f),
            end = Offset(cx, engT + engH * 0.34f),
            strokeWidth = 1.3.dp.toPx(),
        )
    }

    // 4. Turbocharger Snail & Charge-Air Pipe
    val turboX = blockLeft + blockW * 0.28f
    val turboY = engT + engH * 0.36f
    drawCircle(
        color = turboColor.copy(alpha = 0.35f),
        radius = (4.0 + enginePowerBars).dp.toPx(),
        center = Offset(turboX, turboY),
    )
    drawCircle(
        color = turboColor,
        radius = (4.0 + enginePowerBars).dp.toPx(),
        center = Offset(turboX, turboY),
        style = Stroke(width = 1.4.dp.toPx()),
    )
    drawLine(
        color = turboColor,
        start = Offset(turboX, turboY),
        end = Offset(radX, engT + engH * 0.26f),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // 5. Gearbox / Transmission Housing + Driveshaft to Active Rear Differentials
    val gboxLeft = engL - engW * 0.16f
    val gboxW = (blockLeft - gboxLeft).coerceAtLeast(9.dp.toPx())
    val gboxRect = Rect(gboxLeft, engT + engH * 0.36f, gboxLeft + gboxW, engT + engH * 0.72f)
    drawRoundRect(
        color = transColor.copy(alpha = 0.45f),
        topLeft = gboxRect.topLeft,
        size = gboxRect.size,
        cornerRadius = CornerRadius(2.5.dp.toPx()),
    )
    drawRoundRect(
        color = transColor,
        topLeft = gboxRect.topLeft,
        size = gboxRect.size,
        cornerRadius = CornerRadius(2.5.dp.toPx()),
        style = Stroke(width = 1.3.dp.toPx()),
    )

    val wheelR = truckH * spec.wheelRadiusRatio
    val wheelCy = floorY - wheelR
    val activeRearRatios = spec.activeRearAxleRatios(axleConfig)
    val driveCenters = activeRearRatios.map { truckLeft + truckW * it }
    val rearDiffX = driveCenters.first()

    drawLine(
        color = Color(0xFFE2E8F0),
        start = Offset(gboxLeft, gboxRect.center.y),
        end = Offset(rearDiffX, wheelCy),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // Differential pumpkins & Brake Drums dead-center inside every active wheel hub
    val allWheelCenters = driveCenters + (truckLeft + truckW * spec.steerAxleX)
    allWheelCenters.forEachIndexed { idx, wx ->
        val cy = if (axleConfig == AxleConfiguration.AXLE_6X2 && idx == 1) wheelCy - wheelR * 0.28f else wheelCy
        drawCircle(
            color = brakeColor.copy(alpha = 0.35f),
            radius = 5.2.dp.toPx(),
            center = Offset(wx, cy),
        )
        drawCircle(
            color = if (idx < driveCenters.size) axleColor else brakeColor,
            radius = 5.2.dp.toPx(),
            center = Offset(wx, cy),
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }

    // 6. High-pressure diesel supply rail from tank bay to engine block
    val tankMidX = truckLeft + truckW * ((spec.tankStartX + spec.tankEndX) * 0.5f)
    val tankY = truckTop + truckH * (spec.tankTopYRatio + spec.tankHeightRatio * 0.4f)
    drawLine(
        color = fuelColor,
        start = Offset(tankMidX, tankY),
        end = Offset(blockLeft + blockW * 0.5f, engB - 2.dp.toPx()),
        strokeWidth = 1.3.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
    )

    val cabLineX = truckLeft + truckW * spec.pogoMastX
    val lineTop = truckTop + truckH * spec.pogoTopYRatio
    if (cablingPackage.coilCount >= 4) {
        drawCircle(
            color = cablingPackage.accentColor,
            radius = 2.8.dp.toPx(),
            center = Offset(cabLineX, lineTop),
        )
    }
}

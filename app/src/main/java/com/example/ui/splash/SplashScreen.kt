package com.example.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.SkyMid
import com.example.ui.theme.SkyTop
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.86f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        )
    }
    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
    }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
        )
        delay(220L)
        onFinished()
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("splash_screen")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(SkyTop, SkyMid, NightBase),
                    ),
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 32.dp),
        ) {
            // Centered Developer Studio Logo
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(logoAlpha.value)
                    .scale(logoScale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                DeveloperLogoMark(modifier = Modifier.size(112.dp))

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = stringResource(id = R.string.dev_studio_name),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        letterSpacing = 5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = TextPrimary,
                    modifier = Modifier.testTag("developer_logo_title"),
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(id = R.string.dev_studio_sub),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 6.sp,
                    ),
                    color = HighwayGold,
                )
            }

            // Bottom loading bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
                    .alpha(logoAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(PillBorder),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0.05f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(HighwayGold, ElectricCyan),
                                ),
                            ),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(id = R.string.splash_loading_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextKicker,
                )
            }
        }
    }
}

@Composable
private fun DeveloperLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Subtle cyan ambient glow behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricCyan.copy(alpha = 0.22f),
                    HighwayGold.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = w * 0.62f,
            ),
            center = Offset(cx, cy),
            radius = w * 0.62f,
        )

        // Outer hexagonal frame
        val hexPath = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.88f, h * 0.29f)
            lineTo(w * 0.88f, h * 0.71f)
            lineTo(cx, h * 0.92f)
            lineTo(w * 0.12f, h * 0.71f)
            lineTo(w * 0.12f, h * 0.29f)
            close()
        }
        drawPath(
            path = hexPath,
            color = Color(0xFF141B23),
        )
        drawPath(
            path = hexPath,
            color = HighwayGold.copy(alpha = 0.88f),
            style = Stroke(width = 3.dp.toPx()),
        )

        // Stylized Axle + Wheel Hub + Highway Twin Wings
        val axleY = cy + h * 0.06f
        drawLine(
            color = ElectricCyan,
            start = Offset(w * 0.24f, axleY),
            end = Offset(w * 0.76f, axleY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Left & Right dual wheel blocks
        drawRoundRect(
            color = TextPrimary,
            topLeft = Offset(w * 0.22f, axleY - h * 0.09f),
            size = Size(w * 0.09f, h * 0.18f),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        drawRoundRect(
            color = TextPrimary,
            topLeft = Offset(w * 0.69f, axleY - h * 0.09f),
            size = Size(w * 0.09f, h * 0.18f),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )

        // Upward golden A-frame / highway spire above the axle
        val spirePath = Path().apply {
            moveTo(cx, h * 0.23f)
            lineTo(w * 0.68f, axleY - h * 0.06f)
            lineTo(w * 0.56f, axleY - h * 0.06f)
            lineTo(cx, h * 0.39f)
            lineTo(w * 0.44f, axleY - h * 0.06f)
            lineTo(w * 0.32f, axleY - h * 0.06f)
            close()
        }
        drawPath(path = spirePath, color = HighwayGold)
    }
}

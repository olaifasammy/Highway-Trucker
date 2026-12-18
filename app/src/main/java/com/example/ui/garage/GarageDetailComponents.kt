package com.example.ui.garage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
internal fun AssetDetailTopBar(
    unitCode: String,
    title: String,
    subtitle: String,
    accent: Color,
    capitalDollars: Int,
    onBack: () -> Unit,
    backTag: String = "garage_detail_back_button",
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag(backTag),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = PillSurface,
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_back_to_fleet_list),
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                UnitCodeChip(code = unitCode, accent = accent)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        CapitalBadgePill(amountDollars = capitalDollars)
    }
}

@Composable
internal fun TruckHeroBayCard(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
) {
    val projectedMpg = String.format(Locale.US, "%.1f", truck.effectiveMpg(attachedTrailer))
    val grossLbs = truck.tareWeightLbs + (attachedTrailer?.let { it.tareWeightLbs + it.maxPayloadLbs } ?: 0)
    val grossK = String.format(Locale.US, "%.1fk", grossLbs / 1000f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("garage_detail_hero_bay"),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .bayFloorBackground(),
            ) {
                val bayW = maxWidth
                val truckH = minOf(74.dp, bayW / 5.15f)
                val truckW = truckH * truck.aspectRatio
                val floorPadding = 16.dp

                val targetTruckX = if (attachedTrailer != null) {
                    val trailerH = truckH * attachedTrailer.heightToTruckRatio
                    val trailerW = trailerH * attachedTrailer.aspectRatio
                    val overlap = truckW * (truck.cabWallRatio + attachedTrailer.noseInsetRatio)
                    val totalW = (trailerW - overlap) + truckW
                    val rigStart = ((bayW - totalW) / 2f).coerceAtLeast(4.dp)
                    rigStart + (trailerW - overlap)
                } else {
                    (bayW - truckW) / 2f
                }

                val animatedTruckX by animateDpAsState(
                    targetValue = targetTruckX,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "detail_truck_bay_x",
                )

                TruckChassisSideView(
                    chassisType = truck.chassisType,
                    drawableRes = truck.drawableRes,
                    contentDescription = truck.name,
                    livery = truck.livery,
                    axleConfig = truck.axleConfig,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = floorPadding)
                        .offset(x = animatedTruckX)
                        .size(width = truckW, height = truckH)
                        .testTag("garage_bay_truck_image"),
                )

                CoupledTrailerOverlay(
                    attachedTrailer = attachedTrailer,
                    truckH = truckH,
                    truckW = truckW,
                    cabWallRatio = truck.cabWallRatio,
                    animatedTruckX = animatedTruckX,
                    floorPadding = floorPadding,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryMetricTile(
                    label = "EST. MPG",
                    value = projectedMpg,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "LOADED WT",
                    value = grossK,
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "CONDITION",
                    value = "${truck.overallCondition}%",
                    accent = conditionColor(truck.overallCondition),
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "FUEL",
                    value = "${truck.fuelPercent}%",
                    accent = if (truck.fuelPercent <= truck.fuelReservePercent) HighwayGold else Color(0xFF4ADE80),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun TrailerHeroBayCard(
    trailer: GarageTrailer,
    ownerTruck: GarageTruck?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("garage_detail_hero_bay"),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .bayFloorBackground(),
            ) {
                val maxBoxW = minOf(maxWidth * 0.80f, 292.dp)
                val trailerH = minOf(88.dp, maxBoxW / trailer.aspectRatio)
                val trailerW = trailerH * trailer.aspectRatio
                Image(
                    painter = painterResource(id = trailer.drawableRes),
                    contentDescription = trailer.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = trailer.livery.toColorFilter(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .size(width = trailerW, height = trailerH)
                        .testTag("garage_bay_trailer_image"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryMetricTile(
                    label = "ASSIGNED",
                    value = ownerTruck?.unitCode ?: "Yard",
                    accent = ownerTruck?.accentColor ?: TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "CAPACITY",
                    value = trailer.capacityLabel,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "CONDITION",
                    value = "${trailer.overallCondition}%",
                    accent = conditionColor(trailer.overallCondition),
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricTile(
                    label = "DOT INSP.",
                    value = "${trailer.dotDaysRemaining}d",
                    accent = if (trailer.dotDaysRemaining <= 21) HighwayGold else Color(0xFF4ADE80),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CoupledTrailerOverlay(
    attachedTrailer: GarageTrailer?,
    truckH: Dp,
    truckW: Dp,
    cabWallRatio: Float,
    animatedTruckX: Dp,
    floorPadding: Dp,
    modifier: Modifier = Modifier,
) {
    var lastTrailer by remember { mutableStateOf(attachedTrailer) }
    if (attachedTrailer != null) {
        lastTrailer = attachedTrailer
    }
    val visibleTrailer = attachedTrailer ?: lastTrailer ?: return

    val trailerH = truckH * visibleTrailer.heightToTruckRatio
    val trailerW = trailerH * visibleTrailer.aspectRatio
    val overlap = truckW * (cabWallRatio + visibleTrailer.noseInsetRatio)
    val trailerX = animatedTruckX - (trailerW - overlap)

    Box(
        modifier = modifier
            .padding(bottom = floorPadding)
            .offset(x = trailerX),
    ) {
        AnimatedVisibility(
            visible = attachedTrailer != null,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it / 4 }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it / 4 }),
        ) {
            Image(
                painter = painterResource(id = visibleTrailer.drawableRes),
                contentDescription = visibleTrailer.name,
                contentScale = ContentScale.Fit,
                colorFilter = visibleTrailer.livery.toColorFilter(),
                modifier = Modifier
                    .size(width = trailerW, height = trailerH)
                    .testTag("garage_bay_coupled_trailer"),
            )
        }
    }
}

private fun Modifier.bayFloorBackground(): Modifier =
    this
        .background(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF171E29), Color(0xFF12161E), Color(0xFF0E1218)),
            ),
        )
        .drawBehind {
            val floorY = size.height - 16.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.36f),
                    radius = size.width * 0.46f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.36f),
                radius = size.width * 0.46f,
            )
            drawLine(
                color = Color(0xFF2B3544),
                start = Offset(10.dp.toPx(), floorY),
                end = Offset(size.width - 10.dp.toPx(), floorY),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawLine(
                color = HighwayGold.copy(alpha = 0.32f),
                start = Offset(18.dp.toPx(), floorY + 6.dp.toPx()),
                end = Offset(size.width - 18.dp.toPx(), floorY + 6.dp.toPx()),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
            )
        }

@Composable
private fun TelemetryMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = TextKicker,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun <T> DetailTabStrip(
    tabs: List<Pair<T, String>>,
    selectedTab: T,
    tagPrefix: String,
    onSelectTab: (T) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { index, (tab, title) ->
                val selected = tab == selectedTab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("${tagPrefix}_$index"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(0xFF1A2535) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)) else null,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = if (selected) ElectricCyan else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsGroupCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
internal fun SelectableOptionCard(
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.11f) else Color(0xFF0E131B),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) accent else PillBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextSecondary,
                )
            }
            if (badge != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) accent.copy(alpha = 0.18f) else PillSurface,
                    border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.5f) else PillBorder),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (selected) accent else TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            if (selected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun HealthGaugeRow(
    label: String,
    percent: Int,
) {
    val barColor = conditionColor(percent)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = TextPrimary,
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = barColor,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = Color(0xFF1D2430),
        )
    }
}

@Composable
internal fun LedgerSpecRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun LockedHardwareCard(
    title: String,
    lockReason: String,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A0D13),
        border = BorderStroke(1.dp, PillBorder.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Unavailable for chassis",
                tint = TextSecondary.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                    color = TextSecondary.copy(alpha = 0.6f),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = lockReason,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                    color = Color(0xFFF87171).copy(alpha = 0.8f),
                )
            }
        }
    }
}

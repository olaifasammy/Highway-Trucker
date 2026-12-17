package com.example.ui.garage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun GarageFleetListView(
    uiState: GarageUiState,
    onSelectFilter: (GarageTruckFilter) -> Unit,
    onOpenTruck: (String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleTrucks = when (uiState.garageFilter) {
        GarageTruckFilter.ALL -> uiState.trucks
        GarageTruckFilter.COUPLED -> uiState.trucks.filter { it.attachedTrailerId != null }
        GarageTruckFilter.SOLO -> uiState.trucks.filter { it.attachedTrailerId == null }
    }
    val coupledCount = uiState.trucks.count { it.attachedTrailerId != null }
    val soloCount = uiState.trucks.size - coupledCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        FleetListHeaderRow(
            uiState = uiState,
            onExit = onExit,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips for Owned Trucks (All / Coupled / Solo) + Storage indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterPillChip(
                label = "All (${uiState.trucks.size})",
                selected = uiState.garageFilter == GarageTruckFilter.ALL,
                tag = "garage_filter_all",
                onClick = { onSelectFilter(GarageTruckFilter.ALL) },
            )
            FilterPillChip(
                label = "Coupled ($coupledCount)",
                selected = uiState.garageFilter == GarageTruckFilter.COUPLED,
                tag = "garage_filter_coupled",
                onClick = { onSelectFilter(GarageTruckFilter.COUPLED) },
            )
            FilterPillChip(
                label = "Solo ($soloCount)",
                selected = uiState.garageFilter == GarageTruckFilter.SOLO,
                tag = "garage_filter_solo",
                onClick = { onSelectFilter(GarageTruckFilter.SOLO) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Storage notice banner explaining trailers live in Company Storage
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF101622),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warehouse,
                    contentDescription = null,
                    tint = Color(0xFF8B7CFA),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${uiState.trailersInStorageCount} of ${uiState.trailers.size} trailers staged in Company Storage — open any truck to pull a trailer.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("garage_assets_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "section_tractors") {
                AssetSectionHeader(
                    title = stringResource(id = R.string.garage_owned_tractors),
                    hint = stringResource(id = R.string.garage_list_hint),
                )
            }

            if (visibleTrucks.isEmpty()) {
                item(key = "empty_filter") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF12161E),
                        border = BorderStroke(1.dp, PillBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "No tractors match this filter",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Switch filters or open a truck to couple a trailer from Company Storage.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = TextSecondary,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = visibleTrucks,
                    key = { "truck_${it.id}" },
                ) { truck ->
                    OwnedTruckListRow(
                        truck = truck,
                        attachedTrailer = uiState.trailerForTruck(truck),
                        assignedDriver = uiState.driverForTruck(truck),
                        onClick = { onOpenTruck(truck.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FleetListHeaderRow(
    uiState: GarageUiState,
    onExit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(HighwayGold.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Garage,
                contentDescription = null,
                tint = HighwayGold,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(id = R.string.garage_title),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${uiState.trucks.size} Owned Tractors · ${uiState.avgTruckCondition}% Avg Cond",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        CapitalBadgePill(amountDollars = uiState.companyCapitalDollars)

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onExit)
                .testTag("garage_exit_button"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(30.dp),
                shape = CircleShape,
                color = PillSurface,
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_exit_garage),
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnedTruckListRow(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
    assignedDriver: FleetDriver?,
    onClick: () -> Unit,
) {
    val condColor = conditionColor(truck.overallCondition)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("garage_truck_${truck.id}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(
            width = 1.dp,
            color = if (attachedTrailer != null) attachedTrailer.accentColor.copy(alpha = 0.45f) else PillBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Thumbnail bay: renders solo truck OR full coupled truck+trailer when hitched!
            BoxWithConstraints(
                modifier = Modifier
                    .width(if (attachedTrailer != null) 126.dp else 96.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF18202D), Color(0xFF0E131B)),
                        ),
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp),
            ) {
                if (attachedTrailer != null) {
                    val bayW = maxWidth
                    val truckH = minOf(38.dp, bayW / 5.15f)
                    val truckW = truckH * truck.aspectRatio
                    val trailerH = truckH * attachedTrailer.heightToTruckRatio
                    val trailerW = trailerH * attachedTrailer.aspectRatio
                    val overlap = truckW * (truck.cabWallRatio + attachedTrailer.noseInsetRatio)
                    val totalW = (trailerW - overlap) + truckW
                    val rigStart = ((bayW - totalW) / 2f).coerceAtLeast(0.dp)
                    val truckX = rigStart + (trailerW - overlap)

                    Image(
                        painter = painterResource(id = truck.drawableRes),
                        contentDescription = truck.name,
                        contentScale = ContentScale.Fit,
                        colorFilter = truck.livery.toColorFilter(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = truckX)
                            .size(width = truckW, height = truckH),
                    )
                    Image(
                        painter = painterResource(id = attachedTrailer.drawableRes),
                        contentDescription = attachedTrailer.name,
                        contentScale = ContentScale.Fit,
                        colorFilter = attachedTrailer.livery.toColorFilter(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = rigStart)
                            .size(width = trailerW, height = trailerH)
                            .testTag("garage_row_coupled_${truck.id}"),
                    )
                } else {
                    Image(
                        painter = painterResource(id = truck.drawableRes),
                        contentDescription = truck.name,
                        contentScale = ContentScale.Fit,
                        colorFilter = truck.livery.toColorFilter(),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UnitCodeChip(code = truck.unitCode, accent = truck.accentColor)
                    Text(
                        text = truck.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${truck.chassisClass} · ${truck.dispatchPolicy.label}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val hitchLabel = if (attachedTrailer != null) {
                        "${attachedTrailer.unitCode} · ${attachedTrailer.name}"
                    } else {
                        stringResource(id = R.string.garage_solo_badge)
                    }
                    MicroStatusPill(
                        text = hitchLabel,
                        accent = attachedTrailer?.accentColor ?: TextSecondary,
                        icon = if (attachedTrailer != null) Icons.Rounded.Link else null,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (assignedDriver != null) ElectricCyan else TextKicker,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = assignedDriver?.name?.substringBefore(" ")
                                ?: stringResource(id = R.string.garage_unassigned_driver),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (assignedDriver != null) TextPrimary else TextKicker,
                            maxLines = 1,
                        )
                    }

                    Text(
                        text = "${truck.overallCondition}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = condColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(id = R.string.cd_open_asset_settings),
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun FilterPillChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(50),
        color = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color(0xFF12161E),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) ElectricCyan else PillBorder,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = if (selected) ElectricCyan else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

@Composable
internal fun AssetSectionHeader(
    title: String,
    hint: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 1.1.sp,
            ),
            color = TextKicker,
            fontWeight = FontWeight.Bold,
        )
        if (hint.isNotEmpty()) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = TextSecondary,
            )
        }
    }
}

@Composable
internal fun CapitalBadgePill(
    amountDollars: Int,
    modifier: Modifier = Modifier,
) {
    val formatted = NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }.format(amountDollars)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color(0xFF13221A),
        border = BorderStroke(1.dp, Color(0xFF17B26A).copy(alpha = 0.45f)),
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = Color(0xFF4ADE80),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
internal fun UnitCodeChip(
    code: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
            ),
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun MicroStatusPill(
    text: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(11.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun conditionColor(percent: Int): Color = when {
    percent >= 88 -> Color(0xFF4ADE80)
    percent >= 72 -> HighwayGold
    else -> Color(0xFFF87171)
}

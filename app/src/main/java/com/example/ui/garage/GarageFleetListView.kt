package com.example.ui.garage

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private const val GARAGE_PAGE_SIZE = 15

@Composable
internal fun GarageFleetListView(
    uiState: GarageUiState,
    onSelectFilter: (GarageTruckFilter) -> Unit,
    onOpenTruck: (String) -> Unit,
    onOpenTruckWorkshop: (String) -> Unit,
    onRefuelTruck: (String) -> Unit = {},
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

    val totalPages = ((visibleTrucks.size + GARAGE_PAGE_SIZE - 1) / GARAGE_PAGE_SIZE).coerceAtLeast(1)
    var currentPage by remember(uiState.garageFilter, visibleTrucks.size) { mutableIntStateOf(0) }
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val pageStart = safePage * GARAGE_PAGE_SIZE
    val pagedTrucks = visibleTrucks.drop(pageStart).take(GARAGE_PAGE_SIZE)
    var toggledTruckId by remember { mutableStateOf<String?>(null) }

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
            contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    items = pagedTrucks,
                    key = { "truck_${it.id}" },
                ) { truck ->
                    OwnedTruckListRow(
                        truck = truck,
                        attachedTrailer = uiState.trailerForTruck(truck),
                        assignedDriver = uiState.driverForTruck(truck),
                        isToggled = toggledTruckId == truck.id,
                        onToggle = {
                            toggledTruckId = if (toggledTruckId == truck.id) null else truck.id
                        },
                        onOpenDetails = { onOpenTruck(truck.id) },
                        onOpenWorkshop = { onOpenTruckWorkshop(truck.id) },
                        onRefuel = { onRefuelTruck(truck.id) },
                    )
                }

                item(key = "garage_pagination_bar") {
                    GaragePaginationBar(
                        currentPage = safePage,
                        totalPages = totalPages,
                        totalItems = visibleTrucks.size,
                        onPrevPage = { currentPage = (safePage - 1).coerceAtLeast(0) },
                        onNextPage = { currentPage = (safePage + 1).coerceAtMost(totalPages - 1) },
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
private fun GaragePaginationBar(
    currentPage: Int,
    totalPages: Int,
    totalItems: Int,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("garage_pagination_bar"),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF101622),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OutlinedButton(
                onClick = onPrevPage,
                enabled = currentPage > 0,
                border = BorderStroke(1.dp, PillBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("garage_page_prev"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous page",
                    tint = if (currentPage > 0) TextPrimary else TextKicker,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Prev",
                    fontSize = 11.sp,
                    color = if (currentPage > 0) TextPrimary else TextKicker,
                )
            }

            Text(
                text = "Page ${currentPage + 1} / $totalPages ($totalItems)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("garage_page_indicator"),
            )

            OutlinedButton(
                onClick = onNextPage,
                enabled = currentPage < totalPages - 1,
                border = BorderStroke(1.dp, PillBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("garage_page_next"),
            ) {
                Text(
                    text = "Next",
                    fontSize = 11.sp,
                    color = if (currentPage < totalPages - 1) TextPrimary else TextKicker,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next page",
                    tint = if (currentPage < totalPages - 1) TextPrimary else TextKicker,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun OwnedTruckListRow(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
    assignedDriver: FleetDriver?,
    isToggled: Boolean,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenWorkshop: () -> Unit,
    onRefuel: () -> Unit,
) {
    val condColor = conditionColor(truck.overallCondition)
    val driverShortName = assignedDriver?.name?.substringBefore(" ")
        ?: stringResource(id = R.string.garage_unassigned_driver)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .testTag("garage_truck_${truck.id}"),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isToggled -> ElectricCyan.copy(alpha = 0.65f)
                attachedTrailer != null -> attachedTrailer.accentColor.copy(alpha = 0.45f)
                else -> PillBorder
            },
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Very small thumbnail bay: solo truck OR full coupled truck+trailer when hitched
                BoxWithConstraints(
                    modifier = Modifier
                        .width(if (attachedTrailer != null) 70.dp else 46.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF18202D), Color(0xFF0E131B)),
                            ),
                        )
                        .padding(horizontal = 3.dp, vertical = 3.dp),
                ) {
                    if (attachedTrailer != null) {
                        val bayW = maxWidth
                        val truckH = minOf(22.dp, bayW / 5.15f)
                        val truckW = truckH * truck.aspectRatio
                        val trailerH = truckH * attachedTrailer.heightToTruckRatio
                        val trailerW = trailerH * attachedTrailer.aspectRatio
                        val overlap = truckW * (truck.cabWallRatio + attachedTrailer.noseInsetRatio)
                        val totalW = (trailerW - overlap) + truckW
                        val rigStart = ((bayW - totalW) / 2f).coerceAtLeast(0.dp)
                        val truckX = rigStart + (trailerW - overlap)

                        TruckChassisSideView(
                            chassisType = truck.chassisType,
                            drawableRes = truck.drawableRes,
                            contentDescription = truck.name,
                            livery = truck.livery,
                            axleConfig = truck.axleConfig,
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
                        val maxThumbW = maxWidth
                        val maxThumbH = maxHeight
                        val tH = minOf(maxThumbH, maxThumbW / truck.aspectRatio)
                        val tW = tH * truck.aspectRatio
                        TruckChassisSideView(
                            chassisType = truck.chassisType,
                            drawableRes = truck.drawableRes,
                            contentDescription = truck.name,
                            livery = truck.livery,
                            axleConfig = truck.axleConfig,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(width = tW, height = tH),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        UnitCodeChip(code = truck.unitCode, accent = truck.accentColor)
                        Text(
                            text = truck.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val hitchLabel = when {
                            truck.isInDelivery -> "Transit ${truck.deliveryEtaMinutes}m"
                            attachedTrailer != null -> attachedTrailer.unitCode
                            else -> "Solo"
                        }
                        MicroStatusPill(
                            text = hitchLabel,
                            accent = if (truck.isInDelivery) HighwayGold else attachedTrailer?.accentColor ?: TextSecondary,
                            icon = if (attachedTrailer != null && !truck.isInDelivery) Icons.Rounded.Link else null,
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = if (assignedDriver != null) ElectricCyan else TextKicker,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = driverShortName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (assignedDriver != null) TextPrimary else TextKicker,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = "${truck.overallCondition}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = condColor,
                            fontWeight = FontWeight.SemiBold,
                        )

                        Text(
                            text = "· ${truck.fuelPercent}% Fuel",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (truck.fuelPercent < 25) Color(0xFFF04438) else TextSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = if (isToggled) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(id = R.string.cd_open_asset_settings),
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            // Toggled diagnostics & action strip (inspired by truckgame truck-card.ts)
            AnimatedVisibility(visible = isToggled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0E131B))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Powertrain & Efficiency Spec Strip (from truckgame truck-card.ts)
                    val estRangeMi = (truck.fuelGallons * truck.baseMpg).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TruckMiniDiagCell(
                            label = "POWER",
                            value = "${truck.horsepower} HP",
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TruckMiniDiagCell(
                            label = "TORQUE",
                            value = "${truck.torqueLbFt} lb·ft",
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TruckMiniDiagCell(
                            label = "EFFICIENCY",
                            value = String.format(Locale.US, "%.1f MPG", truck.baseMpg),
                            color = ElectricCyan,
                            modifier = Modifier.weight(1f),
                        )
                        TruckMiniDiagCell(
                            label = "RANGE / ODO",
                            value = "${estRangeMi}mi · ${truck.odometerMiles / 1000}k",
                            color = HighwayGold,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Systems Diagnostics & Component Health Bars
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF121824),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "SYSTEMS DIAGNOSTICS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = HighwayGold,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "AVG HEALTH ${truck.overallCondition}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = condColor,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            val transHealth = truck.partHealth(TruckPartType.TRANSMISSION_CLUTCH)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    TruckHealthProgressBar("ENGINE", truck.engineHealth)
                                    TruckHealthProgressBar("TRANS", transHealth)
                                    TruckHealthProgressBar("BRAKES", truck.brakeHealth)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    TruckHealthProgressBar("TIRES", truck.tireHealth)
                                    TruckHealthProgressBar("OIL LEVEL", truck.oilPercent)
                                    TruckHealthProgressBar("FUEL TANK", truck.fuelPercent)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${truck.axleConfig.storageKey} · ${truck.dispatchPolicy.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        if (truck.fuelPercent < 98 && !truck.isInDelivery) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onRefuel)
                                    .testTag("garage_truck_refuel_${truck.id}"),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF12B76A).copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color(0xFF12B76A).copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalGasStation,
                                        contentDescription = "Refuel ${truck.name}",
                                        tint = Color(0xFF12B76A),
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Refuel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Color(0xFF12B76A),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        // Hoist to Workshop Bay button (shown only when toggled)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenWorkshop)
                                .testTag("garage_truck_workshop_${truck.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = HighwayGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = "Open ${truck.name} in Workshop",
                                    tint = HighwayGold,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "Workshop",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = HighwayGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenDetails)
                                .testTag("garage_truck_open_${truck.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = ElectricCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "Manage",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold,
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

@Composable
private fun TruckHealthProgressBar(
    label: String,
    percent: Int,
) {
    val clamped = percent.coerceIn(0, 100)
    val barColor = conditionColor(clamped)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = TextSecondary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = barColor,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E293B)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped / 100f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun TruckMiniDiagCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFF141B26),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = TextSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = color,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

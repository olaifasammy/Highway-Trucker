package com.example.ui.garage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorkshopScreen(
    uiState: GarageUiState,
    onSelectFilter: (WorkshopVehicleFilter) -> Unit,
    onScanFleet: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onCloseAsset: () -> Unit,
    onSelectTab: (WorkshopBayTab) -> Unit,
    onRepairTruckPart: (String, TruckPartType) -> Unit,
    onRepairTruckZone: (String, TruckPartZone) -> Unit,
    onRepairAllTruckParts: (String) -> Unit,
    onRefuelTruck: (String) -> Unit,
    onRepaintTruck: (String, VehicleLivery) -> Unit,
    onRetrofitCabling: (String, CablingPackage) -> Unit,
    onSwapTruckAxle: (String, AxleConfiguration) -> Unit,
    onUpgradeFuelTanks: (String, Int) -> Unit,
    onSwapRearRatio: (String, RearAxleRatio) -> Unit,
    onAdjustGovernor: (String, Int) -> Unit,
    onInstallUpgrade: (String, TruckUpgradeId) -> Unit,
    onRepairTrailerPart: (String, TrailerPartType) -> Unit,
    onRepairAllTrailerParts: (String) -> Unit,
    onRepaintTrailer: (String, VehicleLivery) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedKey = uiState.workshopSelectedAssetKey
    val selectedTruck = selectedKey?.takeIf { it.startsWith("truck:") }
        ?.removePrefix("truck:")
        ?.let { id -> uiState.trucks.firstOrNull { it.id == id } }
    val selectedTrailer = selectedKey?.takeIf { it.startsWith("trailer:") }
        ?.removePrefix("trailer:")
        ?.let { id -> uiState.trailers.firstOrNull { it.id == id } }

    BackHandler {
        if (selectedTruck != null || selectedTrailer != null) {
            onCloseAsset()
        } else {
            onExit()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("workshop_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF141820), NightBase, Color(0xFF07090D)),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = selectedKey,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(180)))
                    }
                },
                label = "workshop_master_detail",
            ) { currentKey ->
                when {
                    currentKey != null && selectedTruck != null -> {
                        WorkshopTruckBayView(
                            uiState = uiState,
                            truck = selectedTruck,
                            onBack = onCloseAsset,
                            onSelectTab = onSelectTab,
                            onRepairTruckPart = onRepairTruckPart,
                            onRepairTruckZone = onRepairTruckZone,
                            onRepairAllTruckParts = onRepairAllTruckParts,
                            onRefuelTruck = onRefuelTruck,
                            onRepaintTruck = onRepaintTruck,
                            onRetrofitCabling = onRetrofitCabling,
                            onSwapTruckAxle = onSwapTruckAxle,
                            onUpgradeFuelTanks = onUpgradeFuelTanks,
                            onSwapRearRatio = onSwapRearRatio,
                            onAdjustGovernor = onAdjustGovernor,
                            onInstallUpgrade = onInstallUpgrade,
                            onDismissNotice = onDismissNotice,
                        )
                    }

                    currentKey != null && selectedTrailer != null -> {
                        WorkshopTrailerBayView(
                            uiState = uiState,
                            trailer = selectedTrailer,
                            onBack = onCloseAsset,
                            onRepairTrailerPart = onRepairTrailerPart,
                            onRepairAllTrailerParts = onRepairAllTrailerParts,
                            onRepaintTrailer = onRepaintTrailer,
                            onDismissNotice = onDismissNotice,
                        )
                    }

                    else -> {
                        WorkshopRosterView(
                            uiState = uiState,
                            onSelectFilter = onSelectFilter,
                            onScanFleet = onScanFleet,
                            onOpenAsset = onOpenAsset,
                            onExit = onExit,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopRosterView(
    uiState: GarageUiState,
    onSelectFilter: (WorkshopVehicleFilter) -> Unit,
    onScanFleet: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onExit: () -> Unit,
) {
    val trucksNeedingService = uiState.trucks.filter { it.serviceCostDollars > 0 }
    val trailersNeedingService = uiState.trailers.filter { it.serviceCostDollars > 0 }
    val needsServiceCount = trucksNeedingService.size + trailersNeedingService.size
    val criticalCount = trucksNeedingService.count { t ->
        t.overallCondition < 50 || TruckPartType.entries.any { t.partHealth(it) < 40 }
    } + trailersNeedingService.count { tr ->
        tr.overallCondition < 50 || TrailerPartType.entries.any { tr.partHealth(it) < 40 }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortByWear by rememberSaveable { mutableStateOf(true) }
    var onlyCritical by rememberSaveable { mutableStateOf(false) }

    val showTrucks = uiState.workshopFilter != WorkshopVehicleFilter.TRAILERS
    val showTrailers = uiState.workshopFilter != WorkshopVehicleFilter.TRACTORS

    val filteredTrucks = remember(uiState.workshopHasScanned, showTrucks, trucksNeedingService, searchQuery, sortByWear, onlyCritical) {
        if (!uiState.workshopHasScanned || !showTrucks) {
            emptyList()
        } else {
            trucksNeedingService
                .filter { t ->
                    val minPart = TruckPartType.entries.minOf { t.partHealth(it) }
                    val matchesCrit = !onlyCritical || t.overallCondition < 50 || minPart < 40
                    val q = searchQuery.trim().lowercase()
                    val matchesQuery = q.isEmpty() ||
                        t.name.lowercase().contains(q) ||
                        t.unitCode.lowercase().contains(q) ||
                        t.manufacturer.lowercase().contains(q)
                    matchesCrit && matchesQuery
                }
                .let { list ->
                    if (sortByWear) {
                        list.sortedBy { t -> TruckPartType.entries.minOf { t.partHealth(it) } }
                    } else {
                        list.sortedByDescending { it.odometerMiles }
                    }
                }
        }
    }

    val filteredTrailers = remember(uiState.workshopHasScanned, showTrailers, trailersNeedingService, searchQuery, sortByWear, onlyCritical) {
        if (!uiState.workshopHasScanned || !showTrailers) {
            emptyList()
        } else {
            trailersNeedingService
                .filter { tr ->
                    val minPart = TrailerPartType.entries.minOf { tr.partHealth(it) }
                    val matchesCrit = !onlyCritical || tr.overallCondition < 50 || minPart < 40
                    val q = searchQuery.trim().lowercase()
                    val matchesQuery = q.isEmpty() ||
                        tr.name.lowercase().contains(q) ||
                        tr.unitCode.lowercase().contains(q) ||
                        tr.category.lowercase().contains(q)
                    matchesCrit && matchesQuery
                }
                .let { list ->
                    if (sortByWear) {
                        list.sortedBy { tr -> TrailerPartType.entries.minOf { tr.partHealth(it) } }
                    } else {
                        list.sortedBy { it.dotDaysRemaining }
                    }
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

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
                    imageVector = Icons.Rounded.Build,
                    contentDescription = null,
                    tint = HighwayGold,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.workshop_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (uiState.workshopHasScanned) {
                        "$needsServiceCount of ${uiState.trucks.size + uiState.trailers.size} Units Need Service"
                    } else {
                        "Run diagnostic scan to inspect fleet"
                    },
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
                    .testTag("workshop_exit_button"),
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
                            contentDescription = stringResource(id = R.string.cd_exit_workshop),
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!uiState.workshopHasScanned) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workshop_scan_prompt"),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(HighwayGold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = HighwayGold,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Fleet Diagnostic Scanner",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Scan your fleet to detect worn parts, mechanical faults, or trailers due for DOT servicing. Or open a specific truck directly from Garage.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextSecondary,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onScanFleet,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HighwayGold,
                            contentColor = Color(0xFF111418),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workshop_scan_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Scan Fleet for Repair & Service",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterPillChip(
                    label = "Need Service ($needsServiceCount)",
                    selected = uiState.workshopFilter == WorkshopVehicleFilter.ALL && !onlyCritical,
                    tag = "workshop_filter_all",
                    onClick = {
                        onlyCritical = false
                        onSelectFilter(WorkshopVehicleFilter.ALL)
                    },
                )
                FilterPillChip(
                    label = "Critical ($criticalCount)",
                    selected = onlyCritical,
                    tag = "workshop_filter_critical",
                    onClick = { onlyCritical = !onlyCritical },
                )
                FilterPillChip(
                    label = "Tractors (${trucksNeedingService.size})",
                    selected = uiState.workshopFilter == WorkshopVehicleFilter.TRACTORS,
                    tag = "workshop_filter_tractors",
                    onClick = { onSelectFilter(WorkshopVehicleFilter.TRACTORS) },
                )
                FilterPillChip(
                    label = "Trailers (${trailersNeedingService.size})",
                    selected = uiState.workshopFilter == WorkshopVehicleFilter.TRAILERS,
                    tag = "workshop_filter_trailers",
                    onClick = { onSelectFilter(WorkshopVehicleFilter.TRAILERS) },
                )
                FilterPillChip(
                    label = if (sortByWear) "Sort: Most Worn" else "Sort: Odometer",
                    selected = false,
                    tag = "workshop_sort_toggle",
                    onClick = { sortByWear = !sortByWear },
                )
                FilterPillChip(
                    label = "Re-scan",
                    selected = false,
                    tag = "workshop_rescan_button",
                    onClick = onScanFleet,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search unit #, model, or manufacturer...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = PillBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = Color(0xFF10151F),
                    unfocusedContainerColor = Color(0xFF10151F),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workshop_search_field"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredTrucks.isEmpty() && filteredTrailers.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workshop_all_clear"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (needsServiceCount == 0) {
                                    "All Fleet Units Passed Inspection"
                                } else {
                                    "No Units in This Category Need Service"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Healthy vehicles stay out of the service bay. Open a specific truck from Garage for custom tuning.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                color = TextSecondary,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("workshop_assets_list"),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (filteredTrucks.isNotEmpty()) {
                        item(key = "ws_trucks_header") {
                            AssetSectionHeader(
                                title = "TRACTORS NEEDING SERVICE (${filteredTrucks.size})",
                                hint = "Detected by diagnostic scan",
                            )
                        }
                        items(items = filteredTrucks, key = { "ws_trk_${it.id}" }) { truck ->
                            val wornParts = TruckPartType.entries
                                .map { it to truck.partHealth(it) }
                                .filter { it.second < 85 }
                                .sortedBy { it.second }
                            val minPart = TruckPartType.entries.minByOrNull { truck.partHealth(it) }
                            val minHealth = minPart?.let { truck.partHealth(it) } ?: truck.overallCondition
                            val tierLabel = when {
                                minHealth < 40 || truck.overallCondition < 50 -> "CRITICAL"
                                minHealth < 75 || truck.overallCondition < 85 -> "SERVICE DUE"
                                else -> "INSPECT"
                            }
                            val flaggedSummary = if (wornParts.isNotEmpty()) {
                                "$tierLabel · " + wornParts.take(2).joinToString(", ") { "${it.first.label} (${it.second}%)" }
                            } else if (minPart != null && minHealth < 100) {
                                "$tierLabel · Lowest: ${minPart.label} ($minHealth%)"
                            } else {
                                "Service Recommended"
                            }
                            WorkshopRosterCard(
                                unitCode = truck.unitCode,
                                title = truck.name,
                                subtitle = "${truck.manufacturer} · ${truck.horsepower} HP · ${truck.odometerMiles / 1000}k mi",
                                lowestHealthLabel = flaggedSummary,
                                overhaulCost = truck.serviceCostDollars,
                                drawableRes = truck.drawableRes,
                                livery = truck.livery,
                                accent = truck.accentColor,
                                tag = "workshop_asset_truck_${truck.id}",
                                chassisType = truck.chassisType,
                                axleConfig = truck.axleConfig,
                                aspectRatio = truck.aspectRatio,
                                onClick = { onOpenAsset("truck:${truck.id}") },
                            )
                        }
                    }

                    if (filteredTrailers.isNotEmpty()) {
                        item(key = "ws_trailers_header") {
                            Spacer(modifier = Modifier.height(4.dp))
                            AssetSectionHeader(
                                title = "TRAILERS NEEDING SERVICE (${filteredTrailers.size})",
                                hint = "Detected by diagnostic scan",
                            )
                        }
                        items(items = filteredTrailers, key = { "ws_trl_${it.id}" }) { trailer ->
                            val minPart = TrailerPartType.entries.minByOrNull { trailer.partHealth(it) }
                            val minHealth = minPart?.let { trailer.partHealth(it) } ?: trailer.overallCondition
                            WorkshopRosterCard(
                                unitCode = trailer.unitCode,
                                title = trailer.name,
                                subtitle = "${trailer.cargoMode.title} · DOT ${trailer.dotDaysRemaining}d",
                                lowestHealthLabel = if (minHealth < 100 && minPart != null) {
                                    "Lowest: ${minPart.label} ($minHealth%)"
                                } else {
                                    "DOT Inspection Due"
                                },
                                overhaulCost = trailer.serviceCostDollars,
                                drawableRes = trailer.drawableRes,
                                livery = trailer.livery,
                                accent = trailer.accentColor,
                                tag = "workshop_asset_trailer_${trailer.id}",
                                onClick = { onOpenAsset("trailer:${trailer.id}") },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopRosterCard(
    unitCode: String,
    title: String,
    subtitle: String,
    lowestHealthLabel: String,
    overhaulCost: Int,
    drawableRes: Int,
    livery: VehicleLivery,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    chassisType: TruckChassisType? = null,
    axleConfig: AxleConfiguration = AxleConfiguration.AXLE_6X4,
    aspectRatio: Float = 16f / 9f,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .width(92.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF182230), Color(0xFF0E131B)),
                        ),
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (chassisType != null) {
                    val tH = minOf(maxHeight, maxWidth / aspectRatio)
                    val tW = tH * aspectRatio
                    TruckChassisSideView(
                        chassisType = chassisType,
                        drawableRes = drawableRes,
                        contentDescription = title,
                        livery = livery,
                        axleConfig = axleConfig,
                        modifier = Modifier.size(width = tW, height = tH),
                    )
                } else {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        colorFilter = livery.toColorFilter(),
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
                    UnitCodeChip(code = unitCode, accent = accent)
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = lowestHealthLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (overhaulCost > 0) HighwayGold else Color(0xFF4ADE80),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (overhaulCost > 0) "$$overhaulCost Est." else "100%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (overhaulCost > 0) HighwayGold else Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Inspect $title",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun WorkshopTruckBayView(
    uiState: GarageUiState,
    truck: GarageTruck,
    onBack: () -> Unit,
    onSelectTab: (WorkshopBayTab) -> Unit,
    onRepairTruckPart: (String, TruckPartType) -> Unit,
    onRepairTruckZone: (String, TruckPartZone) -> Unit,
    onRepairAllTruckParts: (String) -> Unit,
    onRefuelTruck: (String) -> Unit,
    onRepaintTruck: (String, VehicleLivery) -> Unit,
    onRetrofitCabling: (String, CablingPackage) -> Unit,
    onSwapTruckAxle: (String, AxleConfiguration) -> Unit,
    onUpgradeFuelTanks: (String, Int) -> Unit,
    onSwapRearRatio: (String, RearAxleRatio) -> Unit,
    onAdjustGovernor: (String, Int) -> Unit,
    onInstallUpgrade: (String, TruckUpgradeId) -> Unit,
    onDismissNotice: () -> Unit,
) {
    val engineBars = when {
        truck.horsepower >= 560 -> 3
        truck.horsepower >= 480 -> 2
        else -> 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("workshop_detail_screen"),
    ) {
        AssetDetailTopBar(
            unitCode = truck.unitCode,
            title = truck.name,
            subtitle = "${truck.manufacturer} · Overall ${truck.overallCondition}%",
            accent = truck.accentColor,
            capitalDollars = uiState.companyCapitalDollars,
            onBack = onBack,
            backTag = "workshop_detail_back_button",
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF12161E),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                DynamicTruckVisualizerBay(
                    truckName = truck.name,
                    drawableRes = truck.drawableRes,
                    chassisType = truck.chassisType,
                    aspectRatio = truck.aspectRatio,
                    cabWallRatio = truck.cabWallRatio,
                    livery = truck.livery,
                    tuningTier = truck.tuningTier,
                    horsepower = truck.horsepower,
                    enginePowerBars = engineBars,
                    fuelTankGal = truck.effectiveFuelCapacityGal,
                    fuelFillPercent = truck.fuelPercent,
                    axleConfig = truck.axleConfig,
                    sleeperPackage = truck.sleeperPackage,
                    cablingPackage = truck.cablingPackage,
                    hasAeroSkirts = TruckUpgradeId.AERO_SIDE_SKIRTS in truck.installedUpgrades ||
                        truck.sleeperPackage == SleeperPackage.HIGH_AERO,
                    engineHealthPct = truck.partHealth(TruckPartType.ENGINE_BLOCK),
                    tireAxleHealthPct = minOf(
                        truck.partHealth(TruckPartType.STEER_DRIVE_TIRES),
                        truck.partHealth(TruckPartType.AXLE_SUSPENSION),
                    ),
                    cablingHealthPct = truck.partHealth(TruckPartType.CABLING_AIR_LINES),
                    partHealths = truck.partHealths,
                    showHealthTint = true,
                )
            }
        }

        if (uiState.statusNotice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusNoticeBanner(
                message = uiState.statusNotice,
                onDismiss = onDismissNotice,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        DetailTabStrip(
            tabs = listOf(
                WorkshopBayTab.REPAIR_PARTS to "All Parts Repair (10)",
                WorkshopBayTab.VISUALS_TUNING to "Visuals & Tuning",
            ),
            selectedTab = uiState.workshopBayTab,
            tagPrefix = "workshop_tab",
            onSelectTab = onSelectTab,
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (uiState.workshopBayTab) {
            WorkshopBayTab.REPAIR_PARTS -> WorkshopTruckRepairTab(
                truck = truck,
                hqTankHasDiesel = uiState.fuelStorage.dieselGallons >= 0.5f,
                onRepairTruckPart = onRepairTruckPart,
                onRepairTruckZone = onRepairTruckZone,
                onRepairAllTruckParts = onRepairAllTruckParts,
                onRefuelTruck = onRefuelTruck,
            )

            WorkshopBayTab.VISUALS_TUNING -> WorkshopTruckVisualsAndTuningTab(
                truck = truck,
                onRepaintTruck = onRepaintTruck,
                onRetrofitCabling = onRetrofitCabling,
                onSwapTruckAxle = onSwapTruckAxle,
                onUpgradeFuelTanks = onUpgradeFuelTanks,
                onSwapRearRatio = onSwapRearRatio,
                onAdjustGovernor = onAdjustGovernor,
                onInstallUpgrade = onInstallUpgrade,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
    }
}

@Composable
private fun WorkshopTrailerBayView(
    uiState: GarageUiState,
    trailer: GarageTrailer,
    onBack: () -> Unit,
    onRepairTrailerPart: (String, TrailerPartType) -> Unit,
    onRepairAllTrailerParts: (String) -> Unit,
    onRepaintTrailer: (String, VehicleLivery) -> Unit,
    onDismissNotice: () -> Unit,
) {
    val overhaulCost = trailer.serviceCostDollars

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("workshop_detail_screen"),
    ) {
        AssetDetailTopBar(
            unitCode = trailer.unitCode,
            title = trailer.name,
            subtitle = "${trailer.category} · Overall ${trailer.overallCondition}%",
            accent = trailer.accentColor,
            capitalDollars = uiState.companyCapitalDollars,
            onBack = onBack,
            backTag = "workshop_detail_back_button",
        )

        Spacer(modifier = Modifier.height(12.dp))

        TrailerHeroBayCard(
            trailer = trailer,
            ownerTruck = uiState.ownerTruckOf(trailer.id),
        )

        if (uiState.statusNotice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusNoticeBanner(
                message = uiState.statusNotice,
                onDismiss = onDismissNotice,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onRepairAllTrailerParts(trailer.id) },
            enabled = overhaulCost > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("workshop_repair_all_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HighwayGold,
                contentColor = NightBase,
                disabledContainerColor = PillSurface,
                disabledContentColor = TextSecondary,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (overhaulCost <= 0) "All 6 Trailer Systems 100%" else "Full Overhaul & 90d DOT $$overhaulCost",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(
            title = "Trailer Mechanical & DOT Inspection (6 Systems)",
            subtitle = "Repair individual body, brake, axle, tire, kingpin, or harness components.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TrailerPartType.entries.forEach { part ->
                    PartRepairItemRow(
                        title = part.label,
                        detail = part.detail,
                        healthPct = trailer.partHealth(part),
                        repairCostDollars = trailer.partRepairCost(part),
                        buttonTag = "workshop_repair_part_${part.storageKey}",
                        onRepair = { onRepairTrailerPart(trailer.id, part) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(
            title = "Trailer Paint Booth ($450)",
            subtitle = "Color-match trailer box or tank to tractor livery.",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VehicleLivery.entries.forEach { livery ->
                    val selected = trailer.livery == livery
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onRepaintTrailer(trailer.id, livery) }
                            .testTag("workshop_trailer_livery_${livery.storageKey}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) livery.accentColor.copy(alpha = 0.16f) else PillSurface,
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 1.dp,
                            color = if (selected) livery.accentColor else PillBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(livery.accentColor),
                            )
                            Text(
                                text = livery.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = if (selected) TextPrimary else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
    }
}

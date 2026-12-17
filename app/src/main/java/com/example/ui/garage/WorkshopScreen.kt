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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorkshopScreen(
    uiState: GarageUiState,
    onSelectFilter: (WorkshopVehicleFilter) -> Unit,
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
    onOpenAsset: (String) -> Unit,
    onExit: () -> Unit,
) {
    val needsServiceCount = uiState.trucks.count { it.serviceCostDollars > 0 } +
        uiState.trailers.count { it.serviceCostDollars > 0 }

    val showTrucks = uiState.workshopFilter != WorkshopVehicleFilter.TRAILERS
    val showTrailers = uiState.workshopFilter != WorkshopVehicleFilter.TRACTORS

    val filteredTrucks = if (showTrucks) {
        uiState.trucks.filter {
            uiState.workshopFilter != WorkshopVehicleFilter.NEEDS_SERVICE || it.serviceCostDollars > 0
        }
    } else {
        emptyList()
    }

    val filteredTrailers = if (showTrailers) {
        uiState.trailers.filter {
            uiState.workshopFilter != WorkshopVehicleFilter.NEEDS_SERVICE || it.serviceCostDollars > 0
        }
    } else {
        emptyList()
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
                    text = "${uiState.trucks.size + uiState.trailers.size} Fleet Units · $needsServiceCount Need Service",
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

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPillChip(
                label = "All (${uiState.trucks.size + uiState.trailers.size})",
                selected = uiState.workshopFilter == WorkshopVehicleFilter.ALL,
                tag = "workshop_filter_all",
                onClick = { onSelectFilter(WorkshopVehicleFilter.ALL) },
            )
            FilterPillChip(
                label = "Needs Service ($needsServiceCount)",
                selected = uiState.workshopFilter == WorkshopVehicleFilter.NEEDS_SERVICE,
                tag = "workshop_filter_needs_service",
                onClick = { onSelectFilter(WorkshopVehicleFilter.NEEDS_SERVICE) },
            )
            FilterPillChip(
                label = "Tractors (${uiState.trucks.size})",
                selected = uiState.workshopFilter == WorkshopVehicleFilter.TRACTORS,
                tag = "workshop_filter_tractors",
                onClick = { onSelectFilter(WorkshopVehicleFilter.TRACTORS) },
            )
            FilterPillChip(
                label = "Trailers (${uiState.trailers.size})",
                selected = uiState.workshopFilter == WorkshopVehicleFilter.TRAILERS,
                tag = "workshop_filter_trailers",
                onClick = { onSelectFilter(WorkshopVehicleFilter.TRAILERS) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("workshop_assets_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filteredTrucks.isNotEmpty()) {
                item(key = "ws_trucks_header") {
                    AssetSectionHeader(
                        title = "TRACTORS IN SERVICE BAY (${filteredTrucks.size})",
                        hint = "10 repairable parts + visual tuning",
                    )
                }
                items(items = filteredTrucks, key = { "ws_trk_${it.id}" }) { truck ->
                    val minPart = TruckPartType.entries.minByOrNull { truck.partHealth(it) }
                    val minHealth = minPart?.let { truck.partHealth(it) } ?: truck.overallCondition
                    WorkshopRosterCard(
                        unitCode = truck.unitCode,
                        title = truck.name,
                        subtitle = "${truck.tuningTier.label} · ${truck.axleConfig.storageKey} · ${truck.cablingPackage.shortLabel}",
                        lowestHealthLabel = if (minHealth < 100 && minPart != null) {
                            "Lowest: ${minPart.label} ($minHealth%)"
                        } else {
                            "All 10 Systems Ready"
                        },
                        overhaulCost = truck.serviceCostDollars,
                        drawableRes = truck.drawableRes,
                        livery = truck.livery,
                        accent = truck.accentColor,
                        tag = "workshop_asset_truck_${truck.id}",
                        onClick = { onOpenAsset("truck:${truck.id}") },
                    )
                }
            }

            if (filteredTrailers.isNotEmpty()) {
                item(key = "ws_trailers_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    AssetSectionHeader(
                        title = "TRAILERS & DOT INSPECTION (${filteredTrailers.size})",
                        hint = "6 repairable systems + DOT check",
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
                            "All 6 Systems Ready"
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
            Box(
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
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    colorFilter = livery.toColorFilter(),
                    modifier = Modifier.fillMaxSize(),
                )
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

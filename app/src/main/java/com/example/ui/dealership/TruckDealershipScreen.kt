package com.example.ui.dealership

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Factory
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.garage.AssetSectionHeader
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.DetailTabStrip
import com.example.ui.garage.DynamicTruckVisualizerBay
import com.example.ui.garage.FilterPillChip
import com.example.ui.garage.HealthGaugeRow
import com.example.ui.garage.LedgerSpecRow
import com.example.ui.garage.RearAxleRatio
import com.example.ui.garage.SettingsGroupCard
import com.example.ui.garage.SleeperPackage
import com.example.ui.garage.StatusNoticeBanner
import com.example.ui.garage.TruckCategory
import com.example.ui.garage.TruckChassisSideView
import com.example.ui.garage.TruckRegion
import com.example.ui.garage.VehicleLivery
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TruckDealershipScreen(
    uiState: TruckDealershipUiState,
    onSelectStoreMode: (DealerStoreMode) -> Unit,
    onSelectRegionFilter: (DealerRegionFilter) -> Unit,
    onSelectFilter: (TruckDealershipFilter) -> Unit,
    onOpenManufacturer: (String) -> Unit,
    onCloseManufacturer: () -> Unit,
    onOpenListing: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onSelectEngineOption: (Int) -> Unit,
    onSelectAxleConfig: (AxleConfiguration) -> Unit,
    onSelectRearRatio: (RearAxleRatio) -> Unit,
    onSelectSleeper: (SleeperPackage) -> Unit,
    onSelectFuelTank: (Int) -> Unit,
    onSelectCabling: (CablingPackage) -> Unit,
    onSelectLivery: (VehicleLivery) -> Unit,
    onSelectFullOption: () -> Unit,
    onResetFactoryStandard: () -> Unit,
    onNicknameChanged: (String) -> Unit,
    onSelectBundledTrailer: (String?) -> Unit = {},
    onPurchaseConfiguredTruck: () -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = uiState.selectedListing

    BackHandler {
        when {
            selected != null -> onCloseDetail()
            uiState.selectedManufacturerId != null -> onCloseManufacturer()
            else -> onExit()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("truck_dealership_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0C1824),
                            NightBase,
                            Color(0xFF07090D),
                        ),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(animationSpec = tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { it / 5 } + fadeOut(tween(180)))
                    }
                },
                label = "truck_store_detail",
            ) { current ->
                if (current == null) {
                    TruckStoreBrowserView(
                        uiState = uiState,
                        onSelectStoreMode = onSelectStoreMode,
                        onSelectRegionFilter = onSelectRegionFilter,
                        onSelectFilter = onSelectFilter,
                        onOpenManufacturer = onOpenManufacturer,
                        onCloseManufacturer = onCloseManufacturer,
                        onOpenListing = onOpenListing,
                        onExit = onExit,
                    )
                } else {
                    TruckConfiguratorDetailView(
                        uiState = uiState,
                        listing = current,
                        onBack = onCloseDetail,
                        onSelectEngineOption = onSelectEngineOption,
                        onSelectAxleConfig = onSelectAxleConfig,
                        onSelectRearRatio = onSelectRearRatio,
                        onSelectSleeper = onSelectSleeper,
                        onSelectFuelTank = onSelectFuelTank,
                        onSelectCabling = onSelectCabling,
                        onSelectLivery = onSelectLivery,
                        onSelectFullOption = onSelectFullOption,
                        onResetFactoryStandard = onResetFactoryStandard,
                        onNicknameChanged = onNicknameChanged,
                        onSelectBundledTrailer = onSelectBundledTrailer,
                        onPurchase = onPurchaseConfiguredTruck,
                        onDismissNotice = onDismissNotice,
                    )
                }
            }
        }
    }
}

@Composable
private fun TruckStoreBrowserView(
    uiState: TruckDealershipUiState,
    onSelectStoreMode: (DealerStoreMode) -> Unit,
    onSelectRegionFilter: (DealerRegionFilter) -> Unit,
    onSelectFilter: (TruckDealershipFilter) -> Unit,
    onOpenManufacturer: (String) -> Unit,
    onCloseManufacturer: () -> Unit,
    onOpenListing: (String) -> Unit,
    onExit: () -> Unit,
) {
    val openMaker = uiState.selectedManufacturer

    val regionMatches: (TruckRegion) -> Boolean = { region ->
        when (uiState.regionFilter) {
            DealerRegionFilter.ALL -> true
            DealerRegionFilter.AMERICAS -> region == TruckRegion.AMERICAS
            DealerRegionFilter.EUROPE -> region == TruckRegion.EUROPE
            DealerRegionFilter.ASIA -> region == TruckRegion.ASIA
        }
    }

    val filteredManufacturers = uiState.manufacturers.filter { regionMatches(it.region) }

    val visibleModels = uiState.listings.filter { item ->
        val regionOk = regionMatches(item.region)
        val catOk = when (uiState.activeCategoryFilter) {
            TruckDealershipFilter.ALL -> true
            TruckDealershipFilter.AERO_LINEHAUL -> item.category == TruckCategory.AERO_LINEHAUL
            TruckDealershipFilter.CABOVER_URBAN -> item.category == TruckCategory.CABOVER_URBAN
            TruckDealershipFilter.HEAVY_VOCATIONAL -> item.category == TruckCategory.HEAVY_VOCATIONAL
        }
        val modeOk = when {
            openMaker != null -> item.manufacturerId == openMaker.id
            else -> item.condition == ListingCondition.BRAND_NEW && regionOk && catOk
        }
        modeOk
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
            if (openMaker != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCloseManufacturer)
                        .testTag("manufacturer_back_button"),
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
                                contentDescription = "Back to manufacturers store",
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Factory,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = openMaker?.name ?: stringResource(id = R.string.truck_dealership_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = openMaker?.let { "${it.country} · ${it.region.label}" }
                        ?: "${uiState.manufacturers.size} Global Makers · ${uiState.ownedTruckCount} Tractors Owned",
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
                    .testTag("truck_dealership_exit_button"),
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
                            contentDescription = stringResource(id = R.string.cd_exit_truck_dealership),
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (openMaker == null) {
            val brandNewCount = uiState.listings.count { it.condition == ListingCondition.BRAND_NEW }
            // Factory-New Store Mode Switcher: Manufacturers Store / All Models
            DetailTabStrip(
                tabs = listOf(
                    DealerStoreMode.MANUFACTURERS to "Manufacturers",
                    DealerStoreMode.ALL_MODELS to "All New ($brandNewCount)",
                ),
                selectedTab = uiState.storeMode,
                tagPrefix = "store_mode_tab",
                onSelectTab = onSelectStoreMode,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Region Filter Strip: All / Americas / Europe / Asia
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterPillChip(
                    label = "All Regions",
                    selected = uiState.regionFilter == DealerRegionFilter.ALL,
                    tag = "dealer_region_all",
                    onClick = { onSelectRegionFilter(DealerRegionFilter.ALL) },
                )
                FilterPillChip(
                    label = "Americas",
                    selected = uiState.regionFilter == DealerRegionFilter.AMERICAS,
                    tag = "dealer_region_americas",
                    onClick = { onSelectRegionFilter(DealerRegionFilter.AMERICAS) },
                )
                FilterPillChip(
                    label = "Europe",
                    selected = uiState.regionFilter == DealerRegionFilter.EUROPE,
                    tag = "dealer_region_europe",
                    onClick = { onSelectRegionFilter(DealerRegionFilter.EUROPE) },
                )
                FilterPillChip(
                    label = "Asia",
                    selected = uiState.regionFilter == DealerRegionFilter.ASIA,
                    tag = "dealer_region_asia",
                    onClick = { onSelectRegionFilter(DealerRegionFilter.ASIA) },
                )
            }

            if (uiState.storeMode == DealerStoreMode.ALL_MODELS) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPillChip(
                        label = "All Classes",
                        selected = uiState.activeCategoryFilter == TruckDealershipFilter.ALL,
                        tag = "truck_filter_all",
                        onClick = { onSelectFilter(TruckDealershipFilter.ALL) },
                    )
                    FilterPillChip(
                        label = "Aero Linehaul",
                        selected = uiState.activeCategoryFilter == TruckDealershipFilter.AERO_LINEHAUL,
                        tag = "truck_filter_aero",
                        onClick = { onSelectFilter(TruckDealershipFilter.AERO_LINEHAUL) },
                    )
                    FilterPillChip(
                        label = "Cabover Urban",
                        selected = uiState.activeCategoryFilter == TruckDealershipFilter.CABOVER_URBAN,
                        tag = "truck_filter_cabover",
                        onClick = { onSelectFilter(TruckDealershipFilter.CABOVER_URBAN) },
                    )
                    FilterPillChip(
                        label = "Heavy / Mountain",
                        selected = uiState.activeCategoryFilter == TruckDealershipFilter.HEAVY_VOCATIONAL,
                        tag = "truck_filter_heavy",
                        onClick = { onSelectFilter(TruckDealershipFilter.HEAVY_VOCATIONAL) },
                    )
                }
            }
        } else {
            // Manufacturer Showroom Header Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = openMaker.accentColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, openMaker.accentColor.copy(alpha = 0.4f)),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = openMaker.specialtyTagline,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                        color = openMaker.accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = openMaker.engineeringNotes,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (openMaker == null && uiState.storeMode == DealerStoreMode.MANUFACTURERS) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("manufacturers_store_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "makers_header") {
                    AssetSectionHeader(
                        title = "MANUFACTURERS STORE (${filteredManufacturers.size})",
                        hint = "Select maker to configure & order",
                    )
                }
                items(
                    items = filteredManufacturers,
                    key = { it.id },
                ) { maker ->
                    val makerModels = uiState.listings.filter { it.manufacturerId == maker.id }
                    val minPrice = makerModels.minOfOrNull { it.basePriceDollars } ?: 0
                    ManufacturerStoreCard(
                        maker = maker,
                        modelCount = makerModels.size,
                        startingPriceDollars = minPrice,
                        onClick = { onOpenManufacturer(maker.id) },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("truck_catalog_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "truck_catalog_header") {
                    AssetSectionHeader(
                        title = if (openMaker != null) {
                            "${openMaker.name.uppercase()} LINEUP (${visibleModels.size})"
                        } else {
                            "ALL GLOBAL MODELS (${visibleModels.size})"
                        },
                        hint = "Tap to configure & order",
                    )
                }
                items(
                    items = visibleModels,
                    key = { it.id },
                ) { item ->
                    TruckListingCard(
                        listing = item,
                        capitalDollars = uiState.companyCapitalDollars,
                        onClick = { onOpenListing(item.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ManufacturerStoreCard(
    maker: TruckManufacturerStore,
    modelCount: Int,
    startingPriceDollars: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("manufacturer_card_${maker.id}"),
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
                    .width(96.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF182230), Color(0xFF0E131B)),
                        ),
                    )
                    .padding(horizontal = 5.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val tH = minOf(maxHeight, maxWidth / maker.heroChassisType.aspectRatio)
                val tW = tH * maker.heroChassisType.aspectRatio
                TruckChassisSideView(
                    chassisType = maker.heroChassisType,
                    drawableRes = maker.heroChassisType.drawableRes,
                    contentDescription = maker.name,
                    livery = maker.defaultLivery,
                    axleConfig = AxleConfiguration.AXLE_6X4,
                    modifier = Modifier.size(width = tW, height = tH),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RegionOriginChip(maker.region)
                    Text(
                        text = maker.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = maker.country,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = maker.accentColor,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = maker.specialtyTagline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PhysicsBadgeChip("$modelCount Model${if (modelCount == 1) "" else "s"}", ElectricCyan)
                    PhysicsBadgeChip("From ${formatDealerCurrency(startingPriceDollars)}", Color(0xFF4ADE80))
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Enter ${maker.name} store",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TruckListingCard(
    listing: TruckDealershipListing,
    capitalDollars: Int,
    onClick: () -> Unit,
) {
    val canAfford = capitalDollars >= listing.basePriceDollars
    val priceFormatted = formatDealerCurrency(listing.basePriceDollars)
    val baseEngine = listing.engineOptions.first()
    val grossTons = (listing.baseTareWeightLbs + 59_000) / 2000f
    val estClimb = ((baseEngine.horsepower * 0.72f + baseEngine.torqueLbFt * 0.12f) / grossTons * 2.55f +
        listing.defaultRearRatio.climbDeltaMph).roundToInt().coerceIn(24, 60)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("truck_listing_${listing.id}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .width(96.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF182230), Color(0xFF0E131B)),
                            ),
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val tH = minOf(maxHeight, maxWidth / listing.aspectRatio)
                    val tW = tH * listing.aspectRatio
                    TruckChassisSideView(
                        chassisType = listing.chassisType,
                        drawableRes = listing.drawableRes,
                        contentDescription = listing.name,
                        livery = listing.defaultLivery,
                        axleConfig = listing.defaultAxleConfig,
                        modifier = Modifier.size(width = tW, height = tH),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        RegionOriginChip(listing.region)
                        ConditionBadge(listing.condition)
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = listing.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = "${listing.country} · ${listing.bestForRole}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = listing.tradeOffNote,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Configure and order ${listing.name}",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    PhysicsBadgeChip("${String.format(Locale.US, "%.1f", listing.baseMpg)} MPG", ElectricCyan)
                    PhysicsBadgeChip("$estClimb mph 6%", HighwayGold)
                    PhysicsBadgeChip("${listing.baseTurningRadiusFt}ft", Color(0xFF94A3B8))
                    PhysicsBadgeChip("${listing.aCheckIntervalHours}h A-Chk", Color(0xFF34D399))
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (canAfford) Color(0xFF13221A) else Color(0xFF1E1914),
                    border = BorderStroke(
                        1.dp,
                        if (canAfford) Color(0xFF17B26A).copy(alpha = 0.5f) else HighwayGold.copy(alpha = 0.4f),
                    ),
                ) {
                    Text(
                        text = priceFormatted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = if (canAfford) Color(0xFF4ADE80) else HighwayGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TruckConfiguratorDetailView(
    uiState: TruckDealershipUiState,
    listing: TruckDealershipListing,
    onBack: () -> Unit,
    onSelectEngineOption: (Int) -> Unit,
    onSelectAxleConfig: (AxleConfiguration) -> Unit,
    onSelectRearRatio: (RearAxleRatio) -> Unit,
    onSelectSleeper: (SleeperPackage) -> Unit,
    onSelectFuelTank: (Int) -> Unit,
    onSelectCabling: (CablingPackage) -> Unit,
    onSelectLivery: (VehicleLivery) -> Unit,
    onSelectFullOption: () -> Unit,
    onResetFactoryStandard: () -> Unit,
    onNicknameChanged: (String) -> Unit,
    onSelectBundledTrailer: (String?) -> Unit,
    onPurchase: () -> Unit,
    onDismissNotice: () -> Unit,
) {
    val preview = calculateConfiguredTruck(listing, uiState.configurator)
    val bundledTrailer = uiState.configurator.bundledTrailerId?.let { tid ->
        defaultTrailerMarketCatalog().firstOrNull { it.id == tid }
    }
    val combinedPriceDollars = preview.totalPriceDollars + (bundledTrailer?.priceDollars ?: 0)
    val canAfford = uiState.companyCapitalDollars >= combinedPriceDollars
    val priceFormatted = formatDealerCurrency(combinedPriceDollars)
    val balanceAfter = uiState.companyCapitalDollars - combinedPriceDollars
    val nextUnitCode = "TRK-${(uiState.ownedTruckCount + 1).toString().padStart(2, '0')}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("truck_dealership_detail_screen"),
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
                    .testTag("truck_detail_back_button"),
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
                            contentDescription = "Back to store",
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
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    RegionOriginChip(listing.region)
                    ConditionBadge(listing.condition)
                }
                Text(
                    text = listing.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            CapitalBadgePill(amountDollars = uiState.companyCapitalDollars)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // AM4-Style Realism Showroom + Live Economics & Physics Readout
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("truck_showroom_bay"),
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
                    truckName = listing.name,
                    drawableRes = listing.drawableRes,
                    chassisType = listing.chassisType,
                    aspectRatio = listing.aspectRatio,
                    cabWallRatio = listing.chassisType.cabWallRatio,
                    livery = uiState.configurator.livery,
                    tuningTier = listing.tuningTier,
                    horsepower = preview.engine.horsepower,
                    enginePowerBars = (uiState.configurator.engineOptionIndex + 1).coerceIn(1, 3),
                    fuelTankGal = preview.fuelCapacityGal,
                    fuelFillPercent = 100,
                    axleConfig = uiState.configurator.axleConfig,
                    sleeperPackage = uiState.configurator.sleeperPackage,
                    cablingPackage = uiState.configurator.cablingPackage,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DealerKpiTile("ORDER PRICE", priceFormatted, Color(0xFF4ADE80), Modifier.weight(1f))
                    DealerKpiTile("CRUISE", "${preview.cruiseSpeedMph} mph", ElectricCyan, Modifier.weight(1f))
                    DealerKpiTile("HWY MPG", String.format(Locale.US, "%.1f", preview.effectiveMpg), ElectricCyan, Modifier.weight(1f))
                    DealerKpiTile("500MI NET", "+$${preview.estTripNetMarginDollars}", Color(0xFF4ADE80), Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DealerKpiTile("6% CLIMB", "${preview.gradeClimbMph} mph", HighwayGold, Modifier.weight(1f))
                    DealerKpiTile("TURN RAD", "${String.format(Locale.US, "%.1f", preview.turningRadiusFt)} ft", TextPrimary, Modifier.weight(1f))
                    DealerKpiTile("A-CHECK", "${preview.aCheckIntervalHours}h", HighwayGold, Modifier.weight(1f))
                    DealerKpiTile("PAYLOAD", "${preview.maxPayloadCapacityLbs / 1000}k lb", TextPrimary, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(8.dp))

                // AM4 Realism Compatibility & Trip Sim Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0E131B),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Dock Access: ${preview.dockCompatibilityLabel} · 500mi Diesel: $${preview.fuelCost500MiDollars}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        if (uiState.purchaseNotice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusNoticeBanner(
                message = uiState.purchaseNotice,
                onDismiss = onDismissNotice,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Interactive Factory Order Configurator
        TruckFactoryConfiguratorSection(
            listing = listing,
            config = uiState.configurator,
            onSelectFullOption = onSelectFullOption,
            onResetFactoryStandard = onResetFactoryStandard,
            onSelectEngineOption = onSelectEngineOption,
            onSelectAxleConfig = onSelectAxleConfig,
            onSelectRearRatio = onSelectRearRatio,
            onSelectSleeper = onSelectSleeper,
            onSelectFuelTank = onSelectFuelTank,
            onSelectCabling = onSelectCabling,
            onSelectLivery = onSelectLivery,
            onNicknameChanged = onNicknameChanged,
        )

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(
            title = "Pre-Delivery Inspection & Check Cycle",
            subtitle = "Reliability ${listing.reliabilityScore}% · A-Check cost ~${formatDealerCurrency(preview.aCheckCostDollars)} every ${preview.aCheckIntervalHours} hrs",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HealthGaugeRow("Engine & Drivetrain", listing.engineHealth)
                HealthGaugeRow("Steer & Drive Tires", listing.tireHealth)
                HealthGaugeRow("Air Brakes & Suspension", listing.brakeHealth)
                HealthGaugeRow("Fifth-Wheel Saddle", listing.couplingHealth)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(title = "Bundle Coupled Trailer (Optional)") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Configure a factory trailer to be coupled and delivered together with ${nextUnitCode}, or order tractor bobtail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPillChip(
                        label = "Bobtail (Tractor Only)",
                        selected = uiState.configurator.bundledTrailerId == null,
                        tag = "bundle_trailer_none",
                        onClick = { onSelectBundledTrailer(null) },
                    )
                    defaultTrailerMarketCatalog().forEach { trl ->
                        FilterPillChip(
                            label = "${trl.name} (+${formatDealerCurrency(trl.priceDollars)})",
                            selected = uiState.configurator.bundledTrailerId == trl.id,
                            tag = "bundle_trailer_${trl.id}",
                            onClick = { onSelectBundledTrailer(trl.id) },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(title = "Factory Order Sheet & Delivery") {
            LedgerSpecRow("Assigned Fleet ID", nextUnitCode)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Manufacturer", "${listing.manufacturerName} (${listing.country})")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Bundled Trailer", bundledTrailer?.let { "${it.name} (${it.bodyType.displayCategory})" } ?: "None (Bobtail)")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Delivery Transit", "5 sim-min to Heavy Garage")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Chassis & Aero Cd", "${preview.chassisClass} · Cd ${String.format(Locale.US, "%.2f", preview.dragCoeff)}")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Usable Fuel Range", "${preview.rangeMiles} mi (${preview.fuelCapacityGal} gal)")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Tare / Max GCWR", "${preview.tareWeightLbs / 1000}k / ${preview.gcwrLbs / 1000}k lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Daily Overhead", "$${preview.dailyOverheadDollars}/day")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow(
                "Capital After Order",
                if (canAfford) formatDealerCurrency(balanceAfter) else "Insufficient funds",
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onPurchase,
            enabled = canAfford,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("truck_config_buy_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = NightBase,
                disabledContainerColor = PillSurface,
                disabledContentColor = TextSecondary,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalShipping,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (canAfford) {
                    "Place Order $nextUnitCode · $priceFormatted"
                } else {
                    "Need ${formatDealerCurrency(preview.totalPriceDollars - uiState.companyCapitalDollars)} More Capital"
                },
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
    }
}

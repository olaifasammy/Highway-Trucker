package com.example.ui.fuel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.garage.AssetSectionHeader
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.DetailTabStrip
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.GarageUiState
import com.example.ui.garage.SelectableOptionCard
import com.example.ui.garage.SettingsGroupCard
import com.example.ui.garage.StatusNoticeBanner
import com.example.ui.garage.UnitCodeChip
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FuelStorageScreen(
    uiState: GarageUiState,
    onSelectTab: (FuelStorageTab) -> Unit,
    onRefuelTruck: (String) -> Unit,
    onRefuelAllFromHqTank: () -> Unit,
    onTopUpTruckOil: (String) -> Unit,
    onUpgradeDieselTank: (FuelTankTier) -> Unit,
    onUpgradeOilTank: (OilDrumTier) -> Unit,
    onRunDynamicFuelTrip: (String, Int, Float) -> Unit,
    onOpenFuelTerminal: () -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    val storage = uiState.fuelStorage
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("fuel_storage_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF101926), NightBase, Color(0xFF07090D)),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF17B26A).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.fuel_storage_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${numFmt.format(storage.dieselGallons.roundToInt())} gal Diesel · ${numFmt.format(storage.oilQuarts.roundToInt())} qt Oil",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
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
                            .testTag("fuel_storage_exit_button"),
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
                                    contentDescription = stringResource(id = R.string.cd_exit_fuel_storage),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                DetailTabStrip(
                    tabs = listOf(
                        FuelStorageTab.FUEL_ISLAND to "Fuel Island",
                        FuelStorageTab.TANK_UPGRADES to "Tank Upgrades",
                        FuelStorageTab.USAGE_SIMULATOR to "Burn & Trips",
                    ),
                    selectedTab = uiState.fuelStorageTab,
                    tagPrefix = "fuel_storage_tab",
                    onSelectTab = onSelectTab,
                )

                if (uiState.statusNotice != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusNoticeBanner(
                        message = uiState.statusNotice,
                        onDismiss = onDismissNotice,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "tank_hero_canvas") {
                        FuelStorageTankBayCanvas(storage = storage)
                    }

                    item(key = "storage_kpi_strip") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FuelKpiCard(
                                label = "DIESEL GAL",
                                value = "${numFmt.format(storage.dieselGallons.roundToInt())}",
                                sub = "of ${numFmt.format(storage.dieselCapacityGal)}",
                                accent = HighwayGold,
                                modifier = Modifier.weight(1f),
                            )
                            FuelKpiCard(
                                label = "15W-40 OIL",
                                value = "${numFmt.format(storage.oilQuarts.roundToInt())} qt",
                                sub = "of ${storage.oilCapacityQuarts} qt",
                                accent = Color(0xFF4ADE80),
                                modifier = Modifier.weight(1f),
                            )
                            FuelKpiCard(
                                label = "BURNED",
                                value = "${String.format(Locale.US, "%.0f", storage.totalGallonsBurned)}g",
                                sub = "${numFmt.format(storage.totalMilesSimulated)} mi",
                                accent = ElectricCyan,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "terminal_shortcut_banner") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF141C28),
                            border = BorderStroke(1.dp, PillBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "City Fuel Terminal Wholesale Rack",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Spot $${String.format(Locale.US, "%.2f", storage.dieselSpotPricePerGal)}/gal · Up to -9% tanker bulk discount",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                        color = TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onOpenFuelTerminal,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("open_terminal_from_storage_button"),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HighwayGold),
                                ) {
                                    Text(
                                        text = "Order Fuel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    when (uiState.fuelStorageTab) {
                        FuelStorageTab.FUEL_ISLAND -> {
                            item(key = "pump_all_row") {
                                val missingFleetGal = uiState.trucks.sumOf { it.missingFuelGallons.toDouble() }.toFloat()
                                Button(
                                    onClick = onRefuelAllFromHqTank,
                                    enabled = missingFleetGal > 0.5f && storage.dieselGallons > 0.5f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("fuel_all_from_tank_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF17B26A),
                                        contentColor = NightBase,
                                        disabledContainerColor = PillSurface,
                                        disabledContentColor = TextSecondary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalGasStation,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            missingFleetGal <= 0.5f -> "All Fleet Tractors Fueled"
                                            storage.dieselGallons <= 0.5f -> "HQ Diesel Tank Empty — Order at Terminal"
                                            else -> "Pump All Fleet from HQ Tank (${String.format(Locale.US, "%.0f", minOf(missingFleetGal, storage.dieselGallons))} gal)"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            item(key = "fuel_island_summary") {
                                val trucksNeedingFuel = uiState.trucks.count { it.missingFuelGallons > 0.25f }
                                val missingFleetGal = uiState.trucks.sumOf { it.missingFuelGallons.toDouble() }.toFloat()
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF12161E),
                                    border = BorderStroke(1.dp, PillBorder),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "HQ Fuel Island Status",
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (trucksNeedingFuel == 0) {
                                                "All ${uiState.trucks.size} fleet tractors are topped up. Individual truck refueling is available inside Garage."
                                            } else {
                                                "$trucksNeedingFuel of ${uiState.trucks.size} tractors need ${String.format(Locale.US, "%.0f", missingFleetGal)} gal total. Use Pump All above or refuel individual units in Garage."
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        FuelStorageTab.TANK_UPGRADES -> {
                            item(key = "hq_diesel_tiers") {
                                SettingsGroupCard(
                                    title = "Bulk Diesel Storage Tank",
                                    subtitle = "Expand on-site ULSD storage to capture -9% full-tanker terminal drops.",
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FuelTankTier.entries.forEach { tier ->
                                            val owned = storage.dieselTankTier.capacityGal >= tier.capacityGal
                                            val isCurrent = storage.dieselTankTier == tier
                                            val upgradeCost = (tier.upgradeCostDollars - storage.dieselTankTier.upgradeCostDollars)
                                                .coerceAtLeast(1_500)
                                            SelectableOptionCard(
                                                title = tier.label,
                                                subtitle = tier.detail,
                                                badge = when {
                                                    isCurrent -> "Active Tank"
                                                    owned -> "Superseded"
                                                    else -> "Install $$upgradeCost"
                                                },
                                                selected = isCurrent,
                                                accent = HighwayGold,
                                                tag = "hq_diesel_tier_${tier.storageKey}",
                                                onClick = { if (!owned) onUpgradeDieselTank(tier) },
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "hq_oil_tiers") {
                                SettingsGroupCard(
                                    title = "15W-40 Engine Oil Reserve",
                                    subtitle = "Store wholesale synthetic diesel oil for crankcase top-ups & engine wear protection.",
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OilDrumTier.entries.forEach { tier ->
                                            val owned = storage.oilTankTier.capacityQuarts >= tier.capacityQuarts
                                            val isCurrent = storage.oilTankTier == tier
                                            val upgradeCost = (tier.upgradeCostDollars - storage.oilTankTier.upgradeCostDollars)
                                                .coerceAtLeast(800)
                                            SelectableOptionCard(
                                                title = tier.label,
                                                subtitle = tier.detail,
                                                badge = when {
                                                    isCurrent -> "Active Reserve"
                                                    owned -> "Superseded"
                                                    else -> "Install $$upgradeCost"
                                                },
                                                selected = isCurrent,
                                                accent = Color(0xFF4ADE80),
                                                tag = "hq_oil_tier_${tier.storageKey}",
                                                onClick = { if (!owned) onUpgradeOilTank(tier) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FuelStorageTab.USAGE_SIMULATOR -> {
                            item(key = "sim_header") {
                                AssetSectionHeader(
                                    title = "REAL-TIME FUEL & OIL CONSUMPTION PHYSICS",
                                    hint = "Trailer weight, governor & engine health",
                                )
                            }

                            items(items = uiState.trucks, key = { "sim_${it.id}" }) { truck ->
                                val trailer = uiState.trailerForTruck(truck)
                                TruckFuelUsageSimCard(
                                    truck = truck,
                                    attachedTrailer = trailer,
                                    onRun250Mi = { onRunDynamicFuelTrip(truck.id, 250, 1.0f) },
                                    onRun500Mi = { onRunDynamicFuelTrip(truck.id, 500, 1.0f) },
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
private fun FleetFuelIslandCard(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
    storage: FuelStorageState,
    onRefuelTruck: () -> Unit,
    onTopUpOil: () -> Unit,
) {
    val liveMpg = String.format(Locale.US, "%.1f", truck.effectiveMpg(attachedTrailer))
    val rangeMi = truck.estimatedRangeMiles(attachedTrailer)
    val hqHasDiesel = storage.dieselGallons >= 0.5f
    val hqHasOil = storage.oilQuarts >= 0.5f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fuel_island_truck_${truck.id}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UnitCodeChip(code = truck.unitCode, accent = truck.accentColor)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = truck.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${liveMpg} MPG (${attachedTrailer?.unitCode ?: "Bobtail"}) · Usable Range $rangeMi mi",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Real Diesel Tank Gauge (Gallons / Capacity)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Diesel Saddle Tanks",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", truck.fuelGallons)} / ${truck.effectiveFuelCapacityGal} gal (${truck.fuelPercent}%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = if (truck.fuelPercent <= truck.fuelReservePercent) HighwayGold else Color(0xFF4ADE80),
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (truck.fuelGallons / truck.effectiveFuelCapacityGal.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (truck.fuelPercent <= truck.fuelReservePercent) HighwayGold else Color(0xFF4ADE80),
                trackColor = Color(0xFF1D2430),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Real Engine Oil Gauge (Quarts / Capacity)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Crankcase 15W-40 Oil",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", truck.oilQuarts)} / ${truck.oilCapacityQuarts} qt (${truck.oilPercent}%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = if (truck.oilPercent < 70) HighwayGold else ElectricCyan,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (truck.oilQuarts / truck.oilCapacityQuarts.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (truck.oilPercent < 70) HighwayGold else ElectricCyan,
                trackColor = Color(0xFF1D2430),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRefuelTruck,
                    enabled = truck.missingFuelGallons > 0.25f,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("fuel_storage_refuel_${truck.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (truck.missingFuelGallons > 0.25f) HighwayGold.copy(alpha = 0.65f) else PillBorder,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HighwayGold),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalGasStation,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when {
                            truck.missingFuelGallons <= 0.25f -> "Diesel 100%"
                            hqHasDiesel -> "Pump +${String.format(Locale.US, "%.0f", truck.missingFuelGallons)}g"
                            else -> "Retail $${truck.retailRefuelCostDollars}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onTopUpOil,
                    enabled = truck.missingOilQuarts > 0.15f,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("fuel_storage_oil_${truck.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (truck.missingOilQuarts > 0.15f) ElectricCyan.copy(alpha = 0.65f) else PillBorder,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OilBarrel,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when {
                            truck.missingOilQuarts <= 0.15f -> "Oil Full"
                            hqHasOil -> "Top Up +${String.format(Locale.US, "%.1f", truck.missingOilQuarts)}qt"
                            else -> "Oil $${truck.retailOilCostDollars}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TruckFuelUsageSimCard(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
    onRun250Mi: () -> Unit,
    onRun500Mi: () -> Unit,
) {
    val sim250 = previewDynamicTripSimulation(truck, attachedTrailer, miles = 250, loadFraction = 1.0f)
    val bobtail = String.format(Locale.US, "%.1f", truck.bobtailMpg())
    val loaded = String.format(Locale.US, "%.1f", truck.effectiveMpg(attachedTrailer, 1.0f))
    val grade = String.format(Locale.US, "%.1f", truck.gradeMpg(attachedTrailer, 1.0f))
    val gph = String.format(Locale.US, "%.1f", truck.gallonsPerHourAtCruise(attachedTrailer))
    val g100 = String.format(Locale.US, "%.1f", truck.gallonsPer100Miles(attachedTrailer))

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fuel_sim_card_${truck.id}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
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
                Text(
                    text = "${truck.governorMph} mph · ${truck.dispatchPolicy.label}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = ElectricCyan,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FuelKpiCard(
                    label = "BOBTAIL",
                    value = "$bobtail MPG",
                    sub = "No trailer",
                    accent = Color(0xFF4ADE80),
                    modifier = Modifier.weight(1f),
                )
                FuelKpiCard(
                    label = "LOADED",
                    value = "$loaded MPG",
                    sub = "$g100 g/100m",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                FuelKpiCard(
                    label = "6% GRADE",
                    value = "$grade MPG",
                    sub = "$gph gal/hr",
                    accent = HighwayGold,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "250 mi preview (${sim250.note}): Burns ${String.format(Locale.US, "%.1f", sim250.gallonsBurned)} gal diesel & ${String.format(Locale.US, "%.2f", sim250.oilQuartsBurned)} qt oil · On-board: ${String.format(Locale.US, "%.1f", truck.fuelGallons)} gal",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = TextSecondary,
            )

            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRun250Mi,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sim_trip_250_${truck.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Run 250 mi Haul",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = onRun500Mi,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sim_trip_500_${truck.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighwayGold,
                        contentColor = NightBase,
                    ),
                ) {
                    Text(
                        text = "Run 500 mi Haul",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun FuelKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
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
            Text(
                text = sub,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}

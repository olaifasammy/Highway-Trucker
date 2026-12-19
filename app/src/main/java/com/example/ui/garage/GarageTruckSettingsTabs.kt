package com.example.ui.garage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun TruckHitchAndOpsTab(
    truck: GarageTruck,
    trailers: List<GarageTrailer>,
    allTrucks: List<GarageTruck>,
    drivers: List<FleetDriver>,
    onSetTruckTrailer: (String, String?) -> Unit,
    onAssignDriver: (String, String?) -> Unit,
    onSetDispatchPolicy: (String, DispatchPolicy) -> Unit,
    onToggleAutoDispatch: (String) -> Unit,
) {
    // Only unattached trailers in storage (not coupled to any other truck)
    val attachedTrailer = truck.attachedTrailerId?.let { tid -> trailers.firstOrNull { it.id == tid } }
    val unattachedTrailers = trailers.filter { tr ->
        allTrucks.none { other -> other.attachedTrailerId == tr.id }
    }

    // Only unassigned drivers (not assigned to any other truck)
    val assignedDriver = truck.assignedDriverId?.let { did -> drivers.firstOrNull { it.id == did } }
    val unassignedDrivers = drivers.filter { d ->
        allTrucks.none { other -> other.assignedDriverId == d.id }
    }

    var hitchDropdownOpen by rememberSaveable(truck.id) { mutableStateOf(false) }
    var driverDropdownOpen by rememberSaveable(truck.id) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Fifth-Wheel Coupling (toggleable dropdown showing ONLY unattached storage trailers)
        SettingsGroupCard(
            title = "Fifth-Wheel Coupling",
            subtitle = if (attachedTrailer != null) {
                "Coupled: ${attachedTrailer.unitCode} · ${attachedTrailer.name} (${attachedTrailer.bodyType.displayCategory})"
            } else {
                "Bobtail · ${unattachedTrailers.size} unattached trailer(s) in Storage"
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { hitchDropdownOpen = !hitchDropdownOpen },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("truck_hitch_toggle_${truck.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = if (hitchDropdownOpen) "Hide Storage Trailers" else "Hitch Trailer (${unattachedTrailers.size})",
                            fontSize = 11.5.sp,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (hitchDropdownOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    if (attachedTrailer != null) {
                        OutlinedButton(
                            onClick = {
                                onSetTruckTrailer(truck.id, null)
                                hitchDropdownOpen = false
                            },
                            modifier = Modifier.testTag("truck_hitch_none"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFF04438).copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "Unhitch",
                                fontSize = 11.5.sp,
                                color = Color(0xFFF04438),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = hitchDropdownOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (unattachedTrailers.isEmpty()) {
                            Text(
                                text = "No unattached trailers available in Company Storage. Unhitch from another tractor or buy one in Trailer Market.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        } else {
                            unattachedTrailers.forEach { trailer ->
                                SelectableOptionCard(
                                    title = "${trailer.unitCode} · ${trailer.name}",
                                    subtitle = "${trailer.bodyType.displayCategory} · ${trailer.capacityLabel}",
                                    badge = "In Storage · Hitch",
                                    selected = false,
                                    accent = trailer.accentColor,
                                    tag = "truck_hitch_${trailer.id}",
                                    onClick = {
                                        onSetTruckTrailer(truck.id, trailer.id)
                                        hitchDropdownOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Dispatch Operating Policy & Auto-Contracts
        SettingsGroupCard(
            title = "Dispatch Operating Policy",
            subtitle = "Set how automated fleet dispatch balances fuel burn vs delivery pace.",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DispatchPolicy.entries.forEach { policy ->
                    val selected = truck.dispatchPolicy == policy
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetDispatchPolicy(truck.id, policy) }
                            .testTag("policy_${policy.storageKey}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) policy.accentColor.copy(alpha = 0.14f) else Color(0xFF0E131B),
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 1.dp,
                            color = if (selected) policy.accentColor else PillBorder,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = policy.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                color = if (selected) policy.accentColor else TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = policy.wearLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Accept Regional Contracts",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Dispatch automatically when driver & trailer are ready",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = truck.autoDispatchEnabled,
                    onCheckedChange = { onToggleAutoDispatch(truck.id) },
                    modifier = Modifier.testTag("truck_auto_dispatch_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NightBase,
                        checkedTrackColor = ElectricCyan,
                    ),
                )
            }
        }

        // 3. Fleet Driver Assignment (toggleable dropdown showing ONLY unassigned drivers)
        SettingsGroupCard(
            title = "Driver Assignment",
            subtitle = if (assignedDriver != null) {
                "Assigned: ${assignedDriver.name} (${assignedDriver.specialty} · Safety ${assignedDriver.safetyScore}%)"
            } else {
                "Unassigned · ${unassignedDrivers.size} available driver(s) in Roster"
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { driverDropdownOpen = !driverDropdownOpen },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("truck_driver_toggle_${truck.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = if (driverDropdownOpen) "Hide Available Drivers" else "Assign Driver (${unassignedDrivers.size})",
                            fontSize = 11.5.sp,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (driverDropdownOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    if (assignedDriver != null) {
                        OutlinedButton(
                            onClick = {
                                onAssignDriver(truck.id, null)
                                driverDropdownOpen = false
                            },
                            modifier = Modifier.testTag("driver_none"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFF04438).copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "Relieve",
                                fontSize = 11.5.sp,
                                color = Color(0xFFF04438),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = driverDropdownOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (unassignedDrivers.isEmpty()) {
                            Text(
                                text = "No unassigned drivers available. Relieve a driver from another tractor or hire in City Hall.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        } else {
                            unassignedDrivers.forEach { driver ->
                                SelectableOptionCard(
                                    title = driver.name,
                                    subtitle = "${driver.specialty} · Safety ${driver.safetyScore}%",
                                    badge = "$${driver.dailyWageDollars}/d · Assign",
                                    selected = false,
                                    accent = ElectricCyan,
                                    tag = "driver_${driver.id}",
                                    onClick = {
                                        onAssignDriver(truck.id, driver.id)
                                        driverDropdownOpen = false
                                    },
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
internal fun TruckTuningAndRulesTab(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
    onAdjustGovernor: (String, Int) -> Unit,
    onSetFuelReserve: (String, Int) -> Unit,
    onSetServiceThreshold: (String, Int) -> Unit,
    onSetNightWeatherPolicy: (String, NightWeatherPolicy) -> Unit,
    onInstallUpgrade: (String, TruckUpgradeId) -> Unit,
) {
    val mpg = String.format(Locale.US, "%.1f", truck.effectiveMpg(attachedTrailer))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupCard(
            title = "ECM Speed Governor",
            subtitle = "Limit cruising speed across routes. ${truck.tuningTier.label} caps ECM at ${truck.maxGovernorMph} mph.",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "${truck.governorMph} mph max",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("governor_value_text"),
                    )
                    Text(
                        text = "Projected economy: $mpg MPG · Ceiling ${truck.maxGovernorMph} mph",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StepperIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Decrease speed governor",
                        enabled = truck.governorMph > 58,
                        tag = "governor_decrease_button",
                        onClick = { onAdjustGovernor(truck.id, -1) },
                    )
                    StepperIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Increase speed governor",
                        enabled = truck.governorMph < truck.maxGovernorMph,
                        tag = "governor_increase_button",
                        onClick = { onAdjustGovernor(truck.id, +1) },
                    )
                }
            }
        }

        SettingsGroupCard(
            title = "Route Refuel & Shop Rules",
            subtitle = "Automated thresholds before drivers divert for fuel or preventive shop work.",
        ) {
            Text(
                text = "En-Route Refuel Trigger",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            ThresholdChipRow(
                options = listOf(15, 25, 35),
                selected = truck.fuelReservePercent,
                tagPrefix = "fuel_reserve",
                onSelect = { onSetFuelReserve(truck.id, it) },
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Auto-Shop Maintenance Trigger",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            ThresholdChipRow(
                options = listOf(70, 80, 90),
                selected = truck.serviceThresholdPercent,
                tagPrefix = "service_threshold",
                onSelect = { onSetServiceThreshold(truck.id, it) },
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NightWeatherPolicy.entries.forEach { policy ->
                    SelectableOptionCard(
                        title = policy.label,
                        subtitle = policy.detail,
                        badge = null,
                        selected = truck.nightWeatherPolicy == policy,
                        accent = HighwayGold,
                        tag = "night_policy_${policy.storageKey}",
                        onClick = { onSetNightWeatherPolicy(truck.id, policy) },
                    )
                }
            }
        }

        SettingsGroupCard(
            title = "Powertrain & Fleet Upgrades",
            subtitle = "${truck.tuningTier.label}: ${truck.tuningTier.engineeringReason}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TruckUpgradeId.entries.forEach { upgrade ->
                    val installed = upgrade in truck.installedUpgrades
                    val blockedReason = truck.upgradeBlockedReason(upgrade)
                    val priceText = NumberFormat.getCurrencyInstance(Locale.US).apply {
                        maximumFractionDigits = 0
                    }.format(upgrade.costDollars)

                    if (!installed && blockedReason != null) {
                        LockedHardwareCard(
                            title = upgrade.title,
                            lockReason = blockedReason,
                            tag = "upgrade_${upgrade.storageKey}_locked",
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (installed) Color(0xFF13231D) else Color(0xFF0E131B),
                            border = BorderStroke(
                                1.dp,
                                if (installed) Color(0xFF17B26A).copy(alpha = 0.55f) else PillBorder,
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
                                        text = upgrade.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = upgrade.specDelta,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                        color = TextSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (installed) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF17B26A).copy(alpha = 0.16f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF4ADE80),
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Fitted",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = Color(0xFF4ADE80),
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onInstallUpgrade(truck.id, upgrade) },
                                        modifier = Modifier.testTag("upgrade_${upgrade.storageKey}"),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HighwayGold),
                                    ) {
                                        Text(
                                            text = priceText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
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
    }
}

@Composable
internal fun TruckServiceAndSpecsTab(
    truck: GarageTruck,
    hqTankHasDiesel: Boolean,
    onRefuelTruck: (String) -> Unit,
    onServiceTruck: (String) -> Unit,
) {
    val refuelCost = truck.retailRefuelCostDollars
    val serviceCost = truck.serviceCostDollars
    val fuelLabel = "Diesel Tank (${String.format(Locale.US, "%.1f", truck.fuelGallons)} / ${truck.effectiveFuelCapacityGal} gal)"
    val oilLabel = "Engine Oil (${String.format(Locale.US, "%.1f", truck.oilQuarts)} / ${truck.oilCapacityQuarts} qt)"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupCard(
            title = "Mechanical Telemetry & Service",
            subtitle = "Keep drivetrain, oil, tires, brakes, and fifth wheel healthy to prevent fuel penalty.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HealthGaugeRow(label = "Engine & Drivetrain", percent = truck.engineHealth)
                HealthGaugeRow(label = "Steer & Drive Tires", percent = truck.tireHealth)
                HealthGaugeRow(label = "Air Brakes & Suspension", percent = truck.brakeHealth)
                HealthGaugeRow(label = "Fifth-Wheel Saddle", percent = truck.couplingHealth)
                HealthGaugeRow(label = fuelLabel, percent = truck.fuelPercent)
                HealthGaugeRow(label = oilLabel, percent = truck.oilPercent)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onRefuelTruck(truck.id) },
                    enabled = truck.missingFuelGallons > 0.25f && truck.fuelPercent < 100,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("truck_refuel_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (truck.fuelPercent < 100) ElectricCyan.copy(alpha = 0.6f) else PillBorder,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalGasStation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            truck.fuelPercent >= 100 || truck.missingFuelGallons <= 0.25f -> "Full Tank"
                            hqTankHasDiesel -> "HQ Tank (+${String.format(Locale.US, "%.0f", truck.missingFuelGallons)}g)"
                            else -> "Retail $$refuelCost"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = { onServiceTruck(truck.id) },
                    enabled = serviceCost > 0,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("truck_service_button"),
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
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (serviceCost <= 0) "100% Serviced" else "Service $$serviceCost",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        SettingsGroupCard(title = "Engineering Physics & Overhead") {
            LedgerSpecRow("Fleet Unit ID", truck.unitCode)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Make & Origin", "${truck.manufacturer} · ${truck.originRegion.label}")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Chassis & Drive", "${truck.axleConfig.label} · ${truck.sleeperPackage.label}")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Powertrain", truck.powerSpec)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Torque Curve", truck.torqueSpec)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Rear Axle Ratio", truck.rearAxleRatio.label)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Aero Drag (Cd)", String.format(Locale.US, "%.2f", truck.effectiveDragCoeff))
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("6% Grade Climb (Loaded)", "${truck.gradeClimbMph(null)} mph")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Turning Radius", String.format(Locale.US, "%.1f ft", truck.effectiveTurningRadiusFt))
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Dock Bay Clearance", truck.dockBayClass)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Usable Fuel Range", "${truck.estimatedRangeMiles(null)} mi (Full: ${truck.fullTankRangeMiles(null)} mi)")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Burn Rate (Bobtail)", "${String.format(Locale.US, "%.1f", truck.gallonsPer100Miles(null))} gal/100mi")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("A-Check / Parts", "${truck.aCheckIntervalHours} hrs · ${String.format(Locale.US, "%.2fx", truck.partsCostFactor)}")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Reliability Rating", "${truck.reliabilityScore}%")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Odometer", "${NumberFormat.getIntegerInstance(Locale.US).format(truck.odometerMiles)} mi")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Tractor Tare Weight", "${NumberFormat.getIntegerInstance(Locale.US).format(truck.tareWeightLbs)} lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Rated GCWR", "${NumberFormat.getIntegerInstance(Locale.US).format(truck.effectiveGcwrLbs)} lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Daily Fixed Overhead", "$${truck.dailyOverheadDollars}/day")
        }
    }
}

@Composable
private fun StepperIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            shape = CircleShape,
            color = if (enabled) Color(0xFF1A2535) else Color(0xFF0E131B),
            border = BorderStroke(1.dp, if (enabled) ElectricCyan.copy(alpha = 0.55f) else PillBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) ElectricCyan else TextSecondary.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ThresholdChipRow(
    options: List<Int>,
    selected: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { pct ->
            val isSelected = pct == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(pct) }
                    .testTag("${tagPrefix}_$pct"),
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) ElectricCyan.copy(alpha = 0.14f) else Color(0xFF0E131B),
                border = BorderStroke(
                    1.dp,
                    if (isSelected) ElectricCyan else PillBorder,
                ),
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = if (isSelected) ElectricCyan else TextSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

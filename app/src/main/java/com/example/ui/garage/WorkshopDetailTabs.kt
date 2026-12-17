package com.example.ui.garage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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

@Composable
internal fun WorkshopTruckRepairTab(
    truck: GarageTruck,
    hqTankHasDiesel: Boolean,
    onRepairTruckPart: (String, TruckPartType) -> Unit,
    onRepairTruckZone: (String, TruckPartZone) -> Unit,
    onRepairAllTruckParts: (String) -> Unit,
    onRefuelTruck: (String) -> Unit,
) {
    val refuelCost = truck.retailRefuelCostDollars
    val totalOverhaulCost = truck.serviceCostDollars

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick bay service actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onRefuelTruck(truck.id) },
                enabled = truck.missingFuelGallons > 0.25f && truck.fuelPercent < 100,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("workshop_refuel_button"),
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
                        truck.fuelPercent >= 100 || truck.missingFuelGallons <= 0.25f -> "Tank Full"
                        hqTankHasDiesel -> "HQ Fuel (+${truck.missingFuelGallons.toInt()}g)"
                        else -> "Retail $$refuelCost"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                )
            }

            Button(
                onClick = { onRepairAllTruckParts(truck.id) },
                enabled = totalOverhaulCost > 0,
                modifier = Modifier
                    .weight(1.25f)
                    .minimumInteractiveComponentSize()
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
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (totalOverhaulCost <= 0) "All 10 Parts 100%" else "Full Overhaul $$totalOverhaulCost",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Individual repairable systems grouped by mechanical zone
        TruckPartZone.entries.forEach { zone ->
            val zoneParts = TruckPartType.entries.filter { it.zone == zone }
            val zoneCost = zoneParts.sumOf { truck.partRepairCost(it) }

            SettingsGroupCard(
                title = zone.label,
                subtitle = if (zoneCost > 0) {
                    "Inspect & replace worn components · Zone total $$zoneCost"
                } else {
                    "All components in this zone are at 100% factory tolerance"
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (zoneCost > 0) {
                        OutlinedButton(
                            onClick = { onRepairTruckZone(truck.id, zone) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("workshop_repair_zone_${zone.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        ) {
                            Text(
                                text = "Repair Entire ${zone.label} · $$zoneCost",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    zoneParts.forEach { part ->
                        val health = truck.partHealth(part)
                        val cost = truck.partRepairCost(part)
                        PartRepairItemRow(
                            title = part.label,
                            detail = part.detail,
                            healthPct = health,
                            repairCostDollars = cost,
                            buttonTag = "workshop_repair_part_${part.storageKey}",
                            onRepair = { onRepairTruckPart(truck.id, part) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WorkshopTruckVisualsAndTuningTab(
    truck: GarageTruck,
    onRepaintTruck: (String, VehicleLivery) -> Unit,
    onRetrofitCabling: (String, CablingPackage) -> Unit,
    onSwapTruckAxle: (String, AxleConfiguration) -> Unit,
    onUpgradeFuelTanks: (String, Int) -> Unit,
    onSwapRearRatio: (String, RearAxleRatio) -> Unit,
    onAdjustGovernor: (String, Int) -> Unit,
    onInstallUpgrade: (String, TruckUpgradeId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Chassis Engineering Limit Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workshop_tuning_ceiling_card"),
            shape = RoundedCornerShape(14.dp),
            color = truck.tuningTier.accentColor.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, truck.tuningTier.accentColor.copy(alpha = 0.45f)),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "${truck.tuningTier.label} · Max ECM ${truck.maxGovernorMph} mph",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    color = truck.tuningTier.accentColor,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = truck.tuningTier.engineeringReason,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                )
            }
        }

        // 1. Paint Booth Livery ($650)
        SettingsGroupCard(
            title = "Paint Booth & Fleet Livery ($650)",
            subtitle = "Refinish cab coat — updates live on truck bay & garage roster.",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VehicleLivery.entries.forEach { livery ->
                    val selected = truck.livery == livery
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onRepaintTruck(truck.id, livery) }
                            .testTag("workshop_livery_${livery.storageKey}"),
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
                                text = if (selected) "${livery.label} · Fitted" else livery.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = if (selected) TextPrimary else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        // 2. Cabling & Gladhand Expansion
        SettingsGroupCard(
            title = "Gladhand Cabling & Aux Lines",
            subtitle = "Expand pogo mast lines for reefer power & telemetry within alternator limits.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CablingPackage.entries.forEach { cabling ->
                    val installed = truck.cablingPackage == cabling
                    val allowed = cabling.coilCount <= truck.maxCablingTier.coilCount
                    val cost = (cabling.priceDeltaDollars - truck.cablingPackage.priceDeltaDollars).coerceAtLeast(450)
                    when {
                        !allowed -> LockedHardwareCard(
                            title = cabling.label,
                            lockReason = "Electrical cap: ${truck.name} maxes out at ${truck.maxCablingTier.shortLabel}",
                            tag = "workshop_cabling_${cabling.storageKey}_locked",
                        )
                        else -> SelectableOptionCard(
                            title = cabling.label,
                            subtitle = cabling.detail,
                            badge = if (installed) "Installed" else "Fit $$cost",
                            selected = installed,
                            accent = cabling.accentColor,
                            tag = "workshop_cabling_${cabling.storageKey}",
                            onClick = { if (!installed) onRetrofitCabling(truck.id, cabling) },
                        )
                    }
                }
            }
        }

        // 3. Drive Axle Conversion
        SettingsGroupCard(
            title = "Drive Axle & Bogie Conversion",
            subtitle = "Re-spec rear suspension within chassis rail capacity.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AxleConfiguration.entries.forEach { axle ->
                    val installed = truck.axleConfig == axle
                    val allowed = axle in truck.allowedAxles
                    val cost = (axle.priceDeltaDollars - truck.axleConfig.priceDeltaDollars).coerceAtLeast(850)
                    when {
                        !allowed -> LockedHardwareCard(
                            title = axle.label,
                            lockReason = "Frame limit: ${truck.name} cannot accept ${axle.label}",
                            tag = "workshop_axle_${axle.storageKey}_locked",
                        )
                        else -> SelectableOptionCard(
                            title = axle.label,
                            subtitle = axle.detail,
                            badge = if (installed) "Fitted" else "Convert $$cost",
                            selected = installed,
                            accent = HighwayGold,
                            tag = "workshop_axle_${axle.storageKey}",
                            onClick = { if (!installed) onSwapTruckAxle(truck.id, axle) },
                        )
                    }
                }
            }
        }

        // 4. Saddle Fuel Tank Swap + Rear Ratio
        SettingsGroupCard(
            title = "Saddle Fuel Tanks & Differential Ratio",
            subtitle = "Swap frame-rail fuel capacity or re-gear drive axles.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(180, 240, 320).forEach { gal ->
                        val allowed = gal in truck.allowedTankCapacitiesGal
                        val selected = truck.baseFuelCapacityGal == gal
                        val cost = ((gal - truck.baseFuelCapacityGal).coerceAtLeast(20) * 24).coerceAtLeast(750)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = allowed && !selected) { onUpgradeFuelTanks(truck.id, gal) }
                                .testTag("workshop_tank_$gal"),
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                !allowed -> Color(0xFF0A0D13)
                                selected -> ElectricCyan.copy(alpha = 0.14f)
                                else -> Color(0xFF0E131B)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricCyan else PillBorder.copy(alpha = if (allowed) 1f else 0.45f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "$gal gal",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                    color = if (!allowed) TextSecondary.copy(alpha = 0.4f) else if (selected) ElectricCyan else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when {
                                        !allowed -> "Locked"
                                        selected -> "Fitted"
                                        else -> "$$cost"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (!allowed) Color(0xFFF87171).copy(alpha = 0.75f) else TextSecondary,
                                )
                            }
                        }
                    }
                }

                RearAxleRatio.entries.forEach { ratio ->
                    val installed = truck.rearAxleRatio == ratio
                    val cost = (ratio.priceDeltaDollars - truck.rearAxleRatio.priceDeltaDollars).coerceAtLeast(650)
                    SelectableOptionCard(
                        title = ratio.label,
                        subtitle = ratio.detail,
                        badge = if (installed) "Installed" else "Swap $$cost",
                        selected = installed,
                        accent = ElectricCyan,
                        tag = "workshop_ratio_${ratio.storageKey}",
                        onClick = { if (!installed) onSwapRearRatio(truck.id, ratio) },
                    )
                }
            }
        }

        // 5. ECM Governor & Stage 1-3 Hardware Upgrades
        SettingsGroupCard(
            title = "ECM Governor & Stage Retrofits",
            subtitle = "Higher stages lock out if chassis cooling or frame rating falls short.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Governor: ${truck.governorMph} / ${truck.maxGovernorMph} mph max",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("workshop_gov_text"),
                        )
                        Text(
                            text = "Enforced by ${truck.tuningTier.label}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = TextSecondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        WorkshopStepperBtn(
                            icon = Icons.Rounded.Remove,
                            description = "Lower governor",
                            enabled = truck.governorMph > 58,
                            tag = "workshop_gov_dec",
                            onClick = { onAdjustGovernor(truck.id, -1) },
                        )
                        WorkshopStepperBtn(
                            icon = Icons.Rounded.Add,
                            description = "Raise governor",
                            enabled = truck.governorMph < truck.maxGovernorMph,
                            tag = "workshop_gov_inc",
                            onClick = { onAdjustGovernor(truck.id, +1) },
                        )
                    }
                }

                TruckUpgradeId.entries.forEach { upgrade ->
                    val installed = upgrade in truck.installedUpgrades
                    val blockedReason = truck.upgradeBlockedReason(upgrade)
                    when {
                        !installed && blockedReason != null -> LockedHardwareCard(
                            title = "${upgrade.title} (Stage ${upgrade.requiredTierLevel})",
                            lockReason = blockedReason,
                            tag = "workshop_upgrade_${upgrade.storageKey}_locked",
                        )
                        else -> SelectableOptionCard(
                            title = upgrade.title,
                            subtitle = upgrade.specDelta,
                            badge = if (installed) "Fitted" else "Fit $${upgrade.costDollars}",
                            selected = installed,
                            accent = HighwayGold,
                            tag = "workshop_upgrade_${upgrade.storageKey}",
                            onClick = { if (!installed) onInstallUpgrade(truck.id, upgrade) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PartRepairItemRow(
    title: String,
    detail: String,
    healthPct: Int,
    repairCostDollars: Int,
    buttonTag: String,
    onRepair: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(
            1.dp,
            if (healthPct < 80) HighwayGold.copy(alpha = 0.45f) else PillBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (repairCostDollars <= 0 || healthPct >= 100) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF17B26A).copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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
                                text = "100%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color(0xFF4ADE80),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onRepair,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(buttonTag),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HighwayGold),
                    ) {
                        Text(
                            text = "Fix $$repairCostDollars",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            HealthGaugeRow(label = "Condition", percent = healthPct)
        }
    }
}

@Composable
private fun WorkshopStepperBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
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
                    contentDescription = description,
                    tint = if (enabled) ElectricCyan else TextSecondary.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

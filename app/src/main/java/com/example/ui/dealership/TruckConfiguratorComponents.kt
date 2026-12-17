package com.example.ui.dealership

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.LockedHardwareCard
import com.example.ui.garage.RearAxleRatio
import com.example.ui.garage.SelectableOptionCard
import com.example.ui.garage.SettingsGroupCard
import com.example.ui.garage.SleeperPackage
import com.example.ui.garage.TruckRegion
import com.example.ui.garage.VehicleLivery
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

@Composable
internal fun TruckFactoryConfiguratorSection(
    listing: TruckDealershipListing,
    config: TruckConfiguratorState,
    onSelectFullOption: () -> Unit,
    onResetFactoryStandard: () -> Unit,
    onSelectEngineOption: (Int) -> Unit,
    onSelectAxleConfig: (AxleConfiguration) -> Unit,
    onSelectRearRatio: (RearAxleRatio) -> Unit,
    onSelectSleeper: (SleeperPackage) -> Unit,
    onSelectFuelTank: (Int) -> Unit,
    onSelectCabling: (CablingPackage) -> Unit,
    onSelectLivery: (VehicleLivery) -> Unit,
    onNicknameChanged: (String) -> Unit,
) {
    val isFullOpt = isFullOptionConfig(listing, config)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Trim Level Quick Toggle: Factory Base vs Full Option (respecting chassis ceiling!)
        SettingsGroupCard(
            title = "Trim Preset & Chassis Engineering Ceiling",
            subtitle = "${listing.tuningTier.label} · ${listing.tuningTier.engineeringReason} (Max Gov ${listing.maxGovernorMph} mph)",
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onResetFactoryStandard)
                        .testTag("config_preset_standard"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isFullOpt) ElectricCyan.copy(alpha = 0.14f) else Color(0xFF0E131B),
                    border = BorderStroke(
                        width = if (!isFullOpt) 1.4.dp else 1.dp,
                        color = if (!isFullOpt) ElectricCyan else PillBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Factory Spec",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                            color = if (!isFullOpt) ElectricCyan else TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Standard Base Build",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSelectFullOption)
                        .testTag("config_preset_full_option"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isFullOpt) HighwayGold.copy(alpha = 0.16f) else Color(0xFF0E131B),
                    border = BorderStroke(
                        width = if (isFullOpt) 1.5.dp else 1.dp,
                        color = if (isFullOpt) HighwayGold else PillBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = HighwayGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Full Option",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                color = HighwayGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Max Model Spec",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // 1. Engine Powertrain Selector
        SettingsGroupCard(
            title = "1. Engine & Powertrain Spec",
            subtitle = "Higher HP boosts cruise & climb speed; engine stage is limited to factory block lineup.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listing.engineOptions.forEachIndexed { idx, option ->
                    val badge = buildString {
                        if (option.priceDeltaDollars == 0) {
                            append("Included")
                        } else {
                            append("+${formatDealerCurrency(option.priceDeltaDollars)}")
                        }
                        if (option.cruiseSpeedDeltaMph > 0) {
                            append(" · +${option.cruiseSpeedDeltaMph} mph")
                        }
                        if (option.mpgDelta != 0f) {
                            val sign = if (option.mpgDelta > 0f) "+" else ""
                            append(" · $sign${String.format(Locale.US, "%.1f", option.mpgDelta)} MPG")
                        }
                    }
                    SelectableOptionCard(
                        title = option.label,
                        subtitle = "${option.powerSpec} · ${option.torqueSpec}",
                        badge = badge,
                        selected = config.engineOptionIndex == idx,
                        accent = ElectricCyan,
                        tag = "config_engine_$idx",
                        onClick = { onSelectEngineOption(idx) },
                    )
                }
            }
        }

        // 2. Drive Axle Configuration (enforces chassis physical limits)
        SettingsGroupCard(
            title = "2. Drive Axle Configuration",
            subtitle = "Not all frames accept 6x2 lift or 8x4 tridem axles — locked options show chassis limit.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AxleConfiguration.entries.forEach { axle ->
                    val allowed = axle in listing.allowedAxles
                    val deltaText = when {
                        axle.priceDeltaDollars < 0 -> "-${formatDealerCurrency(-axle.priceDeltaDollars)}"
                        axle.priceDeltaDollars > 0 -> "+${formatDealerCurrency(axle.priceDeltaDollars)}"
                        else -> "Standard"
                    }
                    if (allowed) {
                        SelectableOptionCard(
                            title = axle.label,
                            subtitle = axle.detail,
                            badge = deltaText,
                            selected = config.axleConfig == axle,
                            accent = HighwayGold,
                            tag = "config_axle_${axle.storageKey}",
                            onClick = { onSelectAxleConfig(axle) },
                        )
                    } else {
                        LockedHardwareCard(
                            title = axle.label,
                            lockReason = if (axle == AxleConfiguration.AXLE_8X4) {
                                "Chassis limit: ${listing.name} frame cannot fit 8x4 tridem bogie"
                            } else {
                                "Heavy frame spec: 6x2 lightweight tag axle not supported"
                            },
                            tag = "config_axle_${axle.storageKey}_locked",
                        )
                    }
                }
            }
        }

        // 3. Rear Axle Gear Ratio
        SettingsGroupCard(
            title = "3. Rear Axle Gear Ratio",
            subtitle = "Overdrive ratios trim fuel burn; 3.91 gears unlock +8 mph steep mountain climb speed.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RearAxleRatio.entries.forEach { ratio ->
                    val badge = if (ratio.priceDeltaDollars == 0) {
                        "Included"
                    } else {
                        "+${formatDealerCurrency(ratio.priceDeltaDollars)}"
                    }
                    SelectableOptionCard(
                        title = ratio.label,
                        subtitle = ratio.detail,
                        badge = badge,
                        selected = config.rearAxleRatio == ratio,
                        accent = ElectricCyan,
                        tag = "config_ratio_${ratio.storageKey}",
                        onClick = { onSelectRearRatio(ratio) },
                    )
                }
            }
        }

        // 4. Cab & Sleeper Aerodynamics (enforces cabover/sleeper compatibility)
        SettingsGroupCard(
            title = "4. Cab & Sleeper Aero Package",
            subtitle = "Cabovers and classic longhoods cannot fit high-roof interstate aero fairings.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SleeperPackage.entries.forEach { sleeper ->
                    val allowed = sleeper in listing.allowedSleepers
                    val deltaText = when {
                        sleeper.priceDeltaDollars < 0 -> "-${formatDealerCurrency(-sleeper.priceDeltaDollars)}"
                        sleeper.priceDeltaDollars > 0 -> "+${formatDealerCurrency(sleeper.priceDeltaDollars)}"
                        else -> "Standard"
                    }
                    if (allowed) {
                        SelectableOptionCard(
                            title = sleeper.label,
                            subtitle = sleeper.detail,
                            badge = deltaText,
                            selected = config.sleeperPackage == sleeper,
                            accent = Color(0xFF4ADE80),
                            tag = "config_sleeper_${sleeper.storageKey}",
                            onClick = { onSelectSleeper(sleeper) },
                        )
                    } else {
                        LockedHardwareCard(
                            title = sleeper.label,
                            lockReason = "Cab limit: ${listing.name} cab geometry does not support 86\" US High-Roof",
                            tag = "config_sleeper_${sleeper.storageKey}_locked",
                        )
                    }
                }
            }
        }

        // 5. Gladhand Air & Electrical Cabling Expansion
        SettingsGroupCard(
            title = "5. Cabling & Gladhand Expansion",
            subtitle = "Upgrades rear pogo lines for reefer power, smart ABS telemetry, and wet-kit hydraulics.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CablingPackage.entries.forEach { cabling ->
                    val allowed = listing.isCablingAllowed(cabling)
                    val badge = if (cabling.priceDeltaDollars == 0) {
                        "Included"
                    } else {
                        "+${formatDealerCurrency(cabling.priceDeltaDollars)}"
                    }
                    if (allowed) {
                        SelectableOptionCard(
                            title = cabling.label,
                            subtitle = cabling.detail,
                            badge = badge,
                            selected = config.cablingPackage == cabling,
                            accent = cabling.accentColor,
                            tag = "config_cabling_${cabling.storageKey}",
                            onClick = { onSelectCabling(cabling) },
                        )
                    } else {
                        LockedHardwareCard(
                            title = cabling.label,
                            lockReason = "Electrical cap: alternator & chassis bus max out at ${listing.maxCablingTier.shortLabel}",
                            tag = "config_cabling_${cabling.storageKey}_locked",
                        )
                    }
                }
            }
        }

        // 6. Fuel Tank Size, Fleet Livery & Custom Registry Name
        SettingsGroupCard(
            title = "6. Saddle Fuel Tanks, Paint & Callsign",
            subtitle = "Short urban wheelbases cap at 240 gal; paint coat and callsign apply to delivery.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple(180, "180 gal", "-$650"),
                        Triple(240, "240 gal", "Std"),
                        Triple(320, "320 gal", "+$1,550"),
                    ).forEach { (gal, title, delta) ->
                        val allowed = gal in listing.allowedTankCapacitiesGal
                        val selected = config.fuelTankGal == gal
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = allowed) { onSelectFuelTank(gal) }
                                .testTag("config_tank_$gal"),
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                !allowed -> Color(0xFF0A0D13)
                                selected -> ElectricCyan.copy(alpha = 0.14f)
                                else -> Color(0xFF0E131B)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) ElectricCyan else PillBorder.copy(alpha = if (allowed) 1f else 0.45f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                    color = when {
                                        !allowed -> TextSecondary.copy(alpha = 0.4f)
                                        selected -> ElectricCyan
                                        else -> TextPrimary
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (allowed) delta else "Locked",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (allowed) TextSecondary else Color(0xFFF87171).copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VehicleLivery.entries.forEach { livery ->
                        val selected = config.livery == livery
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectLivery(livery) }
                                .testTag("config_livery_${livery.storageKey}"),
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
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = config.customNickname,
                    onValueChange = onNicknameChanged,
                    singleLine = true,
                    label = { Text("Custom Fleet Callsign (Optional)") },
                    placeholder = { Text("e.g. Pacific Express") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("config_nickname_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = PillBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = NightBase,
                        unfocusedContainerColor = NightBase,
                        focusedLabelColor = ElectricCyan,
                        unfocusedLabelColor = TextSecondary,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun ConditionBadge(condition: ListingCondition) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = condition.accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, condition.accent.copy(alpha = 0.45f)),
    ) {
        Text(
            text = condition.badgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
            color = condition.accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun RegionOriginChip(region: TruckRegion) {
    val accent = when (region) {
        TruckRegion.AMERICAS -> Color(0xFF38BDF8)
        TruckRegion.EUROPE -> Color(0xFF818CF8)
        TruckRegion.ASIA -> Color(0xFF2DD4BF)
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Text(
            text = region.badge,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
            color = accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun PhysicsBadgeChip(
    label: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = accent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
        )
    }
}

@Composable
internal fun DealerKpiTile(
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
                color = TextKicker,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun formatDealerCurrency(amount: Int): String =
    NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }.format(amount)

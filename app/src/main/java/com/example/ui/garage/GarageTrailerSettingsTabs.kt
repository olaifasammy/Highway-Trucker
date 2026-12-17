package com.example.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
internal fun TrailerAssignmentTab(
    trailer: GarageTrailer,
    trucks: List<GarageTruck>,
    ownerTruck: GarageTruck?,
    onSetTrailerTruck: (String, String?) -> Unit,
    onSetCargoMode: (String, TrailerCargoMode) -> Unit,
    onSetTireRule: (String, TrailerTireRule) -> Unit,
    onToggleAutoPool: (String) -> Unit,
) {
    val compatibleModes = TrailerCargoMode.entries.filter { it.forBodyType == trailer.bodyType }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupCard(
            title = "Storage & Tractor Dispatch",
            subtitle = trailer.bodyType.pairingHint,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectableOptionCard(
                    title = "Stage in Company Storage",
                    subtitle = "Available for any tractor in Heavy Garage to pull",
                    badge = if (ownerTruck == null) "In Storage" else "Return",
                    selected = ownerTruck == null,
                    accent = TextSecondary,
                    tag = "trailer_assign_storage",
                    onClick = { onSetTrailerTruck(trailer.id, null) },
                )

                trucks.forEach { truck ->
                    val isOwner = ownerTruck?.id == truck.id
                    val existingTrailer = truck.attachedTrailerId
                    val badge = when {
                        isOwner -> "Coupled"
                        existingTrailer != null -> "Swap Current"
                        else -> "Send to ${truck.unitCode}"
                    }
                    SelectableOptionCard(
                        title = "${truck.unitCode} · ${truck.name}",
                        subtitle = "${truck.powerSpec} · ${truck.dispatchPolicy.label}",
                        badge = badge,
                        selected = isOwner,
                        accent = truck.accentColor,
                        tag = "trailer_assign_${truck.id}",
                        onClick = {
                            onSetTrailerTruck(trailer.id, if (isOwner) null else truck.id)
                        },
                    )
                }
            }
        }

        SettingsGroupCard(
            title = "Cargo Prep & Load Config",
            subtitle = "Configure deck/tank fittings while in storage to qualify for specialized contracts.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                compatibleModes.forEach { mode ->
                    SelectableOptionCard(
                        title = mode.title,
                        subtitle = mode.detail,
                        badge = mode.rateBonusLabel,
                        selected = trailer.cargoMode == mode,
                        accent = trailer.accentColor,
                        tag = "cargo_mode_${mode.storageKey}",
                        onClick = { onSetCargoMode(trailer.id, mode) },
                    )
                }
            }
        }

        SettingsGroupCard(
            title = "Axle & Storage Pool Rules",
            subtitle = "Manage rolling resistance and automated garage pull permissions.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrailerTireRule.entries.forEach { rule ->
                    SelectableOptionCard(
                        title = rule.label,
                        subtitle = rule.detail,
                        badge = null,
                        selected = trailer.tireRule == rule,
                        accent = ElectricCyan,
                        tag = "tire_rule_${rule.storageKey}",
                        onClick = { onSetTireRule(trailer.id, rule) },
                    )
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
                        text = "Allow Auto-Pull from Storage",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Any idle tractor in Garage can pull this unit automatically",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = trailer.yardAutoPool,
                    onCheckedChange = { onToggleAutoPool(trailer.id) },
                    modifier = Modifier.testTag("trailer_auto_pool_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NightBase,
                        checkedTrackColor = ElectricCyan,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun TrailerMaintenanceTab(
    trailer: GarageTrailer,
    onServiceAndInspect: (String) -> Unit,
) {
    val serviceCost = trailer.serviceCostDollars

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupCard(
            title = "Trailer Integrity & DOT Compliance",
            subtitle = "Maintain brakes, tandem tires, seals, and federal DOT inspection status.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HealthGaugeRow(label = "Body / Tank Seal & Valves", percent = trailer.bodyHealth)
                HealthGaugeRow(label = "Tandem Axles & Air Brakes", percent = trailer.axleBrakeHealth)
                HealthGaugeRow(label = "Trailer Tires", percent = trailer.tireHealth)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onServiceAndInspect(trailer.id) },
                enabled = serviceCost > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trailer_service_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HighwayGold,
                    contentColor = NightBase,
                    disabledContainerColor = PillSurface,
                    disabledContentColor = TextSecondary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (serviceCost <= 0) {
                        "Serviced & DOT Certified"
                    } else {
                        "Service & Renew DOT 90d · $$serviceCost"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        SettingsGroupCard(title = "Trailer Specifications & Overhead") {
            LedgerSpecRow("Fleet Unit ID", trailer.unitCode)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Body Class", trailer.bodyType.displayCategory)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Category", trailer.category)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Aero & Load Drag", "-${String.format(Locale.US, "%.2f", trailer.bodyType.mpgDragPenalty)} MPG")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Rated Capacity", trailer.capacityLabel)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Unladen Tare Weight", "${NumberFormat.getIntegerInstance(Locale.US).format(trailer.tareWeightLbs)} lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Max Cargo Payload", "${NumberFormat.getIntegerInstance(Locale.US).format(trailer.maxPayloadLbs)} lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("DOT Inspection", "${trailer.dotDaysRemaining} days remaining")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Daily Storage Overhead", "$${trailer.dailyOverheadDollars}/day")
        }
    }
}

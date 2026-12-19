package com.example.ui.office

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
import com.example.ui.garage.GarageTruck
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

private val EmeraldGreen = Color(0xFF34D399)
private val AlertCoral = Color(0xFFF87171)

@Composable
fun CompanyOfficeScreen(
    uiState: CompanyOfficeUiState,
    onSelectTab: (CompanyOfficeTab) -> Unit,
    onDraftNameChanged: (String) -> Unit,
    onSaveCompanyRename: () -> Unit,
    onSelectGovernorCap: (Int) -> Unit = {},
    onSelectServiceThreshold: (Int) -> Unit = {},
    onToggleFuelSurcharge: () -> Unit = {},
    onSelectDotMode: (String) -> Unit = {},
    onOpenCityHall: () -> Unit = {},
    onOpenBank: () -> Unit = {},
    onOpenGovernment: () -> Unit = {},
    onOpenDispatchTerminal: () -> Unit = {},
    onAssignDriverToTruck: (String, String?) -> Unit = { _, _ -> },
    onDismissNotice: () -> Unit = {},
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("company_office_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF151C28), NightBase, Color(0xFF07090D)),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(HighwayGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Business,
                            contentDescription = null,
                            tint = HighwayGold,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${uiState.company.name} · HQ OFFICE",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                            color = HighwayGold,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Executive Management",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    CapitalBadgePill(amountDollars = uiState.company.capitalDollars)

                    Spacer(modifier = Modifier.width(4.dp))

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onExit)
                            .testTag("company_office_exit_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = CircleShape,
                            color = PillSurface,
                            border = BorderStroke(1.dp, PillBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Exit Company Office",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedVisibility(visible = uiState.statusNotice != null) {
                    uiState.statusNotice?.let { msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clickable(onClick = onDismissNotice)
                                .testTag("company_office_notice"),
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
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
                    CompanyOfficeTab.entries.forEach { tab ->
                        FilterPillChip(
                            label = tab.title,
                            selected = uiState.selectedTab == tab,
                            tag = "office_tab_${tab.name.lowercase(Locale.US)}",
                            onClick = { onSelectTab(tab) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.weight(1f)) {
                    when (uiState.selectedTab) {
                        CompanyOfficeTab.OVERVIEW -> OfficeOverviewTab(
                            uiState = uiState,
                            onOpenDispatchTerminal = onOpenDispatchTerminal,
                            onOpenGovernment = onOpenGovernment,
                        )
                        CompanyOfficeTab.DRIVERS -> OfficeDriversTab(
                            uiState = uiState,
                            onOpenCityHall = onOpenCityHall,
                            onAssignDriverToTruck = onAssignDriverToTruck,
                        )
                        CompanyOfficeTab.FINANCE -> OfficeFinanceTab(
                            uiState = uiState,
                            onOpenBank = onOpenBank,
                            onOpenGovernment = onOpenGovernment,
                        )
                        CompanyOfficeTab.POLICIES -> OfficePoliciesTab(
                            uiState = uiState,
                            onDraftNameChanged = onDraftNameChanged,
                            onSaveCompanyRename = onSaveCompanyRename,
                            onSelectGovernorCap = onSelectGovernorCap,
                            onSelectServiceThreshold = onSelectServiceThreshold,
                            onToggleFuelSurcharge = onToggleFuelSurcharge,
                            onSelectDotMode = onSelectDotMode,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficeOverviewTab(
    uiState: CompanyOfficeUiState,
    onOpenDispatchTerminal: () -> Unit,
    onOpenGovernment: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("office_overview_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiCard("NET WORTH", formatMoney(uiState.netWorthDollars), EmeraldGreen, Modifier.weight(1f))
                KpiCard("SAFETY SCORE", "${uiState.safetyScore} / 100", if (uiState.safetyScore >= 80) ElectricCyan else HighwayGold, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiCard("FLEET BOOK VALUE", formatMoney(uiState.fleetBookValueDollars), HighwayGold, Modifier.weight(1f))
                KpiCard("ACTIVE DISPATCH", "${uiState.activeRouteCount} / ${uiState.truckCount} Rigs", ElectricCyan, Modifier.weight(1f))
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CARRIER OPERATING PROFILE", style = MaterialTheme.typography.labelSmall, color = HighwayGold, fontWeight = FontWeight.Bold)
                    KeyValueLine("Authority Tier", "${uiState.authorityTier.code} · ${uiState.authorityTier.title}", ElectricCyan)
                    KeyValueLine("Active Permits", "${uiState.unlockedPermitCount} Federal Endorsements", TextPrimary)
                    KeyValueLine("Fleet Size", "${uiState.truckCount} Tractors · ${uiState.trailerCount} Trailers", TextPrimary)
                    KeyValueLine("Avg. Mechanical Condition", "${uiState.avgFleetConditionPct}%", if (uiState.avgFleetConditionPct >= 75) EmeraldGreen else HighwayGold)
                    KeyValueLine("Units Below ${uiState.company.serviceAlertThresholdPct}% Threshold", "${uiState.unitsNeedingServiceCount} Units", if (uiState.unitsNeedingServiceCount == 0) EmeraldGreen else AlertCoral)
                    KeyValueLine("DOT Audit Clearance", if (uiState.auditVerified) "Verified Good Standing" else "Pending Routine Audit", if (uiState.auditVerified) EmeraldGreen else TextSecondary)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenDispatchTerminal,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("office_jump_dispatch"),
                ) {
                    Icon(Icons.Rounded.LocalShipping, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dispatch Terminal", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenGovernment,
                    border = BorderStroke(1.dp, PillBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("office_jump_gov"),
                ) {
                    Icon(Icons.Rounded.Gavel, null, tint = HighwayGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Authority & DOT", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun OfficeDriversTab(
    uiState: CompanyOfficeUiState,
    onOpenCityHall: () -> Unit,
    onAssignDriverToTruck: (String, String?) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("office_drivers_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF101826),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TOTAL CDL PAYROLL BENCHMARK", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                        Text("${uiState.driverEntries.size} Active Drivers · ${uiState.unassignedTrucks.size} unassigned rig(s)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    Button(
                        onClick = onOpenCityHall,
                        colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("office_hire_city_hall_button"),
                    ) {
                        Text("Hire CDL", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(uiState.driverEntries, key = { it.driver.id }) { entry ->
            DriverRosterCard(
                entry = entry,
                unassignedTrucks = uiState.unassignedTrucks,
                onAssignToTruck = { truckId -> onAssignDriverToTruck(entry.driver.id, truckId) },
            )
        }
    }
}

@Composable
private fun DriverRosterCard(
    entry: DriverRosterEntry,
    unassignedTrucks: List<GarageTruck>,
    onAssignToTruck: (String?) -> Unit,
) {
    var expanded by rememberSaveable(entry.driver.id) { mutableStateOf(false) }
    var truckDropdownOpen by rememberSaveable(entry.driver.id) { mutableStateOf(false) }

    val statusText = when {
        entry.activeRouteBol != null -> "EN ROUTE · ${entry.activeRouteBol}"
        entry.assignedTruckUnit != null -> "ON ${entry.assignedTruckUnit}"
        else -> "OFF-DUTY POOL"
    }
    val statusColor = when {
        entry.activeRouteBol != null -> HighwayGold
        entry.assignedTruckUnit != null -> EmeraldGreen
        else -> TextSecondary
    }
    val isEnRoute = entry.activeRouteBol != null

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("driver_card_${entry.driver.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, if (expanded) ElectricCyan.copy(alpha = 0.5f) else PillBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.driver.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${entry.driver.specialty} · Safety ${entry.driver.safetyScore}% · $${entry.driver.dailyWageDollars}/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp),
                )
            }

            LinearProgressIndicator(
                progress = { (entry.driver.safetyScore / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = if (entry.driver.safetyScore >= 90) EmeraldGreen else HighwayGold,
                trackColor = Color(0xFF1E293B),
            )

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = PillBorder)
                    if (entry.assignedTruckUnit != null) {
                        Text(
                            text = buildString {
                                append("Assigned Rig: ${entry.assignedTruckUnit} (${entry.assignedTruckName ?: "Tractor"})")
                                if (entry.attachedTrailerLabel != null) {
                                    append(" · Trailer: ${entry.attachedTrailerLabel}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    } else {
                        Text(
                            text = "Currently in Off-Duty Pool — assign to an available tractor below.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }

                    if (isEnRoute) {
                        Text(
                            text = "En route to ${entry.activeRouteDest ?: "destination"} — cannot reassign while hauling.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighwayGold,
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { truckDropdownOpen = !truckDropdownOpen },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("driver_assign_truck_toggle_${entry.driver.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = if (truckDropdownOpen) {
                                        "Hide Tractors"
                                    } else if (entry.assignedTruckId != null) {
                                        "Reassign Tractor (${unassignedTrucks.size})"
                                    } else {
                                        "Assign to Tractor (${unassignedTrucks.size})"
                                    },
                                    fontSize = 11.sp,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            if (entry.assignedTruckId != null) {
                                OutlinedButton(
                                    onClick = {
                                        onAssignToTruck(null)
                                        truckDropdownOpen = false
                                    },
                                    modifier = Modifier.testTag("driver_relieve_${entry.driver.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = "Relieve",
                                        fontSize = 11.sp,
                                        color = AlertCoral,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = truckDropdownOpen) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (unassignedTrucks.isEmpty()) {
                                    Text(
                                        text = "No unassigned tractors available. Relieve a driver from another tractor or buy a truck.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                } else {
                                    unassignedTrucks.forEach { truck ->
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    onAssignToTruck(truck.id)
                                                    truckDropdownOpen = false
                                                }
                                                .testTag("driver_${entry.driver.id}_assign_${truck.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF0F131A),
                                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${truck.unitCode} · ${truck.name}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = "${truck.horsepower} HP · Cond ${truck.overallCondition}% · Fuel ${truck.fuelPercent}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                    )
                                                }
                                                Text(
                                                    text = "Assign",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricCyan,
                                                    fontWeight = FontWeight.ExtraBold,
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
    }
}

@Composable
private fun OfficeFinanceTab(
    uiState: CompanyOfficeUiState,
    onOpenBank: () -> Unit,
    onOpenGovernment: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("office_finance_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiCard("WORKING CAPITAL", formatMoney(uiState.company.capitalDollars), EmeraldGreen, Modifier.weight(1f))
                KpiCard("BANK TREASURY", formatMoney(uiState.bankSavingsDollars), ElectricCyan, Modifier.weight(1f))
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CORPORATE P&L & TAX OBLIGATIONS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    KeyValueLine("Day ${uiState.company.day} Settled Revenue", formatMoney(uiState.dayRevenueDollars), EmeraldGreen)
                    KeyValueLine("Daily Fleet Fixed Overhead", "-${formatMoney(uiState.dailyFleetOverheadDollars)}", AlertCoral)
                    KeyValueLine("Daily Loan Installments", "-${formatMoney(uiState.dailyLoanInstallmentDollars)}", if (uiState.dailyLoanInstallmentDollars > 0) HighwayGold else TextSecondary)
                    KeyValueLine("Total Outstanding Debt", formatMoney(uiState.totalLoanDebtDollars), if (uiState.totalLoanDebtDollars > 0) AlertCoral else EmeraldGreen)
                    KeyValueLine("Accrued IFTA & Mileage Tax", formatMoney(uiState.accruedTaxesDollars), if (uiState.accruedTaxesDollars > 0) HighwayGold else EmeraldGreen)
                    HorizontalDivider(color = PillBorder)
                    KeyValueLine("Cumulative Gross Revenue", formatMoney(uiState.lifetimeRevenueDollars), EmeraldGreen)
                    KeyValueLine("Cumulative Trip Costs", "-${formatMoney(uiState.lifetimeExpensesDollars)}", AlertCoral)
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenBank,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("office_open_bank"),
                ) {
                    Icon(Icons.Rounded.AccountBalance, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Metro Bank", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenGovernment,
                    border = BorderStroke(1.dp, PillBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("office_settle_taxes"),
                ) {
                    Icon(Icons.Rounded.Apartment, null, tint = HighwayGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pay IFTA Tax", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun OfficePoliciesTab(
    uiState: CompanyOfficeUiState,
    onDraftNameChanged: (String) -> Unit,
    onSaveCompanyRename: () -> Unit,
    onSelectGovernorCap: (Int) -> Unit,
    onSelectServiceThreshold: (Int) -> Unit,
    onToggleFuelSurcharge: () -> Unit,
    onSelectDotMode: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("office_policies_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("COMPANY CHARTER & NAMEPLATE", style = MaterialTheme.typography.labelSmall, color = HighwayGold, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = uiState.draftCompanyName,
                        onValueChange = onDraftNameChanged,
                        singleLine = true,
                        label = { Text("Carrier Legal Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = PillBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = ElectricCyan,
                            unfocusedLabelColor = TextSecondary,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("office_company_name_input"),
                    )
                    Button(
                        onClick = onSaveCompanyRename,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("office_save_name_button"),
                    ) {
                        Text("Update Carrier Name", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("FLEET GOVERNOR SPEED CAP POLICY", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Text("Balances highway MPG efficiency against active route ETAs across company tractors.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(65, 68, 70, 75).forEach { mph ->
                            FilterPillChip(
                                label = "$mph mph",
                                selected = uiState.company.governorCapMph == mph,
                                tag = "policy_gov_$mph",
                                onClick = { onSelectGovernorCap(mph) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PREVENTATIVE MAINTENANCE THRESHOLD", style = MaterialTheme.typography.labelSmall, color = HighwayGold, fontWeight = FontWeight.Bold)
                    Text("Flags tractors and trailers below this condition % for priority Workshop bay service.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(65, 75, 85).forEach { pct ->
                            FilterPillChip(
                                label = "$pct% Cond",
                                selected = uiState.company.serviceAlertThresholdPct == pct,
                                tag = "policy_service_$pct",
                                onClick = { onSelectServiceThreshold(pct) },
                            )
                        }
                    }
                    HorizontalDivider(color = PillBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fuel Surcharge Pass-Through", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Adds +4% diesel recovery rider to new contracted freight quotes.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = uiState.company.fuelSurchargePassThrough,
                            onCheckedChange = { onToggleFuelSurcharge() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = EmeraldGreen),
                            modifier = Modifier.testTag("policy_fuel_surcharge_switch"),
                        )
                    }
                    HorizontalDivider(color = PillBorder)
                    Text("DOT COMPLIANCE STANCE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterPillChip(
                            label = "Strict Pre-Trip",
                            selected = uiState.company.dotComplianceMode == "STRICT",
                            tag = "policy_dot_strict",
                            onClick = { onSelectDotMode("STRICT") },
                        )
                        FilterPillChip(
                            label = "Standard DOT",
                            selected = uiState.company.dotComplianceMode == "STANDARD",
                            tag = "policy_dot_standard",
                            onClick = { onSelectDotMode("STANDARD") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, color: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextKicker)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun KeyValueLine(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

private fun formatMoney(amount: Int): String {
    val nf = NumberFormat.getNumberInstance(Locale.US)
    return if (amount < 0) "-$${nf.format(-amount)}" else "$${nf.format(amount)}"
}

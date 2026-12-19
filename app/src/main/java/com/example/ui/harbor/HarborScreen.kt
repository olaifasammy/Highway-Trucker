package com.example.ui.harbor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DispatchedJob
import com.example.data.OperatingAuthorityTier
import com.example.data.QueuedFreightJob
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HarborScreen(
    uiState: HarborUiState,
    onSelectTab: (HarborTab) -> Unit,
    onClaimContract: (PortContract) -> Unit,
    onRefreshArrivals: () -> Unit,
    onOpenDispatch: () -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    Surface(modifier = modifier.fillMaxSize().testTag("harbor_screen"), color = NightBase) {
        Column(modifier = Modifier.fillMaxSize()) {
            HarborHeader(capitalDollars = uiState.companyCapitalDollars, hasTwic = uiState.hasTwic, onExit = onExit)

            HarborTabRow(selectedTab = uiState.selectedTab, onSelectTab = onSelectTab)

            Box(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                if (!uiState.hasTwic) {
                    AccessDeniedOverlay()
                } else {
                    when (uiState.selectedTab) {
                        HarborTab.INTERMODAL -> IntermodalTab(
                            uiState = uiState,
                            onClaimContract = onClaimContract,
                            onRefreshArrivals = onRefreshArrivals,
                        )
                        HarborTab.STAGING -> StagingYardTab(
                            queuedJobs = uiState.stagingQueuedJobs,
                            activeDispatches = uiState.activeHarborDispatches,
                            onOpenDispatch = onOpenDispatch,
                        )
                        HarborTab.CUSTOMS -> CustomsAndBondedTab(
                            uiState = uiState,
                            onClaimContract = onClaimContract,
                        )
                    }
                }
            }
        }

        uiState.statusNotice?.let { notice ->
            NoticeOverlay(message = notice, onDismiss = onDismissNotice)
        }
    }
}

@Composable
private fun HarborHeader(capitalDollars: Int, hasTwic: Boolean, onExit: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF14243A), NightBase))).statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF252C3A))
                    .clickable { onExit() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Close Harbor Terminal", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("HARBOR FREIGHT & INTERMODAL", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Deep-Water Quay 4", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    if (hasTwic) {
                        Surface(color = Color(0xFF065F46), shape = RoundedCornerShape(4.dp)) {
                            Text("TWIC CLEARED", modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontSize = 9.sp, color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            CapitalBadgePill(amountDollars = capitalDollars)
        }
    }
}

@Composable
private fun HarborTabRow(selectedTab: HarborTab, onSelectTab: (HarborTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HarborTab.entries.forEach { tab ->
            FilterPillChip(label = tab.title, selected = selectedTab == tab, tag = "harbor_${tab.name}", onClick = { onSelectTab(tab) })
        }
    }
}

@Composable
private fun IntermodalTab(
    uiState: HarborUiState,
    onClaimContract: (PortContract) -> Unit,
    onRefreshArrivals: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("CURRENT VESSEL ARRIVALS", style = MaterialTheme.typography.labelSmall, color = TextKicker)
                OutlinedButton(
                    onClick = onRefreshArrivals,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("Refresh Manifest", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (uiState.contracts.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.DirectionsBoat, null, tint = TextKicker, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("All Quay 4 containers claimed.", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Refresh manifest for incoming cargo ships.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else {
            items(uiState.contracts, key = { it.id }) { contract ->
                ContractCard(contract = contract, onClaim = { onClaimContract(contract) })
            }
        }
    }
}

@Composable
private fun StagingYardTab(
    queuedJobs: List<QueuedFreightJob>,
    activeDispatches: List<DispatchedJob>,
    onOpenDispatch: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("HARBOR STAGING & DRAYAGE QUEUE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onOpenDispatch,
                    colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text("Open Dispatch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (queuedJobs.isEmpty() && activeDispatches.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Inventory2, null, tint = TextKicker, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Staging Yard Empty", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Claim container contracts on Intermodal Quays to stage them for tractor pickup.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        items(queuedJobs, key = { it.id }) { job ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip("STAGED", HighwayGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(job.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(formatCurrency(job.basePayoutDollars), style = MaterialTheme.typography.titleSmall, color = HighwayGold, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${job.cargoSummary} · ${job.distanceMiles} mi -> ${job.destination}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        items(activeDispatches, key = { it.id }) { d ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip("EN ROUTE", ElectricCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${d.bolNumber} · ${d.truckUnit}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${(d.progressFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { d.progressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = ElectricCyan,
                        trackColor = Color(0xFF1B2230),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${d.driverName} hauling to ${d.destination} (${d.etaMinutesRemaining}m left)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun CustomsAndBondedTab(
    uiState: HarborUiState,
    onClaimContract: (PortContract) -> Unit,
) {
    val hasCustomsAuthority = uiState.authorityTier == OperatingAuthorityTier.CROSS_BORDER
    val bondedContracts = uiState.contracts.filter { it.isBonded }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, if (hasCustomsAuthority) Color(0xFF34D399).copy(alpha = 0.5f) else HighwayGold.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (hasCustomsAuthority) Icons.Rounded.VerifiedUser else Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = if (hasCustomsAuthority) Color(0xFF34D399) else HighwayGold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("CUSTOMS BONDED CARRIER STATUS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (hasCustomsAuthority) "AUTH-IV Continental & Customs Active (+55% Payout)" else "Operating under ${uiState.authorityTier.code} (15% Broker Fee on Bonded Loads)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        if (bondedContracts.isEmpty()) {
            item {
                Text("No un-claimed bonded containers currently waiting at Quay 4.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            items(bondedContracts, key = { it.id }) { contract ->
                ContractCard(contract = contract, onClaim = { onClaimContract(contract) })
            }
        }
    }
}

@Composable
private fun ContractCard(contract: PortContract, onClaim: () -> Unit) {
    var expanded by rememberSaveable(contract.id) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, if (expanded) ElectricCyan.copy(alpha = 0.5f) else PillBorder),
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DirectionsBoat, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(contract.containerId, style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp), color = TextPrimary, fontWeight = FontWeight.ExtraBold)
                        if (contract.isBonded) {
                            StatusChip(text = "BONDED", color = Color(0xFFF04438))
                        }
                    }
                    Text(
                        text = "${contract.destination} · ${contract.distanceMiles} mi · ${contract.cargoType.recommendedTrailer.displayCategory}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(formatCurrency(contract.payoutDollars), style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp), color = HighwayGold, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("claim_harbor_${contract.id}"),
                ) {
                    Text("Stage", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(color = PillBorder)
                    Text(
                        text = "Vessel: ${contract.vesselName} · Cargo: ${contract.cargoType.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Weight: ${contract.weightLbs} lbs · Window: ${contract.timeLeftMinutes}m · Trailer: ${contract.cargoType.recommendedTrailer.displayCategory}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    contract.cargoType.requiredPermit?.let { perm ->
                        Text("Permit: ${perm.code} (${perm.title})", style = MaterialTheme.typography.labelSmall, color = HighwayGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessDeniedOverlay() {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.Lock, null, tint = Color(0xFFF04438), modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("SECURITY ACCESS DENIED", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Quay access requires TWIC credentials.", color = TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Text("File for Port Clearance (PT-412) at the Government Transport Dept.", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, color.copy(alpha = 0.4f))) {
        Text(text = text, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NoticeOverlay(message: String, onDismiss: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize().clickable { onDismiss() }, color = Color.Black.copy(alpha = 0.6f)) {
        Box(contentAlignment = Alignment.Center) {
            Surface(modifier = Modifier.width(290.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFF1B2230), border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Warning, null, tint = HighwayGold, modifier = Modifier.size(32.dp))
                    Text(message, color = TextPrimary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black)) {
                        Text("Acknowledged")
                    }
                }
            }
        }
    }
}

private fun formatCurrency(amount: Int): String = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amount)

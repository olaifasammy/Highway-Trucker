package com.example.ui.harbor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    Surface(modifier = modifier.fillMaxSize(), color = NightBase) {
        Column(modifier = Modifier.fillMaxSize()) {
            HarborHeader(capitalDollars = uiState.companyCapitalDollars, hasTwic = uiState.hasTwic, onExit = onExit)

            HarborTabRow(selectedTab = uiState.selectedTab, onSelectTab = onSelectTab)

            Box(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                if (!uiState.hasTwic) {
                    AccessDeniedOverlay()
                } else {
                    when (uiState.selectedTab) {
                        HarborTab.INTERMODAL -> IntermodalTab(uiState = uiState, onClaimContract = onClaimContract)
                        else -> PlaceholderTab(uiState.selectedTab.title)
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
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF252C3A)).clickable { onExit() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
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
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HarborTab.entries.forEach { tab ->
            FilterPillChip(label = tab.title, selected = selectedTab == tab, tag = "harbor_${tab.name}", onClick = { onSelectTab(tab) })
        }
    }
}

@Composable
private fun IntermodalTab(uiState: HarborUiState, onClaimContract: (PortContract) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Text("CURRENT ARRIVALS", style = MaterialTheme.typography.labelSmall, color = TextKicker)
        }
        items(uiState.contracts) { contract ->
            ContractCard(contract = contract, onClaim = { onClaimContract(contract) })
        }
    }
}

@Composable
private fun ContractCard(contract: PortContract, onClaim: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Color(0xFF12161E), border = BorderStroke(1.dp, PillBorder)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DirectionsBoat, null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(contract.vesselName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(modifier = Modifier.weight(1f))
                Text("${contract.timeLeftMinutes}m left", style = MaterialTheme.typography.labelSmall, color = HighwayGold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(contract.containerId, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.ExtraBold)
                    Text("${contract.cargoType.name} · ${contract.weightLbs} lbs", style = MaterialTheme.typography.bodySmall, color = TextKicker)
                }
                Text(formatCurrency(contract.payoutDollars), style = MaterialTheme.typography.titleLarge, color = HighwayGold, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Place, null, tint = TextKicker, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(contract.destination, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(modifier = Modifier.weight(1f))
                if (contract.isBonded) {
                    StatusChip(text = "BONDED", color = Color(0xFFF04438))
                }
                Button(onClick = onClaim, colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Text("Dray Out", fontWeight = FontWeight.Bold)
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
        Text("File for Port Clearance at the Government Transport Dept.", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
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
            Surface(modifier = Modifier.width(280.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFF1B2230), border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.5f))) {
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

@Composable
private fun PlaceholderTab(title: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, color = TextSecondary)
    }
}

private fun formatCurrency(amount: Int): String = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amount)

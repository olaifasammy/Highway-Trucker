package com.example.ui.dispatch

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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.theme.*

@Composable
fun DispatchScreen(
    uiState: DispatchUiState,
    onAssignLoad: (com.example.ui.garage.FleetDriver, com.example.ui.garage.GarageTruck, String, String) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
) {
    BackHandler(onBack = onExit)
    var showAssignDialog by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = NightBase) {
        Column(modifier = Modifier.fillMaxSize()) {
            DispatchHeader(uiState.companyCapitalDollars, onExit)
            
            MetricsSummary(uiState.dailyRevenueDollars, uiState.dailyOverheadDollars)

            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("ACTIVE ROLLING FLEET", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showAssignDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Dispatch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (uiState.activeRoutes.isEmpty()) {
                    item { EmptyState() }
                }

                items(uiState.activeRoutes) { route ->
                    ActiveRouteCard(route)
                }
            }
        }

        uiState.statusNotice?.let { notice ->
            NoticeOverlay(notice, onDismissNotice)
        }
    }
}

@Composable
private fun DispatchHeader(capital: Int, onExit: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFF1B2230), NightBase))).statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF252C3A)).clickable { onExit() }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("DISPATCH CONTROL", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Text("HQ Fleet Coordination", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            CapitalBadgePill(amountDollars = capital)
        }
    }
}

@Composable
private fun MetricsSummary(rev: Int, overhead: Int) {
    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricBox("Day Revenue", "$$rev", ElectricCyan, Modifier.weight(1f))
        MetricBox("Fleet Overhead", "-$$overhead", Color(0xFFF04438), Modifier.weight(1f))
    }
}

@Composable
private fun MetricBox(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color(0xFF12161E), border = BorderStroke(1.dp, PillBorder)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ActiveRouteCard(route: ActiveRoute) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = Color(0xFF12161E), border = BorderStroke(1.dp, PillBorder)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalShipping, null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(route.bolNumber, style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.weight(1f))
                StatusChip(route.status.name, if (route.status == RouteStatus.EN_ROUTE) ElectricCyan else HighwayGold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("${route.driverName} · Unit ${route.truckUnit}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text("Cargo: ${route.cargo}", style = MaterialTheme.typography.bodySmall, color = TextKicker)
            
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(progress = { 0.45f }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape), color = ElectricCyan, trackColor = Color(0xFF1B2230))
            
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ETA: ${route.etaMinutes} mins", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("Dest: ${route.destination}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.SensorsOff, null, tint = TextKicker, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("No active rolling units.", color = TextSecondary)
        Text("Assign a BOL to get wheels turning.", style = MaterialTheme.typography.bodySmall, color = TextKicker)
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
                    Icon(Icons.Rounded.AssignmentTurnedIn, null, tint = HighwayGold, modifier = Modifier.size(32.dp))
                    Text(message, color = TextPrimary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black)) {
                        Text("Acknowledged")
                    }
                }
            }
        }
    }
}

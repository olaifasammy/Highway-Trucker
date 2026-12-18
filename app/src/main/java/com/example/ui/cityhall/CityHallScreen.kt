package com.example.ui.cityhall

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CityHallScreen(
    uiState: CityHallUiState,
    onSelectTab: (CityHallTab) -> Unit,
    onHireDriver: (RecruitmentCandidate) -> Unit,
    onRefreshCandidates: () -> Unit,
    onClaimTender: (DynamicMunicipalTender) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    Surface(
        modifier = modifier.fillMaxSize().testTag("city_hall_screen"),
        color = NightBase,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CityHallHeader(
                capitalDollars = uiState.companyCapitalDollars,
                onExit = onExit,
            )

            CityHallTabRow(
                selectedTab = uiState.selectedTab,
                onSelectTab = onSelectTab,
            )

            Box(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                when (uiState.selectedTab) {
                    CityHallTab.RECRUITMENT -> RecruitmentTab(
                        uiState = uiState,
                        onHireDriver = onHireDriver,
                        onRefreshCandidates = onRefreshCandidates,
                    )
                    CityHallTab.LABOR_LAW -> RosterAndPayrollTab(uiState = uiState)
                    CityHallTab.CIVIC_TENDERS -> CivicTendersTab(
                        uiState = uiState,
                        onClaimTender = onClaimTender,
                    )
                }
            }
        }

        uiState.statusNotice?.let { notice ->
            NoticeOverlay(message = notice, onDismiss = onDismissNotice)
        }
    }
}

@Composable
private fun CityHallHeader(
    capitalDollars: Int,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2230), NightBase)))
            .statusBarsPadding()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF252C3A))
                    .clickable { onExit() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Close City Labor Center", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("CITY LABOR CENTER", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Text("Staff Recruitment & Civic Tenders", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            CapitalBadgePill(amountDollars = capitalDollars)
        }
    }
}

@Composable
private fun CityHallTabRow(selectedTab: CityHallTab, onSelectTab: (CityHallTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CityHallTab.entries.forEach { tab ->
            FilterPillChip(label = tab.title, selected = selectedTab == tab, tag = "tab_${tab.name}", onClick = { onSelectTab(tab) })
        }
    }
}

@Composable
private fun RecruitmentTab(
    uiState: CityHallUiState,
    onHireDriver: (RecruitmentCandidate) -> Unit,
    onRefreshCandidates: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("AVAILABLE CDL DRIVERS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Surface(
                    modifier = Modifier
                        .clickable { onRefreshCandidates() }
                        .testTag("refresh_candidates_button"),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF252C3A),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Text("Refresh ($250)", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = HighwayGold)
                }
            }
        }

        items(uiState.candidates, key = { it.id }) { candidate ->
            CandidateCard(candidate = candidate, onHire = { onHireDriver(candidate) })
        }
    }
}

@Composable
private fun RosterAndPayrollTab(uiState: CityHallUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("ACTIVE CARRIER ROSTER", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                        Text("${uiState.activeHires.size} Certified CDL Drivers · CSA ${uiState.safetyScore}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Daily Wage Rate", style = MaterialTheme.typography.labelSmall, color = TextKicker)
                        Text(formatCurrency(uiState.totalDailyPayrollDollars), style = MaterialTheme.typography.titleMedium, color = HighwayGold, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        items(uiState.activeHires, key = { it.id }) { driver ->
            val onRoad = driver.id in uiState.busyDriverIds
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, if (onRoad) ElectricCyan.copy(alpha = 0.45f) else PillBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF1B2230)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (onRoad) Icons.Rounded.LocalShipping else Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = if (onRoad) ElectricCyan else HighwayGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(driver.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("${driver.specialty} · Safety ${driver.safetyScore}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        StatusChip(
                            text = if (onRoad) "ON ROUTE" else "IDLE",
                            color = if (onRoad) ElectricCyan else Color(0xFF34D399),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${formatCurrency(driver.dailyWageDollars)}/shift", style = MaterialTheme.typography.labelSmall, color = TextKicker)
                    }
                }
            }
        }
    }
}

@Composable
private fun CivicTendersTab(
    uiState: CityHallUiState,
    onClaimTender: (DynamicMunicipalTender) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("OPEN CITY CONTRACTS (QUEUED TO DISPATCH)", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
        }

        items(uiState.dynamicTenders, key = { it.id }) { tender ->
            val claimed = tender.id in uiState.claimedTenders
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, if (claimed) Color(0xFF34D399).copy(alpha = 0.5f) else PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Gavel, null, tint = HighwayGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tender.department, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.weight(1f))
                        Text(formatCurrency(tender.rewardDollars), style = MaterialTheme.typography.titleMedium, color = HighwayGold, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(tender.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text(tender.cargoSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("${tender.distanceMiles} mi · ${tender.weightLbs} lbs · CSA ${tender.minSafetyScore}%+", style = MaterialTheme.typography.labelSmall, color = TextKicker)
                        if (claimed) {
                            Text("QUEUED", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        } else {
                            Button(
                                onClick = { onClaimTender(tender) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("accept_civic_${tender.id}"),
                            ) {
                                Text("Accept Tender", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateCard(candidate: RecruitmentCandidate, onHire: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF1B2230)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Badge, null, tint = HighwayGold, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(candidate.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("${candidate.age} yrs · ${candidate.experienceYears}yr Experience · ${candidate.homeRegion}", style = MaterialTheme.typography.bodySmall, color = TextKicker)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Safety", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${candidate.safetyScore}%", style = MaterialTheme.typography.titleMedium, color = if (candidate.safetyScore > 90) ElectricCyan else HighwayGold, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                candidate.endorsements.forEach { end ->
                    StatusChip(text = end.code, color = ElectricCyan)
                }
                StatusChip(text = candidate.personalityTrait, color = HighwayGold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text("Expected Salary", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${formatCurrency(candidate.weeklySalaryExpectation)}/wk", style = MaterialTheme.typography.bodyLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onHire,
                    colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("hire_driver_${candidate.id}"),
                ) {
                    Text("Hire ($${candidate.signingBonus})", fontWeight = FontWeight.Bold)
                }
            }
        }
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

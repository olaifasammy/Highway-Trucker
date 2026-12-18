package com.example.ui.dispatch

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompletedJobRecord
import com.example.data.QueuedFreightJob
import com.example.ui.freight.RegionalFreight
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

private val EmeraldGreen = Color(0xFF34D399)
private val AlertRed = Color(0xFFF04438)

@Composable
fun DispatchScreen(
    uiState: DispatchUiState,
    onSelectTab: (DispatchTab) -> Unit,
    onOpenAssignSheet: (QueuedFreightJob) -> Unit,
    onOpenSpotPicker: (QueuedFreightJob) -> Unit,
    onCloseAssignSheet: () -> Unit,
    onSelectTruck: (String) -> Unit,
    onSelectDriver: (String) -> Unit,
    onConfirmDispatch: () -> Unit,
    onAdvanceMinutes: (Int) -> Unit,
    onCompleteRouteNow: (String) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    onQuickHitchTrailer: (truckId: String, trailerId: String?) -> Unit = { _, _ -> },
    onBookLtlJob: (RegionalFreight, Boolean) -> Unit = { _, _ -> },
    onRefreshLtlManifest: () -> Unit = {},
) {
    BackHandler(onBack = {
        if (uiState.assigningJob != null) {
            onCloseAssignSheet()
        } else {
            onExit()
        }
    })

    Surface(modifier = Modifier.fillMaxSize().testTag("dispatch_screen"), color = NightBase) {
        Column(modifier = Modifier.fillMaxSize()) {
            DispatchHeader(uiState.companyCapitalDollars, uiState.companyDay, onExit)

            MetricsSummary(
                rev = uiState.dailyRevenueDollars,
                overhead = uiState.dailyOverheadDollars,
                queuedCount = uiState.queuedJobs.size,
                activeCount = uiState.activeRoutes.size,
            )

            DispatchTabRow(
                selectedTab = uiState.selectedTab,
                queuedCount = uiState.queuedJobs.size,
                activeCount = uiState.activeRoutes.size,
                ltlCount = uiState.regionalLtlJobs.size,
                completedCount = uiState.completedJobs.size,
                onSelectTab = onSelectTab,
            )

            Box(modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
                when (uiState.selectedTab) {
                    DispatchTab.QUEUED -> QueuedJobsTab(
                        uiState = uiState,
                        onOpenAssignSheet = onOpenAssignSheet,
                        onOpenSpotPicker = onOpenSpotPicker,
                    )

                    DispatchTab.ACTIVE -> ActiveFleetTab(
                        uiState = uiState,
                        onAdvanceMinutes = onAdvanceMinutes,
                        onCompleteRouteNow = onCompleteRouteNow,
                        onOpenSpotPicker = { onOpenSpotPicker(uiState.spotBoardJobs.first()) },
                    )

                    DispatchTab.TERMINAL_LTL -> TerminalLtlTab(
                        jobs = uiState.regionalLtlJobs,
                        onBookToQueue = { onBookLtlJob(it, false) },
                        onBookAndAssign = { onBookLtlJob(it, true) },
                        onRefresh = onRefreshLtlManifest,
                    )

                    DispatchTab.COMPLETED -> CompletedLedgerTab(completedJobs = uiState.completedJobs)
                }
            }
        }

        uiState.assigningJob?.let { job ->
            DispatchAssignmentOverlay(
                job = job,
                uiState = uiState,
                onSelectTruck = onSelectTruck,
                onQuickHitchTrailer = onQuickHitchTrailer,
                onSelectDriver = onSelectDriver,
                onConfirm = onConfirmDispatch,
                onClose = onCloseAssignSheet,
            )
        }

        uiState.statusNotice?.let { notice ->
            NoticeOverlay(notice, onDismissNotice)
        }
    }
}

@Composable
private fun DispatchHeader(capital: Int, day: Int, onExit: () -> Unit) {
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
                Icon(Icons.Rounded.Close, "Close Dispatch Control", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("DISPATCH TERMINAL · DAY $day", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Text("Active Telemetry, Queue & LTL", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            CapitalBadgePill(amountDollars = capital)
        }
    }
}

@Composable
private fun MetricsSummary(rev: Int, overhead: Int, queuedCount: Int, activeCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MetricBox("Settled Revenue", formatCurrency(rev), EmeraldGreen, Modifier.weight(1f))
        MetricBox("Day Costs", "-${formatCurrency(overhead)}", AlertRed, Modifier.weight(1f))
        MetricBox("Queue / Active", "$queuedCount / $activeCount", ElectricCyan, Modifier.weight(0.95f))
    }
}

@Composable
private fun MetricBox(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color(0xFF12161E), border = BorderStroke(1.dp, PillBorder)) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun DispatchTabRow(
    selectedTab: DispatchTab,
    queuedCount: Int,
    activeCount: Int,
    ltlCount: Int,
    completedCount: Int,
    onSelectTab: (DispatchTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DispatchTab.entries.forEach { tab ->
            val countLabel = when (tab) {
                DispatchTab.QUEUED -> "${tab.title} ($queuedCount)"
                DispatchTab.ACTIVE -> "${tab.title} ($activeCount)"
                DispatchTab.TERMINAL_LTL -> "${tab.title} ($ltlCount)"
                DispatchTab.COMPLETED -> "${tab.title} ($completedCount)"
            }
            FilterPillChip(
                label = countLabel,
                selected = selectedTab == tab,
                tag = "dispatch_tab_${tab.name.lowercase(Locale.US)}",
                onClick = { onSelectTab(tab) },
            )
        }
    }
}

@Composable
private fun QueuedJobsTab(
    uiState: DispatchUiState,
    onOpenAssignSheet: (QueuedFreightJob) -> Unit,
    onOpenSpotPicker: (QueuedFreightJob) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dispatch_how_to_guide"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF101826),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "HOW TO DISPATCH A VEHICLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "1. Accept contracts at Harbor, Gov. Dept, City Hall, or Freight Dock (or use Spot Board below).",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "2. Tap Assign Rig -> choose Tractor, Hitch/Swap any Trailer from Storage, pick CDL Driver & Launch.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ACCEPTED CONTRACTS & TENDERS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { onOpenSpotPicker(uiState.spotBoardJobs.first()) },
                    colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("new_spot_dispatch_button"),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Spot Load", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (uiState.queuedJobs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Assignment, null, tint = TextKicker, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Queued Port, Gov, or Dock Contracts", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Claim jobs at Harbor Quay, Gov. Transport Dept, City Hall, or Freight Dock — or launch a Spot Board contract below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(uiState.queuedJobs, key = { it.id }) { job ->
                QueuedJobCard(job = job, onAssign = { onOpenAssignSheet(job) })
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("DIRECT SPOT BOARD (READY TO HAUL)", style = MaterialTheme.typography.labelSmall, color = TextKicker, fontWeight = FontWeight.Bold)
        }

        items(uiState.spotBoardJobs, key = { it.id }) { spot ->
            QueuedJobCard(job = spot, onAssign = { onOpenSpotPicker(spot) })
        }
    }
}

@Composable
private fun QueuedJobCard(job: QueuedFreightJob, onAssign: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusChip(job.source.label, ElectricCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(job.shipperOrDepartment, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.weight(1f))
                Text(formatCurrency(job.basePayoutDollars), style = MaterialTheme.typography.titleMedium, color = HighwayGold, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(job.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(job.cargoSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${job.origin} -> ${job.destination}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    Text(
                        text = "${job.distanceMiles} mi · ${job.weightLbs} lbs" +
                            (job.recommendedTrailerType?.let { " · ${it.displayCategory}" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextKicker,
                    )
                }
                Button(
                    onClick = onAssign,
                    colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("assign_job_${job.id}"),
                ) {
                    Text("Assign Rig", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ActiveFleetTab(
    uiState: DispatchUiState,
    onAdvanceMinutes: (Int) -> Unit,
    onCompleteRouteNow: (String) -> Unit,
    onOpenSpotPicker: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("LIVE ROUTE TELEMETRY", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                if (uiState.activeRoutes.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onAdvanceMinutes(30) },
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("advance_30m_button"),
                        ) {
                            Text("+30m", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onAdvanceMinutes(120) },
                            border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("advance_2h_button"),
                        ) {
                            Text("+2h Shift", color = HighwayGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (uiState.activeRoutes.isEmpty()) {
            item { EmptyState(onOpenSpotPicker) }
        } else {
            items(uiState.activeRoutes, key = { it.id }) { route ->
                LiveTelemetryRouteCard(
                    route = route,
                    truck = uiState.truckById(route.truckId),
                    onCompleteNow = { onCompleteRouteNow(route.id) },
                )
            }
        }
    }
}

@Composable
private fun TerminalLtlTab(
    jobs: List<RegionalFreight>,
    onBookToQueue: (RegionalFreight) -> Unit,
    onBookAndAssign: (RegionalFreight) -> Unit,
    onRefresh: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "REGIONAL CROSS-DOCK LTL",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Claim dockside pallet runs straight into your terminal queue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("dispatch_refresh_ltl_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh LTL loads", tint = ElectricCyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (jobs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("All cross-dock freight claimed", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Tap Refresh above for the next regional consolidation wave.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(jobs, key = { it.id }) { ltl ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(ltl.recommendedTrailer.displayCategory, ElectricCyan)
                            ltl.requiredPermit?.let { perm ->
                                Spacer(modifier = Modifier.width(6.dp))
                                StatusChip(perm.code, HighwayGold)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = formatCurrency(ltl.payoutDollars),
                                style = MaterialTheme.typography.titleMedium,
                                color = HighwayGold,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Text(ltl.cargoDesc, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${ltl.originCity} -> ${ltl.destCity} · ${ltl.distanceMiles} mi · ${ltl.pallets} pallets (${ltl.weightLbs} lbs)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onBookToQueue(ltl) },
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("book_ltl_${ltl.id}"),
                            ) {
                                Text("Add to Queue", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onBookAndAssign(ltl) },
                                colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("assign_ltl_${ltl.id}"),
                            ) {
                                Text("Book & Dispatch", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedLedgerTab(completedJobs: List<CompletedJobRecord>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
    ) {
        item {
            Text("SETTLED BILLS OF LADING", style = MaterialTheme.typography.labelSmall, color = EmeraldGreen, fontWeight = FontWeight.Bold)
        }
        if (completedJobs.isEmpty()) {
            item {
                Text("No settled deliveries yet. Complete an active dispatch to log revenue, fuel burn, and taxes.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            items(completedJobs, key = { it.id }) { rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(rec.bolNumber, EmeraldGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Day ${rec.completedDay} · ${rec.source.label}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.weight(1f))
                            Text("+${formatCurrency(rec.netProfitDollars)} net", style = MaterialTheme.typography.titleSmall, color = EmeraldGreen, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rec.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("${rec.driverName} · ${rec.truckUnit} · ${rec.distanceMiles} mi · ${String.format(Locale.US, "%.1f", rec.fuelBurnedGal)} gal", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("Gross ${formatCurrency(rec.grossPayoutDollars)} · Wages -${formatCurrency(rec.driverWageDollars)} · Fuel Est -${formatCurrency(rec.fuelCostDollars)} · IFTA/Road Tax +${formatCurrency(rec.iftaTaxDollars + rec.mileageTaxDollars)}", style = MaterialTheme.typography.labelSmall, color = TextKicker)
                    }
                }
            }
        }
    }
}

@Composable
private fun DispatchAssignmentOverlay(
    job: QueuedFreightJob,
    uiState: DispatchUiState,
    onSelectTruck: (String) -> Unit,
    onQuickHitchTrailer: (truckId: String, trailerId: String?) -> Unit,
    onSelectDriver: (String) -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onClose() },
        color = Color.Black.copy(alpha = 0.72f),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF141923),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DISPATCH ASSIGNMENT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            Text(job.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text("${job.origin} -> ${job.destination} (${job.distanceMiles} mi · ${job.weightLbs} lbs)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, "Close Assignment", tint = TextSecondary)
                        }
                    }

                    Text("1. SELECT TRACTOR", style = MaterialTheme.typography.labelSmall, color = HighwayGold, fontWeight = FontWeight.Bold)
                    uiState.trucks.forEach { truck ->
                        val isBusy = uiState.activeRoutes.any { it.truckId == truck.id }
                        val trailer = uiState.trailerForTruck(truck)
                        val selected = uiState.selectedTruckId == truck.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBusy) { onSelectTruck(truck.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF1E293B) else Color(0xFF0F131A),
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else PillBorder),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${truck.unitCode} · ${truck.name}", style = MaterialTheme.typography.titleSmall, color = if (isBusy) TextKicker else TextPrimary, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = (trailer?.let { "Hitched: ${it.unitCode} (${it.bodyType.displayCategory}, max ${it.maxPayloadLbs} lbs)" } ?: "Bobtail (No Trailer Hitched)") +
                                            " · Fuel ${truck.fuelPercent}% · Cond ${truck.overallCondition}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                                if (isBusy) StatusChip("EN ROUTE", HighwayGold)
                            }
                        }
                    }

                    val activeTruck = uiState.trucks.firstOrNull { it.id == uiState.selectedTruckId }
                    val activeTruckBusy = activeTruck != null && uiState.activeRoutes.any { it.truckId == activeTruck.id }
                    if (activeTruck != null && !activeTruckBusy) {
                        Text(
                            text = "2. HITCH / SWAP TRAILER FROM STORAGE (${activeTruck.unitCode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighwayGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterPillChip(
                                label = "Bobtail (None)",
                                selected = activeTruck.attachedTrailerId == null,
                                tag = "hitch_none_${activeTruck.id}",
                                onClick = { onQuickHitchTrailer(activeTruck.id, null) },
                            )
                            uiState.trailers.forEach { trl ->
                                val isEnRoute = uiState.activeRoutes.any { it.trailerId == trl.id }
                                val isAttachedHere = activeTruck.attachedTrailerId == trl.id
                                val isRecommended = job.recommendedTrailerType == trl.bodyType
                                val badge = buildString {
                                    append("${trl.unitCode} · ${trl.bodyType.displayCategory}")
                                    if (isRecommended) append(" ★")
                                    if (isEnRoute) append(" [EN ROUTE]")
                                }
                                FilterPillChip(
                                    label = badge,
                                    selected = isAttachedHere,
                                    tag = "hitch_${trl.id}",
                                    onClick = {
                                        if (!isEnRoute) {
                                            onQuickHitchTrailer(activeTruck.id, trl.id)
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Text("3. SELECT CDL DRIVER", style = MaterialTheme.typography.labelSmall, color = HighwayGold, fontWeight = FontWeight.Bold)
                    uiState.drivers.forEach { driver ->
                        val isBusy = uiState.activeRoutes.any { it.driverId == driver.id }
                        val selected = uiState.selectedDriverId == driver.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBusy) { onSelectDriver(driver.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF1E293B) else Color(0xFF0F131A),
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else PillBorder),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(driver.name, style = MaterialTheme.typography.titleSmall, color = if (isBusy) TextKicker else TextPrimary, fontWeight = FontWeight.Bold)
                                    Text("${driver.specialty} · $${driver.dailyWageDollars}/day", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (isBusy) StatusChip("DRIVING", HighwayGold)
                            }
                        }
                    }

                    uiState.feasibility?.let { f ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0E141D),
                            border = BorderStroke(1.dp, if (f.canDispatch) EmeraldGreen.copy(alpha = 0.5f) else AlertRed.copy(alpha = 0.6f)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("DISPATCH TELEMETRY FORECAST", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                                Text("Projected Payout: ${formatCurrency(f.projectedPayoutDollars)} · Driver Wage: -${formatCurrency(f.driverWageDollars)}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text("Est. Fuel Burn: ${String.format(Locale.US, "%.1f", f.estimatedFuelBurnGal)} gal @ ${String.format(Locale.US, "%.1f", f.estimatedMpg)} MPG · ETA ${f.etaMinutes}m", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("Est. Net Margin: ${formatCurrency(f.estimatedNetProfitDollars)}", style = MaterialTheme.typography.labelMedium, color = if (f.estimatedNetProfitDollars >= 0) EmeraldGreen else AlertRed, fontWeight = FontWeight.Bold)
                                f.warnings.forEach { w ->
                                    Text("Note: $w", style = MaterialTheme.typography.labelSmall, color = HighwayGold)
                                }
                                f.blockers.forEach { b ->
                                    Text("Blocked: $b", style = MaterialTheme.typography.labelSmall, color = AlertRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Button(
                            onClick = onConfirm,
                            enabled = f.canDispatch,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HighwayGold,
                                contentColor = Color.Black,
                                disabledContainerColor = Color(0xFF252C3A),
                                disabledContentColor = TextKicker,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("confirm_dispatch_button"),
                        ) {
                            Text(if (f.canDispatch) "Launch Dispatch" else "Resolve Blockers Above", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(onOpenSpotPicker: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.SensorsOff, null, tint = TextKicker, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("No active rolling units.", color = TextSecondary, fontWeight = FontWeight.Bold)
        Text("Assign a queued contract or launch a Spot Load to start earning.", style = MaterialTheme.typography.bodySmall, color = TextKicker)
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onOpenSpotPicker,
            colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
            shape = RoundedCornerShape(10.dp),
        ) {
            Text("Dispatch Spot Load", fontWeight = FontWeight.Bold)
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
            Surface(modifier = Modifier.width(295.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFF1B2230), border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.5f))) {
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

private fun formatCurrency(amount: Int): String = NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 }.format(amount)

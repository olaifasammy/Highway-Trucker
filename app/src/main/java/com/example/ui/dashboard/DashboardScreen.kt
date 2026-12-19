package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.dashboard.components.CityMapCanvas
import com.example.ui.dashboard.components.HqCompound2dCanvas
import com.example.ui.theme.AvatarBadgeSurface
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSelectViewMode: (DashboardViewMode) -> Unit,
    onSelectCityBuilding: (CityBuilding) -> Unit,
    onSelectHqBuilding: (HqBuilding) -> Unit,
    onOpenGarage: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenWorkshop: () -> Unit,
    onOpenTruckDealership: () -> Unit,
    onOpenTrailerMarket: () -> Unit,
    onOpenFuelTerminal: () -> Unit,
    onOpenFuelStorage: () -> Unit,
    onOpenCityHall: () -> Unit,
    onOpenHarbor: () -> Unit,
    onOpenGovernment: () -> Unit,
    onOpenDispatch: () -> Unit,
    onOpenFreightDock: () -> Unit,
    onOpenBank: () -> Unit,
    onOpenBidHouse: () -> Unit,
    onDismissSelection: () -> Unit,
    onNavigateBackToWelcome: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSpareParts: () -> Unit = {},
    onOpenCompanyOffice: () -> Unit = {},
    onAdvanceGameDay: () -> Unit = {},
    onDismissDaySettlement: () -> Unit = {},
) {
    BackHandler {
        when {
            uiState.selectedStructure != null -> onDismissSelection()
            uiState.viewMode == DashboardViewMode.HQ_COMPOUND -> onSelectViewMode(DashboardViewMode.CITY_MAP)
            else -> onNavigateBackToWelcome()
        }
    }

    val selectedCity = (uiState.selectedStructure as? SelectedStructure.City)?.building
    val selectedHq = (uiState.selectedStructure as? SelectedStructure.Hq)?.building

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        color = NightBase,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Full-bleed interactive City Map or 2D HQ Compound
            Crossfade(
                targetState = uiState.viewMode,
                animationSpec = tween(durationMillis = 320),
                label = "dashboard_view_mode",
            ) { mode ->
                when (mode) {
                    DashboardViewMode.CITY_MAP -> {
                        CityMapCanvas(
                            buildings = uiState.cityBuildings,
                            selectedBuilding = selectedCity,
                            cameraResetTick = uiState.cameraResetTick,
                            activeDispatchCount = uiState.activeDispatchCount,
                            onBuildingClick = { building ->
                                when (building.type) {
                                    CityBuildingType.DEALERSHIP -> onOpenTruckDealership()
                                    CityBuildingType.TRAILER_MARKET -> onOpenTrailerMarket()
                                    CityBuildingType.FUEL_DEPOT -> onOpenFuelTerminal()
                                    CityBuildingType.SPARE_PARTS -> onOpenSpareParts()
                                    CityBuildingType.CITY_HALL -> onOpenCityHall()
                                    CityBuildingType.FREIGHT_PORT -> onOpenHarbor()
                                    CityBuildingType.GOVERNMENT -> onOpenGovernment()
                                    CityBuildingType.BANK -> onOpenBank()
                                    CityBuildingType.BID_HOUSE -> onOpenBidHouse()
                                    else -> onSelectCityBuilding(building)
                                }
                            },
                        )
                    }

                    DashboardViewMode.HQ_COMPOUND -> {
                        HqCompound2dCanvas(
                            buildings = uiState.hqBuildings,
                            selectedBuilding = selectedHq,
                            cameraResetTick = uiState.cameraResetTick,
                            onBuildingClick = { building ->
                                when (building.type) {
                                    HqBuildingType.HEAVY_GARAGE, HqBuildingType.OUTSIDE_GARAGES -> onOpenGarage()
                                    HqBuildingType.PARTS_WAREHOUSE -> onOpenStorage()
                                    HqBuildingType.SERVICE_WORKSHOP -> onOpenWorkshop()
                                    HqBuildingType.FUEL_WASH_BAY -> onOpenFuelStorage()
                                    HqBuildingType.COMPANY_OFFICE -> onOpenCompanyOffice()
                                    HqBuildingType.DISPATCH_TERMINAL -> onOpenDispatch()
                                }
                            },
                        )
                    }
                }
            }

            // Floating Top Game HUD + small Exit Icon when HQ Compound is open
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TopHudIdentityRow(
                    companyName = uiState.company.name,
                    companyInitials = uiState.company.initials,
                    day = uiState.company.day,
                    rigCount = uiState.company.rigCount,
                    capitalDollars = uiState.company.capitalDollars,
                    onHomeClick = onNavigateBackToWelcome,
                )

                // Compact Top Command Strip (replaces bottom nav for unobstructed map/yard view)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                val target = if (uiState.viewMode == DashboardViewMode.CITY_MAP) {
                                    DashboardViewMode.HQ_COMPOUND
                                } else {
                                    DashboardViewMode.CITY_MAP
                                }
                                onSelectViewMode(target)
                            }
                            .testTag("hud_view_mode_toggle"),
                        shape = RoundedCornerShape(50),
                        color = Color(0xEB111621),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (uiState.viewMode == DashboardViewMode.CITY_MAP) Icons.Rounded.Domain else Icons.Rounded.Map,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (uiState.viewMode == DashboardViewMode.CITY_MAP) "HQ Yard" else "City Map",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenDispatch)
                            .testTag("hud_dispatch_button"),
                        shape = RoundedCornerShape(50),
                        color = HighwayGold,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = "Open Dispatch Control",
                                tint = Color.Black,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            val badge = when {
                                uiState.activeDispatchCount > 0 && uiState.queuedJobsCount > 0 ->
                                    "Dispatch (${uiState.activeDispatchCount}/${uiState.queuedJobsCount})"
                                uiState.activeDispatchCount > 0 -> "Dispatch (${uiState.activeDispatchCount} Live)"
                                uiState.queuedJobsCount > 0 -> "Dispatch (${uiState.queuedJobsCount})"
                                else -> "Dispatch"
                            }
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .testTag("hud_live_clock_pill"),
                        shape = RoundedCornerShape(50),
                        color = Color(0xEB111621),
                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34D399)),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "LIVE · D${uiState.company.day}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF34D399),
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    if (uiState.viewMode == DashboardViewMode.HQ_COMPOUND) {
                        SmallExitIconButton(
                            contentDescription = stringResource(id = R.string.cd_exit_to_city),
                            testTag = "hq_exit_button",
                            onClick = { onSelectViewMode(DashboardViewMode.CITY_MAP) },
                        )
                    }
                }
            }
        }
    }

    // Daily Shift P&L Settlement Modal
    uiState.lastDaySettlement?.let { summary ->
        DaySettlementOverlay(
            summary = summary,
            onDismiss = onDismissDaySettlement,
        )
    }

    // Building Inspector Sheet when any City or HQ building is tapped
    uiState.selectedStructure?.let { selection ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissSelection,
            sheetState = sheetState,
            containerColor = Color(0xFF131821),
            contentColor = TextPrimary,
            contentWindowInsets = { WindowInsets.safeDrawing },
        ) {
            StructureInspectorSheet(
                selection = selection,
                onDismiss = onDismissSelection,
            )
        }
    }
}

@Composable
private fun SmallExitIconButton(
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(30.dp),
            shape = CircleShape,
            color = Color(0xDE141922),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = contentDescription,
                    tint = TextPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun TopHudIdentityRow(
    companyName: String,
    companyInitials: String,
    day: Int,
    rigCount: Int,
    capitalDollars: Int,
    onHomeClick: () -> Unit,
) {
    val formattedCapital = remember(capitalDollars) {
        "$" + NumberFormat.getNumberInstance(Locale.US).format(capitalDollars)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Home button (top-left circular dark glass button)
        Surface(
            modifier = Modifier
                .size(48.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onHomeClick)
                .testTag("dashboard_home_button"),
            shape = CircleShape,
            color = Color(0xDE141922),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = stringResource(id = R.string.cd_back_welcome),
                    tint = TextPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        // Company Badge Pill
        Surface(
            modifier = Modifier.weight(1.15f),
            shape = RoundedCornerShape(50),
            color = Color(0xDE141922),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AvatarBadgeSurface)
                        .border(1.dp, HighwayGold.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = companyInitials,
                        style = MaterialTheme.typography.labelSmall,
                        color = HighwayGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = companyName,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(id = R.string.hud_day_rig_template, day, rigCount),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Working Capital Pill
        Surface(
            modifier = Modifier.weight(0.95f),
            shape = RoundedCornerShape(50),
            color = Color(0xDE141922),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formattedCapital,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = Color(0xFF17B26A),
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = stringResource(id = R.string.hud_working_capital_sub),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StructureInspectorSheet(
    selection: SelectedStructure,
    onDismiss: () -> Unit,
) {
    val badgeColor = when (selection) {
        is SelectedStructure.City -> selection.building.pinColor
        is SelectedStructure.Hq -> selection.building.accentColor
    }
    val kicker = when (selection) {
        is SelectedStructure.City -> "${stringResource(id = R.string.city_building_tag)} · ${selection.building.district}"
        is SelectedStructure.Hq -> "${stringResource(id = R.string.hq_building_tag)} · ${selection.building.role}"
    }
    val title = when (selection) {
        is SelectedStructure.City -> selection.building.name
        is SelectedStructure.Hq -> selection.building.name
    }
    val description = when (selection) {
        is SelectedStructure.City -> selection.building.description
        is SelectedStructure.Hq -> selection.building.description
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 22.dp)
            .testTag("structure_inspector_sheet"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.18f))
                    .border(1.5.dp, badgeColor.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (selection is SelectedStructure.Hq) Icons.Rounded.Domain else Icons.Rounded.Apartment,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = kicker,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
            }
            if (selection is SelectedStructure.Hq) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PillSurface,
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Text(
                        text = stringResource(id = R.string.building_level_template, selection.building.level),
                        style = MaterialTheme.typography.labelSmall,
                        color = HighwayGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            SmallExitIconButton(
                contentDescription = stringResource(id = R.string.cd_exit_building),
                testTag = "inspector_exit_icon",
                onClick = onDismiss,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = PillSurface,
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Text(
                text = stringResource(id = R.string.building_preview_note),
                style = MaterialTheme.typography.bodyMedium,
                color = TextKicker,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun BottomCommandDock(
    viewMode: DashboardViewMode,
    day: Int,
    queuedJobsCount: Int,
    activeDispatchCount: Int,
    onToggleViewMode: () -> Unit,
    onOpenDispatch: () -> Unit,
    onAdvanceGameDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.widthIn(max = 520.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xEB111621),
        border = BorderStroke(1.dp, PillBorder),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Switch City Map / HQ Compound
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onToggleViewMode)
                    .testTag("hud_view_mode_toggle"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1A2233),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (viewMode == DashboardViewMode.CITY_MAP) Icons.Rounded.Domain else Icons.Rounded.Map,
                        contentDescription = if (viewMode == DashboardViewMode.CITY_MAP) "Enter HQ Compound" else "View City Map",
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (viewMode == DashboardViewMode.CITY_MAP) "HQ Yard" else "City Map",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            // Direct Dispatch Center Shortcut
            Surface(
                modifier = Modifier
                    .weight(1.25f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenDispatch)
                    .testTag("hud_dispatch_button"),
                shape = RoundedCornerShape(18.dp),
                color = HighwayGold,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = "Open Dispatch Control",
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val badge = when {
                        activeDispatchCount > 0 && queuedJobsCount > 0 -> "Dispatch ($activeDispatchCount/$queuedJobsCount)"
                        activeDispatchCount > 0 -> "Dispatch ($activeDispatchCount Live)"
                        queuedJobsCount > 0 -> "Dispatch ($queuedJobsCount Queue)"
                        else -> "Dispatch Rig"
                    }
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Live Autonomous Simulation Status Pill (No manual Advance Day button required)
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .testTag("hud_live_clock_pill"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131D2A),
                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.42f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34D399)),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LIVE · D$day",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF34D399),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DaySettlementOverlay(
    summary: com.example.data.DaySettlementSummary,
    onDismiss: () -> Unit,
) {
    val moneyFmt = remember { NumberFormat.getNumberInstance(Locale.US) }
    val emerald = Color(0xFF34D399)
    val alertRed = Color(0xFFF04438)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss)
            .testTag("day_settlement_overlay"),
        color = Color.Black.copy(alpha = 0.72f),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(18.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131924),
                border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "SHIFT SETTLEMENT · DAY ${summary.previousDay} -> DAY ${summary.newDay}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HighwayGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "End-of-Day Carrier Ledger",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    HorizontalDivider(color = PillBorder)

                    LedgerLine(
                        label = "Routes Settled (${summary.completedShiftRoutes})",
                        value = "+$${moneyFmt.format(summary.shiftRevenueDollars)}",
                        color = emerald,
                    )
                    LedgerLine(
                        label = "Treasury Interest",
                        value = "+$${moneyFmt.format(summary.treasuryInterestDollars)}",
                        color = ElectricCyan,
                    )
                    LedgerLine(
                        label = "Daily Fleet Overhead",
                        value = "-$${moneyFmt.format(summary.fleetOverheadPaidDollars)}",
                        color = alertRed,
                    )
                    LedgerLine(
                        label = "Loan Installments (${summary.loansSettledCount} paid off)",
                        value = "-$${moneyFmt.format(summary.loanInstallmentsPaidDollars)}",
                        color = alertRed,
                    )

                    if (summary.unpaidShortfallDollars > 0) {
                        Text(
                            text = "Liquidity warning: $${moneyFmt.format(summary.unpaidShortfallDollars)} unpaid overhead/debt deferred.",
                            style = MaterialTheme.typography.labelSmall,
                            color = alertRed,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (summary.expiredDotTrailerCodes.isNotEmpty()) {
                        Text(
                            text = "DOT expired: ${summary.expiredDotTrailerCodes.joinToString(", ")} — inspect in Workshop/Storage.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighwayGold,
                        )
                    }

                    HorizontalDivider(color = PillBorder)
                    val net = summary.netCashDeltaDollars
                    LedgerLine(
                        label = "Net Shift Cash Flow",
                        value = if (net >= 0) "+$${moneyFmt.format(net)}" else "-$${moneyFmt.format(-net)}",
                        color = if (net >= 0) emerald else alertRed,
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("day_settlement_dismiss_button"),
                    ) {
                        Text("Start Day ${summary.newDay}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerLine(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.Bold)
    }
}


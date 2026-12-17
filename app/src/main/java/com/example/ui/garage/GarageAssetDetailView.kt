package com.example.ui.garage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun TruckDetailSettingsView(
    uiState: GarageUiState,
    truck: GarageTruck,
    onBackToList: () -> Unit,
    onSelectTruckTab: (TruckDetailTab) -> Unit,
    onSetTruckTrailer: (String, String?) -> Unit,
    onAssignDriver: (String, String?) -> Unit,
    onSetDispatchPolicy: (String, DispatchPolicy) -> Unit,
    onToggleAutoDispatch: (String) -> Unit,
    onAdjustGovernor: (String, Int) -> Unit,
    onSetFuelReserve: (String, Int) -> Unit,
    onSetServiceThreshold: (String, Int) -> Unit,
    onSetNightWeatherPolicy: (String, NightWeatherPolicy) -> Unit,
    onInstallUpgrade: (String, TruckUpgradeId) -> Unit,
    onRefuelTruck: (String) -> Unit,
    onServiceTruck: (String) -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val attachedTrailer = uiState.trailerForTruck(truck)

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("garage_asset_detail_screen"),
    ) {
        AssetDetailTopBar(
            unitCode = truck.unitCode,
            title = truck.name,
            subtitle = "${truck.chassisClass} · ${truck.powerSpec}",
            accent = truck.accentColor,
            capitalDollars = uiState.companyCapitalDollars,
            onBack = onBackToList,
        )

        Spacer(modifier = Modifier.height(12.dp))

        TruckHeroBayCard(
            truck = truck,
            attachedTrailer = attachedTrailer,
        )

        if (uiState.statusNotice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusNoticeBanner(
                message = uiState.statusNotice,
                onDismiss = onDismissNotice,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        DetailTabStrip(
            tabs = listOf(
                TruckDetailTab.HITCH_DISPATCH to stringResource(id = R.string.garage_tab_hitch_dispatch),
                TruckDetailTab.TUNING_RULES to stringResource(id = R.string.garage_tab_tuning_rules),
                TruckDetailTab.SERVICE_SPECS to stringResource(id = R.string.garage_tab_service_specs),
            ),
            selectedTab = uiState.selectedTruckTab,
            tagPrefix = "truck_tab",
            onSelectTab = onSelectTruckTab,
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (uiState.selectedTruckTab) {
            TruckDetailTab.HITCH_DISPATCH -> TruckHitchAndOpsTab(
                truck = truck,
                trailers = uiState.trailers,
                allTrucks = uiState.trucks,
                drivers = uiState.drivers,
                onSetTruckTrailer = onSetTruckTrailer,
                onAssignDriver = onAssignDriver,
                onSetDispatchPolicy = onSetDispatchPolicy,
                onToggleAutoDispatch = onToggleAutoDispatch,
            )

            TruckDetailTab.TUNING_RULES -> TruckTuningAndRulesTab(
                truck = truck,
                attachedTrailer = attachedTrailer,
                onAdjustGovernor = onAdjustGovernor,
                onSetFuelReserve = onSetFuelReserve,
                onSetServiceThreshold = onSetServiceThreshold,
                onSetNightWeatherPolicy = onSetNightWeatherPolicy,
                onInstallUpgrade = onInstallUpgrade,
            )

            TruckDetailTab.SERVICE_SPECS -> TruckServiceAndSpecsTab(
                truck = truck,
                hqTankHasDiesel = uiState.fuelStorage.dieselGallons >= 0.5f,
                onRefuelTruck = onRefuelTruck,
                onServiceTruck = onServiceTruck,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
internal fun TrailerDetailSettingsView(
    uiState: GarageUiState,
    trailer: GarageTrailer,
    onBackToList: () -> Unit,
    onSelectTrailerTab: (TrailerDetailTab) -> Unit,
    onSetTrailerTruck: (String, String?) -> Unit,
    onSetTrailerCargoMode: (String, TrailerCargoMode) -> Unit,
    onSetTrailerTireRule: (String, TrailerTireRule) -> Unit,
    onToggleTrailerAutoPool: (String) -> Unit,
    onServiceAndInspectTrailer: (String) -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownerTruck = uiState.ownerTruckOf(trailer.id)

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("storage_trailer_detail_screen"),
    ) {
        AssetDetailTopBar(
            unitCode = trailer.unitCode,
            title = trailer.name,
            subtitle = "${trailer.category} · ${trailer.capacityLabel}",
            accent = trailer.accentColor,
            capitalDollars = uiState.companyCapitalDollars,
            onBack = onBackToList,
        )

        Spacer(modifier = Modifier.height(12.dp))

        TrailerHeroBayCard(
            trailer = trailer,
            ownerTruck = ownerTruck,
        )

        if (uiState.statusNotice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusNoticeBanner(
                message = uiState.statusNotice,
                onDismiss = onDismissNotice,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        DetailTabStrip(
            tabs = listOf(
                TrailerDetailTab.ASSIGNMENT_CONFIG to stringResource(id = R.string.garage_tab_assignment),
                TrailerDetailTab.MAINTENANCE_SPECS to stringResource(id = R.string.garage_tab_maintenance),
            ),
            selectedTab = uiState.selectedTrailerTab,
            tagPrefix = "trailer_tab",
            onSelectTab = onSelectTrailerTab,
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (uiState.selectedTrailerTab) {
            TrailerDetailTab.ASSIGNMENT_CONFIG -> TrailerAssignmentTab(
                trailer = trailer,
                trucks = uiState.trucks,
                ownerTruck = ownerTruck,
                onSetTrailerTruck = onSetTrailerTruck,
                onSetCargoMode = onSetTrailerCargoMode,
                onSetTireRule = onSetTrailerTireRule,
                onToggleAutoPool = onToggleTrailerAutoPool,
            )

            TrailerDetailTab.MAINTENANCE_SPECS -> TrailerMaintenanceTab(
                trailer = trailer,
                onServiceAndInspect = onServiceAndInspectTrailer,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
internal fun StatusNoticeBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onDismiss)
            .testTag("garage_status_notice"),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF132230),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = TextPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Dismiss",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = TextSecondary,
            )
        }
    }
}

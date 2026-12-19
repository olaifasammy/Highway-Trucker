package com.example.ui.garage

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.NightBase

@Composable
fun GarageScreen(
    uiState: GarageUiState,
    onSelectFilter: (GarageTruckFilter) -> Unit,
    onOpenTruck: (String) -> Unit,
    onOpenTruckWorkshop: (String) -> Unit,
    onCloseDetail: () -> Unit,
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
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTruck = uiState.selectedTruckDetail

    BackHandler {
        if (selectedTruck != null) {
            onCloseDetail()
        } else {
            onExit()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("garage_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0E1520),
                            NightBase,
                            Color(0xFF07090D),
                        ),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = selectedTruck,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(animationSpec = tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { it / 5 } + fadeOut(tween(180)))
                    }
                },
                label = "garage_truck_master_detail",
            ) { currentTruck ->
                if (currentTruck == null) {
                    GarageFleetListView(
                        uiState = uiState,
                        onSelectFilter = onSelectFilter,
                        onOpenTruck = onOpenTruck,
                        onOpenTruckWorkshop = onOpenTruckWorkshop,
                        onRefuelTruck = onRefuelTruck,
                        onExit = onExit,
                    )
                } else {
                    TruckDetailSettingsView(
                        uiState = uiState,
                        truck = currentTruck,
                        onBackToList = onCloseDetail,
                        onSelectTruckTab = onSelectTruckTab,
                        onSetTruckTrailer = onSetTruckTrailer,
                        onAssignDriver = onAssignDriver,
                        onSetDispatchPolicy = onSetDispatchPolicy,
                        onToggleAutoDispatch = onToggleAutoDispatch,
                        onAdjustGovernor = onAdjustGovernor,
                        onSetFuelReserve = onSetFuelReserve,
                        onSetServiceThreshold = onSetServiceThreshold,
                        onSetNightWeatherPolicy = onSetNightWeatherPolicy,
                        onInstallUpgrade = onInstallUpgrade,
                        onRefuelTruck = onRefuelTruck,
                        onServiceTruck = onServiceTruck,
                        onDismissNotice = onDismissNotice,
                    )
                }
            }
        }
    }
}

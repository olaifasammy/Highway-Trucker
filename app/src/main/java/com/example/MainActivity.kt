package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CompanyProfile
import com.example.data.DataStoreCompanyRepository
import com.example.data.DataStoreGarageRepository
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dealership.DealershipViewModel
import com.example.ui.dealership.TrailerMarketScreen
import com.example.ui.dealership.TruckDealershipScreen
import com.example.ui.fuel.FuelStorageScreen
import com.example.ui.fuel.FuelTerminalScreen
import com.example.ui.garage.GarageScreen
import com.example.ui.garage.GarageViewModel
import com.example.ui.garage.StorageScreen
import com.example.ui.garage.WorkshopScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.HighwayTruckerTheme
import com.example.ui.welcome.WelcomeScreen
import com.example.ui.welcome.WelcomeViewModel

private enum class AppRoute {
    SPLASH,
    WELCOME,
    DASHBOARD,
    GARAGE,
    STORAGE,
    WORKSHOP,
    TRUCK_DEALERSHIP,
    TRAILER_MARKET,
    FUEL_TERMINAL,
    FUEL_STORAGE,
}

class MainActivity : ComponentActivity() {

    private val repository by lazy { DataStoreCompanyRepository(applicationContext) }
    private val garageRepository by lazy { DataStoreGarageRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val welcomeViewModel: WelcomeViewModel = viewModel(
                factory = WelcomeViewModel.provideFactory(repository),
            )
            val garageViewModel: GarageViewModel = viewModel(
                factory = GarageViewModel.provideFactory(garageRepository, repository),
            )
            val dealershipViewModel: DealershipViewModel = viewModel(
                factory = DealershipViewModel.provideFactory(garageRepository, repository),
            )
            val welcomeUiState by welcomeViewModel.uiState.collectAsStateWithLifecycle()
            val garageUiState by garageViewModel.uiState.collectAsStateWithLifecycle()
            val truckDealershipState by dealershipViewModel.truckState.collectAsStateWithLifecycle()
            val trailerMarketState by dealershipViewModel.trailerState.collectAsStateWithLifecycle()
            var currentRoute by remember { mutableStateOf(AppRoute.SPLASH) }

            HighwayTruckerTheme {
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(320)) togetherWith
                            fadeOut(animationSpec = tween(240))
                    },
                    label = "app_route_transition",
                ) { route ->
                    when (route) {
                        AppRoute.SPLASH -> {
                            SplashScreen(
                                onFinished = { currentRoute = AppRoute.WELCOME },
                            )
                        }

                        AppRoute.WELCOME -> {
                            WelcomeScreen(
                                uiState = welcomeUiState,
                                onToggleCreateCompany = welcomeViewModel::onToggleCreateCompany,
                                onCompanyNameChanged = welcomeViewModel::onCompanyNameChanged,
                                onClearInput = welcomeViewModel::onClearInput,
                                onSubmitCompany = {
                                    welcomeViewModel.onSubmitCompany {
                                        currentRoute = AppRoute.DASHBOARD
                                    }
                                },
                                onOpenHeadquarters = {
                                    if (welcomeUiState.activeCompany != null) {
                                        currentRoute = AppRoute.DASHBOARD
                                    }
                                },
                                onDismissHeadquarters = welcomeViewModel::onDismissHeadquarters,
                                onOpenCreateForRename = welcomeViewModel::onOpenCreateForRename,
                                onDismissCreatedNotice = welcomeViewModel::onDismissCreatedNotice,
                            )
                        }

                        AppRoute.DASHBOARD -> {
                            val company = welcomeUiState.activeCompany ?: CompanyProfile(
                                name = "Highway Carrier",
                                initials = "HC",
                                rigCount = garageUiState.trucks.size,
                            )
                            val dashboardViewModel: DashboardViewModel = viewModel(
                                factory = DashboardViewModel.provideFactory(company),
                            )
                            LaunchedEffect(company) {
                                dashboardViewModel.syncCompany(company)
                            }
                            val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

                            DashboardScreen(
                                uiState = dashboardState,
                                onSelectViewMode = dashboardViewModel::onSelectViewMode,
                                onSelectCityBuilding = dashboardViewModel::onSelectCityBuilding,
                                onSelectHqBuilding = dashboardViewModel::onSelectHqBuilding,
                                onOpenGarage = { currentRoute = AppRoute.GARAGE },
                                onOpenStorage = { currentRoute = AppRoute.STORAGE },
                                onOpenWorkshop = { currentRoute = AppRoute.WORKSHOP },
                                onOpenTruckDealership = { currentRoute = AppRoute.TRUCK_DEALERSHIP },
                                onOpenTrailerMarket = { currentRoute = AppRoute.TRAILER_MARKET },
                                onOpenFuelTerminal = { currentRoute = AppRoute.FUEL_TERMINAL },
                                onOpenFuelStorage = { currentRoute = AppRoute.FUEL_STORAGE },
                                onDismissSelection = dashboardViewModel::onDismissSelection,
                                onNavigateBackToWelcome = { currentRoute = AppRoute.WELCOME },
                            )
                        }

                        AppRoute.GARAGE -> {
                            GarageScreen(
                                uiState = garageUiState,
                                onSelectFilter = garageViewModel::onSelectGarageFilter,
                                onOpenTruck = garageViewModel::onOpenTruck,
                                onCloseDetail = garageViewModel::onCloseTruckDetail,
                                onSelectTruckTab = garageViewModel::onSelectTruckTab,
                                onSetTruckTrailer = garageViewModel::onSetTruckTrailer,
                                onAssignDriver = garageViewModel::onAssignDriver,
                                onSetDispatchPolicy = garageViewModel::onSetDispatchPolicy,
                                onToggleAutoDispatch = garageViewModel::onToggleAutoDispatch,
                                onAdjustGovernor = garageViewModel::onAdjustGovernor,
                                onSetFuelReserve = garageViewModel::onSetFuelReserve,
                                onSetServiceThreshold = garageViewModel::onSetServiceThreshold,
                                onSetNightWeatherPolicy = garageViewModel::onSetNightWeatherPolicy,
                                onInstallUpgrade = garageViewModel::onInstallUpgrade,
                                onRefuelTruck = garageViewModel::onRefuelTruck,
                                onServiceTruck = garageViewModel::onServiceTruck,
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = {
                                    garageViewModel.onCloseTruckDetail()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }

                        AppRoute.STORAGE -> {
                            StorageScreen(
                                uiState = garageUiState,
                                onSelectFilter = garageViewModel::onSelectStorageFilter,
                                onOpenTrailer = garageViewModel::onOpenTrailer,
                                onCloseDetail = garageViewModel::onCloseTrailerDetail,
                                onSelectTrailerTab = garageViewModel::onSelectTrailerTab,
                                onSetTrailerTruck = garageViewModel::onSetTrailerTruck,
                                onSetTrailerCargoMode = garageViewModel::onSetTrailerCargoMode,
                                onSetTrailerTireRule = garageViewModel::onSetTrailerTireRule,
                                onToggleTrailerAutoPool = garageViewModel::onToggleTrailerAutoPool,
                                onServiceAndInspectTrailer = garageViewModel::onServiceAndInspectTrailer,
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = {
                                    garageViewModel.onCloseTrailerDetail()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }

                        AppRoute.WORKSHOP -> {
                            WorkshopScreen(
                                uiState = garageUiState,
                                onSelectFilter = garageViewModel::onSelectWorkshopFilter,
                                onOpenAsset = garageViewModel::onOpenWorkshopAsset,
                                onCloseAsset = garageViewModel::onCloseWorkshopAsset,
                                onSelectTab = garageViewModel::onSelectWorkshopTab,
                                onRepairTruckPart = garageViewModel::onRepairTruckPart,
                                onRepairTruckZone = garageViewModel::onRepairTruckZone,
                                onRepairAllTruckParts = garageViewModel::onServiceTruck,
                                onRefuelTruck = garageViewModel::onRefuelTruck,
                                onRepaintTruck = garageViewModel::onRepaintTruck,
                                onRetrofitCabling = garageViewModel::onRetrofitCabling,
                                onSwapTruckAxle = garageViewModel::onSwapTruckAxle,
                                onUpgradeFuelTanks = garageViewModel::onUpgradeFuelTanks,
                                onSwapRearRatio = garageViewModel::onSwapRearRatio,
                                onAdjustGovernor = garageViewModel::onAdjustGovernor,
                                onInstallUpgrade = garageViewModel::onInstallUpgrade,
                                onRepairTrailerPart = garageViewModel::onRepairTrailerPart,
                                onRepairAllTrailerParts = garageViewModel::onServiceAndInspectTrailer,
                                onRepaintTrailer = garageViewModel::onRepaintTrailer,
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = {
                                    garageViewModel.onCloseWorkshopAsset()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }

                        AppRoute.TRUCK_DEALERSHIP -> {
                            TruckDealershipScreen(
                                uiState = truckDealershipState,
                                onSelectStoreMode = dealershipViewModel::onSelectStoreMode,
                                onSelectRegionFilter = dealershipViewModel::onSelectRegionFilter,
                                onSelectFilter = dealershipViewModel::onSelectTruckFilter,
                                onOpenManufacturer = dealershipViewModel::onOpenManufacturer,
                                onCloseManufacturer = dealershipViewModel::onCloseManufacturer,
                                onOpenListing = dealershipViewModel::onOpenTruckListing,
                                onCloseDetail = dealershipViewModel::onCloseTruckDetail,
                                onSelectEngineOption = dealershipViewModel::onSelectEngineOption,
                                onSelectAxleConfig = dealershipViewModel::onSelectAxleConfig,
                                onSelectRearRatio = dealershipViewModel::onSelectRearRatio,
                                onSelectSleeper = dealershipViewModel::onSelectSleeper,
                                onSelectFuelTank = dealershipViewModel::onSelectFuelTank,
                                onSelectCabling = dealershipViewModel::onSelectCabling,
                                onSelectLivery = dealershipViewModel::onSelectLivery,
                                onSelectFullOption = dealershipViewModel::onSelectFullOption,
                                onResetFactoryStandard = dealershipViewModel::onResetFactoryStandard,
                                onNicknameChanged = dealershipViewModel::onNicknameChanged,
                                onPurchaseConfiguredTruck = dealershipViewModel::onPurchaseConfiguredTruck,
                                onDismissNotice = dealershipViewModel::onDismissTruckNotice,
                                onExit = {
                                    dealershipViewModel.onCloseTruckDetail()
                                    dealershipViewModel.onCloseManufacturer()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }

                        AppRoute.TRAILER_MARKET -> {
                            TrailerMarketScreen(
                                uiState = trailerMarketState,
                                onSelectFilter = dealershipViewModel::onSelectTrailerFilter,
                                onOpenListing = dealershipViewModel::onOpenTrailerListing,
                                onCloseDetail = dealershipViewModel::onCloseTrailerDetail,
                                onPurchaseTrailer = dealershipViewModel::onPurchaseTrailer,
                                onDismissNotice = dealershipViewModel::onDismissTrailerNotice,
                                onExit = {
                                    dealershipViewModel.onCloseTrailerDetail()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }

                        AppRoute.FUEL_TERMINAL -> {
                            FuelTerminalScreen(
                                uiState = garageUiState,
                                onOrderFuel = garageViewModel::onOrderFuelFromTerminal,
                                onRefreshMarketQuote = garageViewModel::onRefreshFuelMarketQuote,
                                onOpenHqFuelStorage = { currentRoute = AppRoute.FUEL_STORAGE },
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = {
                                    garageViewModel.onDismissNotice()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }

                        AppRoute.FUEL_STORAGE -> {
                            FuelStorageScreen(
                                uiState = garageUiState,
                                onSelectTab = garageViewModel::onSelectFuelStorageTab,
                                onRefuelTruck = garageViewModel::onRefuelTruck,
                                onRefuelAllFromHqTank = garageViewModel::onRefuelAllFromHqTank,
                                onTopUpTruckOil = garageViewModel::onTopUpTruckOil,
                                onUpgradeDieselTank = garageViewModel::onUpgradeHqDieselTank,
                                onUpgradeOilTank = garageViewModel::onUpgradeHqOilTank,
                                onRunDynamicFuelTrip = garageViewModel::onRunDynamicFuelTrip,
                                onOpenFuelTerminal = { currentRoute = AppRoute.FUEL_TERMINAL },
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = {
                                    garageViewModel.onDismissNotice()
                                    currentRoute = AppRoute.DASHBOARD
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

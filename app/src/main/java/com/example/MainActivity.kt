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
import com.example.data.DataStoreBankRepository
import com.example.data.DataStoreCityHallRepository
import com.example.data.DataStoreCompanyRepository
import com.example.data.DataStoreGarageRepository
import com.example.ui.bank.BankScreen
import com.example.ui.bank.BankViewModel
import com.example.ui.bidhouse.BidHouseScreen
import com.example.ui.bidhouse.BidHouseViewModel
import com.example.ui.cityhall.CityHallScreen
import com.example.ui.cityhall.CityHallViewModel
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dealership.DealershipViewModel
import com.example.ui.dealership.TrailerMarketScreen
import com.example.ui.dealership.TruckDealershipScreen
import com.example.ui.dispatch.DispatchScreen
import com.example.ui.dispatch.DispatchViewModel
import com.example.ui.freight.FreightDockScreen
import com.example.ui.freight.FreightDockViewModel
import com.example.ui.fuel.FuelStorageScreen
import com.example.ui.fuel.FuelTerminalScreen
import com.example.ui.garage.GarageScreen
import com.example.ui.garage.GarageViewModel
import com.example.ui.garage.StorageScreen
import com.example.ui.garage.WorkshopScreen
import com.example.ui.government.GovernmentScreen
import com.example.ui.government.GovernmentViewModel
import com.example.ui.harbor.HarborScreen
import com.example.ui.harbor.HarborViewModel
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
    DISPATCH,
    FREIGHT_DOCK,
    TRUCK_DEALERSHIP,
    TRAILER_MARKET,
    FUEL_TERMINAL,
    FUEL_STORAGE,
    CITY_HALL,
    HARBOR,
    BANK,
    BID_HOUSE,
    GOVERNMENT,
}

class MainActivity : ComponentActivity() {

    private val companyRepository by lazy { DataStoreCompanyRepository(applicationContext) }
    private val garageRepository by lazy { DataStoreGarageRepository(applicationContext) }
    private val cityHallRepository by lazy { DataStoreCityHallRepository(applicationContext) }
    private val bankRepository by lazy { DataStoreBankRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val welcomeViewModel: WelcomeViewModel = viewModel(
                factory = WelcomeViewModel.provideFactory(companyRepository),
            )
            val garageViewModel: GarageViewModel = viewModel(
                factory = GarageViewModel.provideFactory(garageRepository, companyRepository),
            )
            val dealershipViewModel: DealershipViewModel = viewModel(
                factory = DealershipViewModel.provideFactory(garageRepository, companyRepository),
            )
            val governmentViewModel: GovernmentViewModel = viewModel(
                factory = GovernmentViewModel.provideFactory(cityHallRepository, garageRepository, companyRepository),
            )
            val cityHallViewModel: CityHallViewModel = viewModel(
                factory = CityHallViewModel.provideFactory(companyRepository, garageRepository),
            )
            val harborViewModel: HarborViewModel = viewModel(
                factory = HarborViewModel.provideFactory(cityHallRepository, companyRepository, garageRepository),
            )
            val dispatchViewModel: DispatchViewModel = viewModel(
                factory = DispatchViewModel.provideFactory(companyRepository, garageRepository),
            )
            val freightDockViewModel: FreightDockViewModel = viewModel(
                factory = FreightDockViewModel.provideFactory(companyRepository, garageRepository),
            )
            val bankViewModel: BankViewModel = viewModel(
                factory = BankViewModel.provideFactory(bankRepository, companyRepository, garageRepository, cityHallRepository),
            )
        val bidHouseViewModel: BidHouseViewModel = viewModel(
            factory = BidHouseViewModel.provideFactory(garageRepository, companyRepository),
        )

            val welcomeUiState by welcomeViewModel.uiState.collectAsStateWithLifecycle()
            val garageUiState by garageViewModel.uiState.collectAsStateWithLifecycle()
            val truckDealershipState by dealershipViewModel.truckState.collectAsStateWithLifecycle()
            val trailerMarketState by dealershipViewModel.trailerState.collectAsStateWithLifecycle()
            val governmentUiState by governmentViewModel.uiState.collectAsStateWithLifecycle()
            val harborUiState by harborViewModel.uiState.collectAsStateWithLifecycle()
            val cityHallUiState by cityHallViewModel.uiState.collectAsStateWithLifecycle()
            val dispatchUiState by dispatchViewModel.uiState.collectAsStateWithLifecycle()
            val freightDockUiState by freightDockViewModel.uiState.collectAsStateWithLifecycle()
            val bankUiState by bankViewModel.uiState.collectAsStateWithLifecycle()
            val bidHouseUiState by bidHouseViewModel.uiState.collectAsStateWithLifecycle()

            val dashboardViewModel: DashboardViewModel = viewModel(
                factory = DashboardViewModel.provideFactory(companyRepository),
            )
            val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

            var currentRoute by remember { mutableStateOf(AppRoute.SPLASH) }

            HighwayTruckerTheme {
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(400)) togetherWith
                                fadeOut(animationSpec = tween(400))
                    },
                    label = "AppNavigation",
                ) { route ->
                    when (route) {
                        AppRoute.SPLASH -> {
                            SplashScreen(
                                onFinished = {
                                    currentRoute = if (welcomeUiState.activeCompany != null) {
                                        AppRoute.DASHBOARD
                                    } else {
                                        AppRoute.WELCOME
                                    }
                                },
                            )
                        }

                        AppRoute.WELCOME -> {
                            WelcomeScreen(
                                uiState = welcomeUiState,
                                onToggleCreateCompany = { welcomeViewModel.onToggleCreateCompany() },
                                onCompanyNameChanged = { welcomeViewModel.onCompanyNameChanged(it) },
                                onClearInput = { welcomeViewModel.onClearInput() },
                                onSubmitCompany = { welcomeViewModel.onSubmitCompany() },
                                onOpenHeadquarters = { welcomeViewModel.onOpenHeadquarters() },
                                onDismissHeadquarters = { welcomeViewModel.onDismissHeadquarters() },
                                onOpenCreateForRename = { welcomeViewModel.onOpenCreateForRename() },
                                onDismissCreatedNotice = { welcomeViewModel.onDismissCreatedNotice() },
                            )
                        }

                        AppRoute.DASHBOARD -> {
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
                                onOpenCityHall = { currentRoute = AppRoute.CITY_HALL },
                                onOpenHarbor = { currentRoute = AppRoute.HARBOR },
                                onOpenGovernment = { currentRoute = AppRoute.GOVERNMENT },
                                onOpenDispatch = { currentRoute = AppRoute.DISPATCH },
                                onOpenFreightDock = { currentRoute = AppRoute.FREIGHT_DOCK },
                                onOpenBank = { currentRoute = AppRoute.BANK },
                                onOpenBidHouse = { currentRoute = AppRoute.BID_HOUSE },
                                onDismissSelection = dashboardViewModel::onDismissSelection,
                                onNavigateBackToWelcome = { currentRoute = AppRoute.WELCOME },
                            )
                        }

                        AppRoute.GARAGE -> {
                            GarageScreen(
                                uiState = garageUiState,
                                onSelectFilter = garageViewModel::onSelectGarageFilter,
                                onOpenTruck = garageViewModel::onOpenTruck,
                                onOpenTruckWorkshop = { /* TODO */ },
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
                                onExit = { currentRoute = AppRoute.DASHBOARD },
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
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.WORKSHOP -> {
                            WorkshopScreen(
                                uiState = garageUiState,
                                onSelectFilter = garageViewModel::onSelectWorkshopFilter,
                                onScanFleet = garageViewModel::onScanWorkshopFleet,
                                onOpenAsset = garageViewModel::onOpenWorkshopAsset,
                                onCloseAsset = garageViewModel::onCloseWorkshopAsset,
                                onSelectTab = garageViewModel::onSelectWorkshopTab,
                                onRepairTruckPart = garageViewModel::onRepairTruckPart,
                                onRepairTruckZone = garageViewModel::onRepairTruckZone,
                                onRepairAllTruckParts = { /* TODO */ },
                                onRefuelTruck = garageViewModel::onRefuelTruck,
                                onRepaintTruck = garageViewModel::onRepaintTruck,
                                onRetrofitCabling = garageViewModel::onRetrofitCabling,
                                onSwapTruckAxle = garageViewModel::onSwapTruckAxle,
                                onUpgradeFuelTanks = garageViewModel::onUpgradeFuelTanks,
                                onSwapRearRatio = garageViewModel::onSwapRearRatio,
                                onAdjustGovernor = garageViewModel::onAdjustGovernor,
                                onInstallUpgrade = garageViewModel::onInstallUpgrade,
                                onRepairTrailerPart = garageViewModel::onRepairTrailerPart,
                                onRepairAllTrailerParts = { /* TODO */ },
                                onRepaintTrailer = garageViewModel::onRepaintTrailer,
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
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
                                onExit = { currentRoute = AppRoute.DASHBOARD },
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
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.FUEL_TERMINAL -> {
                            FuelTerminalScreen(
                                uiState = garageUiState,
                                onOrderFuel = garageViewModel::onOrderFuelFromTerminal,
                                onRefreshMarketQuote = garageViewModel::onRefreshFuelMarketQuote,
                                onOpenHqFuelStorage = { currentRoute = AppRoute.FUEL_STORAGE },
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.FUEL_STORAGE -> {
                            FuelStorageScreen(
                                uiState = garageUiState,
                                onSelectTab = garageViewModel::onSelectFuelStorageTab,
                                onRefuelTruck = garageViewModel::onRefuelTruck,
                                onRefuelAllFromHqTank = garageViewModel::onRefuelAllFromHqTank,
                                onTopUpTruckOil = { /* TODO */ },
                                onUpgradeDieselTank = garageViewModel::onUpgradeHqDieselTank,
                                onUpgradeOilTank = { /* TODO */ },
                                onRunDynamicFuelTrip = garageViewModel::onRunDynamicFuelTrip,
                                onOpenFuelTerminal = { currentRoute = AppRoute.FUEL_TERMINAL },
                                onDismissNotice = garageViewModel::onDismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.CITY_HALL -> {
                            CityHallScreen(
                                uiState = cityHallUiState,
                                onSelectTab = cityHallViewModel::selectTab,
                                onHireDriver = cityHallViewModel::hireDriver,
                                onRefreshCandidates = cityHallViewModel::refreshCandidates,
                                onClaimTender = cityHallViewModel::claimTender,
                                onDismissNotice = cityHallViewModel::dismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD }
                            )
                        }

                        AppRoute.DISPATCH -> {
                            DispatchScreen(
                                uiState = dispatchUiState,
                                onAssignLoad = dispatchViewModel::assignLoad,
                                onDismissNotice = dispatchViewModel::dismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.FREIGHT_DOCK -> {
                            FreightDockScreen(
                                uiState = freightDockUiState,
                                onBookJob = freightDockViewModel::bookJob,
                                onDismissNotice = freightDockViewModel::dismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.HARBOR -> {
                            HarborScreen(
                                uiState = harborUiState,
                                onSelectTab = harborViewModel::selectTab,
                                onClaimContract = harborViewModel::claimContract,
                                onDismissNotice = harborViewModel::dismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.GOVERNMENT -> {
                            GovernmentScreen(
                                uiState = governmentUiState,
                                onSelectTab = governmentViewModel::selectTab,
                                onUpgradeAuthority = governmentViewModel::upgradeAuthority,
                                onPurchasePermit = governmentViewModel::purchasePermit,
                                onPurchaseZoning = governmentViewModel::purchaseZoning,
                                onPayTaxes = governmentViewModel::payTaxes,
                                onRequestComplianceAudit = governmentViewModel::requestComplianceAudit,
                                onClaimTender = governmentViewModel::claimTender,
                                onRefreshTenders = governmentViewModel::refreshTenders,
                                onDismissNotice = governmentViewModel::dismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.BANK -> {
                            BankScreen(
                                uiState = bankUiState,
                                onSelectBank = bankViewModel::onSelectBank,
                                onSelectTab = bankViewModel::onSelectTab,
                                onApplyLoan = bankViewModel::onApplyForLoan,
                                onPayInstallment = bankViewModel::onPayInstallment,
                                onPayoffLoan = bankViewModel::onPayoffLoan,
                                onDeposit = bankViewModel::onDepositToBank,
                                onDepositCustom = bankViewModel::onDepositCustomAmount,
                                onWithdrawCustom = bankViewModel::onWithdrawCustomAmount,
                                onWithdrawSavings = bankViewModel::onWithdrawSavings,
                                onCollectYield = bankViewModel::onCollectTreasuryYield,
                                onDismissNotice = bankViewModel::onDismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }

                        AppRoute.BID_HOUSE -> {
                            BidHouseScreen(
                                uiState = bidHouseUiState,
                                onSelectFilter = bidHouseViewModel::onSelectFilter,
                                onPlaceBid = bidHouseViewModel::onPlaceBid,
                                onBuyout = bidHouseViewModel::onBuyoutLot,
                                onDismissNotice = bidHouseViewModel::onDismissNotice,
                                onExit = { currentRoute = AppRoute.DASHBOARD },
                            )
                        }
                    }
                }
            }
        }
    }
}

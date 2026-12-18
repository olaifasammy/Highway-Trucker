package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActiveBankLoan
import com.example.data.BankRepository
import com.example.data.BankTransaction
import com.example.data.CityHallRepository
import com.example.data.CityPermitType
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DataStoreCompanyRepository
import com.example.data.GarageRepository
import com.example.data.OperatingAuthorityTier
import com.example.data.PartnerBank
import com.example.data.PersistedBankState
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.data.ZoningPermitType
import com.example.ui.bank.BankScreen
import com.example.ui.bank.BankViewModel
import com.example.ui.cityhall.CityHallScreen
import com.example.ui.cityhall.CityHallTab
import com.example.ui.cityhall.CityHallViewModel
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dealership.DealershipViewModel
import com.example.ui.dealership.TrailerMarketScreen
import com.example.ui.dealership.TruckDealershipScreen
import com.example.ui.fuel.FuelStorageScreen
import com.example.ui.fuel.FuelTerminalScreen
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.GarageScreen
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.GarageViewModel
import com.example.ui.garage.StorageScreen
import com.example.ui.garage.TruckPartType
import com.example.ui.garage.WorkshopScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.HighwayTruckerTheme
import com.example.ui.welcome.WelcomeScreen
import com.example.ui.welcome.WelcomeViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Highway Trucker", appName)
    }

    @Test
    fun `MainActivity launches cleanly`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        val activity = controller.setup().get()
        assertEquals(true, activity.window != null)
        controller.pause().stop().destroy()
    }

    @Test
    fun `splash screen renders developer logo and advances on tap`() {
        var finished = false
        composeRule.setContent {
            HighwayTruckerTheme {
                SplashScreen(onFinished = { finished = true })
            }
        }

        composeRule.onNodeWithTag("developer_logo_title").assertIsDisplayed()
        composeRule.onNodeWithTag("splash_screen").performClick()
        assertTrue(finished)
    }

    @Test
    fun `toggle create company, submit name, and display active company card`() {
        val fakeRepo = FakeCompanyRepository()
        val viewModel = WelcomeViewModel(fakeRepo)

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                WelcomeScreen(
                    uiState = uiState,
                    onToggleCreateCompany = viewModel::onToggleCreateCompany,
                    onCompanyNameChanged = viewModel::onCompanyNameChanged,
                    onClearInput = viewModel::onClearInput,
                    onSubmitCompany = { viewModel.onSubmitCompany() },
                    onOpenHeadquarters = viewModel::onOpenHeadquarters,
                    onDismissHeadquarters = viewModel::onDismissHeadquarters,
                    onOpenCreateForRename = viewModel::onOpenCreateForRename,
                    onDismissCreatedNotice = viewModel::onDismissCreatedNotice,
                )
            }
        }

        composeRule.onNodeWithTag("company_name_input").assertDoesNotExist()
        composeRule.onNodeWithTag("active_company_card").assertDoesNotExist()

        composeRule.onNodeWithTag("create_company_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("company_name_input").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("submit_company_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("company_name_error").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("company_name_input").performScrollTo().performTextInput("Ironclad Freight")
        composeRule.onNodeWithTag("submit_company_button").performScrollTo().performClick()

        composeRule.onNodeWithTag("company_name_input").assertDoesNotExist()
        composeRule.onNodeWithTag("active_company_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("active_company_name", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals("Ironclad Freight", fakeRepo.current?.name)
        assertEquals("IF", fakeRepo.current?.initials)

        composeRule.onNodeWithTag("continue_play_button", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("hq_sheet_close_button").assertIsDisplayed()
    }

    @Test
    fun `dashboard routes truck dealership, trailer market, HQ garage, storage, and workshop cleanly`() {
        val company = CompanyProfile(name = "Ironclad Freight", initials = "IF")
        val dashboardVm = DashboardViewModel(company)
        var openedGarage = false
        var openedStorage = false
        var openedWorkshop = false
        var openedTruckDealership = false
        var openedTrailerMarket = false
        var openedFuelTerminal = false
        var openedFuelStorage = false
        var openedCityHall = false
        var openedBank = false

        composeRule.setContent {
            val state by dashboardVm.uiState.collectAsStateWithLifecycle()
            var navigatedBack by remember { mutableStateOf(false) }
            HighwayTruckerTheme {
                if (!navigatedBack) {
                    DashboardScreen(
                        uiState = state,
                        onSelectViewMode = dashboardVm::onSelectViewMode,
                        onSelectCityBuilding = dashboardVm::onSelectCityBuilding,
                        onSelectHqBuilding = dashboardVm::onSelectHqBuilding,
                        onOpenGarage = { openedGarage = true },
                        onOpenStorage = { openedStorage = true },
                        onOpenWorkshop = { openedWorkshop = true },
                        onOpenTruckDealership = { openedTruckDealership = true },
                        onOpenTrailerMarket = { openedTrailerMarket = true },
                        onOpenFuelTerminal = { openedFuelTerminal = true },
                        onOpenFuelStorage = { openedFuelStorage = true },
                        onOpenCityHall = { openedCityHall = true },
                        onOpenBank = { openedBank = true },
                        onDismissSelection = dashboardVm::onDismissSelection,
                        onNavigateBackToWelcome = { navigatedBack = true },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("city_map_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("city_pin_dealership").performClick()
        assertTrue(openedTruckDealership)

        composeRule.onNodeWithTag("city_pin_trailer_market").performClick()
        assertTrue(openedTrailerMarket)

        composeRule.onNodeWithTag("city_pin_fuel_depot").performClick()
        assertTrue(openedFuelTerminal)

        composeRule.onNodeWithTag("city_pin_company_hq").performClick()
        composeRule.onNodeWithTag("hq_compound_2d_canvas").assertIsDisplayed()

        composeRule.onNodeWithTag("hq_building_dispatch_office").performClick()
        composeRule.onNodeWithTag("structure_inspector_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("inspector_exit_icon").performClick()
        composeRule.onNodeWithTag("structure_inspector_sheet").assertDoesNotExist()

        composeRule.onNodeWithTag("hq_building_service_workshop").performClick()
        assertTrue(openedWorkshop)

        composeRule.onNodeWithTag("hq_building_heavy_garage").performClick()
        assertTrue(openedGarage)

        composeRule.onNodeWithTag("hq_building_parts_warehouse").performClick()
        assertTrue(openedStorage)

        composeRule.onNodeWithTag("hq_building_fuel_wash_bay").performClick()
        assertTrue(openedFuelStorage)

        composeRule.onNodeWithTag("hq_exit_button").performClick()
        composeRule.onNodeWithTag("city_map_canvas").assertIsDisplayed()
    }

    @Test
    fun `garage shows trucks only, pulls trailer from storage, and renders coupled truck row`() {
        val fakeGarageRepo = FakeGarageRepository()
        val fakeCompanyRepo = FakeCompanyRepository().apply {
            seedCompany("Ironclad Freight", capital = 50_000)
        }
        val garageVm = GarageViewModel(fakeGarageRepo, fakeCompanyRepo)
        var exited = false

        composeRule.setContent {
            val state by garageVm.uiState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                GarageScreen(
                    uiState = state,
                    onSelectFilter = garageVm::onSelectGarageFilter,
                    onOpenTruck = garageVm::onOpenTruck,
                    onOpenTruckWorkshop = { truckId ->
                        garageVm.onOpenWorkshopAsset("truck:$truckId")
                    },
                    onCloseDetail = garageVm::onCloseTruckDetail,
                    onSelectTruckTab = garageVm::onSelectTruckTab,
                    onSetTruckTrailer = garageVm::onSetTruckTrailer,
                    onAssignDriver = garageVm::onAssignDriver,
                    onSetDispatchPolicy = garageVm::onSetDispatchPolicy,
                    onToggleAutoDispatch = garageVm::onToggleAutoDispatch,
                    onAdjustGovernor = garageVm::onAdjustGovernor,
                    onSetFuelReserve = garageVm::onSetFuelReserve,
                    onSetServiceThreshold = garageVm::onSetServiceThreshold,
                    onSetNightWeatherPolicy = garageVm::onSetNightWeatherPolicy,
                    onInstallUpgrade = garageVm::onInstallUpgrade,
                    onRefuelTruck = garageVm::onRefuelTruck,
                    onServiceTruck = garageVm::onServiceTruck,
                    onDismissNotice = garageVm::onDismissNotice,
                    onExit = { exited = true },
                )
            }
        }

        // Garage lists trucks only, not standalone trailers
        composeRule.onNodeWithTag("garage_assets_list").assertIsDisplayed()
        composeRule.onNodeWithTag("garage_truck_aero_sleeper").assertIsDisplayed()
        composeRule.onNodeWithTag("garage_truck_heavy_hauler").assertIsDisplayed()
        composeRule.onNodeWithTag("garage_trailer_dry_van").assertDoesNotExist()

        // Open truck detail -> pull Dry Van from Company Storage
        composeRule.onNodeWithTag("garage_truck_aero_sleeper").performClick()
        composeRule.onNodeWithTag("garage_truck_workshop_aero_sleeper").assertIsDisplayed()
        composeRule.onNodeWithTag("garage_truck_open_aero_sleeper").performClick()
        composeRule.onNodeWithTag("garage_asset_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("truck_hitch_dry_van").performScrollTo().performClick()
        composeRule.onNodeWithTag("garage_bay_coupled_trailer").assertIsDisplayed()

        // Return to Garage truck list -> row now displays coupled trailer visual
        composeRule.onNodeWithTag("garage_detail_back_button").performClick()
        composeRule.onNodeWithTag("garage_row_coupled_aero_sleeper", useUnmergedTree = true)
            .assertIsDisplayed()

        composeRule.onNodeWithTag("garage_exit_button").performClick()
        assertTrue(exited)
    }

    @Test
    fun `truck dealership configures and delivers tractor while trailer market delivers to storage`() {
        val fakeGarageRepo = FakeGarageRepository()
        val fakeCompanyRepo = FakeCompanyRepository().apply {
            seedCompany("Ironclad Freight", capital = 80_000)
        }
        val garageVm = GarageViewModel(fakeGarageRepo, fakeCompanyRepo)
        val dealerVm = DealershipViewModel(fakeGarageRepo, fakeCompanyRepo)
        var screenIndex by mutableStateOf(0) // 0 = Storage, 1 = Truck Dealership, 2 = Trailer Market

        composeRule.setContent {
            val gState by garageVm.uiState.collectAsStateWithLifecycle()
            val tState by dealerVm.truckState.collectAsStateWithLifecycle()
            val trState by dealerVm.trailerState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                when (screenIndex) {
                    0 -> StorageScreen(
                        uiState = gState,
                        onSelectFilter = garageVm::onSelectStorageFilter,
                        onOpenTrailer = garageVm::onOpenTrailer,
                        onCloseDetail = garageVm::onCloseTrailerDetail,
                        onSelectTrailerTab = garageVm::onSelectTrailerTab,
                        onSetTrailerTruck = garageVm::onSetTrailerTruck,
                        onSetTrailerCargoMode = garageVm::onSetTrailerCargoMode,
                        onSetTrailerTireRule = garageVm::onSetTrailerTireRule,
                        onToggleTrailerAutoPool = garageVm::onToggleTrailerAutoPool,
                        onServiceAndInspectTrailer = garageVm::onServiceAndInspectTrailer,
                        onDismissNotice = garageVm::onDismissNotice,
                        onExit = { screenIndex = 1 },
                    )
                    1 -> TruckDealershipScreen(
                        uiState = tState,
                        onSelectStoreMode = dealerVm::onSelectStoreMode,
                        onSelectRegionFilter = dealerVm::onSelectRegionFilter,
                        onSelectFilter = dealerVm::onSelectTruckFilter,
                        onOpenManufacturer = dealerVm::onOpenManufacturer,
                        onCloseManufacturer = dealerVm::onCloseManufacturer,
                        onOpenListing = dealerVm::onOpenTruckListing,
                        onCloseDetail = dealerVm::onCloseTruckDetail,
                        onSelectEngineOption = dealerVm::onSelectEngineOption,
                        onSelectAxleConfig = dealerVm::onSelectAxleConfig,
                        onSelectRearRatio = dealerVm::onSelectRearRatio,
                        onSelectSleeper = dealerVm::onSelectSleeper,
                        onSelectFuelTank = dealerVm::onSelectFuelTank,
                        onSelectCabling = dealerVm::onSelectCabling,
                        onSelectLivery = dealerVm::onSelectLivery,
                        onSelectFullOption = dealerVm::onSelectFullOption,
                        onResetFactoryStandard = dealerVm::onResetFactoryStandard,
                        onNicknameChanged = dealerVm::onNicknameChanged,
                        onPurchaseConfiguredTruck = dealerVm::onPurchaseConfiguredTruck,
                        onDismissNotice = dealerVm::onDismissTruckNotice,
                        onExit = { screenIndex = 2 },
                    )
                    else -> TrailerMarketScreen(
                        uiState = trState,
                        onSelectFilter = dealerVm::onSelectTrailerFilter,
                        onOpenListing = dealerVm::onOpenTrailerListing,
                        onCloseDetail = dealerVm::onCloseTrailerDetail,
                        onPurchaseTrailer = dealerVm::onPurchaseTrailer,
                        onDismissNotice = dealerVm::onDismissTrailerNotice,
                        onExit = {},
                    )
                }
            }
        }

        // 1. Storage shows owned trailers
        composeRule.onNodeWithTag("storage_trailers_list").assertIsDisplayed()
        composeRule.onNodeWithTag("storage_exit_button").performClick()

        // 2. Manufacturers Store -> filter Europe -> verify Scania maker -> switch All Regions -> open Freightliner -> configure cabling & 320gal tank -> buy Cascadia
        composeRule.onNodeWithTag("manufacturers_store_list").assertIsDisplayed()
        composeRule.onNodeWithTag("dealer_region_europe").performClick()
        composeRule.onNodeWithTag("manufacturer_card_scania").assertIsDisplayed()
        composeRule.onNodeWithTag("dealer_region_all").performClick()
        composeRule.onNodeWithTag("manufacturer_card_freightliner").performClick()

        composeRule.onNodeWithTag("truck_catalog_list").assertIsDisplayed()
        composeRule.onNodeWithTag("truck_listing_freightliner_cascadia_new").performClick()
        composeRule.onNodeWithTag("truck_dealership_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dynamic_truck_visualizer_bay").assertIsDisplayed()
        composeRule.onNodeWithTag("config_cabling_full_telemetry").performScrollTo().performClick()
        composeRule.onNodeWithTag("config_tank_320").performScrollTo().performClick()
        composeRule.onNodeWithTag("truck_config_buy_button").performScrollTo().performClick()

        assertEquals(3, garageVm.uiState.value.trucks.size)
        assertEquals(320, garageVm.uiState.value.trucks.last().baseFuelCapacityGal)
        assertEquals(CablingPackage.FULL_TELEMETRY_HYDRAULIC, garageVm.uiState.value.trucks.last().cablingPackage)

        composeRule.onNodeWithTag("truck_detail_back_button").performClick()
        composeRule.onNodeWithTag("truck_dealership_exit_button").performClick()

        // 3. Separate Trailer Market buys Dry Van ($9,800) directly into Company Storage
        composeRule.onNodeWithTag("trailer_catalog_list").assertIsDisplayed()
        composeRule.onNodeWithTag("trailer_listing_dealer_dry_van_used").performClick()
        composeRule.onNodeWithTag("trailer_buy_button").performScrollTo().performClick()

        assertEquals(3, garageVm.uiState.value.trailers.size)
        assertEquals(80_000 - (33_500 + 2_450 + 1_550) - 9_800, fakeCompanyRepo.current?.capitalDollars)
    }

    @Test
    fun `workshop repairs individual tractor parts and displays locked stage ceilings`() {
        val fakeGarageRepo = FakeGarageRepository()
        val fakeCompanyRepo = FakeCompanyRepository().apply {
            seedCompany("Ironclad Freight", capital = 50_000)
        }
        val garageVm = GarageViewModel(fakeGarageRepo, fakeCompanyRepo)
        var exited = false

        composeRule.setContent {
            val state by garageVm.uiState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                WorkshopScreen(
                    uiState = state,
                    onSelectFilter = garageVm::onSelectWorkshopFilter,
                    onScanFleet = garageVm::onScanWorkshopFleet,
                    onOpenAsset = garageVm::onOpenWorkshopAsset,
                    onCloseAsset = garageVm::onCloseWorkshopAsset,
                    onSelectTab = garageVm::onSelectWorkshopTab,
                    onRepairTruckPart = garageVm::onRepairTruckPart,
                    onRepairTruckZone = garageVm::onRepairTruckZone,
                    onRepairAllTruckParts = garageVm::onServiceTruck,
                    onRefuelTruck = garageVm::onRefuelTruck,
                    onRepaintTruck = garageVm::onRepaintTruck,
                    onRetrofitCabling = garageVm::onRetrofitCabling,
                    onSwapTruckAxle = garageVm::onSwapTruckAxle,
                    onUpgradeFuelTanks = garageVm::onUpgradeFuelTanks,
                    onSwapRearRatio = garageVm::onSwapRearRatio,
                    onAdjustGovernor = garageVm::onAdjustGovernor,
                    onInstallUpgrade = garageVm::onInstallUpgrade,
                    onRepairTrailerPart = garageVm::onRepairTrailerPart,
                    onRepairAllTrailerParts = garageVm::onServiceAndInspectTrailer,
                    onRepaintTrailer = garageVm::onRepaintTrailer,
                    onDismissNotice = garageVm::onDismissNotice,
                    onExit = { exited = true },
                )
            }
        }

        composeRule.onNodeWithTag("workshop_scan_prompt").assertIsDisplayed()
        composeRule.onNodeWithTag("workshop_scan_button").performClick()
        composeRule.onNodeWithTag("workshop_assets_list").assertIsDisplayed()
        composeRule.onNodeWithTag("workshop_asset_truck_heavy_hauler").performClick()
        composeRule.onNodeWithTag("workshop_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dynamic_truck_visualizer_bay").assertIsDisplayed()
        composeRule.onNodeWithTag("visualizer_mode_cutaway").performClick()
        composeRule.onNodeWithTag("visualizer_mode_exterior").performClick()

        // Repair single worn part (Air Brakes & Chambers)
        composeRule.onNodeWithTag("workshop_repair_part_air_brakes").performScrollTo().performClick()
        val peteAfterRepair = garageVm.uiState.value.trucks.first { it.id == "heavy_hauler" }
        assertEquals(100, peteAfterRepair.partHealth(TruckPartType.AIR_BRAKES))

        // Switch to Visuals & Tuning tab -> verify Peterbilt 389 Stage 2 locks Stage 3 Air-Slide 5th Wheel Pro
        composeRule.onNodeWithTag("workshop_tab_1").performClick()
        composeRule.onNodeWithTag("workshop_upgrade_heavy_fifth_locked").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("workshop_detail_back_button").performClick()
        composeRule.onNodeWithTag("workshop_exit_button").performClick()
        assertTrue(exited)
    }

    @Test
    fun `fuel terminal orders diesel and oil to HQ tank and pumps into fleet with real burn`() {
        val fakeGarageRepo = FakeGarageRepository()
        val fakeCompanyRepo = FakeCompanyRepository().apply {
            seedCompany("Ironclad Freight", capital = 50_000)
        }
        val garageVm = GarageViewModel(fakeGarageRepo, fakeCompanyRepo)
        var screenMode by mutableStateOf(0) // 0 = Terminal, 1 = HQ Fuel Storage

        composeRule.setContent {
            val gState by garageVm.uiState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                if (screenMode == 0) {
                    FuelTerminalScreen(
                        uiState = gState,
                        onOrderFuel = garageVm::onOrderFuelFromTerminal,
                        onRefreshMarketQuote = garageVm::onRefreshFuelMarketQuote,
                        onOpenHqFuelStorage = { screenMode = 1 },
                        onDismissNotice = garageVm::onDismissNotice,
                        onExit = {},
                    )
                } else {
                    FuelStorageScreen(
                        uiState = gState,
                        onSelectTab = garageVm::onSelectFuelStorageTab,
                        onRefuelTruck = garageVm::onRefuelTruck,
                        onRefuelAllFromHqTank = garageVm::onRefuelAllFromHqTank,
                        onTopUpTruckOil = garageVm::onTopUpTruckOil,
                        onUpgradeDieselTank = garageVm::onUpgradeHqDieselTank,
                        onUpgradeOilTank = garageVm::onUpgradeHqOilTank,
                        onRunDynamicFuelTrip = garageVm::onRunDynamicFuelTrip,
                        onOpenFuelTerminal = { screenMode = 0 },
                        onDismissNotice = garageVm::onDismissNotice,
                        onExit = {},
                    )
                }
            }
        }

        val startingTankGal = garageVm.uiState.value.fuelStorage.dieselGallons
        val startingOilQt = garageVm.uiState.value.fuelStorage.oilQuarts

        composeRule.onNodeWithTag("fuel_terminal_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("terminal_order_submit_button").performScrollTo().performClick()

        val afterOrderStorage = garageVm.uiState.value.fuelStorage
        assertTrue(afterOrderStorage.dieselGallons > startingTankGal)
        assertTrue(afterOrderStorage.oilQuarts > startingOilQt)
        assertTrue((fakeCompanyRepo.current?.capitalDollars ?: 50_000) < 50_000)

        // Switch to HQ Fuel Storage & pump TRK-01 from HQ tank
        composeRule.onNodeWithTag("open_hq_tank_from_terminal_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("fuel_storage_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("fuel_storage_tank_canvas").assertIsDisplayed()

        composeRule.onNodeWithTag("fuel_all_from_tank_button").performClick()
        val fueledAero = garageVm.uiState.value.trucks.first { it.id == "aero_sleeper" }
        assertEquals(100, fueledAero.fuelPercent)
        assertTrue(garageVm.uiState.value.fuelStorage.dieselGallons < afterOrderStorage.dieselGallons)

        // Switch to Burn & Trips simulator and run a 250 mi dynamic fuel burn
        composeRule.onNodeWithTag("fuel_storage_tab_2").performClick()
        composeRule.onNodeWithTag("sim_trip_250_aero_sleeper").performScrollTo().performClick()
        val afterTripAero = garageVm.uiState.value.trucks.first { it.id == "aero_sleeper" }
        assertTrue(afterTripAero.fuelGallons < fueledAero.fuelGallons)
        assertTrue(afterTripAero.oilQuarts < fueledAero.oilQuarts)
        assertEquals(fueledAero.odometerMiles + 250, afterTripAero.odometerMiles)
    }
    @Test
    fun `city hall screen unlocks authority permit and updates compliance`() {
        val companyRepo = FakeCompanyRepository().apply { seedCompany("Metro Freight", 50_000) }
        val garageRepo = FakeGarageRepository()
        val cityHallRepo = FakeCityHallRepository()
        val cityHallVm = CityHallViewModel(
            cityHallRepository = cityHallRepo,
            garageRepository = garageRepo,
            companyRepository = companyRepo,
        )

        composeRule.setContent {
            val state by cityHallVm.uiState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                CityHallScreen(
                    uiState = state,
                    onSelectTab = cityHallVm::onSelectTab,
                    onUpgradeAuthority = cityHallVm::onUpgradeAuthority,
                    onPurchasePermit = cityHallVm::onPurchasePermit,
                    onPurchaseZoning = cityHallVm::onPurchaseZoning,
                    onPayTaxes = cityHallVm::onPayTaxes,
                    onRequestComplianceAudit = cityHallVm::onRequestComplianceAudit,
                    onClaimTender = cityHallVm::onClaimMunicipalTender,
                    onRefreshTenders = cityHallVm::onRefreshTenders,
                    onDismissNotice = cityHallVm::onDismissNotice,
                    onExit = {},
                )
            }
        }

        composeRule.onNodeWithTag("city_hall_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("upgrade_authority_regional").performClick()
        composeRule.onNodeWithTag("city_hall_notice").assertIsDisplayed()

        composeRule.onNodeWithTag("city_hall_tab_compliance").performClick()
        composeRule.onNodeWithTag("city_hall_safety_card").assertIsDisplayed()
        composeRule.onNodeWithTag("city_hall_audit_button").performClick()

        composeRule.onNodeWithTag("city_hall_tab_zoning").performClick()
        composeRule.onNodeWithTag("city_hall_zoning_list").assertIsDisplayed()
    }

    @Test
    fun `bank screen switches between two banks borrows loan deposits and logs ledger`() {
        val companyRepo = FakeCompanyRepository().apply { seedCompany("Metro Freight", 50_000) }
        val garageRepo = FakeGarageRepository()
        val cityHallRepo = FakeCityHallRepository()
        val bankRepo = FakeBankRepository()
        val bankVm = BankViewModel(
            bankRepository = bankRepo,
            companyRepository = companyRepo,
            garageRepository = garageRepo,
            cityHallRepository = cityHallRepo,
        )

        composeRule.setContent {
            val state by bankVm.uiState.collectAsStateWithLifecycle()
            HighwayTruckerTheme {
                BankScreen(
                    uiState = state,
                    onSelectBank = bankVm::onSelectBank,
                    onSelectTab = bankVm::onSelectTab,
                    onApplyLoan = bankVm::onApplyForLoan,
                    onPayInstallment = bankVm::onPayInstallment,
                    onPayoffLoan = bankVm::onPayoffLoan,
                    onDeposit = bankVm::onDepositToBank,
                    onDepositCustom = bankVm::onDepositCustomAmount,
                    onWithdrawCustom = bankVm::onWithdrawCustomAmount,
                    onWithdrawSavings = bankVm::onWithdrawSavings,
                    onCollectYield = bankVm::onCollectTreasuryYield,
                    onDismissNotice = bankVm::onDismissNotice,
                    onExit = {},
                )
            }
        }

        composeRule.onNodeWithTag("bank_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("bank_selector_metro_commercial").assertIsDisplayed()
        composeRule.onNodeWithTag("bank_selector_continental_trust").assertIsDisplayed()

        composeRule.onNodeWithTag("apply_loan_mcb_working_capital").performClick()
        composeRule.onNodeWithTag("bank_notice").assertIsDisplayed()

        composeRule.onNodeWithTag("bank_tab_treasury").performClick()
        composeRule.onNodeWithTag("deposit_button_reserve_5k").performClick()

        composeRule.onNodeWithTag("bank_tab_ledger").performClick()
        composeRule.onNodeWithTag("bank_ledger_list").assertIsDisplayed()

        composeRule.onNodeWithTag("bank_selector_continental_trust").performClick()
        composeRule.onNodeWithTag("bank_ledger_empty").assertIsDisplayed()
    }
}

private class FakeBankRepository : BankRepository {
    private val state = MutableStateFlow(PersistedBankState())
    override val bankState: Flow<PersistedBankState> = state

    override suspend fun addLoan(loan: ActiveBankLoan, transaction: BankTransaction) {
        state.value = state.value.copy(
            activeLoans = state.value.activeLoans + loan,
            transactions = listOf(transaction) + state.value.transactions,
        )
    }

    override suspend fun recordLoanPayment(
        loanId: String,
        paymentAmountDollars: Int,
        isFullPayoff: Boolean,
        transaction: BankTransaction,
    ) {
        val updated = state.value.activeLoans.mapNotNull { loan ->
            if (loan.id != loanId) loan
            else if (isFullPayoff || loan.remainingDollars <= paymentAmountDollars) null
            else loan.copy(remainingDollars = loan.remainingDollars - paymentAmountDollars)
        }
        state.value = state.value.copy(
            activeLoans = updated,
            transactions = listOf(transaction) + state.value.transactions,
        )
    }

    override suspend fun adjustSavings(
        bank: PartnerBank,
        deltaDollars: Int,
        transaction: BankTransaction,
    ) {
        state.value = when (bank) {
            PartnerBank.METRO_COMMERCIAL -> state.value.copy(
                metroSavingsDollars = (state.value.metroSavingsDollars + deltaDollars).coerceAtLeast(0),
                transactions = listOf(transaction) + state.value.transactions,
            )
            PartnerBank.CONTINENTAL_TRUST -> state.value.copy(
                continentalSavingsDollars = (state.value.continentalSavingsDollars + deltaDollars).coerceAtLeast(0),
                transactions = listOf(transaction) + state.value.transactions,
            )
        }
    }

    override suspend fun clearBankState() {
        state.value = PersistedBankState()
    }
}

private class FakeCityHallRepository : CityHallRepository {
    private val state = MutableStateFlow(PersistedCityHallState())
    override val cityHallState: Flow<PersistedCityHallState> = state

    override suspend fun setAuthorityTier(tier: OperatingAuthorityTier) {
        state.value = state.value.copy(authorityTier = tier)
    }

    override suspend fun unlockPermit(permit: CityPermitType) {
        state.value = state.value.copy(unlockedPermits = state.value.unlockedPermits + permit)
    }

    override suspend fun unlockZoning(zoning: ZoningPermitType) {
        state.value = state.value.copy(unlockedZoning = state.value.unlockedZoning + zoning)
    }

    override suspend fun markTenderClaimed(tenderId: String) {
        state.value = state.value.copy(claimedTenders = state.value.claimedTenders + tenderId)
    }

    override suspend fun recordTaxesPaid(day: Int) {
        state.value = state.value.copy(lastTaxPaidDay = day)
    }

    override suspend fun setAuditResult(verified: Boolean, penaltyCleared: Boolean) {
        state.value = state.value.copy(auditVerified = verified)
    }

    override suspend fun clearCityHall() {
        state.value = PersistedCityHallState()
    }
}

private class FakeCompanyRepository : CompanyRepository {
    private val state = MutableStateFlow<CompanyProfile?>(null)
    val current: CompanyProfile? get() = state.value

    override val activeCompany: Flow<CompanyProfile?> = state

    fun seedCompany(name: String, capital: Int) {
        state.value = CompanyProfile(
            name = name,
            initials = DataStoreCompanyRepository.computeCompanyInitials(name),
            capitalDollars = capital,
            rigCount = 2,
        )
    }

    override suspend fun createCompany(rawName: String): CompanyProfile {
        val normalized = DataStoreCompanyRepository.normalizeCompanyName(rawName)
        val profile = CompanyProfile(
            name = normalized,
            initials = DataStoreCompanyRepository.computeCompanyInitials(normalized),
            rigCount = 2,
        )
        state.value = profile
        return profile
    }

    override suspend fun spendCapital(amountDollars: Int): Boolean =
        purchaseAsset(costDollars = amountDollars, rigDelta = 0)

    override suspend fun creditCapital(amountDollars: Int) {
        if (amountDollars <= 0) return
        val profile = state.value ?: return
        state.value = profile.copy(capitalDollars = profile.capitalDollars + amountDollars)
    }

    override suspend fun purchaseAsset(costDollars: Int, rigDelta: Int): Boolean {
        val profile = state.value ?: return false
        if (profile.capitalDollars < costDollars) return false
        state.value = profile.copy(
            capitalDollars = profile.capitalDollars - costDollars,
            rigCount = (profile.rigCount + rigDelta).coerceAtLeast(1),
        )
        return true
    }

    override suspend fun clearCompany() {
        state.value = null
    }
}

private class FakeGarageRepository : GarageRepository {
    private val state = MutableStateFlow(PersistedGarageState())

    override val garageState: Flow<PersistedGarageState> = state

    override suspend fun saveTrucks(trucks: List<GarageTruck>) {
        state.value = state.value.copy(trucks = trucks)
    }

    override suspend fun saveTrailers(trailers: List<GarageTrailer>) {
        state.value = state.value.copy(trailers = trailers)
    }

    override suspend fun saveFuelStorage(fuelStorage: com.example.ui.fuel.FuelStorageState) {
        state.value = state.value.copy(fuelStorage = fuelStorage)
    }

    override suspend fun saveFleetAndFuel(
        trucks: List<GarageTruck>,
        fuelStorage: com.example.ui.fuel.FuelStorageState,
    ) {
        state.value = state.value.copy(trucks = trucks, fuelStorage = fuelStorage)
    }

    override suspend fun addPurchasedTruck(truck: GarageTruck) {
        state.value = state.value.copy(trucks = state.value.trucks + truck)
    }

    override suspend fun addPurchasedTrailer(trailer: GarageTrailer) {
        state.value = state.value.copy(trailers = state.value.trailers + trailer)
    }
}

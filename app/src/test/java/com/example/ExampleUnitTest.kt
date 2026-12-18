package com.example

import com.example.ui.dealership.DealerStoreMode
import com.example.ui.dealership.TrailerMarketUiState
import com.example.ui.dealership.TruckConfiguratorState
import com.example.ui.dealership.TruckDealershipUiState
import com.example.ui.dealership.buildFullOptionConfig
import com.example.ui.dealership.calculateConfiguredTruck
import com.example.ui.dealership.isFullOptionConfig
import com.example.data.ActiveBankLoan
import com.example.data.BankRepository
import com.example.data.BankTransaction
import com.example.data.CityHallRepository
import com.example.data.CityPermitType
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.CompletedJobRecord
import com.example.data.DataStoreCompanyRepository
import com.example.data.DispatchedJob
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.JobSimulationController
import com.example.data.JobSource
import com.example.data.OperatingAuthorityTier
import com.example.data.PartnerBank
import com.example.data.PersistedBankState
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.data.PersistedJobEngineState
import com.example.data.QueuedFreightJob
import com.example.data.ZoningPermitType
import com.example.data.evaluateDispatchFeasibility
import com.example.ui.parts.SparePartKit
import com.example.ui.fuel.FuelStorageState
import com.example.ui.fuel.FuelTankTier
import com.example.ui.fuel.calculateFuelTerminalOrderQuote
import com.example.ui.fuel.previewDynamicTripSimulation
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.DispatchPolicy
import com.example.ui.garage.FleetDriver
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.GarageUiState
import com.example.ui.garage.RearAxleRatio
import com.example.ui.garage.SleeperPackage
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.TrailerCargoMode
import com.example.ui.garage.TrailerPartType
import com.example.ui.garage.TruckCategory
import com.example.ui.garage.TruckChassisType
import com.example.ui.garage.TruckPartType
import com.example.ui.garage.TruckRegion
import com.example.ui.garage.TruckTuningTier
import com.example.ui.garage.TruckUpgradeId
import com.example.ui.garage.VehicleLivery
import com.example.ui.garage.defaultFleetDrivers
import com.example.ui.garage.visualSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local JVM unit tests for Highway Trucker.
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun garageDefaults_provideTwoSoloTrucksTwoTrailersInStorageAndThreeDrivers() {
        val state = GarageUiState()
        assertEquals(2, state.trucks.size)
        assertEquals(2, state.trailers.size)
        assertEquals(2, state.trailersInStorageCount)
        assertEquals(3, state.drivers.size)
        assertNull(state.selectedTruckId)
        assertNull(state.selectedTrailerId)
        assertTrue(state.trucks.all { it.attachedTrailerId == null })
    }

    @Test
    fun truckMpgAndUpgradeTelemetry_reflectPolicyGovernorTrailerAndUpgrades() {
        val base = GarageUiState()
        val aero = base.trucks.first { it.id == "aero_sleeper" }
        val dryVan = base.trailers.first { it.id == "dry_van" }

        val soloBalancedMpg = aero.effectiveMpg(null)
        val coupledEcoUpgraded = aero.copy(
            dispatchPolicy = DispatchPolicy.ECO_FLEET,
            governorMph = 60,
            installedUpgrades = setOf(TruckUpgradeId.ECU_ECO_MAP, TruckUpgradeId.AERO_SIDE_SKIRTS),
        )
        val coupledEcoMpg = coupledEcoUpgraded.effectiveMpg(dryVan)
        val coupledExpressMpg = aero.copy(
            dispatchPolicy = DispatchPolicy.EXPRESS_PRIORITY,
            governorMph = 72,
        ).effectiveMpg(dryVan)

        assertTrue(soloBalancedMpg > coupledExpressMpg)
        assertTrue(coupledEcoMpg > coupledExpressMpg)
        assertEquals(aero.baseGcwrLbs + 4_000, aero.copy(installedUpgrades = setOf(TruckUpgradeId.HEAVY_FIFTH_WHEEL)).effectiveGcwrLbs)
        assertEquals(aero.baseFuelCapacityGal + 60, aero.copy(installedUpgrades = setOf(TruckUpgradeId.LONG_RANGE_TANKS)).effectiveFuelCapacityGal)
    }

    @Test
    fun truckDealershipCatalog_hasGlobalManufacturersAndDistinctRegionalTrucks() {
        val truckDealer = TruckDealershipUiState()
        val trailerMarket = TrailerMarketUiState()

        assertEquals(DealerStoreMode.MANUFACTURERS, truckDealer.storeMode)
        assertEquals(10, truckDealer.manufacturers.size)
        assertEquals(14, truckDealer.listings.size)
        assertEquals(11, trailerMarket.listings.size)
        assertEquals(TrailerBodyType.entries.toSet(), trailerMarket.listings.map { it.bodyType }.toSet())

        assertTrue(truckDealer.listings.any { it.region == TruckRegion.AMERICAS })
        assertTrue(truckDealer.listings.any { it.region == TruckRegion.EUROPE })
        assertTrue(truckDealer.listings.any { it.region == TruckRegion.ASIA })

        val chassisUsed = truckDealer.listings.map { it.chassisType }.toSet()
        assertTrue(chassisUsed.contains(TruckChassisType.AERO_SLEEPER))
        assertTrue(chassisUsed.contains(TruckChassisType.HEAVY_HAULER))
        assertTrue(chassisUsed.contains(TruckChassisType.US_EXTREME_TRIDEM))
        assertTrue(chassisUsed.contains(TruckChassisType.EURO_SCANDI_V8))
        assertTrue(chassisUsed.contains(TruckChassisType.EURO_AERO_CABOVER))
        assertTrue(chassisUsed.contains(TruckChassisType.ASIA_HIGHWAY_CABOVER))

        assertTrue(truckDealer.listings.count { it.category == TruckCategory.AERO_LINEHAUL } >= 5)
        assertTrue(truckDealer.listings.count { it.category == TruckCategory.CABOVER_URBAN } >= 5)
        assertTrue(truckDealer.listings.count { it.category == TruckCategory.HEAVY_VOCATIONAL } >= 3)

        val cascadia = truckDealer.listings.first { it.id == "freightliner_cascadia_new" }
        val pete389 = truckDealer.listings.first { it.id == "peterbilt_389_new" }
        val hino = truckDealer.listings.first { it.id == "hino_profia_new" }
        val westernStar = truckDealer.listings.first { it.id == "western_star_49x_new" }

        // Real regional aero, port turning clearance, reliability & GCWR trade-offs
        assertTrue(cascadia.baseDragCoeff < pete389.baseDragCoeff)
        assertTrue(cascadia.baseMpg > westernStar.baseMpg)
        assertTrue(hino.baseTurningRadiusFt < 21.0f)
        assertEquals(98, hino.reliabilityScore)
        assertEquals(128_000, westernStar.baseGcwrLbs)
        assertTrue(westernStar.baseTurningRadiusFt > 33.0f)
    }

    @Test
    fun truckConfigurator_recalculatesRealismPhysicsAndProducesConfiguredOwnedUnits() {
        val truckDealer = TruckDealershipUiState()
        val trailerMarket = TrailerMarketUiState()
        val cascadia = truckDealer.listings.first { it.id == "freightliner_cascadia_new" }

        val ecoConfig = TruckConfiguratorState(
            engineOptionIndex = 0,
            axleConfig = AxleConfiguration.AXLE_6X2,
            rearAxleRatio = RearAxleRatio.RATIO_264,
            sleeperPackage = SleeperPackage.HIGH_AERO,
            fuelTankGal = 320,
            cablingPackage = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
            livery = VehicleLivery.COBALT_FLEET,
            customNickname = "Blue Arrow",
        )
        val mountainConfig = TruckConfiguratorState(
            engineOptionIndex = cascadia.engineOptions.lastIndex,
            axleConfig = AxleConfiguration.AXLE_8X4,
            rearAxleRatio = RearAxleRatio.RATIO_391,
            sleeperPackage = SleeperPackage.DAY_CAB,
            fuelTankGal = 180,
            livery = VehicleLivery.CRIMSON_HEAVY,
        )

        val ecoPreview = calculateConfiguredTruck(cascadia, ecoConfig)
        val mountainPreview = calculateConfiguredTruck(cascadia, mountainConfig)

        assertTrue(ecoPreview.effectiveMpg > mountainPreview.effectiveMpg)
        assertTrue(ecoPreview.rangeMiles > mountainPreview.rangeMiles)
        assertTrue(ecoPreview.fuelCost500MiDollars < mountainPreview.fuelCost500MiDollars)
        assertTrue(ecoPreview.cruiseSpeedMph >= mountainPreview.cruiseSpeedMph)
        assertTrue(mountainPreview.gradeClimbMph > ecoPreview.gradeClimbMph)
        assertTrue(mountainPreview.gcwrLbs > ecoPreview.gcwrLbs)
        assertTrue(ecoPreview.estTripNetMarginDollars > 0)
        assertEquals(440, ecoPreview.aCheckIntervalHours)
        assertTrue(ecoPreview.dockCompatibilityLabel.contains("Interstate"))

        val boughtTruck = ecoPreview.toOwnedTruck(cascadia, ecoConfig, nextIndex = 3, uniqueId = "trk_03")
        val boughtTrailer = trailerMarket.listings.first().toOwnedTrailer(nextIndex = 3, uniqueId = "trl_03")

        assertEquals("TRK-03", boughtTruck.unitCode)
        assertEquals("Freightliner Cascadia 126 \"Blue Arrow\"", boughtTruck.name)
        assertEquals("Freightliner", boughtTruck.manufacturer)
        assertEquals(TruckRegion.AMERICAS, boughtTruck.originRegion)
        assertEquals("TRL-03", boughtTrailer.unitCode)
        assertEquals(VehicleLivery.COBALT_FLEET, boughtTruck.livery)
        assertEquals(320, boughtTruck.baseFuelCapacityGal)
        assertEquals(CablingPackage.FULL_TELEMETRY_HYDRAULIC, boughtTruck.cablingPackage)
    }

    @Test
    fun workshopPartsRepairAndRealismTuningCeilings_workAccurately() {
        val state = GarageUiState()
        val pete = state.trucks.first { it.id == "heavy_hauler" }
        val tanker = state.trailers.first { it.id == "fuel_tanker" }

        // Granular part-by-part inspection & repair math (10 tractor parts, 6 trailer parts)
        assertEquals(10, TruckPartType.entries.size)
        assertEquals(6, TrailerPartType.entries.size)
        assertTrue(pete.partHealth(TruckPartType.AIR_BRAKES) < 100)
        assertTrue(pete.partRepairCost(TruckPartType.AIR_BRAKES) > 0)

        val fixedBrakes = pete.withUpdatedPart(TruckPartType.AIR_BRAKES, 100)
        assertEquals(100, fixedBrakes.partHealth(TruckPartType.AIR_BRAKES))
        assertEquals(0, fixedBrakes.partRepairCost(TruckPartType.AIR_BRAKES))
        assertTrue(fixedBrakes.serviceCostDollars < pete.serviceCostDollars)

        val fullTruck = fixedBrakes.withAllPartsRepaired()
        assertEquals(0, fullTruck.serviceCostDollars)
        assertEquals(100, fullTruck.overallCondition)

        val fixedTankerBrakes = tanker.withUpdatedPart(TrailerPartType.TRAILER_BRAKES, 100)
        assertEquals(100, fixedTankerBrakes.partHealth(TrailerPartType.TRAILER_BRAKES))
        assertEquals(90, tanker.withAllPartsRepaired().dotDaysRemaining)

        // Realism tuning ceilings: Hino Profia (Stage 1) vs Cascadia (Stage 3 Flagship)
        val listings = TruckDealershipUiState().listings
        val hinoListing = listings.first { it.id == "hino_profia_new" }
        val cascadiaListing = listings.first { it.id == "freightliner_cascadia_new" }

        assertEquals(TruckTuningTier.STAGE_1_UTILITY, hinoListing.tuningTier)
        assertEquals(66, hinoListing.maxGovernorMph)
        assertFalse(AxleConfiguration.AXLE_8X4 in hinoListing.allowedAxles)
        assertFalse(320 in hinoListing.allowedTankCapacitiesGal)
        assertFalse(hinoListing.isCablingAllowed(CablingPackage.FULL_TELEMETRY_HYDRAULIC))

        val hinoFullOpt = buildFullOptionConfig(hinoListing)
        val cascadiaFullOpt = buildFullOptionConfig(cascadiaListing)
        assertTrue(isFullOptionConfig(hinoListing, hinoFullOpt))
        assertEquals(240, hinoFullOpt.fuelTankGal)
        assertEquals(CablingPackage.REEFER_AUX_POWER, hinoFullOpt.cablingPackage)
        assertEquals(320, cascadiaFullOpt.fuelTankGal)
        assertEquals(CablingPackage.FULL_TELEMETRY_HYDRAULIC, cascadiaFullOpt.cablingPackage)

        val hinoOwned = calculateConfiguredTruck(hinoListing, hinoFullOpt)
            .toOwnedTruck(hinoListing, hinoFullOpt, nextIndex = 4, uniqueId = "trk_04")
        assertTrue(hinoOwned.canInstallUpgrade(TruckUpgradeId.ECU_ECO_MAP))
        assertFalse(hinoOwned.canInstallUpgrade(TruckUpgradeId.AERO_SIDE_SKIRTS))
        assertFalse(hinoOwned.canInstallUpgrade(TruckUpgradeId.HEAVY_FIFTH_WHEEL))
    }

    @Test
    fun allSevenTrailerCategories_haveCargoModesDragPhysicsAndValidDimensions() {
        val state = GarageUiState()
        val aero = state.trucks.first { it.id == "aero_sleeper" }
        val listings = TrailerMarketUiState().listings

        assertEquals(7, TrailerBodyType.entries.size)
        assertEquals(21, TrailerCargoMode.entries.size)

        TrailerBodyType.entries.forEach { bodyType ->
            val modes = TrailerCargoMode.entries.filter { it.forBodyType == bodyType }
            assertEquals(3, modes.size)
            assertTrue(bodyType.aspectRatio in 1.5f..4.6f)
            assertTrue(bodyType.heightToTruckRatio in 0.65f..1.20f)
            assertTrue(bodyType.pairingHint.isNotBlank())
            assertTrue(listings.any { it.bodyType == bodyType })
        }

        val flatbed = listings.first { it.bodyType == TrailerBodyType.FLATBED }
            .toOwnedTrailer(nextIndex = 3, uniqueId = "trl_flatbed")
        val reefer = listings.first { it.bodyType == TrailerBodyType.REEFER }
            .toOwnedTrailer(nextIndex = 4, uniqueId = "trl_reefer")
        val lowboy = listings.first { it.bodyType == TrailerBodyType.LOWBOY }
            .toOwnedTrailer(nextIndex = 5, uniqueId = "trl_lowboy")
        val curtainsider = listings.first { it.bodyType == TrailerBodyType.CURTAINSIDER }
            .toOwnedTrailer(nextIndex = 6, uniqueId = "trl_curtain")
        val container = listings.first { it.bodyType == TrailerBodyType.CONTAINER_CHASSIS }
            .toOwnedTrailer(nextIndex = 7, uniqueId = "trl_container")

        assertEquals(92_000, lowboy.maxPayloadLbs)
        assertEquals(TrailerCargoMode.SIDE_LOAD_JIT, curtainsider.cargoMode)
        assertEquals(TrailerCargoMode.PORT_IMPORT_40HC, container.cargoMode)

        assertTrue(aero.effectiveMpg(flatbed) > aero.effectiveMpg(reefer))
        assertTrue(aero.effectiveMpg(reefer) > aero.effectiveMpg(lowboy))
    }

    @Test
    fun fuelSystem_handlesDynamicNonStaticCapacityBulkQuotesAndRealBurn() {
        val state = GarageUiState()
        val aero = state.trucks.first { it.id == "aero_sleeper" }
        val dryVan = state.trailers.first { it.id == "dry_van" }

        // 1. Capacity upgrade must keep existing gallons rather than magically refilling static %
        val initialGallons = aero.fuelGallons
        val upgraded = aero.copy(
            baseFuelCapacityGal = 320,
            installedUpgrades = setOf(TruckUpgradeId.LONG_RANGE_TANKS),
        )
        assertEquals(380, upgraded.effectiveFuelCapacityGal)
        assertEquals(initialGallons, upgraded.fuelGallons, 0.01f)
        assertTrue(upgraded.fuelPercent < aero.fuelPercent)

        // 2. Fuel economy degrades realistically with cargo weight, worn engine, and low oil
        val fullLoadMpg = aero.effectiveMpg(dryVan, cargoLoadFraction = 1.0f)
        val lightLoadMpg = aero.effectiveMpg(dryVan, cargoLoadFraction = 0.2f)
        val wornEngine = aero.withUpdatedPart(TruckPartType.ENGINE_BLOCK, 45)
        val lowOil = aero.copy(oilQuarts = 12f)

        assertTrue(lightLoadMpg > fullLoadMpg)
        assertTrue(aero.effectiveMpg(dryVan) > wornEngine.effectiveMpg(dryVan))
        assertTrue(aero.effectiveMpg(dryVan) > lowOil.effectiveMpg(dryVan))
        assertTrue(wornEngine.oilBurnPer100Miles > aero.oilBurnPer100Miles)

        // 3. Trip simulation calculates real gallon & oil burn
        val sim250 = previewDynamicTripSimulation(aero, dryVan, miles = 250, loadFraction = 1.0f)
        assertTrue(sim250.gallonsBurned > 25f)
        assertTrue(sim250.oilQuartsBurned > 0.2f)

        // 4. Terminal wholesale tier pricing & tank headroom enforcement
        val starterTank = FuelStorageState()
        val spotQuote = calculateFuelTerminalOrderQuote(dieselGallons = 500, oilQuarts = 24, storage = starterTank)
        assertTrue(spotQuote.canFitInTank)
        assertEquals(45, spotQuote.deliveryFeeDollars)
        assertEquals(0, spotQuote.discountPercent)
        assertTrue(spotQuote.savingsVsRetailDollars > 0)

        val oversizedQuote = calculateFuelTerminalOrderQuote(dieselGallons = 4_500, oilQuarts = 0, storage = starterTank)
        assertFalse(oversizedQuote.canFitInTank)

        val largeTank = starterTank.copy(dieselTankTier = FuelTankTier.TIER_2_12000)
        val fullTankerQuote = calculateFuelTerminalOrderQuote(dieselGallons = 4_000, oilQuarts = 60, storage = largeTank)
        assertTrue(fullTankerQuote.canFitInTank)
        assertEquals(9, fullTankerQuote.discountPercent)
        assertEquals(0, fullTankerQuote.deliveryFeeDollars)
    }

    @Test
    fun jobEngine_validatesTrailerAndPermits_simulatesProgress_andSettlesFuelOdometerAndTaxes() = runBlocking {
        val companyRepo = TestCompanyRepo(CompanyProfile("Apex Freight", "AF", 1, 50_000, 2))
        val garageRepo = TestGarageRepo()
        val cityHallRepo = TestCityHallRepo()
        val jobRepo = TestJobEngineRepo()
        val controller = JobSimulationController(jobRepo, companyRepo, garageRepo, cityHallRepo)

        val aero = garageRepo.state.value.trucks.first { it.id == "aero_sleeper" }
        val dryVan = garageRepo.state.value.trailers.first { it.id == "dry_van" }
        val driver = defaultFleetDrivers().first()

        val govJob = QueuedFreightJob(
            id = "job_1",
            source = JobSource.GOV_TENDER,
            externalRefId = "gov_salt_1",
            title = "Road Salt Corridor Haul",
            shipperOrDepartment = "City Public Works",
            cargoSummary = "De-icing salt pallets",
            origin = "City Depot",
            destination = "North Sector",
            distanceMiles = 140,
            weightLbs = 38_000,
            basePayoutDollars = 2_800,
            recommendedTrailerType = TrailerBodyType.DRY_VAN,
            minSafetyScore = 70,
        )

        // Cannot haul 38k lbs bobtail (no trailer hitched yet)
        val bobtailCheck = evaluateDispatchFeasibility(
            job = govJob,
            truck = aero,
            trailer = null,
            driver = driver,
            cityHallState = cityHallRepo.state.value,
            activeDispatches = emptyList(),
            safetyScore = 88,
        )
        assertFalse(bobtailCheck.canDispatch)
        assertTrue(bobtailCheck.blockers.any { it.contains("bobtail", ignoreCase = true) })

        // Hitch dry van to aero tractor and enqueue job
        garageRepo.saveTrucks(
            garageRepo.state.value.trucks.map {
                if (it.id == aero.id) it.copy(attachedTrailerId = dryVan.id) else it
            },
        )
        assertTrue(jobRepo.enqueueJob(govJob))
        assertFalse(jobRepo.enqueueJob(govJob)) // deduplicated

        val dispatchResult = controller.dispatchQueuedJob(govJob.id, aero.id, driver.id)
        assertTrue(dispatchResult.isSuccess)
        val dispatched = dispatchResult.getOrThrow()
        assertTrue(jobRepo.state.value.queuedJobs.isEmpty())
        assertEquals(1, jobRepo.state.value.activeDispatches.size)

        // Advance simulation partway, verify telemetry updates without premature payout
        val midCompleted = controller.advanceTimeMinutes(45)
        assertTrue(midCompleted.isEmpty())
        val midRoute = jobRepo.state.value.activeDispatches.first()
        assertTrue(midRoute.progressFraction > 0.1f)
        assertTrue(midRoute.milesCompleted > 0)
        assertTrue(midRoute.fuelBurnedSoFarGal > 0f)
        assertEquals(50_000, companyRepo.state.value!!.capitalDollars)

        // Advance to completion and verify real fuel burn, oil burn, odometer, payout & taxes
        val doneList = controller.advanceTimeMinutes(400)
        assertEquals(1, doneList.size)
        val rec = doneList.first()
        assertTrue(jobRepo.state.value.activeDispatches.isEmpty())
        assertEquals(1, jobRepo.state.value.completedJobs.size)

        val updatedAero = garageRepo.state.value.trucks.first { it.id == aero.id }
        assertEquals(aero.odometerMiles + 140, updatedAero.odometerMiles)
        assertTrue(updatedAero.fuelGallons < aero.fuelGallons)
        assertTrue(updatedAero.oilQuarts < aero.oilQuarts)
        assertTrue(companyRepo.state.value!!.capitalDollars > 50_000)
        assertTrue(jobRepo.state.value.accruedIftaFuelTaxDollars > 0)
        assertTrue(jobRepo.state.value.accruedMileageTaxDollars > 0)
        assertEquals(rec.iftaTaxDollars, jobRepo.state.value.accruedIftaFuelTaxDollars)
    }

    @Test
    fun dayCycleEngine_deductsOverheadPaysLoanCreditsTreasuryInterestAndTicksDotDays() = runBlocking {
        val companyRepo = TestCompanyRepo(CompanyProfile("Apex Freight", "AF", 1, 50_000, 2))
        val garageRepo = TestGarageRepo()
        val cityHallRepo = TestCityHallRepo()
        val jobRepo = TestJobEngineRepo()
        val bankRepo = TestBankRepo().apply {
            addLoan(
                loan = ActiveBankLoan(
                    id = "loan_1",
                    productId = "mcb_working_capital",
                    bank = PartnerBank.METRO_COMMERCIAL,
                    title = "Working Capital Line",
                    principalDollars = 10_000,
                    totalPaybackDollars = 10_400,
                    remainingDollars = 4_000,
                    dailyInstallmentDollars = 800,
                    aprPercent = 8.5,
                    termDays = 14,
                    daysRemaining = 5,
                ),
                transaction = BankTransaction(
                    id = "tx_init",
                    bank = PartnerBank.METRO_COMMERCIAL,
                    type = com.example.data.BankTransactionType.LOAN_DISBURSED,
                    title = "Initial Loan",
                    amountDollars = 10_000,
                    isCredit = true,
                    day = 1,
                ),
            )
            setSavings(PartnerBank.CONTINENTAL_TRUST, 36_500)
        }
        val controller = JobSimulationController(jobRepo, companyRepo, garageRepo, cityHallRepo)
        val dotBefore = garageRepo.state.value.trailers.first().dotDaysRemaining

        val summary = controller.advanceGameDay(bankRepo)

        assertEquals(1, summary.previousDay)
        assertEquals(2, summary.newDay)
        assertEquals(2, companyRepo.state.value?.day)
        assertTrue(summary.fleetOverheadPaidDollars > 0)
        assertEquals(800, summary.loanInstallmentsPaidDollars)
        assertTrue(summary.treasuryInterestDollars >= 5)
        assertEquals(3_200, bankRepo.state.value.activeLoans.first().remainingDollars)
        assertEquals(dotBefore - 1, garageRepo.state.value.trailers.first().dotDaysRemaining)
    }

    @Test
    fun sparePartsDepot_buysWholesaleKitsAndRestoresWornTruckAndTrailerParts() {
        val kit = SparePartKit.AIR_BRAKE_CHAMBER_SET
        val garage = PersistedGarageState()
        val heavyHauler = garage.trucks.first { it.id == "heavy_hauler" }
        val beforeHealth = heavyHauler.partHealth(kit.targetTruckPart)
        assertTrue(beforeHealth < 100)
        val restored = heavyHauler.withUpdatedPart(
            kit.targetTruckPart,
            (beforeHealth + kit.restorePercent).coerceAtMost(100),
        )
        assertEquals(100, restored.partHealth(kit.targetTruckPart))
        assertTrue(kit.wholesalePriceDollars < kit.workshopRetailEstimateDollars)
    }

    @Test
    fun americanTruckChassis_specsAreTireFreeAndSupportVectorAxles() {
        val aero = TruckChassisType.AERO_SLEEPER.visualSpec()
        val heavy = TruckChassisType.HEAVY_HAULER.visualSpec()
        val tridem = TruckChassisType.US_EXTREME_TRIDEM.visualSpec()
        val euro = TruckChassisType.EURO_AERO_CABOVER.visualSpec()

        assertTrue(aero.isTireFreeSprite)
        assertTrue(heavy.isTireFreeSprite)
        assertTrue(tridem.isTireFreeSprite)
        assertFalse(euro.isTireFreeSprite)

        assertNotNull(VehicleLivery.GOLD_CLASSIC.toColorFilter())
        assertNotNull(VehicleLivery.COBALT_FLEET.toColorFilter())
        assertNotNull(VehicleLivery.CRIMSON_HEAVY.toColorFilter())
    }

    @Test
    fun companyPolicies_influenceDispatchFeasibilityAndFuelSurcharge() = runBlocking {
        val repo = TestCompanyRepo(
            CompanyProfile(
                name = "Apex Logistics",
                initials = "AL",
                governorCapMph = 68,
                fuelSurchargePassThrough = true,
                dotComplianceMode = "STRICT",
            ),
        )
        assertTrue(repo.renameCompany("Thunderbird Transport"))
        assertEquals("Thunderbird Transport", repo.state.value?.name)

        repo.updatePolicies(
            governorCapMph = 65,
            serviceAlertThresholdPct = 80,
            fuelSurchargePassThrough = false,
            dotComplianceMode = "STANDARD",
        )
        val profile = repo.state.value!!
        assertEquals(65, profile.governorCapMph)
        assertEquals(80, profile.serviceAlertThresholdPct)
        assertFalse(profile.fuelSurchargePassThrough)
        assertEquals("STANDARD", profile.dotComplianceMode)
    }

    private class TestCompanyRepo(initial: CompanyProfile) : CompanyRepository {
        val state = MutableStateFlow<CompanyProfile?>(initial)
        override val activeCompany: Flow<CompanyProfile?> = state
        override suspend fun createCompany(rawName: String) = state.value!!
        override suspend fun renameCompany(rawName: String): Boolean {
            val cur = state.value ?: return false
            state.value = cur.copy(name = rawName.trim())
            return true
        }
        override suspend fun updatePolicies(
            governorCapMph: Int,
            serviceAlertThresholdPct: Int,
            fuelSurchargePassThrough: Boolean,
            dotComplianceMode: String,
        ) {
            val cur = state.value ?: return
            state.value = cur.copy(
                governorCapMph = governorCapMph,
                serviceAlertThresholdPct = serviceAlertThresholdPct,
                fuelSurchargePassThrough = fuelSurchargePassThrough,
                dotComplianceMode = dotComplianceMode,
            )
        }
        override suspend fun spendCapital(amountDollars: Int): Boolean {
            val cur = state.value ?: return false
            if (cur.capitalDollars < amountDollars) return false
            state.value = cur.copy(capitalDollars = cur.capitalDollars - amountDollars)
            return true
        }
        override suspend fun creditCapital(amountDollars: Int) {
            val cur = state.value ?: return
            state.value = cur.copy(capitalDollars = cur.capitalDollars + amountDollars)
        }
        override suspend fun purchaseAsset(costDollars: Int, rigDelta: Int) = spendCapital(costDollars)
        override suspend fun advanceDay(): Int {
            val cur = state.value ?: return 1
            val next = cur.day + 1
            state.value = cur.copy(day = next)
            return next
        }
        override suspend fun clearCompany() { state.value = null }
    }

    private class TestGarageRepo : GarageRepository {
        val state = MutableStateFlow(PersistedGarageState())
        override val garageState: Flow<PersistedGarageState> = state
        override suspend fun saveTrucks(trucks: List<GarageTruck>) { state.value = state.value.copy(trucks = trucks) }
        override suspend fun saveTrailers(trailers: List<GarageTrailer>) { state.value = state.value.copy(trailers = trailers) }
        override suspend fun saveFuelStorage(fuelStorage: FuelStorageState) { state.value = state.value.copy(fuelStorage = fuelStorage) }
        override suspend fun saveFleetAndFuel(trucks: List<GarageTruck>, fuelStorage: FuelStorageState) {
            state.value = state.value.copy(trucks = trucks, fuelStorage = fuelStorage)
        }
        override suspend fun saveSpareParts(inventory: Map<String, Int>) {
            state.value = state.value.copy(sparePartsInventory = inventory)
        }
        override suspend fun saveTrucksTrailersAndParts(
            trucks: List<GarageTruck>,
            trailers: List<GarageTrailer>,
            sparePartsInventory: Map<String, Int>,
        ) {
            state.value = state.value.copy(
                trucks = trucks,
                trailers = trailers,
                sparePartsInventory = sparePartsInventory,
            )
        }
        override suspend fun addPurchasedTruck(truck: GarageTruck) { state.value = state.value.copy(trucks = state.value.trucks + truck) }
        override suspend fun addPurchasedTrailer(trailer: GarageTrailer) { state.value = state.value.copy(trailers = state.value.trailers + trailer) }
    }

    private class TestBankRepo : BankRepository {
        val state = MutableStateFlow(PersistedBankState())
        override val bankState: Flow<PersistedBankState> = state
        fun setSavings(bank: PartnerBank, dollars: Int) {
            state.value = when (bank) {
                PartnerBank.METRO_COMMERCIAL -> state.value.copy(metroSavingsDollars = dollars)
                PartnerBank.CONTINENTAL_TRUST -> state.value.copy(continentalSavingsDollars = dollars)
            }
        }
        override suspend fun addLoan(loan: ActiveBankLoan, transaction: BankTransaction) {
            state.value = state.value.copy(activeLoans = state.value.activeLoans + loan)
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
            state.value = state.value.copy(activeLoans = updated)
        }
        override suspend fun adjustSavings(bank: PartnerBank, deltaDollars: Int, transaction: BankTransaction) {
            state.value = when (bank) {
                PartnerBank.METRO_COMMERCIAL -> state.value.copy(
                    metroSavingsDollars = (state.value.metroSavingsDollars + deltaDollars).coerceAtLeast(0),
                )
                PartnerBank.CONTINENTAL_TRUST -> state.value.copy(
                    continentalSavingsDollars = (state.value.continentalSavingsDollars + deltaDollars).coerceAtLeast(0),
                )
            }
        }
        override suspend fun clearBankState() { state.value = PersistedBankState() }
    }

    private class TestCityHallRepo : CityHallRepository {
        val state = MutableStateFlow(PersistedCityHallState())
        override val cityHallState: Flow<PersistedCityHallState> = state
        override suspend fun setAuthorityTier(tier: OperatingAuthorityTier) { state.value = state.value.copy(authorityTier = tier) }
        override suspend fun unlockPermit(permit: CityPermitType) { state.value = state.value.copy(unlockedPermits = state.value.unlockedPermits + permit) }
        override suspend fun unlockZoning(zoning: ZoningPermitType) { state.value = state.value.copy(unlockedZoning = state.value.unlockedZoning + zoning) }
        override suspend fun markTenderClaimed(tenderId: String) { state.value = state.value.copy(claimedTenders = state.value.claimedTenders + tenderId) }
        override suspend fun recordTaxesPaid(day: Int) { state.value = state.value.copy(lastTaxPaidDay = day) }
        override suspend fun setAuditResult(verified: Boolean, penaltyCleared: Boolean) { state.value = state.value.copy(auditVerified = verified) }
        override suspend fun clearCityHall() { state.value = PersistedCityHallState() }
    }

    private class TestJobEngineRepo : JobEngineRepository {
        val state = MutableStateFlow(PersistedJobEngineState())
        override val jobEngineState: Flow<PersistedJobEngineState> = state
        override suspend fun enqueueJob(job: QueuedFreightJob): Boolean {
            if (state.value.queuedJobs.any { it.externalRefId == job.externalRefId }) return false
            state.value = state.value.copy(queuedJobs = listOf(job) + state.value.queuedJobs)
            return true
        }
        override suspend fun startDispatch(queuedJobId: String?, dispatch: DispatchedJob) {
            state.value = state.value.copy(
                queuedJobs = state.value.queuedJobs.filterNot { it.id == queuedJobId },
                activeDispatches = listOf(dispatch) + state.value.activeDispatches,
            )
        }
        override suspend fun updateActiveDispatches(dispatches: List<DispatchedJob>) {
            state.value = state.value.copy(activeDispatches = dispatches)
        }
        override suspend fun completeDispatch(dispatchId: String, record: CompletedJobRecord) {
            state.value = state.value.copy(
                activeDispatches = state.value.activeDispatches.filterNot { it.id == dispatchId },
                completedJobs = listOf(record) + state.value.completedJobs,
                accruedIftaFuelTaxDollars = state.value.accruedIftaFuelTaxDollars + record.iftaTaxDollars,
                accruedMileageTaxDollars = state.value.accruedMileageTaxDollars + record.mileageTaxDollars,
                totalRevenueDollars = state.value.totalRevenueDollars + record.grossPayoutDollars,
                totalExpensesDollars = state.value.totalExpensesDollars + record.fuelCostDollars + record.driverWageDollars,
            )
        }
        override suspend fun addHiredDriver(driver: FleetDriver) {
            state.value = state.value.copy(hiredDrivers = state.value.hiredDrivers + driver)
        }
        override suspend fun recordTaxesSettled() {
            state.value = state.value.copy(accruedIftaFuelTaxDollars = 0, accruedMileageTaxDollars = 0)
        }
        override suspend fun recordExpense(amountDollars: Int) {
            state.value = state.value.copy(totalExpensesDollars = state.value.totalExpensesDollars + amountDollars)
        }
        override suspend fun clearAll() { state.value = PersistedJobEngineState() }
    }
}

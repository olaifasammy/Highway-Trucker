package com.example

import com.example.ui.dealership.DealerStoreMode
import com.example.ui.dealership.TrailerMarketUiState
import com.example.ui.dealership.TruckConfiguratorState
import com.example.ui.dealership.TruckDealershipUiState
import com.example.ui.dealership.buildFullOptionConfig
import com.example.ui.dealership.calculateConfiguredTruck
import com.example.ui.dealership.isFullOptionConfig
import com.example.ui.fuel.FuelStorageState
import com.example.ui.fuel.FuelTankTier
import com.example.ui.fuel.calculateFuelTerminalOrderQuote
import com.example.ui.fuel.previewDynamicTripSimulation
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.DispatchPolicy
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}

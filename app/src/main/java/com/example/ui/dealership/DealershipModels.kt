package com.example.ui.dealership

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.RearAxleRatio
import com.example.ui.garage.SleeperPackage
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.TrailerCargoMode
import com.example.ui.garage.TruckCategory
import com.example.ui.garage.TruckChassisType
import com.example.ui.garage.TruckRegion
import com.example.ui.garage.TruckTuningTier
import com.example.ui.garage.VehicleLivery
import kotlin.math.roundToInt

enum class DealerStoreMode {
    MANUFACTURERS,
    ALL_MODELS,
}

enum class DealerRegionFilter {
    ALL,
    AMERICAS,
    EUROPE,
    ASIA,
}

enum class TruckDealershipFilter {
    ALL,
    AERO_LINEHAUL,
    CABOVER_URBAN,
    HEAVY_VOCATIONAL,
}

enum class TrailerMarketFilter {
    ALL,
    VAN_AND_REEFER,
    CURTAINSIDER,
    FLATBED_AND_LOWBOY,
    TANKER_HAZMAT,
    CONTAINER_PORT,
}

enum class ListingCondition(
    val badgeLabel: String,
    val accent: Color,
) {
    BRAND_NEW("FACTORY NEW", Color(0xFF4ADE80)),
    CERTIFIED_USED("SECOND-HAND", Color(0xFFE4B444)),
}

data class TruckManufacturerStore(
    val id: String,
    val name: String,
    val country: String,
    val region: TruckRegion,
    val specialtyTagline: String,
    val engineeringNotes: String,
    val heroChassisType: TruckChassisType,
    val defaultLivery: VehicleLivery,
    val accentColor: Color,
)

data class EngineOption(
    val label: String,
    val powerSpec: String,
    val torqueSpec: String,
    val horsepower: Int,
    val torqueLbFt: Int,
    val mpgDelta: Float,
    val cruiseSpeedDeltaMph: Int,
    val priceDeltaDollars: Int,
)

data class TruckDealershipListing(
    val id: String,
    val manufacturerId: String,
    val manufacturerName: String,
    val country: String,
    val region: TruckRegion,
    val name: String,
    val subtitle: String,
    val bestForRole: String,
    val tradeOffNote: String,
    val basePriceDollars: Int,
    val condition: ListingCondition,
    val category: TruckCategory,
    val chassisType: TruckChassisType,
    val defaultLivery: VehicleLivery,
    val baseClassLabel: String,
    val baseMpg: Float,
    val baseCruiseMph: Int,
    val baseFuelCapacityGal: Int,
    val baseTareWeightLbs: Int,
    val baseGcwrLbs: Int,
    val baseDragCoeff: Float,
    val baseTurningRadiusFt: Float,
    val reliabilityScore: Int,
    val partsCostFactor: Float,
    val aCheckIntervalHours: Int,
    val odometerMiles: Int,
    val baseDailyOverheadDollars: Int,
    val engineHealth: Int,
    val tireHealth: Int,
    val brakeHealth: Int,
    val couplingHealth: Int,
    val defaultAxleConfig: AxleConfiguration = AxleConfiguration.AXLE_6X4,
    val defaultRearRatio: RearAxleRatio = RearAxleRatio.RATIO_325,
    val defaultSleeper: SleeperPackage = SleeperPackage.MID_SLEEPER,
    val defaultCabling: CablingPackage = CablingPackage.STANDARD_7WAY,
    val tuningTier: TruckTuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
    val maxGovernorMph: Int = 72,
    val allowedAxles: Set<AxleConfiguration> = AxleConfiguration.entries.toSet(),
    val allowedSleepers: Set<SleeperPackage> = SleeperPackage.entries.toSet(),
    val allowedTankCapacitiesGal: List<Int> = listOf(180, 240, 320),
    val maxCablingTier: CablingPackage = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
    val engineOptions: List<EngineOption>,
) {
    @get:DrawableRes
    val drawableRes: Int get() = chassisType.drawableRes
    val aspectRatio: Float get() = chassisType.aspectRatio

    val overallCondition: Int
        get() = (engineHealth + tireHealth + brakeHealth + couplingHealth) / 4

    fun isCablingAllowed(cabling: CablingPackage): Boolean =
        cabling.coilCount <= maxCablingTier.coilCount
}

data class TruckConfiguratorState(
    val engineOptionIndex: Int = 0,
    val axleConfig: AxleConfiguration = AxleConfiguration.AXLE_6X4,
    val rearAxleRatio: RearAxleRatio = RearAxleRatio.RATIO_325,
    val sleeperPackage: SleeperPackage = SleeperPackage.MID_SLEEPER,
    val fuelTankGal: Int = 240,
    val cablingPackage: CablingPackage = CablingPackage.STANDARD_7WAY,
    val livery: VehicleLivery = VehicleLivery.FACTORY_STANDARD,
    val customNickname: String = "",
    val bundledTrailerId: String? = null,
)

fun buildFullOptionConfig(
    listing: TruckDealershipListing,
    existingNickname: String = "",
): TruckConfiguratorState {
    val bestAxle = when {
        AxleConfiguration.AXLE_8X4 in listing.allowedAxles && listing.category == TruckCategory.HEAVY_VOCATIONAL ->
            AxleConfiguration.AXLE_8X4
        AxleConfiguration.AXLE_6X4 in listing.allowedAxles -> AxleConfiguration.AXLE_6X4
        else -> listing.allowedAxles.first()
    }
    val bestSleeper = when {
        SleeperPackage.HIGH_AERO in listing.allowedSleepers -> SleeperPackage.HIGH_AERO
        SleeperPackage.MID_SLEEPER in listing.allowedSleepers -> SleeperPackage.MID_SLEEPER
        else -> listing.allowedSleepers.first()
    }
    val bestRatio = if (listing.category == TruckCategory.HEAVY_VOCATIONAL) {
        RearAxleRatio.RATIO_391
    } else {
        RearAxleRatio.RATIO_325
    }
    val bestLivery = when (listing.defaultLivery) {
        VehicleLivery.FACTORY_STANDARD -> VehicleLivery.COBALT_FLEET
        else -> listing.defaultLivery
    }
    return TruckConfiguratorState(
        engineOptionIndex = listing.engineOptions.lastIndex.coerceAtLeast(0),
        axleConfig = bestAxle,
        rearAxleRatio = bestRatio,
        sleeperPackage = bestSleeper,
        fuelTankGal = listing.allowedTankCapacitiesGal.maxOrNull() ?: 240,
        cablingPackage = listing.maxCablingTier,
        livery = bestLivery,
        customNickname = existingNickname,
    )
}

fun isFullOptionConfig(
    listing: TruckDealershipListing,
    config: TruckConfiguratorState,
): Boolean {
    val expected = buildFullOptionConfig(listing, config.customNickname)
    return config.engineOptionIndex == expected.engineOptionIndex &&
        config.fuelTankGal == expected.fuelTankGal &&
        config.cablingPackage == expected.cablingPackage &&
        config.axleConfig == expected.axleConfig &&
        config.sleeperPackage == expected.sleeperPackage
}

data class ConfiguredTruckPreview(
    val totalPriceDollars: Int,
    val chassisClass: String,
    val engine: EngineOption,
    val effectiveMpg: Float,
    val cruiseSpeedMph: Int,
    val dragCoeff: Float,
    val turningRadiusFt: Float,
    val tareWeightLbs: Int,
    val gcwrLbs: Int,
    val fuelCapacityGal: Int,
    val gradeClimbMph: Int,
    val rangeMiles: Int,
    val aCheckIntervalHours: Int,
    val aCheckCostDollars: Int,
    val fuelCost500MiDollars: Int,
    val estTripNetMarginDollars: Int,
    val dockCompatibilityLabel: String,
    val maxPayloadCapacityLbs: Int,
    val dailyOverheadDollars: Int,
) {
    fun toOwnedTruck(
        listing: TruckDealershipListing,
        config: TruckConfiguratorState,
        nextIndex: Int,
        uniqueId: String,
    ): GarageTruck {
        val cleanNickname = config.customNickname.trim()
        val displayName = if (cleanNickname.isNotEmpty()) "${listing.name} \"$cleanNickname\"" else listing.name
        return GarageTruck(
            id = uniqueId,
            unitCode = "TRK-${nextIndex.toString().padStart(2, '0')}",
            name = displayName,
            chassisClass = chassisClass,
            powerSpec = engine.powerSpec,
            torqueSpec = engine.torqueSpec,
            baseMpg = effectiveMpg,
            baseFuelCapacityGal = fuelCapacityGal,
            tareWeightLbs = tareWeightLbs,
            baseGcwrLbs = gcwrLbs,
            odometerMiles = listing.odometerMiles,
            dailyOverheadDollars = dailyOverheadDollars,
            chassisType = listing.chassisType,
            livery = config.livery,
            manufacturer = listing.manufacturerName,
            originRegion = listing.region,
            category = listing.category,
            horsepower = engine.horsepower,
            torqueLbFt = engine.torqueLbFt,
            dragCoeff = dragCoeff,
            turningRadiusFt = turningRadiusFt,
            reliabilityScore = listing.reliabilityScore,
            partsCostFactor = listing.partsCostFactor,
            maxCruiseMph = cruiseSpeedMph,
            maxGovernorMph = listing.maxGovernorMph,
            aCheckIntervalHours = aCheckIntervalHours,
            dockBayClass = dockCompatibilityLabel,
            tuningTier = listing.tuningTier,
            allowedAxles = listing.allowedAxles,
            allowedSleepers = listing.allowedSleepers,
            allowedTankCapacitiesGal = listing.allowedTankCapacitiesGal,
            maxCablingTier = listing.maxCablingTier,
            axleConfig = config.axleConfig,
            rearAxleRatio = config.rearAxleRatio,
            sleeperPackage = config.sleeperPackage,
            cablingPackage = config.cablingPackage,
            governorMph = cruiseSpeedMph.coerceAtMost(listing.maxGovernorMph),
            fuelGallons = if (listing.condition == ListingCondition.BRAND_NEW) {
                fuelCapacityGal.toFloat()
            } else {
                fuelCapacityGal * 0.74f
            },
            oilQuarts = if (listing.condition == ListingCondition.BRAND_NEW) {
                when {
                    engine.horsepower >= 580 -> 44f
                    engine.horsepower >= 500 -> 40f
                    else -> 36f
                }
            } else {
                32f
            },
            engineHealth = listing.engineHealth,
            tireHealth = listing.tireHealth,
            brakeHealth = listing.brakeHealth,
            couplingHealth = listing.couplingHealth,
        )
    }
}

fun calculateConfiguredTruck(
    listing: TruckDealershipListing,
    config: TruckConfiguratorState,
): ConfiguredTruckPreview {
    val engine = listing.engineOptions.getOrElse(config.engineOptionIndex) { listing.engineOptions.first() }
    val tankDeltaPrice = when (config.fuelTankGal) {
        180 -> -650
        320 -> 1_550
        else -> 0
    }
    val tankTareDelta = when (config.fuelTankGal) {
        180 -> -480
        320 -> 620
        else -> 0
    }
    val totalPrice = (
        listing.basePriceDollars +
            engine.priceDeltaDollars +
            config.axleConfig.priceDeltaDollars +
            config.rearAxleRatio.priceDeltaDollars +
            config.sleeperPackage.priceDeltaDollars +
            tankDeltaPrice +
            config.cablingPackage.priceDeltaDollars
        ).coerceAtLeast(12_000)

    val tare = (listing.baseTareWeightLbs + config.axleConfig.tareDeltaLbs + config.sleeperPackage.tareDeltaLbs + tankTareDelta)
        .coerceAtLeast(14_500)
    val gcwr = (listing.baseGcwrLbs + config.axleConfig.gcwrDeltaLbs).coerceAtLeast(66_000)
    val drag = (listing.baseDragCoeff + config.sleeperPackage.dragDelta).coerceIn(0.47f, 0.85f)
    val turn = (listing.baseTurningRadiusFt + config.axleConfig.turnDeltaFt + config.sleeperPackage.turnDeltaFt)
        .coerceIn(19.0f, 36.0f)

    val cruise = (listing.baseCruiseMph + engine.cruiseSpeedDeltaMph + when (config.rearAxleRatio) {
        RearAxleRatio.RATIO_264 -> 2
        RearAxleRatio.RATIO_325 -> 0
        RearAxleRatio.RATIO_391 -> -2
    }).coerceIn(58, listing.maxGovernorMph)

    val rawMpg = (
        listing.baseMpg +
            engine.mpgDelta +
            config.axleConfig.mpgDelta +
            config.rearAxleRatio.mpgDelta -
            (config.sleeperPackage.dragDelta * 4.0f)
        ).coerceIn(4.4f, 11.2f)

    val grossTons = (tare + 59_000) / 2000f
    val powerScore = (engine.horsepower * 0.72f + engine.torqueLbFt * 0.12f) / grossTons
    val climbMph = (powerScore * 2.55f + config.rearAxleRatio.climbDeltaMph).roundToInt().coerceIn(24, 60)
    val range = (config.fuelTankGal * 0.78f * rawMpg).roundToInt()
    val overheadDelta = ((totalPrice - listing.basePriceDollars) / 140)
    val dailyOverhead = (listing.baseDailyOverheadDollars + overheadDelta).coerceAtLeast(135)

    // AM4-inspired Realism Economics (500-mile contract simulation)
    val maxPayload = (gcwr - tare - 14_000).coerceIn(32_000, 92_000)
    val fuelBurn500 = ((500f / rawMpg) * 3.85f).roundToInt()
    val aCheckCost = ((totalPrice * 0.045f) * listing.partsCostFactor).roundToInt().coerceIn(650, 3_600)
    val wearPer500 = (aCheckCost * (500f / (listing.aCheckIntervalHours * cruise.coerceAtLeast(50)))).roundToInt()
    val payloadBonus = ((maxPayload - 44_000) / 1000) * 18
    val speedBonus = (cruise - 62) * 26
    val cablingBonus = ((1_380 + payloadBonus + speedBonus) * (config.cablingPackage.rateBonusPct / 100f)).roundToInt()
    val grossRevenue500 = 1_380 + payloadBonus + speedBonus + cablingBonus
    val netMargin500 = (grossRevenue500 - fuelBurn500 - wearPer500 - (dailyOverhead / 2)).coerceAtLeast(180)

    val dockCompat = when {
        turn <= 23.5f -> "All Docks & Tight Ports (<=23.5 ft)"
        turn <= 29.5f -> "Interstate Hubs (>24 ft Turn)"
        else -> "Wide Oversize Yards Only (>30 ft)"
    }

    return ConfiguredTruckPreview(
        totalPriceDollars = totalPrice,
        chassisClass = "${config.axleConfig.storageKey} ${config.sleeperPackage.label}",
        engine = engine,
        effectiveMpg = rawMpg,
        cruiseSpeedMph = cruise,
        dragCoeff = drag,
        turningRadiusFt = turn,
        tareWeightLbs = tare,
        gcwrLbs = gcwr,
        fuelCapacityGal = config.fuelTankGal,
        gradeClimbMph = climbMph,
        rangeMiles = range,
        aCheckIntervalHours = listing.aCheckIntervalHours,
        aCheckCostDollars = aCheckCost,
        fuelCost500MiDollars = fuelBurn500,
        estTripNetMarginDollars = netMargin500,
        dockCompatibilityLabel = dockCompat,
        maxPayloadCapacityLbs = maxPayload,
        dailyOverheadDollars = dailyOverhead,
    )
}

data class TrailerDealershipListing(
    val id: String,
    val name: String,
    val subtitle: String,
    val priceDollars: Int,
    val condition: ListingCondition,
    val bodyType: TrailerBodyType,
    val livery: VehicleLivery,
    val category: String,
    val capacityLabel: String,
    val tareWeightLbs: Int,
    val maxPayloadLbs: Int,
    val dailyOverheadDollars: Int,
    val defaultCargoMode: TrailerCargoMode,
    val bodyHealth: Int,
    val axleBrakeHealth: Int,
    val tireHealth: Int,
    val dotDaysRemaining: Int,
) {
    @get:DrawableRes
    val drawableRes: Int get() = bodyType.drawableRes
    val aspectRatio: Float get() = bodyType.aspectRatio

    val overallCondition: Int
        get() = (bodyHealth + axleBrakeHealth + tireHealth) / 3

    fun toOwnedTrailer(nextIndex: Int, uniqueId: String): GarageTrailer = GarageTrailer(
        id = uniqueId,
        unitCode = "TRL-${nextIndex.toString().padStart(2, '0')}",
        name = name,
        category = category,
        capacityLabel = capacityLabel,
        tareWeightLbs = tareWeightLbs,
        maxPayloadLbs = maxPayloadLbs,
        dailyOverheadDollars = dailyOverheadDollars,
        bodyType = bodyType,
        livery = livery,
        cargoMode = defaultCargoMode,
        bodyHealth = bodyHealth,
        axleBrakeHealth = axleBrakeHealth,
        tireHealth = tireHealth,
        dotDaysRemaining = dotDaysRemaining,
    )
}

data class TruckDealershipUiState(
    val companyCapitalDollars: Int = 50_000,
    val ownedTruckCount: Int = 2,
    val storeMode: DealerStoreMode = DealerStoreMode.MANUFACTURERS,
    val regionFilter: DealerRegionFilter = DealerRegionFilter.ALL,
    val activeCategoryFilter: TruckDealershipFilter = TruckDealershipFilter.ALL,
    val manufacturers: List<TruckManufacturerStore> = defaultTruckManufacturers(),
    val selectedManufacturerId: String? = null,
    val listings: List<TruckDealershipListing> = defaultTruckDealershipCatalog(),
    val selectedListingId: String? = null,
    val configurator: TruckConfiguratorState = TruckConfiguratorState(),
    val purchaseNotice: String? = null,
) {
    val selectedManufacturer: TruckManufacturerStore?
        get() = selectedManufacturerId?.let { id -> manufacturers.firstOrNull { it.id == id } }

    val selectedListing: TruckDealershipListing?
        get() = selectedListingId?.let { id -> listings.firstOrNull { it.id == id } }
}

data class TrailerMarketUiState(
    val companyCapitalDollars: Int = 50_000,
    val ownedTrailerCount: Int = 2,
    val activeFilter: TrailerMarketFilter = TrailerMarketFilter.ALL,
    val listings: List<TrailerDealershipListing> = defaultTrailerMarketCatalog(),
    val selectedListingId: String? = null,
    val purchaseNotice: String? = null,
) {
    val selectedListing: TrailerDealershipListing?
        get() = selectedListingId?.let { id -> listings.firstOrNull { it.id == id } }
}

fun defaultTruckManufacturers(): List<TruckManufacturerStore> = listOf(
    // AMERICAS
    TruckManufacturerStore(
        id = "freightliner",
        name = "Freightliner",
        country = "Portland, USA",
        region = TruckRegion.AMERICAS,
        specialtyTagline = "Wind-Tunnel Aero Linehaul · Best Flat-Highway MPG",
        engineeringNotes = "Low Cd 0.52 aerodynamic sleepers engineered for maximum US Interstate fuel margin.",
        heroChassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.COBALT_FLEET,
        accentColor = Color(0xFF00C8FF),
    ),
    TruckManufacturerStore(
        id = "peterbilt",
        name = "Peterbilt",
        country = "Denton, USA",
        region = TruckRegion.AMERICAS,
        specialtyTagline = "Iconic Longhood Steel & High-Resale Sleeper Cabs",
        engineeringNotes = "Combines classic 389 longhood pulling prestige with 579 aerodynamic sleepers.",
        heroChassisType = TruckChassisType.HEAVY_HAULER,
        defaultLivery = VehicleLivery.GOLD_CLASSIC,
        accentColor = Color(0xFFE4B444),
    ),
    TruckManufacturerStore(
        id = "kenworth",
        name = "Kenworth",
        country = "Kirkland, USA",
        region = TruckRegion.AMERICAS,
        specialtyTagline = "Balanced Interstate & High-Altitude Linehaul",
        engineeringNotes = "Precision PACCAR chassis with smooth highway efficiency and steady grade poise.",
        heroChassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        accentColor = Color(0xFF38BDF8),
    ),
    TruckManufacturerStore(
        id = "western_star",
        name = "Western Star",
        country = "Cleveland, USA",
        region = TruckRegion.AMERICAS,
        specialtyTagline = "Extreme 8x4 Tridem Oversize & Mountain Beast",
        engineeringNotes = "128,000 lb GCWR tridem haulers built for permitted overweight freight (wide 33 ft turn).",
        heroChassisType = TruckChassisType.US_EXTREME_TRIDEM,
        defaultLivery = VehicleLivery.GOLD_CLASSIC,
        accentColor = Color(0xFFF59E0B),
    ),
    TruckManufacturerStore(
        id = "mack",
        name = "Mack Trucks",
        country = "Macungie, USA",
        region = TruckRegion.AMERICAS,
        specialtyTagline = "High-Uptime Regional Bulldog · 480h A-Checks",
        engineeringNotes = "97% reliability and rugged parts availability reduce unscheduled shop downtime.",
        heroChassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.GRAPHITE_STEALTH,
        accentColor = Color(0xFF94A3B8),
    ),
    // EUROPE
    TruckManufacturerStore(
        id = "scania",
        name = "Scania AB",
        country = "Södertälje, Sweden",
        region = TruckRegion.EUROPE,
        specialtyTagline = "16.4L Euro V8 Torque & 68 MPH Express Climb",
        engineeringNotes = "Short flat-nose cabover pivots into tight 21.4 ft bays while climbing hills at 55+ mph.",
        heroChassisType = TruckChassisType.EURO_SCANDI_V8,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        accentColor = Color(0xFFEF4444),
    ),
    TruckManufacturerStore(
        id = "daf",
        name = "DAF Trucks",
        country = "Eindhoven, Netherlands",
        region = TruckRegion.EUROPE,
        specialtyTagline = "Ultra-Light Cabover · 9.2 MPG & 22 ft Port Access",
        engineeringNotes = "16,800 lb featherweight Euro cabover unlocks maximum legal cargo + tight harbor ports.",
        heroChassisType = TruckChassisType.EURO_AERO_CABOVER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        accentColor = Color(0xFF38BDF8),
    ),
    TruckManufacturerStore(
        id = "mercedes",
        name = "Mercedes-Benz",
        country = "Wörth, Germany",
        region = TruckRegion.EUROPE,
        specialtyTagline = "Actros Aero ProCabin · Predictive Cruise Efficiency",
        engineeringNotes = "German long-haul precision with 450h A-check intervals and tight European turn geometry.",
        heroChassisType = TruckChassisType.EURO_AERO_CABOVER,
        defaultLivery = VehicleLivery.ARCTIC_REEFER,
        accentColor = Color(0xFF22D3EE),
    ),
    // ASIA
    TruckManufacturerStore(
        id = "hino",
        name = "Hino Motors",
        country = "Tokyo, Japan",
        region = TruckRegion.ASIA,
        specialtyTagline = "98% Japanese Reliability · Lowest 0.78x Parts Cost",
        engineeringNotes = "Built for relentless port shuttle & regional routes with 520h A-checks and 20.6 ft turning.",
        heroChassisType = TruckChassisType.ASIA_HIGHWAY_CABOVER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        accentColor = Color(0xFF14B8A6),
    ),
    TruckManufacturerStore(
        id = "sitrak",
        name = "Sinotruk Sitrak",
        country = "Jinan, China",
        region = TruckRegion.ASIA,
        specialtyTagline = "High-HP CapEx Value · 570 HP Under $26k",
        engineeringNotes = "Modern Asian heavy highway cabover offering 570 HP output at aggressive fleet purchase price.",
        heroChassisType = TruckChassisType.ASIA_HIGHWAY_CABOVER,
        defaultLivery = VehicleLivery.CRIMSON_HEAVY,
        accentColor = Color(0xFFF97316),
    ),
)

fun defaultTruckDealershipCatalog(): List<TruckDealershipListing> = listOf(
    // 1. AMERICAS — Freightliner
    TruckDealershipListing(
        id = "freightliner_cascadia_new",
        manufacturerId = "freightliner",
        manufacturerName = "Freightliner",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Freightliner Cascadia 126",
        subtitle = "Aero Fuel King · Benchmark Cd 0.52 highway slipperiness",
        bestForRole = "Flat Long-Haul Fuel Profit",
        tradeOffNote = "Unbeatable 9.0+ MPG on highways, yet drops to ~33 mph on steep 6% grades.",
        basePriceDollars = 33_500,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.AERO_LINEHAUL,
        chassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.COBALT_FLEET,
        baseClassLabel = "6x4 Aero Sleeper",
        baseMpg = 8.9f,
        baseCruiseMph = 65,
        baseFuelCapacityGal = 240,
        baseTareWeightLbs = 17_300,
        baseGcwrLbs = 80_000,
        baseDragCoeff = 0.52f,
        baseTurningRadiusFt = 26.2f,
        reliabilityScore = 95,
        partsCostFactor = 0.92f,
        aCheckIntervalHours = 440,
        odometerMiles = 0,
        baseDailyOverheadDollars = 186,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultRearRatio = RearAxleRatio.RATIO_264,
        tuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
        maxGovernorMph = 75,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER, SleeperPackage.HIGH_AERO),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("DD13 450 HP", "450 HP · DT12 Overdrive", "1,650 lb-ft", 450, 1650, +0.4f, 0, 0),
            EngineOption("DD15 505 HP", "505 HP · DT12 Direct", "1,850 lb-ft", 505, 1850, 0f, +2, 2_400),
            EngineOption("DD16 600 HP", "600 HP · DT12 Heavy", "2,050 lb-ft", 600, 2050, -0.8f, +3, 5_200),
        ),
    ),
    // 2. AMERICAS — Peterbilt 389 New
    TruckDealershipListing(
        id = "peterbilt_389_new",
        manufacturerId = "peterbilt",
        manufacturerName = "Peterbilt",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Peterbilt 389 Longhood",
        subtitle = "Iconic Steel Longhood · Heavy chassis with high Cd 0.77 drag",
        bestForRole = "Heavy Tankers & Driver Prestige",
        tradeOffNote = "Square hood (Cd 0.77) burns extra fuel past 62 mph; 30.8 ft wide turn.",
        basePriceDollars = 41_500,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.HEAVY_VOCATIONAL,
        chassisType = TruckChassisType.HEAVY_HAULER,
        defaultLivery = VehicleLivery.GOLD_CLASSIC,
        baseClassLabel = "6x4 Longhood Sleeper",
        baseMpg = 6.9f,
        baseCruiseMph = 63,
        baseFuelCapacityGal = 300,
        baseTareWeightLbs = 19_400,
        baseGcwrLbs = 94_000,
        baseDragCoeff = 0.77f,
        baseTurningRadiusFt = 30.8f,
        reliabilityScore = 92,
        partsCostFactor = 1.12f,
        aCheckIntervalHours = 360,
        odometerMiles = 0,
        baseDailyOverheadDollars = 224,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        maxGovernorMph = 71,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("X15 565 HP", "565 HP · 18-Spd Manual", "2,050 lb-ft", 565, 2050, +0.2f, 0, 0),
            EngineOption("X15 605 HP", "605 HP · 18-Spd Manual", "2,050 lb-ft", 605, 2050, -0.2f, +2, 2_800),
        ),
    ),
    // 3. AMERICAS — Peterbilt 579 Used
    TruckDealershipListing(
        id = "peterbilt_579_used",
        manufacturerId = "peterbilt",
        manufacturerName = "Peterbilt",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Peterbilt 579 UltraLoft",
        subtitle = "Second-Hand Aero Sleeper · Balanced mileage & resale",
        bestForRole = "Mid-Cost Regional Hauls",
        tradeOffNote = "Smooth Cd 0.55 aero for under $25k, needs fresh tires sooner (80%).",
        basePriceDollars = 24_600,
        condition = ListingCondition.CERTIFIED_USED,
        category = TruckCategory.AERO_LINEHAUL,
        chassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.COBALT_FLEET,
        baseClassLabel = "6x4 Aero Sleeper",
        baseMpg = 8.4f,
        baseCruiseMph = 64,
        baseFuelCapacityGal = 240,
        baseTareWeightLbs = 17_550,
        baseGcwrLbs = 80_000,
        baseDragCoeff = 0.55f,
        baseTurningRadiusFt = 26.4f,
        reliabilityScore = 93,
        partsCostFactor = 0.94f,
        aCheckIntervalHours = 380,
        odometerMiles = 112_000,
        baseDailyOverheadDollars = 174,
        engineHealth = 86,
        tireHealth = 80,
        brakeHealth = 83,
        couplingHealth = 88,
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        maxGovernorMph = 71,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER, SleeperPackage.HIGH_AERO),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.REEFER_AUX_POWER,
        engineOptions = listOf(
            EngineOption("MX-13 455 HP", "455 HP · 12-Spd Auto", "1,650 lb-ft", 455, 1650, +0.3f, 0, 0),
            EngineOption("MX-13 510 HP", "510 HP · 12-Spd Auto", "1,850 lb-ft", 510, 1850, -0.1f, +2, 2_100),
        ),
    ),
    // 4. AMERICAS — Kenworth T680
    TruckDealershipListing(
        id = "kenworth_t680_new",
        manufacturerId = "kenworth",
        manufacturerName = "Kenworth",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Kenworth T680 Next Gen",
        subtitle = "Precision Linehaul Sleeper · Balanced aero & resale retention",
        bestForRole = "All-Around Interstate Contracts",
        tradeOffNote = "Strong across flat & hilly routes; pricier upfront than Mack Anthem.",
        basePriceDollars = 35_800,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.AERO_LINEHAUL,
        chassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        baseClassLabel = "6x4 Linehaul Sleeper",
        baseMpg = 8.6f,
        baseCruiseMph = 66,
        baseFuelCapacityGal = 260,
        baseTareWeightLbs = 17_650,
        baseGcwrLbs = 82_000,
        baseDragCoeff = 0.54f,
        baseTurningRadiusFt = 26.0f,
        reliabilityScore = 96,
        partsCostFactor = 0.90f,
        aCheckIntervalHours = 430,
        odometerMiles = 0,
        baseDailyOverheadDollars = 192,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        tuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
        maxGovernorMph = 74,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER, SleeperPackage.HIGH_AERO),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("PACCAR MX-13 455", "455 HP · 12-Spd Auto", "1,750 lb-ft", 455, 1750, +0.2f, 0, 0),
            EngineOption("X15 Efficiency 500", "500 HP · Endurant", "1,850 lb-ft", 500, 1850, 0f, +2, 2_300),
            EngineOption("X15 Performance 565", "565 HP · Endurant HD", "2,050 lb-ft", 565, 2050, -0.6f, +3, 4_600),
        ),
    ),
    // 5. AMERICAS — Kenworth W900L Used
    TruckDealershipListing(
        id = "kenworth_w900l_used",
        manufacturerId = "kenworth",
        manufacturerName = "Kenworth",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Kenworth W900L Heavy",
        subtitle = "Second-Hand Mountain Puller · Double-frame chassis & 3.91 gears",
        bestForRole = "Budget Mountain & Bulk Liquid",
        tradeOffNote = "Great $32.4k heavy puller, but Cd 0.79 thirsts on fast flat corridors.",
        basePriceDollars = 32_400,
        condition = ListingCondition.CERTIFIED_USED,
        category = TruckCategory.HEAVY_VOCATIONAL,
        chassisType = TruckChassisType.HEAVY_HAULER,
        defaultLivery = VehicleLivery.CRIMSON_HEAVY,
        baseClassLabel = "6x4 Heavy Classic",
        baseMpg = 6.4f,
        baseCruiseMph = 61,
        baseFuelCapacityGal = 280,
        baseTareWeightLbs = 19_700,
        baseGcwrLbs = 98_000,
        baseDragCoeff = 0.79f,
        baseTurningRadiusFt = 31.4f,
        reliabilityScore = 90,
        partsCostFactor = 1.15f,
        aCheckIntervalHours = 340,
        odometerMiles = 108_200,
        baseDailyOverheadDollars = 216,
        engineHealth = 86,
        tireHealth = 81,
        brakeHealth = 83,
        couplingHealth = 88,
        defaultRearRatio = RearAxleRatio.RATIO_391,
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        maxGovernorMph = 70,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("X15 565 HP", "565 HP · 18-Spd Heavy", "1,850 lb-ft", 565, 1850, +0.2f, 0, 0),
            EngineOption("C15 625 HP", "625 HP · 18-Spd Heavy", "2,150 lb-ft", 625, 2150, -0.4f, +2, 3_400),
        ),
    ),
    // 6. AMERICAS — Western Star 49X Tridem
    TruckDealershipListing(
        id = "western_star_49x_new",
        manufacturerId = "western_star",
        manufacturerName = "Western Star",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Western Star 49X Tridem",
        subtitle = "Extreme 8x4 Heavy Haul · 128,000 lbs rated oversize beast",
        bestForRole = "Extreme Overweight & Mountain Grades",
        tradeOffNote = "Massive 128k GCWR & 53 mph climb, but 5.5 MPG & locked out of tight docks (33.2 ft).",
        basePriceDollars = 48_900,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.HEAVY_VOCATIONAL,
        chassisType = TruckChassisType.US_EXTREME_TRIDEM,
        defaultLivery = VehicleLivery.GOLD_CLASSIC,
        baseClassLabel = "8x4 Extreme Tridem",
        baseMpg = 5.6f,
        baseCruiseMph = 60,
        baseFuelCapacityGal = 320,
        baseTareWeightLbs = 21_400,
        baseGcwrLbs = 128_000,
        baseDragCoeff = 0.80f,
        baseTurningRadiusFt = 33.2f,
        reliabilityScore = 93,
        partsCostFactor = 1.26f,
        aCheckIntervalHours = 320,
        odometerMiles = 0,
        baseDailyOverheadDollars = 262,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultAxleConfig = AxleConfiguration.AXLE_8X4,
        defaultRearRatio = RearAxleRatio.RATIO_391,
        defaultCabling = CablingPackage.REEFER_AUX_POWER,
        tuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
        maxGovernorMph = 72,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("DD16 600 HP", "600 HP · 18-Spd Extreme", "2,050 lb-ft", 600, 2050, +0.2f, 0, 0),
            EngineOption("DD16 680 HP", "680 HP · 18-Spd Extreme", "2,350 lb-ft", 680, 2350, -0.4f, +2, 4_900),
        ),
    ),
    // 7. AMERICAS — Mack Anthem
    TruckDealershipListing(
        id = "mack_anthem_new",
        manufacturerId = "mack",
        manufacturerName = "Mack Trucks",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "Mack Anthem 70\"",
        subtitle = "High-Uptime Regional Tractor · 480h A-Check interval",
        bestForRole = "Maximum Uptime & Low Parts Cost",
        tradeOffNote = "97% reliability & 0.84x parts cost, higher Cd 0.59 hurts 70+ mph cruise.",
        basePriceDollars = 31_900,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.AERO_LINEHAUL,
        chassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.GRAPHITE_STEALTH,
        baseClassLabel = "6x4 Regional Sleeper",
        baseMpg = 8.1f,
        baseCruiseMph = 64,
        baseFuelCapacityGal = 240,
        baseTareWeightLbs = 17_800,
        baseGcwrLbs = 84_000,
        baseDragCoeff = 0.59f,
        baseTurningRadiusFt = 25.4f,
        reliabilityScore = 97,
        partsCostFactor = 0.84f,
        aCheckIntervalHours = 480,
        odometerMiles = 0,
        baseDailyOverheadDollars = 178,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        maxGovernorMph = 70,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER, SleeperPackage.HIGH_AERO),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.REEFER_AUX_POWER,
        engineOptions = listOf(
            EngineOption("MP8 445 HP", "445 HP · mDRIVE 12-Spd", "1,860 lb-ft", 445, 1860, +0.3f, 0, 0),
            EngineOption("MP8 505 HP", "505 HP · mDRIVE HD", "1,950 lb-ft", 505, 1950, -0.1f, +1, 2_100),
        ),
    ),
    // 8. AMERICAS — International LT625 Used
    TruckDealershipListing(
        id = "intl_lt625_used",
        manufacturerId = "freightliner",
        manufacturerName = "International",
        country = "USA",
        region = TruckRegion.AMERICAS,
        name = "International LT625",
        subtitle = "Budget Second-Hand Sleeper · Lowest US maintenance multiplier",
        bestForRole = "Low-CapEx Fleet Expansion",
        tradeOffNote = "Cheap parts (0.80x) & $158/d overhead, slower 6% hill pull.",
        basePriceDollars = 19_200,
        condition = ListingCondition.CERTIFIED_USED,
        category = TruckCategory.AERO_LINEHAUL,
        chassisType = TruckChassisType.AERO_SLEEPER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        baseClassLabel = "6x4 Highway Sleeper",
        baseMpg = 8.2f,
        baseCruiseMph = 63,
        baseFuelCapacityGal = 220,
        baseTareWeightLbs = 17_400,
        baseGcwrLbs = 80_000,
        baseDragCoeff = 0.56f,
        baseTurningRadiusFt = 26.8f,
        reliabilityScore = 90,
        partsCostFactor = 0.80f,
        aCheckIntervalHours = 360,
        odometerMiles = 138_400,
        baseDailyOverheadDollars = 158,
        engineHealth = 84,
        tireHealth = 78,
        brakeHealth = 81,
        couplingHealth = 85,
        defaultRearRatio = RearAxleRatio.RATIO_264,
        tuningTier = TruckTuningTier.STAGE_1_UTILITY,
        maxGovernorMph = 68,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240),
        maxCablingTier = CablingPackage.REEFER_AUX_POWER,
        engineOptions = listOf(
            EngineOption("A26 430 HP", "430 HP · 12-Spd Auto", "1,650 lb-ft", 430, 1650, +0.4f, 0, 0),
            EngineOption("X15 500 HP", "500 HP · 12-Spd Auto", "1,850 lb-ft", 500, 1850, -0.2f, +2, 2_200),
        ),
    ),
    // 9. EUROPE — Scania S770 V8
    TruckDealershipListing(
        id = "scania_s770_new",
        manufacturerId = "scania",
        manufacturerName = "Scania AB",
        country = "Sweden",
        region = TruckRegion.EUROPE,
        name = "Scania S770 V8",
        subtitle = "16.4L Swedish V8 · 21.4 ft dock pivot + 68 mph mountain express",
        bestForRole = "Steep Grades & Tight Port Docks",
        tradeOffNote = "2,729 lb-ft V8 crushes climbs & tight bays, but 1.30x V8 parts & 300h A-checks.",
        basePriceDollars = 45_400,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.CABOVER_URBAN,
        chassisType = TruckChassisType.EURO_SCANDI_V8,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        baseClassLabel = "6x4 Euro V8 Cabover",
        baseMpg = 6.3f,
        baseCruiseMph = 68,
        baseFuelCapacityGal = 260,
        baseTareWeightLbs = 18_400,
        baseGcwrLbs = 104_000,
        baseDragCoeff = 0.60f,
        baseTurningRadiusFt = 21.4f,
        reliabilityScore = 92,
        partsCostFactor = 1.30f,
        aCheckIntervalHours = 300,
        odometerMiles = 0,
        baseDailyOverheadDollars = 242,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultRearRatio = RearAxleRatio.RATIO_325,
        defaultSleeper = SleeperPackage.DAY_CAB,
        tuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
        maxGovernorMph = 75,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("DC16 V8 660 HP", "660 HP · Opticruise V8", "2,434 lb-ft", 660, 2434, +0.3f, 0, 0),
            EngineOption("DC16 V8 770 HP", "770 HP · Opticruise V8", "2,729 lb-ft", 770, 2729, -0.4f, +3, 4_800),
        ),
    ),
    // 10. EUROPE — DAF XG+ 530
    TruckDealershipListing(
        id = "daf_xg_plus_new",
        manufacturerId = "daf",
        manufacturerName = "DAF Trucks",
        country = "Netherlands",
        region = TruckRegion.EUROPE,
        name = "DAF XG+ 530 Aero",
        subtitle = "Ultra-Light Dutch Cabover · 22.0 ft turn radius & 16.8k tare",
        bestForRole = "Tight Port Docks & Light Tare",
        tradeOffNote = "Lightest 16.8k tare & tight 22 ft turn radius, capped at 80k GCWR.",
        basePriceDollars = 34_900,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.CABOVER_URBAN,
        chassisType = TruckChassisType.EURO_AERO_CABOVER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        baseClassLabel = "6x2/6x4 Euro Cabover",
        baseMpg = 9.0f,
        baseCruiseMph = 67,
        baseFuelCapacityGal = 220,
        baseTareWeightLbs = 16_800,
        baseGcwrLbs = 80_000,
        baseDragCoeff = 0.55f,
        baseTurningRadiusFt = 22.0f,
        reliabilityScore = 94,
        partsCostFactor = 1.06f,
        aCheckIntervalHours = 430,
        odometerMiles = 0,
        baseDailyOverheadDollars = 188,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultAxleConfig = AxleConfiguration.AXLE_6X2,
        defaultSleeper = SleeperPackage.DAY_CAB,
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        maxGovernorMph = 71,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("MX-11 450 HP", "450 HP · TraXon 12", "1,695 lb-ft", 450, 1695, +0.3f, 0, 0),
            EngineOption("MX-13 530 HP", "530 HP · TraXon 12", "1,920 lb-ft", 530, 1920, -0.2f, +2, 2_500),
        ),
    ),
    // 11. EUROPE — Mercedes-Benz Actros L 1853
    TruckDealershipListing(
        id = "mercedes_actros_new",
        manufacturerId = "mercedes",
        manufacturerName = "Mercedes-Benz",
        country = "Germany",
        region = TruckRegion.EUROPE,
        name = "Mercedes Actros L 1853",
        subtitle = "German ProCabin Cabover · MirrorCam aero & 450h A-checks",
        bestForRole = "High-Speed Euro Harbor Corridors",
        tradeOffNote = "Fast 68 mph cruise & 22.2 ft urban turn; Euro import parts cost 1.12x.",
        basePriceDollars = 36_400,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.CABOVER_URBAN,
        chassisType = TruckChassisType.EURO_AERO_CABOVER,
        defaultLivery = VehicleLivery.GRAPHITE_STEALTH,
        baseClassLabel = "6x4 German ProCabin",
        baseMpg = 8.7f,
        baseCruiseMph = 68,
        baseFuelCapacityGal = 240,
        baseTareWeightLbs = 17_250,
        baseGcwrLbs = 84_000,
        baseDragCoeff = 0.54f,
        baseTurningRadiusFt = 22.2f,
        reliabilityScore = 96,
        partsCostFactor = 1.12f,
        aCheckIntervalHours = 450,
        odometerMiles = 0,
        baseDailyOverheadDollars = 196,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultSleeper = SleeperPackage.DAY_CAB,
        tuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
        maxGovernorMph = 74,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        engineOptions = listOf(
            EngineOption("OM471 480 HP", "480 HP · PowerShift 3", "1,770 lb-ft", 480, 1770, +0.3f, 0, 0),
            EngineOption("OM473 580 HP", "580 HP · PowerShift HD", "2,065 lb-ft", 580, 2065, -0.3f, +2, 3_200),
        ),
    ),
    // 12. EUROPE — MAN TGX Used
    TruckDealershipListing(
        id = "man_tgx_used",
        manufacturerId = "scania",
        manufacturerName = "MAN",
        country = "Germany",
        region = TruckRegion.EUROPE,
        name = "MAN TGX 18.640",
        subtitle = "Second-Hand German Cabover · High torque in tight urban yards",
        bestForRole = "Urban Heavy Freight",
        tradeOffNote = "640 HP fits tight 22.4 ft bays, yet parts cost 1.16x above US fleet trucks.",
        basePriceDollars = 29_800,
        condition = ListingCondition.CERTIFIED_USED,
        category = TruckCategory.CABOVER_URBAN,
        chassisType = TruckChassisType.EURO_SCANDI_V8,
        defaultLivery = VehicleLivery.GRAPHITE_STEALTH,
        baseClassLabel = "6x4 Euro Cabover",
        baseMpg = 7.4f,
        baseCruiseMph = 66,
        baseFuelCapacityGal = 240,
        baseTareWeightLbs = 17_700,
        baseGcwrLbs = 88_000,
        baseDragCoeff = 0.61f,
        baseTurningRadiusFt = 22.4f,
        reliabilityScore = 91,
        partsCostFactor = 1.16f,
        aCheckIntervalHours = 360,
        odometerMiles = 94_500,
        baseDailyOverheadDollars = 198,
        engineHealth = 86,
        tireHealth = 82,
        brakeHealth = 84,
        couplingHealth = 87,
        defaultSleeper = SleeperPackage.DAY_CAB,
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        maxGovernorMph = 70,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240),
        maxCablingTier = CablingPackage.REEFER_AUX_POWER,
        engineOptions = listOf(
            EngineOption("D26 520 HP", "520 HP · TipMatic", "1,950 lb-ft", 520, 1950, +0.4f, 0, 0),
            EngineOption("D38 640 HP", "640 HP · TipMatic HD", "2,210 lb-ft", 640, 2210, -0.5f, +2, 3_600),
        ),
    ),
    // 13. ASIA — Hino Profia 700 FS (Japan)
    TruckDealershipListing(
        id = "hino_profia_new",
        manufacturerId = "hino",
        manufacturerName = "Hino Motors",
        country = "Japan",
        region = TruckRegion.ASIA,
        name = "Hino Profia 700 FS",
        subtitle = "Japanese Port & Regional Champion · 98% uptime & 520h A-checks",
        bestForRole = "Maximum Uptime & Tight City Docks",
        tradeOffNote = "Tiny 20.6 ft turn & 0.78x parts, but lower 450 HP slows steep climbs.",
        basePriceDollars = 27_400,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.CABOVER_URBAN,
        chassisType = TruckChassisType.ASIA_HIGHWAY_CABOVER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        baseClassLabel = "6x4 Asian Cabover",
        baseMpg = 8.6f,
        baseCruiseMph = 63,
        baseFuelCapacityGal = 200,
        baseTareWeightLbs = 16_950,
        baseGcwrLbs = 78_000,
        baseDragCoeff = 0.58f,
        baseTurningRadiusFt = 20.6f,
        reliabilityScore = 98,
        partsCostFactor = 0.78f,
        aCheckIntervalHours = 520,
        odometerMiles = 0,
        baseDailyOverheadDollars = 152,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultSleeper = SleeperPackage.DAY_CAB,
        tuningTier = TruckTuningTier.STAGE_1_UTILITY,
        maxGovernorMph = 66,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240),
        maxCablingTier = CablingPackage.REEFER_AUX_POWER,
        engineOptions = listOf(
            EngineOption("E13C-YM 410 HP", "410 HP · ProShift 12", "1,590 lb-ft", 410, 1590, +0.4f, 0, 0),
            EngineOption("E13C-ZR 450 HP", "450 HP · ProShift 12", "1,710 lb-ft", 450, 1710, 0f, +1, 1_800),
        ),
    ),
    // 14. ASIA — Sinotruk Sitrak C9H 570 (China)
    TruckDealershipListing(
        id = "sitrak_c9h_new",
        manufacturerId = "sitrak",
        manufacturerName = "Sinotruk Sitrak",
        country = "China",
        region = TruckRegion.ASIA,
        name = "Sitrak C9H 570",
        subtitle = "Asian High-Power Value Cabover · 570 HP for under $26k",
        bestForRole = "Low-CapEx Heavy Regional Hauls",
        tradeOffNote = "Unmatched $45/HP buy-in & 21.8 ft bay pivot, shorter 330h A-check cycles.",
        basePriceDollars = 25_900,
        condition = ListingCondition.BRAND_NEW,
        category = TruckCategory.CABOVER_URBAN,
        chassisType = TruckChassisType.ASIA_HIGHWAY_CABOVER,
        defaultLivery = VehicleLivery.FACTORY_STANDARD,
        baseClassLabel = "6x4 Heavy Asian Cabover",
        baseMpg = 7.6f,
        baseCruiseMph = 64,
        baseFuelCapacityGal = 240,
        baseTareWeightLbs = 17_900,
        baseGcwrLbs = 90_000,
        baseDragCoeff = 0.62f,
        baseTurningRadiusFt = 21.8f,
        reliabilityScore = 89,
        partsCostFactor = 0.85f,
        aCheckIntervalHours = 330,
        odometerMiles = 0,
        baseDailyOverheadDollars = 166,
        engineHealth = 100,
        tireHealth = 100,
        brakeHealth = 100,
        couplingHealth = 100,
        defaultSleeper = SleeperPackage.DAY_CAB,
        tuningTier = TruckTuningTier.STAGE_1_UTILITY,
        maxGovernorMph = 67,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(180, 240),
        maxCablingTier = CablingPackage.REEFER_AUX_POWER,
        engineOptions = listOf(
            EngineOption("MC13 540 HP", "540 HP · ZF TraXon", "1,844 lb-ft", 540, 1844, +0.2f, 0, 0),
            EngineOption("MC13H 570 HP", "570 HP · ZF TraXon", "1,955 lb-ft", 570, 1955, -0.2f, +2, 1_900),
        ),
    ),
)

fun defaultTrailerMarketCatalog(): List<TrailerDealershipListing> = listOf(
    // 1. DRY VAN (Used + New)
    TrailerDealershipListing(
        id = "dealer_dry_van_used",
        name = "Dry Van 53' Fleet Spec",
        subtitle = "Second-Hand 53-ft van · delivers to Company Storage",
        priceDollars = 9_800,
        condition = ListingCondition.CERTIFIED_USED,
        bodyType = TrailerBodyType.DRY_VAN,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "Dry Van · General",
        capacityLabel = "45,000 lbs",
        tareWeightLbs = 14_300,
        maxPayloadLbs = 45_000,
        dailyOverheadDollars = 60,
        defaultCargoMode = TrailerCargoMode.PALLETIZED_DRY,
        bodyHealth = 84,
        axleBrakeHealth = 80,
        tireHealth = 79,
        dotDaysRemaining = 34,
    ),
    TrailerDealershipListing(
        id = "dealer_slate_van_new",
        name = "Anodized Express Van 53'",
        subtitle = "GPS-locked high-value dry van · +14% rate bonus",
        priceDollars = 15_200,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.DRY_VAN,
        livery = VehicleLivery.GRAPHITE_STEALTH,
        category = "Dry Van · High-Value",
        capacityLabel = "45,500 lbs",
        tareWeightLbs = 13_900,
        maxPayloadLbs = 45_500,
        dailyOverheadDollars = 72,
        defaultCargoMode = TrailerCargoMode.HIGH_VALUE_LOCK,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    // 2. REEFER (Thermo King Cold-Chain)
    TrailerDealershipListing(
        id = "dealer_arctic_reefer_new",
        name = "Utility 3000R Reefer 53'",
        subtitle = "Thermo King cold-chain trailer · +19% perishable rate",
        priceDollars = 21_400,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.REEFER,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "Reefer · Cold-Chain",
        capacityLabel = "44,000 lbs",
        tareWeightLbs = 15_400,
        maxPayloadLbs = 44_000,
        dailyOverheadDollars = 92,
        defaultCargoMode = TrailerCargoMode.COLD_CHAIN_INSULATED,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    TrailerDealershipListing(
        id = "dealer_pharma_reefer_new",
        name = "Wabash Bio-Pharma Reefer",
        subtitle = "Dual-zone cryogenic temp-lock · +29% medical rate",
        priceDollars = 25_800,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.REEFER,
        livery = VehicleLivery.ARCTIC_REEFER,
        category = "Reefer · Bio-Pharma",
        capacityLabel = "43,500 lbs",
        tareWeightLbs = 15_700,
        maxPayloadLbs = 43_500,
        dailyOverheadDollars = 104,
        defaultCargoMode = TrailerCargoMode.PHARMA_TEMP_LOCK,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    // 3. CURTAINSIDER (Euro / JIT Tautliner)
    TrailerDealershipListing(
        id = "dealer_euro_curtainsider_new",
        name = "Krone Profi Liner Curtainsider",
        subtitle = "Tri-axle Tautliner side-loader · +12% JIT factory drops",
        priceDollars = 16_900,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.CURTAINSIDER,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "Curtainsider · Side-Load",
        capacityLabel = "48,500 lbs",
        tareWeightLbs = 13_600,
        maxPayloadLbs = 48_500,
        dailyOverheadDollars = 76,
        defaultCargoMode = TrailerCargoMode.SIDE_LOAD_JIT,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    // 4. FLATBED (Used + Aluminum Spread-Tandem)
    TrailerDealershipListing(
        id = "dealer_steel_flatbed_used",
        name = "Fontaine 53' Steel Flatbed",
        subtitle = "Second-hand open deck · timber, rebar & tarped freight",
        priceDollars = 11_600,
        condition = ListingCondition.CERTIFIED_USED,
        bodyType = TrailerBodyType.FLATBED,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "Flatbed · Open Deck",
        capacityLabel = "48,000 lbs",
        tareWeightLbs = 11_900,
        maxPayloadLbs = 48_000,
        dailyOverheadDollars = 62,
        defaultCargoMode = TrailerCargoMode.LUMBER_TARPED,
        bodyHealth = 87,
        axleBrakeHealth = 82,
        tireHealth = 80,
        dotDaysRemaining = 38,
    ),
    TrailerDealershipListing(
        id = "dealer_coil_flatbed_new",
        name = "MAC Aluminum Coil Flatbed",
        subtitle = "Lightweight spread-tandem steel hauler · +16% coil rate",
        priceDollars = 17_400,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.FLATBED,
        livery = VehicleLivery.COBALT_FLEET,
        category = "Flatbed · Heavy Coil",
        capacityLabel = "52,000 lbs",
        tareWeightLbs = 10_600,
        maxPayloadLbs = 52_000,
        dailyOverheadDollars = 74,
        defaultCargoMode = TrailerCargoMode.STEEL_COIL_CHAIN,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    // 5. RGN LOWBOY (Heavy Haul Tri-Axle)
    TrailerDealershipListing(
        id = "dealer_rgn_lowboy_new",
        name = "Talbert 55-Ton RGN Lowboy",
        subtitle = "Tri-axle hydraulic gooseneck · excavators & transformers",
        priceDollars = 31_500,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.LOWBOY,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "RGN Lowboy · Oversize",
        capacityLabel = "92,000 lbs",
        tareWeightLbs = 19_800,
        maxPayloadLbs = 92_000,
        dailyOverheadDollars = 138,
        defaultCargoMode = TrailerCargoMode.HEAVY_EXCAVATOR,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    // 6. TANKER & HAZMAT
    TrailerDealershipListing(
        id = "dealer_diesel_tanker_used",
        name = "Regional Fuel Tanker",
        subtitle = "Second-Hand 8,800-gal aluminum tanker · delivers to Storage",
        priceDollars = 14_400,
        condition = ListingCondition.CERTIFIED_USED,
        bodyType = TrailerBodyType.FUEL_TANKER,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "Tanker · Bulk Fuel",
        capacityLabel = "8,800 gal",
        tareWeightLbs = 12_800,
        maxPayloadLbs = 46_000,
        dailyOverheadDollars = 84,
        defaultCargoMode = TrailerCargoMode.DIESEL_BULK,
        bodyHealth = 86,
        axleBrakeHealth = 81,
        tireHealth = 80,
        dotDaysRemaining = 29,
    ),
    TrailerDealershipListing(
        id = "dealer_hazmat_tanker_new",
        name = "Titanium Hazmat Tanker",
        subtitle = "Pressurized stainless tanker · +24% chemical rate",
        priceDollars = 22_800,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.FUEL_TANKER,
        livery = VehicleLivery.TITANIUM_CHEM,
        category = "Tanker · Hazmat",
        capacityLabel = "9,600 gal",
        tareWeightLbs = 13_100,
        maxPayloadLbs = 49_000,
        dailyOverheadDollars = 105,
        defaultCargoMode = TrailerCargoMode.HAZMAT_SOLVENT,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
    // 7. ISO CONTAINER CHASSIS
    TrailerDealershipListing(
        id = "dealer_port_container_new",
        name = "CIMC 40' ISO Port Container",
        subtitle = "Intermodal skeletal chassis + 40' High-Cube import box",
        priceDollars = 13_900,
        condition = ListingCondition.BRAND_NEW,
        bodyType = TrailerBodyType.CONTAINER_CHASSIS,
        livery = VehicleLivery.FACTORY_STANDARD,
        category = "Container · Intermodal",
        capacityLabel = "44,800 lbs",
        tareWeightLbs = 10_400,
        maxPayloadLbs = 44_800,
        dailyOverheadDollars = 68,
        defaultCargoMode = TrailerCargoMode.PORT_IMPORT_40HC,
        bodyHealth = 100,
        axleBrakeHealth = 100,
        tireHealth = 100,
        dotDaysRemaining = 90,
    ),
)

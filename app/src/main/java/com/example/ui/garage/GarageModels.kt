package com.example.ui.garage

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.R
import com.example.ui.fuel.FuelStorageState
import com.example.ui.fuel.FuelStorageTab
import com.example.ui.fuel.HIGHWAY_RETAIL_DIESEL_PER_GAL
import com.example.ui.fuel.HIGHWAY_RETAIL_OIL_PER_QT
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import kotlin.math.roundToInt

enum class TruckRegion(
    val label: String,
    val badge: String,
) {
    AMERICAS("Americas", "USA"),
    EUROPE("Europe", "EUR"),
    ASIA("Asia", "ASIA"),
}

enum class TruckChassisType(
    val storageKey: String,
    @param:DrawableRes val drawableRes: Int,
    val aspectRatio: Float,
    val cabWallRatio: Float,
) {
    AERO_SLEEPER(
        storageKey = "aero_sleeper",
        drawableRes = R.drawable.img_truck_aero_sleeper,
        aspectRatio = 720f / 328f,
        cabWallRatio = 0.343f,
    ),
    HEAVY_HAULER(
        storageKey = "heavy_hauler",
        drawableRes = R.drawable.img_truck_heavy_hauler,
        aspectRatio = 720f / 350f,
        cabWallRatio = 0.329f,
    ),
    US_EXTREME_TRIDEM(
        storageKey = "us_extreme_tridem",
        drawableRes = R.drawable.img_truck_us_extreme_tridem,
        aspectRatio = 720f / 341f,
        cabWallRatio = 0.547f,
    ),
    EURO_AERO_CABOVER(
        storageKey = "euro_aero_cabover",
        drawableRes = R.drawable.img_truck_euro_daf_cabover,
        aspectRatio = 580f / 353f,
        cabWallRatio = 0.495f,
    ),
    EURO_SCANDI_V8(
        storageKey = "euro_scandi_v8",
        drawableRes = R.drawable.img_truck_euro_scania_v8,
        aspectRatio = 580f / 323f,
        cabWallRatio = 0.560f,
    ),
    ASIA_HIGHWAY_CABOVER(
        storageKey = "asia_highway_cabover",
        drawableRes = R.drawable.img_truck_asia_cabover,
        aspectRatio = 580f / 326f,
        cabWallRatio = 0.545f,
    ),
}

enum class TrailerBodyType(
    val storageKey: String,
    @param:DrawableRes val drawableRes: Int,
    val aspectRatio: Float,
    val heightToTruckRatio: Float,
    val noseInsetRatio: Float,
    val displayCategory: String,
    val mpgDragPenalty: Float,
    val pairingHint: String,
) {
    DRY_VAN(
        storageKey = "dry_van",
        drawableRes = R.drawable.img_trailer_dry_van,
        aspectRatio = 760f / 228f,
        heightToTruckRatio = 1.116f,
        noseInsetRatio = 0.004f,
        displayCategory = "Dry Van",
        mpgDragPenalty = 1.10f,
        pairingHint = "Universal 53' general cargo box · compatible with any 4x2, 6x2, or 6x4 highway tractor.",
    ),
    REEFER(
        storageKey = "reefer",
        drawableRes = R.drawable.img_trailer_reefer,
        aspectRatio = 760f / 259f,
        heightToTruckRatio = 1.125f,
        noseInsetRatio = 0.015f,
        displayCategory = "Reefer",
        mpgDragPenalty = 1.28f,
        pairingHint = "Nose-mount Thermo King unit · pairs best with 4-Line Reefer Aux cabling for cold-chain yield.",
    ),
    CURTAINSIDER(
        storageKey = "curtainsider",
        drawableRes = R.drawable.img_trailer_curtainsider,
        aspectRatio = 760f / 406f,
        heightToTruckRatio = 1.116f,
        noseInsetRatio = 0.008f,
        displayCategory = "Curtainsider",
        mpgDragPenalty = 1.15f,
        pairingHint = "Side-curtain Tautliner for rapid forklift unloading · ideal for agile European & Asian cabovers.",
    ),
    FUEL_TANKER(
        storageKey = "fuel_tanker",
        drawableRes = R.drawable.img_trailer_fuel_tanker,
        aspectRatio = 760f / 228f,
        heightToTruckRatio = 1.087f,
        noseInsetRatio = 0.022f,
        displayCategory = "Tanker",
        mpgDragPenalty = 1.32f,
        pairingHint = "Liquid surge baffling & hazmat valves · 6x4 Tandem stability recommended at full liquid weight.",
    ),
    FLATBED(
        storageKey = "flatbed",
        drawableRes = R.drawable.img_trailer_flatbed,
        aspectRatio = 760f / 225f,
        heightToTruckRatio = 0.960f,
        noseInsetRatio = 0.020f,
        displayCategory = "Flatbed",
        mpgDragPenalty = 0.95f,
        pairingHint = "Low-drag open aluminum/steel deck · handles high-density coils, pipe, and structural lumber.",
    ),
    LOWBOY(
        storageKey = "lowboy",
        drawableRes = R.drawable.img_trailer_lowboy,
        aspectRatio = 760f / 178f,
        heightToTruckRatio = 0.720f,
        noseInsetRatio = 0.065f,
        displayCategory = "RGN Lowboy",
        mpgDragPenalty = 1.65f,
        pairingHint = "Tri-axle detachable gooseneck · requires heavy 6x4 or 8x4 Tridem GCWR & Full 5-Line wet-kit cabling.",
    ),
    CONTAINER_CHASSIS(
        storageKey = "container_chassis",
        drawableRes = R.drawable.img_trailer_container,
        aspectRatio = 760f / 235f,
        heightToTruckRatio = 1.080f,
        noseInsetRatio = 0.032f,
        displayCategory = "Container",
        mpgDragPenalty = 1.22f,
        pairingHint = "40' ISO intermodal twist-lock frame · pairs cleanly with tight-turn port cabovers.",
    ),
}

enum class TruckCategory(
    val label: String,
) {
    AERO_LINEHAUL("Aero Linehaul"),
    CABOVER_URBAN("Cabover Urban"),
    HEAVY_VOCATIONAL("Heavy / Mountain"),
}

enum class AxleConfiguration(
    val storageKey: String,
    val label: String,
    val detail: String,
    val tareDeltaLbs: Int,
    val mpgDelta: Float,
    val gcwrDeltaLbs: Int,
    val turnDeltaFt: Float,
    val priceDeltaDollars: Int,
) {
    AXLE_6X2(
        storageKey = "6x2",
        label = "6x2 Lift-Axle",
        detail = "+0.4 MPG flat · -420 lbs tare · lower grade grip",
        tareDeltaLbs = -420,
        mpgDelta = 0.38f,
        gcwrDeltaLbs = -4_000,
        turnDeltaFt = -0.8f,
        priceDeltaDollars = -1_400,
    ),
    AXLE_6X4(
        storageKey = "6x4",
        label = "6x4 Tandem",
        detail = "Balanced traction & 80k+ highway stability",
        tareDeltaLbs = 0,
        mpgDelta = 0f,
        gcwrDeltaLbs = 0,
        turnDeltaFt = 0f,
        priceDeltaDollars = 0,
    ),
    AXLE_8X4(
        storageKey = "8x4",
        label = "8x4 Tridem",
        detail = "+24k lbs GCWR · extreme hill grip · wider turn",
        tareDeltaLbs = 1_900,
        mpgDelta = -0.65f,
        gcwrDeltaLbs = 24_000,
        turnDeltaFt = 3.5f,
        priceDeltaDollars = 5_800,
    ),
}

enum class RearAxleRatio(
    val storageKey: String,
    val label: String,
    val detail: String,
    val mpgDelta: Float,
    val climbDeltaMph: Int,
    val priceDeltaDollars: Int,
) {
    RATIO_264(
        storageKey = "2.64",
        label = "2.64 Overdrive",
        detail = "Low highway RPM (+0.55 MPG) · slower hills",
        mpgDelta = 0.55f,
        climbDeltaMph = -5,
        priceDeltaDollars = 0,
    ),
    RATIO_325(
        storageKey = "3.25",
        label = "3.25 Balanced",
        detail = "All-around regional & interstate ratio",
        mpgDelta = 0f,
        climbDeltaMph = 0,
        priceDeltaDollars = 450,
    ),
    RATIO_391(
        storageKey = "3.91",
        label = "3.91 Heavy Pull",
        detail = "+8 mph steep grade climb · higher diesel burn",
        mpgDelta = -0.65f,
        climbDeltaMph = 8,
        priceDeltaDollars = 1_200,
    ),
}

enum class SleeperPackage(
    val storageKey: String,
    val label: String,
    val detail: String,
    val tareDeltaLbs: Int,
    val dragDelta: Float,
    val turnDeltaFt: Float,
    val priceDeltaDollars: Int,
) {
    DAY_CAB(
        storageKey = "day",
        label = "Day Cab",
        detail = "-650 lbs tare · -3.2 ft tight dock turning",
        tareDeltaLbs = -650,
        dragDelta = 0.025f,
        turnDeltaFt = -3.2f,
        priceDeltaDollars = -1_600,
    ),
    MID_SLEEPER(
        storageKey = "72in",
        label = "72\" Sleeper",
        detail = "Overnight haul cab · standard aero & wheelbase",
        tareDeltaLbs = 0,
        dragDelta = 0f,
        turnDeltaFt = 0f,
        priceDeltaDollars = 0,
    ),
    HIGH_AERO(
        storageKey = "86in",
        label = "86\" High-Roof Aero",
        detail = "-0.045 Cd roof fairing · best highway aero",
        tareDeltaLbs = 450,
        dragDelta = -0.045f,
        turnDeltaFt = 1.2f,
        priceDeltaDollars = 2_600,
    ),
}

enum class CablingPackage(
    val storageKey: String,
    val label: String,
    val shortLabel: String,
    val detail: String,
    val coilCount: Int,
    val rateBonusPct: Int,
    val priceDeltaDollars: Int,
    val accentColor: Color,
) {
    STANDARD_7WAY(
        storageKey = "std_7way",
        label = "Standard 7-Way Coils",
        shortLabel = "Std 3-Line",
        detail = "Dual air lines + 7-pin lighting on factory pogo rack",
        coilCount = 3,
        rateBonusPct = 0,
        priceDeltaDollars = 0,
        accentColor = Color(0xFF94A3B8),
    ),
    REEFER_AUX_POWER(
        storageKey = "reefer_aux",
        label = "Reefer & ABS Aux Bundle",
        shortLabel = "4-Line Aux",
        detail = "Adds high-amp reefer DC line + green ABS sensor (+4% cold/tech yield)",
        coilCount = 4,
        rateBonusPct = 4,
        priceDeltaDollars = 1_150,
        accentColor = Color(0xFF22D3EE),
    ),
    FULL_TELEMETRY_HYDRAULIC(
        storageKey = "full_telemetry",
        label = "Full Telemetry & Wet-Kit Rack",
        shortLabel = "Full 5-Line",
        detail = "Twin air, smart ABS telemetry, reefer power & hydraulic wet-kit (+9% specialized yield)",
        coilCount = 5,
        rateBonusPct = 9,
        priceDeltaDollars = 2_450,
        accentColor = HighwayGold,
    ),
}

enum class TruckTuningTier(
    val storageKey: String,
    val level: Int,
    val label: String,
    val engineeringReason: String,
    val accentColor: Color,
) {
    STAGE_1_UTILITY(
        storageKey = "stage_1",
        level = 1,
        label = "Stage 1 · Utility Cap",
        engineeringReason = "Lighter cooling & short frame cap tuning at base ECU economy map",
        accentColor = Color(0xFF94A3B8),
    ),
    STAGE_2_COMMERCIAL(
        storageKey = "stage_2",
        level = 2,
        label = "Stage 2 · Commercial Pro",
        engineeringReason = "Reinforced frame & intercooler unlock aero skirts & extended tanks",
        accentColor = ElectricCyan,
    ),
    STAGE_3_FLAGSHIP(
        storageKey = "stage_3",
        level = 3,
        label = "Stage 3 · Uncapped Flagship",
        engineeringReason = "Heavy double-rail chassis & twin-circuit radiator support full tuning",
        accentColor = HighwayGold,
    ),
}

enum class TruckPartZone(val label: String) {
    POWERTRAIN("Powertrain & Cooling"),
    CHASSIS_RUNNING("Axles, Brakes & Tires"),
    TANKS_CABLING("Tanks, Cabling & Hitch"),
}

enum class TruckPartType(
    val storageKey: String,
    val label: String,
    val detail: String,
    val zone: TruckPartZone,
    val repairCostPerPoint: Int,
) {
    ENGINE_BLOCK(
        storageKey = "engine_block",
        label = "Engine Block & Pistons",
        detail = "Cylinder compression, oil pressure & main bearings",
        zone = TruckPartZone.POWERTRAIN,
        repairCostPerPoint = 14,
    ),
    TURBO_INTERCOOLER(
        storageKey = "turbo_intercooler",
        label = "Turbo & Intercooler",
        detail = "Boost spool efficiency & charge-air cooling",
        zone = TruckPartZone.POWERTRAIN,
        repairCostPerPoint = 10,
    ),
    TRANSMISSION_CLUTCH(
        storageKey = "transmission_clutch",
        label = "Transmission & Clutch",
        detail = "Gearbox synchros, shift actuator & clutch pack",
        zone = TruckPartZone.POWERTRAIN,
        repairCostPerPoint = 11,
    ),
    COOLING_EXHAUST(
        storageKey = "cooling_exhaust",
        label = "Radiator, DPF & DEF",
        detail = "Coolant flow, EGR valve & emissions aftertreatment",
        zone = TruckPartZone.POWERTRAIN,
        repairCostPerPoint = 8,
    ),
    STEER_DRIVE_TIRES(
        storageKey = "steer_drive_tires",
        label = "Steer & Drive Tires",
        detail = "Tread depth & alignment across all tractor axles",
        zone = TruckPartZone.CHASSIS_RUNNING,
        repairCostPerPoint = 9,
    ),
    AIR_BRAKES(
        storageKey = "air_brakes",
        label = "Air Brakes & Chambers",
        detail = "Slack adjusters, drums, pads & dual air compressor",
        zone = TruckPartZone.CHASSIS_RUNNING,
        repairCostPerPoint = 8,
    ),
    AXLE_SUSPENSION(
        storageKey = "axle_suspension",
        label = "Axles, Hubs & Air Bags",
        detail = "Differential gears, wheel bearings & air suspension",
        zone = TruckPartZone.CHASSIS_RUNNING,
        repairCostPerPoint = 9,
    ),
    FUEL_TANKS_LINES(
        storageKey = "fuel_tanks_lines",
        label = "Fuel Tanks & Injectors",
        detail = "Saddle tank seals, lift pump & high-pressure rail",
        zone = TruckPartZone.TANKS_CABLING,
        repairCostPerPoint = 7,
    ),
    CABLING_AIR_LINES(
        storageKey = "cabling_air_lines",
        label = "Gladhand Air & 7-Way Lines",
        detail = "Coiled tractor-trailer air hoses, ABS bus & aux cabling",
        zone = TruckPartZone.TANKS_CABLING,
        repairCostPerPoint = 5,
    ),
    FIFTH_WHEEL_FRAME(
        storageKey = "fifth_wheel_frame",
        label = "Fifth-Wheel & Frame",
        detail = "Kingpin locking jaws, slide rails & crossmembers",
        zone = TruckPartZone.TANKS_CABLING,
        repairCostPerPoint = 7,
    ),
}

enum class TrailerPartType(
    val storageKey: String,
    val label: String,
    val detail: String,
    val repairCostPerPoint: Int,
) {
    BODY_STRUCTURE(
        storageKey = "body_structure",
        label = "Box / Tank Shell & Seals",
        detail = "Sidewalls, pressurized barrel, roof rivets & rear door seals",
        repairCostPerPoint = 10,
    ),
    TANDEM_AXLES(
        storageKey = "tandem_axles",
        label = "Tandem Axles & Air Ride",
        detail = "Slider subframe, hub oil seals & air springs",
        repairCostPerPoint = 9,
    ),
    TRAILER_BRAKES(
        storageKey = "trailer_brakes",
        label = "Trailer Brakes & Relay Valves",
        detail = "Brake shoes, S-cams & spring parking chambers",
        repairCostPerPoint = 8,
    ),
    TRAILER_TIRES(
        storageKey = "trailer_tires",
        label = "Trailer Dual Tires (8x)",
        detail = "Tandem tread wear, valve stems & casing pressure",
        repairCostPerPoint = 9,
    ),
    KINGPIN_LANDING_GEAR(
        storageKey = "kingpin_landing_gear",
        label = "Kingpin & Landing Gear",
        detail = "Upper coupler plate & two-speed crank legs",
        repairCostPerPoint = 7,
    ),
    TRAILER_WIRING_LIGHTS(
        storageKey = "trailer_wiring_lights",
        label = "7-Way ABS & LED Harness",
        detail = "Nosebox receptacle, ABS modulator & clearance lights",
        repairCostPerPoint = 5,
    ),
}

enum class VehicleLivery(
    val storageKey: String,
    val label: String,
    val accentColor: Color,
    val bodyCoatColor: Color,
    private val tintR: Float,
    private val tintG: Float,
    private val tintB: Float,
) {
    FACTORY_STANDARD(
        storageKey = "factory",
        label = "Fleet White",
        accentColor = ElectricCyan,
        bodyCoatColor = Color(0xFFE2E8F0),
        tintR = 1f,
        tintG = 1f,
        tintB = 1f,
    ),
    GOLD_CLASSIC(
        storageKey = "gold_classic",
        label = "Amber Gold",
        accentColor = HighwayGold,
        bodyCoatColor = Color(0xFFD97706),
        tintR = 1.15f,
        tintG = 0.78f,
        tintB = 0.18f,
    ),
    COBALT_FLEET(
        storageKey = "cobalt_fleet",
        label = "Cobalt Blue",
        accentColor = Color(0xFF38BDF8),
        bodyCoatColor = Color(0xFF1D4ED8),
        tintR = 0.26f,
        tintG = 0.56f,
        tintB = 1.18f,
    ),
    CRIMSON_HEAVY(
        storageKey = "crimson_heavy",
        label = "Copper Crimson",
        accentColor = Color(0xFFF97316),
        bodyCoatColor = Color(0xFFB91C1C),
        tintR = 1.16f,
        tintG = 0.28f,
        tintB = 0.24f,
    ),
    ARCTIC_REEFER(
        storageKey = "arctic_reefer",
        label = "Arctic Cyan",
        accentColor = Color(0xFF22D3EE),
        bodyCoatColor = Color(0xFF0891B2),
        tintR = 0.28f,
        tintG = 0.92f,
        tintB = 1.08f,
    ),
    GRAPHITE_STEALTH(
        storageKey = "graphite_stealth",
        label = "Graphite Slate",
        accentColor = Color(0xFFA78BFA),
        bodyCoatColor = Color(0xFF334155),
        tintR = 0.42f,
        tintG = 0.46f,
        tintB = 0.55f,
    ),
    TITANIUM_CHEM(
        storageKey = "titanium_chem",
        label = "Emerald Titanium",
        accentColor = Color(0xFF17B26A),
        bodyCoatColor = Color(0xFF047857),
        tintR = 0.24f,
        tintG = 0.88f,
        tintB = 0.54f,
    );

    fun toColorFilter(): ColorFilter? {
        if (this == FACTORY_STANDARD) return null
        // High-desaturation metallic coat tint shifts silver-white factory panels cleanly
        // into rich fleet paint while keeping dark grilles, windows & shadows naturally dark.
        val desat = 0.94f
        val inv = 1f - desat
        val lumR = 0.299f * desat
        val lumG = 0.587f * desat
        val lumB = 0.114f * desat
        val matrix = ColorMatrix(
            floatArrayOf(
                (inv + lumR) * tintR, lumG * tintR, lumB * tintR, 0f, 0f,
                lumR * tintG, (inv + lumG) * tintG, lumB * tintG, 0f, 0f,
                lumR * tintB, lumG * tintB, (inv + lumB) * tintB, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        return ColorFilter.colorMatrix(matrix)
    }
}

enum class GarageTruckFilter {
    ALL,
    COUPLED,
    SOLO,
}

enum class StorageTrailerFilter {
    ALL,
    IN_STORAGE,
    DEPLOYED,
}

enum class TruckDetailTab {
    HITCH_DISPATCH,
    TUNING_RULES,
    SERVICE_SPECS,
}

enum class TrailerDetailTab {
    ASSIGNMENT_CONFIG,
    MAINTENANCE_SPECS,
}

enum class WorkshopVehicleFilter {
    ALL,
    TRACTORS,
    TRAILERS,
}

enum class WorkshopBayTab {
    REPAIR_PARTS,
    VISUALS_TUNING,
}

enum class DispatchPolicy(
    val storageKey: String,
    val label: String,
    val summary: String,
    val mpgMultiplier: Float,
    val wearLabel: String,
    val accentColor: Color,
) {
    ECO_FLEET(
        storageKey = "eco",
        label = "Eco Fleet",
        summary = "+11% MPG · -15% tire & engine wear",
        mpgMultiplier = 1.11f,
        wearLabel = "-15% Wear",
        accentColor = Color(0xFF17B26A),
    ),
    BALANCED_LINEHAUL(
        storageKey = "balanced",
        label = "Balanced",
        summary = "Standard schedule · baseline fuel & wear",
        mpgMultiplier = 1.00f,
        wearLabel = "Baseline",
        accentColor = ElectricCyan,
    ),
    EXPRESS_PRIORITY(
        storageKey = "express",
        label = "Express",
        summary = "+14% haul pace · +18% fuel & tire load",
        mpgMultiplier = 0.86f,
        wearLabel = "+18% Wear",
        accentColor = HighwayGold,
    ),
}

enum class NightWeatherPolicy(
    val storageKey: String,
    val label: String,
    val detail: String,
) {
    ALL_HOURS(
        storageKey = "all_hours",
        label = "24/7 Dispatch",
        detail = "Max utilization · standard night risk",
    ),
    DAYLIGHT_SAFE_HOLD(
        storageKey = "daylight_hold",
        label = "Weather Hold",
        detail = "Pause in storms · -40% incident risk",
    ),
}

enum class TruckUpgradeId(
    val storageKey: String,
    val title: String,
    val specDelta: String,
    val costDollars: Int,
    val requiredTierLevel: Int,
    val mpgBonus: Float = 0f,
    val gcwrBonusLbs: Int = 0,
    val fuelCapBonusGal: Int = 0,
    val wearReductionPct: Int = 0,
) {
    ECU_ECO_MAP(
        storageKey = "ecu_map",
        title = "ECU Torque & Fuel Map",
        specDelta = "+0.6 MPG · Smoother grade pull",
        costDollars = 1_800,
        requiredTierLevel = 1,
        mpgBonus = 0.6f,
    ),
    AERO_SIDE_SKIRTS(
        storageKey = "aero_skirts",
        title = "Fairing & Side Skirts",
        specDelta = "+0.5 MPG · -5% highway drag",
        costDollars = 1_200,
        requiredTierLevel = 2,
        mpgBonus = 0.5f,
    ),
    LONG_RANGE_TANKS(
        storageKey = "long_tanks",
        title = "Dual 150-Gal Tanks",
        specDelta = "+60 gal capacity · fewer stops",
        costDollars = 1_600,
        requiredTierLevel = 2,
        fuelCapBonusGal = 60,
    ),
    HEAVY_FIFTH_WHEEL(
        storageKey = "heavy_fifth",
        title = "Air-Slide 5th Wheel Pro",
        specDelta = "+4,000 lbs GCWR · -10% hitch wear",
        costDollars = 2_400,
        requiredTierLevel = 3,
        gcwrBonusLbs = 4_000,
        wearReductionPct = 10,
    ),
}

enum class TrailerCargoMode(
    val storageKey: String,
    val title: String,
    val detail: String,
    val rateBonusLabel: String,
    val forBodyType: TrailerBodyType,
) {
    // 1. DRY VAN
    PALLETIZED_DRY(
        storageKey = "palletized_dry",
        title = "Palletized Freight",
        detail = "Fast dock turnarounds · general dry cargo",
        rateBonusLabel = "Standard Rate",
        forBodyType = TrailerBodyType.DRY_VAN,
    ),
    HIGH_VALUE_LOCK(
        storageKey = "high_value",
        title = "High-Value Seal",
        detail = "GPS padlock & telemetry · +14% contract rate",
        rateBonusLabel = "+14% Rate",
        forBodyType = TrailerBodyType.DRY_VAN,
    ),
    LTL_MULTI_STOP(
        storageKey = "ltl_multi",
        title = "LTL Load Bars",
        detail = "Multi-drop partitions · +9% urban hub yield",
        rateBonusLabel = "+9% Yield",
        forBodyType = TrailerBodyType.DRY_VAN,
    ),

    // 2. REEFER (Cold-Chain)
    COLD_CHAIN_INSULATED(
        storageKey = "cold_chain",
        title = "Cold-Chain Produce (34°F)",
        detail = "Active Thermo-King monitoring · +19% perishable rate",
        rateBonusLabel = "+19% Rate",
        forBodyType = TrailerBodyType.REEFER,
    ),
    DEEP_FREEZE_MEAT(
        storageKey = "deep_freeze",
        title = "Deep-Freeze (-20°F)",
        detail = "Continuous cryogenic airflow · +23% frozen freight",
        rateBonusLabel = "+23% Rate",
        forBodyType = TrailerBodyType.REEFER,
    ),
    PHARMA_TEMP_LOCK(
        storageKey = "pharma_lock",
        title = "Bio-Pharma Temp-Lock",
        detail = "Dual-sensor validated thermal log · +29% contract rate",
        rateBonusLabel = "+29% Rate",
        forBodyType = TrailerBodyType.REEFER,
    ),

    // 3. CURTAINSIDER (Tautliner)
    SIDE_LOAD_JIT(
        storageKey = "side_load_jit",
        title = "Automotive JIT Side-Load",
        detail = "Rapid dual-side forklift dock drops · +12% contract rate",
        rateBonusLabel = "+12% Rate",
        forBodyType = TrailerBodyType.CURTAINSIDER,
    ),
    BEVERAGE_PALLETS(
        storageKey = "beverage_pallets",
        title = "Heavy Beverage Pallets",
        detail = "Buckle-tensioned high-density stacks · +10% yield",
        rateBonusLabel = "+10% Yield",
        forBodyType = TrailerBodyType.CURTAINSIDER,
    ),
    INDUSTRIAL_WRAPPED(
        storageKey = "industrial_wrapped",
        title = "Side-Craned Machinery",
        detail = "Sliding roof & side pillars · +16% contract rate",
        rateBonusLabel = "+16% Rate",
        forBodyType = TrailerBodyType.CURTAINSIDER,
    ),

    // 4. FUEL & CHEMICAL TANKER
    DIESEL_BULK(
        storageKey = "diesel_bulk",
        title = "Ultra-Low Sulfur Diesel",
        detail = "Regional station runs · low corrosion",
        rateBonusLabel = "Standard Rate",
        forBodyType = TrailerBodyType.FUEL_TANKER,
    ),
    JET_A_AVIATION(
        storageKey = "jet_a",
        title = "Jet-A Aviation Prep",
        detail = "Filtered manifolds · +18% airport contracts",
        rateBonusLabel = "+18% Rate",
        forBodyType = TrailerBodyType.FUEL_TANKER,
    ),
    HAZMAT_SOLVENT(
        storageKey = "hazmat_solvent",
        title = "Chemical Grade Seal",
        detail = "Pressurized vapor valves · +24% rate, +wear",
        rateBonusLabel = "+24% Rate",
        forBodyType = TrailerBodyType.FUEL_TANKER,
    ),

    // 5. FLATBED
    STEEL_COIL_CHAIN(
        storageKey = "steel_coil",
        title = "Steel Coils & Chain Binders",
        detail = "Heavy grade-100 chains & dunnage · +16% rate",
        rateBonusLabel = "+16% Rate",
        forBodyType = TrailerBodyType.FLATBED,
    ),
    LUMBER_TARPED(
        storageKey = "lumber_tarped",
        title = "Tarped Timber & Pipe",
        detail = "8-ft drop lumber tarps · +11% construction yield",
        rateBonusLabel = "+11% Yield",
        forBodyType = TrailerBodyType.FLATBED,
    ),
    OVERSIZE_CRATE(
        storageKey = "oversize_crate",
        title = "Industrial Fabrication Frame",
        detail = "Wide-load flags & winch straps · +20% rate",
        rateBonusLabel = "+20% Rate",
        forBodyType = TrailerBodyType.FLATBED,
    ),

    // 6. RGN LOWBOY
    HEAVY_EXCAVATOR(
        storageKey = "heavy_excavator",
        title = "Yellow Iron Excavators",
        detail = "Hydraulic gooseneck ramp load · +32% oversize rate",
        rateBonusLabel = "+32% Rate",
        forBodyType = TrailerBodyType.LOWBOY,
    ),
    WIND_TURBINE_MODULE(
        storageKey = "wind_turbine",
        title = "Wind Energy Drivetrain",
        detail = "Tri-axle weight distribution · +38% project rate",
        rateBonusLabel = "+38% Rate",
        forBodyType = TrailerBodyType.LOWBOY,
    ),
    GRID_TRANSFORMER(
        storageKey = "grid_transformer",
        title = "Permitted 100k+ Transformer",
        detail = "Requires 8x4 / high-GCWR tractor · +42% heavy haul",
        rateBonusLabel = "+42% Rate",
        forBodyType = TrailerBodyType.LOWBOY,
    ),

    // 7. ISO CONTAINER CHASSIS
    PORT_IMPORT_40HC(
        storageKey = "port_import",
        title = "40' High-Cube Port Import",
        detail = "Twist-lock dock shuttle · +13% harbor yield",
        rateBonusLabel = "+13% Rate",
        forBodyType = TrailerBodyType.CONTAINER_CHASSIS,
    ),
    INTERMODAL_RAIL(
        storageKey = "intermodal_rail",
        title = "Domestic Rail Intermodal",
        detail = "Fast yard drayage turns · +10% corridor rate",
        rateBonusLabel = "+10% Rate",
        forBodyType = TrailerBodyType.CONTAINER_CHASSIS,
    ),
    REEFER_PLUG_BOX(
        storageKey = "reefer_plug_box",
        title = "Maritime Reefer Container",
        detail = "Genset auxiliary hookup · +21% port cold freight",
        rateBonusLabel = "+21% Rate",
        forBodyType = TrailerBodyType.CONTAINER_CHASSIS,
    ),
}

enum class TrailerTireRule(
    val storageKey: String,
    val label: String,
    val detail: String,
) {
    STANDARD_100_PSI(
        storageKey = "std_100",
        label = "100 PSI Balanced",
        detail = "Even tread wear across tandem axles",
    ),
    HEAVY_LOAD_110_PSI(
        storageKey = "heavy_110",
        label = "110 PSI Heavy",
        detail = "Supports max gross cargo weight",
    ),
    LOW_ROLL_ECO(
        storageKey = "low_roll",
        label = "Low-Roll Spec",
        detail = "+0.3 tractor MPG on long interstates",
    ),
}

data class FleetDriver(
    val id: String,
    val name: String,
    val specialty: String,
    val safetyScore: Int,
    val dailyWageDollars: Int,
)

fun defaultFleetDrivers(): List<FleetDriver> = listOf(
    FleetDriver(
        id = "m_vance",
        name = "Marcus Vance",
        specialty = "Long-Haul Certified",
        safetyScore = 95,
        dailyWageDollars = 320,
    ),
    FleetDriver(
        id = "d_morales",
        name = "Diana Morales",
        specialty = "Hazmat & Tanker Endorsed",
        safetyScore = 92,
        dailyWageDollars = 365,
    ),
    FleetDriver(
        id = "k_patel",
        name = "Kiran Patel",
        specialty = "Eco Linehaul Specialist",
        safetyScore = 97,
        dailyWageDollars = 340,
    ),
)

fun defaultTruckPartMap(
    engineHealth: Int = 94,
    tireHealth: Int = 86,
    brakeHealth: Int = 91,
    couplingHealth: Int = 96,
): Map<TruckPartType, Int> = mapOf(
    TruckPartType.ENGINE_BLOCK to engineHealth.coerceIn(10, 100),
    TruckPartType.TURBO_INTERCOOLER to (engineHealth - 4).coerceIn(10, 100),
    TruckPartType.TRANSMISSION_CLUTCH to (engineHealth - 1).coerceIn(10, 100),
    TruckPartType.COOLING_EXHAUST to (engineHealth - 3).coerceIn(10, 100),
    TruckPartType.STEER_DRIVE_TIRES to tireHealth.coerceIn(10, 100),
    TruckPartType.AIR_BRAKES to brakeHealth.coerceIn(10, 100),
    TruckPartType.AXLE_SUSPENSION to ((tireHealth + brakeHealth) / 2).coerceIn(10, 100),
    TruckPartType.FUEL_TANKS_LINES to ((engineHealth + couplingHealth) / 2).coerceIn(10, 100),
    TruckPartType.CABLING_AIR_LINES to (couplingHealth - 5).coerceIn(10, 100),
    TruckPartType.FIFTH_WHEEL_FRAME to couplingHealth.coerceIn(10, 100),
)

fun defaultTrailerPartMap(
    bodyHealth: Int = 94,
    axleBrakeHealth: Int = 88,
    tireHealth: Int = 85,
): Map<TrailerPartType, Int> = mapOf(
    TrailerPartType.BODY_STRUCTURE to bodyHealth.coerceIn(10, 100),
    TrailerPartType.TANDEM_AXLES to (axleBrakeHealth + 2).coerceIn(10, 100),
    TrailerPartType.TRAILER_BRAKES to axleBrakeHealth.coerceIn(10, 100),
    TrailerPartType.TRAILER_TIRES to tireHealth.coerceIn(10, 100),
    TrailerPartType.KINGPIN_LANDING_GEAR to (bodyHealth - 3).coerceIn(10, 100),
    TrailerPartType.TRAILER_WIRING_LIGHTS to (axleBrakeHealth - 4).coerceIn(10, 100),
)

data class GarageTruck(
    val id: String,
    val unitCode: String,
    val name: String,
    val chassisClass: String,
    val powerSpec: String,
    val torqueSpec: String,
    val baseMpg: Float,
    val baseFuelCapacityGal: Int,
    val tareWeightLbs: Int,
    val baseGcwrLbs: Int,
    val odometerMiles: Int,
    val dailyOverheadDollars: Int,
    val chassisType: TruckChassisType,
    val livery: VehicleLivery = VehicleLivery.FACTORY_STANDARD,
    // Origin & Manufacturer Identity
    val manufacturer: String = "Freightliner",
    val originRegion: TruckRegion = TruckRegion.AMERICAS,
    // Real-World Engineering Physics & Realism Tuning Ceilings
    val category: TruckCategory = TruckCategory.AERO_LINEHAUL,
    val horsepower: Int = 505,
    val torqueLbFt: Int = 1850,
    val dragCoeff: Float = 0.56f,
    val turningRadiusFt: Float = 26.5f,
    val reliabilityScore: Int = 94,
    val partsCostFactor: Float = 1.0f,
    val maxCruiseMph: Int = 65,
    val maxGovernorMph: Int = 75,
    val aCheckIntervalHours: Int = 400,
    val dockBayClass: String = "Highway Hub (>24 ft)",
    val tuningTier: TruckTuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
    val allowedAxles: Set<AxleConfiguration> = AxleConfiguration.entries.toSet(),
    val allowedSleepers: Set<SleeperPackage> = SleeperPackage.entries.toSet(),
    val allowedTankCapacitiesGal: List<Int> = listOf(180, 240, 320),
    val maxCablingTier: CablingPackage = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
    val axleConfig: AxleConfiguration = AxleConfiguration.AXLE_6X4,
    val rearAxleRatio: RearAxleRatio = RearAxleRatio.RATIO_325,
    val sleeperPackage: SleeperPackage = SleeperPackage.MID_SLEEPER,
    val cablingPackage: CablingPackage = CablingPackage.STANDARD_7WAY,
    // Managed Operational State
    val attachedTrailerId: String? = null,
    val dispatchPolicy: DispatchPolicy = DispatchPolicy.BALANCED_LINEHAUL,
    val governorMph: Int = 65,
    val fuelReservePercent: Int = 25,
    val serviceThresholdPercent: Int = 80,
    val nightWeatherPolicy: NightWeatherPolicy = NightWeatherPolicy.ALL_HOURS,
    val autoDispatchEnabled: Boolean = true,
    val assignedDriverId: String? = null,
    val installedUpgrades: Set<TruckUpgradeId> = emptySet(),
    // Telemetry, Live Non-Static Fuel/Oil & Full-Part Health
    val fuelGallons: Float = (baseFuelCapacityGal * 0.80f),
    val oilQuarts: Float = 36f,
    val lifetimeGallonsBurned: Float = 0f,
    val lastTripMpg: Float? = null,
    val deliveryEtaMinutes: Int = 0,
    val engineHealth: Int = 94,
    val tireHealth: Int = 86,
    val brakeHealth: Int = 91,
    val couplingHealth: Int = 96,
    val partHealths: Map<TruckPartType, Int> = defaultTruckPartMap(
        engineHealth = engineHealth,
        tireHealth = tireHealth,
        brakeHealth = brakeHealth,
        couplingHealth = couplingHealth,
    ),
) {
    @get:DrawableRes
    val drawableRes: Int get() = chassisType.drawableRes
    val aspectRatio: Float get() = chassisType.aspectRatio
    val cabWallRatio: Float get() = chassisType.cabWallRatio
    val accentColor: Color get() = livery.accentColor

    fun partHealth(part: TruckPartType): Int = partHealths[part] ?: when (part.zone) {
        TruckPartZone.POWERTRAIN -> engineHealth
        TruckPartZone.CHASSIS_RUNNING -> if (part == TruckPartType.STEER_DRIVE_TIRES) tireHealth else brakeHealth
        TruckPartZone.TANKS_CABLING -> couplingHealth
    }

    fun partRepairCost(part: TruckPartType): Int {
        val missing = (100 - partHealth(part)).coerceAtLeast(0)
        if (missing == 0) return 0
        return (missing * part.repairCostPerPoint * partsCostFactor).roundToInt().coerceAtLeast(25)
    }

    fun withUpdatedPart(part: TruckPartType, newHealth: Int): GarageTruck {
        val clamped = newHealth.coerceIn(0, 100)
        val updatedMap = partHealths.toMutableMap().apply { put(part, clamped) }
        val engAvg = listOf(
            TruckPartType.ENGINE_BLOCK,
            TruckPartType.TURBO_INTERCOOLER,
            TruckPartType.TRANSMISSION_CLUTCH,
            TruckPartType.COOLING_EXHAUST,
        ).map { updatedMap[it] ?: engineHealth }.average().roundToInt()
        val tireVal = updatedMap[TruckPartType.STEER_DRIVE_TIRES] ?: tireHealth
        val brakeAvg = listOf(
            TruckPartType.AIR_BRAKES,
            TruckPartType.AXLE_SUSPENSION,
        ).map { updatedMap[it] ?: brakeHealth }.average().roundToInt()
        val hitchAvg = listOf(
            TruckPartType.FUEL_TANKS_LINES,
            TruckPartType.CABLING_AIR_LINES,
            TruckPartType.FIFTH_WHEEL_FRAME,
        ).map { updatedMap[it] ?: couplingHealth }.average().roundToInt()
        return copy(
            engineHealth = engAvg,
            tireHealth = tireVal,
            brakeHealth = brakeAvg,
            couplingHealth = hitchAvg,
            partHealths = updatedMap,
        )
    }

    fun withAllPartsRepaired(): GarageTruck {
        val fullMap = TruckPartType.entries.associateWith { 100 }
        return copy(
            engineHealth = 100,
            tireHealth = 100,
            brakeHealth = 100,
            couplingHealth = 100,
            partHealths = fullMap,
        )
    }

    val overallCondition: Int
        get() = TruckPartType.entries.map { partHealth(it) }.average().roundToInt()

    val isInDelivery: Boolean
        get() = deliveryEtaMinutes > 0

    val effectiveFuelCapacityGal: Int
        get() = baseFuelCapacityGal + installedUpgrades.sumOf { it.fuelCapBonusGal }

    val fuelPercent: Int
        get() = ((fuelGallons / effectiveFuelCapacityGal.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    val missingFuelGallons: Float
        get() = (effectiveFuelCapacityGal.toFloat() - fuelGallons).coerceAtLeast(0f)

    val oilCapacityQuarts: Int
        get() = when {
            horsepower >= 580 -> 44
            horsepower >= 500 -> 40
            else -> 36
        }

    val oilPercent: Int
        get() = ((oilQuarts / oilCapacityQuarts.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    val missingOilQuarts: Float
        get() = (oilCapacityQuarts.toFloat() - oilQuarts).coerceAtLeast(0f)

    val oilBurnPer100Miles: Float
        get() {
            val wornEng = ((100 - partHealth(TruckPartType.ENGINE_BLOCK)) * 0.008f).coerceAtLeast(0f)
            val hpFactor = (horsepower / 500f).coerceIn(0.85f, 1.35f)
            return (0.14f * hpFactor + wornEng)
        }

    val effectiveGcwrLbs: Int
        get() = (baseGcwrLbs + installedUpgrades.sumOf { it.gcwrBonusLbs }).coerceAtLeast(64_000)

    val effectiveDragCoeff: Float
        get() = (dragCoeff - if (TruckUpgradeId.AERO_SIDE_SKIRTS in installedUpgrades) 0.03f else 0f)
            .coerceIn(0.47f, 0.85f)

    val effectiveTurningRadiusFt: Float
        get() = turningRadiusFt.coerceIn(19.5f, 36.0f)

    val retailRefuelCostDollars: Int
        get() = (missingFuelGallons * HIGHWAY_RETAIL_DIESEL_PER_GAL).roundToInt()

    val refuelCostDollars: Int
        get() = retailRefuelCostDollars

    val retailOilCostDollars: Int
        get() = (missingOilQuarts * HIGHWAY_RETAIL_OIL_PER_QT).roundToInt()

    val serviceCostDollars: Int
        get() = TruckPartType.entries.sumOf { partRepairCost(it) }

    fun canInstallUpgrade(upgrade: TruckUpgradeId): Boolean =
        tuningTier.level >= upgrade.requiredTierLevel

    fun upgradeBlockedReason(upgrade: TruckUpgradeId): String? =
        if (canInstallUpgrade(upgrade)) {
            null
        } else {
            "Requires Stage ${upgrade.requiredTierLevel} chassis (${tuningTier.label} ceiling)"
        }

    fun effectiveMpg(
        attachedTrailer: GarageTrailer?,
        cargoLoadFraction: Float = 1.0f,
    ): Float {
        val upgradeBonus = installedUpgrades.sumOf { it.mpgBonus.toDouble() }.toFloat()
        val over60 = (governorMph - 60).coerceAtLeast(0)
        val aeroPenalty = over60 * (effectiveDragCoeff * 0.145f)
        val under60Bonus = (60 - governorMph).coerceAtLeast(0) * 0.07f

        val trailerDrag = attachedTrailer?.bodyType?.mpgDragPenalty ?: 0f
        val loadFactorClamped = cargoLoadFraction.coerceIn(0f, 1f)
        val cargoWeightPenalty = if (attachedTrailer != null) {
            val loadedLbs = attachedTrailer.tareWeightLbs + attachedTrailer.maxPayloadLbs * loadFactorClamped
            ((loadedLbs / 60_000f) * 0.42f)
        } else {
            0f
        }
        val ecoTireBonus = if (attachedTrailer?.tireRule == TrailerTireRule.LOW_ROLL_ECO) 0.3f else 0f

        // Real mechanical & oil efficiency degradation (healthy engines/oil save fuel; worn turbos/injectors/low oil burn more!)
        val powertrainAvg = (
            partHealth(TruckPartType.ENGINE_BLOCK) +
                partHealth(TruckPartType.TURBO_INTERCOOLER) +
                partHealth(TruckPartType.FUEL_TANKS_LINES) +
                partHealth(TruckPartType.COOLING_EXHAUST)
            ) / 4f
        val mechPenalty = ((100f - powertrainAvg).coerceAtLeast(0f) * 0.018f)
        val oilPenalty = if (oilPercent < 70) ((70 - oilPercent) * 0.014f) else 0f

        val raw = (
            baseMpg + upgradeBonus + under60Bonus -
                aeroPenalty - trailerDrag - cargoWeightPenalty - mechPenalty - oilPenalty + ecoTireBonus
            ) * dispatchPolicy.mpgMultiplier
        return raw.coerceIn(3.4f, 11.4f)
    }

    fun bobtailMpg(): Float = effectiveMpg(attachedTrailer = null, cargoLoadFraction = 0f)

    fun gradeMpg(
        attachedTrailer: GarageTrailer?,
        cargoLoadFraction: Float = 1.0f,
    ): Float = (effectiveMpg(attachedTrailer, cargoLoadFraction) * 0.62f).coerceIn(2.2f, 8.0f)

    fun gallonsPer100Miles(
        attachedTrailer: GarageTrailer?,
        cargoLoadFraction: Float = 1.0f,
    ): Float = 100f / effectiveMpg(attachedTrailer, cargoLoadFraction)

    fun gallonsPerHourAtCruise(
        attachedTrailer: GarageTrailer?,
        cargoLoadFraction: Float = 1.0f,
    ): Float = governorMph.toFloat() / effectiveMpg(attachedTrailer, cargoLoadFraction)

    fun gradeClimbMph(attachedTrailer: GarageTrailer?): Int {
        val grossWeightTons = ((tareWeightLbs + (attachedTrailer?.let { it.tareWeightLbs + it.maxPayloadLbs } ?: 59_000)) / 2000f)
        val powerToWeight = (horsepower * 0.72f + torqueLbFt * 0.12f) / grossWeightTons
        val axleFactor = when (rearAxleRatio) {
            RearAxleRatio.RATIO_264 -> -4
            RearAxleRatio.RATIO_325 -> 0
            RearAxleRatio.RATIO_391 -> 6
        }
        val ecuFactor = if (TruckUpgradeId.ECU_ECO_MAP in installedUpgrades) 2 else 0
        return (powerToWeight * 2.55f + axleFactor + ecuFactor).roundToInt().coerceIn(22, 60)
    }

    fun estimatedRangeMiles(attachedTrailer: GarageTrailer?): Int {
        val reserveGallons = effectiveFuelCapacityGal * (fuelReservePercent / 100f)
        val usableGallons = (fuelGallons - reserveGallons).coerceAtLeast(0f)
        return (usableGallons * effectiveMpg(attachedTrailer)).roundToInt()
    }

    fun fullTankRangeMiles(attachedTrailer: GarageTrailer?): Int {
        val usableGallons = effectiveFuelCapacityGal * ((100 - fuelReservePercent) / 100f)
        return (usableGallons * effectiveMpg(attachedTrailer)).roundToInt()
    }
}

data class GarageTrailer(
    val id: String,
    val unitCode: String,
    val name: String,
    val category: String,
    val capacityLabel: String,
    val tareWeightLbs: Int,
    val maxPayloadLbs: Int,
    val dailyOverheadDollars: Int,
    val bodyType: TrailerBodyType,
    val livery: VehicleLivery = VehicleLivery.FACTORY_STANDARD,
    // Managed Operational State
    val cargoMode: TrailerCargoMode,
    val tireRule: TrailerTireRule = TrailerTireRule.STANDARD_100_PSI,
    val yardAutoPool: Boolean = true,
    // Telemetry & Full-Part Health
    val bodyHealth: Int = 94,
    val axleBrakeHealth: Int = 88,
    val tireHealth: Int = 85,
    val dotDaysRemaining: Int = 45,
    val deliveryEtaMinutes: Int = 0,
    val partHealths: Map<TrailerPartType, Int> = defaultTrailerPartMap(
        bodyHealth = bodyHealth,
        axleBrakeHealth = axleBrakeHealth,
        tireHealth = tireHealth,
    ),
) {
    @get:DrawableRes
    val drawableRes: Int get() = bodyType.drawableRes
    val aspectRatio: Float get() = bodyType.aspectRatio
    val heightToTruckRatio: Float get() = bodyType.heightToTruckRatio
    val noseInsetRatio: Float get() = bodyType.noseInsetRatio
    val accentColor: Color get() = livery.accentColor
    val isInDelivery: Boolean get() = deliveryEtaMinutes > 0

    fun partHealth(part: TrailerPartType): Int = partHealths[part] ?: when (part) {
        TrailerPartType.BODY_STRUCTURE, TrailerPartType.KINGPIN_LANDING_GEAR -> bodyHealth
        TrailerPartType.TANDEM_AXLES, TrailerPartType.TRAILER_BRAKES, TrailerPartType.TRAILER_WIRING_LIGHTS -> axleBrakeHealth
        TrailerPartType.TRAILER_TIRES -> tireHealth
    }

    val partRepairCost: (TrailerPartType) -> Int = { part ->
        val missing = (100 - partHealth(part)).coerceAtLeast(0)
        if (missing == 0) 0 else (missing * part.repairCostPerPoint).coerceAtLeast(25)
    }

    fun withUpdatedPart(part: TrailerPartType, newHealth: Int): GarageTrailer {
        val clamped = newHealth.coerceIn(0, 100)
        val updatedMap = partHealths.toMutableMap().apply { put(part, clamped) }
        val bodyAvg = listOf(
            TrailerPartType.BODY_STRUCTURE,
            TrailerPartType.KINGPIN_LANDING_GEAR,
        ).map { updatedMap[it] ?: bodyHealth }.average().roundToInt()
        val brakeAvg = listOf(
            TrailerPartType.TANDEM_AXLES,
            TrailerPartType.TRAILER_BRAKES,
            TrailerPartType.TRAILER_WIRING_LIGHTS,
        ).map { updatedMap[it] ?: axleBrakeHealth }.average().roundToInt()
        val tireVal = updatedMap[TrailerPartType.TRAILER_TIRES] ?: tireHealth
        return copy(
            bodyHealth = bodyAvg,
            axleBrakeHealth = brakeAvg,
            tireHealth = tireVal,
            partHealths = updatedMap,
        )
    }

    fun withAllPartsRepaired(): GarageTrailer {
        val fullMap = TrailerPartType.entries.associateWith { 100 }
        return copy(
            bodyHealth = 100,
            axleBrakeHealth = 100,
            tireHealth = 100,
            dotDaysRemaining = 90,
            partHealths = fullMap,
        )
    }

    val overallCondition: Int
        get() = TrailerPartType.entries.map { partHealth(it) }.average().roundToInt()

    val serviceCostDollars: Int
        get() {
            val partsCost = TrailerPartType.entries.sumOf { partRepairCost(it) }
            val dotFee = if (dotDaysRemaining < 60) 240 else 0
            return partsCost + dotFee
        }
}

data class GarageUiState(
    val companyCapitalDollars: Int = 50_000,
    val garageFilter: GarageTruckFilter = GarageTruckFilter.ALL,
    val selectedTruckId: String? = null,
    val selectedTruckTab: TruckDetailTab = TruckDetailTab.HITCH_DISPATCH,
    val storageFilter: StorageTrailerFilter = StorageTrailerFilter.IN_STORAGE,
    val selectedTrailerId: String? = null,
    val selectedTrailerTab: TrailerDetailTab = TrailerDetailTab.ASSIGNMENT_CONFIG,
    val workshopFilter: WorkshopVehicleFilter = WorkshopVehicleFilter.ALL,
    val workshopHasScanned: Boolean = false,
    val workshopSelectedAssetKey: String? = null, // "truck:<id>" or "trailer:<id>"
    val workshopBayTab: WorkshopBayTab = WorkshopBayTab.REPAIR_PARTS,
    val trucks: List<GarageTruck> = defaultGarageTrucks(),
    val trailers: List<GarageTrailer> = defaultGarageTrailers(),
    val drivers: List<FleetDriver> = defaultFleetDrivers(),
    val fuelStorage: FuelStorageState = FuelStorageState(),
    val fuelStorageTab: FuelStorageTab = FuelStorageTab.FUEL_ISLAND,
    val sparePartsInventory: Map<String, Int> = emptyMap(),
    val statusNotice: String? = null,
) {
    val avgTruckCondition: Int
        get() = if (trucks.isEmpty()) 100 else trucks.map { it.overallCondition }.average().roundToInt()

    val avgTrailerCondition: Int
        get() = if (trailers.isEmpty()) 100 else trailers.map { it.overallCondition }.average().roundToInt()

    val trailersInStorageCount: Int
        get() = trailers.count { ownerTruckOf(it.id) == null }

    val selectedTruckDetail: GarageTruck?
        get() = selectedTruckId?.let { id -> trucks.firstOrNull { it.id == id } }

    val selectedTrailerDetail: GarageTrailer?
        get() = selectedTrailerId?.let { id -> trailers.firstOrNull { it.id == id } }

    fun trailerForTruck(truck: GarageTruck): GarageTrailer? =
        truck.attachedTrailerId?.let { tid -> trailers.firstOrNull { it.id == tid } }

    fun ownerTruckOf(trailerId: String): GarageTruck? =
        trucks.firstOrNull { it.attachedTrailerId == trailerId }

    fun driverForTruck(truck: GarageTruck): FleetDriver? =
        truck.assignedDriverId?.let { did -> drivers.firstOrNull { it.id == did } }
}

fun defaultGarageTrucks(): List<GarageTruck> = listOf(
    GarageTruck(
        id = "aero_sleeper",
        unitCode = "TRK-01",
        name = "Freightliner Cascadia 126",
        chassisClass = "6x4 Aero Sleeper",
        powerSpec = "505 HP · DT12 Auto",
        torqueSpec = "1,850 lb-ft @ 1,050 RPM",
        baseMpg = 8.4f,
        baseFuelCapacityGal = 240,
        tareWeightLbs = 17_600,
        baseGcwrLbs = 80_000,
        odometerMiles = 48_320,
        dailyOverheadDollars = 180,
        chassisType = TruckChassisType.AERO_SLEEPER,
        livery = VehicleLivery.FACTORY_STANDARD,
        manufacturer = "Freightliner",
        originRegion = TruckRegion.AMERICAS,
        category = TruckCategory.AERO_LINEHAUL,
        horsepower = 505,
        torqueLbFt = 1850,
        dragCoeff = 0.54f,
        turningRadiusFt = 26.2f,
        reliabilityScore = 95,
        partsCostFactor = 0.92f,
        maxCruiseMph = 67,
        maxGovernorMph = 75,
        aCheckIntervalHours = 440,
        dockBayClass = "Interstate Hubs (>24 ft Turn)",
        tuningTier = TruckTuningTier.STAGE_3_FLAGSHIP,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X2, AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER, SleeperPackage.HIGH_AERO),
        allowedTankCapacitiesGal = listOf(180, 240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        axleConfig = AxleConfiguration.AXLE_6X4,
        rearAxleRatio = RearAxleRatio.RATIO_325,
        sleeperPackage = SleeperPackage.MID_SLEEPER,
        cablingPackage = CablingPackage.STANDARD_7WAY,
        governorMph = 65,
        assignedDriverId = "m_vance",
        fuelGallons = 187.2f,
        oilQuarts = 36f,
        engineHealth = 93,
        tireHealth = 86,
        brakeHealth = 89,
        couplingHealth = 94,
        partHealths = mapOf(
            TruckPartType.ENGINE_BLOCK to 95,
            TruckPartType.TURBO_INTERCOOLER to 88,
            TruckPartType.TRANSMISSION_CLUTCH to 94,
            TruckPartType.COOLING_EXHAUST to 91,
            TruckPartType.STEER_DRIVE_TIRES to 86,
            TruckPartType.AIR_BRAKES to 89,
            TruckPartType.AXLE_SUSPENSION to 92,
            TruckPartType.FUEL_TANKS_LINES to 94,
            TruckPartType.CABLING_AIR_LINES to 84,
            TruckPartType.FIFTH_WHEEL_FRAME to 97,
        ),
    ),
    GarageTruck(
        id = "heavy_hauler",
        unitCode = "TRK-02",
        name = "Peterbilt 389 Classic",
        chassisClass = "6x4 Longhood Sleeper",
        powerSpec = "605 HP · 18-Spd Manual",
        torqueSpec = "2,050 lb-ft @ 1,050 RPM",
        baseMpg = 6.9f,
        baseFuelCapacityGal = 300,
        tareWeightLbs = 19_400,
        baseGcwrLbs = 92_000,
        odometerMiles = 91_640,
        dailyOverheadDollars = 225,
        chassisType = TruckChassisType.HEAVY_HAULER,
        livery = VehicleLivery.GOLD_CLASSIC,
        manufacturer = "Peterbilt",
        originRegion = TruckRegion.AMERICAS,
        category = TruckCategory.HEAVY_VOCATIONAL,
        horsepower = 605,
        torqueLbFt = 2050,
        dragCoeff = 0.77f,
        turningRadiusFt = 30.8f,
        reliabilityScore = 91,
        partsCostFactor = 1.12f,
        maxCruiseMph = 65,
        maxGovernorMph = 71,
        aCheckIntervalHours = 360,
        dockBayClass = "Wide Oversize Yards Only (>30 ft)",
        tuningTier = TruckTuningTier.STAGE_2_COMMERCIAL,
        allowedAxles = setOf(AxleConfiguration.AXLE_6X4, AxleConfiguration.AXLE_8X4),
        allowedSleepers = setOf(SleeperPackage.DAY_CAB, SleeperPackage.MID_SLEEPER),
        allowedTankCapacitiesGal = listOf(240, 320),
        maxCablingTier = CablingPackage.FULL_TELEMETRY_HYDRAULIC,
        axleConfig = AxleConfiguration.AXLE_6X4,
        rearAxleRatio = RearAxleRatio.RATIO_391,
        sleeperPackage = SleeperPackage.MID_SLEEPER,
        cablingPackage = CablingPackage.REEFER_AUX_POWER,
        dispatchPolicy = DispatchPolicy.BALANCED_LINEHAUL,
        governorMph = 64,
        fuelGallons = 192.0f,
        oilQuarts = 34f,
        engineHealth = 86,
        tireHealth = 79,
        brakeHealth = 81,
        couplingHealth = 88,
        partHealths = mapOf(
            TruckPartType.ENGINE_BLOCK to 89,
            TruckPartType.TURBO_INTERCOOLER to 81,
            TruckPartType.TRANSMISSION_CLUTCH to 87,
            TruckPartType.COOLING_EXHAUST to 85,
            TruckPartType.STEER_DRIVE_TIRES to 79,
            TruckPartType.AIR_BRAKES to 76,
            TruckPartType.AXLE_SUSPENSION to 84,
            TruckPartType.FUEL_TANKS_LINES to 90,
            TruckPartType.CABLING_AIR_LINES to 82,
            TruckPartType.FIFTH_WHEEL_FRAME to 92,
        ),
    ),
)

fun defaultGarageTrailers(): List<GarageTrailer> = listOf(
    GarageTrailer(
        id = "dry_van",
        unitCode = "TRL-01",
        name = "Dry Van 53'",
        category = "General Cargo",
        capacityLabel = "45,000 lbs",
        tareWeightLbs = 14_200,
        maxPayloadLbs = 45_000,
        dailyOverheadDollars = 65,
        bodyType = TrailerBodyType.DRY_VAN,
        livery = VehicleLivery.FACTORY_STANDARD,
        cargoMode = TrailerCargoMode.PALLETIZED_DRY,
        bodyHealth = 92,
        axleBrakeHealth = 87,
        tireHealth = 84,
        dotDaysRemaining = 42,
        partHealths = mapOf(
            TrailerPartType.BODY_STRUCTURE to 94,
            TrailerPartType.TANDEM_AXLES to 89,
            TrailerPartType.TRAILER_BRAKES to 85,
            TrailerPartType.TRAILER_TIRES to 84,
            TrailerPartType.KINGPIN_LANDING_GEAR to 90,
            TrailerPartType.TRAILER_WIRING_LIGHTS to 86,
        ),
    ),
    GarageTrailer(
        id = "fuel_tanker",
        unitCode = "TRL-02",
        name = "Chrome Tanker",
        category = "Bulk Liquid",
        capacityLabel = "9,200 gal",
        tareWeightLbs = 12_900,
        maxPayloadLbs = 48_000,
        dailyOverheadDollars = 95,
        bodyType = TrailerBodyType.FUEL_TANKER,
        livery = VehicleLivery.TITANIUM_CHEM,
        cargoMode = TrailerCargoMode.DIESEL_BULK,
        bodyHealth = 90,
        axleBrakeHealth = 83,
        tireHealth = 88,
        dotDaysRemaining = 19,
        partHealths = mapOf(
            TrailerPartType.BODY_STRUCTURE to 92,
            TrailerPartType.TANDEM_AXLES to 86,
            TrailerPartType.TRAILER_BRAKES to 80,
            TrailerPartType.TRAILER_TIRES to 88,
            TrailerPartType.KINGPIN_LANDING_GEAR to 89,
            TrailerPartType.TRAILER_WIRING_LIGHTS to 82,
        ),
    ),
)

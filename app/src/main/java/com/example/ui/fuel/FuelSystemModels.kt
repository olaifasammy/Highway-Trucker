package com.example.ui.fuel

import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import kotlin.math.roundToInt

const val HIGHWAY_RETAIL_DIESEL_PER_GAL = 4.45f
const val HIGHWAY_RETAIL_OIL_PER_QT = 8.90f

enum class FuelTankTier(
    val storageKey: String,
    val label: String,
    val capacityGal: Int,
    val upgradeCostDollars: Int,
    val detail: String,
) {
    TIER_1_5000(
        storageKey = "tier_1_5000",
        label = "5,000 gal Skidded Tank",
        capacityGal = 5_000,
        upgradeCostDollars = 0,
        detail = "Standard double-wall yard tank · covers 2–4 local tractors",
    ),
    TIER_2_12000(
        storageKey = "tier_2_12000",
        label = "12,000 gal Commercial Tank",
        capacityGal = 12_000,
        upgradeCostDollars = 6_500,
        detail = "Full tanker-drop capable · unlocks -9% wholesale bulk pricing",
    ),
    TIER_3_25000(
        storageKey = "tier_3_25000",
        label = "25,000 gal Fleet Terminal Vault",
        capacityGal = 25_000,
        upgradeCostDollars = 13_500,
        detail = "Dual manifold reserve · insulates large fleets from diesel spikes",
    ),
}

enum class OilDrumTier(
    val storageKey: String,
    val label: String,
    val capacityQuarts: Int,
    val upgradeCostDollars: Int,
    val detail: String,
) {
    DRUM_200_QT(
        storageKey = "drum_200",
        label = "200 qt Drum Rack",
        capacityQuarts = 200,
        upgradeCostDollars = 0,
        detail = "4x 55-gal drum equivalent for starter lube bay",
    ),
    TANK_600_QT(
        storageKey = "tank_600",
        label = "600 qt Bulk Tote",
        capacityQuarts = 600,
        upgradeCostDollars = 2_200,
        detail = "Heated pump tote for multi-truck oil top-ups & A-checks",
    ),
    BULK_1200_QT(
        storageKey = "bulk_1200",
        label = "1,200 qt Workshop Reservoir",
        capacityQuarts = 1_200,
        upgradeCostDollars = 4_800,
        detail = "Pressurized shop oil loop feeding all garage & service bays",
    ),
}

enum class FuelStorageTab {
    FUEL_ISLAND,
    TANK_UPGRADES,
    USAGE_SIMULATOR,
}

data class FuelOrderDeliveryRecord(
    val id: String,
    val dieselGallons: Int,
    val oilQuarts: Int,
    val totalPaidDollars: Int,
    val tierLabel: String,
    val effectiveDieselUnitPrice: Float,
)

data class FuelStorageState(
    val dieselTankTier: FuelTankTier = FuelTankTier.TIER_1_5000,
    val dieselGallons: Float = 1_250f,
    val dieselAvgCostPerGal: Float = 3.48f,
    val oilTankTier: OilDrumTier = OilDrumTier.DRUM_200_QT,
    val oilQuarts: Float = 64f,
    val oilAvgCostPerQt: Float = 6.10f,
    val dieselSpotPricePerGal: Float = 3.42f,
    val oilSpotPricePerQt: Float = 5.85f,
    val quoteCycleIndex: Int = 0,
    val totalGallonsOrdered: Int = 0,
    val totalQuartsOrdered: Int = 0,
    val totalGallonsBurned: Float = 0f,
    val totalMilesSimulated: Int = 0,
    val recentOrders: List<FuelOrderDeliveryRecord> = emptyList(),
) {
    val dieselCapacityGal: Int get() = dieselTankTier.capacityGal
    val oilCapacityQuarts: Int get() = oilTankTier.capacityQuarts

    val dieselFillPercent: Int
        get() = ((dieselGallons / dieselCapacityGal.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    val oilFillPercent: Int
        get() = ((oilQuarts / oilCapacityQuarts.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    val dieselHeadroomGal: Float
        get() = (dieselCapacityGal - dieselGallons).coerceAtLeast(0f)

    val oilHeadroomQuarts: Float
        get() = (oilCapacityQuarts - oilQuarts).coerceAtLeast(0f)

    val isDieselLow: Boolean
        get() = dieselFillPercent <= 20

    val isOilLow: Boolean
        get() = oilFillPercent <= 20
}

data class FuelTerminalOrderQuote(
    val dieselGallons: Int,
    val oilQuarts: Int,
    val tierLabel: String,
    val discountPercent: Int,
    val unitDieselPrice: Float,
    val unitOilPrice: Float,
    val dieselSubtotalDollars: Int,
    val oilSubtotalDollars: Int,
    val deliveryFeeDollars: Int,
    val totalCostDollars: Int,
    val retailComparisonDollars: Int,
    val savingsVsRetailDollars: Int,
    val canFitInTank: Boolean,
)

fun calculateFuelTerminalOrderQuote(
    dieselGallons: Int,
    oilQuarts: Int,
    storage: FuelStorageState,
): FuelTerminalOrderQuote {
    val cleanDiesel = dieselGallons.coerceAtLeast(0)
    val cleanOil = oilQuarts.coerceAtLeast(0)
    val fitsDiesel = cleanDiesel <= storage.dieselHeadroomGal.roundToInt() + 1 &&
        (storage.dieselGallons + cleanDiesel) <= storage.dieselCapacityGal + 0.5f
    val fitsOil = cleanOil <= storage.oilHeadroomQuarts.roundToInt() + 1 &&
        (storage.oilQuarts + cleanOil) <= storage.oilCapacityQuarts + 0.5f

    val (tierLabel, discountRate, deliveryFee) = when {
        cleanDiesel >= 4_000 -> Triple("Full Tanker Drop (-9%)", 0.09f, 0)
        cleanDiesel >= 1_500 -> Triple("Bulk Rack Load (-4%)", 0.04f, 30)
        cleanDiesel > 0 || cleanOil > 0 -> Triple("Spot Terminal Delivery", 0.00f, 45)
        else -> Triple("No Order Selected", 0.00f, 0)
    }

    val unitDiesel = (storage.dieselSpotPricePerGal * (1f - discountRate)).coerceAtLeast(2.40f)
    val oilDiscount = if (cleanOil >= 120) 0.08f else if (cleanOil >= 60) 0.04f else 0f
    val unitOil = (storage.oilSpotPricePerQt * (1f - oilDiscount)).coerceAtLeast(4.10f)

    val dieselSub = (cleanDiesel * unitDiesel).roundToInt()
    val oilSub = (cleanOil * unitOil).roundToInt()
    val total = if (cleanDiesel == 0 && cleanOil == 0) 0 else dieselSub + oilSub + deliveryFee
    val retailTotal = (cleanDiesel * HIGHWAY_RETAIL_DIESEL_PER_GAL + cleanOil * HIGHWAY_RETAIL_OIL_PER_QT).roundToInt()
    val savings = (retailTotal - total).coerceAtLeast(0)

    return FuelTerminalOrderQuote(
        dieselGallons = cleanDiesel,
        oilQuarts = cleanOil,
        tierLabel = tierLabel,
        discountPercent = (discountRate * 100f).roundToInt(),
        unitDieselPrice = unitDiesel,
        unitOilPrice = unitOil,
        dieselSubtotalDollars = dieselSub,
        oilSubtotalDollars = oilSub,
        deliveryFeeDollars = deliveryFee,
        totalCostDollars = total,
        retailComparisonDollars = retailTotal,
        savingsVsRetailDollars = savings,
        canFitInTank = fitsDiesel && fitsOil && (cleanDiesel > 0 || cleanOil > 0),
    )
}

data class DynamicTripSimulationResult(
    val milesDriven: Int,
    val liveMpg: Float,
    val gallonsBurned: Float,
    val oilQuartsBurned: Float,
    val enRouteRefuelGallons: Float,
    val enRouteRefuelCostDollars: Int,
    val grossRevenueDollars: Int,
    val netProfitDollars: Int,
    val note: String,
)

fun previewDynamicTripSimulation(
    truck: GarageTruck,
    attachedTrailer: GarageTrailer?,
    miles: Int,
    loadFraction: Float,
): DynamicTripSimulationResult {
    val mpg = truck.effectiveMpg(attachedTrailer, cargoLoadFraction = loadFraction)
    val gallonsBurned = (miles / mpg).coerceAtLeast(0.5f)
    val oilBurned = ((miles / 100f) * truck.oilBurnPer100Miles).coerceIn(0.05f, truck.oilCapacityQuarts * 0.35f)
    val reserveGal = truck.effectiveFuelCapacityGal * (truck.fuelReservePercent / 100f)
    val projectedRemaining = truck.fuelGallons - gallonsBurned

    var enRouteGal = 0f
    var enRouteCost = 0
    if (projectedRemaining < reserveGal) {
        val targetFill = truck.effectiveFuelCapacityGal * 0.85f
        enRouteGal = (targetFill - projectedRemaining.coerceAtLeast(0f)).coerceAtLeast(gallonsBurned - truck.fuelGallons + reserveGal)
            .coerceAtLeast(0f)
        enRouteCost = (enRouteGal * HIGHWAY_RETAIL_DIESEL_PER_GAL).roundToInt()
    }

    val grossRev = if (attachedTrailer != null && truck.assignedDriverId != null) {
        val ratePerMile = when (attachedTrailer.cargoMode.rateBonusLabel) {
            "Standard Rate" -> 2.45f
            else -> 2.45f * 1.18f
        }
        (miles * ratePerMile * (0.55f + 0.45f * loadFraction)).roundToInt()
    } else {
        0
    }
    val fuelCostVal = if (enRouteCost > 0) enRouteCost else 0
    val netProfit = grossRev - fuelCostVal
    val modeLabel = when {
        attachedTrailer == null -> "Bobtail deadhead"
        truck.assignedDriverId == null -> "Yard test haul (no driver)"
        else -> "${attachedTrailer.unitCode} loaded haul"
    }

    return DynamicTripSimulationResult(
        milesDriven = miles,
        liveMpg = mpg,
        gallonsBurned = gallonsBurned,
        oilQuartsBurned = oilBurned,
        enRouteRefuelGallons = enRouteGal,
        enRouteRefuelCostDollars = enRouteCost,
        grossRevenueDollars = grossRev,
        netProfitDollars = netProfit,
        note = modeLabel,
    )
}

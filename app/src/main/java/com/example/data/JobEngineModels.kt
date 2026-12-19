package com.example.data

import androidx.compose.runtime.Immutable
import com.example.ui.fuel.FuelStorageState
import com.example.ui.fuel.HIGHWAY_RETAIL_DIESEL_PER_GAL
import com.example.ui.fuel.previewDynamicTripSimulation
import com.example.ui.garage.FleetDriver
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.defaultFleetDrivers
import kotlin.math.roundToInt

enum class JobSource(val label: String) {
    HARBOR_PORT("Harbor Quay"),
    GOV_TENDER("Gov. RFP"),
    CITY_HALL_TENDER("Civic Tender"),
    FREIGHT_DOCK("Freight Dock"),
    SPOT_BOARD("Spot Dispatch"),
}

enum class DispatchJobStatus(val label: String) {
    EN_ROUTE("En Route"),
    DELIVERED("Delivered"),
}

@Immutable
data class QueuedFreightJob(
    val id: String,
    val source: JobSource,
    val externalRefId: String,
    val title: String,
    val shipperOrDepartment: String,
    val cargoSummary: String,
    val origin: String,
    val destination: String,
    val distanceMiles: Int,
    val weightLbs: Int,
    val basePayoutDollars: Int,
    val requiredPermit: CityPermitType? = null,
    val recommendedTrailerType: TrailerBodyType? = null,
    val isBonded: Boolean = false,
    val minSafetyScore: Int = 60,
    val acceptedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class DispatchedJob(
    val id: String,
    val queuedJobId: String,
    val bolNumber: String,
    val source: JobSource,
    val title: String,
    val cargoSummary: String,
    val origin: String,
    val destination: String,
    val driverId: String,
    val driverName: String,
    val driverWageDollars: Int,
    val truckId: String,
    val truckUnit: String,
    val trailerId: String? = null,
    val trailerUnit: String? = null,
    val distanceMiles: Int,
    val weightLbs: Int,
    val milesCompleted: Int = 0,
    val progressFraction: Float = 0f,
    val etaMinutesTotal: Int,
    val etaMinutesRemaining: Int,
    val grossPayoutDollars: Int,
    val estimatedFuelBurnGal: Float,
    val fuelBurnedSoFarGal: Float = 0f,
    val estimatedOilBurnQt: Float = 0.25f,
    val oilBurnedSoFarQt: Float = 0f,
    val estimatedMpg: Float = 7.5f,
    val enRouteRefuelGallons: Float = 0f,
    val enRouteRefuelCostDollars: Int = 0,
    val dispatchedDay: Int = 1,
    val status: DispatchJobStatus = DispatchJobStatus.EN_ROUTE,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val lastTickAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class CompletedJobRecord(
    val id: String,
    val bolNumber: String,
    val source: JobSource,
    val title: String,
    val driverName: String,
    val truckUnit: String,
    val trailerUnit: String? = null,
    val distanceMiles: Int,
    val grossPayoutDollars: Int,
    val fuelCostDollars: Int,
    val driverWageDollars: Int,
    val netProfitDollars: Int,
    val fuelBurnedGal: Float,
    val iftaTaxDollars: Int,
    val mileageTaxDollars: Int,
    val completedDay: Int,
    val completedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class CentralLogEntry(
    val id: String,
    val day: Int,
    val timestampMillis: Long,
    val category: String,
    val title: String,
    val detail: String,
    val amountDollars: Int? = null,
)

@Immutable
data class PersistedJobEngineState(
    val queuedJobs: List<QueuedFreightJob> = emptyList(),
    val activeDispatches: List<DispatchedJob> = emptyList(),
    val completedJobs: List<CompletedJobRecord> = emptyList(),
    val centralLogs: List<CentralLogEntry> = emptyList(),
    val hiredDrivers: List<FleetDriver> = emptyList(),
    val accruedIftaFuelTaxDollars: Int = 0,
    val accruedMileageTaxDollars: Int = 0,
    val totalRevenueDollars: Int = 0,
    val totalExpensesDollars: Int = 0,
)

fun mergeFleetDrivers(hiredDrivers: List<FleetDriver>): List<FleetDriver> {
    val base = defaultFleetDrivers()
    val existingIds = base.map { it.id }.toSet()
    return base + hiredDrivers.filter { it.id !in existingIds }
}

data class DispatchFeasibility(
    val canDispatch: Boolean,
    val blockers: List<String>,
    val warnings: List<String>,
    val projectedPayoutDollars: Int,
    val estimatedFuelBurnGal: Float,
    val estimatedMpg: Float,
    val enRouteRefuelCostDollars: Int,
    val driverWageDollars: Int,
    val estimatedNetProfitDollars: Int,
    val etaMinutes: Int,
)

fun evaluateDispatchFeasibility(
    job: QueuedFreightJob,
    truck: GarageTruck,
    trailer: GarageTrailer?,
    driver: FleetDriver?,
    cityHallState: PersistedCityHallState,
    activeDispatches: List<DispatchedJob>,
    safetyScore: Int,
    fuelStorage: FuelStorageState = FuelStorageState(),
    fuelSurchargePassThrough: Boolean = true,
    dotComplianceMode: String = "Balanced",
): DispatchFeasibility {
    val blockers = mutableListOf<String>()
    val warnings = mutableListOf<String>()

    if (truck.isInDelivery) {
        blockers += "${truck.unitCode} is still in delivery transit (${truck.deliveryEtaMinutes}m remaining)."
    }
    if (trailer?.isInDelivery == true) {
        blockers += "${trailer.unitCode} is still in delivery transit (${trailer.deliveryEtaMinutes}m remaining)."
    }
    if (activeDispatches.any { it.truckId == truck.id && it.status == DispatchJobStatus.EN_ROUTE }) {
        blockers += "${truck.unitCode} is already en route."
    }
    if (driver == null) {
        blockers += "No CDL driver assigned to ${truck.unitCode}. Assign one in Garage or Drivers Roster."
    } else if (activeDispatches.any { it.driverId == driver.id && it.status == DispatchJobStatus.EN_ROUTE }) {
        blockers += "${driver.name} is already driving another route."
    }
    if (truck.overallCondition < 25) {
        blockers += "${truck.unitCode} condition (${truck.overallCondition}%) is below 25% DOT safety minimum. Service in Workshop first."
    }
    if (job.weightLbs > 0 && trailer == null) {
        blockers += "${truck.unitCode} is bobtailing. Hitch a trailer in Garage before hauling ${job.weightLbs} lbs."
    }
    if (trailer != null && job.weightLbs > trailer.maxPayloadLbs) {
        blockers += "${trailer.unitCode} max payload is ${trailer.maxPayloadLbs} lbs (load is ${job.weightLbs} lbs)."
    }
    val combinedWeightLbs = truck.tareWeightLbs + (trailer?.tareWeightLbs ?: 0) + job.weightLbs
    if (combinedWeightLbs > truck.effectiveGcwrLbs) {
        blockers += "Gross weight ($combinedWeightLbs lbs) exceeds ${truck.unitCode} GCWR (${truck.effectiveGcwrLbs} lbs)."
    }
    val reqPermit = job.requiredPermit
    if (reqPermit != null && reqPermit !in cityHallState.unlockedPermits) {
        blockers += "Missing ${reqPermit.title} (${reqPermit.code}) from Transport Dept."
    }
    if (safetyScore < job.minSafetyScore) {
        blockers += "Carrier safety score ($safetyScore%) below contract minimum (${job.minSafetyScore}%)."
    }
    if (trailer != null && trailer.dotDaysRemaining <= 0) {
        blockers += "${trailer.unitCode} has an expired DOT inspection. Service it in Storage/Workshop."
    }

    if (job.recommendedTrailerType != null && trailer != null && trailer.bodyType != job.recommendedTrailerType) {
        blockers += "Requires ${job.recommendedTrailerType.displayCategory} trailer (currently hitched: ${trailer.bodyType.displayCategory})."
    }
    if (job.isBonded && cityHallState.authorityTier != OperatingAuthorityTier.CROSS_BORDER) {
        warnings += "Bonded freight without AUTH-IV incurs 15% customs broker fee."
    }

    val loadFraction = if (trailer != null && trailer.maxPayloadLbs > 0) {
        (job.weightLbs.toFloat() / trailer.maxPayloadLbs.toFloat()).coerceIn(0.15f, 1.0f)
    } else {
        0.5f
    }

    val sim = previewDynamicTripSimulation(
        truck = truck,
        attachedTrailer = trailer,
        miles = job.distanceMiles.coerceAtLeast(15),
        loadFraction = loadFraction,
    )

    if (sim.enRouteRefuelCostDollars > 0) {
        warnings += "Low fuel for ${job.distanceMiles} mi — est. $${sim.enRouteRefuelCostDollars} highway diesel stop."
    }
    if (truck.oilPercent < 40) {
        warnings += "Low engine oil (${truck.oilPercent}%) reduces MPG and raises engine wear."
    }

    val authorityMultiplier = when (cityHallState.authorityTier) {
        OperatingAuthorityTier.LOCAL -> 1.00f
        OperatingAuthorityTier.REGIONAL -> 1.18f
        OperatingAuthorityTier.NATIONAL -> 1.35f
        OperatingAuthorityTier.CROSS_BORDER -> 1.55f
    }
    val cablingMultiplier = 1f + (truck.cablingPackage.rateBonusPct / 100f)
    val cargoModeMultiplier = if (trailer != null && trailer.cargoMode.rateBonusLabel != "Standard Rate") 1.10f else 1.0f
    val trailerMatchMultiplier = when {
        job.recommendedTrailerType == null -> 1.0f
        trailer?.bodyType == job.recommendedTrailerType -> 1.08f
        else -> 0.88f
    }
    val bondedBrokerMultiplier = if (job.isBonded && cityHallState.authorityTier != OperatingAuthorityTier.CROSS_BORDER) {
        0.85f
    } else {
        1.0f
    }

    val fuelSurchargeMultiplier = if (fuelSurchargePassThrough) 1.04f else 1.0f

    val projectedPayout = (
        job.basePayoutDollars *
            authorityMultiplier *
            cablingMultiplier *
            cargoModeMultiplier *
            trailerMatchMultiplier *
            bondedBrokerMultiplier *
            fuelSurchargeMultiplier
        ).roundToInt()

    val modeSpeedFactor = when (dotComplianceMode) {
        "Strict DOT" -> 0.88f
        "Express" -> 0.94f
        else -> 0.90f
    }
    val avgSpeedMph = (truck.governorMph * modeSpeedFactor).coerceIn(38f, 72f)
    val etaMinutes = ((job.distanceMiles.toFloat() / avgSpeedMph) * 60f).roundToInt().coerceAtLeast(12)
    val shiftFraction = (etaMinutes / 480f).coerceIn(0.25f, 2.5f)
    val baseDriverWage = driver?.dailyWageDollars ?: 220
    val driverWage = (baseDriverWage * shiftFraction).roundToInt()

    val depotFuelGallonsCost = ((sim.gallonsBurned - sim.enRouteRefuelGallons).coerceAtLeast(0f) *
        fuelStorage.dieselAvgCostPerGal).roundToInt()
    val netProfit = projectedPayout - driverWage - sim.enRouteRefuelCostDollars - depotFuelGallonsCost

    return DispatchFeasibility(
        canDispatch = blockers.isEmpty(),
        blockers = blockers,
        warnings = warnings,
        projectedPayoutDollars = projectedPayout,
        estimatedFuelBurnGal = sim.gallonsBurned,
        estimatedMpg = sim.liveMpg,
        enRouteRefuelCostDollars = sim.enRouteRefuelCostDollars,
        driverWageDollars = driverWage,
        estimatedNetProfitDollars = netProfit,
        etaMinutes = etaMinutes,
    )
}

fun calculateCarrierSafetyScore(
    cityHallState: PersistedCityHallState,
    garageState: PersistedGarageState,
): Int {
    var score = 85
    if (cityHallState.auditVerified) score += 6
    val wornUnits = garageState.trucks.count { it.overallCondition < 35 } +
        garageState.trailers.count { it.overallCondition < 35 }
    val expiredTrailers = garageState.trailers.count { it.dotDaysRemaining <= 0 }
    score -= (wornUnits * 4)
    score -= (expiredTrailers * 5)
    return score.coerceIn(0, 100)
}

@Immutable
data class DaySettlementSummary(
    val previousDay: Int,
    val newDay: Int,
    val completedShiftRoutes: Int,
    val shiftRevenueDollars: Int,
    val fleetOverheadPaidDollars: Int,
    val loanInstallmentsPaidDollars: Int,
    val loansSettledCount: Int,
    val treasuryInterestDollars: Int,
    val unpaidShortfallDollars: Int,
    val expiredDotTrailerCodes: List<String>,
) {
    val netCashDeltaDollars: Int
        get() = shiftRevenueDollars + treasuryInterestDollars - fleetOverheadPaidDollars - loanInstallmentsPaidDollars
}


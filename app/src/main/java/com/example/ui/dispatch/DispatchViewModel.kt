package com.example.ui.dispatch

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityHallRepository
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DispatchFeasibility
import com.example.data.DispatchJobStatus
import com.example.data.DispatchedJob
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.JobSimulationController
import com.example.data.JobSource
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.data.PersistedJobEngineState
import com.example.data.QueuedFreightJob
import com.example.data.CentralLogEntry
import com.example.data.CompletedJobRecord
import com.example.data.calculateCarrierSafetyScore
import com.example.data.evaluateDispatchFeasibility
import com.example.data.mergeFleetDrivers
import com.example.ui.freight.RegionalFreight
import com.example.ui.fuel.FuelStorageState
import com.example.ui.garage.FleetDriver
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.TrailerBodyType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class DispatchTab(val title: String) {
    QUEUED("Job Queue"),
    ACTIVE("Active Fleet"),
    TERMINAL_LTL("Terminal LTL"),
    COMPLETED("Central Log"),
}

@Immutable
data class DispatchUiState(
    val companyCapitalDollars: Int = 0,
    val companyDay: Int = 1,
    val selectedTab: DispatchTab = DispatchTab.QUEUED,
    val queuedJobs: List<QueuedFreightJob> = emptyList(),
    val activeRoutes: List<DispatchedJob> = emptyList(),
    val completedJobs: List<CompletedJobRecord> = emptyList(),
    val centralLogs: List<CentralLogEntry> = emptyList(),
    val spotBoardJobs: List<QueuedFreightJob> = defaultSpotBoardJobs(),
    val regionalLtlJobs: List<RegionalFreight> = defaultRegionalLtlJobs(0),
    val trucks: List<GarageTruck> = emptyList(),
    val trailers: List<GarageTrailer> = emptyList(),
    val drivers: List<FleetDriver> = emptyList(),
    val idleTrucks: List<GarageTruck> = emptyList(),
    val idleDrivers: List<FleetDriver> = emptyList(),
    val cityHallState: PersistedCityHallState = PersistedCityHallState(),
    val safetyScore: Int = 85,
    val fuelStorage: FuelStorageState = FuelStorageState(),
    val dailyRevenueDollars: Int = 0,
    val dailyOverheadDollars: Int = 0,
    val assigningJob: QueuedFreightJob? = null,
    val selectedTruckId: String? = null,
    val selectedDriverId: String? = null,
    val feasibility: DispatchFeasibility? = null,
    val statusNotice: String? = null,
) {
    fun trailerForTruck(truck: GarageTruck): GarageTrailer? =
        truck.attachedTrailerId?.let { tid -> trailers.firstOrNull { it.id == tid } }

    fun truckById(id: String): GarageTruck? = trucks.firstOrNull { it.id == id }
}

private data class DispatchLocalState(
    val selectedTab: DispatchTab = DispatchTab.QUEUED,
    val ltlManifestCycle: Int = 0,
    val regionalLtlJobs: List<RegionalFreight> = defaultRegionalLtlJobs(0),
    val assigningJob: QueuedFreightJob? = null,
    val selectedTruckId: String? = null,
    val selectedDriverId: String? = null,
    val statusNotice: String? = null,
)

class DispatchViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val cityHallRepository: CityHallRepository,
    private val jobEngineRepository: JobEngineRepository,
    private val simulationController: JobSimulationController,
) : ViewModel() {

    private val localState = MutableStateFlow(DispatchLocalState())

    val uiState: StateFlow<DispatchUiState> = combine(
        companyRepository.activeCompany,
        garageRepository.garageState,
        cityHallRepository.cityHallState,
        jobEngineRepository.jobEngineState,
        localState,
    ) { profile, garage, cityHall, engine, local ->
        val p = profile ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val allDrivers = mergeFleetDrivers(engine.hiredDrivers)
        val activeEnRoute = engine.activeDispatches.filter { it.status == DispatchJobStatus.EN_ROUTE }
        val busyTruckIds = activeEnRoute.map { it.truckId }.toSet()
        val busyDriverIds = activeEnRoute.map { it.driverId }.toSet()
        val idleTrucks = garage.trucks.filter { it.id !in busyTruckIds }
        val idleDrivers = allDrivers.filter { it.id !in busyDriverIds }
        val safetyScore = calculateCarrierSafetyScore(cityHall, garage)

        val dayRevenue = engine.completedJobs
            .filter { it.completedDay == p.day }
            .sumOf { it.grossPayoutDollars }
        val dayExpenses = engine.completedJobs
            .filter { it.completedDay == p.day }
            .sumOf { it.driverWageDollars + it.fuelCostDollars }
        val fleetDailyBase = garage.trucks.sumOf { it.dailyOverheadDollars } +
            garage.trailers.sumOf { it.dailyOverheadDollars }

        val assigningJob = local.assigningJob
        val matchingIdleTrucks = if (assigningJob != null && assigningJob.recommendedTrailerType != null) {
            val unattachedMatchingTrailers = garage.trailers.filter { trl ->
                val attachedElsewhere = garage.trucks.any { it.attachedTrailerId == trl.id }
                val enRoute = activeEnRoute.any { it.trailerId == trl.id }
                !attachedElsewhere && !enRoute && trl.bodyType == assigningJob.recommendedTrailerType
            }
            idleTrucks.filter { truck ->
                val trailer = truck.attachedTrailerId?.let { tid -> garage.trailers.firstOrNull { it.id == tid } }
                trailer?.bodyType == assigningJob.recommendedTrailerType ||
                    unattachedMatchingTrailers.any { it.id != trailer?.id }
            }
        } else {
            idleTrucks
        }

        val resolvedTruckId = local.selectedTruckId
            ?.takeIf { tid -> matchingIdleTrucks.any { it.id == tid } }
            ?: matchingIdleTrucks.firstOrNull { it.attachedTrailerId != null && it.assignedDriverId != null }?.id
            ?: matchingIdleTrucks.firstOrNull { it.attachedTrailerId != null }?.id
            ?: matchingIdleTrucks.firstOrNull()?.id
        val resolvedDriverId = garage.trucks.firstOrNull { it.id == resolvedTruckId }?.assignedDriverId
            ?.takeIf { did -> did !in busyDriverIds }

        val feasibility = if (assigningJob != null && resolvedTruckId != null) {
            val truck = garage.trucks.firstOrNull { it.id == resolvedTruckId }
            val driver = resolvedDriverId?.let { did -> allDrivers.firstOrNull { it.id == did } }
            if (truck != null) {
                val trailer = truck.attachedTrailerId?.let { tid -> garage.trailers.firstOrNull { it.id == tid } }
                evaluateDispatchFeasibility(
                    job = assigningJob,
                    truck = truck,
                    trailer = trailer,
                    driver = driver,
                    cityHallState = cityHall,
                    activeDispatches = engine.activeDispatches,
                    safetyScore = safetyScore,
                    fuelStorage = garage.fuelStorage,
                    fuelSurchargePassThrough = p.fuelSurchargePassThrough,
                    dotComplianceMode = p.dotComplianceMode,
                )
            } else {
                null
            }
        } else {
            null
        }

        val resolvedTab = if (
            local.selectedTab == DispatchTab.QUEUED &&
            engine.queuedJobs.isEmpty() &&
            activeEnRoute.isNotEmpty()
        ) {
            DispatchTab.ACTIVE
        } else {
            local.selectedTab
        }

        DispatchUiState(
            companyCapitalDollars = p.capitalDollars,
            companyDay = p.day,
            selectedTab = resolvedTab,
            queuedJobs = engine.queuedJobs,
            activeRoutes = activeEnRoute,
            completedJobs = engine.completedJobs,
            centralLogs = engine.centralLogs,
            regionalLtlJobs = local.regionalLtlJobs,
            trucks = garage.trucks,
            trailers = garage.trailers,
            drivers = allDrivers,
            idleTrucks = idleTrucks,
            idleDrivers = idleDrivers,
            cityHallState = cityHall,
            safetyScore = safetyScore,
            fuelStorage = garage.fuelStorage,
            dailyRevenueDollars = dayRevenue,
            dailyOverheadDollars = dayExpenses + fleetDailyBase,
            assigningJob = assigningJob,
            selectedTruckId = resolvedTruckId,
            selectedDriverId = resolvedDriverId,
            feasibility = feasibility,
            statusNotice = local.statusNotice,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DispatchUiState())

    fun selectTab(tab: DispatchTab) {
        localState.update { it.copy(selectedTab = tab) }
    }

    fun openAssignSheet(job: QueuedFreightJob) {
        localState.update {
            it.copy(
                assigningJob = job,
                selectedTruckId = null,
                selectedDriverId = null,
                statusNotice = null,
            )
        }
    }

    fun openSpotJobPicker(spotJob: QueuedFreightJob = defaultSpotBoardJobs().first()) {
        openAssignSheet(spotJob)
    }

    fun bookLtlJob(job: RegionalFreight, openAssignImmediately: Boolean = false) {
        val queued = QueuedFreightJob(
            id = UUID.randomUUID().toString(),
            source = JobSource.FREIGHT_DOCK,
            externalRefId = "ltl_${job.id}",
            title = "${job.cargoDesc} (${job.originCity} -> ${job.destCity})",
            shipperOrDepartment = "Regional Cross-Dock",
            cargoSummary = "${job.pallets} Pallets · ${job.weightLbs} lbs" +
                (job.hazardClass?.let { " · $it" } ?: ""),
            origin = job.originCity,
            destination = job.destCity,
            distanceMiles = job.distanceMiles,
            weightLbs = job.weightLbs,
            basePayoutDollars = job.payoutDollars,
            requiredPermit = job.requiredPermit,
            recommendedTrailerType = job.recommendedTrailer,
            minSafetyScore = 60,
        )
        viewModelScope.launch {
            val added = jobEngineRepository.enqueueJob(queued)
            if (added) {
                localState.update { state ->
                    state.copy(
                        regionalLtlJobs = state.regionalLtlJobs.filterNot { it.id == job.id },
                        assigningJob = if (openAssignImmediately) queued else state.assigningJob,
                        selectedTruckId = if (openAssignImmediately) null else state.selectedTruckId,
                        selectedDriverId = if (openAssignImmediately) null else state.selectedDriverId,
                        statusNotice = if (openAssignImmediately) null else "Booked LTL run ${job.cargoDesc} into Job Queue.",
                    )
                }
            } else {
                localState.update { it.copy(statusNotice = "This LTL load is already queued for dispatch.") }
            }
        }
    }

    fun refreshLtlManifest() {
        localState.update { state ->
            val nextCycle = state.ltlManifestCycle + 1
            state.copy(
                ltlManifestCycle = nextCycle,
                regionalLtlJobs = defaultRegionalLtlJobs(nextCycle),
                statusNotice = "Regional Cross-Dock manifest refreshed with new LTL freight.",
            )
        }
    }

    fun closeAssignSheet() {
        localState.update { it.copy(assigningJob = null) }
    }

    fun selectAssignmentTruck(truckId: String) {
        localState.update { it.copy(selectedTruckId = truckId) }
    }

    fun selectAssignmentDriver(driverId: String) {
        localState.update { it.copy(selectedDriverId = driverId) }
    }

    fun quickHitchTrailer(truckId: String, trailerId: String?) {
        val state = uiState.value
        if (trailerId != null && state.activeRoutes.any { it.trailerId == trailerId }) {
            val trailerUnit = state.trailers.firstOrNull { it.id == trailerId }?.unitCode ?: "Trailer"
            localState.update {
                it.copy(statusNotice = "$trailerUnit is currently rolling en route and cannot be swapped.")
            }
            return
        }
        val truckUnit = state.trucks.firstOrNull { it.id == truckId }?.unitCode ?: "Tractor"
        val trailerUnit = trailerId?.let { tid -> state.trailers.firstOrNull { it.id == tid }?.unitCode }
        val updatedTrucks = state.trucks.map { truck ->
            when {
                truck.id == truckId -> truck.copy(attachedTrailerId = trailerId)
                trailerId != null && truck.attachedTrailerId == trailerId -> truck.copy(attachedTrailerId = null)
                else -> truck
            }
        }
        viewModelScope.launch {
            garageRepository.saveTrucks(updatedTrucks)
            localState.update {
                it.copy(
                    statusNotice = if (trailerUnit != null) {
                        "Hitched $trailerUnit to $truckUnit — ready for dispatch."
                    } else {
                        "Unhitched trailer from $truckUnit (bobtail)."
                    },
                )
            }
        }
    }

    fun confirmDispatch() {
        val state = uiState.value
        val job = state.assigningJob ?: return
        val truckId = state.selectedTruckId ?: run {
            localState.update { it.copy(statusNotice = "Select an available tractor first.") }
            return
        }
        val truck = state.trucks.firstOrNull { it.id == truckId }
        val driverId = truck?.assignedDriverId ?: run {
            localState.update { it.copy(statusNotice = "Assign a CDL driver to ${truck?.unitCode ?: "this tractor"} in Garage or Drivers first.") }
            return
        }

        viewModelScope.launch {
            val result = if (job.source == JobSource.SPOT_BOARD && state.queuedJobs.none { it.id == job.id }) {
                simulationController.dispatchSpotContract(
                    truckId = truckId,
                    driverId = driverId,
                    title = job.title,
                    cargoSummary = job.cargoSummary,
                    origin = job.origin,
                    destination = job.destination,
                    distanceMiles = job.distanceMiles,
                    weightLbs = job.weightLbs,
                    basePayoutDollars = job.basePayoutDollars,
                )
            } else {
                simulationController.dispatchQueuedJob(
                    queuedJobId = job.id,
                    truckId = truckId,
                    driverId = driverId,
                )
            }

            result.fold(
                onSuccess = { dispatched ->
                    localState.update {
                        it.copy(
                            assigningJob = null,
                            selectedTab = DispatchTab.ACTIVE,
                            statusNotice = "Dispatched ${dispatched.bolNumber}: ${dispatched.truckUnit} with ${dispatched.driverName} rolling to ${dispatched.destination} (${dispatched.etaMinutesRemaining}m ETA).",
                        )
                    }
                },
                onFailure = { err ->
                    localState.update {
                        it.copy(statusNotice = err.message ?: "Unable to dispatch load.")
                    }
                },
            )
        }
    }

    fun advanceSimulationMinutes(minutes: Int) {
        viewModelScope.launch {
            val completed = simulationController.advanceTimeMinutes(minutes)
            if (completed.isNotEmpty()) {
                val totalNet = completed.sumOf { it.grossPayoutDollars - it.driverWageDollars }
                val totalFuel = completed.sumOf { it.fuelBurnedGal.toDouble() }
                localState.update {
                    it.copy(
                        statusNotice = "Completed ${completed.size} route(s): credited +$$totalNet to Capital after driver wages (burned ${String.format(Locale.US, "%.1f", totalFuel)} gal diesel).",
                    )
                }
            }
        }
    }

    fun completeRouteNow(dispatchId: String) {
        viewModelScope.launch {
            val res = simulationController.completeDispatchNow(dispatchId)
            res.fold(
                onSuccess = { rec ->
                    val netCredit = rec.grossPayoutDollars - rec.driverWageDollars
                    localState.update {
                        it.copy(
                            statusNotice = "Delivered ${rec.bolNumber} (${rec.distanceMiles} mi): Gross +$${rec.grossPayoutDollars} · Driver -$${rec.driverWageDollars} · Credited +$${netCredit} (Burned ${String.format(Locale.US, "%.1f", rec.fuelBurnedGal)} gal).",
                        )
                    }
                },
                onFailure = { err ->
                    localState.update { it.copy(statusNotice = err.message ?: "Could not settle delivery.") }
                },
            )
        }
    }

    fun dismissNotice() = localState.update { it.copy(statusNotice = null) }

    companion object {
        fun provideFactory(
            companyRepo: CompanyRepository,
            garageRepo: GarageRepository,
            cityHallRepo: CityHallRepository,
            jobEngineRepo: JobEngineRepository,
            simulationController: JobSimulationController,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DispatchViewModel(
                    companyRepo,
                    garageRepo,
                    cityHallRepo,
                    jobEngineRepo,
                    simulationController,
                ) as T
        }
    }
}

fun defaultSpotBoardJobs(): List<QueuedFreightJob> = listOf(
    QueuedFreightJob(
        id = "spot_board_regional_1",
        source = JobSource.SPOT_BOARD,
        externalRefId = "spot_dry_1",
        title = "Spot Linehaul · Auto Parts Express",
        shipperOrDepartment = "Midwest Auto Logistics",
        cargoSummary = "Palletized OEM drivetrain & brake assemblies (34,000 lbs)",
        origin = "HQ Freight Terminal",
        destination = "Metro Assembly Hub",
        distanceMiles = 165,
        weightLbs = 34_000,
        basePayoutDollars = 2_450,
        recommendedTrailerType = TrailerBodyType.DRY_VAN,
    ),
    QueuedFreightJob(
        id = "spot_board_regional_2",
        source = JobSource.SPOT_BOARD,
        externalRefId = "spot_tanker_2",
        title = "Spot Liquid · Bulk Diesel Transfer",
        shipperOrDepartment = "Apex Petro Brokers",
        cargoSummary = "Bulk ULSD #2 transfer (41,000 lbs)",
        origin = "East Refinery Rack",
        destination = "Highway Travel Plaza #14",
        distanceMiles = 125,
        weightLbs = 41_000,
        basePayoutDollars = 3_150,
        recommendedTrailerType = TrailerBodyType.FUEL_TANKER,
    ),
)

fun defaultRegionalLtlJobs(cycle: Int): List<RegionalFreight> = listOf(
    RegionalFreight(
        id = "ltl_${cycle}_1",
        originCity = "South City Cross-Dock",
        destCity = "North Civic Center",
        distanceMiles = 110,
        weightLbs = 22_000,
        pallets = 14,
        payoutDollars = 1_950 + (cycle % 3) * 150,
        cargoDesc = "General Retail Pallets",
        recommendedTrailer = TrailerBodyType.DRY_VAN,
        deadlineMinutes = 120,
    ),
    RegionalFreight(
        id = "ltl_${cycle}_2",
        originCity = "Industrial Steel Yard",
        destCity = "Quay 4 Export Ramp",
        distanceMiles = 145,
        weightLbs = 38_000,
        pallets = 18,
        payoutDollars = 3_250,
        cargoDesc = "Structural Steel Coils",
        recommendedTrailer = TrailerBodyType.FLATBED,
        deadlineMinutes = 180,
    ),
    RegionalFreight(
        id = "ltl_${cycle}_3",
        originCity = "Refinery Rack #2",
        destCity = "Regional Airport Fuel Farm",
        distanceMiles = 90,
        weightLbs = 42_000,
        pallets = 1,
        payoutDollars = 3_600,
        cargoDesc = "Bulk Jet-A Aviation Fuel",
        recommendedTrailer = TrailerBodyType.FUEL_TANKER,
        requiredPermit = com.example.data.CityPermitType.HAZMAT,
        hazardClass = "Class 3 Flammable",
        deadlineMinutes = 90,
    ),
    RegionalFreight(
        id = "ltl_${cycle}_4",
        originCity = "Valley Cold Storage",
        destCity = "Metro Grocery Distribution",
        distanceMiles = 190,
        weightLbs = 31_000,
        pallets = 20,
        payoutDollars = 3_450,
        cargoDesc = "Chilled Produce & Dairy",
        recommendedTrailer = TrailerBodyType.REEFER,
        requiredPermit = com.example.data.CityPermitType.COLD_CHAIN,
        deadlineMinutes = 150,
    ),
)

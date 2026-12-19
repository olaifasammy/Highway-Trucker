package com.example.ui.office

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveBankLoan
import com.example.data.BankRepository
import com.example.data.CityHallRepository
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DispatchJobStatus
import com.example.data.DispatchedJob
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.OperatingAuthorityTier
import com.example.data.calculateCarrierSafetyScore
import com.example.data.mergeFleetDrivers
import com.example.ui.garage.FleetDriver
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.TruckTuningTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CompanyOfficeTab(val title: String) {
    OVERVIEW("KPIs & Fleet"),
    DRIVERS("Drivers & Pay"),
    FINANCE("Finance & Tax"),
    POLICIES("Policies"),
}

@Immutable
data class DriverRosterEntry(
    val driver: FleetDriver,
    val assignedTruckId: String?,
    val assignedTruckUnit: String?,
    val assignedTruckName: String?,
    val attachedTrailerLabel: String?,
    val activeRouteBol: String?,
    val activeRouteDest: String?,
)

@Immutable
data class CompanyOfficeUiState(
    val company: CompanyProfile = CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2),
    val selectedTab: CompanyOfficeTab = CompanyOfficeTab.OVERVIEW,
    val netWorthDollars: Int = 50_000,
    val fleetBookValueDollars: Int = 0,
    val bankSavingsDollars: Int = 0,
    val totalLoanDebtDollars: Int = 0,
    val dailyLoanInstallmentDollars: Int = 0,
    val dailyFleetOverheadDollars: Int = 0,
    val dailyDriverPayrollDollars: Int = 0,
    val accruedTaxesDollars: Int = 0,
    val lifetimeRevenueDollars: Int = 0,
    val lifetimeExpensesDollars: Int = 0,
    val dayRevenueDollars: Int = 0,
    val safetyScore: Int = 88,
    val auditVerified: Boolean = false,
    val authorityTier: OperatingAuthorityTier = OperatingAuthorityTier.LOCAL,
    val unlockedPermitCount: Int = 0,
    val truckCount: Int = 0,
    val trailerCount: Int = 0,
    val avgFleetConditionPct: Int = 100,
    val unitsNeedingServiceCount: Int = 0,
    val activeRouteCount: Int = 0,
    val driverEntries: List<DriverRosterEntry> = emptyList(),
    val unassignedTrucks: List<GarageTruck> = emptyList(),
    val activeLoans: List<ActiveBankLoan> = emptyList(),
    val draftCompanyName: String = "",
    val statusNotice: String? = null,
)

private data class OfficeLocalState(
    val selectedTab: CompanyOfficeTab = CompanyOfficeTab.OVERVIEW,
    val draftNameOverride: String? = null,
    val statusNotice: String? = null,
)

class CompanyOfficeViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val cityHallRepository: CityHallRepository,
    private val bankRepository: BankRepository,
    private val jobEngineRepository: JobEngineRepository,
) : ViewModel() {

    private val localState = MutableStateFlow(OfficeLocalState())

    val uiState: StateFlow<CompanyOfficeUiState> = combine(
        companyRepository.activeCompany,
        garageRepository.garageState,
        cityHallRepository.cityHallState,
        bankRepository.bankState,
        jobEngineRepository.jobEngineState,
        localState,
    ) { values ->
        val profile = (values[0] as? CompanyProfile) ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val garage = values[1] as com.example.data.PersistedGarageState
        val cityHall = values[2] as com.example.data.PersistedCityHallState
        val bank = values[3] as com.example.data.PersistedBankState
        val engine = values[4] as com.example.data.PersistedJobEngineState
        val local = values[5] as OfficeLocalState

        val drivers = mergeFleetDrivers(engine.hiredDrivers)
        val activeEnRoute = engine.activeDispatches.filter { it.status == DispatchJobStatus.EN_ROUTE }

        val driverEntries = drivers.map { d ->
            val active = activeEnRoute.firstOrNull { it.driverId == d.id }
            val assignedTruck = garage.trucks.firstOrNull { it.assignedDriverId == d.id }
            val attachedTrailer = assignedTruck?.attachedTrailerId?.let { tid ->
                garage.trailers.firstOrNull { it.id == tid }
            }
            DriverRosterEntry(
                driver = d,
                assignedTruckId = assignedTruck?.id,
                assignedTruckUnit = assignedTruck?.unitCode,
                assignedTruckName = assignedTruck?.name,
                attachedTrailerLabel = attachedTrailer?.let { "${it.unitCode} (${it.bodyType.displayCategory})" },
                activeRouteBol = active?.bolNumber,
                activeRouteDest = active?.destination,
            )
        }
        val unassignedTrucks = garage.trucks.filter { it.assignedDriverId == null }

        val trucksValue = garage.trucks.sumOf { truck ->
            val base = when (truck.tuningTier) {
                TruckTuningTier.STAGE_1_UTILITY -> 85_000
                TruckTuningTier.STAGE_2_COMMERCIAL -> 125_000
                TruckTuningTier.STAGE_3_FLAGSHIP -> 165_000
            }
            (base * (truck.overallCondition / 100.0)).toInt()
        }
        val trailersValue = garage.trailers.sumOf { trailer ->
            val base = when (trailer.bodyType) {
                TrailerBodyType.DRY_VAN -> 38_000
                TrailerBodyType.REEFER -> 62_000
                TrailerBodyType.FLATBED -> 32_000
                TrailerBodyType.LOWBOY -> 58_000
                TrailerBodyType.FUEL_TANKER -> 54_000
                TrailerBodyType.CONTAINER_CHASSIS -> 24_000
                TrailerBodyType.CURTAINSIDER -> 36_000
            }
            (base * (trailer.overallCondition / 100.0)).toInt()
        }
        val fleetValue = trucksValue + trailersValue
        val savings = bank.metroSavingsDollars + bank.continentalSavingsDollars
        val debt = bank.activeLoans.sumOf { it.remainingDollars }
        val loanDaily = bank.activeLoans.sumOf { minOf(it.dailyInstallmentDollars, it.remainingDollars) }
        val fleetOverhead = garage.trucks.sumOf { it.dailyOverheadDollars } +
            garage.trailers.sumOf { it.dailyOverheadDollars }
        val driverPayroll = drivers.sumOf { it.dailyWageDollars }
        val netWorth = profile.capitalDollars + fleetValue + savings - debt

        val allConditions = garage.trucks.map { it.overallCondition } + garage.trailers.map { it.overallCondition }
        val avgCond = if (allConditions.isEmpty()) 100 else allConditions.average().toInt()
        val needsService = garage.trucks.count { it.overallCondition < profile.serviceAlertThresholdPct } +
            garage.trailers.count { it.overallCondition < profile.serviceAlertThresholdPct }

        val dayRev = engine.completedJobs
            .filter { it.completedDay == profile.day }
            .sumOf { it.grossPayoutDollars }

        CompanyOfficeUiState(
            company = profile,
            selectedTab = local.selectedTab,
            netWorthDollars = netWorth,
            fleetBookValueDollars = fleetValue,
            bankSavingsDollars = savings,
            totalLoanDebtDollars = debt,
            dailyLoanInstallmentDollars = loanDaily,
            dailyFleetOverheadDollars = fleetOverhead,
            dailyDriverPayrollDollars = driverPayroll,
            accruedTaxesDollars = engine.accruedIftaFuelTaxDollars + engine.accruedMileageTaxDollars,
            lifetimeRevenueDollars = engine.totalRevenueDollars,
            lifetimeExpensesDollars = engine.totalExpensesDollars,
            dayRevenueDollars = dayRev,
            safetyScore = calculateCarrierSafetyScore(cityHall, garage),
            auditVerified = cityHall.auditVerified,
            authorityTier = cityHall.authorityTier,
            unlockedPermitCount = cityHall.unlockedPermits.size,
            truckCount = garage.trucks.size,
            trailerCount = garage.trailers.size,
            avgFleetConditionPct = avgCond,
            unitsNeedingServiceCount = needsService,
            activeRouteCount = activeEnRoute.size,
            driverEntries = driverEntries,
            unassignedTrucks = unassignedTrucks,
            activeLoans = bank.activeLoans,
            draftCompanyName = local.draftNameOverride ?: profile.name,
            statusNotice = local.statusNotice,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanyOfficeUiState())

    fun selectTab(tab: CompanyOfficeTab) {
        localState.update { it.copy(selectedTab = tab) }
    }

    fun onDraftNameChanged(raw: String) {
        localState.update { it.copy(draftNameOverride = raw) }
    }

    fun saveCompanyRename() {
        val draft = localState.value.draftNameOverride ?: return
        viewModelScope.launch {
            val ok = companyRepository.renameCompany(draft)
            localState.update {
                if (ok) {
                    it.copy(
                        draftNameOverride = null,
                        statusNotice = "Updated operating company name to ${draft.trim()}.",
                    )
                } else {
                    it.copy(statusNotice = "Company name must be at least 2 characters.")
                }
            }
        }
    }

    fun setGovernorCapPolicy(mph: Int) {
        val current = uiState.value.company
        viewModelScope.launch {
            companyRepository.updatePolicies(
                governorCapMph = mph,
                serviceAlertThresholdPct = current.serviceAlertThresholdPct,
                fuelSurchargePassThrough = current.fuelSurchargePassThrough,
                dotComplianceMode = current.dotComplianceMode,
            )
            // Apply policy ceiling smoothly across fleet tractors without stripping custom lower caps
            val garage = garageRepository.garageState.first()
            val updatedTrucks = garage.trucks.map { t ->
                if (t.governorMph > mph || t.governorMph == current.governorCapMph) {
                    t.copy(governorMph = mph.coerceIn(55, t.maxGovernorMph))
                } else {
                    t
                }
            }
            garageRepository.saveTrucks(updatedTrucks)
            localState.update {
                it.copy(statusNotice = "Fleet governor cap policy set to $mph mph across active tractors.")
            }
        }
    }

    fun setServiceThresholdPolicy(pct: Int) {
        val current = uiState.value.company
        viewModelScope.launch {
            companyRepository.updatePolicies(
                governorCapMph = current.governorCapMph,
                serviceAlertThresholdPct = pct,
                fuelSurchargePassThrough = current.fuelSurchargePassThrough,
                dotComplianceMode = current.dotComplianceMode,
            )
            localState.update {
                it.copy(statusNotice = "Preventative maintenance alert threshold set to $pct%.")
            }
        }
    }

    fun toggleFuelSurchargePolicy() {
        val current = uiState.value.company
        val next = !current.fuelSurchargePassThrough
        viewModelScope.launch {
            companyRepository.updatePolicies(
                governorCapMph = current.governorCapMph,
                serviceAlertThresholdPct = current.serviceAlertThresholdPct,
                fuelSurchargePassThrough = next,
                dotComplianceMode = current.dotComplianceMode,
            )
            localState.update {
                it.copy(
                    statusNotice = if (next) {
                        "Fuel surcharge pass-through enabled (+4% contracted fuel recovery)."
                    } else {
                        "Fuel surcharge pass-through disabled (flat freight quotes only)."
                    },
                )
            }
        }
    }

    fun setDotComplianceMode(mode: String) {
        val current = uiState.value.company
        viewModelScope.launch {
            companyRepository.updatePolicies(
                governorCapMph = current.governorCapMph,
                serviceAlertThresholdPct = current.serviceAlertThresholdPct,
                fuelSurchargePassThrough = current.fuelSurchargePassThrough,
                dotComplianceMode = mode,
            )
            localState.update {
                it.copy(statusNotice = "DOT inspection stance updated to $mode.")
            }
        }
    }

    fun assignDriverToTruck(driverId: String, truckId: String?) {
        viewModelScope.launch {
            val garage = garageRepository.garageState.first()
            val driver = mergeFleetDrivers(jobEngineRepository.jobEngineState.first().hiredDrivers)
                .firstOrNull { it.id == driverId } ?: return@launch
            val updatedTrucks = garage.trucks.map { truck ->
                when {
                    truckId != null && truck.id == truckId -> truck.copy(assignedDriverId = driverId)
                    truck.assignedDriverId == driverId -> truck.copy(assignedDriverId = null)
                    else -> truck
                }
            }
            garageRepository.saveTrucks(updatedTrucks)
            val targetUnit = truckId?.let { tid -> garage.trucks.firstOrNull { it.id == tid }?.unitCode }
            localState.update {
                it.copy(
                    statusNotice = if (targetUnit != null) {
                        "${driver.name} assigned to $targetUnit."
                    } else {
                        "${driver.name} relieved to off-duty pool."
                    },
                )
            }
        }
    }

    fun dismissNotice() {
        localState.update { it.copy(statusNotice = null) }
    }

    companion object {
        fun provideFactory(
            companyRepository: CompanyRepository,
            garageRepository: GarageRepository,
            cityHallRepository: CityHallRepository,
            bankRepository: BankRepository,
            jobEngineRepository: JobEngineRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CompanyOfficeViewModel(
                    companyRepository = companyRepository,
                    garageRepository = garageRepository,
                    cityHallRepository = cityHallRepository,
                    bankRepository = bankRepository,
                    jobEngineRepository = jobEngineRepository,
                ) as T
        }
    }
}

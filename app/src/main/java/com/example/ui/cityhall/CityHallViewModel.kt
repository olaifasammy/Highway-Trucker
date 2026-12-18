package com.example.ui.cityhall

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityHallRepository
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DispatchJobStatus
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.JobSource
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.data.PersistedJobEngineState
import com.example.data.QueuedFreightJob
import com.example.data.calculateCarrierSafetyScore
import com.example.data.mergeFleetDrivers
import com.example.ui.garage.FleetDriver
import com.example.ui.garage.TrailerBodyType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

enum class CityHallTab(val title: String) {
    RECRUITMENT("Recruitment"),
    LABOR_LAW("Roster & Payroll"),
    CIVIC_TENDERS("Civic Tenders"),
}

enum class DriverEndorsement(val label: String, val code: String) {
    HAZMAT("Hazardous Materials", "X"),
    TANKER("Tanker Endorsement", "N"),
    DOUBLES_TRIPLES("Doubles/Triples", "T"),
    PASSENGER("Heavy Oversize", "OS"),
}

@Immutable
data class RecruitmentCandidate(
    val id: String,
    val name: String,
    val age: Int,
    val experienceYears: Int,
    val homeRegion: String,
    val endorsements: List<DriverEndorsement>,
    val safetyScore: Int,
    val personalityTrait: String,
    val preferredRoute: String,
    val weeklySalaryExpectation: Int,
    val signingBonus: Int,
    val availabilityStatus: String = "Available",
)

@Immutable
data class DynamicMunicipalTender(
    val id: String,
    val title: String,
    val department: String,
    val cargoSummary: String,
    val distanceMiles: Int,
    val weightLbs: Int,
    val rewardDollars: Int,
    val minSafetyScore: Int,
)

@Immutable
data class CityHallUiState(
    val companyCapitalDollars: Int = 0,
    val safetyScore: Int = 85,
    val selectedTab: CityHallTab = CityHallTab.RECRUITMENT,
    val candidates: List<RecruitmentCandidate> = emptyList(),
    val activeHires: List<FleetDriver> = emptyList(),
    val busyDriverIds: Set<String> = emptySet(),
    val dynamicTenders: List<DynamicMunicipalTender> = emptyList(),
    val claimedTenders: Set<String> = emptySet(),
    val statusNotice: String? = null,
    val recruitmentCost: Int = 250,
) {
    val totalDailyPayrollDollars: Int
        get() = activeHires.sumOf { it.dailyWageDollars }
}

class CityHallViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val cityHallRepository: CityHallRepository,
    private val jobEngineRepository: JobEngineRepository,
) : ViewModel() {

    private var candidateCycle = 0
    private val _selectedTab = MutableStateFlow(CityHallTab.RECRUITMENT)
    private val _statusNotice = MutableStateFlow<String?>(null)
    private val _candidates = MutableStateFlow(generateCandidates(0))
    private val _dynamicTenders = MutableStateFlow(generateTenders())

    val uiState: StateFlow<CityHallUiState> = combine(
        companyRepository.activeCompany,
        garageRepository.garageState,
        cityHallRepository.cityHallState,
        jobEngineRepository.jobEngineState,
        _selectedTab,
        _candidates,
        _dynamicTenders,
        _statusNotice,
    ) { args: Array<Any?> ->
        val p = args[0] as? CompanyProfile
        val g = args[1] as PersistedGarageState
        val ch = args[2] as PersistedCityHallState
        val engine = args[3] as PersistedJobEngineState
        val t = args[4] as CityHallTab
        @Suppress("UNCHECKED_CAST")
        val c = args[5] as List<RecruitmentCandidate>
        @Suppress("UNCHECKED_CAST")
        val dt = args[6] as List<DynamicMunicipalTender>
        val sn = args[7] as String?

        val allDrivers = mergeFleetDrivers(engine.hiredDrivers)
        val busyIds = engine.activeDispatches
            .filter { it.status == DispatchJobStatus.EN_ROUTE }
            .map { it.driverId }
            .toSet()

        CityHallUiState(
            companyCapitalDollars = p?.capitalDollars ?: 0,
            safetyScore = calculateCarrierSafetyScore(ch, g),
            selectedTab = t,
            candidates = c,
            activeHires = allDrivers,
            busyDriverIds = busyIds,
            dynamicTenders = dt,
            claimedTenders = ch.claimedTenders,
            statusNotice = sn,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CityHallUiState(),
    )

    fun selectTab(tab: CityHallTab) {
        _selectedTab.value = tab
    }

    fun hireDriver(candidate: RecruitmentCandidate) {
        viewModelScope.launch {
            val totalCost = candidate.signingBonus
            val approved = companyRepository.spendCapital(totalCost)
            if (!approved) {
                _statusNotice.value = "Insufficient funds for signing bonus: $$totalCost"
                return@launch
            }

            val dailyWage = (candidate.weeklySalaryExpectation / 5f).roundToInt().coerceAtLeast(240)
            val endorsementTag = candidate.endorsements.firstOrNull()?.label ?: candidate.personalityTrait
            val newDriver = FleetDriver(
                id = "drv_${UUID.randomUUID().toString().take(8)}",
                name = candidate.name,
                specialty = "$endorsementTag (${candidate.experienceYears}yr)",
                safetyScore = candidate.safetyScore,
                dailyWageDollars = dailyWage,
            )
            jobEngineRepository.addHiredDriver(newDriver)
            jobEngineRepository.recordExpense(totalCost)

            _statusNotice.value = "Hired ${candidate.name} (-$$totalCost bonus, $$dailyWage/day)! Now available in Garage & Dispatch."
            _candidates.update { list -> list.filterNot { it.id == candidate.id } }
        }
    }

    fun refreshCandidates() {
        viewModelScope.launch {
            val approved = companyRepository.spendCapital(250)
            if (!approved) {
                _statusNotice.value = "Insufficient funds to run recruitment ads ($250)."
                return@launch
            }
            jobEngineRepository.recordExpense(250)
            candidateCycle += 1
            _candidates.value = generateCandidates(candidateCycle)
            _statusNotice.value = "New CDL applicants posted to Labor Center (-$250)."
        }
    }

    fun claimTender(tender: DynamicMunicipalTender) {
        viewModelScope.launch {
            val state = uiState.value
            if (tender.id in state.claimedTenders) return@launch
            if (state.safetyScore < tender.minSafetyScore) {
                _statusNotice.value = "Carrier safety score (${state.safetyScore}%) below municipal minimum (${tender.minSafetyScore}%)."
                return@launch
            }

            cityHallRepository.markTenderClaimed(tender.id)
            val queued = QueuedFreightJob(
                id = UUID.randomUUID().toString(),
                source = JobSource.CITY_HALL_TENDER,
                externalRefId = "civic_${tender.id}",
                title = tender.title,
                shipperOrDepartment = tender.department,
                cargoSummary = tender.cargoSummary,
                origin = "${tender.department} Yard",
                destination = "Municipal District",
                distanceMiles = tender.distanceMiles,
                weightLbs = tender.weightLbs,
                basePayoutDollars = tender.rewardDollars,
                recommendedTrailerType = TrailerBodyType.DRY_VAN,
                minSafetyScore = tender.minSafetyScore,
            )
            jobEngineRepository.enqueueJob(queued)
            _statusNotice.value = "Civic Tender Accepted: '${tender.title}' queued in Dispatch Control."
        }
    }

    fun dismissNotice() {
        _statusNotice.value = null
    }

    private fun generateTenders(): List<DynamicMunicipalTender> {
        return listOf(
            DynamicMunicipalTender(
                id = "civic_01",
                title = "Downtown Transit Tire & Parts Run",
                department = "Metro Transit Authority",
                cargoSummary = "Palletized commercial coach tires, brakes, and depot tools.",
                distanceMiles = 95,
                weightLbs = 26_000,
                rewardDollars = 2_450,
                minSafetyScore = 70,
            ),
            DynamicMunicipalTender(
                id = "civic_02",
                title = "Municipal Park Mulch & Timber",
                department = "Parks & Rec Dept.",
                cargoSummary = "Landscaping timber and bulk mulch totes for civic greenways.",
                distanceMiles = 55,
                weightLbs = 32_000,
                rewardDollars = 1_650,
                minSafetyScore = 65,
            ),
            DynamicMunicipalTender(
                id = "civic_03",
                title = "Waterworks Pipe & Valve Supply",
                department = "City Utilities Board",
                cargoSummary = "Ductile iron water mains and pump valves for North Civic.",
                distanceMiles = 135,
                weightLbs = 41_000,
                rewardDollars = 3_350,
                minSafetyScore = 75,
            ),
        )
    }

    private fun generateCandidates(cycle: Int): List<RecruitmentCandidate> {
        val pools = listOf(
            listOf("Elias Thorne", "Sarah Jenkins", "Viktor Drago", "Maya Al-Farsi", "Leo Brooks"),
            listOf("Nolan Mercer", "Chloe Takahashi", "Dante Rossi", "Hannah Lindqvist", "Omar Hassan"),
            listOf("Trevor Cole", "Sofia Navarro", "Mateo Silva", "Avery Bennett", "Kenji Sato"),
        )
        val names = pools[cycle % pools.size]
        val regions = listOf("Midwest Hub", "Gulf Coast", "Tri-State Area", "Pacific Corridor")
        val traits = listOf("Reliable", "Fuel-Efficient", "Heavy-Haul Vet", "Mechanical-Minded", "Night-Owl")

        return names.map { name ->
            RecruitmentCandidate(
                id = UUID.randomUUID().toString(),
                name = name,
                age = (26..56).random(),
                experienceYears = (2..24).random(),
                homeRegion = regions.random(),
                endorsements = DriverEndorsement.entries.shuffled().take((1..2).random()),
                safetyScore = (82..98).random(),
                personalityTrait = traits.random(),
                preferredRoute = "Linehaul",
                weeklySalaryExpectation = (1_350..2_200).random(),
                signingBonus = (650..2_800).random(),
            )
        }
    }

    companion object {
        fun provideFactory(
            companyRepository: CompanyRepository,
            garageRepository: GarageRepository,
            cityHallRepository: CityHallRepository,
            jobEngineRepository: JobEngineRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CityHallViewModel(
                    companyRepository,
                    garageRepository,
                    cityHallRepository,
                    jobEngineRepository,
                ) as T
            }
        }
    }
}

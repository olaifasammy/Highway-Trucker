package com.example.ui.cityhall

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.ui.garage.FleetDriver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class CityHallTab(val title: String) {
    RECRUITMENT("Recruitment"),
    LABOR_LAW("Labor Law"),
    CIVIC_TENDERS("Civic Tenders"),
}

enum class DriverEndorsement(val label: String, val code: String) {
    HAZMAT("Hazardous Materials", "X"),
    TANKER("Tanker Endorsement", "N"),
    DOUBLES_TRIPLES("Doubles/Triples", "T"),
    PASSENGER("Passenger", "P"),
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
    val rewardDollars: Int,
    val minSafetyScore: Int,
)

@Immutable
data class CityHallUiState(
    val companyCapitalDollars: Int = 0,
    val selectedTab: CityHallTab = CityHallTab.RECRUITMENT,
    val candidates: List<RecruitmentCandidate> = emptyList(),
    val activeHires: List<FleetDriver> = emptyList(),
    val dynamicTenders: List<DynamicMunicipalTender> = emptyList(),
    val claimedTenders: Set<String> = emptySet(),
    val statusNotice: String? = null,
    val recruitmentCost: Int = 250,
)

class CityHallViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(CityHallTab.RECRUITMENT)
    private val _statusNotice = MutableStateFlow<String?>(null)
    private val _candidates = MutableStateFlow(generateCandidates())
    private val _claimedTenders = MutableStateFlow<Set<String>>(emptySet())
    private val _dynamicTenders = MutableStateFlow(generateTenders())

    val uiState: StateFlow<CityHallUiState> = combine(
        companyRepository.activeCompany,
        garageRepository.garageState,
        _selectedTab,
        _candidates,
        _dynamicTenders,
        _claimedTenders,
        _statusNotice
    ) { args: Array<Any?> ->
        val p = args[0] as? com.example.data.CompanyProfile
        val g = args[1] as com.example.data.PersistedGarageState
        val t = args[2] as CityHallTab
        val c = args[3] as List<RecruitmentCandidate>
        val dt = args[4] as List<DynamicMunicipalTender>
        val ct = args[5] as Set<String>
        val sn = args[6] as String?
        
        CityHallUiState(
            companyCapitalDollars = p?.capitalDollars ?: 0,
            selectedTab = t,
            candidates = c,
            activeHires = com.example.ui.garage.defaultFleetDrivers(),
            dynamicTenders = dt,
            claimedTenders = ct,
            statusNotice = sn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CityHallUiState()
    )

    fun selectTab(tab: CityHallTab) {
        _selectedTab.value = tab
    }

    fun hireDriver(candidate: RecruitmentCandidate) {
        viewModelScope.launch {
            val profile: com.example.data.CompanyProfile? = companyRepository.activeCompany.first()
            if (profile == null) return@launch
            val totalCost = candidate.signingBonus

            if (profile.capitalDollars < totalCost) {
                _statusNotice.value = "Insufficient funds for signing bonus: $${totalCost}"
                return@launch
            }

            _statusNotice.value = "Successfully hired ${candidate.name}!"
            _candidates.update { list: List<RecruitmentCandidate> ->
                list.filter { c: RecruitmentCandidate -> c.id != candidate.id }
            }
        }
    }

    fun refreshCandidates() {
        viewModelScope.launch {
            val profile: com.example.data.CompanyProfile? = companyRepository.activeCompany.first()
            if (profile == null) return@launch
            if (profile.capitalDollars < 250) {
                _statusNotice.value = "Insufficient funds to run recruitment ads."
                return@launch
            }
            _candidates.value = generateCandidates()
        }
    }

    fun dismissNotice() {
        _statusNotice.value = null
    }

    fun claimTender(tender: DynamicMunicipalTender) {
        _claimedTenders.update { set: Set<String> -> set + tender.id }
        _statusNotice.value = "Local Tender Accepted: ${tender.title}. Assigned to Dispatch."
    }

    private fun generateTenders(): List<DynamicMunicipalTender> {
        return listOf(
            DynamicMunicipalTender(
                id = "tnd_01",
                title = "Emergency Road Salt Haul",
                department = "City Public Works",
                cargoSummary = "Bulk rock salt for upcoming winter storm prep.",
                distanceMiles = 140,
                rewardDollars = 2800,
                minSafetyScore = 70,
            ),
            DynamicMunicipalTender(
                id = "tnd_02",
                title = "Municipal Park Mulch Delivery",
                department = "Parks & Rec",
                cargoSummary = "Organic landscaping mulch for city-wide parks.",
                distanceMiles = 45,
                rewardDollars = 1200,
                minSafetyScore = 65,
            )
        )
    }

    private fun generateCandidates(): List<RecruitmentCandidate> {
        val names = listOf("Elias Thorne", "Sarah Jenkins", "Viktor Drago", "Maya Al-Farsi", "Leo Brooks")
        val regions = listOf("Midwest Hub", "Gulf Coast", "Tri-State Area", "Pacific Corridor")
        val traits = listOf("Reliable", "Fuel-Efficient", "Hard-Worker", "Mechanical-Minded", "Night-Owl")

        return names.map { name: String ->
            RecruitmentCandidate(
                id = UUID.randomUUID().toString(),
                name = name,
                age = (24..60).random(),
                experienceYears = (1..30).random(),
                homeRegion = regions.random(),
                endorsements = DriverEndorsement.entries.shuffled().take((0..3).random()),
                safetyScore = (75..99).random(),
                personalityTrait = traits.random(),
                preferredRoute = "Linehaul",
                weeklySalaryExpectation = (1200..2500).random(),
                signingBonus = (500..5000).random()
            )
        }
    }

    companion object {
        fun provideFactory(
            companyRepository: CompanyRepository,
            garageRepository: GarageRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CityHallViewModel(companyRepository, garageRepository) as T
            }
        }
    }
}

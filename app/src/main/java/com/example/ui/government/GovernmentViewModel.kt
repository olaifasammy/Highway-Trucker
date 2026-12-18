package com.example.ui.government

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityHallRepository
import com.example.data.CityPermitType
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.data.MunicipalTenderType
import com.example.data.OperatingAuthorityTier
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.data.ZoningPermitType
import com.example.ui.garage.defaultFleetDrivers
import com.example.ui.garage.defaultGarageTrailers
import com.example.ui.garage.defaultGarageTrucks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class GovernmentTab(val title: String) {
    AUTHORITY("Authority & Permits"),
    COMPLIANCE("Compliance & Taxes"),
    ZONING("Zoning & Tenders"),
}

enum class SafetyRatingStatus(val label: String) {
    SATISFACTORY("Satisfactory"),
    CONDITIONAL("Conditional"),
    UNSATISFACTORY("Unsatisfactory"),
}

@Immutable
data class GovernmentTaxBreakdown(
    val iftaFuelTaxDollars: Int,
    val highwayMileageTaxDollars: Int,
    val yardPropertyTaxDollars: Int,
    val overdueDays: Int,
) {
    val totalDueDollars: Int
        get() = iftaFuelTaxDollars + highwayMileageTaxDollars + yardPropertyTaxDollars
}

@Immutable
data class DynamicMunicipalTender(
    val id: String,
    val title: String,
    val department: String,
    val cargoSummary: String,
    val distanceMiles: Int,
    val rewardDollars: Int,
    val minSafetyScore: Int,
    val requiredPermit: CityPermitType?,
)

@Immutable
data class GovernmentUiState(
    val companyName: String = "Highway Carrier",
    val companyDay: Int = 1,
    val companyCapitalDollars: Int = 50_000,
    val selectedTab: GovernmentTab = GovernmentTab.AUTHORITY,
    val authorityTier: OperatingAuthorityTier = OperatingAuthorityTier.LOCAL,
    val unlockedPermits: Set<CityPermitType> = emptySet(),
    val unlockedZoning: Set<ZoningPermitType> = emptySet(),
    val claimedTenders: Set<String> = emptySet(),
    val auditVerified: Boolean = false,
    val safetyScore: Int = 92,
    val safetyStatus: SafetyRatingStatus = SafetyRatingStatus.SATISFACTORY,
    val expiredDotTrailers: Int = 0,
    val lowConditionUnits: Int = 0,
    val taxBreakdown: GovernmentTaxBreakdown = GovernmentTaxBreakdown(
        iftaFuelTaxDollars = 0,
        highwayMileageTaxDollars = 0,
        yardPropertyTaxDollars = 0,
        overdueDays = 0,
    ),
    val truckCount: Int = 0,
    val trailerCount: Int = 0,
    val driverCount: Int = defaultFleetDrivers().size,
    val tenderCycle: Int = 0,
    val dynamicTenders: List<DynamicMunicipalTender> = emptyList(),
    val statusNotice: String? = null,
)

private data class GovernmentLocalControls(
    val selectedTab: GovernmentTab = GovernmentTab.AUTHORITY,
    val tenderCycle: Int = 0,
    val statusNotice: String? = null,
)

class GovernmentViewModel(
    private val cityHallRepository: CityHallRepository,
    private val garageRepository: GarageRepository,
    private val companyRepository: CompanyRepository,
) : ViewModel() {

    private val localControls = MutableStateFlow(GovernmentLocalControls())

    val uiState: StateFlow<GovernmentUiState> = combine(
        cityHallRepository.cityHallState,
        garageRepository.garageState,
        companyRepository.activeCompany,
        localControls,
    ) { cityState, garageState, profile, controls ->
        val cs = cityState as com.example.data.PersistedCityHallState
        val gs = garageState as com.example.data.PersistedGarageState
        val p = profile ?: com.example.data.CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val lc = controls as GovernmentLocalControls

        GovernmentUiState(
            companyName = p.name,
            companyDay = p.day,
            companyCapitalDollars = p.capitalDollars,
            selectedTab = lc.selectedTab,
            authorityTier = cs.authorityTier,
            unlockedPermits = cs.unlockedPermits,
            unlockedZoning = cs.unlockedZoning,
            claimedTenders = cs.claimedTenders,
            auditVerified = cs.auditVerified,
            safetyScore = calculateSafetyScore(cs, gs),
            safetyStatus = calculateSafetyStatus(calculateSafetyScore(cs, gs)),
            expiredDotTrailers = countExpiredTrailers(gs),
            lowConditionUnits = countLowConditionUnits(gs),
            taxBreakdown = GovernmentTaxBreakdown(
                iftaFuelTaxDollars = 0,
                highwayMileageTaxDollars = 0,
                yardPropertyTaxDollars = 0,
                overdueDays = 0,
            ),
            truckCount = gs.trucks.size,
            trailerCount = gs.trailers.size,
            tenderCycle = lc.tenderCycle,
            dynamicTenders = getTendersForCycle(lc.tenderCycle),
            statusNotice = lc.statusNotice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GovernmentUiState()
    )

    fun selectTab(tab: GovernmentTab) {
        localControls.update { it.copy(selectedTab = tab) }
    }

    fun purchasePermit(permit: CityPermitType) {
        viewModelScope.launch {
            cityHallRepository.unlockPermit(permit)
        }
    }

    fun purchaseZoning(zoning: ZoningPermitType) {
        viewModelScope.launch {
            cityHallRepository.unlockZoning(zoning)
        }
    }

    fun upgradeAuthority(tier: OperatingAuthorityTier) {
        viewModelScope.launch {
            cityHallRepository.setAuthorityTier(tier)
        }
    }

    fun payTaxes() {
        // Placeholder tax logic
    }

    fun requestComplianceAudit() {
        viewModelScope.launch {
            cityHallRepository.setAuditResult(true, true)
        }
    }

    fun claimTender(tender: DynamicMunicipalTender) {
        viewModelScope.launch {
            cityHallRepository.markTenderClaimed(tender.id)
        }
    }

    fun refreshTenders() {
        localControls.update { it.copy(tenderCycle = it.tenderCycle + 1) }
    }

    fun dismissNotice() {
        localControls.update { it.copy(statusNotice = null) }
    }

    private fun calculateSafetyScore(cityState: PersistedCityHallState, garageState: PersistedGarageState): Int {
        var score = 85
        if (cityState.auditVerified) score += 6
        val oosUnits = countLowConditionUnits(garageState)
        score -= (oosUnits * 4)
        return score.coerceIn(0, 100)
    }

    private fun calculateSafetyStatus(score: Int): SafetyRatingStatus = when {
        score >= 80 -> SafetyRatingStatus.SATISFACTORY
        score >= 60 -> SafetyRatingStatus.CONDITIONAL
        else -> SafetyRatingStatus.UNSATISFACTORY
    }

    private fun countExpiredTrailers(garageState: PersistedGarageState): Int = 0 

    private fun countLowConditionUnits(garageState: PersistedGarageState): Int {
        return garageState.trucks.count { (it.overallCondition / 100f) < 0.35f } +
                garageState.trailers.count { (it.overallCondition / 100f) < 0.35f }
    }

    private fun getTendersForCycle(cycle: Int): List<DynamicMunicipalTender> {
        return listOf(
            DynamicMunicipalTender(
                id = "tnd_${cycle}_1",
                title = "Emergency Road Salt Haul",
                department = "City Public Works",
                cargoSummary = "Bulk rock salt for upcoming winter storm prep.",
                distanceMiles = 140,
                rewardDollars = 2800,
                minSafetyScore = 70,
                requiredPermit = null
            ),
            DynamicMunicipalTender(
                id = "tnd_${cycle}_2",
                title = "Medical Supplies Distribution",
                department = "State Health Dept",
                cargoSummary = "Time-sensitive pharmaceuticals and PPE.",
                distanceMiles = 320,
                rewardDollars = 5400,
                minSafetyScore = 85,
                requiredPermit = CityPermitType.COLD_CHAIN
            )
        )
    }

    companion object {
        fun provideFactory(
            cityHallRepository: CityHallRepository,
            garageRepository: GarageRepository,
            companyRepository: CompanyRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GovernmentViewModel(cityHallRepository, garageRepository, companyRepository) as T
            }
        }
    }
}

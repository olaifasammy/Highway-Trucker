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
import com.example.data.JobEngineRepository
import com.example.data.JobSource
import com.example.data.OperatingAuthorityTier
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.data.PersistedJobEngineState
import com.example.data.QueuedFreightJob
import com.example.data.ZoningPermitType
import com.example.data.calculateCarrierSafetyScore
import com.example.data.mergeFleetDrivers
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.defaultFleetDrivers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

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
    val weightLbs: Int,
    val rewardDollars: Int,
    val minSafetyScore: Int,
    val requiredPermit: CityPermitType?,
    val recommendedTrailerType: TrailerBodyType?,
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
    private val jobEngineRepository: JobEngineRepository,
) : ViewModel() {

    private val localControls = MutableStateFlow(GovernmentLocalControls())

    val uiState: StateFlow<GovernmentUiState> = combine(
        cityHallRepository.cityHallState,
        garageRepository.garageState,
        companyRepository.activeCompany,
        jobEngineRepository.jobEngineState,
        localControls,
    ) { cityState, garageState, profile, engineState, controls ->
        val p = profile ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val safety = calculateCarrierSafetyScore(cityState, garageState)
        val taxBreakdown = computeTaxBreakdown(p, cityState, garageState, engineState)

        GovernmentUiState(
            companyName = p.name,
            companyDay = p.day,
            companyCapitalDollars = p.capitalDollars,
            selectedTab = controls.selectedTab,
            authorityTier = cityState.authorityTier,
            unlockedPermits = cityState.unlockedPermits,
            unlockedZoning = cityState.unlockedZoning,
            claimedTenders = cityState.claimedTenders,
            auditVerified = cityState.auditVerified,
            safetyScore = safety,
            safetyStatus = calculateSafetyStatus(safety),
            expiredDotTrailers = countExpiredTrailers(garageState),
            lowConditionUnits = countLowConditionUnits(garageState),
            taxBreakdown = taxBreakdown,
            truckCount = garageState.trucks.size,
            trailerCount = garageState.trailers.size,
            driverCount = mergeFleetDrivers(engineState.hiredDrivers).size,
            tenderCycle = controls.tenderCycle,
            dynamicTenders = getTendersForCycle(controls.tenderCycle),
            statusNotice = controls.statusNotice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GovernmentUiState(),
    )

    fun selectTab(tab: GovernmentTab) {
        localControls.update { it.copy(selectedTab = tab) }
    }

    fun purchasePermit(permit: CityPermitType) {
        viewModelScope.launch {
            val current = cityHallRepository.cityHallState.first()
            if (permit in current.unlockedPermits) return@launch
            val approved = companyRepository.spendCapital(permit.feeDollars)
            if (!approved) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient funds for ${permit.title} ($${permit.feeDollars}).")
                }
                return@launch
            }
            cityHallRepository.unlockPermit(permit)
            jobEngineRepository.recordExpense(permit.feeDollars)
            localControls.update {
                it.copy(statusNotice = "Approved: ${permit.title} (${permit.code}) issued for -$${permit.feeDollars}.")
            }
        }
    }

    fun purchaseZoning(zoning: ZoningPermitType) {
        viewModelScope.launch {
            val current = cityHallRepository.cityHallState.first()
            if (zoning in current.unlockedZoning) return@launch
            val approved = companyRepository.spendCapital(zoning.feeDollars)
            if (!approved) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient funds for ${zoning.title} ($${zoning.feeDollars}).")
                }
                return@launch
            }
            cityHallRepository.unlockZoning(zoning)
            jobEngineRepository.recordExpense(zoning.feeDollars)
            localControls.update {
                it.copy(statusNotice = "Zoning Variance Granted: ${zoning.effectLabel} (-$${zoning.feeDollars}).")
            }
        }
    }

    fun upgradeAuthority(tier: OperatingAuthorityTier) {
        viewModelScope.launch {
            val current = cityHallRepository.cityHallState.first()
            if (tier.level <= current.authorityTier.level) return@launch
            val approved = companyRepository.spendCapital(tier.unlockCostDollars)
            if (!approved) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient capital to file ${tier.title} ($${tier.unlockCostDollars}).")
                }
                return@launch
            }
            cityHallRepository.setAuthorityTier(tier)
            jobEngineRepository.recordExpense(tier.unlockCostDollars)
            localControls.update {
                it.copy(statusNotice = "MC/DOT Upgraded to ${tier.title} (${tier.code}): ${tier.perkSummary} (-$${tier.unlockCostDollars}).")
            }
        }
    }

    fun payTaxes() {
        viewModelScope.launch {
            val current = uiState.value
            val totalDue = current.taxBreakdown.totalDueDollars
            if (totalDue <= 0) return@launch

            val approved = companyRepository.spendCapital(totalDue)
            if (!approved) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient capital to settle $$totalDue in carrier taxes.")
                }
                return@launch
            }
            cityHallRepository.recordTaxesPaid(current.companyDay)
            jobEngineRepository.recordTaxesSettled()
            localControls.update {
                it.copy(statusNotice = "Settled $$totalDue in IFTA, Highway Mileage & Property Taxes.")
            }
        }
    }

    fun requestComplianceAudit() {
        viewModelScope.launch {
            val current = cityHallRepository.cityHallState.first()
            if (current.auditVerified) return@launch
            val auditCost = 1_200
            val approved = companyRepository.spendCapital(auditCost)
            if (!approved) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient capital for External DOT Audit ($$auditCost).")
                }
                return@launch
            }
            cityHallRepository.setAuditResult(verified = true, penaltyCleared = true)
            jobEngineRepository.recordExpense(auditCost)
            localControls.update {
                it.copy(statusNotice = "FMCSA External Audit Passed! Safety Score boosted by +6% (-$$auditCost).")
            }
        }
    }

    fun claimTender(tender: DynamicMunicipalTender) {
        viewModelScope.launch {
            val state = uiState.value
            if (tender.id in state.claimedTenders) return@launch
            if (state.safetyScore < tender.minSafetyScore) {
                localControls.update {
                    it.copy(statusNotice = "CSA Safety Score (${state.safetyScore}%) must be at least ${tender.minSafetyScore}% for this RFP.")
                }
                return@launch
            }
            val reqPermit = tender.requiredPermit
            if (reqPermit != null && reqPermit !in state.unlockedPermits) {
                localControls.update {
                    it.copy(statusNotice = "Requires ${reqPermit.title} (${reqPermit.code}) before claiming.")
                }
                return@launch
            }

            cityHallRepository.markTenderClaimed(tender.id)
            val queued = QueuedFreightJob(
                id = UUID.randomUUID().toString(),
                source = JobSource.GOV_TENDER,
                externalRefId = "gov_${tender.id}",
                title = tender.title,
                shipperOrDepartment = tender.department,
                cargoSummary = tender.cargoSummary,
                origin = "${tender.department} Depot",
                destination = "Regional Corridor Sector",
                distanceMiles = tender.distanceMiles,
                weightLbs = tender.weightLbs,
                basePayoutDollars = tender.rewardDollars,
                requiredPermit = tender.requiredPermit,
                recommendedTrailerType = tender.recommendedTrailerType,
                minSafetyScore = tender.minSafetyScore,
            )
            jobEngineRepository.enqueueJob(queued)
            localControls.update {
                it.copy(statusNotice = "RFP Claimed: '${tender.title}' sent to Dispatch Queue for tractor assignment.")
            }
        }
    }

    fun refreshTenders() {
        localControls.update { it.copy(tenderCycle = it.tenderCycle + 1) }
    }

    fun dismissNotice() {
        localControls.update { it.copy(statusNotice = null) }
    }

    private fun computeTaxBreakdown(
        profile: CompanyProfile,
        cityState: PersistedCityHallState,
        garageState: PersistedGarageState,
        engineState: PersistedJobEngineState,
    ): GovernmentTaxBreakdown {
        val overdueDays = (profile.day - cityState.lastTaxPaidDay).coerceAtLeast(0)
        val yardTax = if (overdueDays > 0) {
            (garageState.trucks.size * 85 + garageState.trailers.size * 35) * overdueDays
        } else {
            0
        }
        return GovernmentTaxBreakdown(
            iftaFuelTaxDollars = engineState.accruedIftaFuelTaxDollars,
            highwayMileageTaxDollars = engineState.accruedMileageTaxDollars,
            yardPropertyTaxDollars = yardTax,
            overdueDays = overdueDays,
        )
    }

    private fun calculateSafetyStatus(score: Int): SafetyRatingStatus = when {
        score >= 80 -> SafetyRatingStatus.SATISFACTORY
        score >= 60 -> SafetyRatingStatus.CONDITIONAL
        else -> SafetyRatingStatus.UNSATISFACTORY
    }

    private fun countExpiredTrailers(garageState: PersistedGarageState): Int =
        garageState.trailers.count { it.dotDaysRemaining <= 0 }

    private fun countLowConditionUnits(garageState: PersistedGarageState): Int {
        return garageState.trucks.count { it.overallCondition < 35 } +
            garageState.trailers.count { it.overallCondition < 35 }
    }

    private fun getTendersForCycle(cycle: Int): List<DynamicMunicipalTender> {
        val pool = listOf(
            DynamicMunicipalTender(
                id = "tnd_${cycle}_1",
                title = "Emergency Road Salt Haul",
                department = "City Public Works",
                cargoSummary = "Bulk de-icing salt pallets for highway maintenance sheds.",
                distanceMiles = 140,
                weightLbs = 38_000,
                rewardDollars = 2_800,
                minSafetyScore = 70,
                requiredPermit = null,
                recommendedTrailerType = TrailerBodyType.DRY_VAN,
            ),
            DynamicMunicipalTender(
                id = "tnd_${cycle}_2",
                title = "Medical Supplies Distribution",
                department = "State Health Dept",
                cargoSummary = "Temperature-controlled pharmaceuticals and clinic supplies.",
                distanceMiles = 320,
                weightLbs = 29_500,
                rewardDollars = 5_400,
                minSafetyScore = 82,
                requiredPermit = CityPermitType.COLD_CHAIN,
                recommendedTrailerType = TrailerBodyType.REEFER,
            ),
            DynamicMunicipalTender(
                id = "tnd_${cycle}_3",
                title = "Transit Fleet Bulk ULSD Drop",
                department = "Dept. of Public Works",
                cargoSummary = "Hazmat tanker delivery of ultra-low-sulfur diesel to bus depots.",
                distanceMiles = 115,
                weightLbs = 44_000,
                rewardDollars = 4_250,
                minSafetyScore = 78,
                requiredPermit = CityPermitType.HAZMAT,
                recommendedTrailerType = TrailerBodyType.FUEL_TANKER,
            ),
            DynamicMunicipalTender(
                id = "tnd_${cycle}_4",
                title = "Overpass Girder & Machinery Haul",
                department = "City Transportation Authority",
                cargoSummary = "Escort-cleared heavy structural steel delivery to Highway 9.",
                distanceMiles = 195,
                weightLbs = 58_000,
                rewardDollars = 6_200,
                minSafetyScore = 80,
                requiredPermit = CityPermitType.OVERSIZE,
                recommendedTrailerType = TrailerBodyType.LOWBOY,
            ),
        )
        return pool.rotate(cycle).take(3)
    }

    private fun <T> List<T>.rotate(shift: Int): List<T> {
        if (isEmpty()) return this
        val offset = shift % size
        return drop(offset) + take(offset)
    }

    companion object {
        fun provideFactory(
            cityHallRepository: CityHallRepository,
            garageRepository: GarageRepository,
            companyRepository: CompanyRepository,
            jobEngineRepository: JobEngineRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GovernmentViewModel(
                    cityHallRepository,
                    garageRepository,
                    companyRepository,
                    jobEngineRepository,
                ) as T
            }
        }
    }
}

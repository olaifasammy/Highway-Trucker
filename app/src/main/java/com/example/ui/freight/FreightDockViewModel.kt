package com.example.ui.freight

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityPermitType
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.JobSource
import com.example.data.QueuedFreightJob
import com.example.ui.garage.TrailerBodyType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class RegionalFreight(
    val id: String,
    val originCity: String,
    val destCity: String,
    val distanceMiles: Int,
    val weightLbs: Int,
    val pallets: Int,
    val payoutDollars: Int,
    val cargoDesc: String,
    val recommendedTrailer: TrailerBodyType = TrailerBodyType.DRY_VAN,
    val requiredPermit: CityPermitType? = null,
    val hazardClass: String? = null,
    val deadlineMinutes: Int,
)

@Immutable
data class FreightDockUiState(
    val companyCapitalDollars: Int = 0,
    val regionalJobs: List<RegionalFreight> = emptyList(),
    val queuedFreightCount: Int = 0,
    val dockStatus: String = "Operational",
    val statusNotice: String? = null,
)

class FreightDockViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val jobEngineRepository: JobEngineRepository,
) : ViewModel() {

    private var manifestCycle = 0
    private val _jobs = MutableStateFlow(generateRegionalJobs(0))
    private val _statusNotice = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FreightDockUiState> = combine(
        companyRepository.activeCompany,
        jobEngineRepository.jobEngineState,
        _jobs,
        _statusNotice,
    ) { profile, engineState, jobs, notice ->
        val p = profile ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        FreightDockUiState(
            companyCapitalDollars = p.capitalDollars,
            regionalJobs = jobs,
            queuedFreightCount = engineState.queuedJobs.count { it.source == JobSource.FREIGHT_DOCK },
            statusNotice = notice,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FreightDockUiState())

    fun bookJob(job: RegionalFreight) {
        viewModelScope.launch {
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
            val added = jobEngineRepository.enqueueJob(queued)
            if (added) {
                _jobs.update { list -> list.filterNot { it.id == job.id } }
                _statusNotice.value = "Booked ${job.cargoDesc}! Queued in HQ Dispatch Control for tractor assignment."
            } else {
                _statusNotice.value = "This load is already queued in Dispatch Control."
            }
        }
    }

    fun refreshBoard() {
        manifestCycle += 1
        _jobs.value = generateRegionalJobs(manifestCycle)
        _statusNotice.value = "Cross-dock manifest refreshed with new regional LTL runs."
    }

    fun dismissNotice() = _statusNotice.update { null }

    private fun generateRegionalJobs(cycle: Int): List<RegionalFreight> {
        val base = listOf(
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
                requiredPermit = CityPermitType.HAZMAT,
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
                requiredPermit = CityPermitType.COLD_CHAIN,
                deadlineMinutes = 150,
            ),
        )
        return base
    }

    companion object {
        fun provideFactory(
            companyRepo: CompanyRepository,
            garageRepo: GarageRepository,
            jobEngineRepo: JobEngineRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FreightDockViewModel(companyRepo, garageRepo, jobEngineRepo) as T
        }
    }
}

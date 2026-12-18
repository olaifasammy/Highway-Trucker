package com.example.ui.freight

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class RegionalFreight(
    val id: String,
    val originCity: String,
    val destCity: String,
    val weightLbs: Int,
    val pallets: Int,
    val payoutDollars: Int,
    val cargoDesc: String,
    val hazardClass: String? = null,
    val deadlineMinutes: Int,
)

@Immutable
data class FreightDockUiState(
    val companyCapitalDollars: Int = 0,
    val regionalJobs: List<RegionalFreight> = emptyList(),
    val dockStatus: String = "Operational",
    val statusNotice: String? = null,
)

class FreightDockViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
) : ViewModel() {

    private val _jobs = MutableStateFlow(generateRegionalJobs())
    private val _statusNotice = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FreightDockUiState> = combine(
        companyRepository.activeCompany,
        _jobs,
        _statusNotice
    ) { profile, jobs, notice ->
        val p = profile ?: com.example.data.CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        FreightDockUiState(
            companyCapitalDollars = p.capitalDollars,
            regionalJobs = jobs,
            statusNotice = notice
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FreightDockUiState())

    fun bookJob(job: RegionalFreight) {
        _statusNotice.value = "Regional Freight Booked: ${job.cargoDesc}. Move to Dispatch Office for Assignment."
        _jobs.update { it.filter { j -> j.id != job.id } }
    }

    fun dismissNotice() = _statusNotice.update { null }

    private fun generateRegionalJobs(): List<RegionalFreight> {
        return listOf(
            RegionalFreight(UUID.randomUUID().toString(), "South City", "North Civic", 12000, 10, 1850, "General Retail Goods", deadlineMinutes = 120),
            RegionalFreight(UUID.randomUUID().toString(), "Industrial Zone", "Harbor B", 24000, 20, 3200, "Steel Components", hazardClass = "Class 9", deadlineMinutes = 180),
            RegionalFreight(UUID.randomUUID().toString(), "Airport Logistics", "South City", 8000, 6, 1400, "Air Freight (Priority)", deadlineMinutes = 60)
        )
    }

    companion object {
        fun provideFactory(companyRepo: CompanyRepository, garageRepo: GarageRepository): ViewModelProvider.Factory = 
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T = FreightDockViewModel(companyRepo, garageRepo) as T
            }
    }
}

package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BankRepository
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DaySettlementSummary
import com.example.data.DispatchJobStatus
import com.example.data.JobEngineRepository
import com.example.data.JobSimulationController
import com.example.data.PersistedJobEngineState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val companyRepository: CompanyRepository,
    private val jobEngineRepository: JobEngineRepository? = null,
    private val bankRepository: BankRepository? = null,
    private val simulationController: JobSimulationController? = null,
) : ViewModel() {

    private val _localState = MutableStateFlow(
        DashboardLocalState(
            viewMode = DashboardViewMode.CITY_MAP,
            selectedStructure = null,
            lastDaySettlement = null,
        ),
    )

    private val engineFlow = jobEngineRepository?.jobEngineState ?: flowOf(PersistedJobEngineState())

    val uiState: StateFlow<DashboardUiState> = combine(
        companyRepository.activeCompany,
        engineFlow,
        _localState,
    ) { active: CompanyProfile?, engine: PersistedJobEngineState, local: DashboardLocalState ->
        val c = active ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val activeEnRoute = engine.activeDispatches.filter { it.status == DispatchJobStatus.EN_ROUTE }
        DashboardUiState(
            company = c,
            viewMode = local.viewMode,
            selectedStructure = local.selectedStructure,
            cityBuildings = defaultCityBuildings(c.name),
            hqBuildings = defaultHqBuildings(c.name),
            queuedJobsCount = engine.queuedJobs.size,
            activeDispatchCount = activeEnRoute.size,
            activeDispatchTruckNames = activeEnRoute.map { "${it.truckUnit} -> ${it.destination}" },
            lastDaySettlement = local.lastDaySettlement,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(),
    )

    fun onSelectViewMode(mode: DashboardViewMode) {
        _localState.update { it.copy(viewMode = mode, selectedStructure = null) }
    }

    fun onToggleViewMode() {
        _localState.update {
            val next = if (it.viewMode == DashboardViewMode.CITY_MAP) {
                DashboardViewMode.HQ_COMPOUND
            } else {
                DashboardViewMode.CITY_MAP
            }
            it.copy(viewMode = next, selectedStructure = null)
        }
    }

    fun onSelectCityBuilding(building: CityBuilding) {
        _localState.update {
            if (building.type == CityBuildingType.COMPANY_HQ) {
                it.copy(viewMode = DashboardViewMode.HQ_COMPOUND, selectedStructure = null)
            } else {
                it.copy(selectedStructure = SelectedStructure.City(building))
            }
        }
    }

    fun onSelectHqBuilding(building: HqBuilding) {
        _localState.update { it.copy(selectedStructure = SelectedStructure.Hq(building)) }
    }

    fun onDismissSelection() {
        _localState.update { it.copy(selectedStructure = null) }
    }

    fun onAdvanceGameDay() {
        val controller = simulationController
        val bankRepo = bankRepository
        if (controller != null && bankRepo != null) {
            viewModelScope.launch {
                val summary = controller.advanceGameDay(bankRepo)
                _localState.update { it.copy(lastDaySettlement = summary) }
            }
        } else {
            viewModelScope.launch {
                val newDay = companyRepository.advanceDay()
                _localState.update {
                    it.copy(
                        lastDaySettlement = DaySettlementSummary(
                            previousDay = (newDay - 1).coerceAtLeast(1),
                            newDay = newDay,
                            completedShiftRoutes = 0,
                            shiftRevenueDollars = 0,
                            fleetOverheadPaidDollars = 0,
                            loanInstallmentsPaidDollars = 0,
                            loansSettledCount = 0,
                            treasuryInterestDollars = 0,
                            unpaidShortfallDollars = 0,
                            expiredDotTrailerCodes = emptyList(),
                        ),
                    )
                }
            }
        }
    }

    fun onDismissDaySettlement() {
        _localState.update { it.copy(lastDaySettlement = null) }
    }

    private data class DashboardLocalState(
        val viewMode: DashboardViewMode,
        val selectedStructure: SelectedStructure?,
        val lastDaySettlement: DaySettlementSummary?,
    )

    companion object {
        fun provideFactory(
            companyRepository: CompanyRepository,
            jobEngineRepository: JobEngineRepository? = null,
            bankRepository: BankRepository? = null,
            simulationController: JobSimulationController? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(
                        companyRepository = companyRepository,
                        jobEngineRepository = jobEngineRepository,
                        bankRepository = bankRepository,
                        simulationController = simulationController,
                    ) as T
                }
            }
    }
}

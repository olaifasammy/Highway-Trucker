package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModelProvider
import com.example.data.CompanyProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

import com.example.data.CompanyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class DashboardViewModel(
    private val companyRepository: CompanyRepository,
) : ViewModel() {

    private val _localState = MutableStateFlow(
        DashboardLocalState(
            viewMode = DashboardViewMode.CITY_MAP,
            selectedStructure = null
        )
    )

    val uiState: StateFlow<DashboardUiState> = combine(
        companyRepository.activeCompany,
        _localState
    ) { active: CompanyProfile?, local: DashboardLocalState ->
        val c = active ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val l = local
        DashboardUiState(
            company = c,
            viewMode = l.viewMode,
            selectedStructure = l.selectedStructure,
            cityBuildings = defaultCityBuildings(c.name),
            hqBuildings = defaultHqBuildings(c.name)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun onSelectViewMode(mode: DashboardViewMode) {
        _localState.update { it.copy(viewMode = mode, selectedStructure = null) }
    }

    fun onToggleViewMode() {
        _localState.update {
            val next = if (it.viewMode == DashboardViewMode.CITY_MAP) DashboardViewMode.HQ_COMPOUND else DashboardViewMode.CITY_MAP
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

    private data class DashboardLocalState(
        val viewMode: DashboardViewMode,
        val selectedStructure: SelectedStructure?,
    )

    companion object {
        fun provideFactory(companyRepository: CompanyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(companyRepository) as T
                }
            }
    }
}

package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.CompanyProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DashboardViewModel(
    initialCompany: CompanyProfile,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(company = initialCompany))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun syncCompany(company: CompanyProfile) {
        _uiState.update { state ->
            if (state.company == company) return@update state
            state.copy(
                company = company,
                cityBuildings = defaultCityBuildings(company.name),
                hqBuildings = defaultHqBuildings(company.name),
            )
        }
    }

    fun onSelectViewMode(mode: DashboardViewMode) {
        _uiState.update { state ->
            state.copy(
                viewMode = mode,
                selectedStructure = null,
            )
        }
    }

    fun onToggleViewMode() {
        _uiState.update { state ->
            val next = if (state.viewMode == DashboardViewMode.CITY_MAP) {
                DashboardViewMode.HQ_COMPOUND
            } else {
                DashboardViewMode.CITY_MAP
            }
            state.copy(
                viewMode = next,
                selectedStructure = null,
            )
        }
    }

    fun onSelectCityBuilding(building: CityBuilding) {
        _uiState.update { state ->
            if (building.type == CityBuildingType.COMPANY_HQ) {
                state.copy(
                    viewMode = DashboardViewMode.HQ_COMPOUND,
                    selectedStructure = null,
                )
            } else {
                state.copy(selectedStructure = SelectedStructure.City(building))
            }
        }
    }

    fun onSelectHqBuilding(building: HqBuilding) {
        _uiState.update { state ->
            state.copy(selectedStructure = SelectedStructure.Hq(building))
        }
    }

    fun onDismissSelection() {
        _uiState.update { state ->
            state.copy(selectedStructure = null)
        }
    }

    companion object {
        fun provideFactory(company: CompanyProfile): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DashboardViewModel(company) as T
                }
            }
    }
}

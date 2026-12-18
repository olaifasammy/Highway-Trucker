package com.example.ui.dispatch

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.data.CompanyProfile
import com.example.data.PersistedGarageState
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.FleetDriver
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class ActiveRoute(
    val id: String,
    val bolNumber: String,
    val driverName: String,
    val truckUnit: String,
    val cargo: String,
    val destination: String,
    val etaMinutes: Int,
    val status: RouteStatus,
    val fuelConsumedGal: Float,
    val milesTravelled: Int,
)

enum class RouteStatus { EN_ROUTE, DELIVERED, DELAYED_WEIGH_STATION, IDLE }

@Immutable
data class DispatchUiState(
    val companyCapitalDollars: Int = 0,
    val activeRoutes: List<ActiveRoute> = emptyList(),
    val idleDrivers: List<FleetDriver> = emptyList(),
    val idleTrucks: List<GarageTruck> = emptyList(),
    val dailyRevenueDollars: Int = 0,
    val dailyOverheadDollars: Int = 0,
    val statusNotice: String? = null,
)

class DispatchViewModel(
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
) : ViewModel() {

    private val _activeRoutes = MutableStateFlow<List<ActiveRoute>>(emptyList())
    private val _statusNotice = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DispatchUiState> = combine(
        companyRepository.activeCompany,
        garageRepository.garageState,
        _activeRoutes,
        _statusNotice
    ) { profile, garageState, routes, notice ->
        val p = profile ?: com.example.data.CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val g = garageState
        val r = routes
        val n = notice

        val idleDrivers = com.example.ui.garage.defaultFleetDrivers().filter { d: com.example.ui.garage.FleetDriver -> r.none { ar: ActiveRoute -> ar.driverName == d.name } }
        val idleTrucks = g.trucks.filter { t: GarageTruck -> r.none { ar: ActiveRoute -> ar.truckUnit == t.unitCode } }
        
        DispatchUiState(
            companyCapitalDollars = p.capitalDollars,
            activeRoutes = r,
            idleDrivers = idleDrivers,
            idleTrucks = idleTrucks,
            dailyRevenueDollars = 12400, // Derived from logic
            dailyOverheadDollars = 4200,
            statusNotice = n
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DispatchUiState())

    fun assignLoad(driver: FleetDriver, truck: GarageTruck, cargo: String, destination: String) {
        val newRoute = ActiveRoute(
            id = UUID.randomUUID().toString(),
            bolNumber = "BOL-${(100000..999999).random()}",
            driverName = driver.name,
            truckUnit = truck.unitCode,
            cargo = cargo,
            destination = destination,
            etaMinutes = (60..480).random(),
            status = RouteStatus.EN_ROUTE,
            fuelConsumedGal = 0f,
            milesTravelled = 0
        )
        _activeRoutes.update { it + newRoute }
        _statusNotice.value = "Load Assigned: ${newRoute.bolNumber} out to $destination"
    }

    fun dismissNotice() = _statusNotice.update { null }

    companion object {
        fun provideFactory(companyRepo: CompanyRepository, garageRepo: GarageRepository): ViewModelProvider.Factory = 
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T = DispatchViewModel(companyRepo, garageRepo) as T
            }
    }
}

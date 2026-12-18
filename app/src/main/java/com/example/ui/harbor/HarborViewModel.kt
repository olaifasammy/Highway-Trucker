package com.example.ui.harbor

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityHallRepository
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class HarborTab(val title: String) {
    INTERMODAL("Intermodal Quays"),
    STAGING("Staging Yard"),
    CUSTOMS("Customs & Bonded"),
}

enum class CargoType {
    DRY_CONTAINER,
    REEFER_CONTAINER,
    BONDED_VALUABLES,
    HEAVY_MACHINERY,
}

@Immutable
data class PortContract(
    val id: String,
    val vesselName: String,
    val cargoType: CargoType,
    val containerId: String,
    val weightLbs: Int,
    val destination: String,
    val distanceMiles: Int,
    val payoutDollars: Int,
    val requiredTwic: Boolean = true,
    val isBonded: Boolean = false,
    val timeLeftMinutes: Int,
)

@Immutable
data class HarborUiState(
    val companyCapitalDollars: Int = 0,
    val selectedTab: HarborTab = HarborTab.INTERMODAL,
    val activeVessels: List<String> = listOf("Maersk Line", "MSC Orion", "Ever Given II"),
    val contracts: List<PortContract> = emptyList(),
    val hasTwic: Boolean = false,
    val statusNotice: String? = null,
)

class HarborViewModel(
    private val cityHallRepository: CityHallRepository,
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(HarborTab.INTERMODAL)
    private val _statusNotice = MutableStateFlow<String?>(null)
    private val _contracts = MutableStateFlow(generateContracts())

    val uiState: StateFlow<HarborUiState> = combine(
        cityHallRepository.cityHallState,
        companyRepository.activeCompany,
        _selectedTab,
        _contracts,
        _statusNotice
    ) { cityState, profile, tab, contracts, notice ->
        val cs = cityState
        val p = profile ?: com.example.data.CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val hTab = tab
        val hContracts = contracts
        val n = notice

        HarborUiState(
            companyCapitalDollars = p.capitalDollars,
            selectedTab = hTab,
            contracts = hContracts,
            hasTwic = cs.unlockedPermits.any { it.id == "port_twic" },
            statusNotice = n
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HarborUiState()
    )

    fun selectTab(tab: HarborTab) {
        _selectedTab.value = tab
    }

    fun claimContract(contract: PortContract) {
        if (!uiState.value.hasTwic) {
            _statusNotice.value = "PORT ACCESS DENIED: Valid TWIC Credentials Required for Quay Entry."
            return
        }
        // Simulation logic
        _statusNotice.value = "Contract ${contract.containerId} dispatched to Staging Area."
        _contracts.update { it.filter { c -> c.id != contract.id } }
    }

    fun dismissNotice() {
        _statusNotice.value = null
    }

    private fun generateContracts(): List<PortContract> {
        return listOf(
            PortContract(
                id = UUID.randomUUID().toString(),
                vesselName = "MSC Orion",
                cargoType = CargoType.DRY_CONTAINER,
                containerId = "MSCU 882910-4",
                weightLbs = 42000,
                destination = "Inland Rail Ramp B",
                distanceMiles = 180,
                payoutDollars = 3400,
                timeLeftMinutes = 45
            ),
            PortContract(
                id = UUID.randomUUID().toString(),
                vesselName = "Ever Given II",
                cargoType = CargoType.REEFER_CONTAINER,
                containerId = "EMCU 102934-8",
                weightLbs = 38500,
                destination = "Cold Storage Hub",
                distanceMiles = 240,
                payoutDollars = 5200,
                timeLeftMinutes = 120
            ),
            PortContract(
                id = UUID.randomUUID().toString(),
                vesselName = "Maersk Line",
                cargoType = CargoType.BONDED_VALUABLES,
                containerId = "MAEU 550211-1",
                weightLbs = 12000,
                destination = "Federal Bonded Warehouse",
                distanceMiles = 65,
                payoutDollars = 7800,
                isBonded = true,
                timeLeftMinutes = 30
            )
        )
    }

    companion object {
        fun provideFactory(
            cityHallRepository: CityHallRepository,
            companyRepository: CompanyRepository,
            garageRepository: GarageRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HarborViewModel(cityHallRepository, companyRepository, garageRepository) as T
            }
        }
    }
}

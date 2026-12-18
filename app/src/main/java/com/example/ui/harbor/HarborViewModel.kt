package com.example.ui.harbor

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityHallRepository
import com.example.data.CityPermitType
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DispatchedJob
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.JobSource
import com.example.data.OperatingAuthorityTier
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

enum class HarborTab(val title: String) {
    INTERMODAL("Intermodal Quays"),
    STAGING("Staging Yard"),
    CUSTOMS("Customs & Bonded"),
}

enum class CargoType(
    val label: String,
    val recommendedTrailer: TrailerBodyType,
    val requiredPermit: CityPermitType?,
) {
    DRY_CONTAINER("40' Dry Container", TrailerBodyType.CONTAINER_CHASSIS, CityPermitType.PORT_TWIC),
    REEFER_CONTAINER("40' Reefer Container", TrailerBodyType.REEFER, CityPermitType.COLD_CHAIN),
    BONDED_VALUABLES("Bonded Electronics", TrailerBodyType.DRY_VAN, CityPermitType.PORT_TWIC),
    HEAVY_MACHINERY("Port Crane / Machinery", TrailerBodyType.LOWBOY, CityPermitType.OVERSIZE),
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
    val stagingQueuedJobs: List<QueuedFreightJob> = emptyList(),
    val activeHarborDispatches: List<DispatchedJob> = emptyList(),
    val authorityTier: OperatingAuthorityTier = OperatingAuthorityTier.LOCAL,
    val hasTwic: Boolean = false,
    val hasColdChain: Boolean = false,
    val hasOversize: Boolean = false,
    val statusNotice: String? = null,
)

class HarborViewModel(
    private val cityHallRepository: CityHallRepository,
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val jobEngineRepository: JobEngineRepository,
) : ViewModel() {

    private var manifestCycle = 0
    private val _selectedTab = MutableStateFlow(HarborTab.INTERMODAL)
    private val _statusNotice = MutableStateFlow<String?>(null)
    private val _contracts = MutableStateFlow(generateContracts(0))

    val uiState: StateFlow<HarborUiState> = combine(
        cityHallRepository.cityHallState,
        companyRepository.activeCompany,
        jobEngineRepository.jobEngineState,
        _selectedTab,
        _contracts,
        _statusNotice,
    ) { args: Array<Any?> ->
        val cs = args[0] as com.example.data.PersistedCityHallState
        val p = (args[1] as? CompanyProfile) ?: CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2)
        val engine = args[2] as com.example.data.PersistedJobEngineState
        val hTab = args[3] as HarborTab
        @Suppress("UNCHECKED_CAST")
        val hContracts = args[4] as List<PortContract>
        val n = args[5] as String?

        HarborUiState(
            companyCapitalDollars = p.capitalDollars,
            selectedTab = hTab,
            contracts = hContracts,
            stagingQueuedJobs = engine.queuedJobs.filter { it.source == JobSource.HARBOR_PORT },
            activeHarborDispatches = engine.activeDispatches.filter { it.source == JobSource.HARBOR_PORT },
            authorityTier = cs.authorityTier,
            hasTwic = CityPermitType.PORT_TWIC in cs.unlockedPermits,
            hasColdChain = CityPermitType.COLD_CHAIN in cs.unlockedPermits,
            hasOversize = CityPermitType.OVERSIZE in cs.unlockedPermits,
            statusNotice = n,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HarborUiState(),
    )

    fun selectTab(tab: HarborTab) {
        _selectedTab.value = tab
    }

    fun claimContract(contract: PortContract) {
        val state = uiState.value
        if (!state.hasTwic) {
            _statusNotice.value = "PORT ACCESS DENIED: File for Port & Intermodal Clearance (TWIC) at Transport Dept."
            return
        }
        val extraPermit = contract.cargoType.requiredPermit
        if (extraPermit == CityPermitType.COLD_CHAIN && !state.hasColdChain) {
            _statusNotice.value = "REEFER GATE LOCKED: ${contract.containerId} requires Cold-Chain Sanitary Permit (CC-305)."
            return
        }
        if (extraPermit == CityPermitType.OVERSIZE && !state.hasOversize) {
            _statusNotice.value = "HEAVY QUAY LOCKED: ${contract.containerId} requires Oversize / Overweight Permit (OS-208)."
            return
        }

        viewModelScope.launch {
            val queued = QueuedFreightJob(
                id = UUID.randomUUID().toString(),
                source = JobSource.HARBOR_PORT,
                externalRefId = "port_${contract.containerId}",
                title = "Quay Drayage · ${contract.containerId}",
                shipperOrDepartment = contract.vesselName,
                cargoSummary = "${contract.cargoType.label} · ${contract.weightLbs} lbs off ${contract.vesselName}",
                origin = "Deep-Water Quay 4",
                destination = contract.destination,
                distanceMiles = contract.distanceMiles,
                weightLbs = contract.weightLbs,
                basePayoutDollars = contract.payoutDollars,
                requiredPermit = extraPermit,
                recommendedTrailerType = contract.cargoType.recommendedTrailer,
                isBonded = contract.isBonded,
                minSafetyScore = if (contract.isBonded) 80 else 65,
            )
            val added = jobEngineRepository.enqueueJob(queued)
            if (added) {
                _contracts.update { list -> list.filterNot { it.id == contract.id } }
                _statusNotice.value = "Container ${contract.containerId} cleared into Dispatch Queue! Open HQ Dispatch Control to assign a tractor & driver."
            } else {
                _statusNotice.value = "Container ${contract.containerId} is already staged in Dispatch Queue."
            }
        }
    }

    fun refreshArrivals() {
        manifestCycle += 1
        _contracts.value = generateContracts(manifestCycle)
        _statusNotice.value = "Harbor master updated Quay 4 container manifest."
    }

    fun dismissNotice() {
        _statusNotice.value = null
    }

    private fun generateContracts(cycle: Int): List<PortContract> {
        val ships = listOf("MSC Orion", "Ever Given II", "Maersk Line", "CMA CGM Titan", "ONE Apus")
        val suffix = 100 + cycle * 13
        return listOf(
            PortContract(
                id = "quay_${cycle}_1",
                vesselName = ships[cycle % ships.size],
                cargoType = CargoType.DRY_CONTAINER,
                containerId = "MSCU 882${suffix}-4",
                weightLbs = 41_500,
                destination = "Inland Rail Ramp B",
                distanceMiles = 180,
                payoutDollars = 3_400 + (cycle % 3) * 250,
                timeLeftMinutes = 45,
            ),
            PortContract(
                id = "quay_${cycle}_2",
                vesselName = ships[(cycle + 1) % ships.size],
                cargoType = CargoType.REEFER_CONTAINER,
                containerId = "EMCU 102${suffix}-8",
                weightLbs = 38_500,
                destination = "Cold Storage Hub",
                distanceMiles = 240,
                payoutDollars = 5_200 + (cycle % 2) * 400,
                timeLeftMinutes = 120,
            ),
            PortContract(
                id = "quay_${cycle}_3",
                vesselName = ships[(cycle + 2) % ships.size],
                cargoType = CargoType.BONDED_VALUABLES,
                containerId = "MAEU 550${suffix}-1",
                weightLbs = 14_000,
                destination = "Federal Bonded Warehouse",
                distanceMiles = 85,
                payoutDollars = 7_800,
                isBonded = true,
                timeLeftMinutes = 30,
            ),
            PortContract(
                id = "quay_${cycle}_4",
                vesselName = ships[(cycle + 3) % ships.size],
                cargoType = CargoType.HEAVY_MACHINERY,
                containerId = "CMAU 409${suffix}-7",
                weightLbs = 56_000,
                destination = "Intermodal Power Plant",
                distanceMiles = 155,
                payoutDollars = 6_450,
                timeLeftMinutes = 90,
            ),
        )
    }

    companion object {
        fun provideFactory(
            cityHallRepository: CityHallRepository,
            companyRepository: CompanyRepository,
            garageRepository: GarageRepository,
            jobEngineRepository: JobEngineRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HarborViewModel(
                    cityHallRepository,
                    companyRepository,
                    garageRepository,
                    jobEngineRepository,
                ) as T
            }
        }
    }
}

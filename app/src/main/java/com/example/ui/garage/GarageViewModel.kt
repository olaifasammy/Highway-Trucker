package com.example.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GarageViewModel(
    private val garageRepository: GarageRepository,
    private val companyRepository: CompanyRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GarageUiState())
    val uiState: StateFlow<GarageUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            garageRepository.garageState.collect { persisted ->
                _uiState.update { current ->
                    current.copy(
                        trucks = persisted.trucks,
                        trailers = persisted.trailers,
                    )
                }
            }
        }
        viewModelScope.launch {
            companyRepository.activeCompany.collect { profile ->
                if (profile != null) {
                    _uiState.update { it.copy(companyCapitalDollars = profile.capitalDollars) }
                }
            }
        }
    }

    // --- Garage (Trucks Only) Navigation & Filters ---

    fun onSelectGarageFilter(filter: GarageTruckFilter) {
        _uiState.update { it.copy(garageFilter = filter) }
    }

    fun onOpenTruck(truckId: String) {
        _uiState.update {
            it.copy(
                selectedTruckId = truckId,
                statusNotice = null,
            )
        }
    }

    fun onCloseTruckDetail() {
        _uiState.update {
            it.copy(
                selectedTruckId = null,
                statusNotice = null,
            )
        }
    }

    fun onSelectTruckTab(tab: TruckDetailTab) {
        _uiState.update { it.copy(selectedTruckTab = tab, statusNotice = null) }
    }

    // --- Company Storage (Trailers Only) Navigation & Filters ---

    fun onSelectStorageFilter(filter: StorageTrailerFilter) {
        _uiState.update { it.copy(storageFilter = filter) }
    }

    fun onOpenTrailer(trailerId: String) {
        _uiState.update {
            it.copy(
                selectedTrailerId = trailerId,
                statusNotice = null,
            )
        }
    }

    fun onCloseTrailerDetail() {
        _uiState.update {
            it.copy(
                selectedTrailerId = null,
                statusNotice = null,
            )
        }
    }

    fun onSelectTrailerTab(tab: TrailerDetailTab) {
        _uiState.update { it.copy(selectedTrailerTab = tab, statusNotice = null) }
    }

    fun onDismissNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    // --- Coupling Actions (Pulling Trailers from / Returning to Company Storage) ---

    fun onSetTruckTrailer(truckId: String, trailerId: String?) {
        val trailerUnit = trailerId?.let { id ->
            _uiState.value.trailers.firstOrNull { it.id == id }
        }
        val truckUnit = _uiState.value.trucks.firstOrNull { it.id == truckId }
        updateTrucksAndPersist(
            notice = when {
                trailerUnit != null && truckUnit != null ->
                    "Pulled ${trailerUnit.unitCode} from Company Storage to ${truckUnit.unitCode}."
                truckUnit != null ->
                    "Returned trailer to Company Storage."
                else -> null
            },
        ) { trucks ->
            trucks.map { truck ->
                when {
                    truck.id == truckId -> truck.copy(attachedTrailerId = trailerId)
                    trailerId != null && truck.attachedTrailerId == trailerId ->
                        truck.copy(attachedTrailerId = null)
                    else -> truck
                }
            }
        }
    }

    fun onSetTrailerTruck(trailerId: String, truckId: String?) {
        val trailerUnit = _uiState.value.trailers.firstOrNull { it.id == trailerId }
        val truckUnit = truckId?.let { id -> _uiState.value.trucks.firstOrNull { it.id == id } }
        updateTrucksAndPersist(
            notice = when {
                truckUnit != null && trailerUnit != null ->
                    "Dispatched ${trailerUnit.unitCode} to ${truckUnit.unitCode}."
                trailerUnit != null ->
                    "${trailerUnit.unitCode} staged in Company Storage."
                else -> null
            },
        ) { trucks ->
            trucks.map { truck ->
                when {
                    truckId != null && truck.id == truckId -> truck.copy(attachedTrailerId = trailerId)
                    truck.attachedTrailerId == trailerId -> truck.copy(attachedTrailerId = null)
                    else -> truck
                }
            }
        }
    }

    // --- Service Workshop Navigation & Full-Part Repairs / Retrofits ---

    fun onSelectWorkshopFilter(filter: WorkshopVehicleFilter) {
        _uiState.update { it.copy(workshopFilter = filter) }
    }

    fun onOpenWorkshopAsset(assetKey: String) {
        _uiState.update {
            it.copy(
                workshopSelectedAssetKey = assetKey,
                workshopBayTab = WorkshopBayTab.REPAIR_PARTS,
                statusNotice = null,
            )
        }
    }

    fun onCloseWorkshopAsset() {
        _uiState.update {
            it.copy(
                workshopSelectedAssetKey = null,
                statusNotice = null,
            )
        }
    }

    fun onSelectWorkshopTab(tab: WorkshopBayTab) {
        _uiState.update { it.copy(workshopBayTab = tab, statusNotice = null) }
    }

    fun onRepairTruckPart(truckId: String, part: TruckPartType) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val cost = truck.partRepairCost(part)
        if (cost <= 0) return

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to repair ${part.label} on ${truck.unitCode}.")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.withUpdatedPart(part, 100) else item
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${part.label} on ${truck.unitCode} restored to 100% (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onRepairTruckZone(truckId: String, zone: TruckPartZone) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val zoneParts = TruckPartType.entries.filter { it.zone == zone && truck.partHealth(it) < 100 }
        val cost = zoneParts.sumOf { truck.partRepairCost(it) }
        if (cost <= 0) return

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to service ${zone.label} on ${truck.unitCode}.")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) {
                    var current = item
                    zoneParts.forEach { part -> current = current.withUpdatedPart(part, 100) }
                    current
                } else {
                    item
                }
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${zone.label} on ${truck.unitCode} restored to 100% (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onRepairTrailerPart(trailerId: String, part: TrailerPartType) {
        val trailer = _uiState.value.trailers.firstOrNull { it.id == trailerId } ?: return
        val cost = trailer.partRepairCost(part)
        if (cost <= 0) return

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to repair ${part.label} on ${trailer.unitCode}.")
                }
                return@launch
            }
            val updated = _uiState.value.trailers.map { item ->
                if (item.id == trailerId) item.withUpdatedPart(part, 100) else item
            }
            _uiState.update {
                it.copy(
                    trailers = updated,
                    statusNotice = "${part.label} on ${trailer.unitCode} restored to 100% (-$$cost).",
                )
            }
            garageRepository.saveTrailers(updated)
        }
    }

    fun onRepaintTruck(truckId: String, livery: VehicleLivery) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        if (truck.livery == livery) return
        val boothCost = 650

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(boothCost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds for ${livery.label} paint booth (-$$boothCost).")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.copy(livery = livery) else item
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} repainted ${livery.label} (-$$boothCost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onRepaintTrailer(trailerId: String, livery: VehicleLivery) {
        val trailer = _uiState.value.trailers.firstOrNull { it.id == trailerId } ?: return
        if (trailer.livery == livery) return
        val boothCost = 450

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(boothCost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to repaint ${trailer.unitCode} (-$$boothCost).")
                }
                return@launch
            }
            val updated = _uiState.value.trailers.map { item ->
                if (item.id == trailerId) item.copy(livery = livery) else item
            }
            _uiState.update {
                it.copy(
                    trailers = updated,
                    statusNotice = "${trailer.unitCode} refinished in ${livery.label} (-$$boothCost).",
                )
            }
            garageRepository.saveTrailers(updated)
        }
    }

    fun onRetrofitCabling(truckId: String, cabling: CablingPackage) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        if (truck.cablingPackage == cabling) return
        if (cabling.coilCount > truck.maxCablingTier.coilCount) {
            _uiState.update {
                it.copy(statusNotice = "${truck.name} electrical bus is capped at ${truck.maxCablingTier.shortLabel}.")
            }
            return
        }
        val cost = (cabling.priceDeltaDollars - truck.cablingPackage.priceDeltaDollars).coerceAtLeast(450)
        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds for ${cabling.label} (-$$cost).")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.copy(cablingPackage = cabling) else item
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} fitted with ${cabling.label} (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onSwapTruckAxle(truckId: String, axle: AxleConfiguration) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        if (truck.axleConfig == axle) return
        if (axle !in truck.allowedAxles) {
            _uiState.update {
                it.copy(statusNotice = "${truck.name} chassis cannot mount ${axle.label}.")
            }
            return
        }
        val cost = (axle.priceDeltaDollars - truck.axleConfig.priceDeltaDollars).coerceAtLeast(850)
        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds for ${axle.label} conversion (-$$cost).")
                }
                return@launch
            }
            val tareDelta = axle.tareDeltaLbs - truck.axleConfig.tareDeltaLbs
            val gcwrDelta = axle.gcwrDeltaLbs - truck.axleConfig.gcwrDeltaLbs
            val turnDelta = axle.turnDeltaFt - truck.axleConfig.turnDeltaFt
            val mpgDelta = axle.mpgDelta - truck.axleConfig.mpgDelta
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) {
                    item.copy(
                        axleConfig = axle,
                        tareWeightLbs = (item.tareWeightLbs + tareDelta).coerceAtLeast(13_500),
                        baseGcwrLbs = (item.baseGcwrLbs + gcwrDelta).coerceAtLeast(64_000),
                        turningRadiusFt = (item.turningRadiusFt + turnDelta).coerceIn(19.5f, 36.0f),
                        baseMpg = (item.baseMpg + mpgDelta).coerceIn(4.2f, 10.5f),
                        chassisClass = "${axle.storageKey} ${item.sleeperPackage.label}",
                    )
                } else {
                    item
                }
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} converted to ${axle.label} (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onSwapRearRatio(truckId: String, ratio: RearAxleRatio) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        if (truck.rearAxleRatio == ratio) return
        val cost = (ratio.priceDeltaDollars - truck.rearAxleRatio.priceDeltaDollars).coerceAtLeast(650)
        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds for ${ratio.label} gear swap (-$$cost).")
                }
                return@launch
            }
            val mpgDelta = ratio.mpgDelta - truck.rearAxleRatio.mpgDelta
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) {
                    item.copy(
                        rearAxleRatio = ratio,
                        baseMpg = (item.baseMpg + mpgDelta).coerceIn(4.2f, 10.5f),
                    )
                } else {
                    item
                }
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} re-geared to ${ratio.label} (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onUpgradeFuelTanks(truckId: String, tankGal: Int) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        if (truck.baseFuelCapacityGal == tankGal) return
        if (tankGal !in truck.allowedTankCapacitiesGal) {
            _uiState.update {
                it.copy(statusNotice = "${truck.name} frame rail cannot clear ${tankGal}-gal saddle tanks.")
            }
            return
        }
        val cost = ((tankGal - truck.baseFuelCapacityGal).coerceAtLeast(20) * 24).coerceAtLeast(750)
        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds for ${tankGal}-gal saddle tank swap (-$$cost).")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.copy(baseFuelCapacityGal = tankGal) else item
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} saddle tanks swapped to $tankGal gal (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    // --- Truck Settings & Maintenance ---

    fun onSetDispatchPolicy(truckId: String, policy: DispatchPolicy) {
        updateTrucksAndPersist { trucks ->
            trucks.map { if (it.id == truckId) it.copy(dispatchPolicy = policy) else it }
        }
    }

    fun onAdjustGovernor(truckId: String, deltaMph: Int) {
        updateTrucksAndPersist { trucks ->
            trucks.map { truck ->
                if (truck.id == truckId) {
                    val clamped = (truck.governorMph + deltaMph).coerceIn(58, truck.maxGovernorMph)
                    truck.copy(governorMph = clamped)
                } else {
                    truck
                }
            }
        }
    }

    fun onSetFuelReserve(truckId: String, percent: Int) {
        updateTrucksAndPersist { trucks ->
            trucks.map { if (it.id == truckId) it.copy(fuelReservePercent = percent) else it }
        }
    }

    fun onSetServiceThreshold(truckId: String, percent: Int) {
        updateTrucksAndPersist { trucks ->
            trucks.map { if (it.id == truckId) it.copy(serviceThresholdPercent = percent) else it }
        }
    }

    fun onSetNightWeatherPolicy(truckId: String, policy: NightWeatherPolicy) {
        updateTrucksAndPersist { trucks ->
            trucks.map { if (it.id == truckId) it.copy(nightWeatherPolicy = policy) else it }
        }
    }

    fun onToggleAutoDispatch(truckId: String) {
        updateTrucksAndPersist { trucks ->
            trucks.map {
                if (it.id == truckId) it.copy(autoDispatchEnabled = !it.autoDispatchEnabled) else it
            }
        }
    }

    fun onAssignDriver(truckId: String, driverId: String?) {
        updateTrucksAndPersist { trucks ->
            trucks.map { truck ->
                when {
                    truck.id == truckId -> truck.copy(assignedDriverId = driverId)
                    driverId != null && truck.assignedDriverId == driverId ->
                        truck.copy(assignedDriverId = null)
                    else -> truck
                }
            }
        }
    }

    fun onInstallUpgrade(truckId: String, upgradeId: TruckUpgradeId) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        if (upgradeId in truck.installedUpgrades) return
        val blocked = truck.upgradeBlockedReason(upgradeId)
        if (blocked != null) {
            _uiState.update { it.copy(statusNotice = blocked) }
            return
        }

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(upgradeId.costDollars)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient working capital for ${upgradeId.title}.")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) {
                    item.copy(installedUpgrades = item.installedUpgrades + upgradeId)
                } else {
                    item
                }
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${upgradeId.title} installed on ${truck.unitCode}.",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onRefuelTruck(truckId: String) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val cost = truck.refuelCostDollars
        if (cost <= 0 || truck.fuelPercent >= 100) return

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to refuel ${truck.unitCode}.")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.copy(fuelPercent = 100) else item
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} fueled to 100% (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    fun onServiceTruck(truckId: String) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val cost = truck.serviceCostDollars
        if (cost <= 0) return

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to service ${truck.unitCode}.")
                }
                return@launch
            }
            val updated = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.withAllPartsRepaired() else item
            }
            _uiState.update {
                it.copy(
                    trucks = updated,
                    statusNotice = "${truck.unitCode} all 10 systems overhauled to 100% (-$$cost).",
                )
            }
            garageRepository.saveTrucks(updated)
        }
    }

    // --- Trailer Settings & Maintenance (Managed in Company Storage) ---

    fun onSetTrailerCargoMode(trailerId: String, mode: TrailerCargoMode) {
        updateTrailersAndPersist { trailers ->
            trailers.map { if (it.id == trailerId) it.copy(cargoMode = mode) else it }
        }
    }

    fun onSetTrailerTireRule(trailerId: String, rule: TrailerTireRule) {
        updateTrailersAndPersist { trailers ->
            trailers.map { if (it.id == trailerId) it.copy(tireRule = rule) else it }
        }
    }

    fun onToggleTrailerAutoPool(trailerId: String) {
        updateTrailersAndPersist { trailers ->
            trailers.map {
                if (it.id == trailerId) it.copy(yardAutoPool = !it.yardAutoPool) else it
            }
        }
    }

    fun onServiceAndInspectTrailer(trailerId: String) {
        val trailer = _uiState.value.trailers.firstOrNull { it.id == trailerId } ?: return
        val cost = trailer.serviceCostDollars
        if (cost <= 0) return

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to service ${trailer.unitCode}.")
                }
                return@launch
            }
            val updated = _uiState.value.trailers.map { item ->
                if (item.id == trailerId) item.withAllPartsRepaired() else item
            }
            _uiState.update {
                it.copy(
                    trailers = updated,
                    statusNotice = "${trailer.unitCode} all 6 systems & 90d DOT restored (-$$cost).",
                )
            }
            garageRepository.saveTrailers(updated)
        }
    }

    private fun updateTrucksAndPersist(
        notice: String? = null,
        transform: (List<GarageTruck>) -> List<GarageTruck>,
    ) {
        val updated = transform(_uiState.value.trucks)
        _uiState.update { it.copy(trucks = updated, statusNotice = notice) }
        viewModelScope.launch {
            garageRepository.saveTrucks(updated)
        }
    }

    private fun updateTrailersAndPersist(
        notice: String? = null,
        transform: (List<GarageTrailer>) -> List<GarageTrailer>,
    ) {
        val updated = transform(_uiState.value.trailers)
        _uiState.update { it.copy(trailers = updated, statusNotice = notice) }
        viewModelScope.launch {
            garageRepository.saveTrailers(updated)
        }
    }

    companion object {
        fun provideFactory(
            garageRepository: GarageRepository,
            companyRepository: CompanyRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GarageViewModel(garageRepository, companyRepository) as T
                }
            }
    }
}

package com.example.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CentralLogEntry
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.data.JobEngineRepository
import com.example.data.mergeFleetDrivers
import com.example.ui.fuel.FuelOrderDeliveryRecord
import com.example.ui.fuel.FuelStorageState
import com.example.ui.fuel.FuelStorageTab
import com.example.ui.fuel.FuelTankTier
import com.example.ui.fuel.OilDrumTier
import com.example.ui.fuel.calculateFuelTerminalOrderQuote
import com.example.ui.fuel.previewDynamicTripSimulation
import com.example.ui.parts.SparePartKit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class GarageViewModel(
    private val garageRepository: GarageRepository,
    private val companyRepository: CompanyRepository,
    private val jobEngineRepository: JobEngineRepository? = null,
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
                        fuelStorage = persisted.fuelStorage,
                        sparePartsInventory = persisted.sparePartsInventory,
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
        if (jobEngineRepository != null) {
            viewModelScope.launch {
                jobEngineRepository.jobEngineState.collect { engineState ->
                    _uiState.update { current ->
                        current.copy(drivers = mergeFleetDrivers(engineState.hiredDrivers))
                    }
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

    fun onScanWorkshopFleet() {
        _uiState.update {
            it.copy(
                workshopHasScanned = true,
                workshopFilter = WorkshopVehicleFilter.ALL,
                statusNotice = null,
            )
        }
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

    fun onExitWorkshop() {
        _uiState.update {
            it.copy(
                workshopSelectedAssetKey = null,
                workshopHasScanned = false,
                workshopFilter = WorkshopVehicleFilter.ALL,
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
                if (item.id == truckId) {
                    val newCap = tankGal + item.installedUpgrades.sumOf { it.fuelCapBonusGal }
                    item.copy(
                        baseFuelCapacityGal = tankGal,
                        fuelGallons = item.fuelGallons.coerceAtMost(newCap.toFloat()),
                    )
                } else {
                    item
                }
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

    fun onSelectFuelStorageTab(tab: FuelStorageTab) {
        _uiState.update { it.copy(fuelStorageTab = tab, statusNotice = null) }
    }

    fun onRefuelTruck(truckId: String) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val neededGal = truck.missingFuelGallons
        if (neededGal <= 0.1f || truck.fuelPercent >= 100) return

        val storage = _uiState.value.fuelStorage
        if (storage.dieselGallons >= 0.5f) {
            // Pump directly from HQ Storage Tank first!
            val pumped = minOf(neededGal, storage.dieselGallons)
            val newTruckGal = (truck.fuelGallons + pumped).coerceAtMost(truck.effectiveFuelCapacityGal.toFloat())
            val updatedTrucks = _uiState.value.trucks.map { item ->
                if (item.id == truckId) item.copy(fuelGallons = newTruckGal) else item
            }
            val updatedStorage = storage.copy(
                dieselGallons = (storage.dieselGallons - pumped).coerceAtLeast(0f),
            )
            val pumpedStr = String.format(Locale.US, "%.1f", pumped)
            val notice = if (pumped + 0.25f >= neededGal) {
                "${truck.unitCode} fueled +$pumpedStr gal from HQ Tank (${updatedStorage.dieselGallons.roundToInt()} gal left)."
            } else {
                "${truck.unitCode} took last $pumpedStr gal from HQ Tank — visit City Fuel Terminal to refill tank!"
            }
            _uiState.update {
                it.copy(
                    trucks = updatedTrucks,
                    fuelStorage = updatedStorage,
                    statusNotice = notice,
                )
            }
            viewModelScope.launch {
                garageRepository.saveFleetAndFuel(updatedTrucks, updatedStorage)
                jobEngineRepository?.appendLog(
                    CentralLogEntry(
                        id = "log_fuel_${System.currentTimeMillis()}",
                        day = 1,
                        timestampMillis = System.currentTimeMillis(),
                        category = "FUEL",
                        title = "Refueled ${truck.unitCode} (+$pumpedStr gal)",
                        detail = "Pumped from HQ Bulk Diesel Tank (${updatedStorage.dieselGallons.roundToInt()} gal remaining)",
                    ),
                )
            }
        } else {
            // HQ Tank is empty -> fall back to highway retail pump
            val cost = truck.retailRefuelCostDollars.coerceAtLeast(1)
            viewModelScope.launch {
                val approved = companyRepository.spendCapital(cost)
                if (!approved) {
                    _uiState.update {
                        it.copy(statusNotice = "HQ Tank empty and insufficient capital for retail diesel on ${truck.unitCode}.")
                    }
                    return@launch
                }
                val updated = _uiState.value.trucks.map { item ->
                    if (item.id == truckId) item.copy(fuelGallons = item.effectiveFuelCapacityGal.toFloat()) else item
                }
                _uiState.update {
                    it.copy(
                        trucks = updated,
                        statusNotice = "${truck.unitCode} filled at highway retail (-$$cost). Order bulk at City Fuel Terminal to save!",
                    )
                }
                garageRepository.saveTrucks(updated)
                jobEngineRepository?.appendLog(
                    CentralLogEntry(
                        id = "log_fuel_retail_${System.currentTimeMillis()}",
                        day = 1,
                        timestampMillis = System.currentTimeMillis(),
                        category = "FUEL",
                        title = "Retail Fuel ${truck.unitCode}",
                        detail = "Filled at highway retail pump (HQ Tank empty)",
                        amountDollars = -cost,
                    ),
                )
            }
        }
    }

    fun onRefuelAllFromHqTank() {
        val storage = _uiState.value.fuelStorage
        if (storage.dieselGallons < 0.5f) {
            _uiState.update {
                it.copy(statusNotice = "HQ Storage Tank is empty — order diesel from the Fuel Terminal in the city.")
            }
            return
        }
        var remainingTank = storage.dieselGallons
        var totalPumped = 0f
        var fueledCount = 0
        val updatedTrucks = _uiState.value.trucks.map { truck ->
            val missing = truck.missingFuelGallons
            if (missing > 0.25f && remainingTank > 0.25f) {
                val take = minOf(missing, remainingTank)
                remainingTank -= take
                totalPumped += take
                fueledCount++
                truck.copy(fuelGallons = (truck.fuelGallons + take).coerceAtMost(truck.effectiveFuelCapacityGal.toFloat()))
            } else {
                truck
            }
        }
        if (fueledCount == 0) {
            _uiState.update { it.copy(statusNotice = "All fleet tractors already have full fuel tanks.") }
            return
        }
        val updatedStorage = storage.copy(dieselGallons = remainingTank.coerceAtLeast(0f))
        val pumpedLabel = String.format(Locale.US, "%.1f", totalPumped)
        _uiState.update {
            it.copy(
                trucks = updatedTrucks,
                fuelStorage = updatedStorage,
                statusNotice = "Pumped $pumpedLabel gal across $fueledCount rig(s) from HQ Tank (${updatedStorage.dieselGallons.roundToInt()} gal remaining).",
            )
        }
        viewModelScope.launch {
            garageRepository.saveFleetAndFuel(updatedTrucks, updatedStorage)
        }
    }

    fun onTopUpTruckOil(truckId: String) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val neededQt = truck.missingOilQuarts
        if (neededQt <= 0.1f || truck.oilPercent >= 100) return

        val storage = _uiState.value.fuelStorage
        if (storage.oilQuarts >= 0.5f) {
            val pumped = minOf(neededQt, storage.oilQuarts)
            val updatedTrucks = _uiState.value.trucks.map { item ->
                if (item.id == truckId) {
                    item.copy(oilQuarts = (item.oilQuarts + pumped).coerceAtMost(item.oilCapacityQuarts.toFloat()))
                } else {
                    item
                }
            }
            val updatedStorage = storage.copy(oilQuarts = (storage.oilQuarts - pumped).coerceAtLeast(0f))
            val qtStr = String.format(Locale.US, "%.1f", pumped)
            _uiState.update {
                it.copy(
                    trucks = updatedTrucks,
                    fuelStorage = updatedStorage,
                    statusNotice = "${truck.unitCode} topped up +$qtStr qt 15W-40 oil from HQ reserve.",
                )
            }
            viewModelScope.launch {
                garageRepository.saveFleetAndFuel(updatedTrucks, updatedStorage)
            }
        } else {
            val cost = truck.retailOilCostDollars.coerceAtLeast(5)
            viewModelScope.launch {
                val approved = companyRepository.spendCapital(cost)
                if (!approved) {
                    _uiState.update {
                        it.copy(statusNotice = "HQ oil drum empty and insufficient capital for retail oil (-$$cost).")
                    }
                    return@launch
                }
                val updated = _uiState.value.trucks.map { item ->
                    if (item.id == truckId) item.copy(oilQuarts = item.oilCapacityQuarts.toFloat()) else item
                }
                _uiState.update {
                    it.copy(
                        trucks = updated,
                        statusNotice = "${truck.unitCode} crankcase topped up at retail (-$$cost).",
                    )
                }
                garageRepository.saveTrucks(updated)
            }
        }
    }

    fun onOrderFuelFromTerminal(dieselGallons: Int, oilQuarts: Int) {
        val storage = _uiState.value.fuelStorage
        val quote = calculateFuelTerminalOrderQuote(dieselGallons, oilQuarts, storage)
        if (!quote.canFitInTank || quote.totalCostDollars <= 0) {
            _uiState.update {
                it.copy(statusNotice = "Order exceeds HQ Storage Tank headroom or has 0 volume.")
            }
            return
        }

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(quote.totalCostDollars)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient working capital ($${quote.totalCostDollars} needed) for terminal order.")
                }
                return@launch
            }

            val newDieselTotal = (storage.dieselGallons + quote.dieselGallons)
                .coerceAtMost(storage.dieselCapacityGal.toFloat())
            val newDieselAvg = if (newDieselTotal > 0f && quote.dieselGallons > 0) {
                ((storage.dieselGallons * storage.dieselAvgCostPerGal) +
                    (quote.dieselGallons * quote.unitDieselPrice)) / newDieselTotal
            } else {
                storage.dieselAvgCostPerGal
            }

            val newOilTotal = (storage.oilQuarts + quote.oilQuarts)
                .coerceAtMost(storage.oilCapacityQuarts.toFloat())
            val newOilAvg = if (newOilTotal > 0f && quote.oilQuarts > 0) {
                ((storage.oilQuarts * storage.oilAvgCostPerQt) +
                    (quote.oilQuarts * quote.unitOilPrice)) / newOilTotal
            } else {
                storage.oilAvgCostPerQt
            }

            val orderRec = FuelOrderDeliveryRecord(
                id = "ord_${System.currentTimeMillis()}",
                dieselGallons = quote.dieselGallons,
                oilQuarts = quote.oilQuarts,
                totalPaidDollars = quote.totalCostDollars,
                tierLabel = quote.tierLabel,
                effectiveDieselUnitPrice = quote.unitDieselPrice,
            )

            val updatedStorage = storage.copy(
                dieselGallons = newDieselTotal,
                dieselAvgCostPerGal = newDieselAvg,
                oilQuarts = newOilTotal,
                oilAvgCostPerQt = newOilAvg,
                totalGallonsOrdered = storage.totalGallonsOrdered + quote.dieselGallons,
                totalQuartsOrdered = storage.totalQuartsOrdered + quote.oilQuarts,
                recentOrders = (listOf(orderRec) + storage.recentOrders).take(8),
            )

            _uiState.update {
                it.copy(
                    fuelStorage = updatedStorage,
                    statusNotice = "Delivered ${quote.dieselGallons} gal diesel & ${quote.oilQuarts} qt oil to HQ Tank (-$${quote.totalCostDollars}; saved $${quote.savingsVsRetailDollars} vs retail).",
                )
            }
            garageRepository.saveFuelStorage(updatedStorage)
        }
    }

    fun onRefreshFuelMarketQuote() {
        val dieselCycle = listOf(3.42f, 3.24f, 3.12f, 3.58f, 3.31f, 3.69f, 3.18f)
        val oilCycle = listOf(5.85f, 5.55f, 5.40f, 6.15f, 5.70f, 6.30f, 5.48f)
        val storage = _uiState.value.fuelStorage
        val nextIdx = (storage.quoteCycleIndex + 1) % dieselCycle.size
        val updatedStorage = storage.copy(
            quoteCycleIndex = nextIdx,
            dieselSpotPricePerGal = dieselCycle[nextIdx],
            oilSpotPricePerQt = oilCycle[nextIdx],
        )
        _uiState.update {
            it.copy(
                fuelStorage = updatedStorage,
                statusNotice = "Terminal rack quote updated: $${String.format(Locale.US, "%.2f", updatedStorage.dieselSpotPricePerGal)}/gal diesel · $${String.format(Locale.US, "%.2f", updatedStorage.oilSpotPricePerQt)}/qt oil.",
            )
        }
        viewModelScope.launch {
            garageRepository.saveFuelStorage(updatedStorage)
        }
    }

    fun onUpgradeHqDieselTank(tier: FuelTankTier) {
        val storage = _uiState.value.fuelStorage
        if (tier.capacityGal <= storage.dieselTankTier.capacityGal) return
        val cost = (tier.upgradeCostDollars - storage.dieselTankTier.upgradeCostDollars).coerceAtLeast(1_500)

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to install ${tier.label} (-$$cost).")
                }
                return@launch
            }
            val updatedStorage = storage.copy(dieselTankTier = tier)
            _uiState.update {
                it.copy(
                    fuelStorage = updatedStorage,
                    statusNotice = "HQ Bulk Tank upgraded to ${tier.label} (-$$cost).",
                )
            }
            garageRepository.saveFuelStorage(updatedStorage)
        }
    }

    fun onUpgradeHqOilTank(tier: OilDrumTier) {
        val storage = _uiState.value.fuelStorage
        if (tier.capacityQuarts <= storage.oilTankTier.capacityQuarts) return
        val cost = (tier.upgradeCostDollars - storage.oilTankTier.upgradeCostDollars).coerceAtLeast(800)

        viewModelScope.launch {
            val approved = companyRepository.spendCapital(cost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds to install ${tier.label} (-$$cost).")
                }
                return@launch
            }
            val updatedStorage = storage.copy(oilTankTier = tier)
            _uiState.update {
                it.copy(
                    fuelStorage = updatedStorage,
                    statusNotice = "HQ Oil Reserve upgraded to ${tier.label} (-$$cost).",
                )
            }
            garageRepository.saveFuelStorage(updatedStorage)
        }
    }

    fun onRunDynamicFuelTrip(
        truckId: String,
        miles: Int,
        loadFraction: Float = 1.0f,
    ) {
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val trailer = _uiState.value.trailerForTruck(truck)
        val sim = previewDynamicTripSimulation(truck, trailer, miles, loadFraction)

        viewModelScope.launch {
            if (sim.enRouteRefuelCostDollars > 0) {
                val paid = companyRepository.spendCapital(sim.enRouteRefuelCostDollars)
                if (!paid) {
                    _uiState.update {
                        it.copy(statusNotice = "${truck.unitCode} needs $${sim.enRouteRefuelCostDollars} en-route highway diesel to finish $miles mi — refuel from HQ Tank first!")
                    }
                    return@launch
                }
            }
            if (sim.grossRevenueDollars > 0) {
                companyRepository.creditCapital(sim.grossRevenueDollars)
            }

            val updatedFuel = (truck.fuelGallons + sim.enRouteRefuelGallons - sim.gallonsBurned)
                .coerceIn(0f, truck.effectiveFuelCapacityGal.toFloat())
            val updatedOil = (truck.oilQuarts - sim.oilQuartsBurned)
                .coerceIn(4f, truck.oilCapacityQuarts.toFloat())
            val wearDelta = (miles / 160).coerceIn(1, 5)
            val wornTruck = truck
                .withUpdatedPart(TruckPartType.ENGINE_BLOCK, (truck.partHealth(TruckPartType.ENGINE_BLOCK) - wearDelta).coerceAtLeast(15))
                .withUpdatedPart(TruckPartType.STEER_DRIVE_TIRES, (truck.partHealth(TruckPartType.STEER_DRIVE_TIRES) - wearDelta).coerceAtLeast(15))
                .withUpdatedPart(TruckPartType.AIR_BRAKES, (truck.partHealth(TruckPartType.AIR_BRAKES) - (wearDelta - 1).coerceAtLeast(1)).coerceAtLeast(15))
                .copy(
                    fuelGallons = updatedFuel,
                    oilQuarts = updatedOil,
                    odometerMiles = truck.odometerMiles + miles,
                    lifetimeGallonsBurned = truck.lifetimeGallonsBurned + sim.gallonsBurned,
                    lastTripMpg = sim.liveMpg,
                )

            val updatedTrucks = _uiState.value.trucks.map { if (it.id == truckId) wornTruck else it }
            val updatedStorage = _uiState.value.fuelStorage.copy(
                totalGallonsBurned = _uiState.value.fuelStorage.totalGallonsBurned + sim.gallonsBurned,
                totalMilesSimulated = _uiState.value.fuelStorage.totalMilesSimulated + miles,
            )

            val burnedStr = String.format(Locale.US, "%.1f", sim.gallonsBurned)
            val mpgStr = String.format(Locale.US, "%.1f", sim.liveMpg)
            val oilStr = String.format(Locale.US, "%.2f", sim.oilQuartsBurned)
            val revPart = if (sim.grossRevenueDollars > 0) " · Revenue +$${sim.grossRevenueDollars}" else " · Unpaid test/bobtail"
            val enRoutePart = if (sim.enRouteRefuelCostDollars > 0) " · Highway stop -$${sim.enRouteRefuelCostDollars}" else ""

            _uiState.update {
                it.copy(
                    trucks = updatedTrucks,
                    fuelStorage = updatedStorage,
                    statusNotice = "${truck.unitCode} ran $miles mi @ $mpgStr MPG: burned $burnedStr gal diesel & $oilStr qt oil$revPart$enRoutePart.",
                )
            }
            garageRepository.saveFleetAndFuel(updatedTrucks, updatedStorage)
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

    // --- Spare Parts Depot Purchasing & Fleet Installation Engine ---

    fun onBuySparePartKit(kitId: String, quantity: Int = 1) {
        val kit = SparePartKit.entries.firstOrNull { it.id == kitId } ?: return
        val qty = quantity.coerceIn(1, 20)
        val totalCost = kit.wholesalePriceDollars * qty
        viewModelScope.launch {
            val approved = companyRepository.spendCapital(totalCost)
            if (!approved) {
                _uiState.update {
                    it.copy(statusNotice = "Insufficient funds for ${qty}x ${kit.title} ($${totalCost}).")
                }
                return@launch
            }
            val currentInv = _uiState.value.sparePartsInventory.toMutableMap()
            val newQty = (currentInv[kit.id] ?: 0) + qty
            currentInv[kit.id] = newQty
            _uiState.update {
                it.copy(
                    sparePartsInventory = currentInv,
                    statusNotice = "Stocked ${qty}x ${kit.title} in Depot (-$$totalCost · $newQty in stock).",
                )
            }
            garageRepository.saveSpareParts(currentInv)
        }
    }

    fun onInstallSparePartOnTruck(kitId: String, truckId: String) {
        val kit = SparePartKit.entries.firstOrNull { it.id == kitId } ?: return
        val stock = _uiState.value.sparePartsInventory[kit.id] ?: 0
        if (stock <= 0) {
            _uiState.update { it.copy(statusNotice = "No ${kit.title} kits in depot stock.") }
            return
        }
        val truck = _uiState.value.trucks.firstOrNull { it.id == truckId } ?: return
        val currentHealth = truck.partHealth(kit.targetTruckPart)
        if (currentHealth >= 100) {
            _uiState.update {
                it.copy(statusNotice = "${truck.unitCode} ${kit.targetTruckPart.label} is already at 100%.")
            }
            return
        }
        val updatedHealth = (currentHealth + kit.restorePercent).coerceAtMost(100)
        val updatedTrucks = _uiState.value.trucks.map { item ->
            if (item.id == truckId) item.withUpdatedPart(kit.targetTruckPart, updatedHealth) else item
        }
        val updatedInv = _uiState.value.sparePartsInventory.toMutableMap().apply {
            val next = (stock - 1).coerceAtLeast(0)
            if (next == 0) remove(kit.id) else put(kit.id, next)
        }
        _uiState.update {
            it.copy(
                trucks = updatedTrucks,
                sparePartsInventory = updatedInv,
                statusNotice = "Installed ${kit.title} on ${truck.unitCode} (${kit.targetTruckPart.label} $currentHealth% -> $updatedHealth%).",
            )
        }
        viewModelScope.launch {
            garageRepository.saveTrucksTrailersAndParts(
                trucks = updatedTrucks,
                trailers = _uiState.value.trailers,
                sparePartsInventory = updatedInv,
            )
        }
    }

    fun onInstallSparePartOnTrailer(kitId: String, trailerId: String) {
        val kit = SparePartKit.entries.firstOrNull { it.id == kitId } ?: return
        val targetPart = kit.targetTrailerPart ?: return
        val stock = _uiState.value.sparePartsInventory[kit.id] ?: 0
        if (stock <= 0) {
            _uiState.update { it.copy(statusNotice = "No ${kit.title} kits in depot stock.") }
            return
        }
        val trailer = _uiState.value.trailers.firstOrNull { it.id == trailerId } ?: return
        val currentHealth = trailer.partHealth(targetPart)
        if (currentHealth >= 100) {
            _uiState.update {
                it.copy(statusNotice = "${trailer.unitCode} ${targetPart.label} is already at 100%.")
            }
            return
        }
        val updatedHealth = (currentHealth + kit.restorePercent).coerceAtMost(100)
        val updatedTrailers = _uiState.value.trailers.map { item ->
            if (item.id == trailerId) item.withUpdatedPart(targetPart, updatedHealth) else item
        }
        val updatedInv = _uiState.value.sparePartsInventory.toMutableMap().apply {
            val next = (stock - 1).coerceAtLeast(0)
            if (next == 0) remove(kit.id) else put(kit.id, next)
        }
        _uiState.update {
            it.copy(
                trailers = updatedTrailers,
                sparePartsInventory = updatedInv,
                statusNotice = "Installed ${kit.title} on ${trailer.unitCode} (${targetPart.label} $currentHealth% -> $updatedHealth%).",
            )
        }
        viewModelScope.launch {
            garageRepository.saveTrucksTrailersAndParts(
                trucks = _uiState.value.trucks,
                trailers = updatedTrailers,
                sparePartsInventory = updatedInv,
            )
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
            jobEngineRepository: JobEngineRepository? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GarageViewModel(garageRepository, companyRepository, jobEngineRepository) as T
                }
            }
    }
}

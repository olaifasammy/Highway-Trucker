package com.example.ui.dealership

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.RearAxleRatio
import com.example.ui.garage.SleeperPackage
import com.example.ui.garage.VehicleLivery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DealershipViewModel(
    private val garageRepository: GarageRepository,
    private val companyRepository: CompanyRepository,
) : ViewModel() {

    private val _truckState = MutableStateFlow(TruckDealershipUiState())
    val truckState: StateFlow<TruckDealershipUiState> = _truckState.asStateFlow()

    private val _trailerState = MutableStateFlow(TrailerMarketUiState())
    val trailerState: StateFlow<TrailerMarketUiState> = _trailerState.asStateFlow()

    init {
        viewModelScope.launch {
            garageRepository.garageState.collect { persisted ->
                _truckState.update { it.copy(ownedTruckCount = persisted.trucks.size) }
                _trailerState.update { it.copy(ownedTrailerCount = persisted.trailers.size) }
            }
        }
        viewModelScope.launch {
            companyRepository.activeCompany.collect { profile ->
                if (profile != null) {
                    _truckState.update { it.copy(companyCapitalDollars = profile.capitalDollars) }
                    _trailerState.update { it.copy(companyCapitalDollars = profile.capitalDollars) }
                }
            }
        }
    }

    // --- Truck Store: Manufacturers, Second-Hand & Region Filters ---

    fun onSelectStoreMode(mode: DealerStoreMode) {
        _truckState.update {
            it.copy(
                storeMode = mode,
                selectedManufacturerId = if (mode == DealerStoreMode.MANUFACTURERS) it.selectedManufacturerId else null,
            )
        }
    }

    fun onSelectRegionFilter(region: DealerRegionFilter) {
        _truckState.update { it.copy(regionFilter = region, selectedManufacturerId = null) }
    }

    fun onSelectTruckFilter(filter: TruckDealershipFilter) {
        _truckState.update { it.copy(activeCategoryFilter = filter) }
    }

    fun onOpenManufacturer(manufacturerId: String) {
        _truckState.update {
            it.copy(
                storeMode = DealerStoreMode.MANUFACTURERS,
                selectedManufacturerId = manufacturerId,
            )
        }
    }

    fun onCloseManufacturer() {
        _truckState.update { it.copy(selectedManufacturerId = null) }
    }

    // --- Truck Order Configurator Actions ---

    fun onOpenTruckListing(listingId: String) {
        val listing = _truckState.value.listings.firstOrNull { it.id == listingId } ?: return
        val defaultTank = listing.allowedTankCapacitiesGal.minByOrNull { gal ->
            kotlin.math.abs(gal - listing.baseFuelCapacityGal)
        } ?: 240
        _truckState.update {
            it.copy(
                selectedListingId = listingId,
                configurator = TruckConfiguratorState(
                    engineOptionIndex = 0,
                    axleConfig = listing.defaultAxleConfig,
                    rearAxleRatio = listing.defaultRearRatio,
                    sleeperPackage = listing.defaultSleeper,
                    fuelTankGal = defaultTank,
                    cablingPackage = listing.defaultCabling,
                    livery = listing.defaultLivery,
                    customNickname = "",
                ),
                purchaseNotice = null,
            )
        }
    }

    fun onCloseTruckDetail() {
        _truckState.update { it.copy(selectedListingId = null, purchaseNotice = null) }
    }

    fun onSelectEngineOption(index: Int) {
        val listing = _truckState.value.selectedListing ?: return
        if (index !in listing.engineOptions.indices) return
        _truckState.update {
            it.copy(configurator = it.configurator.copy(engineOptionIndex = index), purchaseNotice = null)
        }
    }

    fun onSelectAxleConfig(axle: AxleConfiguration) {
        val listing = _truckState.value.selectedListing ?: return
        if (axle !in listing.allowedAxles) return
        _truckState.update {
            it.copy(configurator = it.configurator.copy(axleConfig = axle), purchaseNotice = null)
        }
    }

    fun onSelectRearRatio(ratio: RearAxleRatio) {
        _truckState.update {
            it.copy(configurator = it.configurator.copy(rearAxleRatio = ratio), purchaseNotice = null)
        }
    }

    fun onSelectSleeper(sleeper: SleeperPackage) {
        val listing = _truckState.value.selectedListing ?: return
        if (sleeper !in listing.allowedSleepers) return
        _truckState.update {
            it.copy(configurator = it.configurator.copy(sleeperPackage = sleeper), purchaseNotice = null)
        }
    }

    fun onSelectFuelTank(gallons: Int) {
        val listing = _truckState.value.selectedListing ?: return
        if (gallons !in listing.allowedTankCapacitiesGal) return
        _truckState.update {
            it.copy(configurator = it.configurator.copy(fuelTankGal = gallons), purchaseNotice = null)
        }
    }

    fun onSelectCabling(cabling: CablingPackage) {
        val listing = _truckState.value.selectedListing ?: return
        if (!listing.isCablingAllowed(cabling)) return
        _truckState.update {
            it.copy(configurator = it.configurator.copy(cablingPackage = cabling), purchaseNotice = null)
        }
    }

    fun onSelectLivery(livery: VehicleLivery) {
        _truckState.update {
            it.copy(configurator = it.configurator.copy(livery = livery), purchaseNotice = null)
        }
    }

    fun onSelectFullOption() {
        val listing = _truckState.value.selectedListing ?: return
        val currentNick = _truckState.value.configurator.customNickname
        _truckState.update {
            it.copy(
                configurator = buildFullOptionConfig(listing, currentNick),
                purchaseNotice = null,
            )
        }
    }

    fun onResetFactoryStandard() {
        val listing = _truckState.value.selectedListing ?: return
        val currentNick = _truckState.value.configurator.customNickname
        val defaultTank = listing.allowedTankCapacitiesGal.minByOrNull { gal ->
            kotlin.math.abs(gal - listing.baseFuelCapacityGal)
        } ?: 240
        _truckState.update {
            it.copy(
                configurator = TruckConfiguratorState(
                    engineOptionIndex = 0,
                    axleConfig = listing.defaultAxleConfig,
                    rearAxleRatio = listing.defaultRearRatio,
                    sleeperPackage = listing.defaultSleeper,
                    fuelTankGal = defaultTank,
                    cablingPackage = listing.defaultCabling,
                    livery = listing.defaultLivery,
                    customNickname = currentNick,
                ),
                purchaseNotice = null,
            )
        }
    }

    fun onNicknameChanged(nickname: String) {
        _truckState.update {
            it.copy(
                configurator = it.configurator.copy(customNickname = nickname.take(18)),
                purchaseNotice = null,
            )
        }
    }

    fun onDismissTruckNotice() {
        _truckState.update { it.copy(purchaseNotice = null) }
    }

    fun onPurchaseConfiguredTruck() {
        val state = _truckState.value
        val listing = state.selectedListing ?: return
        val preview = calculateConfiguredTruck(listing, state.configurator)

        viewModelScope.launch {
            val approved = companyRepository.purchaseAsset(
                costDollars = preview.totalPriceDollars,
                rigDelta = 1,
            )
            if (!approved) {
                _truckState.update {
                    it.copy(purchaseNotice = "Insufficient working capital for configured ${listing.name}.")
                }
                return@launch
            }
            val nextNum = _truckState.value.ownedTruckCount + 1
            val owned = preview.toOwnedTruck(
                listing = listing,
                config = state.configurator,
                nextIndex = nextNum,
                uniqueId = "trk_${nextNum}_${System.currentTimeMillis()}",
            )
            garageRepository.addPurchasedTruck(owned)
            _truckState.update {
                it.copy(
                    purchaseNotice = "Order fulfilled! ${owned.unitCode} (${owned.name}) delivered to Heavy Garage.",
                )
            }
        }
    }

    // --- Trailer Market Actions ---

    fun onSelectTrailerFilter(filter: TrailerMarketFilter) {
        _trailerState.update { it.copy(activeFilter = filter) }
    }

    fun onOpenTrailerListing(listingId: String) {
        _trailerState.update { it.copy(selectedListingId = listingId, purchaseNotice = null) }
    }

    fun onCloseTrailerDetail() {
        _trailerState.update { it.copy(selectedListingId = null, purchaseNotice = null) }
    }

    fun onDismissTrailerNotice() {
        _trailerState.update { it.copy(purchaseNotice = null) }
    }

    fun onPurchaseTrailer(listingId: String) {
        val listing = _trailerState.value.listings.firstOrNull { it.id == listingId } ?: return
        viewModelScope.launch {
            val approved = companyRepository.purchaseAsset(
                costDollars = listing.priceDollars,
                rigDelta = 0,
            )
            if (!approved) {
                _trailerState.update {
                    it.copy(purchaseNotice = "Insufficient working capital for ${listing.name}.")
                }
                return@launch
            }
            val nextNum = _trailerState.value.ownedTrailerCount + 1
            val owned = listing.toOwnedTrailer(
                nextIndex = nextNum,
                uniqueId = "trl_${nextNum}_${System.currentTimeMillis()}",
            )
            garageRepository.addPurchasedTrailer(owned)
            _trailerState.update {
                it.copy(
                    purchaseNotice = "${owned.unitCode} (${owned.name}) delivered to Company Storage.",
                )
            }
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
                    return DealershipViewModel(garageRepository, companyRepository) as T
                }
            }
    }
}

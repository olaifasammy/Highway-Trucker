package com.example.ui.bidhouse

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.GarageRepository
import com.example.ui.dealership.ListingCondition
import com.example.ui.dealership.TrailerDealershipListing as TrailerListing
import com.example.ui.dealership.TruckConfiguratorState
import com.example.ui.dealership.TruckDealershipListing as TruckListing
import com.example.ui.dealership.calculateConfiguredTruck
import com.example.ui.dealership.defaultTrailerMarketCatalog as defaultTrailerListings
import com.example.ui.dealership.defaultTruckDealershipCatalog as defaultTruckDealershipListings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class BidHouseFilter {
    ALL,
    TRACTORS,
    TRAILERS,
}

@Immutable
data class AuctionLot(
    val id: String,
    val isTruck: Boolean,
    val truckListing: TruckListing? = null,
    val trailerListing: TrailerListing? = null,
    val title: String,
    val subtitle: String,
    val conditionPercent: Int,
    val mileageLabel: String,
    val currentBidDollars: Int,
    val buyoutDollars: Int,
    val bidIncrementDollars: Int,
    val bidderName: String,
    val playerIsHighestBidder: Boolean,
    val roundsRemaining: Int,
)

@Immutable
data class BidHouseUiState(
    val companyCapitalDollars: Int = 50_000,
    val ownedTruckCount: Int = 0,
    val ownedTrailerCount: Int = 0,
    val activeFilter: BidHouseFilter = BidHouseFilter.ALL,
    val lots: List<AuctionLot> = emptyList(),
    val wonLotIds: Set<String> = emptySet(),
    val notice: String? = null,
)

class BidHouseViewModel(
    private val garageRepository: GarageRepository,
    private val companyRepository: CompanyRepository,
) : ViewModel() {

    private var auctionCycle: Int = 0
    private val _uiState = MutableStateFlow<BidHouseUiState>(BidHouseUiState(lots = buildLots(cycle = 0)))
    val uiState: StateFlow<BidHouseUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                companyRepository.activeCompany,
                garageRepository.garageState,
            ) { company, garage ->
                Triple(
                    company?.capitalDollars ?: 0,
                    garage.trucks.size,
                    garage.trailers.size,
                )
            }.collect { (capital, truckCount, trailerCount) ->
                _uiState.update {
                    it.copy(
                        companyCapitalDollars = capital,
                        ownedTruckCount = truckCount,
                        ownedTrailerCount = trailerCount,
                    )
                }
            }
        }
    }

    fun onSelectFilter(filter: BidHouseFilter) {
        _uiState.update { it.copy(activeFilter = filter, notice = null) }
    }

    fun onDismissNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun onRefreshAuctions() {
        auctionCycle += 1
        _uiState.update {
            it.copy(
                lots = buildLots(cycle = auctionCycle),
                wonLotIds = emptySet(),
                notice = "Auction Cycle #${auctionCycle + 1}: Fresh wholesale tractors & trailers brought onto the yard.",
            )
        }
    }

    fun onPlaceBid(lotId: String) {
        val current = _uiState.value
        val lot = current.lots.firstOrNull { it.id == lotId } ?: return
        if (lot.id in current.wonLotIds) return

        val nextBid = if (lot.playerIsHighestBidder) {
            lot.currentBidDollars
        } else {
            lot.currentBidDollars + lot.bidIncrementDollars
        }

        if (nextBid > current.companyCapitalDollars) {
            _uiState.update {
                it.copy(notice = "Insufficient capital to bid $$nextBid on ${lot.title}.")
            }
            return
        }

        // If player is already highest bidder, advance round; if final round, award lot!
        val nextRounds = (lot.roundsRemaining - 1).coerceAtLeast(0)
        if (nextRounds == 0 || nextBid >= lot.buyoutDollars) {
            awardLot(lot = lot.copy(currentBidDollars = minOf(nextBid, lot.buyoutDollars)), finalPrice = minOf(nextBid, lot.buyoutDollars))
            return
        }

        _uiState.update { state ->
            val updatedLots = state.lots.map { item ->
                if (item.id != lotId) {
                    item
                } else {
                    item.copy(
                        currentBidDollars = nextBid,
                        bidderName = "Your Company",
                        playerIsHighestBidder = true,
                        roundsRemaining = nextRounds,
                    )
                }
            }
            state.copy(
                lots = updatedLots,
                notice = "Leading bid $$nextBid placed on ${lot.title} ($nextRounds rounds left — tap Bid again to close).",
            )
        }
    }

    fun onBuyoutLot(lotId: String) {
        val current = _uiState.value
        val lot = current.lots.firstOrNull { it.id == lotId } ?: return
        if (lot.id in current.wonLotIds) return
        awardLot(lot = lot, finalPrice = lot.buyoutDollars)
    }

    private fun awardLot(lot: AuctionLot, finalPrice: Int) {
        viewModelScope.launch {
            val approved = companyRepository.purchaseAsset(
                costDollars = finalPrice,
                rigDelta = if (lot.isTruck) 1 else 0,
            )
            if (!approved) {
                _uiState.update {
                    it.copy(notice = "Insufficient working capital ($finalPrice) to settle ${lot.title}.")
                }
                return@launch
            }

            if (lot.isTruck && lot.truckListing != null) {
                val listing = lot.truckListing
                val nextNum = _uiState.value.ownedTruckCount + 1
                val config = TruckConfiguratorState(
                    engineOptionIndex = 0,
                    axleConfig = listing.defaultAxleConfig,
                    rearAxleRatio = listing.defaultRearRatio,
                    sleeperPackage = listing.defaultSleeper,
                    fuelTankGal = listing.baseFuelCapacityGal,
                    cablingPackage = listing.defaultCabling,
                    livery = listing.defaultLivery,
                    customNickname = "",
                )
                val preview = calculateConfiguredTruck(listing, config)
                val owned = preview.toOwnedTruck(
                    listing = listing,
                    config = config,
                    nextIndex = nextNum,
                    uniqueId = "bid_trk_${nextNum}_${System.currentTimeMillis()}",
                ).copy(
                    engineHealth = lot.conditionPercent,
                )
                garageRepository.addPurchasedTruck(owned)
                _uiState.update { state: BidHouseUiState ->
                    state.copy(
                        wonLotIds = state.wonLotIds.plus<String>(lot.id),
                        notice = "Auction Won! ${owned.unitCode} (${owned.name}) delivered to Garage for $$finalPrice.",
                    )
                }
            } else if (!lot.isTruck && lot.trailerListing != null) {
                val listing: TrailerListing = lot.trailerListing
                val nextNum = _uiState.value.ownedTrailerCount + 1
                val owned = listing.toOwnedTrailer(
                    nextIndex = nextNum,
                    uniqueId = "bid_trl_${nextNum}_${System.currentTimeMillis()}",
                ).copy(
                    bodyHealth = lot.conditionPercent,
                )
                garageRepository.addPurchasedTrailer(owned)
                _uiState.update { state: BidHouseUiState ->
                    state.copy(
                        wonLotIds = state.wonLotIds.plus<String>(lot.id),
                        notice = "Auction Won! ${owned.unitCode} (${owned.name}) delivered to Storage for $$finalPrice.",
                    )
                }
            }
        }
    }

    private fun buildLots(cycle: Int): List<AuctionLot> {
        val bidders = listOf("Apex Logistics", "Valley Freight", "Harbor Carriers", "Summit Heavy", "Pacific Drayage")
        val usedTrucks: List<AuctionLot> = defaultTruckDealershipListings()
            .filter {
                if (cycle % 2 == 0) it.condition == ListingCondition.CERTIFIED_USED
                else true
            }
            .take(5)
            .mapIndexed { idx: Int, listing: TruckListing ->
                val discount = if (listing.condition == ListingCondition.CERTIFIED_USED) 0.72 - ((cycle % 3) * 0.03) else 0.78
                val startBid = (listing.basePriceDollars * discount).roundToInt()
                val buyout = if (listing.condition == ListingCondition.CERTIFIED_USED) listing.basePriceDollars else (listing.basePriceDollars * 0.90).roundToInt()
                val cond = (74 + (((idx + cycle) * 7) % 18)).coerceIn(68, 95)
                val miles = 165_000 + (((idx + cycle) % 6) * 58_000)
                AuctionLot(
                    id = "lot_trk_c${cycle}_${listing.id}",
                    isTruck = true,
                    truckListing = listing,
                    trailerListing = null as TrailerListing?,
                    title = listing.name,
                    subtitle = "${listing.manufacturerName} · ${listing.subtitle}",
                    conditionPercent = cond,
                    mileageLabel = "${miles / 1000}k mi",
                    currentBidDollars = startBid,
                    buyoutDollars = buyout,
                    bidIncrementDollars = 1_000,
                    bidderName = bidders[(idx + cycle) % bidders.size],
                    playerIsHighestBidder = false,
                    roundsRemaining = 3,
                )
            }

        val usedTrailers: List<AuctionLot> = defaultTrailerListings()
            .filter {
                if (cycle % 2 == 0) it.condition == ListingCondition.CERTIFIED_USED
                else true
            }
            .take(5)
            .mapIndexed { idx: Int, listing: TrailerListing ->
                val discount = if (listing.condition == ListingCondition.CERTIFIED_USED) 0.74 - ((cycle % 3) * 0.03) else 0.80
                val startBid = (listing.priceDollars * discount).roundToInt()
                val buyout = if (listing.condition == ListingCondition.CERTIFIED_USED) listing.priceDollars else (listing.priceDollars * 0.90).roundToInt()
                val cond = (76 + (((idx + cycle) * 6) % 17)).coerceIn(70, 96)
                AuctionLot(
                    id = "lot_trl_c${cycle}_${listing.id}",
                    isTruck = false,
                    truckListing = null as TruckListing?,
                    trailerListing = listing,
                    title = listing.name,
                    subtitle = "${listing.defaultCargoMode.title} · ${listing.capacityLabel}",
                    conditionPercent = cond,
                    mileageLabel = "DOT ${18 + ((idx + cycle) % 5) * 9}d",
                    currentBidDollars = startBid,
                    buyoutDollars = buyout,
                    bidIncrementDollars = 500,
                    bidderName = bidders[(idx + cycle + 2) % bidders.size],
                    playerIsHighestBidder = false,
                    roundsRemaining = 3,
                )
            }

        return usedTrucks + usedTrailers
    }

    companion object {
        fun provideFactory(
            garageRepository: GarageRepository,
            companyRepository: CompanyRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BidHouseViewModel(
                    garageRepository = garageRepository,
                    companyRepository = companyRepository,
                ) as T
            }
        }
    }
}

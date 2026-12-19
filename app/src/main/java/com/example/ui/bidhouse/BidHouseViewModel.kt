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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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
    val secondsRemaining: Int = 45,
    val maxAiValuationDollars: Int = buyoutDollars,
    val closedAsSoldToRival: Boolean = false,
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
    private var auctionTickerJob: Job? = null
    private val rivalBidders = listOf("Apex Logistics", "Valley Freight", "Harbor Carriers", "Summit Heavy", "Pacific Drayage")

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
        startAuctionTicker()
    }

    private fun startAuctionTicker() {
        auctionTickerJob?.cancel()
        auctionTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = _uiState.value
                val lotsToAward = mutableListOf<AuctionLot>()
                val updatedLots = current.lots.map { lot ->
                    if (lot.id in current.wonLotIds || lot.closedAsSoldToRival) {
                        lot
                    } else {
                        val nextSec = (lot.secondsRemaining - 1).coerceAtLeast(0)
                        val shouldAiCounter = lot.playerIsHighestBidder &&
                            nextSec in 4..40 &&
                            nextSec % 6 == 0 &&
                            lot.currentBidDollars + lot.bidIncrementDollars <= lot.maxAiValuationDollars
                        if (shouldAiCounter) {
                            val counterBid = (lot.currentBidDollars + lot.bidIncrementDollars).coerceAtMost(lot.buyoutDollars)
                            val rival = rivalBidders[(counterBid / 500 + auctionCycle) % rivalBidders.size]
                            lot.copy(
                                currentBidDollars = counterBid,
                                bidderName = rival,
                                playerIsHighestBidder = false,
                                secondsRemaining = maxOf(nextSec, 15),
                            )
                        } else if (nextSec == 0) {
                            if (lot.playerIsHighestBidder) {
                                lotsToAward += lot
                                lot.copy(secondsRemaining = 0)
                            } else {
                                lot.copy(secondsRemaining = 0, closedAsSoldToRival = true)
                            }
                        } else {
                            lot.copy(secondsRemaining = nextSec)
                        }
                    }
                }
                _uiState.update { it.copy(lots = updatedLots) }
                lotsToAward.forEach { won ->
                    awardLot(lot = won, finalPrice = won.currentBidDollars)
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
        if (lot.id in current.wonLotIds || lot.closedAsSoldToRival) return
        if (lot.playerIsHighestBidder) {
            _uiState.update {
                it.copy(notice = "You already hold the highest bid (${lot.currentBidDollars}) on ${lot.title}. Wait for timer (${lot.secondsRemaining}s) or Buyout.")
            }
            return
        }

        val nextBid = lot.currentBidDollars + lot.bidIncrementDollars
        if (nextBid > current.companyCapitalDollars) {
            _uiState.update {
                it.copy(notice = "Insufficient capital to bid $$nextBid on ${lot.title}.")
            }
            return
        }

        if (nextBid >= lot.buyoutDollars) {
            awardLot(lot = lot.copy(currentBidDollars = lot.buyoutDollars), finalPrice = lot.buyoutDollars)
            return
        }

        val antiSnipeSeconds = maxOf(lot.secondsRemaining, 15)
        _uiState.update { state ->
            val updatedLots = state.lots.map { item ->
                if (item.id != lotId) {
                    item
                } else {
                    item.copy(
                        currentBidDollars = nextBid,
                        bidderName = "Your Company",
                        playerIsHighestBidder = true,
                        secondsRemaining = antiSnipeSeconds,
                    )
                }
            }
            state.copy(
                lots = updatedLots,
                notice = "Bid $$nextBid placed on ${lot.title}! Timer at ${antiSnipeSeconds}s.",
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
                val maxAi = (buyout * (0.82 + ((idx + cycle) % 3) * 0.04)).roundToInt()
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
                    secondsRemaining = 45 + (idx * 8),
                    maxAiValuationDollars = maxAi,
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
                val maxAi = (buyout * (0.84 + ((idx + cycle) % 3) * 0.04)).roundToInt()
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
                    secondsRemaining = 40 + (idx * 8),
                    maxAiValuationDollars = maxAi,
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

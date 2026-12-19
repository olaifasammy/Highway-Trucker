package com.example.ui.bidhouse

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
import com.example.ui.garage.TruckChassisSideView
import com.example.ui.dealership.TrailerDealershipListing as TrailerListing
import com.example.ui.dealership.TruckDealershipListing as TruckListing
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextKicker
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

private val EmeraldGreen = Color(0xFF4ADE80)

@Composable
fun BidHouseScreen(
    uiState: BidHouseUiState,
    onSelectFilter: (BidHouseFilter) -> Unit,
    onPlaceBid: (String) -> Unit,
    onBuyout: (String) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onRefreshLots: () -> Unit = {},
) {
    BackHandler(onBack = onExit)

    val activeLots = uiState.lots.filter { it.id !in uiState.wonLotIds }
    val visibleLots = when (uiState.activeFilter) {
        BidHouseFilter.ALL -> activeLots
        BidHouseFilter.TRACTORS -> activeLots.filter { it.isTruck }
        BidHouseFilter.TRAILERS -> activeLots.filter { !it.isTruck }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("bid_house_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A0D13), Color(0xFF141820), Color(0xFF0A0D13)),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(HighwayGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = HighwayGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bid House & Used Yard",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${activeLots.size} Second-Hand Lots · Certified Fleet Auctions",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    CapitalBadgePill(amountDollars = uiState.companyCapitalDollars)

                    Spacer(modifier = Modifier.width(4.dp))

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onExit)
                            .testTag("bid_house_exit_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier.size(30.dp),
                            shape = CircleShape,
                            color = PillSurface,
                            border = BorderStroke(1.dp, PillBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Exit Bid House",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedVisibility(visible = uiState.notice != null) {
                    uiState.notice?.let { msg ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clickable(onClick = onDismissNotice)
                                .testTag("bid_house_notice"),
                            shape = RoundedCornerShape(12.dp),
                            color = HighwayGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = HighwayGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterPillChip(
                        label = "All Lots (${activeLots.size})",
                        selected = uiState.activeFilter == BidHouseFilter.ALL,
                        tag = "bid_house_filter_all",
                        onClick = { onSelectFilter(BidHouseFilter.ALL) },
                    )
                    FilterPillChip(
                        label = "Used Tractors (${activeLots.count { it.isTruck }})",
                        selected = uiState.activeFilter == BidHouseFilter.TRACTORS,
                        tag = "bid_house_filter_tractors",
                        onClick = { onSelectFilter(BidHouseFilter.TRACTORS) },
                    )
                    FilterPillChip(
                        label = "Used Trailers (${activeLots.count { !it.isTruck }})",
                        selected = uiState.activeFilter == BidHouseFilter.TRAILERS,
                        tag = "bid_house_filter_trailers",
                        onClick = { onSelectFilter(BidHouseFilter.TRAILERS) },
                    )
                    FilterPillChip(
                        label = "Refresh Lots",
                        selected = false,
                        tag = "bid_house_refresh_lots",
                        onClick = onRefreshLots,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("bid_house_lots_list"),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = visibleLots, key = { it.id }) { lot ->
                        AuctionLotCard(
                            lot = lot,
                            onBid = { onPlaceBid(lot.id) },
                            onBuyout = { onBuyout(lot.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuctionLotCard(
    lot: AuctionLot,
    onBid: () -> Unit,
    onBuyout: () -> Unit,
) {
    val drawableRes = if (lot.isTruck) lot.truckListing?.drawableRes else lot.trailerListing?.drawableRes
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bid_lot_${lot.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(
            1.dp,
            if (lot.playerIsHighestBidder) EmeraldGreen.copy(alpha = 0.55f) else PillBorder,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val truckListing = if (lot.isTruck) lot.truckListing else null
                if (truckListing != null) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(74.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF18202D))
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val tH = minOf(maxHeight, maxWidth / truckListing.aspectRatio)
                        val tW = tH * truckListing.aspectRatio
                        TruckChassisSideView(
                            chassisType = truckListing.chassisType,
                            drawableRes = truckListing.drawableRes,
                            contentDescription = lot.title,
                            livery = truckListing.defaultLivery,
                            axleConfig = truckListing.defaultAxleConfig,
                            modifier = Modifier.size(width = tW, height = tH),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                } else if (drawableRes != null) {
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF18202D))
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = drawableRes),
                            contentDescription = lot.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lot.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = lot.subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            lot.closedAsSoldToRival -> "Cond ${lot.conditionPercent}% · ${lot.mileageLabel} · SOLD TO RIVAL"
                            lot.secondsRemaining <= 0 -> "Cond ${lot.conditionPercent}% · ${lot.mileageLabel} · CLOSING..."
                            else -> "Cond ${lot.conditionPercent}% · ${lot.mileageLabel} · ${lot.secondsRemaining}s left"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (lot.closedAsSoldToRival) Color(0xFFF04438) else ElectricCyan,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Current Bid: ${formatCurrency(lot.currentBidDollars)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = if (lot.playerIsHighestBidder) EmeraldGreen else HighwayGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Leader: ${lot.bidderName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextKicker,
                    )
                }
                Text(
                    text = "Buyout ${formatCurrency(lot.buyoutDollars)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onBid,
                    enabled = !lot.closedAsSoldToRival && !lot.playerIsHighestBidder,
                    border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bid_place_${lot.id}"),
                ) {
                    val bidTarget = lot.currentBidDollars + lot.bidIncrementDollars
                    Text(
                        text = when {
                            lot.closedAsSoldToRival -> "Closed"
                            lot.playerIsHighestBidder -> "Leading (${lot.secondsRemaining}s)"
                            else -> "Bid ${formatCurrency(bidTarget)}"
                        },
                        color = if (lot.playerIsHighestBidder) EmeraldGreen else HighwayGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                }

                Button(
                    onClick = onBuyout,
                    enabled = !lot.closedAsSoldToRival,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF0A0D13),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bid_buyout_${lot.id}"),
                ) {
                    Text(
                        text = "Buy Now",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }
    }
}

private fun formatCurrency(amount: Int): String =
    "$" + NumberFormat.getNumberInstance(Locale.US).format(amount)

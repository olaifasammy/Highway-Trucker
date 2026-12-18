package com.example.ui.dealership

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RvHookup
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.garage.AssetSectionHeader
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
import com.example.ui.garage.HealthGaugeRow
import com.example.ui.garage.LedgerSpecRow
import com.example.ui.garage.SettingsGroupCard
import com.example.ui.garage.StatusNoticeBanner
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.conditionColor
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

private val TrailerMarketAccent = Color(0xFF8B7CFA)

@Composable
fun TrailerMarketScreen(
    uiState: TrailerMarketUiState,
    onSelectFilter: (TrailerMarketFilter) -> Unit,
    onOpenListing: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onPurchaseTrailer: (String) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = uiState.selectedListing

    BackHandler {
        if (selected != null) {
            onCloseDetail()
        } else {
            onExit()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("trailer_market_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF141326),
                            NightBase,
                            Color(0xFF07090D),
                        ),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(animationSpec = tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { it / 5 } + fadeOut(tween(180)))
                    }
                },
                label = "trailer_market_master_detail",
            ) { current ->
                if (current == null) {
                    TrailerCatalogView(
                        uiState = uiState,
                        onSelectFilter = onSelectFilter,
                        onOpenListing = onOpenListing,
                        onExit = onExit,
                    )
                } else {
                    TrailerDetailView(
                        uiState = uiState,
                        listing = current,
                        onBack = onCloseDetail,
                        onPurchase = { onPurchaseTrailer(current.id) },
                        onDismissNotice = onDismissNotice,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrailerCatalogView(
    uiState: TrailerMarketUiState,
    onSelectFilter: (TrailerMarketFilter) -> Unit,
    onOpenListing: (String) -> Unit,
    onExit: () -> Unit,
) {
    val brandNewListings = uiState.listings.filter { it.condition == ListingCondition.BRAND_NEW }
    val vanReeferCount = brandNewListings.count {
        it.bodyType == TrailerBodyType.DRY_VAN || it.bodyType == TrailerBodyType.REEFER
    }
    val curtainsiderCount = brandNewListings.count { it.bodyType == TrailerBodyType.CURTAINSIDER }
    val flatbedLowboyCount = brandNewListings.count {
        it.bodyType == TrailerBodyType.FLATBED || it.bodyType == TrailerBodyType.LOWBOY
    }
    val tankerCount = brandNewListings.count { it.bodyType == TrailerBodyType.FUEL_TANKER }
    val containerCount = brandNewListings.count { it.bodyType == TrailerBodyType.CONTAINER_CHASSIS }

    val visibleListings = when (uiState.activeFilter) {
        TrailerMarketFilter.ALL -> brandNewListings
        TrailerMarketFilter.VAN_AND_REEFER -> brandNewListings.filter {
            it.bodyType == TrailerBodyType.DRY_VAN || it.bodyType == TrailerBodyType.REEFER
        }
        TrailerMarketFilter.CURTAINSIDER -> brandNewListings.filter {
            it.bodyType == TrailerBodyType.CURTAINSIDER
        }
        TrailerMarketFilter.FLATBED_AND_LOWBOY -> brandNewListings.filter {
            it.bodyType == TrailerBodyType.FLATBED || it.bodyType == TrailerBodyType.LOWBOY
        }
        TrailerMarketFilter.TANKER_HAZMAT -> brandNewListings.filter {
            it.bodyType == TrailerBodyType.FUEL_TANKER
        }
        TrailerMarketFilter.CONTAINER_PORT -> brandNewListings.filter {
            it.bodyType == TrailerBodyType.CONTAINER_CHASSIS
        }
    }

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
                    .background(TrailerMarketAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.RvHookup,
                    contentDescription = null,
                    tint = TrailerMarketAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.trailer_market_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${brandNewListings.size} Factory-New Trailers · ${uiState.ownedTrailerCount} in Storage",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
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
                    .testTag("trailer_market_exit_button"),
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
                            contentDescription = stringResource(id = R.string.cd_exit_trailer_market),
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPillChip(
                label = "All (${brandNewListings.size})",
                selected = uiState.activeFilter == TrailerMarketFilter.ALL,
                tag = "trailer_filter_all",
                onClick = { onSelectFilter(TrailerMarketFilter.ALL) },
            )
            FilterPillChip(
                label = "Vans & Reefers ($vanReeferCount)",
                selected = uiState.activeFilter == TrailerMarketFilter.VAN_AND_REEFER,
                tag = "trailer_filter_van_reefer",
                onClick = { onSelectFilter(TrailerMarketFilter.VAN_AND_REEFER) },
            )
            FilterPillChip(
                label = "Curtainsider ($curtainsiderCount)",
                selected = uiState.activeFilter == TrailerMarketFilter.CURTAINSIDER,
                tag = "trailer_filter_curtainsider",
                onClick = { onSelectFilter(TrailerMarketFilter.CURTAINSIDER) },
            )
            FilterPillChip(
                label = "Flatbed & Lowboy ($flatbedLowboyCount)",
                selected = uiState.activeFilter == TrailerMarketFilter.FLATBED_AND_LOWBOY,
                tag = "trailer_filter_flatbed_lowboy",
                onClick = { onSelectFilter(TrailerMarketFilter.FLATBED_AND_LOWBOY) },
            )
            FilterPillChip(
                label = "Tanker & Hazmat ($tankerCount)",
                selected = uiState.activeFilter == TrailerMarketFilter.TANKER_HAZMAT,
                tag = "trailer_filter_tanker",
                onClick = { onSelectFilter(TrailerMarketFilter.TANKER_HAZMAT) },
            )
            FilterPillChip(
                label = "Container ($containerCount)",
                selected = uiState.activeFilter == TrailerMarketFilter.CONTAINER_PORT,
                tag = "trailer_filter_container",
                onClick = { onSelectFilter(TrailerMarketFilter.CONTAINER_PORT) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF131325),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warehouse,
                    contentDescription = null,
                    tint = TrailerMarketAccent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Purchased trailers deliver straight to Company Storage for hitching in Heavy Garage.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("trailer_catalog_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "trailer_market_sec") {
                AssetSectionHeader(
                    title = "EAST FREIGHT TRAILER LOT (${visibleListings.size})",
                    hint = "Delivers to Company Storage",
                )
            }
            items(
                items = visibleListings,
                key = { it.id },
            ) { item ->
                TrailerListingRow(
                    listing = item,
                    capitalDollars = uiState.companyCapitalDollars,
                    onClick = { onOpenListing(item.id) },
                )
            }
        }
    }
}

@Composable
private fun TrailerListingRow(
    listing: TrailerDealershipListing,
    capitalDollars: Int,
    onClick: () -> Unit,
) {
    val canAfford = capitalDollars >= listing.priceDollars
    val priceFormatted = formatDealerCurrency(listing.priceDollars)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("trailer_listing_${listing.id}"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF12161E),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(98.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF191D2C), Color(0xFF0E131B)),
                        ),
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = listing.drawableRes),
                    contentDescription = listing.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = listing.livery.toColorFilter(),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ConditionBadge(listing.condition)
                    Text(
                        text = listing.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${listing.category} · ${listing.capacityLabel}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${listing.defaultCargoMode.rateBonusLabel} · DOT ${listing.dotDaysRemaining}d",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = TextKicker,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (canAfford) Color(0xFF13221A) else Color(0xFF1E1914),
                        border = BorderStroke(
                            1.dp,
                            if (canAfford) Color(0xFF17B26A).copy(alpha = 0.5f) else HighwayGold.copy(alpha = 0.4f),
                        ),
                    ) {
                        Text(
                            text = priceFormatted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = if (canAfford) Color(0xFF4ADE80) else HighwayGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Inspect trailer listing",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TrailerDetailView(
    uiState: TrailerMarketUiState,
    listing: TrailerDealershipListing,
    onBack: () -> Unit,
    onPurchase: () -> Unit,
    onDismissNotice: () -> Unit,
) {
    val canAfford = uiState.companyCapitalDollars >= listing.priceDollars
    val priceFormatted = formatDealerCurrency(listing.priceDollars)
    val balanceAfter = uiState.companyCapitalDollars - listing.priceDollars
    val nextUnitCode = "TRL-${(uiState.ownedTrailerCount + 1).toString().padStart(2, '0')}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("trailer_market_detail_screen"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .testTag("trailer_detail_back_button"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = PillSurface,
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to trailer catalog",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ConditionBadge(listing.condition)
                    Text(
                        text = listing.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = listing.subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            CapitalBadgePill(amountDollars = uiState.companyCapitalDollars)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trailer_market_hero_bay"),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF12161E),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1B1C2D), Color(0xFF12161E), Color(0xFF0E1218)),
                            ),
                        )
                        .drawBehind {
                            val floorY = size.height - 16.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        TrailerMarketAccent.copy(alpha = 0.14f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.35f),
                                    radius = size.width * 0.48f,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.35f),
                                radius = size.width * 0.48f,
                            )
                            drawLine(
                                color = Color(0xFF2B3544),
                                start = Offset(10.dp.toPx(), floorY),
                                end = Offset(size.width - 10.dp.toPx(), floorY),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                        },
                ) {
                    val maxImgW = minOf(maxWidth * 0.82f, 290.dp)
                    val imgH = minOf(88.dp, maxImgW / listing.aspectRatio)
                    val imgW = imgH * listing.aspectRatio
                    Image(
                        painter = painterResource(id = listing.drawableRes),
                        contentDescription = listing.name,
                        contentScale = ContentScale.Fit,
                        colorFilter = listing.livery.toColorFilter(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .size(width = imgW, height = imgH),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DealerKpiTile("CAPACITY", listing.capacityLabel, ElectricCyan, Modifier.weight(1f))
                    DealerKpiTile("BONUS", listing.defaultCargoMode.rateBonusLabel, Color(0xFF4ADE80), Modifier.weight(1f))
                    DealerKpiTile("COND.", "${listing.overallCondition}%", conditionColor(listing.overallCondition), Modifier.weight(1f))
                    DealerKpiTile("DOT INSP.", "${listing.dotDaysRemaining}d", HighwayGold, Modifier.weight(1f))
                }
            }
        }

        if (uiState.purchaseNotice != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusNoticeBanner(
                message = uiState.purchaseNotice,
                onDismiss = onDismissNotice,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(
            title = "Pre-Purchase Trailer Inspection",
            subtitle = "Verified structure, seals, brakes, and tires prior to yard staging.",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HealthGaugeRow("Body / Tank Seal & Valves", listing.bodyHealth)
                HealthGaugeRow("Tandem Axles & Brakes", listing.axleBrakeHealth)
                HealthGaugeRow("Trailer Tires", listing.tireHealth)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(
            title = "Tractor Pairing & Aerodynamics",
            subtitle = listing.bodyType.pairingHint,
        ) {
            LedgerSpecRow("Body Category", listing.bodyType.displayCategory)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow(
                "Hitch Aero & Load Drag",
                "-${String.format(Locale.US, "%.2f", listing.bodyType.mpgDragPenalty)} MPG est.",
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsGroupCard(title = "Delivery & Storage Breakdown") {
            LedgerSpecRow("Assigned Trailer ID", nextUnitCode)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Delivery Target", "Company Storage")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Finish / Spec", listing.livery.label)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Default Cargo Config", listing.defaultCargoMode.title)
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Empty Tare Weight", "${NumberFormat.getIntegerInstance(Locale.US).format(listing.tareWeightLbs)} lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Max Payload", "${NumberFormat.getIntegerInstance(Locale.US).format(listing.maxPayloadLbs)} lbs")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow("Daily Yard Overhead", "$${listing.dailyOverheadDollars}/day")
            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
            LedgerSpecRow(
                "Capital After Purchase",
                if (canAfford) formatDealerCurrency(balanceAfter) else "Insufficient funds",
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onPurchase,
            enabled = canAfford,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("trailer_buy_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TrailerMarketAccent,
                contentColor = Color.White,
                disabledContainerColor = PillSurface,
                disabledContentColor = TextSecondary,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warehouse,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (canAfford) {
                    "Acquire $nextUnitCode · $priceFormatted"
                } else {
                    "Need ${formatDealerCurrency(listing.priceDollars - uiState.companyCapitalDollars)} More Capital"
                },
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
    }
}

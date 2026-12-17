package com.example.ui.fuel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.garage.AssetSectionHeader
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.GarageUiState
import com.example.ui.garage.LedgerSpecRow
import com.example.ui.garage.SettingsGroupCard
import com.example.ui.garage.StatusNoticeBanner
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
import kotlin.math.roundToInt

@Composable
fun FuelTerminalScreen(
    uiState: GarageUiState,
    onOrderFuel: (dieselGallons: Int, oilQuarts: Int) -> Unit,
    onRefreshMarketQuote: () -> Unit,
    onOpenHqFuelStorage: () -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    val storage = uiState.fuelStorage
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)
    val maxDieselHeadroom = storage.dieselHeadroomGal.roundToInt().coerceAtLeast(0)
    val maxOilHeadroom = storage.oilHeadroomQuarts.roundToInt().coerceAtLeast(0)

    var selectedDieselGal by remember(maxDieselHeadroom) {
        mutableIntStateOf(minOf(1_000, maxDieselHeadroom))
    }
    var selectedOilQt by remember(maxOilHeadroom) {
        mutableIntStateOf(minOf(48, maxOilHeadroom))
    }

    val clampedDiesel = selectedDieselGal.coerceIn(0, maxDieselHeadroom)
    val clampedOil = selectedOilQt.coerceIn(0, maxOilHeadroom)
    val quote = calculateFuelTerminalOrderQuote(
        dieselGallons = clampedDiesel,
        oilQuarts = clampedOil,
        storage = storage,
    )
    val affordable = uiState.companyCapitalDollars >= quote.totalCostDollars

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("fuel_terminal_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF1A1412), NightBase, Color(0xFF07090D)),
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

                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF6820).copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = null,
                            tint = Color(0xFFFB923C),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.fuel_terminal_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "East Interchange · Wholesale Bulk Rack",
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
                            .testTag("fuel_terminal_exit_button"),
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
                                    contentDescription = stringResource(id = R.string.cd_exit_fuel_terminal),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                if (uiState.statusNotice != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusNoticeBanner(
                        message = uiState.statusNotice,
                        onDismiss = onDismissNotice,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 1. Live Rack Spot Price Board
                    item(key = "rack_spot_board") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF12161E),
                            border = BorderStroke(1.dp, Color(0xFFEF6820).copy(alpha = 0.45f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "TODAY'S TERMINAL RACK QUOTES",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 0.8.sp,
                                            ),
                                            color = Color(0xFFFB923C),
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Deliveries pump directly into your HQ Storage Tank",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                            color = TextSecondary,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onRefreshMarketQuote,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("terminal_refresh_quote_button"),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh wholesale spot price",
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Quote",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RackSpotTile(
                                        title = "ULSD #2 DIESEL",
                                        spotPrice = "$${String.format(Locale.US, "%.2f", storage.dieselSpotPricePerGal)}/gal",
                                        retailNote = "vs $4.45 highway pump",
                                        accent = HighwayGold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    RackSpotTile(
                                        title = "15W-40 SYNTH OIL",
                                        spotPrice = "$${String.format(Locale.US, "%.2f", storage.oilSpotPricePerQt)}/qt",
                                        retailNote = "vs $8.90 shop quart",
                                        accent = Color(0xFF4ADE80),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // 2. HQ Tank Live Headroom & Capacity Gauge
                    item(key = "hq_headroom_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF12161E),
                            border = BorderStroke(1.dp, PillBorder),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "HQ Storage Headroom",
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${storage.dieselTankTier.label} · ${storage.oilTankTier.label}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                            color = TextSecondary,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenHqFuelStorage,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("open_hq_tank_from_terminal_button"),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, PillBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                    ) {
                                        Text(
                                            text = "HQ Tank",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Diesel: ${numFmt.format(storage.dieselGallons.roundToInt())} / ${numFmt.format(storage.dieselCapacityGal)} gal",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "Room: ${numFmt.format(maxDieselHeadroom)} gal",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        color = HighwayGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (storage.dieselGallons / storage.dieselCapacityGal.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = HighwayGold,
                                    trackColor = Color(0xFF1D2430),
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Oil: ${numFmt.format(storage.oilQuarts.roundToInt())} / ${numFmt.format(storage.oilCapacityQuarts)} qt",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "Room: ${numFmt.format(maxOilHeadroom)} qt",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        color = Color(0xFF4ADE80),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (storage.oilQuarts / storage.oilCapacityQuarts.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = Color(0xFF4ADE80),
                                    trackColor = Color(0xFF1D2430),
                                )
                            }
                        }
                    }

                    // 3. Diesel + Oil Bulk Order Builder
                    item(key = "order_builder") {
                        SettingsGroupCard(
                            title = "Build Bulk Delivery Order",
                            subtitle = "1,500+ gal unlocks -4% Bulk Rack · 4,000+ gal unlocks -9% Free Tanker Drop",
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Diesel Order Quantity",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${numFmt.format(clampedDiesel)} gal",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                    color = HighwayGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("terminal_selected_diesel_text"),
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                QuantityChip(
                                    label = "+250g",
                                    tag = "terminal_diesel_add_250",
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedDieselGal = (clampedDiesel + 250).coerceAtMost(maxDieselHeadroom) },
                                )
                                QuantityChip(
                                    label = "+500g",
                                    tag = "terminal_diesel_add_500",
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedDieselGal = (clampedDiesel + 500).coerceAtMost(maxDieselHeadroom) },
                                )
                                QuantityChip(
                                    label = "+1,500g",
                                    tag = "terminal_diesel_add_1500",
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedDieselGal = (clampedDiesel + 1500).coerceAtMost(maxDieselHeadroom) },
                                )
                                QuantityChip(
                                    label = "Fill",
                                    tag = "terminal_diesel_fill",
                                    modifier = Modifier.weight(0.9f),
                                    accent = HighwayGold,
                                    onClick = { selectedDieselGal = maxDieselHeadroom },
                                )
                                QuantityChip(
                                    label = "0",
                                    tag = "terminal_diesel_clear",
                                    modifier = Modifier.weight(0.65f),
                                    onClick = { selectedDieselGal = 0 },
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "15W-40 Engine Oil Order",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${numFmt.format(clampedOil)} qt",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                    color = Color(0xFF4ADE80),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("terminal_selected_oil_text"),
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                QuantityChip(
                                    label = "+24qt",
                                    tag = "terminal_oil_add_24",
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedOilQt = (clampedOil + 24).coerceAtMost(maxOilHeadroom) },
                                )
                                QuantityChip(
                                    label = "+60qt",
                                    tag = "terminal_oil_add_60",
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedOilQt = (clampedOil + 60).coerceAtMost(maxOilHeadroom) },
                                )
                                QuantityChip(
                                    label = "Fill Oil",
                                    tag = "terminal_oil_fill",
                                    modifier = Modifier.weight(1f),
                                    accent = Color(0xFF4ADE80),
                                    onClick = { selectedOilQt = maxOilHeadroom },
                                )
                                QuantityChip(
                                    label = "0",
                                    tag = "terminal_oil_clear",
                                    modifier = Modifier.weight(0.65f),
                                    onClick = { selectedOilQt = 0 },
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = PillBorder.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))

                            LedgerSpecRow("Pricing Tier", quote.tierLabel)
                            LedgerSpecRow(
                                "Diesel ($${String.format(Locale.US, "%.2f", quote.unitDieselPrice)}/gal)",
                                "$${numFmt.format(quote.dieselSubtotalDollars)}",
                            )
                            LedgerSpecRow(
                                "15W-40 Oil ($${String.format(Locale.US, "%.2f", quote.unitOilPrice)}/qt)",
                                "$${numFmt.format(quote.oilSubtotalDollars)}",
                            )
                            LedgerSpecRow(
                                "Tanker Delivery Fee",
                                if (quote.deliveryFeeDollars == 0 && (clampedDiesel > 0 || clampedOil > 0)) "FREE" else "$${quote.deliveryFeeDollars}",
                            )
                            LedgerSpecRow("Savings vs Highway Retail", "+$${numFmt.format(quote.savingsVsRetailDollars)}")

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { onOrderFuel(clampedDiesel, clampedOil) },
                                enabled = quote.canFitInTank && quote.totalCostDollars > 0 && affordable,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("terminal_order_submit_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFEF6820),
                                    contentColor = NightBase,
                                    disabledContainerColor = PillSurface,
                                    disabledContentColor = TextSecondary,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        !quote.canFitInTank -> "Select Volume (or Tank Full)"
                                        !affordable -> "Need $${numFmt.format(quote.totalCostDollars)} Capital"
                                        else -> "Deliver to HQ Tank · $${numFmt.format(quote.totalCostDollars)}"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // 4. Recent Bulk Deliveries Log
                    if (storage.recentOrders.isNotEmpty()) {
                        item(key = "recent_orders_header") {
                            AssetSectionHeader(
                                title = "RECENT TANKER DELIVERIES",
                                hint = "${storage.recentOrders.size} logged",
                            )
                        }
                        items(items = storage.recentOrders, key = { it.id }) { rec ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF12161E),
                                border = BorderStroke(1.dp, PillBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${numFmt.format(rec.dieselGallons)} gal Diesel · ${numFmt.format(rec.oilQuarts)} qt Oil",
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "${rec.tierLabel} · $${String.format(Locale.US, "%.2f", rec.effectiveDieselUnitPrice)}/gal",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                                            color = TextSecondary,
                                        )
                                    }
                                    Text(
                                        text = "-$${numFmt.format(rec.totalPaidDollars)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = HighwayGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RackSpotTile(
    title: String,
    spotPrice: String,
    retailNote: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, PillBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 0.6.sp),
                color = TextKicker,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = spotPrice,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                color = accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = retailNote,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun QuantityChip(
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    accent: Color = ElectricCyan,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0E131B),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

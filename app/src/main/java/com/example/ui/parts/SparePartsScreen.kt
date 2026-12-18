package com.example.ui.parts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.GarageUiState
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

private val EmeraldSignal = Color(0xFF34D399)
private val PartsOrange = Color(0xFFF79009)

@Composable
fun SparePartsScreen(
    uiState: GarageUiState,
    onBuyKit: (kitId: String, quantity: Int) -> Unit,
    onInstallOnTruck: (kitId: String, truckId: String) -> Unit,
    onInstallOnTrailer: (kitId: String, trailerId: String) -> Unit,
    onDismissNotice: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val moneyFmt = NumberFormat.getNumberInstance(Locale.US)
    val totalStockCount = uiState.sparePartsInventory.values.sum()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightBase, Color(0xFF0A0F1A))))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("spare_parts_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to city map",
                        tint = TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COMMERCIAL SPARE PARTS DEPOT",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Wholesale OEM kits · 28–32% cheaper than Workshop labor",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextKicker,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PillSurface,
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "$${moneyFmt.format(uiState.companyCapitalDollars)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSignal,
                        )
                        Text(
                            text = "$totalStockCount kits stocked",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    }
                }
            }

            if (uiState.statusNotice != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    onClick = onDismissNotice,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.statusNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = PillSurface,
                contentColor = HighwayGold,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("parts_tab_wholesale"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buy Wholesale Kits")
                        }
                    },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("parts_tab_install"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Install On Fleet ($totalStockCount)")
                        }
                    },
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(SparePartKit.entries, key = { it.id }) { kit ->
                        val inStock = uiState.sparePartsInventory[kit.id] ?: 0
                        WholesaleKitCard(
                            kit = kit,
                            inStock = inStock,
                            companyCapitalDollars = uiState.companyCapitalDollars,
                            moneyFmt = moneyFmt,
                            onBuyOne = { onBuyKit(kit.id, 1) },
                            onBuyBundle = { onBuyKit(kit.id, 3) },
                        )
                    }
                }
            } else {
                val stockedKits = SparePartKit.entries.filter { (uiState.sparePartsInventory[it.id] ?: 0) > 0 }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (stockedKits.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = PillSurface,
                                border = BorderStroke(1.dp, PillBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = HighwayGold,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Depot Shelves Empty",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Buy wholesale spare part kits in the catalog tab first, then install them onto worn trucks and trailers with $0 workshop labor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = { selectedTab = 0 },
                                        colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                                    ) {
                                        Text("Browse Wholesale Catalog", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(stockedKits, key = { it.id }) { kit ->
                            InstallKitCard(
                                kit = kit,
                                inStock = uiState.sparePartsInventory[kit.id] ?: 0,
                                trucks = uiState.trucks,
                                trailers = uiState.trailers,
                                onInstallOnTruck = { truckId -> onInstallOnTruck(kit.id, truckId) },
                                onInstallOnTrailer = { trailerId -> onInstallOnTrailer(kit.id, trailerId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WholesaleKitCard(
    kit: SparePartKit,
    inStock: Int,
    companyCapitalDollars: Int,
    moneyFmt: NumberFormat,
    onBuyOne: () -> Unit,
    onBuyBundle: () -> Unit,
) {
    val savingsPct = (((kit.workshopRetailEstimateDollars - kit.wholesalePriceDollars).toFloat() /
        kit.workshopRetailEstimateDollars.toFloat()) * 100f).toInt()
    val bundlePrice = kit.wholesalePriceDollars * 3

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = PillSurface,
        border = BorderStroke(1.dp, if (inStock > 0) ElectricCyan.copy(alpha = 0.45f) else PillBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kit.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = kit.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (inStock > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElectricCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "STOCK: $inStock",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wholesale: $${moneyFmt.format(kit.wholesalePriceDollars)} (Save ~$savingsPct% vs bay)",
                        style = MaterialTheme.typography.labelMedium,
                        color = HighwayGold,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (kit.targetTrailerPart != null) {
                            "Fits: ${kit.targetTruckPart.label} & ${kit.targetTrailerPart.label}"
                        } else {
                            "Fits: ${kit.targetTruckPart.label}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextKicker,
                    )
                }
                OutlinedButton(
                    onClick = onBuyOne,
                    enabled = companyCapitalDollars >= kit.wholesalePriceDollars,
                    modifier = Modifier.testTag("buy_kit_1_${kit.id}"),
                    border = BorderStroke(1.dp, HighwayGold),
                ) {
                    Text("Buy x1", color = HighwayGold, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onBuyBundle,
                    enabled = companyCapitalDollars >= bundlePrice,
                    modifier = Modifier.testTag("buy_kit_3_${kit.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = PartsOrange, contentColor = Color.White),
                ) {
                    Text("x3 ($${moneyFmt.format(bundlePrice)})", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InstallKitCard(
    kit: SparePartKit,
    inStock: Int,
    trucks: List<GarageTruck>,
    trailers: List<GarageTrailer>,
    onInstallOnTruck: (String) -> Unit,
    onInstallOnTrailer: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = PillSurface,
        border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kit.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Restores +${kit.restorePercent}% · $inStock kit(s) ready for field install",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSignal,
                    )
                }
            }

            trucks.forEach { truck ->
                val health = truck.partHealth(kit.targetTruckPart)
                val needsWork = health < 100
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalShipping,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${truck.unitCode} · ${truck.name}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Text(
                            text = "${kit.targetTruckPart.label}: $health%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (health < 75) PartsOrange else TextSecondary,
                        )
                    }
                    Button(
                        onClick = { onInstallOnTruck(truck.id) },
                        enabled = needsWork,
                        modifier = Modifier.testTag("install_${kit.id}_${truck.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSignal,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Text(if (needsWork) "Install +${kit.restorePercent}%" else "100%", fontWeight = FontWeight.Bold)
                    }
                }
            }

            val trailerPart = kit.targetTrailerPart
            if (trailerPart != null) {
                trailers.forEach { trailer ->
                    val health = trailer.partHealth(trailerPart)
                    val needsWork = health < 100
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = HighwayGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${trailer.unitCode} · ${trailer.name}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${trailerPart.label}: $health%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (health < 75) PartsOrange else TextSecondary,
                            )
                        }
                        Button(
                            onClick = { onInstallOnTrailer(trailer.id) },
                            enabled = needsWork,
                            modifier = Modifier.testTag("install_${kit.id}_${trailer.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HighwayGold,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Text(if (needsWork) "Install +${kit.restorePercent}%" else "100%", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

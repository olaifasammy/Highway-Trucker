package com.example.ui.garage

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HighwayGold
import com.example.ui.theme.NightBase
import com.example.ui.theme.PillBorder
import com.example.ui.theme.PillSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val StoragePurple = Color(0xFF8B7CFA)

@Composable
fun StorageScreen(
    uiState: GarageUiState,
    onSelectFilter: (StorageTrailerFilter) -> Unit,
    onOpenTrailer: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onSelectTrailerTab: (TrailerDetailTab) -> Unit,
    onSetTrailerTruck: (String, String?) -> Unit,
    onSetTrailerCargoMode: (String, TrailerCargoMode) -> Unit,
    onSetTrailerTireRule: (String, TrailerTireRule) -> Unit,
    onToggleTrailerAutoPool: (String) -> Unit,
    onServiceAndInspectTrailer: (String) -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTrailer = uiState.selectedTrailerDetail

    BackHandler {
        if (selectedTrailer != null) {
            onCloseDetail()
        } else {
            onExit()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("storage_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF131324),
                            NightBase,
                            Color(0xFF07090D),
                        ),
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = selectedTrailer,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(animationSpec = tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { -it / 6 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { it / 5 } + fadeOut(tween(180)))
                    }
                },
                label = "storage_trailer_master_detail",
            ) { currentTrailer ->
                if (currentTrailer == null) {
                    StorageListView(
                        uiState = uiState,
                        onSelectFilter = onSelectFilter,
                        onOpenTrailer = onOpenTrailer,
                        onExit = onExit,
                    )
                } else {
                    TrailerDetailSettingsView(
                        uiState = uiState,
                        trailer = currentTrailer,
                        onBackToList = onCloseDetail,
                        onSelectTrailerTab = onSelectTrailerTab,
                        onSetTrailerTruck = onSetTrailerTruck,
                        onSetTrailerCargoMode = onSetTrailerCargoMode,
                        onSetTrailerTireRule = onSetTrailerTireRule,
                        onToggleTrailerAutoPool = onToggleTrailerAutoPool,
                        onServiceAndInspectTrailer = onServiceAndInspectTrailer,
                        onDismissNotice = onDismissNotice,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageListView(
    uiState: GarageUiState,
    onSelectFilter: (StorageTrailerFilter) -> Unit,
    onOpenTrailer: (String) -> Unit,
    onExit: () -> Unit,
) {
    val inStorageCount = uiState.trailersInStorageCount
    val deployedCount = uiState.trailers.size - inStorageCount

    val visibleTrailers = when (uiState.storageFilter) {
        StorageTrailerFilter.ALL -> uiState.trailers
        StorageTrailerFilter.IN_STORAGE -> uiState.trailers.filter { uiState.ownerTruckOf(it.id) == null }
        StorageTrailerFilter.DEPLOYED -> uiState.trailers.filter { uiState.ownerTruckOf(it.id) != null }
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
                    .background(StoragePurple.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warehouse,
                    contentDescription = null,
                    tint = StoragePurple,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.storage_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "$inStorageCount Staged · $deployedCount Deployed · ${uiState.avgTrailerCondition}% Avg Cond",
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
                    .testTag("storage_exit_button"),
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
                            contentDescription = stringResource(id = R.string.cd_exit_storage),
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPillChip(
                label = "All (${uiState.trailers.size})",
                selected = uiState.storageFilter == StorageTrailerFilter.ALL,
                tag = "storage_filter_all",
                onClick = { onSelectFilter(StorageTrailerFilter.ALL) },
            )
            FilterPillChip(
                label = "In Storage ($inStorageCount)",
                selected = uiState.storageFilter == StorageTrailerFilter.IN_STORAGE,
                tag = "storage_filter_in_storage",
                onClick = { onSelectFilter(StorageTrailerFilter.IN_STORAGE) },
            )
            FilterPillChip(
                label = "Pulled ($deployedCount)",
                selected = uiState.storageFilter == StorageTrailerFilter.DEPLOYED,
                tag = "storage_filter_deployed",
                onClick = { onSelectFilter(StorageTrailerFilter.DEPLOYED) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("storage_trailers_list"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "section_storage_trailers") {
                AssetSectionHeader(
                    title = stringResource(id = R.string.storage_owned_trailers),
                    hint = stringResource(id = R.string.storage_list_hint),
                )
            }

            items(
                items = visibleTrailers,
                key = { "storage_trailer_${it.id}" },
            ) { trailer ->
                StorageTrailerListRow(
                    trailer = trailer,
                    ownerTruck = uiState.ownerTruckOf(trailer.id),
                    onClick = { onOpenTrailer(trailer.id) },
                )
            }
        }
    }
}

@Composable
private fun StorageTrailerListRow(
    trailer: GarageTrailer,
    ownerTruck: GarageTruck?,
    onClick: () -> Unit,
) {
    val condColor = conditionColor(trailer.overallCondition)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("storage_trailer_${trailer.id}"),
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
                            colors = listOf(Color(0xFF18202D), Color(0xFF0E131B)),
                        ),
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = trailer.drawableRes),
                    contentDescription = trailer.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = trailer.livery.toColorFilter(),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UnitCodeChip(code = trailer.unitCode, accent = trailer.accentColor)
                    Text(
                        text = trailer.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${trailer.cargoMode.title} · ${trailer.capacityLabel}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MicroStatusPill(
                        text = if (ownerTruck != null) {
                            "Pulled by ${ownerTruck.unitCode}"
                        } else {
                            "Staged in Storage"
                        },
                        accent = ownerTruck?.accentColor ?: StoragePurple,
                        icon = if (ownerTruck != null) Icons.Rounded.Link else Icons.Rounded.Warehouse,
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (trailer.dotDaysRemaining <= 21) HighwayGold else Color(0xFF17B26A),
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "DOT ${trailer.dotDaysRemaining}d",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (trailer.dotDaysRemaining <= 21) HighwayGold else TextSecondary,
                        )
                    }

                    Text(
                        text = "${trailer.overallCondition}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = condColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(id = R.string.cd_open_asset_settings),
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

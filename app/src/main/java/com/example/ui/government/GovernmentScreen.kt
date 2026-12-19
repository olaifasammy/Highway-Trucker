package com.example.ui.government

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CityPermitType
import com.example.data.OperatingAuthorityTier
import com.example.data.ZoningPermitType
import com.example.ui.garage.CapitalBadgePill
import com.example.ui.garage.FilterPillChip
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
private val CrimsonRed = Color(0xFFF97066)

@Composable
fun GovernmentScreen(
    uiState: GovernmentUiState,
    onSelectTab: (GovernmentTab) -> Unit,
    onUpgradeAuthority: (OperatingAuthorityTier) -> Unit,
    onPurchasePermit: (CityPermitType) -> Unit,
    onPurchaseZoning: (ZoningPermitType) -> Unit,
    onPayTaxes: () -> Unit,
    onRequestComplianceAudit: () -> Unit,
    onClaimTender: (DynamicMunicipalTender) -> Unit,
    onRefreshTenders: () -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("government_screen"),
        color = NightBase,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GovernmentHeader(
                companyName = uiState.companyName,
                day = uiState.companyDay,
                capitalDollars = uiState.companyCapitalDollars,
                onExit = onExit,
            )

            GovernmentTabRow(
                selectedTab = uiState.selectedTab,
                onSelectTab = onSelectTab,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                when (uiState.selectedTab) {
                    GovernmentTab.AUTHORITY -> AuthorityAndPermitsTab(
                        uiState = uiState,
                        onUpgradeAuthority = onUpgradeAuthority,
                        onPurchasePermit = onPurchasePermit,
                    )

                    GovernmentTab.COMPLIANCE -> ComplianceAndTaxesTab(
                        uiState = uiState,
                        onPayTaxes = onPayTaxes,
                        onRequestComplianceAudit = onRequestComplianceAudit,
                    )

                    GovernmentTab.ZONING -> ZoningAndTendersTab(
                        uiState = uiState,
                        onPurchaseZoning = onPurchaseZoning,
                        onClaimTender = onClaimTender,
                        onRefreshTenders = onRefreshTenders,
                    )
                }
            }
        }

        uiState.statusNotice?.let { notice ->
            StatusNoticeOverlay(
                message = notice,
                onDismiss = onDismissNotice,
            )
        }
    }
}

@Composable
private fun GovernmentHeader(
    companyName: String,
    day: Int,
    capitalDollars: Int,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B2230), NightBase)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF252C3A))
                    .clickable { onExit() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Exit Government Dept",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DEPT. OF TRANSPORT",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Federal Compliance & Authority",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            CapitalBadgePill(amountDollars = capitalDollars)
        }
    }
}

@Composable
private fun GovernmentTabRow(
    selectedTab: GovernmentTab,
    onSelectTab: (GovernmentTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GovernmentTab.entries.forEach { tab ->
            FilterPillChip(
                label = tab.title,
                selected = selectedTab == tab,
                tag = "gov_${tab.name}",
                onClick = { onSelectTab(tab) },
            )
        }
    }
}

@Composable
private fun AuthorityAndPermitsTab(
    uiState: GovernmentUiState,
    onUpgradeAuthority: (OperatingAuthorityTier) -> Unit,
    onPurchasePermit: (CityPermitType) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("government_authority_list"),
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "authority_header") {
            SectionTitle(
                title = "OPERATING AUTHORITY (MC / DOT)",
                subtitle = "Upgrade your carrier status to unlock interstate and bonded freight",
            )
        }

        items(items = OperatingAuthorityTier.entries, key = { "auth_${it.name}" }) { tier ->
            val unlocked = tier.level <= uiState.authorityTier.level
            val isNext = tier.level == uiState.authorityTier.level + 1

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_tier_${tier.name.lowercase(Locale.US)}"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        tier == uiState.authorityTier -> ElectricCyan.copy(alpha = 0.65f)
                        unlocked -> EmeraldGreen.copy(alpha = 0.4f)
                        isNext -> HighwayGold.copy(alpha = 0.45f)
                        else -> PillBorder
                    },
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusChip(
                            text = tier.code,
                            color = if (unlocked) EmeraldGreen else HighwayGold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        if (unlocked) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(18.dp),
                            )
                        } else if (!isNext) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = TextKicker,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = tier.description,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = tier.perkSummary,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = ElectricCyan,
                            fontWeight = FontWeight.SemiBold,
                        )

                        if (isNext) {
                            Button(
                                onClick = { onUpgradeAuthority(tier) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HighwayGold,
                                    contentColor = Color(0xFF111418),
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("upgrade_authority_${tier.name.lowercase(Locale.US)}"),
                            ) {
                                Text(
                                    text = "File ${formatCurrency(tier.unlockCostDollars)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                )
                            }
                        } else if (unlocked) {
                            Text(
                                text = if (tier == uiState.authorityTier) "Active Tier" else "Cleared",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = EmeraldGreen,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item(key = "permits_header") {
            Spacer(modifier = Modifier.height(4.dp))
            SectionTitle(
                title = "SPECIALIZED CARGO PERMITS",
                subtitle = "Required endorsements for hazmat, heavy-haul, reefer & port runs",
            )
        }

        items(items = CityPermitType.entries, key = { "permit_${it.id}" }) { permit ->
            val owned = permit in uiState.unlockedPermits
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("city_permit_${permit.id}"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (owned) EmeraldGreen.copy(alpha = 0.45f) else PillBorder,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusChip(
                                text = permit.code,
                                color = if (owned) EmeraldGreen else ElectricCyan,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = permit.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = permit.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Unlocks: ${permit.unlocksLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = ElectricCyan,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (owned) {
                        StatusChip(text = "ACTIVE", color = EmeraldGreen)
                    } else {
                        Button(
                            onClick = { onPurchasePermit(permit) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF0A0D13),
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("buy_permit_${permit.id}"),
                        ) {
                            Text(
                                text = formatCurrency(permit.feeDollars),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplianceAndTaxesTab(
    uiState: GovernmentUiState,
    onPayTaxes: () -> Unit,
    onRequestComplianceAudit: () -> Unit,
) {
    val safetyColor = when (uiState.safetyStatus) {
        SafetyRatingStatus.SATISFACTORY -> EmeraldGreen
        SafetyRatingStatus.CONDITIONAL -> HighwayGold
        SafetyRatingStatus.UNSATISFACTORY -> CrimsonRed
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("government_compliance_list"),
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "csa_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("government_safety_card"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, safetyColor.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = safetyColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DOT / CSA Safety Rating",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Calculated from fleet condition, trailer DOT dates & audit seal",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "${uiState.safetyScore}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            color = safetyColor,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusChip(text = uiState.safetyStatus.label, color = safetyColor)
                        StatusChip(
                            text = "DOT Alerts: ${uiState.expiredDotTrailers}",
                            color = if (uiState.expiredDotTrailers > 0) HighwayGold else EmeraldGreen,
                        )
                        StatusChip(
                            text = "Worn Units: ${uiState.lowConditionUnits}",
                            color = if (uiState.lowConditionUnits > 0) CrimsonRed else EmeraldGreen,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (uiState.auditVerified) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "External DOT Compliance Audit Seal Active (+6% Safety Boost)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = EmeraldGreen,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRequestComplianceAudit,
                            border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("government_audit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = HighwayGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Request External Audit ($1,200)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = HighwayGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item(key = "tax_header") {
            Spacer(modifier = Modifier.height(8.dp))
            SectionTitle(
                title = "IFTA & HIGHWAY USE TAXES",
                subtitle = "Monthly road tax and property levies for heavy carriers",
            )
        }

        item(key = "tax_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("government_tax_card"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "TOTAL TAXES DUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = formatCurrency(uiState.taxBreakdown.totalDueDollars),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.taxBreakdown.totalDueDollars > 0) CrimsonRed else EmeraldGreen,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TaxDetailRow("IFTA Fuel Tax (Est. Usage)", uiState.taxBreakdown.iftaFuelTaxDollars)
                    TaxDetailRow("Highway Mileage Levy (Weight-Dist)", uiState.taxBreakdown.highwayMileageTaxDollars)
                    TaxDetailRow("Yard Property Tax", uiState.taxBreakdown.yardPropertyTaxDollars)

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onPayTaxes,
                        enabled = uiState.taxBreakdown.totalDueDollars > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF0A0D13),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "Settle Tax Account", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoningAndTendersTab(
    uiState: GovernmentUiState,
    onPurchaseZoning: (ZoningPermitType) -> Unit,
    onClaimTender: (DynamicMunicipalTender) -> Unit,
    onRefreshTenders: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("government_zoning_list"),
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "tenders_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MUNICIPAL CONTRACTS (RFPs)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    )
                    Text(
                        text = "Dynamic RFPs — queued for Dispatch (no instant payout)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                    )
                }
                OutlinedButton(
                    onClick = onRefreshTenders,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("government_refresh_tenders"),
                ) {
                    Text(
                        text = "New RFPs",
                        color = ElectricCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        items(items = uiState.dynamicTenders, key = { "tender_${it.id}" }) { tender ->
            val claimed = tender.id in uiState.claimedTenders
            val hasPermit = tender.requiredPermit == null || tender.requiredPermit in uiState.unlockedPermits
            val meetsSafety = uiState.safetyScore >= tender.minSafetyScore
            val eligible = !claimed && hasPermit && meetsSafety
            var expanded by rememberSaveable(tender.id) { mutableStateOf(false) }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .testTag("government_tender_${tender.id}"),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(
                    1.dp,
                    when {
                        claimed -> EmeraldGreen.copy(alpha = 0.4f)
                        expanded -> ElectricCyan.copy(alpha = 0.6f)
                        eligible -> ElectricCyan.copy(alpha = 0.45f)
                        else -> PillBorder
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(11.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (claimed) Icons.Rounded.AssignmentTurnedIn else Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = if (claimed) EmeraldGreen else ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tender.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${tender.department} · ${tender.distanceMiles} mi · CSA ${tender.minSafetyScore}%+",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextKicker,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatCurrency(tender.rewardDollars),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                            color = HighwayGold,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (claimed) {
                            StatusChip(text = "CLAIMED", color = EmeraldGreen)
                        } else {
                            Button(
                                onClick = { onClaimTender(tender) },
                                enabled = eligible,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HighwayGold,
                                    contentColor = Color(0xFF0A0D13),
                                    disabledContainerColor = Color(0xFF252C3A),
                                    disabledContentColor = TextKicker,
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("claim_tender_${tender.id}"),
                            ) {
                                Text(text = "Claim RFP", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    AnimatedVisibility(visible = expanded) {
                        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = PillBorder)
                            Text(
                                text = tender.cargoSummary,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = TextSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusChip(
                                    text = "CSA ${tender.minSafetyScore}%+",
                                    color = if (meetsSafety) EmeraldGreen else CrimsonRed,
                                )
                                tender.requiredPermit?.let { req ->
                                    StatusChip(
                                        text = req.code,
                                        color = if (hasPermit) EmeraldGreen else HighwayGold,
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
private fun SectionTitle(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(bottom = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = ElectricCyan,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
            color = TextSecondary,
        )
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun TaxDetailRow(label: String, amount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextSecondary)
        Text(
            text = formatCurrency(amount),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun StatusNoticeOverlay(message: String, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onDismiss() },
        color = Color.Black.copy(alpha = 0.7f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .padding(20.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1B2230),
                border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = HighwayGold,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = HighwayGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(text = "Acknowledged", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatCurrency(amount: Int): String {
    return NumberFormat.getCurrencyInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }.format(amount)
}

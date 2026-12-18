package com.example.ui.bank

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveBankLoan
import com.example.data.BankDepositTier
import com.example.data.BankLoanProduct
import com.example.data.BankTransaction
import com.example.data.PartnerBank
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
fun BankScreen(
    uiState: BankUiState,
    onSelectBank: (PartnerBank) -> Unit,
    onSelectTab: (BankServiceTab) -> Unit,
    onApplyLoan: (BankLoanProduct) -> Unit,
    onPayInstallment: (ActiveBankLoan) -> Unit,
    onPayoffLoan: (ActiveBankLoan) -> Unit,
    onDeposit: (BankDepositTier) -> Unit,
    onDepositCustom: (Int) -> Unit,
    onWithdrawCustom: (Int) -> Unit,
    onWithdrawSavings: (Int) -> Unit,
    onCollectYield: () -> Unit,
    onDismissNotice: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("bank_screen"),
        color = NightBase,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A0D13), Color(0xFF101824), Color(0xFF0A0D13)),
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

                // Top Header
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
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = HighwayGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Financial Center",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Credit ${uiState.creditScore} (${uiState.creditTierLabel}) · Net ${formatCurrency(uiState.netWorthDollars)}",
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
                            .testTag("bank_exit_button"),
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
                                    contentDescription = "Exit Bank",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2 Real Banks inside this Financial House
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PartnerBank.entries.forEach { bank ->
                        val selected = uiState.selectedBank == bank
                        val bankAccent = if (bank == PartnerBank.METRO_COMMERCIAL) HighwayGold else ElectricCyan
                        val activeCount = uiState.activeLoans.count { it.bank == bank }
                        val bankSavings = when (bank) {
                            PartnerBank.METRO_COMMERCIAL -> uiState.metroSavingsDollars
                            PartnerBank.CONTINENTAL_TRUST -> uiState.continentalSavingsDollars
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectBank(bank) }
                                .testTag("bank_selector_${bank.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) bankAccent.copy(alpha = 0.14f) else Color(0xFF12161E),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) bankAccent else PillBorder,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = bank.charterCode,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = bankAccent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${bank.savingsApyPercent}% APY",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = EmeraldGreen,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = bank.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$activeCount/${bank.maxActiveLoans} Loans · ${formatCurrency(bankSavings)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = TextSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Compact Portfolio Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF12161E),
                    border = BorderStroke(1.dp, PillBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MetricMini("Credit Score", "${uiState.creditScore}", ElectricCyan)
                        MetricMini("Total Debt", formatCurrency(uiState.totalDebtDollars), if (uiState.totalDebtDollars > 0) HighwayGold else EmeraldGreen)
                        MetricMini("Treasury", formatCurrency(uiState.totalSavingsDollars), EmeraldGreen)
                        MetricMini("Fleet Value", formatCurrency(uiState.fleetAssetValueDollars), TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Notice Banner
                AnimatedVisibility(visible = uiState.statusNotice != null) {
                    uiState.statusNotice?.let { notice ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clickable(onClick = onDismissNotice)
                                .testTag("bank_notice"),
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Service Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BankServiceTab.entries.forEach { tab ->
                        FilterPillChip(
                            label = tab.title,
                            selected = uiState.selectedTab == tab,
                            tag = "bank_tab_${tab.name.lowercase(Locale.US)}",
                            onClick = { onSelectTab(tab) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (uiState.selectedTab) {
                    BankServiceTab.LOANS -> LoansTabContent(
                        uiState = uiState,
                        onApplyLoan = onApplyLoan,
                        onPayInstallment = onPayInstallment,
                        onPayoffLoan = onPayoffLoan,
                    )

                    BankServiceTab.TREASURY -> TreasuryTabContent(
                        uiState = uiState,
                        onDeposit = onDeposit,
                        onDepositCustom = onDepositCustom,
                        onWithdrawCustom = onWithdrawCustom,
                        onWithdrawSavings = onWithdrawSavings,
                        onCollectYield = onCollectYield,
                    )

                    BankServiceTab.LEDGER -> LedgerTabContent(
                        uiState = uiState,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoansTabContent(
    uiState: BankUiState,
    onApplyLoan: (BankLoanProduct) -> Unit,
    onPayInstallment: (ActiveBankLoan) -> Unit,
    onPayoffLoan: (ActiveBankLoan) -> Unit,
) {
    val activeBankLoans = uiState.selectedBankActiveLoans
    val bankProducts = uiState.selectedBankProducts

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("bank_loans_list"),
        contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (activeBankLoans.isNotEmpty()) {
            item(key = "active_loans_header") {
                Text(
                    text = "ACTIVE FACILITIES (${activeBankLoans.size}/${uiState.selectedBank.maxActiveLoans})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.8.sp),
                    color = TextKicker,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(items = activeBankLoans, key = { it.id }) { loan ->
                ActiveLoanCard(
                    loan = loan,
                    onPayInstallment = { onPayInstallment(loan) },
                    onPayoff = { onPayoffLoan(loan) },
                )
            }
        }

        item(key = "loan_products_header") {
            Text(
                text = "${uiState.selectedBank.title.uppercase(Locale.US)} · CREDIT PRODUCTS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.8.sp),
                color = TextKicker,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = uiState.selectedBank.tagline,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                color = TextSecondary,
            )
        }

        items(items = bankProducts, key = { it.id }) { product ->
            val meetsScore = uiState.creditScore >= product.minCreditScore
            val underLoanCap = activeBankLoans.size < uiState.selectedBank.maxActiveLoans
            val eligible = meetsScore && underLoanCap

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loan_product_${product.id}"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (eligible) HighwayGold.copy(alpha = 0.4f) else PillBorder,
                ),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (meetsScore) Icons.Rounded.CreditScore else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (meetsScore) HighwayGold else TextKicker,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = product.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = formatCurrency(product.principalDollars),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = EmeraldGreen,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = product.purpose,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = TextSecondary,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "${product.aprPercent}% APR · ${product.termDays}d · ${product.originationFeePercent}% Fee",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = ElectricCyan,
                            )
                            Text(
                                text = "Min Credit: ${product.minCreditScore}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = if (meetsScore) EmeraldGreen else CrimsonRed,
                            )
                        }

                        Button(
                            onClick = { onApplyLoan(product) },
                            enabled = eligible,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HighwayGold,
                                contentColor = Color(0xFF111418),
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("apply_loan_${product.id}"),
                        ) {
                            Text(
                                text = if (eligible) "Borrow" else if (!meetsScore) "Score ${product.minCreditScore}+" else "Max Loans",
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
private fun ActiveLoanCard(
    loan: ActiveBankLoan,
    onPayInstallment: () -> Unit,
    onPayoff: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_loan_${loan.id}"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF151B26),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loan.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${loan.aprPercent}% APR · ${loan.daysRemaining}d remaining · ${formatCurrency(loan.dailyInstallmentDollars)}/day",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(loan.remainingDollars),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                        color = HighwayGold,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Balance Due",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = TextKicker,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPayInstallment,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Pay ${formatCurrency(minOf(loan.dailyInstallmentDollars, loan.remainingDollars))}",
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                }
                Button(
                    onClick = onPayoff,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color(0xFF0A0D13),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Payoff (-4%)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun TreasuryTabContent(
    uiState: BankUiState,
    onDeposit: (BankDepositTier) -> Unit,
    onDepositCustom: (Int) -> Unit,
    onWithdrawCustom: (Int) -> Unit,
    onWithdrawSavings: (Int) -> Unit,
    onCollectYield: () -> Unit,
) {
    val bank = uiState.selectedBank
    val balance = uiState.selectedBankSavingsDollars
    var amountInput by remember { mutableStateOf("") }
    val parsedAmount = amountInput.toIntOrNull() ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("bank_treasury_list"),
        contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "treasury_summary") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bank_treasury_card"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${bank.title} Account",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Base Yield: ${bank.savingsApyPercent}% APY",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = EmeraldGreen,
                            )
                        }
                        Text(
                            text = formatCurrency(balance),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            amountInput = raw.filter { it.isDigit() }.take(8)
                        },
                        singleLine = true,
                        label = { Text("Amount ($)") },
                        placeholder = { Text("Enter any amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = PillBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = ElectricCyan,
                            unfocusedLabelColor = TextSecondary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_custom_amount_input"),
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (parsedAmount > 0) {
                                    onDepositCustom(parsedAmount)
                                    amountInput = ""
                                }
                            },
                            enabled = parsedAmount > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF0A0D13),
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bank_custom_deposit_button"),
                        ) {
                            Text(
                                text = "Deposit",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }

                        Button(
                            onClick = {
                                if (parsedAmount > 0) {
                                    onWithdrawCustom(parsedAmount)
                                    amountInput = ""
                                }
                            },
                            enabled = parsedAmount > 0 && balance > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HighwayGold,
                                contentColor = Color(0xFF111418),
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bank_custom_withdraw_button"),
                        ) {
                            Text(
                                text = "Withdraw",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCollectYield,
                            enabled = balance >= 500,
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bank_collect_yield_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Claim Dividend",
                                color = EmeraldGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                            )
                        }

                        OutlinedButton(
                            onClick = { onWithdrawSavings(balance) },
                            enabled = balance > 0,
                            border = BorderStroke(1.dp, HighwayGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bank_withdraw_button"),
                        ) {
                            Text(
                                text = "Withdraw All",
                                color = HighwayGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
        }

        items(items = BankDepositTier.entries, key = { it.id }) { tier ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_tier_${tier.id}"),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF12161E),
                border = BorderStroke(1.dp, PillBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = tier.description,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onDeposit(tier) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF0A0D13),
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("deposit_button_${tier.id}"),
                    ) {
                        Text(
                            text = "Deposit ${formatCurrency(tier.amountDollars)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerTabContent(
    uiState: BankUiState,
) {
    val txs = uiState.selectedBankTransactions
    if (txs.isEmpty()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bank_ledger_empty"),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF12161E),
            border = BorderStroke(1.dp, PillBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = TextKicker,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "No transactions recorded at ${uiState.selectedBank.title} yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = TextSecondary,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("bank_ledger_list"),
            contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = txs, key = { it.id }) { tx ->
                TransactionRow(tx = tx)
            }
        }
    }
}

@Composable
private fun TransactionRow(tx: BankTransaction) {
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (tx.isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                contentDescription = null,
                tint = if (tx.isCredit) EmeraldGreen else HighwayGold,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${tx.type.label} · Day ${tx.day}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary,
                )
            }
            Text(
                text = (if (tx.isCredit) "+" else "-") + formatCurrency(tx.amountDollars),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                color = if (tx.isCredit) EmeraldGreen else HighwayGold,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MetricMini(
    label: String,
    value: String,
    color: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = TextKicker,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun formatCurrency(amount: Int): String {
    val absFormatted = NumberFormat.getNumberInstance(Locale.US).format(kotlin.math.abs(amount))
    return if (amount < 0) "-$$absFormatted" else "$$absFormatted"
}

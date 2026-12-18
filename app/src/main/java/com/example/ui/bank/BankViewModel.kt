package com.example.ui.bank

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveBankLoan
import com.example.data.BankDepositTier
import com.example.data.BankLoanProduct
import com.example.data.BankRepository
import com.example.data.BankTransaction
import com.example.data.BankTransactionType
import com.example.data.CityHallRepository
import com.example.data.CompanyProfile
import com.example.data.CompanyRepository
import com.example.data.DataStoreBankRepository
import com.example.data.GarageRepository
import com.example.data.PartnerBank
import com.example.data.PersistedBankState
import com.example.data.PersistedCityHallState
import com.example.data.PersistedGarageState
import com.example.ui.garage.defaultGarageTrailers
import com.example.ui.garage.defaultGarageTrucks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class BankServiceTab(val title: String) {
    LOANS("Loans & Credit"),
    TREASURY("Savings & Treasury"),
    LEDGER("Statement Ledger"),
}

@Immutable
data class BankUiState(
    val companyName: String = "Highway Carrier",
    val companyDay: Int = 1,
    val companyCapitalDollars: Int = 50_000,
    val selectedBank: PartnerBank = PartnerBank.METRO_COMMERCIAL,
    val selectedTab: BankServiceTab = BankServiceTab.LOANS,
    val creditScore: Int = 650,
    val creditTierLabel: String = "Good",
    val fleetAssetValueDollars: Int = 0,
    val totalSavingsDollars: Int = 0,
    val metroSavingsDollars: Int = 0,
    val continentalSavingsDollars: Int = 0,
    val totalDebtDollars: Int = 0,
    val dailyDebtServiceDollars: Int = 0,
    val netWorthDollars: Int = 50_000,
    val repaidLoansCount: Int = 0,
    val activeLoans: List<ActiveBankLoan> = emptyList(),
    val transactions: List<BankTransaction> = emptyList(),
    val statusNotice: String? = null,
) {
    val selectedBankSavingsDollars: Int
        get() = when (selectedBank) {
            PartnerBank.METRO_COMMERCIAL -> metroSavingsDollars
            PartnerBank.CONTINENTAL_TRUST -> continentalSavingsDollars
        }

    val selectedBankActiveLoans: List<ActiveBankLoan>
        get() = activeLoans.filter { it.bank == selectedBank }

    val selectedBankProducts: List<BankLoanProduct>
        get() = BankLoanProduct.entries.filter { it.bank == selectedBank }

    val selectedBankTransactions: List<BankTransaction>
        get() = transactions.filter { it.bank == selectedBank }
}

private data class BankLocalControls(
    val selectedBank: PartnerBank = PartnerBank.METRO_COMMERCIAL,
    val selectedTab: BankServiceTab = BankServiceTab.LOANS,
    val statusNotice: String? = null,
)

class BankViewModel(
    private val bankRepository: BankRepository,
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val cityHallRepository: CityHallRepository,
) : ViewModel() {

    private val localControls = MutableStateFlow(BankLocalControls())

    val uiState: StateFlow<BankUiState> = combine(
        bankRepository.bankState,
        companyRepository.activeCompany,
        garageRepository.garageState,
        cityHallRepository.cityHallState,
        localControls,
    ) { bankState: PersistedBankState,
        company: CompanyProfile?,
        garage: PersistedGarageState,
        hall: PersistedCityHallState,
        controls: BankLocalControls ->

        val capital = company?.capitalDollars ?: 50_000
        val trucks = garage.trucks.ifEmpty { defaultGarageTrucks() }
        val trailers = garage.trailers.ifEmpty { defaultGarageTrailers() }

        val fleetValue = trucks.sumOf {
            ((it.horsepower * 165) * (it.overallCondition / 100.0).coerceAtLeast(0.4)).roundToInt()
        } + trailers.sumOf {
            (24_000 * (it.overallCondition / 100.0).coerceAtLeast(0.4)).roundToInt()
        }

        val totalDebt = bankState.activeLoans.sumOf { it.remainingDollars }
        val dailyDebtService = bankState.activeLoans.sumOf { it.dailyInstallmentDollars }
        val totalSavings = bankState.metroSavingsDollars + bankState.continentalSavingsDollars
        val netWorth = capital + totalSavings + fleetValue - totalDebt

        // Realistic deterministic credit score (300..850)
        val baseScore = 620
        val capitalBonus = (capital / 12_000).coerceAtMost(45)
        val savingsBonus = (totalSavings / 6_000).coerceAtMost(40)
        val authorityBonus = (hall.authorityTier.level - 1) * 18 + (hall.unlockedPermits.size * 6)
        val auditBonus = if (hall.auditVerified) 20 else 0
        val repaymentBonus = (bankState.repaidLoansCount * 22).coerceAtMost(80)
        val debtRatioPenalty = if (fleetValue + capital <= 0) {
            40
        } else {
            ((totalDebt.toDouble() / (fleetValue + capital + 10_000)) * 90).roundToInt().coerceAtMost(120)
        }

        val creditScore = (baseScore + capitalBonus + savingsBonus + authorityBonus + auditBonus + repaymentBonus - debtRatioPenalty)
            .coerceIn(300, 850)

        val creditTierLabel = when {
            creditScore >= 760 -> "Prime"
            creditScore >= 700 -> "Strong"
            creditScore >= 640 -> "Good"
            creditScore >= 580 -> "Fair"
            else -> "Subprime"
        }

        BankUiState(
            companyName = company?.name ?: "Highway Carrier",
            companyDay = company?.day ?: 1,
            companyCapitalDollars = capital,
            selectedBank = controls.selectedBank,
            selectedTab = controls.selectedTab,
            creditScore = creditScore,
            creditTierLabel = creditTierLabel,
            fleetAssetValueDollars = fleetValue,
            totalSavingsDollars = totalSavings,
            metroSavingsDollars = bankState.metroSavingsDollars,
            continentalSavingsDollars = bankState.continentalSavingsDollars,
            totalDebtDollars = totalDebt,
            dailyDebtServiceDollars = dailyDebtService,
            netWorthDollars = netWorth,
            repaidLoansCount = bankState.repaidLoansCount,
            activeLoans = bankState.activeLoans,
            transactions = bankState.transactions,
            statusNotice = controls.statusNotice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BankUiState(),
    )

    fun onSelectBank(bank: PartnerBank) {
        localControls.update { it.copy(selectedBank = bank, statusNotice = null) }
    }

    fun onSelectTab(tab: BankServiceTab) {
        localControls.update { it.copy(selectedTab = tab, statusNotice = null) }
    }

    fun onDismissNotice() {
        localControls.update { it.copy(statusNotice = null) }
    }

    fun onApplyForLoan(product: BankLoanProduct) {
        val current = uiState.value
        val bankLoans = current.activeLoans.filter { it.bank == product.bank }
        if (bankLoans.size >= product.bank.maxActiveLoans) {
            localControls.update {
                it.copy(statusNotice = "${product.bank.shortName} allows max ${product.bank.maxActiveLoans} active loans.")
            }
            return
        }
        if (current.creditScore < product.minCreditScore) {
            localControls.update {
                it.copy(statusNotice = "Credit score ${product.minCreditScore}+ required for ${product.title} (yours: ${current.creditScore}).")
            }
            return
        }

        val originationFee = (product.principalDollars * (product.originationFeePercent / 100.0)).roundToInt()
        val netDisbursed = (product.principalDollars - originationFee).coerceAtLeast(0)
        val totalPayback = DataStoreBankRepository.calculateTotalPayback(
            principalDollars = product.principalDollars,
            aprPercent = product.aprPercent,
            termDays = product.termDays,
        )
        val dailyInstallment = ceil(totalPayback.toDouble() / product.termDays).toInt().coerceAtLeast(1)
        val uniqueId = "loan_${product.id}_${System.currentTimeMillis()}"

        val newLoan = ActiveBankLoan(
            id = uniqueId,
            productId = product.id,
            bank = product.bank,
            title = product.title,
            principalDollars = product.principalDollars,
            totalPaybackDollars = totalPayback,
            remainingDollars = totalPayback,
            dailyInstallmentDollars = dailyInstallment,
            aprPercent = product.aprPercent,
            termDays = product.termDays,
            daysRemaining = product.termDays,
        )
        val tx = BankTransaction(
            id = "tx_${System.currentTimeMillis()}",
            bank = product.bank,
            type = BankTransactionType.LOAN_DISBURSED,
            title = "${product.title} (-$${originationFee} fee)",
            amountDollars = netDisbursed,
            isCredit = true,
            day = current.companyDay,
        )

        viewModelScope.launch {
            companyRepository.creditCapital(netDisbursed)
            bankRepository.addLoan(newLoan, tx)
            localControls.update {
                it.copy(statusNotice = "Disbursed $$netDisbursed from ${product.bank.shortName} (${product.title}).")
            }
        }
    }

    fun onPayInstallment(loan: ActiveBankLoan) {
        val current = uiState.value
        val payment = minOf(loan.dailyInstallmentDollars, loan.remainingDollars)
        if (payment <= 0) return
        viewModelScope.launch {
            val paid = companyRepository.spendCapital(payment)
            if (!paid) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient capital for $$payment installment.")
                }
                return@launch
            }
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = loan.bank,
                type = BankTransactionType.LOAN_PAYMENT,
                title = "${loan.title} Installment",
                amountDollars = payment,
                isCredit = false,
                day = current.companyDay,
            )
            bankRepository.recordLoanPayment(
                loanId = loan.id,
                paymentAmountDollars = payment,
                isFullPayoff = payment >= loan.remainingDollars,
                transaction = tx,
            )
            localControls.update {
                it.copy(statusNotice = "Paid $$payment toward ${loan.title}.")
            }
        }
    }

    fun onPayoffLoan(loan: ActiveBankLoan) {
        val current = uiState.value
        // 5% early-payoff interest rebate on remaining balance above principal
        val payoffAmount = (loan.remainingDollars * 0.96).roundToInt().coerceAtLeast(1)
        viewModelScope.launch {
            val paid = companyRepository.spendCapital(payoffAmount)
            if (!paid) {
                localControls.update {
                    it.copy(statusNotice = "Need $$payoffAmount to settle ${loan.title} in full.")
                }
                return@launch
            }
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = loan.bank,
                type = BankTransactionType.LOAN_PAYOFF,
                title = "${loan.title} Full Payoff (4% rebate)",
                amountDollars = payoffAmount,
                isCredit = false,
                day = current.companyDay,
            )
            bankRepository.recordLoanPayment(
                loanId = loan.id,
                paymentAmountDollars = loan.remainingDollars,
                isFullPayoff = true,
                transaction = tx,
            )
            localControls.update {
                it.copy(statusNotice = "Settled ${loan.title} in full for $$payoffAmount. Credit score boosted!")
            }
        }
    }

    fun onDepositCustomAmount(amountDollars: Int) {
        val current = uiState.value
        val bank = current.selectedBank
        if (amountDollars <= 0) {
            localControls.update {
                it.copy(statusNotice = "Enter a valid deposit amount greater than $0.")
            }
            return
        }
        if (current.creditScore < bank.minCreditScore && bank == PartnerBank.CONTINENTAL_TRUST) {
            localControls.update {
                it.copy(statusNotice = "Continental Freight Trust requires ${bank.minCreditScore}+ credit for accounts.")
            }
            return
        }
        viewModelScope.launch {
            val paid = companyRepository.spendCapital(amountDollars)
            if (!paid) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient operating capital to deposit $$amountDollars.")
                }
                return@launch
            }
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = bank,
                type = BankTransactionType.DEPOSIT_IN,
                title = "Account Deposit (${bank.shortName})",
                amountDollars = amountDollars,
                isCredit = false,
                day = current.companyDay,
            )
            bankRepository.adjustSavings(
                bank = bank,
                deltaDollars = amountDollars,
                transaction = tx,
            )
            localControls.update {
                it.copy(statusNotice = "Deposited $$amountDollars into ${bank.shortName} account.")
            }
        }
    }

    fun onWithdrawCustomAmount(amountDollars: Int) {
        val current = uiState.value
        val bank = current.selectedBank
        val available = current.selectedBankSavingsDollars
        if (amountDollars <= 0) {
            localControls.update {
                it.copy(statusNotice = "Enter a valid withdrawal amount greater than $0.")
            }
            return
        }
        if (available <= 0) {
            localControls.update {
                it.copy(statusNotice = "No account balance at ${bank.shortName} to withdraw.")
            }
            return
        }
        if (amountDollars > available) {
            localControls.update {
                it.copy(statusNotice = "Requested $$amountDollars exceeds ${bank.shortName} balance ($$available).")
            }
            return
        }
        viewModelScope.launch {
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = bank,
                type = BankTransactionType.WITHDRAW_OUT,
                title = "Account Withdrawal (${bank.shortName})",
                amountDollars = amountDollars,
                isCredit = true,
                day = current.companyDay,
            )
            bankRepository.adjustSavings(
                bank = bank,
                deltaDollars = -amountDollars,
                transaction = tx,
            )
            companyRepository.creditCapital(amountDollars)
            localControls.update {
                it.copy(statusNotice = "Withdrew $$amountDollars from ${bank.shortName} to operating capital.")
            }
        }
    }

    fun onDepositToBank(tier: BankDepositTier) {
        val current = uiState.value
        val bank = current.selectedBank
        if (current.creditScore < bank.minCreditScore && bank == PartnerBank.CONTINENTAL_TRUST) {
            localControls.update {
                it.copy(statusNotice = "Continental Freight Trust requires ${bank.minCreditScore}+ credit for treasury products.")
            }
            return
        }
        viewModelScope.launch {
            val paid = companyRepository.spendCapital(tier.amountDollars)
            if (!paid) {
                localControls.update {
                    it.copy(statusNotice = "Insufficient capital for $${tier.amountDollars} ${tier.title}.")
                }
                return@launch
            }
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = bank,
                type = BankTransactionType.DEPOSIT_IN,
                title = "${tier.title} (${tier.yieldBonusPercent}% APY)",
                amountDollars = tier.amountDollars,
                isCredit = false,
                day = current.companyDay,
            )
            bankRepository.adjustSavings(
                bank = bank,
                deltaDollars = tier.amountDollars,
                transaction = tx,
            )
            localControls.update {
                it.copy(statusNotice = "Deposited $${tier.amountDollars} into ${bank.shortName} Treasury.")
            }
        }
    }

    fun onWithdrawSavings(amountDollars: Int) {
        val current = uiState.value
        val bank = current.selectedBank
        val available = current.selectedBankSavingsDollars
        if (available <= 0) {
            localControls.update {
                it.copy(statusNotice = "No treasury balance at ${bank.shortName} to withdraw.")
            }
            return
        }
        val withdraw = amountDollars.coerceAtMost(available)
        viewModelScope.launch {
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = bank,
                type = BankTransactionType.WITHDRAW_OUT,
                title = "Treasury Withdrawal (${bank.shortName})",
                amountDollars = withdraw,
                isCredit = true,
                day = current.companyDay,
            )
            bankRepository.adjustSavings(
                bank = bank,
                deltaDollars = -withdraw,
                transaction = tx,
            )
            companyRepository.creditCapital(withdraw)
            localControls.update {
                it.copy(statusNotice = "Withdrew $$withdraw from ${bank.shortName} to operating capital.")
            }
        }
    }

    fun onCollectTreasuryYield() {
        val current = uiState.value
        val bank = current.selectedBank
        val balance = current.selectedBankSavingsDollars
        if (balance < 500) {
            localControls.update {
                it.copy(statusNotice = "Deposit at least $500 at ${bank.shortName} to accrue treasury yield.")
            }
            return
        }
        val yieldAmount = ((balance * (bank.savingsApyPercent / 100.0)) / 12.0).roundToInt().coerceAtLeast(25)
        viewModelScope.launch {
            val tx = BankTransaction(
                id = "tx_${System.currentTimeMillis()}",
                bank = bank,
                type = BankTransactionType.INTEREST_CREDIT,
                title = "${bank.savingsApyPercent}% APY Monthly Dividend",
                amountDollars = yieldAmount,
                isCredit = true,
                day = current.companyDay,
            )
            bankRepository.adjustSavings(
                bank = bank,
                deltaDollars = yieldAmount,
                transaction = tx,
            )
            localControls.update {
                it.copy(statusNotice = "Credited $$yieldAmount treasury interest at ${bank.shortName}.")
            }
        }
    }

    companion object {
        fun provideFactory(
            bankRepository: BankRepository,
            companyRepository: CompanyRepository,
            garageRepository: GarageRepository,
            cityHallRepository: CityHallRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BankViewModel(
                    bankRepository = bankRepository,
                    companyRepository = companyRepository,
                    garageRepository = garageRepository,
                    cityHallRepository = cityHallRepository,
                ) as T
            }
        }
    }
}

package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class PartnerBank(
    val id: String,
    val title: String,
    val shortName: String,
    val charterCode: String,
    val minCreditScore: Int,
    val maxActiveLoans: Int,
    val savingsApyPercent: Double,
    val tagline: String,
) {
    METRO_COMMERCIAL(
        id = "metro_commercial",
        title = "Metro Commercial Bank",
        shortName = "Metro Bank",
        charterCode = "MCB-01",
        minCreditScore = 580,
        maxActiveLoans = 2,
        savingsApyPercent = 3.8,
        tagline = "Small-fleet working capital, equipment loans & business checking/savings.",
    ),
    CONTINENTAL_TRUST(
        id = "continental_trust",
        title = "Continental Freight Trust",
        shortName = "Continental",
        charterCode = "CFT-02",
        minCreditScore = 680,
        maxActiveLoans = 3,
        savingsApyPercent = 5.4,
        tagline = "Institutional fleet syndication, high-yield treasury CDs & major expansion credit.",
    ),
}

enum class BankLoanProduct(
    val id: String,
    val bank: PartnerBank,
    val title: String,
    val principalDollars: Int,
    val aprPercent: Double,
    val termDays: Int,
    val minCreditScore: Int,
    val originationFeePercent: Double,
    val purpose: String,
) {
    MCB_WORKING_CAPITAL(
        id = "mcb_working_capital",
        bank = PartnerBank.METRO_COMMERCIAL,
        title = "Working Capital Line",
        principalDollars = 10_000,
        aprPercent = 8.5,
        termDays = 14,
        minCreditScore = 580,
        originationFeePercent = 1.0,
        purpose = "Covers diesel bulk orders, payroll, and immediate workshop repairs.",
    ),
    MCB_TRACTOR_LOAN(
        id = "mcb_tractor_loan",
        bank = PartnerBank.METRO_COMMERCIAL,
        title = "Commercial Tractor Finance",
        principalDollars = 35_000,
        aprPercent = 7.2,
        termDays = 28,
        minCreditScore = 620,
        originationFeePercent = 1.5,
        purpose = "Structured equipment financing for used or mid-tier fleet tractors.",
    ),
    MCB_TRAILER_BRIDGE(
        id = "mcb_trailer_bridge",
        bank = PartnerBank.METRO_COMMERCIAL,
        title = "Trailer & Permit Bridge",
        principalDollars = 18_000,
        aprPercent = 7.9,
        termDays = 20,
        minCreditScore = 600,
        originationFeePercent = 1.0,
        purpose = "Fast approval for storage trailers, DOT overhauls, and City Hall permits.",
    ),
    CFT_FLEET_EXPANSION(
        id = "cft_fleet_expansion",
        bank = PartnerBank.CONTINENTAL_TRUST,
        title = "Fleet Expansion Facility",
        principalDollars = 75_000,
        aprPercent = 6.4,
        termDays = 35,
        minCreditScore = 680,
        originationFeePercent = 1.5,
        purpose = "Institutional capital for heavy haulers, multi-unit orders & HQ zoning.",
    ),
    CFT_CORRIDOR_SYNDICATE(
        id = "cft_corridor_syndicate",
        bank = PartnerBank.CONTINENTAL_TRUST,
        title = "Interstate Syndicate Credit",
        principalDollars = 140_000,
        aprPercent = 5.9,
        termDays = 45,
        minCreditScore = 730,
        originationFeePercent = 2.0,
        purpose = "Prime-rate corporate credit line for national & cross-border expansion.",
    ),
    CFT_EMERGENCY_LIQUIDITY(
        id = "cft_emergency_liquidity",
        bank = PartnerBank.CONTINENTAL_TRUST,
        title = "Treasury Liquidity Advance",
        principalDollars = 25_000,
        aprPercent = 9.4,
        termDays = 14,
        minCreditScore = 660,
        originationFeePercent = 1.0,
        purpose = "Rapid same-day settlement advance for high-volume freight carriers.",
    ),
}

data class ActiveBankLoan(
    val id: String,
    val productId: String,
    val bank: PartnerBank,
    val title: String,
    val principalDollars: Int,
    val totalPaybackDollars: Int,
    val remainingDollars: Int,
    val dailyInstallmentDollars: Int,
    val aprPercent: Double,
    val termDays: Int,
    val daysRemaining: Int,
)

enum class BankDepositTier(
    val id: String,
    val title: String,
    val amountDollars: Int,
    val yieldBonusPercent: Double,
    val description: String,
) {
    RESERVE_5K(
        id = "reserve_5k",
        title = "Fleet Reserve Deposit",
        amountDollars = 5_000,
        yieldBonusPercent = 3.5,
        description = "Liquid working reserve earning steady interest, withdrawable anytime.",
    ),
    TREASURY_15K(
        id = "treasury_15k",
        title = "Commercial Treasury CD",
        amountDollars = 15_000,
        yieldBonusPercent = 5.5,
        description = "High-yield corporate certificate for capital preservation.",
    ),
    SYNDICATE_30K(
        id = "syndicate_30k",
        title = "Institutional Freight Bond",
        amountDollars = 30_000,
        yieldBonusPercent = 7.2,
        description = "Fixed corporate treasury bond with premium yield.",
    ),
}

enum class BankTransactionType(val label: String) {
    LOAN_DISBURSED("Loan Disbursed"),
    LOAN_PAYMENT("Loan Payment"),
    LOAN_PAYOFF("Early Payoff"),
    DEPOSIT_IN("Treasury Deposit"),
    WITHDRAW_OUT("Treasury Withdrawal"),
    INTEREST_CREDIT("Interest Credited"),
}

data class BankTransaction(
    val id: String,
    val bank: PartnerBank,
    val type: BankTransactionType,
    val title: String,
    val amountDollars: Int,
    val isCredit: Boolean,
    val day: Int,
)

data class PersistedBankState(
    val activeLoans: List<ActiveBankLoan> = emptyList(),
    val metroSavingsDollars: Int = 0,
    val continentalSavingsDollars: Int = 0,
    val repaidLoansCount: Int = 0,
    val transactions: List<BankTransaction> = emptyList(),
)

interface BankRepository {
    val bankState: Flow<PersistedBankState>
    suspend fun addLoan(loan: ActiveBankLoan, transaction: BankTransaction)
    suspend fun recordLoanPayment(
        loanId: String,
        paymentAmountDollars: Int,
        isFullPayoff: Boolean,
        transaction: BankTransaction,
    )
    suspend fun adjustSavings(
        bank: PartnerBank,
        deltaDollars: Int,
        transaction: BankTransaction,
    )
    suspend fun clearBankState()
}

private val Context.bankDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "highway_trucker_bank_prefs",
)

class DataStoreBankRepository(
    private val context: Context,
) : BankRepository {

    override val bankState: Flow<PersistedBankState> =
        context.bankDataStore.data.map { prefs ->
            PersistedBankState(
                activeLoans = decodeLoans(prefs[KEY_ACTIVE_LOANS]),
                metroSavingsDollars = prefs[KEY_METRO_SAVINGS] ?: 0,
                continentalSavingsDollars = prefs[KEY_CONTINENTAL_SAVINGS] ?: 0,
                repaidLoansCount = prefs[KEY_REPAID_COUNT] ?: 0,
                transactions = decodeTransactions(prefs[KEY_TRANSACTIONS]),
            )
        }

    override suspend fun addLoan(loan: ActiveBankLoan, transaction: BankTransaction) {
        context.bankDataStore.edit { prefs ->
            val currentLoans = decodeLoans(prefs[KEY_ACTIVE_LOANS])
            val currentTx = decodeTransactions(prefs[KEY_TRANSACTIONS])
            prefs[KEY_ACTIVE_LOANS] = encodeLoans(currentLoans + loan)
            prefs[KEY_TRANSACTIONS] = encodeTransactions((listOf(transaction) + currentTx).take(25))
        }
    }

    override suspend fun recordLoanPayment(
        loanId: String,
        paymentAmountDollars: Int,
        isFullPayoff: Boolean,
        transaction: BankTransaction,
    ) {
        context.bankDataStore.edit { prefs ->
            val currentLoans = decodeLoans(prefs[KEY_ACTIVE_LOANS])
            var repaidDelta = 0
            val updatedLoans = currentLoans.mapNotNull { loan ->
                if (loan.id != loanId) {
                    loan
                } else {
                    val newRemaining = if (isFullPayoff) 0 else (loan.remainingDollars - paymentAmountDollars).coerceAtLeast(0)
                    if (newRemaining == 0) {
                        repaidDelta += 1
                        null
                    } else {
                        loan.copy(
                            remainingDollars = newRemaining,
                            daysRemaining = (loan.daysRemaining - 1).coerceAtLeast(1),
                        )
                    }
                }
            }
            val currentTx = decodeTransactions(prefs[KEY_TRANSACTIONS])
            prefs[KEY_ACTIVE_LOANS] = encodeLoans(updatedLoans)
            prefs[KEY_REPAID_COUNT] = (prefs[KEY_REPAID_COUNT] ?: 0) + repaidDelta
            prefs[KEY_TRANSACTIONS] = encodeTransactions((listOf(transaction) + currentTx).take(25))
        }
    }

    override suspend fun adjustSavings(
        bank: PartnerBank,
        deltaDollars: Int,
        transaction: BankTransaction,
    ) {
        context.bankDataStore.edit { prefs ->
            val key = when (bank) {
                PartnerBank.METRO_COMMERCIAL -> KEY_METRO_SAVINGS
                PartnerBank.CONTINENTAL_TRUST -> KEY_CONTINENTAL_SAVINGS
            }
            val current = prefs[key] ?: 0
            prefs[key] = (current + deltaDollars).coerceAtLeast(0)
            val currentTx = decodeTransactions(prefs[KEY_TRANSACTIONS])
            prefs[KEY_TRANSACTIONS] = encodeTransactions((listOf(transaction) + currentTx).take(25))
        }
    }

    override suspend fun clearBankState() {
        context.bankDataStore.edit { prefs -> prefs.clear() }
    }

    companion object {
        private val KEY_ACTIVE_LOANS = stringPreferencesKey("active_loans_json")
        private val KEY_METRO_SAVINGS = intPreferencesKey("metro_savings_dollars")
        private val KEY_CONTINENTAL_SAVINGS = intPreferencesKey("continental_savings_dollars")
        private val KEY_REPAID_COUNT = intPreferencesKey("repaid_loans_count")
        private val KEY_TRANSACTIONS = stringPreferencesKey("bank_transactions_json")

        fun calculateTotalPayback(principalDollars: Int, aprPercent: Double, termDays: Int): Int {
            val interest = principalDollars * (aprPercent / 100.0) * (termDays / 30.0)
            return (principalDollars + interest).roundToInt()
        }

        private fun encodeLoans(loans: List<ActiveBankLoan>): String {
            val arr = JSONArray()
            loans.forEach { loan ->
                arr.put(
                    JSONObject().apply {
                        put("id", loan.id)
                        put("productId", loan.productId)
                        put("bank", loan.bank.name)
                        put("title", loan.title)
                        put("principalDollars", loan.principalDollars)
                        put("totalPaybackDollars", loan.totalPaybackDollars)
                        put("remainingDollars", loan.remainingDollars)
                        put("dailyInstallmentDollars", loan.dailyInstallmentDollars)
                        put("aprPercent", loan.aprPercent)
                        put("termDays", loan.termDays)
                        put("daysRemaining", loan.daysRemaining)
                    },
                )
            }
            return arr.toString()
        }

        private fun decodeLoans(raw: String?): List<ActiveBankLoan> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val bank = PartnerBank.entries.firstOrNull { it.name == obj.optString("bank") }
                            ?: PartnerBank.METRO_COMMERCIAL
                        add(
                            ActiveBankLoan(
                                id = obj.getString("id"),
                                productId = obj.getString("productId"),
                                bank = bank,
                                title = obj.getString("title"),
                                principalDollars = obj.getInt("principalDollars"),
                                totalPaybackDollars = obj.getInt("totalPaybackDollars"),
                                remainingDollars = obj.getInt("remainingDollars"),
                                dailyInstallmentDollars = obj.getInt("dailyInstallmentDollars"),
                                aprPercent = obj.getDouble("aprPercent"),
                                termDays = obj.getInt("termDays"),
                                daysRemaining = obj.getInt("daysRemaining"),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun encodeTransactions(txs: List<BankTransaction>): String {
            val arr = JSONArray()
            txs.forEach { tx ->
                arr.put(
                    JSONObject().apply {
                        put("id", tx.id)
                        put("bank", tx.bank.name)
                        put("type", tx.type.name)
                        put("title", tx.title)
                        put("amountDollars", tx.amountDollars)
                        put("isCredit", tx.isCredit)
                        put("day", tx.day)
                    },
                )
            }
            return arr.toString()
        }

        private fun decodeTransactions(raw: String?): List<BankTransaction> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val bank = PartnerBank.entries.firstOrNull { it.name == obj.optString("bank") }
                            ?: PartnerBank.METRO_COMMERCIAL
                        val type = BankTransactionType.entries.firstOrNull { it.name == obj.optString("type") }
                            ?: BankTransactionType.LOAN_DISBURSED
                        add(
                            BankTransaction(
                                id = obj.getString("id"),
                                bank = bank,
                                type = type,
                                title = obj.getString("title"),
                                amountDollars = obj.getInt("amountDollars"),
                                isCredit = obj.getBoolean("isCredit"),
                                day = obj.getInt("day"),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

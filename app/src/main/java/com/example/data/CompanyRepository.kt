package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

data class CompanyProfile(
    val name: String,
    val initials: String,
    val day: Int = 1,
    val capitalDollars: Int = 50_000,
    val rigCount: Int = 1,
    val governorCapMph: Int = 70,
    val serviceAlertThresholdPct: Int = 75,
    val fuelSurchargePassThrough: Boolean = true,
    val dotComplianceMode: String = "STRICT",
)

interface CompanyRepository {
    val activeCompany: Flow<CompanyProfile?>
    suspend fun createCompany(rawName: String): CompanyProfile
    suspend fun renameCompany(rawName: String): Boolean
    suspend fun updatePolicies(
        governorCapMph: Int,
        serviceAlertThresholdPct: Int,
        fuelSurchargePassThrough: Boolean,
        dotComplianceMode: String,
    )
    suspend fun spendCapital(amountDollars: Int): Boolean
    suspend fun creditCapital(amountDollars: Int)
    suspend fun purchaseAsset(costDollars: Int, rigDelta: Int): Boolean
    suspend fun advanceDay(): Int
    suspend fun clearCompany()
}

private val Context.companyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "highway_trucker_company_prefs",
)

class DataStoreCompanyRepository(
    private val context: Context,
) : CompanyRepository {

    override val activeCompany: Flow<CompanyProfile?> =
        context.companyDataStore.data.map { prefs ->
            val name = prefs[KEY_COMPANY_NAME]?.takeIf { it.isNotBlank() } ?: return@map null
            val day = prefs[KEY_COMPANY_DAY] ?: 1
            val capital = prefs[KEY_COMPANY_CAPITAL] ?: 50_000
            val rigs = prefs[KEY_COMPANY_RIGS] ?: 1
            val govCap = (prefs[KEY_POLICY_GOV_MPH] ?: 70).coerceIn(60, 75)
            val serviceThresh = (prefs[KEY_POLICY_SERVICE_PCT] ?: 75).coerceIn(50, 90)
            val fuelPass = prefs[KEY_POLICY_FUEL_SURCHARGE] ?: true
            val dotMode = prefs[KEY_POLICY_DOT_MODE]?.takeIf { it == "STRICT" || it == "STANDARD" } ?: "STRICT"
            CompanyProfile(
                name = name,
                initials = computeCompanyInitials(name),
                day = day,
                capitalDollars = capital,
                rigCount = rigs,
                governorCapMph = govCap,
                serviceAlertThresholdPct = serviceThresh,
                fuelSurchargePassThrough = fuelPass,
                dotComplianceMode = dotMode,
            )
        }

    override suspend fun createCompany(rawName: String): CompanyProfile {
        val normalized = normalizeCompanyName(rawName)
        val profile = CompanyProfile(
            name = normalized,
            initials = computeCompanyInitials(normalized),
            day = 1,
            capitalDollars = 50_000,
            rigCount = 2,
        )
        context.companyDataStore.edit { prefs ->
            prefs[KEY_COMPANY_NAME] = profile.name
            prefs[KEY_COMPANY_DAY] = profile.day
            prefs[KEY_COMPANY_CAPITAL] = profile.capitalDollars
            prefs[KEY_COMPANY_RIGS] = profile.rigCount
            prefs[KEY_POLICY_GOV_MPH] = profile.governorCapMph
            prefs[KEY_POLICY_SERVICE_PCT] = profile.serviceAlertThresholdPct
            prefs[KEY_POLICY_FUEL_SURCHARGE] = profile.fuelSurchargePassThrough
            prefs[KEY_POLICY_DOT_MODE] = profile.dotComplianceMode
        }
        return profile
    }

    override suspend fun renameCompany(rawName: String): Boolean {
        val normalized = normalizeCompanyName(rawName)
        if (normalized.length < 2) return false
        context.companyDataStore.edit { prefs ->
            prefs[KEY_COMPANY_NAME] = normalized
        }
        return true
    }

    override suspend fun updatePolicies(
        governorCapMph: Int,
        serviceAlertThresholdPct: Int,
        fuelSurchargePassThrough: Boolean,
        dotComplianceMode: String,
    ) {
        context.companyDataStore.edit { prefs ->
            prefs[KEY_POLICY_GOV_MPH] = governorCapMph.coerceIn(60, 75)
            prefs[KEY_POLICY_SERVICE_PCT] = serviceAlertThresholdPct.coerceIn(50, 90)
            prefs[KEY_POLICY_FUEL_SURCHARGE] = fuelSurchargePassThrough
            prefs[KEY_POLICY_DOT_MODE] = if (dotComplianceMode == "STANDARD") "STANDARD" else "STRICT"
        }
    }

    override suspend fun spendCapital(amountDollars: Int): Boolean =
        purchaseAsset(costDollars = amountDollars, rigDelta = 0)

    override suspend fun creditCapital(amountDollars: Int) {
        if (amountDollars <= 0) return
        context.companyDataStore.edit { prefs ->
            val current = prefs[KEY_COMPANY_CAPITAL] ?: 50_000
            prefs[KEY_COMPANY_CAPITAL] = current + amountDollars
        }
    }

    override suspend fun purchaseAsset(costDollars: Int, rigDelta: Int): Boolean {
        if (costDollars < 0) return false
        var approved = false
        context.companyDataStore.edit { prefs ->
            val current = prefs[KEY_COMPANY_CAPITAL] ?: 50_000
            if (current >= costDollars) {
                prefs[KEY_COMPANY_CAPITAL] = current - costDollars
                if (rigDelta != 0) {
                    val currentRigs = prefs[KEY_COMPANY_RIGS] ?: 2
                    prefs[KEY_COMPANY_RIGS] = (currentRigs + rigDelta).coerceAtLeast(1)
                }
                approved = true
            }
        }
        return approved
    }

    override suspend fun advanceDay(): Int {
        var newDay = 1
        context.companyDataStore.edit { prefs ->
            val current = prefs[KEY_COMPANY_DAY] ?: 1
            newDay = current + 1
            prefs[KEY_COMPANY_DAY] = newDay
        }
        return newDay
    }

    override suspend fun clearCompany() {
        context.companyDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    companion object {
        private val KEY_COMPANY_NAME = stringPreferencesKey("company_name")
        private val KEY_COMPANY_DAY = intPreferencesKey("company_day")
        private val KEY_COMPANY_CAPITAL = intPreferencesKey("company_capital")
        private val KEY_COMPANY_RIGS = intPreferencesKey("company_rigs")
        private val KEY_POLICY_GOV_MPH = intPreferencesKey("policy_governor_cap_mph")
        private val KEY_POLICY_SERVICE_PCT = intPreferencesKey("policy_service_threshold_pct")
        private val KEY_POLICY_FUEL_SURCHARGE = booleanPreferencesKey("policy_fuel_surcharge")
        private val KEY_POLICY_DOT_MODE = stringPreferencesKey("policy_dot_mode")

        fun normalizeCompanyName(raw: String): String =
            raw.trim().replace(Regex("\\s+"), " ")

        fun computeCompanyInitials(name: String): String {
            val words = normalizeCompanyName(name)
                .split(" ")
                .filter { it.isNotBlank() }
            if (words.isEmpty()) return "HT"
            return if (words.size >= 2) {
                val first = words[0].firstOrNull { it.isLetterOrDigit() } ?: 'H'
                val second = words[1].firstOrNull { it.isLetterOrDigit() } ?: 'T'
                "$first$second".uppercase(Locale.US)
            } else {
                val chars = words[0].filter { it.isLetterOrDigit() }
                when {
                    chars.length >= 2 -> chars.take(2).uppercase(Locale.US)
                    chars.length == 1 -> chars.uppercase(Locale.US)
                    else -> "HT"
                }
            }
        }
    }
}

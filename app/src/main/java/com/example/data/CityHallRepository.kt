package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class OperatingAuthorityTier(
    val level: Int,
    val title: String,
    val code: String,
    val unlockCostDollars: Int,
    val description: String,
    val perkSummary: String,
) {
    LOCAL(
        level = 1,
        title = "Intrastate Local",
        code = "AUTH-I",
        unlockCostDollars = 0,
        description = "Authorized for short-haul municipal and state-line freight corridors.",
        perkSummary = "Base city contracts unlocked",
    ),
    REGIONAL(
        level = 2,
        title = "Regional Interstate",
        code = "AUTH-II",
        unlockCostDollars = 8_500,
        description = "FMCSA interstate operating authority across neighboring states andweigh-station pre-pass.",
        perkSummary = "+18% interstate freight rates",
    ),
    NATIONAL(
        level = 3,
        title = "National Long-Haul",
        code = "AUTH-III",
        unlockCostDollars = 24_000,
        description = "Full 48-state carrier authority with priority highway corridor access.",
        perkSummary = "+35% long-haul contract payouts",
    ),
    CROSS_BORDER(
        level = 4,
        title = "Continental & Customs",
        code = "AUTH-IV",
        unlockCostDollars = 55_000,
        description = "Bonded customs-cleared carrier status for cross-border & port-terminal freight.",
        perkSummary = "+55% bonded & port freight",
    ),
}

enum class CityPermitType(
    val id: String,
    val title: String,
    val code: String,
    val feeDollars: Int,
    val summary: String,
    val unlocksLabel: String,
) {
    HAZMAT(
        id = "hazmat",
        title = "Hazmat & Tanker Endorsement",
        code = "HM-104",
        feeDollars = 4_200,
        summary = "PHMSA-compliant hazardous materials & bulk fuel transport certification.",
        unlocksLabel = "Fuel & Chemical Tanker Loads",
    ),
    OVERSIZE(
        id = "oversize",
        title = "Oversize / Overweight (OSOW)",
        code = "OS-208",
        feeDollars = 5_800,
        summary = "Heavy-haul corridor clearance for machinery, transformers, and bridge-law exemptions.",
        unlocksLabel = "Heavy Hauler & Flatbed Machinery",
    ),
    COLD_CHAIN(
        id = "cold_chain",
        title = "Cold-Chain Sanitary Permit",
        code = "CC-305",
        feeDollars = 3_600,
        summary = "FSMA temperature-controlled food & pharmaceutical transport certification.",
        unlocksLabel = "Reefer Pharma & Perishables",
    ),
    PORT_TWIC(
        id = "port_twic",
        title = "Port & Intermodal Clearance",
        code = "PT-412",
        feeDollars = 6_400,
        summary = "Secure maritime container terminal and rail-ramp gate access credentials.",
        unlocksLabel = "Dry Van & Port Container Contracts",
    ),
}

enum class ZoningPermitType(
    val id: String,
    val title: String,
    val code: String,
    val feeDollars: Int,
    val summary: String,
    val effectLabel: String,
) {
    YARD_EXPANSION(
        id = "yard_expansion",
        title = "Heavy Yard Bay Expansion",
        code = "ZN-BAY2",
        feeDollars = 12_000,
        summary = "Municipal zoning variance to pave 4 additional tractor & trailer staging bays at HQ.",
        effectLabel = "+4 HQ Fleet Parking Bays",
    ),
    FUEL_STORAGE_EXPANSION(
        id = "fuel_storage_expansion",
        title = "Bulk Fuel Tank Zoning",
        code = "ZN-FUEL",
        feeDollars = 9_500,
        summary = "Environmental & fire-marshal approval for secondary underground diesel storage tanks.",
        effectLabel = "+5,000 gal HQ Tank Capacity",
    ),
    NIGHT_OPERATIONS(
        id = "night_operations",
        title = "24/7 Noise & Night Dispatch",
        code = "ZN-247",
        feeDollars = 4_800,
        summary = "Exempts your HQ compound from municipal curfew restrictions for overnight runs.",
        effectLabel = "Unlocks 24h Night-Run Dispatch",
    ),
}

enum class MunicipalTenderType(
    val id: String,
    val title: String,
    val department: String,
    val rewardDollars: Int,
    val minSafetyScore: Int,
    val requiredPermit: CityPermitType?,
    val summary: String,
) {
    CITY_DIESEL_SUPPLY(
        id = "city_diesel",
        title = "Municipal Fleet Diesel Supply",
        department = "Dept. of Public Works",
        rewardDollars = 3_400,
        minSafetyScore = 75,
        requiredPermit = CityPermitType.HAZMAT,
        summary = "Deliver bulk ULSD diesel to city transit bus depots.",
    ),
    BRIDGE_STEEL_HAUL(
        id = "bridge_steel",
        title = "Overpass Girder & Machinery Haul",
        department = "City Transportation Authority",
        rewardDollars = 4_800,
        minSafetyScore = 80,
        requiredPermit = CityPermitType.OVERSIZE,
        summary = "Escort-cleared heavy structural steel delivery to Highway 9.",
    ),
    METRO_FOOD_BANK(
        id = "metro_food",
        title = "Metro Cold-Chain Produce Run",
        department = "Municipal Health & Logistics",
        rewardDollars = 2_600,
        minSafetyScore = 70,
        requiredPermit = CityPermitType.COLD_CHAIN,
        summary = "Temperature-monitored perishable distribution across city schools.",
    ),
    ROAD_MAINTENANCE_AGGREGATE(
        id = "road_aggregate",
        title = "Municipal Road Maintenance Supply",
        department = "Highway Engineering Bureau",
        rewardDollars = 1_850,
        minSafetyScore = 65,
        requiredPermit = null,
        summary = "Standard municipal freight haul for road signage and paving materials.",
    ),
}

data class PersistedCityHallState(
    val authorityTier: OperatingAuthorityTier = OperatingAuthorityTier.LOCAL,
    val unlockedPermits: Set<CityPermitType> = emptySet(),
    val unlockedZoning: Set<ZoningPermitType> = emptySet(),
    val claimedTenders: Set<String> = emptySet(),
    val lastTaxPaidDay: Int = 1,
    val pendingAuditPenaltyDollars: Int = 0,
    val auditVerified: Boolean = false,
)

interface CityHallRepository {
    val cityHallState: Flow<PersistedCityHallState>
    suspend fun setAuthorityTier(tier: OperatingAuthorityTier)
    suspend fun unlockPermit(permit: CityPermitType)
    suspend fun unlockZoning(zoning: ZoningPermitType)
    suspend fun markTenderClaimed(tenderId: String)
    suspend fun recordTaxesPaid(day: Int)
    suspend fun setAuditResult(verified: Boolean, penaltyCleared: Boolean)
    suspend fun clearCityHall()
}

private val Context.cityHallDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "highway_trucker_city_hall_prefs",
)

class DataStoreCityHallRepository(
    private val context: Context,
) : CityHallRepository {

    override val cityHallState: Flow<PersistedCityHallState> =
        context.cityHallDataStore.data.map { prefs ->
            val tierName = prefs[KEY_AUTHORITY_TIER]
            val tier = OperatingAuthorityTier.entries.firstOrNull { it.name == tierName }
                ?: OperatingAuthorityTier.LOCAL

            val permitNames = prefs[KEY_PERMITS] ?: emptySet()
            val permits = permitNames.mapNotNull { name ->
                CityPermitType.entries.firstOrNull { it.name == name }
            }.toSet()

            val zoningNames = prefs[KEY_ZONING] ?: emptySet()
            val zoning = zoningNames.mapNotNull { name ->
                ZoningPermitType.entries.firstOrNull { it.name == name }
            }.toSet()

            val claimed = prefs[KEY_CLAIMED_TENDERS] ?: emptySet()
            val lastTaxDay = prefs[KEY_LAST_TAX_DAY] ?: 1
            val auditVerified = prefs[KEY_AUDIT_VERIFIED] ?: false

            PersistedCityHallState(
                authorityTier = tier,
                unlockedPermits = permits,
                unlockedZoning = zoning,
                claimedTenders = claimed,
                lastTaxPaidDay = lastTaxDay,
                auditVerified = auditVerified,
            )
        }

    override suspend fun setAuthorityTier(tier: OperatingAuthorityTier) {
        context.cityHallDataStore.edit { prefs ->
            prefs[KEY_AUTHORITY_TIER] = tier.name
        }
    }

    override suspend fun unlockPermit(permit: CityPermitType) {
        context.cityHallDataStore.edit { prefs ->
            val current = prefs[KEY_PERMITS] ?: emptySet()
            prefs[KEY_PERMITS] = current + permit.name
        }
    }

    override suspend fun unlockZoning(zoning: ZoningPermitType) {
        context.cityHallDataStore.edit { prefs ->
            val current = prefs[KEY_ZONING] ?: emptySet()
            prefs[KEY_ZONING] = current + zoning.name
        }
    }

    override suspend fun markTenderClaimed(tenderId: String) {
        context.cityHallDataStore.edit { prefs ->
            val current = prefs[KEY_CLAIMED_TENDERS] ?: emptySet()
            prefs[KEY_CLAIMED_TENDERS] = current + tenderId
        }
    }

    override suspend fun recordTaxesPaid(day: Int) {
        context.cityHallDataStore.edit { prefs ->
            prefs[KEY_LAST_TAX_DAY] = day
        }
    }

    override suspend fun setAuditResult(verified: Boolean, penaltyCleared: Boolean) {
        context.cityHallDataStore.edit { prefs ->
            prefs[KEY_AUDIT_VERIFIED] = verified
        }
    }

    override suspend fun clearCityHall() {
        context.cityHallDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    companion object {
        private val KEY_AUTHORITY_TIER = stringPreferencesKey("authority_tier")
        private val KEY_PERMITS = stringSetPreferencesKey("unlocked_permits")
        private val KEY_ZONING = stringSetPreferencesKey("unlocked_zoning")
        private val KEY_CLAIMED_TENDERS = stringSetPreferencesKey("claimed_tenders")
        private val KEY_LAST_TAX_DAY = intPreferencesKey("last_tax_paid_day")
        private val KEY_AUDIT_VERIFIED = booleanPreferencesKey("audit_verified")
    }
}

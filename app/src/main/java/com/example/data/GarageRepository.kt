package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.fuel.FuelOrderDeliveryRecord
import com.example.ui.fuel.FuelStorageState
import com.example.ui.fuel.FuelTankTier
import com.example.ui.fuel.OilDrumTier
import com.example.ui.garage.AxleConfiguration
import com.example.ui.garage.CablingPackage
import com.example.ui.garage.DispatchPolicy
import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.garage.NightWeatherPolicy
import com.example.ui.garage.RearAxleRatio
import com.example.ui.garage.SleeperPackage
import com.example.ui.garage.TrailerBodyType
import com.example.ui.garage.TrailerCargoMode
import com.example.ui.garage.TrailerPartType
import com.example.ui.garage.TrailerTireRule
import com.example.ui.garage.TruckCategory
import com.example.ui.garage.TruckChassisType
import com.example.ui.garage.TruckPartType
import com.example.ui.garage.TruckRegion
import com.example.ui.garage.TruckTuningTier
import com.example.ui.garage.TruckUpgradeId
import com.example.ui.garage.VehicleLivery
import com.example.ui.garage.defaultGarageTrailers
import com.example.ui.garage.defaultGarageTrucks
import com.example.ui.garage.defaultTrailerPartMap
import com.example.ui.garage.defaultTruckPartMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class PersistedGarageState(
    val trucks: List<GarageTruck> = defaultGarageTrucks(),
    val trailers: List<GarageTrailer> = defaultGarageTrailers(),
    val fuelStorage: FuelStorageState = FuelStorageState(),
    val sparePartsInventory: Map<String, Int> = emptyMap(),
)

interface GarageRepository {
    val garageState: Flow<PersistedGarageState>
    suspend fun saveTrucks(trucks: List<GarageTruck>)
    suspend fun clearAll()
    suspend fun saveTrailers(trailers: List<GarageTrailer>)
    suspend fun saveFuelStorage(fuelStorage: FuelStorageState)
    suspend fun saveFleetAndFuel(trucks: List<GarageTruck>, fuelStorage: FuelStorageState)
    suspend fun saveSpareParts(inventory: Map<String, Int>)
    suspend fun saveTrucksTrailersAndParts(
        trucks: List<GarageTruck>,
        trailers: List<GarageTrailer>,
        sparePartsInventory: Map<String, Int>,
    )
    suspend fun addPurchasedTruck(truck: GarageTruck)
    suspend fun addPurchasedTrailer(trailer: GarageTrailer)
}

private val Context.garageDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "highway_trucker_fleet_prefs_v2",
)

class DataStoreGarageRepository(
    private val context: Context,
) : GarageRepository {

    override val garageState: Flow<PersistedGarageState> =
        context.garageDataStore.data.map { prefs ->
            val trucks = prefs[KEY_TRUCKS_JSON]?.let(::decodeTrucks) ?: defaultGarageTrucks()
            val trailers = prefs[KEY_TRAILERS_JSON]?.let(::decodeTrailers) ?: defaultGarageTrailers()
            val fuelStorage = prefs[KEY_FUEL_STORAGE_JSON]?.let(::decodeFuelStorage) ?: FuelStorageState()
            val spareParts = prefs[KEY_SPARE_PARTS_JSON]?.let(::decodeSpareParts) ?: emptyMap()
            PersistedGarageState(
                trucks = trucks.ifEmpty { defaultGarageTrucks() },
                trailers = trailers.ifEmpty { defaultGarageTrailers() },
                fuelStorage = fuelStorage,
                sparePartsInventory = spareParts,
            )
        }

    override suspend fun saveTrucks(trucks: List<GarageTruck>) {
        context.garageDataStore.edit { prefs ->
            prefs[KEY_TRUCKS_JSON] = encodeTrucks(trucks)
        }
    }

    override suspend fun clearAll() {
        context.garageDataStore.edit { it.clear() }
    }

    override suspend fun saveTrailers(trailers: List<GarageTrailer>) {
        context.garageDataStore.edit { prefs ->
            prefs[KEY_TRAILERS_JSON] = encodeTrailers(trailers)
        }
    }

    override suspend fun saveFuelStorage(fuelStorage: FuelStorageState) {
        context.garageDataStore.edit { prefs ->
            prefs[KEY_FUEL_STORAGE_JSON] = encodeFuelStorage(fuelStorage)
        }
    }

    override suspend fun saveFleetAndFuel(trucks: List<GarageTruck>, fuelStorage: FuelStorageState) {
        context.garageDataStore.edit { prefs ->
            prefs[KEY_TRUCKS_JSON] = encodeTrucks(trucks)
            prefs[KEY_FUEL_STORAGE_JSON] = encodeFuelStorage(fuelStorage)
        }
    }

    override suspend fun saveSpareParts(inventory: Map<String, Int>) {
        context.garageDataStore.edit { prefs ->
            prefs[KEY_SPARE_PARTS_JSON] = encodeSpareParts(inventory)
        }
    }

    override suspend fun saveTrucksTrailersAndParts(
        trucks: List<GarageTruck>,
        trailers: List<GarageTrailer>,
        sparePartsInventory: Map<String, Int>,
    ) {
        context.garageDataStore.edit { prefs ->
            prefs[KEY_TRUCKS_JSON] = encodeTrucks(trucks)
            prefs[KEY_TRAILERS_JSON] = encodeTrailers(trailers)
            prefs[KEY_SPARE_PARTS_JSON] = encodeSpareParts(sparePartsInventory)
        }
    }

    override suspend fun addPurchasedTruck(truck: GarageTruck) {
        context.garageDataStore.edit { prefs ->
            val current = prefs[KEY_TRUCKS_JSON]?.let(::decodeTrucks) ?: defaultGarageTrucks()
            prefs[KEY_TRUCKS_JSON] = encodeTrucks(current + truck)
        }
    }

    override suspend fun addPurchasedTrailer(trailer: GarageTrailer) {
        context.garageDataStore.edit { prefs ->
            val current = prefs[KEY_TRAILERS_JSON]?.let(::decodeTrailers) ?: defaultGarageTrailers()
            prefs[KEY_TRAILERS_JSON] = encodeTrailers(current + trailer)
        }
    }

    private fun encodeTrucks(trucks: List<GarageTruck>): String {
        val arr = JSONArray()
        trucks.forEach { t ->
            val obj = JSONObject().apply {
                put("id", t.id)
                put("unitCode", t.unitCode)
                put("name", t.name)
                put("chassisClass", t.chassisClass)
                put("powerSpec", t.powerSpec)
                put("torqueSpec", t.torqueSpec)
                put("baseMpg", t.baseMpg.toDouble())
                put("baseFuelCapacityGal", t.baseFuelCapacityGal)
                put("tareWeightLbs", t.tareWeightLbs)
                put("baseGcwrLbs", t.baseGcwrLbs)
                put("odometerMiles", t.odometerMiles)
                put("dailyOverheadDollars", t.dailyOverheadDollars)
                put("chassisType", t.chassisType.storageKey)
                put("livery", t.livery.storageKey)
                put("manufacturer", t.manufacturer)
                put("originRegion", t.originRegion.name)
                put("category", t.category.name)
                put("horsepower", t.horsepower)
                put("torqueLbFt", t.torqueLbFt)
                put("dragCoeff", t.dragCoeff.toDouble())
                put("turningRadiusFt", t.turningRadiusFt.toDouble())
                put("reliabilityScore", t.reliabilityScore)
                put("partsCostFactor", t.partsCostFactor.toDouble())
                put("maxCruiseMph", t.maxCruiseMph)
                put("maxGovernorMph", t.maxGovernorMph)
                put("aCheckIntervalHours", t.aCheckIntervalHours)
                put("dockBayClass", t.dockBayClass)
                put("tuningTier", t.tuningTier.storageKey)
                put("allowedAxles", JSONArray().apply { t.allowedAxles.forEach { put(it.storageKey) } })
                put("allowedSleepers", JSONArray().apply { t.allowedSleepers.forEach { put(it.storageKey) } })
                put("allowedTankCapacitiesGal", JSONArray().apply { t.allowedTankCapacitiesGal.forEach { put(it) } })
                put("maxCablingTier", t.maxCablingTier.storageKey)
                put("axleConfig", t.axleConfig.storageKey)
                put("rearAxleRatio", t.rearAxleRatio.storageKey)
                put("sleeperPackage", t.sleeperPackage.storageKey)
                put("cablingPackage", t.cablingPackage.storageKey)
                if (t.attachedTrailerId != null) put("attachedTrailerId", t.attachedTrailerId)
                put("dispatchPolicy", t.dispatchPolicy.storageKey)
                put("governorMph", t.governorMph)
                put("fuelReservePercent", t.fuelReservePercent)
                put("serviceThresholdPercent", t.serviceThresholdPercent)
                put("nightWeatherPolicy", t.nightWeatherPolicy.storageKey)
                put("autoDispatchEnabled", t.autoDispatchEnabled)
                if (t.assignedDriverId != null) put("assignedDriverId", t.assignedDriverId)
                put("deliveryEtaMinutes", t.deliveryEtaMinutes)
                put(
                    "installedUpgrades",
                    JSONArray().apply { t.installedUpgrades.forEach { put(it.storageKey) } },
                )
                put("fuelGallons", t.fuelGallons.toDouble())
                put("oilQuarts", t.oilQuarts.toDouble())
                put("lifetimeGallonsBurned", t.lifetimeGallonsBurned.toDouble())
                if (t.lastTripMpg != null) put("lastTripMpg", t.lastTripMpg.toDouble())
                put("fuelPercent", t.fuelPercent)
                put("engineHealth", t.engineHealth)
                put("tireHealth", t.tireHealth)
                put("brakeHealth", t.brakeHealth)
                put("couplingHealth", t.couplingHealth)
                put(
                    "partHealths",
                    JSONObject().apply {
                        t.partHealths.forEach { (part, pct) -> put(part.storageKey, pct) }
                    },
                )
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeTrucks(raw: String): List<GarageTruck>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val chassisKey = o.optString("chassisType")
                val liveryKey = o.optString("livery")
                val catKey = o.optString("category")
                val axleKey = o.optString("axleConfig")
                val ratioKey = o.optString("rearAxleRatio")
                val sleeperKey = o.optString("sleeperPackage")
                val cablingKey = o.optString("cablingPackage")
                val maxCablingKey = o.optString("maxCablingTier")
                val tuningTierKey = o.optString("tuningTier")
                val policyKey = o.optString("dispatchPolicy")
                val nightKey = o.optString("nightWeatherPolicy")

                val upgArr = o.optJSONArray("installedUpgrades")
                val upgrades = buildSet {
                    if (upgArr != null) {
                        for (j in 0 until upgArr.length()) {
                            val key = upgArr.optString(j)
                            TruckUpgradeId.entries.firstOrNull { it.storageKey == key }?.let(::add)
                        }
                    }
                }
                val allowedAxles = o.optJSONArray("allowedAxles")?.let { a ->
                    buildSet {
                        for (j in 0 until a.length()) {
                            val k = a.optString(j)
                            AxleConfiguration.entries.firstOrNull { it.storageKey == k }?.let(::add)
                        }
                    }.ifEmpty { null }
                } ?: AxleConfiguration.entries.toSet()

                val allowedSleepers = o.optJSONArray("allowedSleepers")?.let { a ->
                    buildSet {
                        for (j in 0 until a.length()) {
                            val k = a.optString(j)
                            SleeperPackage.entries.firstOrNull { it.storageKey == k }?.let(::add)
                        }
                    }.ifEmpty { null }
                } ?: SleeperPackage.entries.toSet()

                val allowedTanks = o.optJSONArray("allowedTankCapacitiesGal")?.let { a ->
                    buildList {
                        for (j in 0 until a.length()) add(a.optInt(j, 240))
                    }.ifEmpty { null }
                } ?: listOf(180, 240, 320)

                val engH = o.optInt("engineHealth", 94)
                val tireH = o.optInt("tireHealth", 88)
                val brakeH = o.optInt("brakeHealth", 90)
                val coupH = o.optInt("couplingHealth", 95)

                val partObj = o.optJSONObject("partHealths")
                val partMap = if (partObj != null) {
                    val baseMap = defaultTruckPartMap(engH, tireH, brakeH, coupH).toMutableMap()
                    TruckPartType.entries.forEach { part ->
                        if (partObj.has(part.storageKey)) {
                            baseMap[part] = partObj.optInt(part.storageKey, 90).coerceIn(0, 100)
                        }
                    }
                    baseMap
                } else {
                    defaultTruckPartMap(engH, tireH, brakeH, coupH)
                }

                add(
                    GarageTruck(
                        id = o.getString("id"),
                        unitCode = o.getString("unitCode"),
                        name = o.getString("name"),
                        chassisClass = o.getString("chassisClass"),
                        powerSpec = o.getString("powerSpec"),
                        torqueSpec = o.getString("torqueSpec"),
                        baseMpg = o.getDouble("baseMpg").toFloat(),
                        baseFuelCapacityGal = o.getInt("baseFuelCapacityGal"),
                        tareWeightLbs = o.getInt("tareWeightLbs"),
                        baseGcwrLbs = o.getInt("baseGcwrLbs"),
                        odometerMiles = o.getInt("odometerMiles"),
                        dailyOverheadDollars = o.getInt("dailyOverheadDollars"),
                        chassisType = TruckChassisType.entries.firstOrNull { it.storageKey == chassisKey }
                            ?: TruckChassisType.AERO_SLEEPER,
                        livery = VehicleLivery.entries.firstOrNull { it.storageKey == liveryKey }
                            ?: VehicleLivery.FACTORY_STANDARD,
                        manufacturer = o.optString("manufacturer", "Freightliner").ifBlank { "Freightliner" },
                        originRegion = TruckRegion.entries.firstOrNull { it.name == o.optString("originRegion") }
                            ?: TruckRegion.AMERICAS,
                        category = TruckCategory.entries.firstOrNull { it.name == catKey }
                            ?: TruckCategory.AERO_LINEHAUL,
                        horsepower = o.optInt("horsepower", 505),
                        torqueLbFt = o.optInt("torqueLbFt", 1850),
                        dragCoeff = o.optDouble("dragCoeff", 0.56).toFloat(),
                        turningRadiusFt = o.optDouble("turningRadiusFt", 26.5).toFloat(),
                        reliabilityScore = o.optInt("reliabilityScore", 94),
                        partsCostFactor = o.optDouble("partsCostFactor", 1.0).toFloat(),
                        maxCruiseMph = o.optInt("maxCruiseMph", 65),
                        maxGovernorMph = o.optInt("maxGovernorMph", 75),
                        aCheckIntervalHours = o.optInt("aCheckIntervalHours", 400),
                        dockBayClass = o.optString("dockBayClass", "Highway Hub (>24 ft)").ifBlank { "Highway Hub (>24 ft)" },
                        tuningTier = TruckTuningTier.entries.firstOrNull { it.storageKey == tuningTierKey }
                            ?: TruckTuningTier.STAGE_3_FLAGSHIP,
                        allowedAxles = allowedAxles,
                        allowedSleepers = allowedSleepers,
                        allowedTankCapacitiesGal = allowedTanks,
                        maxCablingTier = CablingPackage.entries.firstOrNull { it.storageKey == maxCablingKey }
                            ?: CablingPackage.FULL_TELEMETRY_HYDRAULIC,
                        axleConfig = AxleConfiguration.entries.firstOrNull { it.storageKey == axleKey }
                            ?: AxleConfiguration.AXLE_6X4,
                        rearAxleRatio = RearAxleRatio.entries.firstOrNull { it.storageKey == ratioKey }
                            ?: RearAxleRatio.RATIO_325,
                        sleeperPackage = SleeperPackage.entries.firstOrNull { it.storageKey == sleeperKey }
                            ?: SleeperPackage.MID_SLEEPER,
                        cablingPackage = CablingPackage.entries.firstOrNull { it.storageKey == cablingKey }
                            ?: CablingPackage.STANDARD_7WAY,
                        attachedTrailerId = o.optString("attachedTrailerId").takeIf { it.isNotBlank() },
                        dispatchPolicy = DispatchPolicy.entries.firstOrNull { it.storageKey == policyKey }
                            ?: DispatchPolicy.BALANCED_LINEHAUL,
                        governorMph = o.optInt("governorMph", 65),
                        fuelReservePercent = o.optInt("fuelReservePercent", 25),
                        serviceThresholdPercent = o.optInt("serviceThresholdPercent", 80),
                        nightWeatherPolicy = NightWeatherPolicy.entries.firstOrNull { it.storageKey == nightKey }
                            ?: NightWeatherPolicy.ALL_HOURS,
                        autoDispatchEnabled = o.optBoolean("autoDispatchEnabled", true),
                        assignedDriverId = o.optString("assignedDriverId").takeIf { it.isNotBlank() },
                        deliveryEtaMinutes = o.optInt("deliveryEtaMinutes", 0),
                        installedUpgrades = upgrades,
                        fuelGallons = if (o.has("fuelGallons")) {
                            o.optDouble("fuelGallons", 180.0).toFloat()
                        } else {
                            val cap = o.getInt("baseFuelCapacityGal") + upgrades.sumOf { it.fuelCapBonusGal }
                            cap * (o.optInt("fuelPercent", 80) / 100f)
                        },
                        oilQuarts = o.optDouble("oilQuarts", 36.0).toFloat(),
                        lifetimeGallonsBurned = o.optDouble("lifetimeGallonsBurned", 0.0).toFloat(),
                        lastTripMpg = if (o.has("lastTripMpg")) o.optDouble("lastTripMpg").toFloat() else null,
                        engineHealth = engH,
                        tireHealth = tireH,
                        brakeHealth = brakeH,
                        couplingHealth = coupH,
                        partHealths = partMap,
                    ),
                )
            }
        }
    }.getOrNull()

    private fun encodeTrailers(trailers: List<GarageTrailer>): String {
        val arr = JSONArray()
        trailers.forEach { t ->
            val obj = JSONObject().apply {
                put("id", t.id)
                put("unitCode", t.unitCode)
                put("name", t.name)
                put("category", t.category)
                put("capacityLabel", t.capacityLabel)
                put("tareWeightLbs", t.tareWeightLbs)
                put("maxPayloadLbs", t.maxPayloadLbs)
                put("dailyOverheadDollars", t.dailyOverheadDollars)
                put("bodyType", t.bodyType.storageKey)
                put("livery", t.livery.storageKey)
                put("cargoMode", t.cargoMode.storageKey)
                put("tireRule", t.tireRule.storageKey)
                put("yardAutoPool", t.yardAutoPool)
                put("bodyHealth", t.bodyHealth)
                put("axleBrakeHealth", t.axleBrakeHealth)
                put("tireHealth", t.tireHealth)
                put("dotDaysRemaining", t.dotDaysRemaining)
                put("deliveryEtaMinutes", t.deliveryEtaMinutes)
                put(
                    "partHealths",
                    JSONObject().apply {
                        t.partHealths.forEach { (part, pct) -> put(part.storageKey, pct) }
                    },
                )
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeTrailers(raw: String): List<GarageTrailer>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val bodyKey = o.optString("bodyType")
                val bodyType = TrailerBodyType.entries.firstOrNull { it.storageKey == bodyKey }
                    ?: TrailerBodyType.DRY_VAN
                val liveryKey = o.optString("livery")
                val cargoKey = o.optString("cargoMode")
                val tireKey = o.optString("tireRule")
                val bodyH = o.optInt("bodyHealth", 94)
                val axleH = o.optInt("axleBrakeHealth", 88)
                val tireH = o.optInt("tireHealth", 85)
                val partObj = o.optJSONObject("partHealths")
                val partMap = if (partObj != null) {
                    val baseMap = defaultTrailerPartMap(bodyH, axleH, tireH).toMutableMap()
                    TrailerPartType.entries.forEach { part ->
                        if (partObj.has(part.storageKey)) {
                            baseMap[part] = partObj.optInt(part.storageKey, 90).coerceIn(0, 100)
                        }
                    }
                    baseMap
                } else {
                    defaultTrailerPartMap(bodyH, axleH, tireH)
                }

                add(
                    GarageTrailer(
                        id = o.getString("id"),
                        unitCode = o.getString("unitCode"),
                        name = o.getString("name"),
                        category = o.getString("category"),
                        capacityLabel = o.getString("capacityLabel"),
                        tareWeightLbs = o.getInt("tareWeightLbs"),
                        maxPayloadLbs = o.getInt("maxPayloadLbs"),
                        dailyOverheadDollars = o.getInt("dailyOverheadDollars"),
                        bodyType = bodyType,
                        livery = VehicleLivery.entries.firstOrNull { it.storageKey == liveryKey }
                            ?: VehicleLivery.FACTORY_STANDARD,
                        cargoMode = TrailerCargoMode.entries.firstOrNull {
                            it.storageKey == cargoKey && it.forBodyType == bodyType
                        } ?: TrailerCargoMode.entries.first { it.forBodyType == bodyType },
                        tireRule = TrailerTireRule.entries.firstOrNull { it.storageKey == tireKey }
                            ?: TrailerTireRule.STANDARD_100_PSI,
                        yardAutoPool = o.optBoolean("yardAutoPool", true),
                        bodyHealth = bodyH,
                        axleBrakeHealth = axleH,
                        tireHealth = tireH,
                        dotDaysRemaining = o.optInt("dotDaysRemaining", 45),
                        deliveryEtaMinutes = o.optInt("deliveryEtaMinutes", 0),
                        partHealths = partMap,
                    ),
                )
            }
        }
    }.getOrNull()

    private fun encodeFuelStorage(state: FuelStorageState): String {
        val ordersArr = JSONArray()
        state.recentOrders.forEach { rec ->
            ordersArr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("dieselGallons", rec.dieselGallons)
                    put("oilQuarts", rec.oilQuarts)
                    put("totalPaidDollars", rec.totalPaidDollars)
                    put("tierLabel", rec.tierLabel)
                    put("effectiveDieselUnitPrice", rec.effectiveDieselUnitPrice.toDouble())
                },
            )
        }
        return JSONObject().apply {
            put("dieselTankTier", state.dieselTankTier.storageKey)
            put("dieselGallons", state.dieselGallons.toDouble())
            put("dieselAvgCostPerGal", state.dieselAvgCostPerGal.toDouble())
            put("oilTankTier", state.oilTankTier.storageKey)
            put("oilQuarts", state.oilQuarts.toDouble())
            put("oilAvgCostPerQt", state.oilAvgCostPerQt.toDouble())
            put("dieselSpotPricePerGal", state.dieselSpotPricePerGal.toDouble())
            put("oilSpotPricePerQt", state.oilSpotPricePerQt.toDouble())
            put("quoteCycleIndex", state.quoteCycleIndex)
            put("totalGallonsOrdered", state.totalGallonsOrdered)
            put("totalQuartsOrdered", state.totalQuartsOrdered)
            put("totalGallonsBurned", state.totalGallonsBurned.toDouble())
            put("totalMilesSimulated", state.totalMilesSimulated)
            put("recentOrders", ordersArr)
        }.toString()
    }

    private fun decodeFuelStorage(raw: String): FuelStorageState? = runCatching {
        val o = JSONObject(raw)
        val dieselTierKey = o.optString("dieselTankTier")
        val oilTierKey = o.optString("oilTankTier")
        val ordersArr = o.optJSONArray("recentOrders")
        val orders = buildList {
            if (ordersArr != null) {
                for (i in 0 until ordersArr.length()) {
                    val rec = ordersArr.getJSONObject(i)
                    add(
                        FuelOrderDeliveryRecord(
                            id = rec.optString("id", "ord_$i"),
                            dieselGallons = rec.optInt("dieselGallons", 0),
                            oilQuarts = rec.optInt("oilQuarts", 0),
                            totalPaidDollars = rec.optInt("totalPaidDollars", 0),
                            tierLabel = rec.optString("tierLabel", "Terminal Delivery"),
                            effectiveDieselUnitPrice = rec.optDouble("effectiveDieselUnitPrice", 3.42).toFloat(),
                        ),
                    )
                }
            }
        }
        FuelStorageState(
            dieselTankTier = FuelTankTier.entries.firstOrNull { it.storageKey == dieselTierKey }
                ?: FuelTankTier.TIER_1_5000,
            dieselGallons = o.optDouble("dieselGallons", 1_250.0).toFloat().coerceAtLeast(0f),
            dieselAvgCostPerGal = o.optDouble("dieselAvgCostPerGal", 3.48).toFloat(),
            oilTankTier = OilDrumTier.entries.firstOrNull { it.storageKey == oilTierKey }
                ?: OilDrumTier.DRUM_200_QT,
            oilQuarts = o.optDouble("oilQuarts", 64.0).toFloat().coerceAtLeast(0f),
            oilAvgCostPerQt = o.optDouble("oilAvgCostPerQt", 6.10).toFloat(),
            dieselSpotPricePerGal = o.optDouble("dieselSpotPricePerGal", 3.42).toFloat(),
            oilSpotPricePerQt = o.optDouble("oilSpotPricePerQt", 5.85).toFloat(),
            quoteCycleIndex = o.optInt("quoteCycleIndex", 0),
            totalGallonsOrdered = o.optInt("totalGallonsOrdered", 0),
            totalQuartsOrdered = o.optInt("totalQuartsOrdered", 0),
            totalGallonsBurned = o.optDouble("totalGallonsBurned", 0.0).toFloat(),
            totalMilesSimulated = o.optInt("totalMilesSimulated", 0),
            recentOrders = orders,
        )
    }.getOrNull()

    private fun encodeSpareParts(inventory: Map<String, Int>): String =
        JSONObject().apply {
            inventory.filterValues { it > 0 }.forEach { (k, v) -> put(k, v) }
        }.toString()

    private fun decodeSpareParts(raw: String): Map<String, Int>? = runCatching {
        val obj = JSONObject(raw)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val qty = obj.optInt(key, 0)
                if (qty > 0) put(key, qty)
            }
        }
    }.getOrNull()

    companion object {
        private val KEY_TRUCKS_JSON = stringPreferencesKey("owned_trucks_json")
        private val KEY_TRAILERS_JSON = stringPreferencesKey("owned_trailers_json")
        private val KEY_FUEL_STORAGE_JSON = stringPreferencesKey("fuel_storage_json")
        private val KEY_SPARE_PARTS_JSON = stringPreferencesKey("spare_parts_inventory_json")
    }
}

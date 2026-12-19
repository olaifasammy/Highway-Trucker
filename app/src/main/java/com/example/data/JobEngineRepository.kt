package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.garage.FleetDriver
import com.example.ui.garage.TrailerBodyType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

interface JobEngineRepository {
    val jobEngineState: Flow<PersistedJobEngineState>
    suspend fun enqueueJob(job: QueuedFreightJob): Boolean
    suspend fun startDispatch(queuedJobId: String?, dispatch: DispatchedJob)
    suspend fun updateActiveDispatches(dispatches: List<DispatchedJob>)
    suspend fun completeDispatch(dispatchId: String, record: CompletedJobRecord)
    suspend fun appendLog(entry: CentralLogEntry)
    suspend fun addHiredDriver(driver: FleetDriver)
    suspend fun recordTaxesSettled()
    suspend fun recordExpense(amountDollars: Int)
    suspend fun clearAll()
}

private val Context.jobEngineDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "highway_trucker_job_engine_prefs",
)

class DataStoreJobEngineRepository(
    private val context: Context,
) : JobEngineRepository {

    override val jobEngineState: Flow<PersistedJobEngineState> =
        context.jobEngineDataStore.data.map { prefs ->
            val queued = prefs[KEY_QUEUED_JOBS]?.let(::decodeQueuedJobs) ?: emptyList()
            val active = prefs[KEY_ACTIVE_DISPATCHES]?.let(::decodeActiveDispatches) ?: emptyList()
            val completed = prefs[KEY_COMPLETED_JOBS]?.let(::decodeCompletedJobs) ?: emptyList()
            val logs = prefs[KEY_CENTRAL_LOGS]?.let(::decodeCentralLogs) ?: emptyList()
            val drivers = prefs[KEY_HIRED_DRIVERS]?.let(::decodeHiredDrivers) ?: emptyList()
            PersistedJobEngineState(
                queuedJobs = queued,
                activeDispatches = active,
                completedJobs = completed,
                centralLogs = logs,
                hiredDrivers = drivers,
                accruedIftaFuelTaxDollars = prefs[KEY_ACCRUED_IFTA_TAX] ?: 0,
                accruedMileageTaxDollars = prefs[KEY_ACCRUED_MILEAGE_TAX] ?: 0,
                totalRevenueDollars = prefs[KEY_TOTAL_REVENUE] ?: 0,
                totalExpensesDollars = prefs[KEY_TOTAL_EXPENSES] ?: 0,
            )
        }

    override suspend fun enqueueJob(job: QueuedFreightJob): Boolean {
        var added = false
        context.jobEngineDataStore.edit { prefs ->
            val currentQueued = prefs[KEY_QUEUED_JOBS]?.let(::decodeQueuedJobs) ?: emptyList()
            val currentActive = prefs[KEY_ACTIVE_DISPATCHES]?.let(::decodeActiveDispatches) ?: emptyList()
            val duplicate = currentQueued.any { it.externalRefId == job.externalRefId } ||
                currentActive.any { it.queuedJobId == job.id || it.bolNumber == job.externalRefId }
            if (!duplicate) {
                prefs[KEY_QUEUED_JOBS] = encodeQueuedJobs(listOf(job) + currentQueued)
                added = true
            }
        }
        return added
    }

    override suspend fun startDispatch(queuedJobId: String?, dispatch: DispatchedJob) {
        context.jobEngineDataStore.edit { prefs ->
            val currentQueued = prefs[KEY_QUEUED_JOBS]?.let(::decodeQueuedJobs) ?: emptyList()
            val currentActive = prefs[KEY_ACTIVE_DISPATCHES]?.let(::decodeActiveDispatches) ?: emptyList()
            val updatedQueued = if (queuedJobId != null) {
                currentQueued.filterNot { it.id == queuedJobId }
            } else {
                currentQueued
            }
            prefs[KEY_QUEUED_JOBS] = encodeQueuedJobs(updatedQueued)
            prefs[KEY_ACTIVE_DISPATCHES] = encodeActiveDispatches(listOf(dispatch) + currentActive)
            val currentLogs = prefs[KEY_CENTRAL_LOGS]?.let(::decodeCentralLogs) ?: emptyList()
            val logEntry = CentralLogEntry(
                id = "log_${System.currentTimeMillis()}_${dispatch.id.take(4)}",
                day = dispatch.dispatchedDay,
                timestampMillis = System.currentTimeMillis(),
                category = "DISPATCH",
                title = "Dispatched ${dispatch.truckUnit} · ${dispatch.title}",
                detail = "${dispatch.origin} → ${dispatch.destination} · Driver: ${dispatch.driverName}",
                amountDollars = dispatch.grossPayoutDollars,
            )
            prefs[KEY_CENTRAL_LOGS] = encodeCentralLogs((listOf(logEntry) + currentLogs).take(80))
        }
    }

    override suspend fun updateActiveDispatches(dispatches: List<DispatchedJob>) {
        context.jobEngineDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_DISPATCHES] = encodeActiveDispatches(dispatches)
        }
    }

    override suspend fun completeDispatch(dispatchId: String, record: CompletedJobRecord) {
        context.jobEngineDataStore.edit { prefs ->
            val currentActive = prefs[KEY_ACTIVE_DISPATCHES]?.let(::decodeActiveDispatches) ?: emptyList()
            val currentCompleted = prefs[KEY_COMPLETED_JOBS]?.let(::decodeCompletedJobs) ?: emptyList()
            prefs[KEY_ACTIVE_DISPATCHES] = encodeActiveDispatches(currentActive.filterNot { it.id == dispatchId })
            prefs[KEY_COMPLETED_JOBS] = encodeCompletedJobs((listOf(record) + currentCompleted).take(40))
            prefs[KEY_ACCRUED_IFTA_TAX] = (prefs[KEY_ACCRUED_IFTA_TAX] ?: 0) + record.iftaTaxDollars
            prefs[KEY_ACCRUED_MILEAGE_TAX] = (prefs[KEY_ACCRUED_MILEAGE_TAX] ?: 0) + record.mileageTaxDollars
            prefs[KEY_TOTAL_REVENUE] = (prefs[KEY_TOTAL_REVENUE] ?: 0) + record.grossPayoutDollars
            prefs[KEY_TOTAL_EXPENSES] = (prefs[KEY_TOTAL_EXPENSES] ?: 0) + record.fuelCostDollars + record.driverWageDollars
            val currentLogs = prefs[KEY_CENTRAL_LOGS]?.let(::decodeCentralLogs) ?: emptyList()
            val logEntry = CentralLogEntry(
                id = "log_${System.currentTimeMillis()}_${record.id.take(4)}",
                day = record.completedDay,
                timestampMillis = System.currentTimeMillis(),
                category = "DELIVERY",
                title = "Delivered ${record.title}",
                detail = "${record.truckUnit} · ${record.driverName} · ${record.distanceMiles} mi",
                amountDollars = record.netProfitDollars,
            )
            prefs[KEY_CENTRAL_LOGS] = encodeCentralLogs((listOf(logEntry) + currentLogs).take(80))
        }
    }

    override suspend fun appendLog(entry: CentralLogEntry) {
        context.jobEngineDataStore.edit { prefs ->
            val current = prefs[KEY_CENTRAL_LOGS]?.let(::decodeCentralLogs) ?: emptyList()
            prefs[KEY_CENTRAL_LOGS] = encodeCentralLogs((listOf(entry) + current).take(80))
        }
    }

    override suspend fun addHiredDriver(driver: FleetDriver) {
        context.jobEngineDataStore.edit { prefs ->
            val current = prefs[KEY_HIRED_DRIVERS]?.let(::decodeHiredDrivers) ?: emptyList()
            if (current.none { it.id == driver.id || it.name.equals(driver.name, ignoreCase = true) }) {
                prefs[KEY_HIRED_DRIVERS] = encodeHiredDrivers(current + driver)
                val currentLogs = prefs[KEY_CENTRAL_LOGS]?.let(::decodeCentralLogs) ?: emptyList()
                val logEntry = CentralLogEntry(
                    id = "log_${System.currentTimeMillis()}_${driver.id.take(4)}",
                    day = 1,
                    timestampMillis = System.currentTimeMillis(),
                    category = "HR",
                    title = "Hired CDL Driver ${driver.name}",
                    detail = "${driver.specialty} · $${driver.dailyWageDollars}/day",
                )
                prefs[KEY_CENTRAL_LOGS] = encodeCentralLogs((listOf(logEntry) + currentLogs).take(80))
            }
        }
    }

    override suspend fun recordTaxesSettled() {
        context.jobEngineDataStore.edit { prefs ->
            val taxPaid = (prefs[KEY_ACCRUED_IFTA_TAX] ?: 0) + (prefs[KEY_ACCRUED_MILEAGE_TAX] ?: 0)
            prefs[KEY_ACCRUED_IFTA_TAX] = 0
            prefs[KEY_ACCRUED_MILEAGE_TAX] = 0
            prefs[KEY_TOTAL_EXPENSES] = (prefs[KEY_TOTAL_EXPENSES] ?: 0) + taxPaid
        }
    }

    override suspend fun recordExpense(amountDollars: Int) {
        if (amountDollars <= 0) return
        context.jobEngineDataStore.edit { prefs ->
            prefs[KEY_TOTAL_EXPENSES] = (prefs[KEY_TOTAL_EXPENSES] ?: 0) + amountDollars
        }
    }

    override suspend fun clearAll() {
        context.jobEngineDataStore.edit { prefs -> prefs.clear() }
    }

    private fun encodeQueuedJobs(list: List<QueuedFreightJob>): String {
        val arr = JSONArray()
        list.forEach { j ->
            arr.put(
                JSONObject().apply {
                    put("id", j.id)
                    put("source", j.source.name)
                    put("externalRefId", j.externalRefId)
                    put("title", j.title)
                    put("shipperOrDepartment", j.shipperOrDepartment)
                    put("cargoSummary", j.cargoSummary)
                    put("origin", j.origin)
                    put("destination", j.destination)
                    put("distanceMiles", j.distanceMiles)
                    put("weightLbs", j.weightLbs)
                    put("basePayoutDollars", j.basePayoutDollars)
                    j.requiredPermit?.let { put("requiredPermit", it.name) }
                    j.recommendedTrailerType?.let { put("recommendedTrailerType", it.name) }
                    put("isBonded", j.isBonded)
                    put("minSafetyScore", j.minSafetyScore)
                    put("acceptedAtMillis", j.acceptedAtMillis)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeQueuedJobs(raw: String): List<QueuedFreightJob>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    QueuedFreightJob(
                        id = o.getString("id"),
                        source = JobSource.entries.firstOrNull { it.name == o.optString("source") } ?: JobSource.FREIGHT_DOCK,
                        externalRefId = o.optString("externalRefId", o.getString("id")),
                        title = o.getString("title"),
                        shipperOrDepartment = o.optString("shipperOrDepartment", "Regional Shipper"),
                        cargoSummary = o.optString("cargoSummary", ""),
                        origin = o.optString("origin", "Metro Hub"),
                        destination = o.optString("destination", "Outstation"),
                        distanceMiles = o.optInt("distanceMiles", 100),
                        weightLbs = o.optInt("weightLbs", 20_000),
                        basePayoutDollars = o.optInt("basePayoutDollars", 1_500),
                        requiredPermit = o.optString("requiredPermit").takeIf { it.isNotBlank() }?.let { name ->
                            CityPermitType.entries.firstOrNull { it.name == name }
                        },
                        recommendedTrailerType = o.optString("recommendedTrailerType").takeIf { it.isNotBlank() }?.let { name ->
                            TrailerBodyType.entries.firstOrNull { it.name == name }
                        },
                        isBonded = o.optBoolean("isBonded", false),
                        minSafetyScore = o.optInt("minSafetyScore", 60),
                        acceptedAtMillis = o.optLong("acceptedAtMillis", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }.getOrNull()

    private fun encodeActiveDispatches(list: List<DispatchedJob>): String {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("queuedJobId", d.queuedJobId)
                    put("bolNumber", d.bolNumber)
                    put("source", d.source.name)
                    put("title", d.title)
                    put("cargoSummary", d.cargoSummary)
                    put("origin", d.origin)
                    put("destination", d.destination)
                    put("driverId", d.driverId)
                    put("driverName", d.driverName)
                    put("driverWageDollars", d.driverWageDollars)
                    put("truckId", d.truckId)
                    put("truckUnit", d.truckUnit)
                    d.trailerId?.let { put("trailerId", it) }
                    d.trailerUnit?.let { put("trailerUnit", it) }
                    put("distanceMiles", d.distanceMiles)
                    put("weightLbs", d.weightLbs)
                    put("milesCompleted", d.milesCompleted)
                    put("progressFraction", d.progressFraction.toDouble())
                    put("etaMinutesTotal", d.etaMinutesTotal)
                    put("etaMinutesRemaining", d.etaMinutesRemaining)
                    put("grossPayoutDollars", d.grossPayoutDollars)
                    put("estimatedFuelBurnGal", d.estimatedFuelBurnGal.toDouble())
                    put("fuelBurnedSoFarGal", d.fuelBurnedSoFarGal.toDouble())
                    put("estimatedOilBurnQt", d.estimatedOilBurnQt.toDouble())
                    put("oilBurnedSoFarQt", d.oilBurnedSoFarQt.toDouble())
                    put("estimatedMpg", d.estimatedMpg.toDouble())
                    put("enRouteRefuelGallons", d.enRouteRefuelGallons.toDouble())
                    put("enRouteRefuelCostDollars", d.enRouteRefuelCostDollars)
                    put("status", d.status.name)
                    put("startedAtMillis", d.startedAtMillis)
                    put("lastTickAtMillis", d.lastTickAtMillis)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeActiveDispatches(raw: String): List<DispatchedJob>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DispatchedJob(
                        id = o.getString("id"),
                        queuedJobId = o.optString("queuedJobId", ""),
                        bolNumber = o.getString("bolNumber"),
                        source = JobSource.entries.firstOrNull { it.name == o.optString("source") } ?: JobSource.FREIGHT_DOCK,
                        title = o.optString("title", "Freight Dispatch"),
                        cargoSummary = o.optString("cargoSummary", ""),
                        origin = o.optString("origin", "HQ Terminal"),
                        destination = o.optString("destination", "Destination"),
                        driverId = o.optString("driverId", ""),
                        driverName = o.getString("driverName"),
                        driverWageDollars = o.optInt("driverWageDollars", 250),
                        truckId = o.optString("truckId", ""),
                        truckUnit = o.getString("truckUnit"),
                        trailerId = o.optString("trailerId").takeIf { it.isNotBlank() },
                        trailerUnit = o.optString("trailerUnit").takeIf { it.isNotBlank() },
                        distanceMiles = o.optInt("distanceMiles", 100),
                        weightLbs = o.optInt("weightLbs", 20_000),
                        milesCompleted = o.optInt("milesCompleted", 0),
                        progressFraction = o.optDouble("progressFraction", 0.0).toFloat(),
                        etaMinutesTotal = o.optInt("etaMinutesTotal", 120),
                        etaMinutesRemaining = o.optInt("etaMinutesRemaining", 120),
                        grossPayoutDollars = o.optInt("grossPayoutDollars", 2_000),
                        estimatedFuelBurnGal = o.optDouble("estimatedFuelBurnGal", 18.0).toFloat(),
                        fuelBurnedSoFarGal = o.optDouble("fuelBurnedSoFarGal", 0.0).toFloat(),
                        estimatedOilBurnQt = o.optDouble("estimatedOilBurnQt", 0.25).toFloat(),
                        oilBurnedSoFarQt = o.optDouble("oilBurnedSoFarQt", 0.0).toFloat(),
                        estimatedMpg = o.optDouble("estimatedMpg", 7.2).toFloat(),
                        enRouteRefuelGallons = o.optDouble("enRouteRefuelGallons", 0.0).toFloat(),
                        enRouteRefuelCostDollars = o.optInt("enRouteRefuelCostDollars", 0),
                        status = DispatchJobStatus.entries.firstOrNull { it.name == o.optString("status") } ?: DispatchJobStatus.EN_ROUTE,
                        startedAtMillis = o.optLong("startedAtMillis", System.currentTimeMillis()),
                        lastTickAtMillis = o.optLong("lastTickAtMillis", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }.getOrNull()

    private fun encodeCompletedJobs(list: List<CompletedJobRecord>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("bolNumber", r.bolNumber)
                    put("source", r.source.name)
                    put("title", r.title)
                    put("driverName", r.driverName)
                    put("truckUnit", r.truckUnit)
                    r.trailerUnit?.let { put("trailerUnit", it) }
                    put("distanceMiles", r.distanceMiles)
                    put("grossPayoutDollars", r.grossPayoutDollars)
                    put("fuelCostDollars", r.fuelCostDollars)
                    put("driverWageDollars", r.driverWageDollars)
                    put("netProfitDollars", r.netProfitDollars)
                    put("fuelBurnedGal", r.fuelBurnedGal.toDouble())
                    put("iftaTaxDollars", r.iftaTaxDollars)
                    put("mileageTaxDollars", r.mileageTaxDollars)
                    put("completedDay", r.completedDay)
                    put("completedAtMillis", r.completedAtMillis)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeCompletedJobs(raw: String): List<CompletedJobRecord>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CompletedJobRecord(
                        id = o.getString("id"),
                        bolNumber = o.getString("bolNumber"),
                        source = JobSource.entries.firstOrNull { it.name == o.optString("source") } ?: JobSource.FREIGHT_DOCK,
                        title = o.optString("title", "Delivered Freight"),
                        driverName = o.getString("driverName"),
                        truckUnit = o.getString("truckUnit"),
                        trailerUnit = o.optString("trailerUnit").takeIf { it.isNotBlank() },
                        distanceMiles = o.optInt("distanceMiles", 100),
                        grossPayoutDollars = o.optInt("grossPayoutDollars", 0),
                        fuelCostDollars = o.optInt("fuelCostDollars", 0),
                        driverWageDollars = o.optInt("driverWageDollars", 0),
                        netProfitDollars = o.optInt("netProfitDollars", 0),
                        fuelBurnedGal = o.optDouble("fuelBurnedGal", 15.0).toFloat(),
                        iftaTaxDollars = o.optInt("iftaTaxDollars", 0),
                        mileageTaxDollars = o.optInt("mileageTaxDollars", 0),
                        completedDay = o.optInt("completedDay", 1),
                        completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }.getOrNull()

    private fun encodeCentralLogs(list: List<CentralLogEntry>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("day", e.day)
                    put("timestampMillis", e.timestampMillis)
                    put("category", e.category)
                    put("title", e.title)
                    put("detail", e.detail)
                    if (e.amountDollars != null) put("amountDollars", e.amountDollars)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeCentralLogs(raw: String): List<CentralLogEntry>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CentralLogEntry(
                        id = o.getString("id"),
                        day = o.optInt("day", 1),
                        timestampMillis = o.optLong("timestampMillis", 0L),
                        category = o.optString("category", "OPS"),
                        title = o.getString("title"),
                        detail = o.optString("detail", ""),
                        amountDollars = if (o.has("amountDollars")) o.getInt("amountDollars") else null,
                    ),
                )
            }
        }
    }.getOrNull()

    private fun encodeHiredDrivers(list: List<FleetDriver>): String {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("name", d.name)
                    put("specialty", d.specialty)
                    put("safetyScore", d.safetyScore)
                    put("dailyWageDollars", d.dailyWageDollars)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeHiredDrivers(raw: String): List<FleetDriver>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    FleetDriver(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        specialty = o.optString("specialty", "Linehaul Certified"),
                        safetyScore = o.optInt("safetyScore", 90),
                        dailyWageDollars = o.optInt("dailyWageDollars", 320),
                    ),
                )
            }
        }
    }.getOrNull()

    companion object {
        private val KEY_QUEUED_JOBS = stringPreferencesKey("queued_jobs_json")
        private val KEY_ACTIVE_DISPATCHES = stringPreferencesKey("active_dispatches_json")
        private val KEY_COMPLETED_JOBS = stringPreferencesKey("completed_jobs_json")
        private val KEY_CENTRAL_LOGS = stringPreferencesKey("central_logs_json")
        private val KEY_HIRED_DRIVERS = stringPreferencesKey("hired_drivers_json")
        private val KEY_ACCRUED_IFTA_TAX = intPreferencesKey("accrued_ifta_tax")
        private val KEY_ACCRUED_MILEAGE_TAX = intPreferencesKey("accrued_mileage_tax")
        private val KEY_TOTAL_REVENUE = intPreferencesKey("total_revenue")
        private val KEY_TOTAL_EXPENSES = intPreferencesKey("total_expenses")
    }
}

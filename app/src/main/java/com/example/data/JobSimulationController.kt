package com.example.data

import com.example.ui.garage.GarageTrailer
import com.example.ui.garage.GarageTruck
import com.example.ui.fuel.previewDynamicTripSimulation
import com.example.ui.garage.TrailerPartType
import com.example.ui.garage.TruckPartType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Real-time persistent Game & Dispatch Simulation Engine.
 * Handles route dispatch validation, periodic telemetry ticks, fuel/oil consumption,
 * odometer & wear updates, tax accrual, driver wages, and capital settlement.
 */
class JobSimulationController(
    private val jobEngineRepository: JobEngineRepository,
    private val companyRepository: CompanyRepository,
    private val garageRepository: GarageRepository,
    private val cityHallRepository: CityHallRepository,
    private val bankRepository: BankRepository? = null,
) {
    private val simulationMutex = Mutex()
    private var tickerJob: Job? = null
    private var simSecondsIntoDay: Int = 0

    private var simSecondsIntoDeliveryMin: Int = 0

    fun start(scope: CoroutineScope) {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                companyRepository.activeCompany.first() ?: continue
                // 3x real-life speed: every 1 real second advances the simulation by 3 sim-seconds (1 day = 8 real hours)
                val engineState = jobEngineRepository.jobEngineState.first()
                if (engineState.activeDispatches.any { it.status == DispatchJobStatus.EN_ROUTE }) {
                    advanceTimeSeconds(simSeconds = 3)
                }
                simSecondsIntoDeliveryMin += 3
                if (simSecondsIntoDeliveryMin >= 60) {
                    simSecondsIntoDeliveryMin -= 60
                    tickPendingAssetDeliveries()
                }
                simSecondsIntoDay += 3
                if (simSecondsIntoDay >= 86_400) {
                    simSecondsIntoDay -= 86_400
                    val bankRepo = bankRepository
                    if (bankRepo != null) {
                        runCatching { settleAutomaticDayRollover(bankRepo) }
                    } else {
                        companyRepository.advanceDay()
                    }
                }
            }
        }
    }

    private suspend fun settleAutomaticDayRollover(bankRepo: BankRepository) = simulationMutex.withLock {
        val companyBefore = companyRepository.activeCompany.first() ?: return@withLock
        val previousDay = companyBefore.day

        val garageState = garageRepository.garageState.first()
        val fleetDailyOverhead = garageState.trucks.sumOf { it.dailyOverheadDollars } +
            garageState.trailers.sumOf { it.dailyOverheadDollars }
        if (fleetDailyOverhead > 0) {
            companyRepository.spendCapital(fleetDailyOverhead)
        }

        val bankState = bankRepo.bankState.first()
        bankState.activeLoans.forEach { loan ->
            val installment = minOf(loan.dailyInstallmentDollars, loan.remainingDollars).coerceAtLeast(0)
            if (installment > 0 && companyRepository.spendCapital(installment)) {
                val isPayoff = installment >= loan.remainingDollars
                bankRepo.recordLoanPayment(
                    loanId = loan.id,
                    paymentAmountDollars = installment,
                    isFullPayoff = isPayoff,
                    transaction = BankTransaction(
                        id = UUID.randomUUID().toString(),
                        bank = loan.bank,
                        type = if (isPayoff) BankTransactionType.LOAN_PAYOFF else BankTransactionType.LOAN_PAYMENT,
                        title = if (isPayoff) "${loan.title} (Final)" else "${loan.title} (Daily)",
                        amountDollars = installment,
                        isCredit = false,
                        day = previousDay,
                    ),
                )
            }
        }

        if (bankState.metroSavingsDollars > 0) {
            val metroDaily = ((bankState.metroSavingsDollars * (PartnerBank.METRO_COMMERCIAL.savingsApyPercent / 100.0)) / 365.0)
                .roundToInt()
            if (metroDaily >= 1) {
                bankRepo.adjustSavings(
                    bank = PartnerBank.METRO_COMMERCIAL,
                    deltaDollars = metroDaily,
                    transaction = BankTransaction(
                        id = UUID.randomUUID().toString(),
                        bank = PartnerBank.METRO_COMMERCIAL,
                        type = BankTransactionType.INTEREST_CREDIT,
                        title = "Daily Treasury Yield",
                        amountDollars = metroDaily,
                        isCredit = true,
                        day = previousDay,
                    ),
                )
            }
        }
        if (bankState.continentalSavingsDollars > 0) {
            val contDaily = ((bankState.continentalSavingsDollars * (PartnerBank.CONTINENTAL_TRUST.savingsApyPercent / 100.0)) / 365.0)
                .roundToInt()
            if (contDaily >= 1) {
                bankRepo.adjustSavings(
                    bank = PartnerBank.CONTINENTAL_TRUST,
                    deltaDollars = contDaily,
                    transaction = BankTransaction(
                        id = UUID.randomUUID().toString(),
                        bank = PartnerBank.CONTINENTAL_TRUST,
                        type = BankTransactionType.INTEREST_CREDIT,
                        title = "Daily Treasury Yield",
                        amountDollars = contDaily,
                        isCredit = true,
                        day = previousDay,
                    ),
                )
            }
        }

        val updatedTrailers = garageState.trailers.map { trailer ->
            trailer.copy(dotDaysRemaining = (trailer.dotDaysRemaining - 1).coerceAtLeast(0))
        }
        garageRepository.saveTrailers(updatedTrailers)
        companyRepository.advanceDay()
    }

    suspend fun dispatchQueuedJob(
        queuedJobId: String,
        truckId: String,
        driverId: String,
    ): Result<DispatchedJob> = simulationMutex.withLock {
        val engineState = jobEngineRepository.jobEngineState.first()
        val garageState = garageRepository.garageState.first()
        val cityHallState = cityHallRepository.cityHallState.first()
        val companyProfile = companyRepository.activeCompany.first()

        val job = engineState.queuedJobs.firstOrNull { it.id == queuedJobId }
            ?: return@withLock Result.failure(IllegalStateException("Queued job is no longer available."))
        val truck = garageState.trucks.firstOrNull { it.id == truckId }
            ?: return@withLock Result.failure(IllegalStateException("Selected tractor was not found in fleet."))
        val trailer = truck.attachedTrailerId?.let { tid -> garageState.trailers.firstOrNull { it.id == tid } }
        val allDrivers = mergeFleetDrivers(engineState.hiredDrivers)
        val driver = allDrivers.firstOrNull { it.id == driverId }
            ?: return@withLock Result.failure(IllegalStateException("Selected driver was not found on roster."))

        val safetyScore = calculateCarrierSafetyScore(cityHallState, garageState)
        val feasibility = evaluateDispatchFeasibility(
            job = job,
            truck = truck,
            trailer = trailer,
            driver = driver,
            cityHallState = cityHallState,
            activeDispatches = engineState.activeDispatches,
            safetyScore = safetyScore,
            fuelStorage = garageState.fuelStorage,
            fuelSurchargePassThrough = companyProfile?.fuelSurchargePassThrough ?: true,
            dotComplianceMode = companyProfile?.dotComplianceMode ?: "Balanced",
        )

        if (!feasibility.canDispatch) {
            return@withLock Result.failure(IllegalStateException(feasibility.blockers.first()))
        }

        val loadFraction = if (trailer != null && trailer.maxPayloadLbs > 0) {
            (job.weightLbs.toFloat() / trailer.maxPayloadLbs.toFloat()).coerceIn(0.15f, 1.0f)
        } else {
            0.5f
        }
        val sim = previewDynamicTripSimulation(
            truck = truck,
            attachedTrailer = trailer,
            miles = job.distanceMiles.coerceAtLeast(15),
            loadFraction = loadFraction,
        )

        val bolNumber = "BOL-${(100_000..999_999).random()}"
        val now = System.currentTimeMillis()
        val dispatch = DispatchedJob(
            id = UUID.randomUUID().toString(),
            queuedJobId = job.id,
            bolNumber = bolNumber,
            source = job.source,
            title = job.title,
            cargoSummary = job.cargoSummary,
            origin = job.origin,
            destination = job.destination,
            driverId = driver.id,
            driverName = driver.name,
            driverWageDollars = feasibility.driverWageDollars,
            truckId = truck.id,
            truckUnit = truck.unitCode,
            trailerId = trailer?.id,
            trailerUnit = trailer?.unitCode,
            distanceMiles = job.distanceMiles,
            weightLbs = job.weightLbs,
            milesCompleted = 0,
            progressFraction = 0f,
            etaMinutesTotal = feasibility.etaMinutes,
            etaMinutesRemaining = feasibility.etaMinutes,
            grossPayoutDollars = feasibility.projectedPayoutDollars,
            estimatedFuelBurnGal = sim.gallonsBurned,
            fuelBurnedSoFarGal = 0f,
            estimatedOilBurnQt = sim.oilQuartsBurned,
            oilBurnedSoFarQt = 0f,
            estimatedMpg = sim.liveMpg,
            enRouteRefuelGallons = sim.enRouteRefuelGallons,
            enRouteRefuelCostDollars = sim.enRouteRefuelCostDollars,
            status = DispatchJobStatus.EN_ROUTE,
            startedAtMillis = now,
            lastTickAtMillis = now,
        )

        jobEngineRepository.startDispatch(queuedJobId = job.id, dispatch = dispatch)
        Result.success(dispatch)
    }

    suspend fun dispatchSpotContract(
        truckId: String,
        driverId: String,
        title: String,
        cargoSummary: String,
        origin: String,
        destination: String,
        distanceMiles: Int,
        weightLbs: Int,
        basePayoutDollars: Int,
    ): Result<DispatchedJob> {
        val spotJob = QueuedFreightJob(
            id = UUID.randomUUID().toString(),
            source = JobSource.SPOT_BOARD,
            externalRefId = "spot_${UUID.randomUUID()}",
            title = title,
            shipperOrDepartment = "Spot Freight Broker",
            cargoSummary = cargoSummary,
            origin = origin,
            destination = destination,
            distanceMiles = distanceMiles,
            weightLbs = weightLbs,
            basePayoutDollars = basePayoutDollars,
        )
        jobEngineRepository.enqueueJob(spotJob)
        return dispatchQueuedJob(queuedJobId = spotJob.id, truckId = truckId, driverId = driverId)
    }

    private suspend fun tickPendingAssetDeliveries() {
        val garage = garageRepository.garageState.first()
        val hasPendingTrucks = garage.trucks.any { it.deliveryEtaMinutes > 0 }
        val hasPendingTrailers = garage.trailers.any { it.deliveryEtaMinutes > 0 }
        if (!hasPendingTrucks && !hasPendingTrailers) return

        val day = companyRepository.activeCompany.first()?.day ?: 1
        val arrivedTrucks = mutableListOf<GarageTruck>()
        val updatedTrucks = garage.trucks.map { t ->
            if (t.deliveryEtaMinutes > 0) {
                val nextEta = (t.deliveryEtaMinutes - 1).coerceAtLeast(0)
                val updated = t.copy(deliveryEtaMinutes = nextEta)
                if (nextEta == 0) arrivedTrucks += updated
                updated
            } else t
        }
        val arrivedTrailers = mutableListOf<GarageTrailer>()
        val updatedTrailers = garage.trailers.map { tr ->
            if (tr.deliveryEtaMinutes > 0) {
                val nextEta = (tr.deliveryEtaMinutes - 1).coerceAtLeast(0)
                val updated = tr.copy(deliveryEtaMinutes = nextEta)
                if (nextEta == 0) arrivedTrailers += updated
                updated
            } else tr
        }
        if (hasPendingTrucks) garageRepository.saveTrucks(updatedTrucks)
        if (hasPendingTrailers) garageRepository.saveTrailers(updatedTrailers)

        arrivedTrucks.forEach { t ->
            jobEngineRepository.appendLog(
                CentralLogEntry(
                    id = "log_deliv_trk_${System.currentTimeMillis()}_${t.id.take(4)}",
                    day = day,
                    timestampMillis = System.currentTimeMillis(),
                    category = "FLEET",
                    title = "Delivered Tractor ${t.unitCode} (${t.name})",
                    detail = "Arrived at Heavy Garage and cleared for dispatch.",
                ),
            )
        }
        arrivedTrailers.forEach { tr ->
            jobEngineRepository.appendLog(
                CentralLogEntry(
                    id = "log_deliv_trl_${System.currentTimeMillis()}_${tr.id.take(4)}",
                    day = day,
                    timestampMillis = System.currentTimeMillis(),
                    category = "FLEET",
                    title = "Delivered Trailer ${tr.unitCode} (${tr.name})",
                    detail = "Staged in Company Storage yard.",
                ),
            )
        }
    }

    suspend fun advanceTimeMinutes(simMinutes: Int): List<CompletedJobRecord> = simulationMutex.withLock {
        advanceTimeSecondsInternal(simMinutes * 60)
    }

    suspend fun advanceTimeSeconds(simSeconds: Int): List<CompletedJobRecord> = simulationMutex.withLock {
        advanceTimeSecondsInternal(simSeconds)
    }

    suspend fun advanceGameDay(bankRepository: BankRepository): DaySettlementSummary = simulationMutex.withLock {
        val companyBefore = companyRepository.activeCompany.first()
        val previousDay = companyBefore?.day ?: 1

        // 1. Advance active rolling dispatches by a 4-hour shift window before closing the day
        val shiftCompleted = advanceTimeSecondsInternal(simSeconds = 240 * 60)
        val shiftRevenueDollars = shiftCompleted.sumOf {
            (it.grossPayoutDollars - it.driverWageDollars).coerceAtLeast(0)
        }

        val garageState = garageRepository.garageState.first()
        val fleetDailyOverhead = garageState.trucks.sumOf { it.dailyOverheadDollars } +
            garageState.trailers.sumOf { it.dailyOverheadDollars }

        var unpaidShortfall = 0
        var overheadPaid = 0
        if (fleetDailyOverhead > 0) {
            if (companyRepository.spendCapital(fleetDailyOverhead)) {
                overheadPaid = fleetDailyOverhead
            } else {
                unpaidShortfall += fleetDailyOverhead
            }
        }

        // 2. Process scheduled daily bank loan installments
        val bankState = bankRepository.bankState.first()
        var loansPaidTotal = 0
        var loansSettled = 0
        bankState.activeLoans.forEach { loan ->
            val installment = minOf(loan.dailyInstallmentDollars, loan.remainingDollars).coerceAtLeast(0)
            if (installment > 0) {
                if (companyRepository.spendCapital(installment)) {
                    loansPaidTotal += installment
                    val isPayoff = installment >= loan.remainingDollars
                    if (isPayoff) loansSettled += 1
                    bankRepository.recordLoanPayment(
                        loanId = loan.id,
                        paymentAmountDollars = installment,
                        isFullPayoff = isPayoff,
                        transaction = BankTransaction(
                            id = UUID.randomUUID().toString(),
                            bank = loan.bank,
                            type = if (isPayoff) BankTransactionType.LOAN_PAYOFF else BankTransactionType.LOAN_PAYMENT,
                            title = if (isPayoff) "${loan.title} (Final)" else "${loan.title} (Shift)",
                            amountDollars = installment,
                            isCredit = false,
                            day = previousDay,
                        ),
                    )
                } else {
                    unpaidShortfall += installment
                }
            }
        }

        // 3. Credit pro-rated daily treasury savings interest (>= $1)
        var interestCredited = 0
        if (bankState.metroSavingsDollars > 0) {
            val metroDaily = ((bankState.metroSavingsDollars * (PartnerBank.METRO_COMMERCIAL.savingsApyPercent / 100.0)) / 365.0)
                .roundToInt()
            if (metroDaily >= 1) {
                interestCredited += metroDaily
                bankRepository.adjustSavings(
                    bank = PartnerBank.METRO_COMMERCIAL,
                    deltaDollars = metroDaily,
                    transaction = BankTransaction(
                        id = UUID.randomUUID().toString(),
                        bank = PartnerBank.METRO_COMMERCIAL,
                        type = BankTransactionType.INTEREST_CREDIT,
                        title = "Daily Treasury Yield",
                        amountDollars = metroDaily,
                        isCredit = true,
                        day = previousDay,
                    ),
                )
            }
        }
        if (bankState.continentalSavingsDollars > 0) {
            val contDaily = ((bankState.continentalSavingsDollars * (PartnerBank.CONTINENTAL_TRUST.savingsApyPercent / 100.0)) / 365.0)
                .roundToInt()
            if (contDaily >= 1) {
                interestCredited += contDaily
                bankRepository.adjustSavings(
                    bank = PartnerBank.CONTINENTAL_TRUST,
                    deltaDollars = contDaily,
                    transaction = BankTransaction(
                        id = UUID.randomUUID().toString(),
                        bank = PartnerBank.CONTINENTAL_TRUST,
                        type = BankTransactionType.INTEREST_CREDIT,
                        title = "Daily Treasury Yield",
                        amountDollars = contDaily,
                        isCredit = true,
                        day = previousDay,
                    ),
                )
            }
        }

        // 4. Countdown DOT inspection days remaining across owned trailers
        val latestGarage = garageRepository.garageState.first()
        val updatedTrailers = latestGarage.trailers.map { trailer ->
            trailer.copy(dotDaysRemaining = (trailer.dotDaysRemaining - 1).coerceAtLeast(0))
        }
        garageRepository.saveTrailers(updatedTrailers)
        val expiredDotCodes = updatedTrailers
            .filter { it.dotDaysRemaining <= 0 }
            .map { it.unitCode }

        // 5. Increment company operational day
        val newDay = companyRepository.advanceDay()

        DaySettlementSummary(
            previousDay = previousDay,
            newDay = newDay,
            completedShiftRoutes = shiftCompleted.size,
            shiftRevenueDollars = shiftRevenueDollars,
            fleetOverheadPaidDollars = overheadPaid,
            loanInstallmentsPaidDollars = loansPaidTotal,
            loansSettledCount = loansSettled,
            treasuryInterestDollars = interestCredited,
            unpaidShortfallDollars = unpaidShortfall,
            expiredDotTrailerCodes = expiredDotCodes,
        )
    }

    private suspend fun advanceTimeSecondsInternal(simSeconds: Int): List<CompletedJobRecord> {
        if (simSeconds <= 0) return emptyList()
        val engineState = jobEngineRepository.jobEngineState.first()
        val active = engineState.activeDispatches
        if (active.isEmpty()) return emptyList()

        val now = System.currentTimeMillis()
        val stillRunning = mutableListOf<DispatchedJob>()
        val finished = mutableListOf<DispatchedJob>()

        active.forEach { d ->
            if (d.status != DispatchJobStatus.EN_ROUTE) {
                stillRunning += d
                return@forEach
            }
            val totalSec = (d.etaMinutesTotal.coerceAtLeast(1) * 60).toFloat()
            val progressDelta = simSeconds.toFloat() / totalSec
            val progress = (d.progressFraction + progressDelta).coerceIn(0f, 1f)
            val remaining = ((1f - progress) * d.etaMinutesTotal).roundToInt().coerceAtLeast(0)
            val milesDone = (d.distanceMiles * progress).roundToInt().coerceIn(0, d.distanceMiles)
            val fuelSoFar = d.estimatedFuelBurnGal * progress
            val oilSoFar = d.estimatedOilBurnQt * progress

            val updated = d.copy(
                milesCompleted = milesDone,
                progressFraction = progress,
                etaMinutesRemaining = remaining,
                fuelBurnedSoFarGal = fuelSoFar,
                oilBurnedSoFarQt = oilSoFar,
                lastTickAtMillis = now,
            )

            if (progress >= 1f) {
                finished += updated.copy(
                    milesCompleted = d.distanceMiles,
                    progressFraction = 1f,
                    etaMinutesRemaining = 0,
                    fuelBurnedSoFarGal = d.estimatedFuelBurnGal,
                    oilBurnedSoFarQt = d.estimatedOilBurnQt,
                    status = DispatchJobStatus.DELIVERED,
                )
            } else {
                stillRunning += updated
            }
        }

        jobEngineRepository.updateActiveDispatches(stillRunning)

        val records = mutableListOf<CompletedJobRecord>()
        finished.forEach { completedDispatch ->
            records += settleCompletedDispatchInternal(completedDispatch)
        }
        return records
    }

    suspend fun completeDispatchNow(dispatchId: String): Result<CompletedJobRecord> = simulationMutex.withLock {
        val engineState = jobEngineRepository.jobEngineState.first()
        val target = engineState.activeDispatches.firstOrNull { it.id == dispatchId }
            ?: return@withLock Result.failure(IllegalStateException("Dispatch route not found."))
        val record = settleCompletedDispatchInternal(
            target.copy(
                milesCompleted = target.distanceMiles,
                progressFraction = 1f,
                etaMinutesRemaining = 0,
                fuelBurnedSoFarGal = target.estimatedFuelBurnGal,
                oilBurnedSoFarQt = target.estimatedOilBurnQt,
                status = DispatchJobStatus.DELIVERED,
            ),
        )
        Result.success(record)
    }

    private suspend fun settleCompletedDispatchInternal(dispatch: DispatchedJob): CompletedJobRecord {
        val garageState = garageRepository.garageState.first()
        val company = companyRepository.activeCompany.first()
        val day = company?.day ?: 1

        var fuelCost = dispatch.enRouteRefuelCostDollars
        if (dispatch.enRouteRefuelCostDollars > 0) {
            val paid = companyRepository.spendCapital(dispatch.enRouteRefuelCostDollars)
            if (!paid) {
                // Emergency road-service deduction covered out of gross settlement
                fuelCost = dispatch.enRouteRefuelCostDollars
            }
        }

        val truck = garageState.trucks.firstOrNull { it.id == dispatch.truckId }
        if (truck != null) {
            val newFuel = (truck.fuelGallons + dispatch.enRouteRefuelGallons - dispatch.estimatedFuelBurnGal)
                .coerceIn(2f, truck.effectiveFuelCapacityGal.toFloat())
            val newOil = (truck.oilQuarts - dispatch.estimatedOilBurnQt)
                .coerceIn(4f, truck.oilCapacityQuarts.toFloat())
            val wear = (dispatch.distanceMiles / 140).coerceIn(1, 5)
            val wornTruck = truck
                .withUpdatedPart(
                    TruckPartType.ENGINE_BLOCK,
                    (truck.partHealth(TruckPartType.ENGINE_BLOCK) - wear).coerceAtLeast(15),
                )
                .withUpdatedPart(
                    TruckPartType.STEER_DRIVE_TIRES,
                    (truck.partHealth(TruckPartType.STEER_DRIVE_TIRES) - wear).coerceAtLeast(15),
                )
                .withUpdatedPart(
                    TruckPartType.AIR_BRAKES,
                    (truck.partHealth(TruckPartType.AIR_BRAKES) - (wear - 1).coerceAtLeast(1)).coerceAtLeast(15),
                )
                .copy(
                    fuelGallons = newFuel,
                    oilQuarts = newOil,
                    odometerMiles = truck.odometerMiles + dispatch.distanceMiles,
                    lifetimeGallonsBurned = truck.lifetimeGallonsBurned + dispatch.estimatedFuelBurnGal,
                    lastTripMpg = dispatch.estimatedMpg,
                )

            val updatedTrucks = garageState.trucks.map { if (it.id == truck.id) wornTruck else it }
            val updatedStorage = garageState.fuelStorage.copy(
                totalGallonsBurned = garageState.fuelStorage.totalGallonsBurned + dispatch.estimatedFuelBurnGal,
                totalMilesSimulated = garageState.fuelStorage.totalMilesSimulated + dispatch.distanceMiles,
            )
            garageRepository.saveFleetAndFuel(updatedTrucks, updatedStorage)
        }

        val trailer = dispatch.trailerId?.let { tid -> garageState.trailers.firstOrNull { it.id == tid } }
        if (trailer != null) {
            val trlWear = (dispatch.distanceMiles / 180).coerceIn(1, 4)
            val wornTrailer = trailer
                .withUpdatedPart(
                    TrailerPartType.TRAILER_TIRES,
                    (trailer.partHealth(TrailerPartType.TRAILER_TIRES) - trlWear).coerceAtLeast(15),
                )
                .withUpdatedPart(
                    TrailerPartType.TRAILER_BRAKES,
                    (trailer.partHealth(TrailerPartType.TRAILER_BRAKES) - (trlWear - 1).coerceAtLeast(1)).coerceAtLeast(15),
                )
            val updatedTrailers = garageState.trailers.map { if (it.id == trailer.id) wornTrailer else it }
            garageRepository.saveTrailers(updatedTrailers)
        }

        // Net cash payout credited to company capital (gross freight minus driver shift wage)
        val netCashCredit = (dispatch.grossPayoutDollars - dispatch.driverWageDollars).coerceAtLeast(0)
        companyRepository.creditCapital(netCashCredit)

        val depotFuelCostEst = ((dispatch.estimatedFuelBurnGal - dispatch.enRouteRefuelGallons).coerceAtLeast(0f) *
            garageState.fuelStorage.dieselAvgCostPerGal).roundToInt()
        val totalFuelCost = fuelCost + depotFuelCostEst
        val iftaTax = (dispatch.estimatedFuelBurnGal * 0.28f).roundToInt().coerceAtLeast(2)
        val mileageTax = (dispatch.distanceMiles * 0.06f).roundToInt().coerceAtLeast(3)

        val record = CompletedJobRecord(
            id = UUID.randomUUID().toString(),
            bolNumber = dispatch.bolNumber,
            source = dispatch.source,
            title = dispatch.title,
            driverName = dispatch.driverName,
            truckUnit = dispatch.truckUnit,
            trailerUnit = dispatch.trailerUnit,
            distanceMiles = dispatch.distanceMiles,
            grossPayoutDollars = dispatch.grossPayoutDollars,
            fuelCostDollars = totalFuelCost,
            driverWageDollars = dispatch.driverWageDollars,
            netProfitDollars = dispatch.grossPayoutDollars - dispatch.driverWageDollars - totalFuelCost,
            fuelBurnedGal = dispatch.estimatedFuelBurnGal,
            iftaTaxDollars = iftaTax,
            mileageTaxDollars = mileageTax,
            completedDay = day,
            completedAtMillis = System.currentTimeMillis(),
        )
        jobEngineRepository.completeDispatch(dispatch.id, record)
        return record
    }
}

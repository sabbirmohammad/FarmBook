package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchHealthEventType
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.StockMovement
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class SampleWeightStats(
    val sampleCount: Int,
    val totalWeightKg: Double,
    val avgWeightG: Double,
    val cvPct: Double?,
    val uniformityPct: Double?
)

data class BatchEconomics(
    val snapshot: BatchSnapshot,
    val costMinor: Long,
    val revenueMinor: Long,
    val netProfitMinor: Long,
    val closingReport: BatchClosingReport
)

data class BatchComparison(
    val current: BatchEconomics,
    val previous: BatchEconomics,
    val livabilityDeltaPct: Double?,
    val fcrDelta: Double?,
    val epefDelta: Double?,
    val costPerKgDeltaMinor: Long?,
    val profitDeltaMinor: Long
)

data class BatchClosingReport(
    val liveCount: Int,
    val mortalityTotal: Int,
    val livabilityPct: Double?,
    val cumulativeMortalityPct: Double?,
    val totalFeedKg: Double,
    val latestAvgWeightG: Double?,
    val fcr: Double?,
    val epef: Double?,
    val totalEggs: Int,
    val costPerBirdMinor: Long?,
    val costPerKgMinor: Long?,
    val costPerEggMinor: Long?
)

/**
 * Pure, deterministic formulas for broiler, layer, and duck batch management.
 */
object PoultryFormulas {

    fun sampleAvgWeightG(totalWeightKg: Double, sampleCount: Int): Double? {
        if (totalWeightKg <= 0.0 || sampleCount <= 0) return null
        return totalWeightKg * 1000.0 / sampleCount.toDouble()
    }

    fun analyzeIndividualWeightsG(weightsGrams: List<Double>): SampleWeightStats? {
        val valid = weightsGrams.filter { it > 0.0 }
        if (valid.isEmpty()) return null
        val mean = valid.average()
        val totalKg = valid.sum() / 1000.0
        val cv = if (valid.size >= 2 && mean > 0.0) {
            val variance = valid.sumOf { (it - mean) * (it - mean) } / valid.size.toDouble()
            sqrt(variance) / mean * 100.0
        } else {
            null
        }
        val withinTenPct = valid.count { abs(it - mean) <= mean * 0.10 }
        val uniformity = withinTenPct.toDouble() / valid.size.toDouble() * 100.0
        return SampleWeightStats(
            sampleCount = valid.size,
            totalWeightKg = totalKg,
            avgWeightG = mean,
            cvPct = cv,
            uniformityPct = uniformity
        )
    }

    fun cumulativeFcr(totalFeedKg: Double, liveCount: Int, avgWeightG: Double): Double? {
        if (liveCount <= 0 || avgWeightG <= 0.0) return null
        val totalLiveKg = liveCount.toDouble() * avgWeightG / 1000.0
        return FarmFormulas.fcr(totalFeedKg, totalLiveKg)
    }

    fun computeBatchSnapshot(
        batch: Batch,
        dailies: List<BatchDaily>,
        weighings: List<BatchWeighing>,
        eggs: List<EggRecord>,
        today: LocalDate = LocalDate.now()
    ): BatchSnapshot {
        val endDate = batch.closedDate ?: today
        val ageDays = ChronoUnit.DAYS.between(batch.placementDate, endDate).toInt().coerceAtLeast(1)
        val mortalityAndCulls = dailies.sumOf { it.mortalityCount + it.cullCount }.coerceIn(0, batch.initialCount)
        val liveCount = (batch.initialCount - mortalityAndCulls).coerceAtLeast(0)
        val livability = FarmFormulas.livabilityPct(batch.initialCount, mortalityAndCulls)
        val totalFeedKg = dailies.sumOf { it.feedKg }
        val latestWeighing = weighings.maxByOrNull { it.date }
        val fcr = latestWeighing?.avgWeightG?.let { cumulativeFcr(totalFeedKg, liveCount, it) }
            ?: latestWeighing?.fcrSoFar
        val epef = if (livability != null && latestWeighing != null && fcr != null) {
            FarmFormulas.epef(livability, latestWeighing.avgWeightG / 1000.0, ageDays, fcr)
        } else {
            null
        }
        val totalEggs = eggs.sumOf { it.totalCount }
        val todayEggs = eggs.filter { it.date == today }.sumOf { it.totalCount }
        val henDay = FarmFormulas.henDayPct(todayEggs, liveCount)
        return BatchSnapshot(
            batch = batch,
            ageDays = ageDays,
            liveCount = liveCount,
            mortalityTotal = mortalityAndCulls,
            livabilityPct = livability,
            totalFeedKg = totalFeedKg,
            latestWeighing = latestWeighing,
            fcr = fcr,
            epef = epef,
            totalEggs = totalEggs,
            todayEggs = todayEggs,
            todayHenDayPct = henDay
        )
    }

    fun computeClosingReport(snapshot: BatchSnapshot, totalCostMinor: Long): BatchClosingReport {
        val cumMortPct = if (snapshot.batch.initialCount > 0) {
            snapshot.mortalityTotal.toDouble() / snapshot.batch.initialCount.toDouble() * 100.0
        } else {
            null
        }
        val avgWtG = snapshot.latestWeighing?.avgWeightG
        val totalLiveKg = if (avgWtG != null && snapshot.liveCount > 0) {
            snapshot.liveCount * avgWtG / 1000.0
        } else {
            0.0
        }
        val costPerBird = if (snapshot.liveCount > 0) {
            (totalCostMinor.toDouble() / snapshot.liveCount.toDouble()).roundToLong()
        } else {
            null
        }
        val costPerKg = if (totalLiveKg > 0.0) {
            (totalCostMinor.toDouble() / totalLiveKg).roundToLong()
        } else {
            null
        }
        val costPerEgg = if (snapshot.totalEggs > 0) {
            (totalCostMinor.toDouble() / snapshot.totalEggs.toDouble()).roundToLong()
        } else {
            null
        }
        return BatchClosingReport(
            liveCount = snapshot.liveCount,
            mortalityTotal = snapshot.mortalityTotal,
            livabilityPct = snapshot.livabilityPct,
            cumulativeMortalityPct = cumMortPct,
            totalFeedKg = snapshot.totalFeedKg,
            latestAvgWeightG = avgWtG,
            fcr = snapshot.fcr,
            epef = snapshot.epef,
            totalEggs = snapshot.totalEggs,
            costPerBirdMinor = costPerBird,
            costPerKgMinor = costPerKg,
            costPerEggMinor = costPerEgg
        )
    }

    fun computeBatchEconomics(
        snapshots: List<BatchSnapshot>,
        dailies: List<BatchDaily>,
        movements: List<StockMovement>,
        projectEntries: List<LedgerEntry>
    ): List<BatchEconomics> {
        val dailiesByBatch = dailies.groupBy { it.batchId }
        val entriesByBatch = projectEntries.filter { it.unitId != null }.groupBy { it.unitId!! }

        return snapshots.sortedByDescending { it.batch.placementDate }.map { snap ->
            val dailyIds = dailiesByBatch[snap.batch.id].orEmpty().map { it.id }.toSet()
            val feedCost = InventoryValuationFormulas.linkedConsumptionCostMinor(dailyIds, movements)
            val bEntries = entriesByBatch[snap.batch.id].orEmpty()
            val ledgerCost = bEntries
                .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor }
            val revenue = bEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
            val directCost = maxOf(ledgerCost, snap.batch.chickCostMinor)
            val totalCost = directCost + feedCost
            BatchEconomics(
                snapshot = snap,
                costMinor = totalCost,
                revenueMinor = revenue,
                netProfitMinor = revenue - totalCost,
                closingReport = computeClosingReport(snap, totalCost)
            )
        }
    }

    fun compareLatestBatches(economicsList: List<BatchEconomics>): BatchComparison? {
        if (economicsList.size < 2) return null
        val ordered = economicsList.sortedByDescending { it.snapshot.batch.placementDate }
        val current = ordered[0]
        val previous = ordered[1]
        val livDelta = if (current.snapshot.livabilityPct != null && previous.snapshot.livabilityPct != null) {
            current.snapshot.livabilityPct - previous.snapshot.livabilityPct
        } else {
            null
        }
        val fcrDelta = if (current.snapshot.fcr != null && previous.snapshot.fcr != null) {
            current.snapshot.fcr - previous.snapshot.fcr
        } else {
            null
        }
        val epefDelta = if (current.snapshot.epef != null && previous.snapshot.epef != null) {
            current.snapshot.epef - previous.snapshot.epef
        } else {
            null
        }
        val curKgCost = current.closingReport.costPerKgMinor
        val prevKgCost = previous.closingReport.costPerKgMinor
        val costKgDelta = if (curKgCost != null && prevKgCost != null) curKgCost - prevKgCost else null
        return BatchComparison(
            current = current,
            previous = previous,
            livabilityDeltaPct = livDelta,
            fcrDelta = fcrDelta,
            epefDelta = epefDelta,
            costPerKgDeltaMinor = costKgDelta,
            profitDeltaMinor = current.netProfitMinor - previous.netProfitMinor
        )
    }

    fun defaultStandardCurves(): List<StandardCurve> {
        val cobb500 = listOf(
            StandardCurve("std-cobb-7", "Cobb 500", PoultryBatchType.BROILER, 7, 195.0, 0.8, 0.88),
            StandardCurve("std-cobb-14", "Cobb 500", PoultryBatchType.BROILER, 14, 515.0, 1.4, 1.05),
            StandardCurve("std-cobb-21", "Cobb 500", PoultryBatchType.BROILER, 21, 995.0, 2.0, 1.24),
            StandardCurve("std-cobb-28", "Cobb 500", PoultryBatchType.BROILER, 28, 1590.0, 2.6, 1.40),
            StandardCurve("std-cobb-35", "Cobb 500", PoultryBatchType.BROILER, 35, 2280.0, 3.2, 1.54),
            StandardCurve("std-cobb-42", "Cobb 500", PoultryBatchType.BROILER, 42, 2980.0, 3.8, 1.67)
        )
        val ross308 = listOf(
            StandardCurve("std-ross-7", "Ross 308", PoultryBatchType.BROILER, 7, 190.0, 0.8, 0.90),
            StandardCurve("std-ross-14", "Ross 308", PoultryBatchType.BROILER, 14, 495.0, 1.5, 1.08),
            StandardCurve("std-ross-21", "Ross 308", PoultryBatchType.BROILER, 21, 960.0, 2.1, 1.26),
            StandardCurve("std-ross-28", "Ross 308", PoultryBatchType.BROILER, 28, 1535.0, 2.7, 1.42),
            StandardCurve("std-ross-35", "Ross 308", PoultryBatchType.BROILER, 35, 2210.0, 3.3, 1.56),
            StandardCurve("std-ross-42", "Ross 308", PoultryBatchType.BROILER, 42, 2890.0, 3.9, 1.70)
        )
        val isaBrown = listOf(
            StandardCurve("std-isa-140", "ISA Brown", PoultryBatchType.LAYER, 140, 1680.0, 2.0, 2.10, 55.0),
            StandardCurve("std-isa-175", "ISA Brown", PoultryBatchType.LAYER, 175, 1850.0, 2.5, 2.05, 92.0),
            StandardCurve("std-isa-210", "ISA Brown", PoultryBatchType.LAYER, 210, 1920.0, 3.0, 2.02, 95.0),
            StandardCurve("std-isa-280", "ISA Brown", PoultryBatchType.LAYER, 280, 1960.0, 4.0, 2.08, 91.0),
            StandardCurve("std-isa-365", "ISA Brown", PoultryBatchType.LAYER, 365, 1990.0, 5.0, 2.15, 84.0)
        )
        val lohmann = listOf(
            StandardCurve("std-loh-140", "Lohmann", PoultryBatchType.LAYER, 140, 1650.0, 2.0, 2.10, 52.0),
            StandardCurve("std-loh-175", "Lohmann", PoultryBatchType.LAYER, 175, 1830.0, 2.5, 2.06, 91.0),
            StandardCurve("std-loh-210", "Lohmann", PoultryBatchType.LAYER, 210, 1900.0, 3.0, 2.04, 94.0),
            StandardCurve("std-loh-365", "Lohmann", PoultryBatchType.LAYER, 365, 1970.0, 5.0, 2.16, 83.0)
        )
        return cobb500 + ross308 + isaBrown + lohmann
    }

    fun defaultVaccinationSchedule(batch: Batch): List<BatchHealthEvent> {
        val base = batch.placementDate
        return when (batch.batchType) {
            PoultryBatchType.BROILER -> listOf(
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(1),
                    type = BatchHealthEventType.VACCINE,
                    name = "Marek's / NDV Day 1 (hatchery)",
                    nextDueDate = base.plusDays(1)
                ),
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(7),
                    type = BatchHealthEventType.VACCINE,
                    name = "Newcastle (NDV-B1 / LaSota)",
                    nextDueDate = base.plusDays(7)
                ),
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(14),
                    type = BatchHealthEventType.VACCINE,
                    name = "IBD (Gumboro) dose 1",
                    nextDueDate = base.plusDays(14)
                ),
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(21),
                    type = BatchHealthEventType.VACCINE,
                    name = "NDV Booster + IBD dose 2",
                    nextDueDate = base.plusDays(21)
                )
            )

            PoultryBatchType.LAYER, PoultryBatchType.DUCK -> listOf(
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(1),
                    type = BatchHealthEventType.VACCINE,
                    name = "Marek's + Hatchery protection",
                    nextDueDate = base.plusDays(1)
                ),
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(7),
                    type = BatchHealthEventType.VACCINE,
                    name = "NDV / IB Primer",
                    nextDueDate = base.plusDays(7)
                ),
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(21),
                    type = BatchHealthEventType.VACCINE,
                    name = "Gumboro Booster",
                    nextDueDate = base.plusDays(21)
                ),
                BatchHealthEvent(
                    batchId = batch.id,
                    date = base.plusDays(42),
                    type = BatchHealthEventType.VACCINE,
                    name = "Fowl Pox + Deworming",
                    nextDueDate = base.plusDays(42)
                )
            )
        }
    }
}

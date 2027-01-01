package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchDaily
import com.farmbook.app.domain.model.BatchWeighing
import com.farmbook.app.domain.model.EggRecord
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.UnitType
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PoultryFormulasTest {

    @Test
    fun `sample weight stats compute avg weight, CV percent and uniformity percent`() {
        val avg = PoultryFormulas.sampleAvgWeightG(totalWeightKg = 3.8, sampleCount = 20)
        assertEquals(190.0, avg!!, 0.01)

        val uniformSample = listOf(190.0, 195.0, 185.0, 192.0, 188.0, 200.0)
        val stats = PoultryFormulas.analyzeIndividualWeightsG(uniformSample)!!
        assertEquals(191.67, stats.avgWeightG, 0.1)
        assertEquals(100.0, stats.uniformityPct!!, 0.01)
        assertTrue(stats.cvPct!! < 5.0)
    }

    @Test
    fun `batch snapshot computes live count, livability, cumulative FCR and EPEF`() {
        val start = LocalDate.of(2026, 4, 1)
        val today = start.plusDays(28)
        val batch = Batch(
            id = "b1",
            projectId = "p1",
            batchCode = "B-01",
            batchType = PoultryBatchType.BROILER,
            strain = "Cobb 500",
            placementDate = start,
            initialCount = 1000,
            chickCostMinor = 50_000L
        )
        val dailies = listOf(
            BatchDaily(batchId = "b1", date = start, feedKg = 500.0, mortalityCount = 10),
            BatchDaily(batchId = "b1", date = start.plusDays(14), feedKg = 1600.0, mortalityCount = 10, cullCount = 5)
        )
        val weigh = BatchWeighing(
            batchId = "b1",
            date = today,
            ageDays = 28,
            sampleCount = 30,
            totalWeightKg = 46.8,
            avgWeightG = 1560.0
        )
        val snap = PoultryFormulas.computeBatchSnapshot(batch, dailies, listOf(weigh), emptyList(), today)
        assertEquals(975, snap.liveCount)
        assertEquals(25, snap.mortalityTotal)
        assertEquals(97.5, snap.livabilityPct!!, 0.01)
        assertEquals(2100.0, snap.totalFeedKg, 0.01)
        // Live kg = 975 * 1.56 = 1521 kg -> FCR = 2100 / 1521 = 1.38067
        assertEquals(1.38, snap.fcr!!, 0.01)
        assertTrue(snap.epef!! > 350.0)
    }

    @Test
    fun `closing report guards zero bird and zero egg counts`() {
        val start = LocalDate.of(2026, 4, 1)
        val batch = Batch(
            id = "b2",
            projectId = "p1",
            batchCode = "L-01",
            batchType = PoultryBatchType.LAYER,
            strain = "ISA Brown",
            placementDate = start,
            initialCount = 500,
            chickCostMinor = 100_000L
        )
        val eggs = listOf(
            EggRecord(batchId = "b2", date = start.plusDays(175), goodCount = 440, crackedCount = 10)
        )
        val snap = PoultryFormulas.computeBatchSnapshot(batch, emptyList(), emptyList(), eggs, start.plusDays(175))
        assertEquals(450, snap.todayEggs)
        assertEquals(90.0, snap.todayHenDayPct!!, 0.01)

        val report = PoultryFormulas.computeClosingReport(snap, totalCostMinor = 450_000L)
        assertEquals(900L, report.costPerBirdMinor)
        assertNull(report.costPerKgMinor)
        assertEquals(1000L, report.costPerEggMinor)
    }

    @Test
    fun `batch economics and comparison compute FCR, livability, and profit deltas across batches`() {
        val t1 = LocalDate.of(2026, 3, 1)
        val t2 = LocalDate.of(2026, 5, 1)
        val prevBatch = Batch(
            id = "b-prev",
            projectId = "p1",
            batchCode = "B-01",
            batchType = PoultryBatchType.BROILER,
            strain = "Cobb 500",
            placementDate = t1,
            initialCount = 500,
            chickCostMinor = 25_000_00L
        )
        val curBatch = Batch(
            id = "b-cur",
            projectId = "p1",
            batchCode = "B-02",
            batchType = PoultryBatchType.BROILER,
            strain = "Cobb 500",
            placementDate = t2,
            initialCount = 500,
            chickCostMinor = 25_000_00L
        )
        val dailies = listOf(
            BatchDaily(id = "d-prev", batchId = "b-prev", date = t1.plusDays(1), feedKg = 100.0, mortalityCount = 20),
            BatchDaily(id = "d-cur", batchId = "b-cur", date = t2.plusDays(1), feedKg = 100.0, mortalityCount = 5)
        )
        val movements = listOf(
            StockMovement(
                itemId = "i1",
                date = t1.plusDays(1),
                qtyDelta = -100.0,
                unitCostMinor = 60_00L,
                reason = StockReason.USAGE,
                linkedLogId = "d-prev"
            ),
            StockMovement(
                itemId = "i1",
                date = t2.plusDays(1),
                qtyDelta = -100.0,
                unitCostMinor = 60_00L,
                reason = StockReason.USAGE,
                linkedLogId = "d-cur"
            )
        )
        val entries = listOf(
            LedgerEntry(
                projectId = "p1",
                unitType = UnitType.BATCH,
                unitId = "b-prev",
                kind = LedgerKind.INCOME,
                category = "Batch sale",
                amountMinor = 40_000_00L,
                date = t1.plusDays(30)
            ),
            LedgerEntry(
                projectId = "p1",
                unitType = UnitType.BATCH,
                unitId = "b-cur",
                kind = LedgerKind.INCOME,
                category = "Batch sale",
                amountMinor = 55_000_00L,
                date = t2.plusDays(30)
            )
        )
        val snapshots = listOf(
            PoultryFormulas.computeBatchSnapshot(
                prevBatch,
                dailies.filter { it.batchId == "b-prev" },
                emptyList(),
                emptyList(),
                t1.plusDays(28)
            ),
            PoultryFormulas.computeBatchSnapshot(
                curBatch,
                dailies.filter { it.batchId == "b-cur" },
                emptyList(),
                emptyList(),
                t2.plusDays(28)
            )
        )
        val econ = PoultryFormulas.computeBatchEconomics(snapshots, dailies, movements, entries)
        assertEquals(2, econ.size)
        val cmp = PoultryFormulas.compareLatestBatches(econ)!!
        assertEquals("B-02", cmp.current.snapshot.batch.batchCode)
        assertEquals("B-01", cmp.previous.snapshot.batch.batchCode)
        // Current livability 99% vs prev 96% => +3.0%
        assertEquals(3.0, cmp.livabilityDeltaPct!!, 0.01)
        // Cost = 25,000 + 6,000 = 31,000 -> cur profit = 24,000, prev = 9,000 -> delta +15,000
        assertEquals(15_000_00L, cmp.profitDeltaMinor)
    }
}

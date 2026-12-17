package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.Plot
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CropFormulasTest {

    private val plot = Plot(
        id = "plot-1",
        projectId = "proj-crop",
        name = "Plot A",
        areaSqm = UnitConversions.areaToSqm(50.0, AreaUnit.DECIMAL),
        areaDisplayUnit = AreaUnit.DECIMAL
    )

    @Test
    fun `npkTotals aggregates N P K weights from fertilizer applications`() {
        val acts = listOf(
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 2, 1),
                type = CropActivityType.FERTILIZER,
                product = "Urea",
                qty = 50.0,
                nPct = 46.0
            ),
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 2, 10),
                type = CropActivityType.FERTILIZER,
                product = "TSP+MOP",
                qty = 20.0,
                pPct = 46.0,
                kPct = 60.0
            ),
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 2, 12),
                type = CropActivityType.IRRIGATION,
                hours = 3.0
            )
        )
        val totals = CropFormulas.npkTotals(acts)
        assertEquals(23.0, totals.nKg, 0.01)
        assertEquals(9.2, totals.pKg, 0.01)
        assertEquals(12.0, totals.kKg, 0.01)
    }

    @Test
    fun `activePhiWarnings filters out elapsed pre-harvest intervals`() {
        val asOf = LocalDate.of(2026, 3, 10)
        val acts = listOf(
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 2, 1),
                type = CropActivityType.PESTICIDE,
                product = "OldSpray",
                phiDays = 14
            ),
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 3, 5),
                type = CropActivityType.PESTICIDE,
                product = "ActiveSpray",
                phiDays = 14
            )
        )
        val warnings = CropFormulas.activePhiWarnings(acts, asOf)
        assertEquals(1, warnings.size)
        assertEquals("ActiveSpray", warnings.first().product)
        assertEquals(LocalDate.of(2026, 3, 19), warnings.first().safeHarvestDate)
        assertEquals(9, warnings.first().daysRemaining)
    }

    @Test
    fun `computeCycleSummary computes yield per area, B-C ratio, and break-even price`() {
        val cycle = CropCycle(
            id = "c1",
            plotId = plot.id,
            crop = "Rice",
            season = "Boro 2026",
            sowDate = LocalDate.of(2026, 1, 1),
            seedCostMinor = 5_000L
        )
        val acts = listOf(
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 1, 15),
                type = CropActivityType.IRRIGATION,
                costMinor = 2_500L
            ),
            CropActivity(
                cycleId = "c1",
                date = LocalDate.of(2026, 2, 1),
                type = CropActivityType.FERTILIZER,
                qty = 40.0,
                nPct = 46.0,
                costMinor = 2_500L
            )
        )
        val harvests = listOf(
            CropHarvest(
                cycleId = "c1",
                date = LocalDate.of(2026, 4, 20),
                qtyKg = 1_000.0,
                soldQtyKg = 1_000.0,
                pricePerKgMinor = 40L,
                totalRevenueMinor = 40_000L
            )
        )
        val summary = CropFormulas.computeCycleSummary(
            cycle = cycle,
            plot = plot,
            activities = acts,
            harvests = harvests,
            asOf = LocalDate.of(2026, 4, 25)
        )
        assertEquals(10_000L, summary.costMinor)
        assertEquals(40_000L, summary.revenueMinor)
        assertEquals(30_000L, summary.netProfitMinor)
        assertEquals(4.0, summary.benefitCostRatio ?: 0.0, 0.001)
        assertEquals(10L, summary.breakEvenPricePerKgMinor)
        assertEquals(20.0, summary.yieldPerDisplayArea ?: 0.0, 0.01)
    }

    @Test
    fun `guards return null when cost or yield is zero`() {
        val cycle = CropCycle(id = "c0", plotId = plot.id, crop = "Wheat", season = "Rabi")
        val summary = CropFormulas.computeCycleSummary(
            cycle = cycle,
            plot = plot,
            activities = emptyList(),
            harvests = emptyList(),
            asOf = LocalDate.of(2026, 3, 1)
        )
        assertNull(summary.benefitCostRatio)
        assertNull(summary.breakEvenPricePerKgMinor)
        assertNull(summary.yieldPerDisplayArea)
    }

    @Test
    fun `compareSeasons computes yield percentage delta and B-C delta`() {
        val prevCycle =
            CropCycle(id = "prev", plotId = plot.id, crop = "Rice", season = "2025", seedCostMinor = 10_000L)
        val curCycle = CropCycle(id = "cur", plotId = plot.id, crop = "Rice", season = "2026", seedCostMinor = 10_000L)
        val prevSummary = CropFormulas.computeCycleSummary(
            prevCycle,
            plot,
            emptyList(),
            listOf(
                CropHarvest(
                    cycleId = "prev",
                    date = LocalDate.of(2025, 5, 1),
                    qtyKg = 800.0,
                    totalRevenueMinor = 20_000L
                )
            ),
            LocalDate.of(2025, 5, 2)
        )
        val curSummary = CropFormulas.computeCycleSummary(
            curCycle,
            plot,
            emptyList(),
            listOf(
                CropHarvest(
                    cycleId = "cur",
                    date = LocalDate.of(2026, 5, 1),
                    qtyKg = 1_000.0,
                    totalRevenueMinor = 30_000L
                )
            ),
            LocalDate.of(2026, 5, 2)
        )
        val cmp = CropFormulas.compareSeasons(curSummary, prevSummary)
        assertEquals(25.0, cmp.yieldDeltaPct ?: 0.0, 0.01)
        assertEquals(1.0, cmp.bcDelta ?: 0.0, 0.01)
    }
}

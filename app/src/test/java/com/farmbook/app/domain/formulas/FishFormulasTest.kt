package com.farmbook.app.domain.formulas

import com.farmbook.app.core.designsystem.component.VitalStatus
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondCycleStatus
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.model.WaterQuality
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FishFormulasTest {

    @Test
    fun `evaluateWaterVitals flags low DO as ALERT and optimal pH as OK`() {
        val w = WaterQuality(pondId = "p1", doMgL = 3.2, ph = 7.6, tempC = 28.0, ammoniaMgL = 0.02)
        val vitals = FishFormulas.evaluateWaterVitals(w)
        val doVital = vitals.first { it.label == "DO" }
        val phVital = vitals.first { it.label == "pH" }
        assertEquals(VitalStatus.ALERT, doVital.status)
        assertEquals(VitalStatus.OK, phVital.status)
        assertTrue(FishFormulas.hasCriticalOrWarningWaterAlert(vitals))
    }

    @Test
    fun `density and snapshot compute biomass, survival, and FCR safely`() {
        val pond = Pond(id = "pond1", projectId = "proj1", name = "Pond A", areaSqm = 2023.43)
        // 50 decimals = ~2023.43 sqm -> 1000 fish => 20/decimal
        val densityDec = FishFormulas.stockingDensityPerDecimal(1000, pond.areaSqm)!!
        assertEquals(20.0, densityDec, 0.1)
        assertNull(FishFormulas.stockingDensityPerSqm(1000, 0.0))

        val cycle = Cycle(id = "c1", pondId = "pond1", code = "CY-1", startDate = LocalDate.of(2026, 3, 1))
        val stock = Stocking(
            cycleId = "c1",
            species = "Tilapia",
            count = 1000,
            avgWeightG = 10.0,
            totalBiomassKg = 10.0,
            costMinor = 50_000L,
            date = cycle.startDate
        )
        val sample = FishSampling(
            cycleId = "c1",
            date = cycle.startDate.plusDays(30),
            sampleCount = 40,
            totalWeightG = 4800.0,
            avgWeightG = 120.0,
            estimatedSurvivors = 950,
            biomassKg = 114.0
        )
        val feed = FishFeedLog(
            cycleId = "c1",
            date = cycle.startDate.plusDays(15),
            feedName = "Floating 30%",
            qtyKg = 156.0,
            costMinor = 15_000L
        )
        val snap = FishFormulas.computePondSnapshot(
            pond = pond,
            cycle = cycle,
            stockings = listOf(stock),
            samplings = listOf(sample),
            feedLogs = listOf(feed),
            harvests = emptyList(),
            events = emptyList(),
            latestWater = WaterQuality(pondId = "pond1", doMgL = 6.1, ph = 7.4)
        )
        assertEquals(950, snap.estimatedSurvivors)
        assertEquals(95.0, snap.survivalPct!!, 0.01)
        assertEquals(114.0, snap.biomassKg, 0.01)
        // Gain = 114 - 10 = 104 kg -> FCR = 156 / 104 = 1.5
        assertEquals(1.5, snap.fcr!!, 0.01)
    }

    @Test
    fun `cycle economics and comparison track same-pond profit and survival improvement`() {
        val pond = Pond(id = "pond1", projectId = "proj1", name = "Pond A", areaSqm = 2000.0)
        val c1 = Cycle(
            id = "c1",
            pondId = "pond1",
            code = "CY-1",
            startDate = LocalDate.of(2026, 1, 1),
            status = PondCycleStatus.HARVESTED
        )
        val c2 = Cycle(
            id = "c2",
            pondId = "pond1",
            code = "CY-2",
            startDate = LocalDate.of(2026, 5, 1),
            status = PondCycleStatus.ACTIVE
        )
        val stocks = listOf(
            Stocking(
                cycleId = "c1",
                species = "Tilapia",
                count = 1000,
                avgWeightG = 10.0,
                totalBiomassKg = 10.0,
                costMinor = 10_000_00L,
                date = c1.startDate
            ),
            Stocking(
                cycleId = "c2",
                species = "Tilapia",
                count = 1000,
                avgWeightG = 10.0,
                totalBiomassKg = 10.0,
                costMinor = 12_000_00L,
                date = c2.startDate
            )
        )
        val samples = listOf(
            FishSampling(
                cycleId = "c1",
                date = c1.startDate.plusDays(60),
                sampleCount = 30,
                totalWeightG = 6000.0,
                avgWeightG = 200.0,
                estimatedSurvivors = 850,
                biomassKg = 170.0
            ),
            FishSampling(
                cycleId = "c2",
                date = c2.startDate.plusDays(60),
                sampleCount = 30,
                totalWeightG = 6600.0,
                avgWeightG = 220.0,
                estimatedSurvivors = 920,
                biomassKg = 202.4
            )
        )
        val harvests = listOf(
            FishHarvest(
                cycleId = "c1",
                date = c1.startDate.plusDays(90),
                partialOrFinal = "FINAL",
                species = "Tilapia",
                kgHarvested = 150.0,
                pricePerKgMinor = 200_00L,
                totalAmountMinor = 30_000_00L
            ),
            FishHarvest(
                cycleId = "c2",
                date = c2.startDate.plusDays(90),
                partialOrFinal = "FINAL",
                species = "Tilapia",
                kgHarvested = 200.0,
                pricePerKgMinor = 220_00L,
                totalAmountMinor = 44_000_00L
            )
        )
        val econ = FishFormulas.computeAllCycleEconomics(
            ponds = listOf(pond),
            cycles = listOf(c1, c2),
            stockings = stocks,
            samplings = samples,
            feedLogs = emptyList(),
            events = emptyList(),
            harvests = harvests
        )
        assertEquals(2, econ.size)
        val cmp = FishFormulas.compareLatestCycles(econ)!!
        assertEquals("CY-2", cmp.current.cycle.code)
        assertEquals("CY-1", cmp.previous.cycle.code)
        assertEquals(7.0, cmp.survivalDeltaPct!!, 0.01)
        // c2 net = 44,000 - 12,000 = 32,000; c1 net = 30,000 - 10,000 = 20,000 -> delta = +12,000
        assertEquals(12_000_00L, cmp.profitDeltaMinor)
    }
}

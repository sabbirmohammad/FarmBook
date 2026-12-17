package com.farmbook.app.domain.formulas

import com.farmbook.app.core.designsystem.component.VitalStatus
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.Pond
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
}

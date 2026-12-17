package com.farmbook.app.domain.formulas

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FarmFormulasTest {

    @Test
    fun tapeWeightMatchesSchaefferAndCalibration() {
        val raw = FarmFormulas.tapeWeightKg(hgCm = 160.0, blCm = 140.0)!!
        assertEquals(330.688, raw, 0.01)

        val cal = FarmFormulas.calibrationFactor(scaleWeightKg = 340.0, rawTapeEstimateKg = raw)!!
        assertEquals(340.0, FarmFormulas.tapeWeightKg(160.0, 140.0, cal)!!, 0.01)

        assertNull(FarmFormulas.tapeWeightKg(0.0, 140.0))
        assertNull(FarmFormulas.tapeWeightKg(160.0, -5.0))
        assertNull(FarmFormulas.calibrationFactor(300.0, 0.0))
    }

    @Test
    fun adgHandlesGainZeroGainLossAndZeroDays() {
        assertEquals(0.8, FarmFormulas.adg(280.0, 304.0, 30)!!, 1e-6)
        assertEquals(0.0, FarmFormulas.adg(300.0, 300.0, 14)!!, 1e-6)
        assertEquals(-0.5, FarmFormulas.adg(300.0, 293.0, 14)!!, 1e-6)
        assertNull(FarmFormulas.adg(280.0, 304.0, 0))
        assertNull(FarmFormulas.adg(280.0, 304.0, -3))
    }

    @Test
    fun fcrAndLivabilityAndEpefMatchHandCalculatedValues() {
        assertEquals(1.65, FarmFormulas.fcr(feedKg = 3300.0, gainKg = 2000.0)!!, 1e-6)
        assertNull(FarmFormulas.fcr(feedKg = 100.0, gainKg = 0.0))

        val livability = FarmFormulas.livabilityPct(placed = 1000, mortalityTotal = 40)!!
        assertEquals(96.0, livability, 1e-6)
        assertNull(FarmFormulas.livabilityPct(placed = 0, mortalityTotal = 0))
        assertNull(FarmFormulas.livabilityPct(placed = 100, mortalityTotal = 105))

        val epef = FarmFormulas.epef(livabilityPct = 96.0, liveWtKg = 2.1, ageDays = 35, fcr = 1.65)!!
        // 96 * 2.1 / (35 * 1.65) * 100 = 201.6 / 57.75 * 100 = 349.090909...
        assertEquals(349.0909, epef, 0.001)
        assertNull(FarmFormulas.epef(96.0, 2.1, ageDays = 0, fcr = 1.65))
        assertNull(FarmFormulas.epef(96.0, 2.1, ageDays = 35, fcr = 0.0))
    }

    @Test
    fun henDayAndFishFormulasGuardDivisions() {
        assertEquals(85.0, FarmFormulas.henDayPct(eggs = 850, hensAlive = 1000)!!, 1e-6)
        assertNull(FarmFormulas.henDayPct(eggs = 10, hensAlive = 0))

        // SGR = (ln(500) - ln(50)) / 90 * 100 = ln(10) / 90 * 100 = 2.5584...
        assertEquals(2.5584, FarmFormulas.sgrPctPerDay(50.0, 500.0, 90)!!, 0.001)
        assertNull(FarmFormulas.sgrPctPerDay(0.0, 500.0, 90))
        assertNull(FarmFormulas.sgrPctPerDay(50.0, 500.0, 0))

        assertEquals(425.0, FarmFormulas.biomassKg(survivors = 850, avgWeightG = 500.0)!!, 1e-6)
        assertNull(FarmFormulas.biomassKg(-1, 500.0))
    }

    @Test
    fun financeAndBreedingFormulasMatchSpec() {
        assertEquals(1.4, FarmFormulas.benefitCost(revenue = 14_000.0, totalCost = 10_000.0)!!, 1e-6)
        assertNull(FarmFormulas.benefitCost(14_000.0, 0.0))

        assertEquals(25.0, FarmFormulas.breakEvenPrice(totalCost = 5_000.0, units = 200.0)!!, 1e-6)
        assertNull(FarmFormulas.breakEvenPrice(5_000.0, 0.0))

        assertEquals(20.0, FarmFormulas.roiPct(net = 2_000.0, invested = 10_000.0)!!, 1e-6)
        assertNull(FarmFormulas.roiPct(2_000.0, 0.0))

        assertEquals(10.0, FarmFormulas.paybackMonths(20_000.0, 2_000.0)!!, 1e-6)
        assertNull(FarmFormulas.paybackMonths(20_000.0, -500.0))

        assertEquals(
            150.0,
            FarmFormulas.monthlyDepreciation(cost = 10_000.0, salvage = 1_000.0, lifeMonths = 60)!!,
            1e-6
        )
        assertNull(FarmFormulas.monthlyDepreciation(10_000.0, 1_000.0, 0))
        assertNull(FarmFormulas.monthlyDepreciation(1_000.0, 2_000.0, 12))

        val service = LocalDate.of(2026, 1, 1)
        assertEquals(LocalDate.of(2026, 10, 11), FarmFormulas.expectedCalving(service))
        assertEquals(LocalDate.of(2026, 1, 22), ScheduleFormulas.nextHeatDate(service))
        assertEquals(LocalDate.of(2026, 1, 8), ScheduleFormulas.safeAfterDays(service, 7))
        assertNull(ScheduleFormulas.safeAfterDays(service, 0))
    }
}

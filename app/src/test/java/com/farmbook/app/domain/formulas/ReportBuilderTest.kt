package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.CycleSummary
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.NpkTotals
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.PoultryBatchType
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReportBuilderTest {

    private val today = LocalDate.of(2026, 5, 1)

    @Test
    fun `buildProjectPnlReport computes net profit summary`() {
        val doc = ReportBuilder.buildProjectPnlReport(
            projectName = "Dairy Farm",
            periodLabel = "May 2026",
            entries = listOf(
                LedgerEntry(
                    projectId = "p1",
                    kind = LedgerKind.INCOME,
                    category = "Milk",
                    amountMinor = 50_000L,
                    date = today
                ),
                LedgerEntry(
                    projectId = "p1",
                    kind = LedgerKind.EXPENSE,
                    category = "Feed",
                    amountMinor = 20_000L,
                    date = today
                )
            ),
            formatConfig = FormatConfig(displayCurrency = DisplayCurrency.USD, usdToBdtRate = 100.0)
        )
        assertEquals(2, doc.rows.size)
        val expectedNet = AppFormatter.formatMoney(
            30_000L,
            FormatConfig(displayCurrency = DisplayCurrency.USD, usdToBdtRate = 100.0)
        )
        assertTrue(doc.summaryLines.any { it.contains(expectedNet) })
    }

    @Test
    fun `buildAnimalGrowthReport calculates ADG between two weights`() {
        val animal = Animal(id = "a1", projectId = "p1", tag = "C-01", breed = "Holstein", mode = AnimalMode.DAIRY)
        val doc = ReportBuilder.buildAnimalGrowthReport(
            projectName = "Dairy Farm",
            periodLabel = "May 2026",
            animals = listOf(animal),
            weights = listOf(
                AnimalWeight(
                    animalId = "a1",
                    date = today.minusDays(10),
                    weightKg = 200.0,
                    method = WeightMethod.SCALE
                ),
                AnimalWeight(animalId = "a1", date = today, weightKg = 210.0, method = WeightMethod.SCALE)
            )
        )
        assertEquals(1, doc.rows.size)
        assertEquals("1.00 kg/d", doc.rows.first()[5])
    }

    @Test
    fun `all remaining templates render structured non-empty tables`() {
        val batch = BatchSnapshot(
            batch = Batch(
                projectId = "p2",
                batchCode = "B1",
                batchType = PoultryBatchType.BROILER,
                strain = "Cobb 500",
                placementDate = today.minusDays(20),
                initialCount = 500,
                chickCostMinor = 25_000L
            ),
            ageDays = 20,
            liveCount = 490,
            mortalityTotal = 10,
            livabilityPct = 98.0,
            totalFeedKg = 600.0,
            latestWeighing = null,
            fcr = 1.5,
            epef = 280.0,
            totalEggs = 0,
            todayEggs = 0,
            todayHenDayPct = null
        )
        assertEquals(1, ReportBuilder.buildBatchClosingReport("Poultry", "All", listOf(batch)).rows.size)

        val pond = PondSnapshot(
            pond = Pond(projectId = "p3", name = "Pond-A", areaSqm = 2000.0),
            activeCycle = Cycle(pondId = "pond1", code = "CY-1", startDate = today),
            stockedCount = 1000,
            speciesSummary = "Tilapia",
            latestSampling = null,
            estimatedSurvivors = 950,
            survivalPct = 95.0,
            biomassKg = 120.0,
            totalFeedKg = 180.0,
            fcr = 1.5,
            latestWater = null,
            waterVitals = emptyList(),
            hasWaterAlert = false,
            totalHarvestKg = 0.0
        )
        assertEquals(1, ReportBuilder.buildPondCycleReport("Fish", "All", listOf(pond)).rows.size)

        val plot = Plot(projectId = "p4", name = "Plot A", areaSqm = UnitConversions.areaToSqm(50.0, AreaUnit.DECIMAL))
        val cropSummary = CycleSummary(
            cycle = CropCycle(plotId = plot.id, crop = "Rice", season = "Boro"),
            plot = plot,
            daysSinceSowing = 90,
            totalYieldKg = 1000.0,
            yieldPerDisplayArea = 20.0,
            costMinor = 10_000L,
            revenueMinor = 30_000L,
            netProfitMinor = 20_000L,
            benefitCostRatio = 3.0,
            breakEvenPricePerKgMinor = 10L,
            costPerKgMinor = 10L,
            costPerDisplayAreaMinor = 200L,
            npkTotals = NpkTotals(20.0, 5.0, 5.0),
            phiWarnings = emptyList()
        )
        assertEquals(
            "3.00",
            ReportBuilder.buildCropSeasonReport("Crop", "All", listOf(cropSummary), AreaUnit.DECIMAL)
                .rows.first()[5]
        )

        val worker = Worker(id = "w1", farmId = "f1", name = "Rahim", payType = PayType.DAILY, rateMinor = 1_000L)
        val labourDoc = ReportBuilder.buildLabourSheetReport(
            periodLabel = "May",
            from = today.minusDays(5),
            to = today,
            workers = listOf(worker),
            attendances = listOf(
                Attendance(workerId = "w1", projectId = "p1", date = today, status = AttendanceStatus.PRESENT)
            ),
            payments = listOf(
                WagePayment(workerId = "w1", amountMinor = 1_000L, date = today, type = WagePaymentType.SALARY)
            )
        )
        assertEquals("1.0", labourDoc.rows.first()[3])
    }

    @Test
    fun `bangla taka report uses Bengali digits and preserves fx rate note`() {
        val bnConfig = FormatConfig(
            isBangla = true,
            useBengaliDigits = true,
            displayCurrency = DisplayCurrency.BDT
        )
        val labels = com.farmbook.app.domain.model.ReportLabels(
            fxRateNote = "Rate: ৳120.00 · updated on 18 Dec 2026"
        )
        val doc = ReportBuilder.buildProjectPnlReport(
            projectName = "খামার",
            periodLabel = "ডিসেম্বর ২০২৬",
            entries = listOf(
                LedgerEntry(
                    projectId = "p1",
                    kind = LedgerKind.INCOME,
                    category = "দুধ",
                    amountMinor = 250_000L,
                    date = today
                )
            ),
            formatConfig = bnConfig,
            labels = labels
        )
        assertEquals("Rate: ৳120.00 · updated on 18 Dec 2026", doc.fxRateNote)
        assertTrue(doc.rows.first()[4].contains("২,৫০০"))
        assertTrue(doc.summaryLines.first().contains("৳"))
    }

    @Test
    fun `project pnl report includes unsold stock value unpaid wages true profit and dues when provided`() {
        val doc = ReportBuilder.buildProjectPnlReport(
            projectName = "Mixed Farm",
            periodLabel = "Last 30 days",
            entries = listOf(
                LedgerEntry(
                    projectId = "p1",
                    kind = LedgerKind.INCOME,
                    category = "Milk",
                    amountMinor = 100_000L,
                    date = today
                ),
                LedgerEntry(
                    projectId = "p1",
                    kind = LedgerKind.EXPENSE,
                    category = "Feed",
                    amountMinor = 40_000L,
                    date = today
                )
            ),
            stockOnHandValueMinor = 50_000L,
            unpaidWagesMinor = 15_000L,
            receivablesMinor = 20_000L,
            payablesMinor = 10_000L
        )
        assertEquals(8, doc.summaryLines.size)
        assertTrue(doc.summaryLines.any { it.contains("Unsold stock value") && it.contains("500") })
        assertTrue(doc.summaryLines.any { it.contains("Unpaid worker wages") && it.contains("150") })
        assertTrue(doc.summaryLines.any { it.contains("True adjusted profit") && it.contains("950") })
        assertTrue(
            doc.summaryLines.any {
                it.contains("Receivables / Payables") && it.contains("200") && it.contains("100")
            }
        )
    }
}

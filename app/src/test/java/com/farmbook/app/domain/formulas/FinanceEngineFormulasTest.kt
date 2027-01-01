package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class FinanceEngineFormulasTest {

    @Test
    fun workerEarnedAndDueWagesMatchAttendance() {
        val d = LocalDate.of(2026, 3, 1)
        val attendance = listOf(
            Attendance("1", "w1", "p1", d, AttendanceStatus.PRESENT, hours = 8.0, overtimeHours = 2.0),
            Attendance("2", "w1", "p1", d.plusDays(1), AttendanceStatus.HALF, hours = 4.0),
            Attendance("3", "w1", "p1", d.plusDays(2), AttendanceStatus.ABSENT)
        )
        // Rate = 1600/day -> day1: 1600 + 2/8*1600 (400) = 2000; day2: 800; day3: 0 => total 2800
        val earned = FinanceEngineFormulas.workerEarnedMinor(PayType.DAILY, 1_600L, attendance)
        assertEquals(2_800L, earned)
        assertEquals(1_800L, FinanceEngineFormulas.workerWageDueMinor(earned, 1_000L))
    }

    @Test
    fun assetDepreciationBookValueAndBudgetVarianceMatchHandCalculations() {
        val asset = CapitalAsset(
            id = "a1",
            projectId = "p1",
            name = "Pump",
            costMinor = 120_000L,
            purchaseDate = LocalDate.of(2026, 1, 1),
            salvageValueMinor = 20_000L,
            lifeMonths = 10,
            assetClass = "Equipment"
        )
        // 10_000/month * 3 months (Jan, Feb, Mar) = 30_000; book value = 90_000
        val asOf = LocalDate.of(2026, 3, 20)
        assertEquals(30_000L, FinanceEngineFormulas.assetAccumulatedDepreciationMinor(asset, asOf))
        assertEquals(90_000L, FinanceEngineFormulas.assetBookValueMinor(asset, asOf))

        // Past end of life clamps at salvage value
        val later = LocalDate.of(2027, 6, 1)
        assertEquals(100_000L, FinanceEngineFormulas.assetAccumulatedDepreciationMinor(asset, later))
        assertEquals(20_000L, FinanceEngineFormulas.assetBookValueMinor(asset, later))

        assertEquals(15_000L, FinanceEngineFormulas.budgetVarianceMinor(115_000L, 100_000L))
        assertNull(FinanceEngineFormulas.budgetVarianceMinor(100_000L, null))
    }

    @Test
    fun topCostDriversReturnsTopFiveDescending() {
        val list = (1..7).map { i ->
            CategoryTotal("Cat-$i", LedgerKind.EXPENSE, i * 1_000L)
        }
        val top = FinanceEngineFormulas.topCostDrivers(list)
        assertEquals(listOf("Cat-7", "Cat-6", "Cat-5", "Cat-4", "Cat-3"), top.map { it.category })
    }

    @Test
    fun dueSummaryComputesReceivablesPayablesAndSettlingClampsToAmount() {
        val d = LocalDate.of(2026, 4, 10)
        val salePartial = LedgerEntry(
            id = "e1",
            projectId = "p1",
            kind = LedgerKind.INCOME,
            category = "Batch sale",
            amountMinor = 50_000_00L,
            paidAmountMinor = 20_000_00L,
            date = d,
            partyName = "karim traders"
        )
        val feedCredit = LedgerEntry(
            id = "e2",
            projectId = "p1",
            kind = LedgerKind.EXPENSE,
            category = "Feed",
            amountMinor = 15_000_00L,
            paidAmountMinor = 5_000_00L,
            date = d,
            partyName = "Karim Traders"
        )
        val unnamedExpense = LedgerEntry(
            id = "e3",
            projectId = "p1",
            kind = LedgerKind.EXPENSE,
            category = "Medicine",
            amountMinor = 2_000_00L,
            paidAmountMinor = 0L,
            date = d,
            partyName = null
        )
        val equity = LedgerEntry(
            id = "e4",
            projectId = "p1",
            kind = LedgerKind.INVESTMENT,
            category = "Owner capital",
            amountMinor = 100_000_00L,
            paidAmountMinor = 0L,
            date = d
        )

        val summary = FinanceEngineFormulas.computeDueSummary(
            listOf(salePartial, feedCredit, unnamedExpense, equity),
            unnamedPartyLabel = "Unnamed"
        )
        assertEquals(30_000_00L, summary.totalReceivableMinor)
        assertEquals(12_000_00L, summary.totalPayableMinor)
        assertEquals(3, summary.openEntryCount)
        assertEquals(2, summary.partySummaries.size)
        assertEquals("karim traders", summary.partySummaries.first().partyName)
        assertEquals(30_000_00L, summary.partySummaries.first().receivableMinor)
        assertEquals(10_000_00L, summary.partySummaries.first().payableMinor)
        assertEquals(2, summary.partySummaries.first().openEntryCount)
        assertEquals("Unnamed", summary.partySummaries[1].partyName)

        val settledPartial = FinanceEngineFormulas.applyDuePayment(salePartial, 12_000_00L)
        assertEquals(18_000_00L, FinanceEngineFormulas.entryDueMinor(settledPartial))
        val settledFull = FinanceEngineFormulas.applyDuePayment(settledPartial, 99_000_00L)
        assertEquals(0L, FinanceEngineFormulas.entryDueMinor(settledFull))
        assertEquals(50_000_00L, settledFull.paidAmountMinor)
    }

    @Test
    fun wageAccrualsProjectedBurnRateAndFarmNetWorthComputeAccurately() {
        val d = LocalDate.of(2026, 6, 1)
        val workers = listOf(
            Worker(id = "w1", farmId = "f1", name = "Rahim", payType = PayType.DAILY, rateMinor = 500_00L),
            Worker(id = "w2", farmId = "f1", name = "Karim", payType = PayType.DAILY, rateMinor = 600_00L)
        )
        val attendance = listOf(
            Attendance("a1", "w1", "p1", d, AttendanceStatus.PRESENT, hours = 8.0),
            Attendance("a2", "w1", "p1", d.plusDays(1), AttendanceStatus.PRESENT, hours = 8.0),
            Attendance("a3", "w2", "p2", d, AttendanceStatus.PRESENT, hours = 8.0)
        )
        val payments = listOf(
            WagePayment(
                id = "wp1",
                workerId = "w1",
                projectId = "p1",
                amountMinor = 400_00L,
                date = d.plusDays(1),
                type = WagePaymentType.SALARY
            )
        )
        val farmTotals = FinanceAnalyticsFormulas.computeWageAccruals(
            workers,
            attendance,
            payments,
            scopedProjectId = null
        )
        assertEquals(1_600_00L, farmTotals.totalEarnedMinor)
        assertEquals(400_00L, farmTotals.totalPaidMinor)
        assertEquals(1_200_00L, farmTotals.totalUnpaidDueMinor)
        assertEquals(2, farmTotals.workersWithDueCount)

        val p1Totals = FinanceAnalyticsFormulas.computeWageAccruals(
            workers,
            attendance,
            payments,
            scopedProjectId = "p1"
        )
        assertEquals(1_000_00L, p1Totals.totalEarnedMinor)
        assertEquals(600_00L, p1Totals.totalUnpaidDueMinor)
        assertEquals(1, p1Totals.workersWithDueCount)

        // Day 15 of 30 with 60,000 spent -> projected 120,000
        assertEquals(120_000L, FinanceAnalyticsFormulas.projectedMonthSpendMinor(60_000L, 15, 30))
        assertNull(FinanceAnalyticsFormulas.projectedMonthSpendMinor(0L, 15, 30))

        val nw = FinanceAnalyticsFormulas.computeFarmNetWorth(
            assetBookValueMinor = 500_000_00L,
            stockValueMinor = 50_000_00L,
            receivablesMinor = 30_000_00L,
            payablesMinor = 10_000_00L,
            unpaidWagesMinor = 5_000_00L
        )
        assertEquals(565_000_00L, nw.netPositionMinor)
    }
}

package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.CategoryTotal
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

data class WageAccrualTotals(
    val totalEarnedMinor: Long = 0L,
    val totalPaidMinor: Long = 0L,
    val totalUnpaidDueMinor: Long = 0L,
    val workersWithDueCount: Int = 0
)

data class FarmNetWorthSummary(
    val assetBookValueMinor: Long = 0L,
    val stockValueMinor: Long = 0L,
    val receivablesMinor: Long = 0L,
    val payablesMinor: Long = 0L,
    val unpaidWagesMinor: Long = 0L,
    val netPositionMinor: Long = 0L
) {
    val hasAnyComponent: Boolean
        get() = assetBookValueMinor != 0L ||
            stockValueMinor != 0L ||
            receivablesMinor != 0L ||
            payablesMinor != 0L ||
            unpaidWagesMinor != 0L
}

data class PartyDueSummary(
    val partyName: String,
    val receivableMinor: Long,
    val payableMinor: Long,
    val openEntryCount: Int
) {
    val netDueMinor: Long get() = receivableMinor - payableMinor
    val totalExposureMinor: Long get() = receivableMinor + payableMinor
}

data class DueTotalsSummary(
    val totalReceivableMinor: Long = 0L,
    val totalPayableMinor: Long = 0L,
    val openEntryCount: Int = 0,
    val partySummaries: List<PartyDueSummary> = emptyList()
)

object FinanceEngineFormulas {

    fun workerEarnedMinor(payType: PayType, rateMinor: Long, attendance: List<Attendance>): Long {
        if (rateMinor <= 0L || attendance.isEmpty()) return 0L
        return when (payType) {
            PayType.DAILY -> dailyEarnedMinor(rateMinor, attendance)
            PayType.MONTHLY -> monthlyEarnedMinor(rateMinor, attendance)
            PayType.PIECE -> pieceEarnedMinor(rateMinor, attendance)
        }
    }

    private fun dailyEarnedMinor(rateMinor: Long, attendance: List<Attendance>): Long = attendance.sumOf { record ->
        val base = rateMinor * record.status.dayFraction()
        val overtime = (record.overtimeHours ?: 0.0).coerceAtLeast(0.0) * (rateMinor / 8.0)
        (base + overtime).roundToLong()
    }

    private fun monthlyEarnedMinor(rateMinor: Long, attendance: List<Attendance>): Long {
        val effectiveDays = attendance.sumOf { it.status.dayFraction() }
        return (rateMinor / 30.0 * effectiveDays).roundToLong()
    }

    private fun pieceEarnedMinor(rateMinor: Long, attendance: List<Attendance>): Long = attendance.sumOf { record ->
        val units = when (record.status) {
            AttendanceStatus.ABSENT -> 0.0
            AttendanceStatus.HALF -> record.hours ?: 0.5
            AttendanceStatus.PRESENT -> record.hours ?: 1.0
        }
        (rateMinor * units).roundToLong()
    }

    private fun AttendanceStatus.dayFraction(): Double = when (this) {
        AttendanceStatus.PRESENT -> 1.0
        AttendanceStatus.HALF -> 0.5
        AttendanceStatus.ABSENT -> 0.0
    }

    fun workerWageDueMinor(earnedMinor: Long, paidMinor: Long): Long = earnedMinor - paidMinor

    fun budgetVarianceMinor(actualMinor: Long, budgetMinor: Long?): Long? {
        if (budgetMinor == null || budgetMinor <= 0L) return null
        return actualMinor - budgetMinor
    }

    fun budgetUsageRatio(actualMinor: Long, budgetMinor: Long?): Float? {
        if (budgetMinor == null || budgetMinor <= 0L) return null
        return (actualMinor.toDouble() / budgetMinor.toDouble()).toFloat().coerceAtLeast(0f)
    }

    fun assetAccumulatedDepreciationMinor(asset: CapitalAsset, asOfDate: LocalDate = LocalDate.now()): Long {
        if (asset.lifeMonths <= 0 || asset.purchaseDate.isAfter(asOfDate)) return 0L
        val monthly = FarmFormulas.monthlyDepreciation(
            cost = asset.costMinor.toDouble(),
            salvage = asset.salvageValueMinor.toDouble(),
            lifeMonths = asset.lifeMonths
        ) ?: return 0L
        val monthsElapsed = (
            ChronoUnit.MONTHS.between(
                YearMonth.from(asset.purchaseDate),
                YearMonth.from(asOfDate)
            ).toInt() + 1
            ).coerceIn(0, asset.lifeMonths)
        return (monthly * monthsElapsed).roundToLong()
    }

    fun assetBookValueMinor(asset: CapitalAsset, asOfDate: LocalDate = LocalDate.now()): Long {
        val dep = assetAccumulatedDepreciationMinor(asset, asOfDate)
        return (asset.costMinor - dep).coerceAtLeast(asset.salvageValueMinor)
    }

    fun assetPeriodDepreciationMinor(asset: CapitalAsset, from: LocalDate, to: LocalDate): Long {
        if (asset.lifeMonths <= 0 || asset.purchaseDate.isAfter(to) || to.isBefore(from)) return 0L
        val monthly = FarmFormulas.monthlyDepreciation(
            cost = asset.costMinor.toDouble(),
            salvage = asset.salvageValueMinor.toDouble(),
            lifeMonths = asset.lifeMonths
        ) ?: return 0L

        val startMonth = YearMonth.from(if (from.isAfter(asset.purchaseDate)) from else asset.purchaseDate)
        val lifeEndMonth = YearMonth.from(asset.purchaseDate).plusMonths(asset.lifeMonths.toLong() - 1L)
        val requestedEndMonth = YearMonth.from(to)
        val effectiveEnd = if (requestedEndMonth.isBefore(lifeEndMonth)) requestedEndMonth else lifeEndMonth
        if (effectiveEnd.isBefore(startMonth)) return 0L

        val spanDays = (ChronoUnit.DAYS.between(from, to).toInt() + 1).coerceAtLeast(1)
        val monthsActive = if (spanDays <= 31) {
            1
        } else {
            ChronoUnit.MONTHS.between(startMonth, effectiveEnd).toInt() + 1
        }
        return (monthly * monthsActive.coerceAtMost(asset.lifeMonths)).roundToLong().coerceAtLeast(0L)
    }

    fun topCostDrivers(categories: List<CategoryTotal>, limit: Int = 5): List<CategoryTotal> =
        categories.sortedByDescending { it.totalMinor }.take(limit)

    fun entryDueMinor(entry: LedgerEntry): Long {
        if (!isReceivableKind(entry.kind) && !isPayableKind(entry.kind)) return 0L
        return (entry.amountMinor - entry.paidAmountMinor).coerceAtLeast(0L)
    }

    fun isReceivableKind(kind: LedgerKind): Boolean = kind == LedgerKind.INCOME

    fun isPayableKind(kind: LedgerKind): Boolean = kind == LedgerKind.EXPENSE || kind == LedgerKind.LABOUR

    fun computeDueSummary(entries: List<LedgerEntry>, unnamedPartyLabel: String): DueTotalsSummary {
        var totalReceivable = 0L
        var totalPayable = 0L
        var openCount = 0
        val buckets = linkedMapOf<String, MutablePartyBucket>()

        entries.forEach { entry ->
            val due = entryDueMinor(entry)
            if (due > 0L) {
                openCount++
                val displayParty = entry.partyName?.trim()?.takeIf { it.isNotEmpty() } ?: unnamedPartyLabel
                val key = displayParty.lowercase()
                val bucket = buckets.getOrPut(key) { MutablePartyBucket(displayParty) }
                if (isReceivableKind(entry.kind)) {
                    totalReceivable += due
                    bucket.receivableMinor += due
                } else {
                    totalPayable += due
                    bucket.payableMinor += due
                }
                bucket.openCount++
            }
        }

        val summaries = buckets.values
            .map { PartyDueSummary(it.partyName, it.receivableMinor, it.payableMinor, it.openCount) }
            .sortedByDescending { it.totalExposureMinor }

        return DueTotalsSummary(
            totalReceivableMinor = totalReceivable,
            totalPayableMinor = totalPayable,
            openEntryCount = openCount,
            partySummaries = summaries
        )
    }

    fun applyDuePayment(entry: LedgerEntry, paymentMinor: Long): LedgerEntry {
        val add = paymentMinor.coerceAtLeast(0L)
        val updatedPaid = (entry.paidAmountMinor + add).coerceIn(0L, entry.amountMinor)
        return entry.copy(paidAmountMinor = updatedPaid)
    }

    private data class MutablePartyBucket(
        val partyName: String,
        var receivableMinor: Long = 0L,
        var payableMinor: Long = 0L,
        var openCount: Int = 0
    )
}

/**
 * Pure accrual, burn-rate pace, and net-worth formulas separated cleanly for analytics reporting.
 */
object FinanceAnalyticsFormulas {

    fun computeWageAccruals(
        workers: List<Worker>,
        attendance: List<Attendance>,
        payments: List<WagePayment>,
        scopedProjectId: String? = null
    ): WageAccrualTotals {
        val attByWorker = attendance.groupBy { it.workerId }
        val payByWorker = payments.groupBy { it.workerId }
        var totalEarned = 0L
        var totalPaid = 0L
        var totalDue = 0L
        var dueCount = 0

        workers.forEach { worker ->
            val rawAtt = attByWorker[worker.id].orEmpty()
            val rawPay = payByWorker[worker.id].orEmpty()
            val scopedAtt = if (scopedProjectId == null) {
                rawAtt
            } else {
                rawAtt.filter { it.projectId == scopedProjectId }
            }
            val singleProjectWorker = scopedProjectId != null &&
                rawAtt.isNotEmpty() &&
                rawAtt.all { it.projectId == scopedProjectId }
            val scopedPay = if (scopedProjectId == null) {
                rawPay
            } else {
                rawPay.filter { it.projectId == scopedProjectId || (it.projectId == null && singleProjectWorker) }
            }
            val earned = FinanceEngineFormulas.workerEarnedMinor(worker.payType, worker.rateMinor, scopedAtt)
            val paid = scopedPay.sumOf { it.amountMinor }
            val due = FinanceEngineFormulas.workerWageDueMinor(earned, paid).coerceAtLeast(0L)
            totalEarned += earned
            totalPaid += paid
            totalDue += due
            if (due > 0L) dueCount++
        }

        return WageAccrualTotals(
            totalEarnedMinor = totalEarned,
            totalPaidMinor = totalPaid,
            totalUnpaidDueMinor = totalDue,
            workersWithDueCount = dueCount
        )
    }

    fun projectedMonthSpendMinor(actualThisMonthMinor: Long, dayOfMonth: Int, daysInMonth: Int): Long? {
        if (actualThisMonthMinor <= 0L || dayOfMonth <= 0 || daysInMonth <= 0) return null
        val effectiveDay = dayOfMonth.coerceAtMost(daysInMonth)
        return (actualThisMonthMinor.toDouble() / effectiveDay.toDouble() * daysInMonth.toDouble()).roundToLong()
    }

    fun computeFarmNetWorth(
        assetBookValueMinor: Long,
        stockValueMinor: Long,
        receivablesMinor: Long,
        payablesMinor: Long,
        unpaidWagesMinor: Long
    ): FarmNetWorthSummary {
        val net = assetBookValueMinor + stockValueMinor + receivablesMinor - payablesMinor - unpaidWagesMinor
        return FarmNetWorthSummary(
            assetBookValueMinor = assetBookValueMinor,
            stockValueMinor = stockValueMinor,
            receivablesMinor = receivablesMinor,
            payablesMinor = payablesMinor,
            unpaidWagesMinor = unpaidWagesMinor,
            netPositionMinor = net
        )
    }
}

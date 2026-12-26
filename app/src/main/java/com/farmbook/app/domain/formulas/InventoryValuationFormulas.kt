package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

data class StockValuationSnapshot(
    val onHandQty: Double,
    val avgUnitCostMinor: Long,
    val stockValueMinor: Long,
    val consumedCostTotalMinor: Long,
    val avgDailyUsageQty: Double?,
    val estimatedDaysLeft: Int?
)

/**
 * Pure weighted-average inventory valuation, consumption cost, and depletion forecasting.
 */
object InventoryValuationFormulas {

    private const val USAGE_LOOKBACK_DAYS = 13L
    private const val USAGE_WINDOW_MAX_DAYS = 14

    private data class RunningLedger(
        val onHandQty: Double = 0.0,
        val poolValueMinor: Double = 0.0,
        val avgCostMinor: Double = 0.0,
        val consumedCostMinor: Double = 0.0
    ) {
        fun apply(movement: StockMovement): RunningLedger {
            if (movement.qtyDelta > 0.0) return applyInflow(movement)
            if (movement.qtyDelta < 0.0) return applyOutflow(movement)
            return this
        }

        private fun applyInflow(movement: StockMovement): RunningLedger {
            val unitRate = if (movement.unitCostMinor > 0L) movement.unitCostMinor.toDouble() else avgCostMinor
            val newPool = (poolValueMinor + movement.qtyDelta * unitRate).coerceAtLeast(0.0)
            val newOnHand = onHandQty + movement.qtyDelta
            val newAvg = if (newOnHand > 0.0) (newPool / newOnHand).coerceAtLeast(0.0) else avgCostMinor
            return copy(onHandQty = newOnHand, poolValueMinor = newPool, avgCostMinor = newAvg)
        }

        private fun applyOutflow(movement: StockMovement): RunningLedger {
            val usedQty = -movement.qtyDelta
            val rate = if (movement.unitCostMinor > 0L) movement.unitCostMinor.toDouble() else avgCostMinor
            val stepCost = usedQty * rate
            val remainingPool = (poolValueMinor - stepCost).coerceAtLeast(0.0)
            val remainingQty = onHandQty - usedQty
            val nextAvg = if (remainingQty > 0.0 && remainingPool > 0.0) {
                (remainingPool / remainingQty).coerceAtLeast(0.0)
            } else {
                avgCostMinor
            }
            return copy(
                onHandQty = remainingQty,
                poolValueMinor = if (remainingQty <= 0.0) 0.0 else remainingPool,
                avgCostMinor = nextAvg,
                consumedCostMinor = consumedCostMinor + stepCost
            )
        }
    }

    fun computeValuation(
        item: InventoryItem,
        movements: List<StockMovement>,
        today: LocalDate = LocalDate.now()
    ): StockValuationSnapshot {
        val sorted = movements.sortedWith(compareBy<StockMovement> { it.date }.thenBy { it.createdAt })
        val ledger = sorted.fold(RunningLedger()) { acc, movement -> acc.apply(movement) }
        val stockValue = if (ledger.onHandQty > 0.0) {
            ledger.poolValueMinor.roundToLong().coerceAtLeast(0L)
        } else {
            0L
        }
        val avgDaily = computeAverageDailyUsage(sorted, today)
        val daysLeft = estimateDaysRemaining(
            onHand = ledger.onHandQty,
            avgDaily = avgDaily,
            minStock = item.minStock,
            hasMovements = sorted.isNotEmpty()
        )
        return StockValuationSnapshot(
            onHandQty = ledger.onHandQty,
            avgUnitCostMinor = ledger.avgCostMinor.roundToLong().coerceAtLeast(0L),
            stockValueMinor = stockValue,
            consumedCostTotalMinor = ledger.consumedCostMinor.roundToLong().coerceAtLeast(0L),
            avgDailyUsageQty = avgDaily,
            estimatedDaysLeft = daysLeft
        )
    }

    private fun computeAverageDailyUsage(sorted: List<StockMovement>, today: LocalDate): Double? {
        val windowStart = today.minusDays(USAGE_LOOKBACK_DAYS)
        val recentUsage = sorted.filter {
            (it.reason == StockReason.USAGE || it.reason == StockReason.WASTE) &&
                it.qtyDelta < 0.0 &&
                !it.date.isBefore(windowStart) &&
                !it.date.isAfter(today)
        }
        val totalRecentUsed = recentUsage.sumOf { -it.qtyDelta }
        if (recentUsage.isEmpty() || totalRecentUsed <= 0.0) return null
        val firstDay = recentUsage.minOf { it.date }
        val spanDays = (ChronoUnit.DAYS.between(firstDay, today).toInt() + 1)
            .coerceIn(1, USAGE_WINDOW_MAX_DAYS)
        return totalRecentUsed / spanDays.toDouble()
    }

    private fun estimateDaysRemaining(
        onHand: Double,
        avgDaily: Double?,
        minStock: Double,
        hasMovements: Boolean
    ): Int? = when {
        onHand > 0.0 && avgDaily != null && avgDaily > 0.0 -> (onHand / avgDaily).toInt().coerceAtLeast(0)
        onHand <= 0.0 && minStock >= 0.0 && hasMovements -> 0
        else -> null
    }

    fun computeUsageCostMinor(qty: Double, unitCostMinor: Long): Long {
        if (qty <= 0.0 || unitCostMinor <= 0L) return 0L
        return (qty * unitCostMinor.toDouble()).roundToLong()
    }

    fun linkedConsumptionCostMinor(linkedIds: Set<String>, movements: List<StockMovement>): Long {
        if (linkedIds.isEmpty()) return 0L
        return movements
            .asSequence()
            .filter {
                it.linkedLogId in linkedIds &&
                    it.qtyDelta < 0.0 &&
                    (it.reason == StockReason.USAGE || it.reason == StockReason.WASTE)
            }
            .sumOf { computeUsageCostMinor(-it.qtyDelta, it.unitCostMinor) }
    }
}

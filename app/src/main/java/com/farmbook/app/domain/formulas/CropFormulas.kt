package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropActivityType
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.domain.model.CycleSummary
import com.farmbook.app.domain.model.NpkTotals
import com.farmbook.app.domain.model.PhiWarning
import com.farmbook.app.domain.model.Plot
import com.farmbook.app.domain.model.SeasonComparison
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

/**
 * Pure, deterministic agronomy, NPK, PHI, yield, and season economics calculations.
 * Missing or undefined values return null (displayed as "—").
 */
object CropFormulas {

    fun npkTotals(activities: List<CropActivity>): NpkTotals {
        var nKg = 0.0
        var pKg = 0.0
        var kKg = 0.0
        activities.filter { it.type == CropActivityType.FERTILIZER }.forEach { act ->
            val qty = act.qty?.takeIf { it > 0.0 } ?: return@forEach
            nKg += qty * (act.nPct ?: 0.0) / 100.0
            pKg += qty * (act.pPct ?: 0.0) / 100.0
            kKg += qty * (act.kPct ?: 0.0) / 100.0
        }
        return NpkTotals(nKg = nKg, pKg = pKg, kKg = kKg)
    }

    fun activePhiWarnings(activities: List<CropActivity>, asOf: LocalDate): List<PhiWarning> =
        activities.mapNotNull { act ->
            val phi = act.phiDays?.takeIf { it > 0 } ?: return@mapNotNull null
            val safeDate = act.date.plusDays(phi.toLong())
            if (safeDate.isBefore(asOf)) return@mapNotNull null
            val daysLeft = ChronoUnit.DAYS.between(asOf, safeDate).toInt()
            PhiWarning(
                product = act.product?.takeIf { it.isNotBlank() } ?: act.type.name,
                safeHarvestDate = safeDate,
                daysRemaining = daysLeft
            )
        }.sortedByDescending { it.safeHarvestDate }

    fun harvestRevenueMinor(soldQtyKg: Double?, pricePerKgMinor: Long?): Long {
        if (soldQtyKg == null || soldQtyKg <= 0.0) return 0L
        if (pricePerKgMinor == null || pricePerKgMinor <= 0L) return 0L
        return (soldQtyKg * pricePerKgMinor.toDouble()).roundToLong()
    }

    fun yieldPerDisplayArea(
        totalYieldKg: Double,
        areaSqm: Double,
        unit: AreaUnit,
        bighaDecimals: Double = UnitConversions.DEFAULT_BIGHA_DECIMALS
    ): Double? {
        if (totalYieldKg < 0.0 || areaSqm <= 0.0) return null
        val displayArea = UnitConversions.areaFromSqm(areaSqm, unit, bighaDecimals)
        if (displayArea <= 0.0) return null
        return totalYieldKg / displayArea
    }

    fun costPerDisplayAreaMinor(
        totalCostMinor: Long,
        areaSqm: Double,
        unit: AreaUnit,
        bighaDecimals: Double = UnitConversions.DEFAULT_BIGHA_DECIMALS
    ): Long? {
        if (totalCostMinor < 0L || areaSqm <= 0.0) return null
        val displayArea = UnitConversions.areaFromSqm(areaSqm, unit, bighaDecimals)
        if (displayArea <= 0.0) return null
        return (totalCostMinor.toDouble() / displayArea).roundToLong()
    }

    fun nextStage(current: CropStage): CropStage =
        CropStage.entries.firstOrNull { it.stepIndex == current.stepIndex + 1 } ?: current

    @Suppress("LongParameterList")
    fun computeCycleSummary(
        cycle: CropCycle,
        plot: Plot,
        activities: List<CropActivity>,
        harvests: List<CropHarvest>,
        asOf: LocalDate,
        displayAreaUnit: AreaUnit = plot.areaDisplayUnit,
        bighaDecimals: Double = UnitConversions.DEFAULT_BIGHA_DECIMALS
    ): CycleSummary {
        val daysSinceSowing = cycle.sowDate?.let { ChronoUnit.DAYS.between(it, asOf).toInt().coerceAtLeast(0) }
        val totalYieldKg = harvests.sumOf { it.qtyKg }
        val seedCost = cycle.seedCostMinor ?: 0L
        val actCost = activities.sumOf { it.costMinor ?: 0L }
        val totalCost = seedCost + actCost
        val revenue = harvests.sumOf { it.totalRevenueMinor }
        val net = revenue - totalCost
        val bc = FarmFormulas.benefitCost(revenue.toDouble(), totalCost.toDouble())
        val breakEven = FarmFormulas.breakEvenPrice(totalCost.toDouble(), totalYieldKg)?.roundToLong()
        val costPerKg = FarmFormulas.costPerUnit(totalCost.toDouble(), totalYieldKg)?.roundToLong()
        return CycleSummary(
            cycle = cycle,
            plot = plot,
            daysSinceSowing = daysSinceSowing,
            totalYieldKg = totalYieldKg,
            yieldPerDisplayArea = if (totalYieldKg > 0.0) {
                yieldPerDisplayArea(totalYieldKg, plot.areaSqm, displayAreaUnit, bighaDecimals)
            } else {
                null
            },
            costMinor = totalCost,
            revenueMinor = revenue,
            netProfitMinor = net,
            benefitCostRatio = bc,
            breakEvenPricePerKgMinor = breakEven,
            costPerKgMinor = costPerKg,
            costPerDisplayAreaMinor = costPerDisplayAreaMinor(totalCost, plot.areaSqm, displayAreaUnit, bighaDecimals),
            npkTotals = npkTotals(activities),
            phiWarnings = activePhiWarnings(activities, asOf)
        )
    }

    fun compareSeasons(current: CycleSummary, previous: CycleSummary?): SeasonComparison {
        val yieldDelta = if (previous != null && previous.totalYieldKg > 0.0 && current.totalYieldKg > 0.0) {
            (current.totalYieldKg - previous.totalYieldKg) / previous.totalYieldKg * 100.0
        } else {
            null
        }
        val curBc = current.benefitCostRatio
        val prevBc = previous?.benefitCostRatio
        val bcDelta = if (curBc != null && prevBc != null) curBc - prevBc else null
        return SeasonComparison(
            current = current,
            previous = previous,
            yieldDeltaPct = yieldDelta,
            bcDelta = bcDelta
        )
    }
}

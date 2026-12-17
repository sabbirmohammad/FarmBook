package com.farmbook.app.domain.formulas

import java.time.LocalDate
import kotlin.math.ln

/**
 * Pure, deterministic agricultural and financial formulas.
 * All divisions are guarded; missing or undefined values return null (displayed as "—").
 */
object FarmFormulas {
    private const val SCHAEFFER_DIVISOR = 10838.0
    private const val GESTATION_DAYS = 283L

    fun tapeWeightKg(hgCm: Double, blCm: Double, calibrationFactor: Double = 1.0): Double? {
        if (hgCm <= 0.0 || blCm <= 0.0 || calibrationFactor <= 0.0) return null
        return hgCm * hgCm * blCm / SCHAEFFER_DIVISOR * calibrationFactor
    }

    fun calibrationFactor(scaleWeightKg: Double, rawTapeEstimateKg: Double): Double? {
        if (scaleWeightKg <= 0.0 || rawTapeEstimateKg <= 0.0) return null
        return scaleWeightKg / rawTapeEstimateKg
    }

    fun adg(wPrev: Double, wNow: Double, days: Int): Double? {
        if (days <= 0 || wPrev < 0.0 || wNow < 0.0) return null
        return (wNow - wPrev) / days
    }

    fun weightDeltaPct(wPrev: Double, wNow: Double): Double? {
        if (wPrev <= 0.0 || wNow < 0.0) return null
        return (wNow - wPrev) / wPrev * 100.0
    }

    fun daysToTargetWeight(currentKg: Double, targetKg: Double, recentAdgKgPerDay: Double?): Int? {
        if (recentAdgKgPerDay == null || recentAdgKgPerDay <= 0.0) return null
        val remaining = targetKg - currentKg
        if (remaining <= 0.0) return 0
        return kotlin.math.ceil(remaining / recentAdgKgPerDay).toInt()
    }

    fun fcr(feedKg: Double, gainKg: Double): Double? {
        if (feedKg < 0.0 || gainKg <= 0.0) return null
        return feedKg / gainKg
    }

    fun livabilityPct(placed: Int, mortalityTotal: Int): Double? {
        if (placed <= 0 || mortalityTotal < 0 || mortalityTotal > placed) return null
        return (placed - mortalityTotal) * 100.0 / placed
    }

    fun epef(livabilityPct: Double, liveWtKg: Double, ageDays: Int, fcr: Double): Double? {
        if (ageDays <= 0 || fcr <= 0.0) return null
        if (livabilityPct < 0.0 || liveWtKg < 0.0) return null
        return livabilityPct * liveWtKg / (ageDays * fcr) * 100.0
    }

    fun henDayPct(eggs: Int, hensAlive: Int): Double? {
        if (hensAlive <= 0 || eggs < 0) return null
        return eggs * 100.0 / hensAlive
    }

    fun sgrPctPerDay(w1: Double, w2: Double, days: Int): Double? {
        if (w1 <= 0.0 || w2 <= 0.0 || days <= 0) return null
        return (ln(w2) - ln(w1)) / days * 100.0
    }

    fun biomassKg(survivors: Int, avgWeightG: Double): Double? {
        if (survivors < 0 || avgWeightG < 0.0) return null
        return survivors * avgWeightG / 1000.0
    }

    fun feedRatePctOfBiomass(dailyFeedKg: Double, biomassKg: Double): Double? {
        if (dailyFeedKg < 0.0 || biomassKg <= 0.0) return null
        return dailyFeedKg / biomassKg * 100.0
    }

    fun benefitCost(revenue: Double, totalCost: Double): Double? {
        if (revenue < 0.0 || totalCost <= 0.0) return null
        return revenue / totalCost
    }

    fun breakEvenPrice(totalCost: Double, units: Double): Double? {
        if (totalCost < 0.0 || units <= 0.0) return null
        return totalCost / units
    }

    fun costPerUnit(totalCost: Double, unitsProduced: Double): Double? {
        if (totalCost < 0.0 || unitsProduced <= 0.0) return null
        return totalCost / unitsProduced
    }

    fun roiPct(net: Double, invested: Double): Double? {
        if (invested <= 0.0) return null
        return net / invested * 100.0
    }

    fun paybackMonths(totalInvested: Double, averageMonthlyNetProfit: Double): Double? {
        if (totalInvested <= 0.0 || averageMonthlyNetProfit <= 0.0) return null
        return totalInvested / averageMonthlyNetProfit
    }

    fun monthlyDepreciation(cost: Double, salvage: Double, lifeMonths: Int): Double? {
        if (lifeMonths <= 0 || cost < 0.0) return null
        if (salvage < 0.0 || salvage > cost) return null
        return (cost - salvage) / lifeMonths
    }

    fun expectedCalving(serviceDate: LocalDate): LocalDate = serviceDate.plusDays(GESTATION_DAYS)
}

/**
 * Pure schedule date helpers for reproduction and withdrawal tracking.
 */
object ScheduleFormulas {
    fun nextHeatDate(heatDate: LocalDate): LocalDate = heatDate.plusDays(21L)

    fun safeAfterDays(eventDate: LocalDate, withdrawalDays: Int): LocalDate? {
        if (withdrawalDays <= 0) return null
        return eventDate.plusDays(withdrawalDays.toLong())
    }
}

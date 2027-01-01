package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalProfitSummary
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WeightMethod
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToLong

enum class BreedingStage {
    OPEN,
    HEAT,
    SERVED,
    PREGNANT,
    DRY,
    CALVING_SOON
}

data class WeightComparison(
    val older: AnimalWeight,
    val newer: AnimalWeight,
    val daysBetween: Int,
    val deltaKg: Double,
    val deltaPct: Double?,
    val adgKgPerDay: Double?,
    val heartGirthDeltaCm: Double?,
    val bodyLengthDeltaCm: Double?,
    val bcsDelta: Double?
)

/**
 * Pure domain calculations for cattle growth, milk economics, breeding stages, and withdrawals.
 */
object CowFormulas {
    private const val LARGE_CHANGE_THRESHOLD_PCT = 15.0
    private const val CALVING_SOON_DAYS = 21L
    private const val TARGET_BAND_SPREAD = 0.08

    fun shouldWarnLargeWeightChange(
        previousWeightKg: Double?,
        newWeightKg: Double,
        thresholdPct: Double = LARGE_CHANGE_THRESHOLD_PCT
    ): Boolean {
        if (previousWeightKg == null || previousWeightKg <= 0.0 || newWeightKg <= 0.0) return false
        val pct = abs(newWeightKg - previousWeightKg) / previousWeightKg * 100.0
        return pct >= thresholdPct
    }

    fun isDairyMilkingCandidate(animal: Animal): Boolean = animal.status == AnimalStatus.ACTIVE &&
        animal.sex == AnimalSex.FEMALE &&
        animal.mode != AnimalMode.CALF &&
        animal.mode != AnimalMode.BEEF

    fun activeMilkWithdrawalEndDate(events: List<HealthEvent>, today: LocalDate = LocalDate.now()): LocalDate? = events
        .mapNotNull { event ->
            event.withdrawalMilkDays?.let { days ->
                ScheduleFormulas.safeAfterDays(event.date, days)
            }
        }
        .filter { !it.isBefore(today) }
        .maxOrNull()

    fun activeMeatWithdrawalEndDate(events: List<HealthEvent>, today: LocalDate = LocalDate.now()): LocalDate? = events
        .mapNotNull { event ->
            event.withdrawalMeatDays?.let { days ->
                ScheduleFormulas.safeAfterDays(event.date, days)
            }
        }
        .filter { !it.isBefore(today) }
        .maxOrNull()

    fun feedCostPerLitreMinor(totalFeedCostMinor: Long, totalMilkLitres: Double): Long? {
        if (totalFeedCostMinor < 0L || totalMilkLitres <= 0.0) return null
        return (totalFeedCostMinor.toDouble() / totalMilkLitres).roundToLong()
    }

    fun feedCostPerKgGainMinor(totalFeedCostMinor: Long, totalGainKg: Double): Long? {
        if (totalFeedCostMinor < 0L || totalGainKg <= 0.0) return null
        return (totalFeedCostMinor.toDouble() / totalGainKg).roundToLong()
    }

    fun animalAgeMonths(dob: LocalDate?, asOfDate: LocalDate = LocalDate.now()): Int? {
        if (dob == null || dob.isAfter(asOfDate)) return null
        return ChronoUnit.MONTHS.between(dob, asOfDate).toInt().coerceAtLeast(0)
    }

    fun targetBandAtAgeMonths(
        curves: List<TargetCurve>,
        ageMonths: Int,
        preferredMode: String? = null
    ): ClosedFloatingPointRange<Double>? {
        if (curves.isEmpty() || ageMonths < 0) return null
        val filtered = preferredMode
            ?.let { mode -> curves.filter { it.breedOrMode.equals(mode, ignoreCase = true) } }
            ?.takeIf { it.isNotEmpty() }
            ?: curves
        val sorted = filtered.sortedBy { it.ageMonths }
        val exact = sorted.firstOrNull { it.ageMonths == ageMonths }?.targetKg
        val target = exact ?: interpolateTarget(sorted, ageMonths) ?: return null
        val low = (target * (1.0 - TARGET_BAND_SPREAD)).coerceAtLeast(0.0)
        val high = target * (1.0 + TARGET_BAND_SPREAD)
        return low..high
    }

    private fun interpolateTarget(sorted: List<TargetCurve>, ageMonths: Int): Double? {
        val interpolated = when {
            sorted.isEmpty() -> null

            ageMonths <= sorted.first().ageMonths -> sorted.first().targetKg

            ageMonths >= sorted.last().ageMonths -> sorted.last().targetKg

            else -> sorted.zipWithNext().firstNotNullOfOrNull { (a, b) ->
                if (ageMonths in a.ageMonths..b.ageMonths) {
                    val span = (b.ageMonths - a.ageMonths).takeIf { it > 0 }
                    if (span == null) {
                        a.targetKg
                    } else {
                        val fraction = (ageMonths - a.ageMonths).toDouble() / span.toDouble()
                        a.targetKg + (b.targetKg - a.targetKg) * fraction
                    }
                } else {
                    null
                }
            } ?: sorted.last().targetKg
        }
        return interpolated
    }

    fun projectedTargetDate(
        currentWeightKg: Double,
        targetWeightKg: Double?,
        recentAdgKgPerDay: Double?,
        fromDate: LocalDate = LocalDate.now()
    ): LocalDate? {
        if (targetWeightKg == null || targetWeightKg <= 0.0) return null
        val days = FarmFormulas.daysToTargetWeight(currentWeightKg, targetWeightKg, recentAdgKgPerDay) ?: return null
        return fromDate.plusDays(days.toLong())
    }

    fun compareWeights(first: AnimalWeight, second: AnimalWeight): WeightComparison {
        val (older, newer) = if (first.date.isAfter(second.date)) second to first else first to second
        val days = ChronoUnit.DAYS.between(older.date, newer.date).toInt()
        val deltaKg = newer.weightKg - older.weightKg
        val hgDelta = if (older.heartGirthCm != null && newer.heartGirthCm != null) {
            newer.heartGirthCm - older.heartGirthCm
        } else {
            null
        }
        val blDelta = if (older.bodyLengthCm != null && newer.bodyLengthCm != null) {
            newer.bodyLengthCm - older.bodyLengthCm
        } else {
            null
        }
        val bcsDelta = if (older.bcs != null && newer.bcs != null) {
            newer.bcs - older.bcs
        } else {
            null
        }
        return WeightComparison(
            older = older,
            newer = newer,
            daysBetween = days,
            deltaKg = deltaKg,
            deltaPct = FarmFormulas.weightDeltaPct(older.weightKg, newer.weightKg),
            adgKgPerDay = FarmFormulas.adg(older.weightKg, newer.weightKg, days),
            heartGirthDeltaCm = hgDelta,
            bodyLengthDeltaCm = blDelta,
            bcsDelta = bcsDelta
        )
    }

    fun applyCalibratedScaleReading(weight: AnimalWeight, calibratedScaleKg: Double?): AnimalWeight {
        if (calibratedScaleKg == null || weight.method != WeightMethod.TAPE) return weight
        val hg = weight.heartGirthCm ?: return weight
        val bl = weight.bodyLengthCm ?: return weight
        val raw = FarmFormulas.tapeWeightKg(hg, bl, 1.0)
        val factor = raw?.let { FarmFormulas.calibrationFactor(calibratedScaleKg, it) }
        return weight.copy(
            method = WeightMethod.SCALE,
            weightKg = calibratedScaleKg,
            estimatedWeightKg = weight.weightKg,
            calibrationFactor = factor
        )
    }

    fun classifyBreedingStage(events: List<BreedingEvent>, today: LocalDate = LocalDate.now()): BreedingStage {
        val latest = events.maxByOrNull { it.date } ?: return BreedingStage.OPEN
        return when (latest.type) {
            BreedingEventType.CALVING, BreedingEventType.ABORTION -> BreedingStage.OPEN

            BreedingEventType.HEAT -> BreedingStage.HEAT

            BreedingEventType.AI, BreedingEventType.NATURAL -> {
                val expected = latest.expectedCalvingDate ?: FarmFormulas.expectedCalving(latest.date)
                stageForExpectedCalving(expected, today, BreedingStage.SERVED)
            }

            BreedingEventType.PREG_CHECK -> {
                val isNegative = latest.result?.contains("open", ignoreCase = true) == true ||
                    latest.result?.contains("neg", ignoreCase = true) == true
                if (isNegative) {
                    BreedingStage.OPEN
                } else {
                    stageForExpectedCalving(latest.expectedCalvingDate, today, BreedingStage.PREGNANT)
                }
            }

            BreedingEventType.DRY_OFF ->
                stageForExpectedCalving(latest.expectedCalvingDate, today, BreedingStage.DRY)
        }
    }

    private fun stageForExpectedCalving(
        expected: LocalDate?,
        today: LocalDate,
        fallback: BreedingStage
    ): BreedingStage {
        val daysToCalving = expected?.let { ChronoUnit.DAYS.between(today, it) }
        return if (daysToCalving != null && daysToCalving in 0..CALVING_SOON_DAYS) {
            BreedingStage.CALVING_SOON
        } else {
            fallback
        }
    }

    fun medianOrNull(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        }
    }

    fun computeAnimalProfitSummaries(
        animals: List<Animal>,
        feedLogs: List<FeedLog>,
        projectEntries: List<LedgerEntry>
    ): List<AnimalProfitSummary> {
        val entriesByAnimal = projectEntries.filter { it.unitId != null }.groupBy { it.unitId!! }
        val stockFeedByAnimal = feedLogs
            .filter { it.animalId != null && it.itemId != null }
            .groupBy { it.animalId!! }

        return animals.mapNotNull { animal ->
            val aEntries = entriesByAnimal[animal.id].orEmpty()
            val income = aEntries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
            val ledgerCost = aEntries
                .filter { it.kind == LedgerKind.EXPENSE || it.kind == LedgerKind.LABOUR }
                .sumOf { it.amountMinor }
            val stockFeedCost = stockFeedByAnimal[animal.id].orEmpty().sumOf { it.costMinor }
            val purchaseCost = animal.purchasePriceMinor ?: 0L
            val totalCost = purchaseCost + ledgerCost + stockFeedCost
            if (income == 0L && totalCost == 0L) {
                null
            } else {
                AnimalProfitSummary(
                    animal = animal,
                    incomeMinor = income,
                    costMinor = totalCost,
                    netMinor = income - totalCost
                )
            }
        }.sortedByDescending { it.netMinor }
    }

    fun isMilkIncomeEntry(entry: LedgerEntry, milkKeywords: Set<String>): Boolean {
        if (entry.kind != LedgerKind.INCOME) return false
        if (entry.unitType != UnitType.ANIMAL) return true
        return milkKeywords.any { kw -> kw.isNotBlank() && entry.category.contains(kw, ignoreCase = true) }
    }

    fun computeDairyFeedMarginMinor(milkIncomeMinor: Long, feedCostMinor: Long): Long? {
        if (milkIncomeMinor <= 0L && feedCostMinor <= 0L) return null
        return milkIncomeMinor - feedCostMinor
    }
}

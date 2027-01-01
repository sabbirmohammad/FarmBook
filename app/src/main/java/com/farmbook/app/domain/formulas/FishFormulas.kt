package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.formatTemperature
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.VitalReading
import com.farmbook.app.core.designsystem.component.VitalStatus
import com.farmbook.app.domain.model.Cycle
import com.farmbook.app.domain.model.FishCycleComparison
import com.farmbook.app.domain.model.FishCycleEconomics
import com.farmbook.app.domain.model.FishFeedLog
import com.farmbook.app.domain.model.FishHarvest
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.PondEvent
import com.farmbook.app.domain.model.PondEventType
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.domain.model.Stocking
import com.farmbook.app.domain.model.WaterQuality
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Pure domain calculations for pond aquaculture density, SGR, biomass, FCR, and water safe ranges.
 */
object FishFormulas {

    fun stockingDensityPerSqm(totalStocked: Int, areaSqm: Double): Double? {
        if (totalStocked <= 0 || areaSqm <= 0.0) return null
        return totalStocked.toDouble() / areaSqm
    }

    fun stockingDensityPerDecimal(totalStocked: Int, areaSqm: Double): Double? {
        if (totalStocked <= 0 || areaSqm <= 0.0) return null
        val decimals = UnitConversions.areaFromSqm(areaSqm, AreaUnit.DECIMAL)
        if (decimals <= 0.0) return null
        return totalStocked.toDouble() / decimals
    }

    fun evaluateWaterVitals(
        water: WaterQuality?,
        safeRanges: List<SafeRange> = defaultSafeRanges(),
        formatConfig: FormatConfig = FormatConfig(),
        tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS
    ): List<VitalReading> {
        if (water == null) return emptyList()
        val byParam = safeRanges.associateBy { it.parameter.lowercase(Locale.US) }
        return buildList {
            water.doMgL?.let { v ->
                val text = AppFormatter.formatNumber(v, decimals = 1, config = formatConfig, southAsianGrouping = false)
                add(VitalReading("DO", text, classifyParam(v, byParam["do"])))
            }
            water.ph?.let { v ->
                val text = AppFormatter.formatNumber(v, decimals = 1, config = formatConfig, southAsianGrouping = false)
                add(VitalReading("pH", text, classifyParam(v, byParam["ph"])))
            }
            water.tempC?.let { v ->
                val text = formatTemperature(v, tempUnit, formatConfig, decimals = 0, includeUnitSymbol = true)
                add(VitalReading("Temp", text, classifyParam(v, byParam["temp"])))
            }
            water.ammoniaMgL?.let { v ->
                val text = AppFormatter.formatNumber(v, decimals = 2, config = formatConfig, southAsianGrouping = false)
                add(VitalReading("NH₃", text, classifyParam(v, byParam["ammonia"])))
            }
        }
    }

    private fun classifyParam(value: Double, range: SafeRange?): VitalStatus {
        if (range == null) return VitalStatus.OK
        if (value in range.minOk..range.maxOk) return VitalStatus.OK
        val inWarn = (range.warnLow == null || value >= range.warnLow) &&
            (range.warnHigh == null || value <= range.warnHigh)
        return if (inWarn) VitalStatus.WARN else VitalStatus.ALERT
    }

    fun hasCriticalOrWarningWaterAlert(vitals: List<VitalReading>): Boolean =
        vitals.any { it.status == VitalStatus.ALERT || it.status == VitalStatus.WARN }

    @Suppress("LongParameterList")
    fun computePondSnapshot(
        pond: Pond,
        cycle: Cycle?,
        stockings: List<Stocking>,
        samplings: List<FishSampling>,
        feedLogs: List<FishFeedLog>,
        harvests: List<FishHarvest>,
        events: List<PondEvent>,
        latestWater: WaterQuality?,
        safeRanges: List<SafeRange> = defaultSafeRanges(),
        formatConfig: FormatConfig = FormatConfig(),
        tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS
    ): PondSnapshot {
        val stockedCount = stockings.sumOf { it.count }
        val initialBiomassKg = stockings.sumOf { it.totalBiomassKg }
        val mortalityEvents = events.filter { it.type == PondEventType.MORTALITY }
            .sumOf { AppFormatter.parseLong(it.qtyText)?.toInt() ?: 0 }
        val latestSample = samplings.maxByOrNull { it.date }
        val survivors = latestSample?.estimatedSurvivors
            ?: (stockedCount - mortalityEvents).coerceAtLeast(0)
        val survivalPct = if (stockedCount > 0) {
            (survivors.toDouble() / stockedCount.toDouble() * 100.0).coerceIn(0.0, 100.0)
        } else {
            null
        }
        val biomassKg = latestSample?.biomassKg ?: initialBiomassKg
        val totalFeedKg = feedLogs.sumOf { it.qtyKg }
        val biomassGainKg = (biomassKg - initialBiomassKg).coerceAtLeast(0.0)
        val fcr = FarmFormulas.fcr(totalFeedKg, biomassGainKg)
        val vitals = evaluateWaterVitals(latestWater, safeRanges, formatConfig, tempUnit)
        val speciesSummary = stockings.map { it.species }.distinct().joinToString(", ")

        return PondSnapshot(
            pond = pond,
            activeCycle = cycle,
            stockedCount = stockedCount,
            speciesSummary = speciesSummary,
            latestSampling = latestSample,
            estimatedSurvivors = survivors,
            survivalPct = survivalPct,
            biomassKg = biomassKg,
            totalFeedKg = totalFeedKg,
            fcr = fcr,
            latestWater = latestWater,
            waterVitals = vitals,
            hasWaterAlert = hasCriticalOrWarningWaterAlert(vitals),
            totalHarvestKg = harvests.sumOf { it.kgHarvested }
        )
    }

    fun defaultSafeRanges(): List<SafeRange> = listOf(
        SafeRange(
            id = "safe-do",
            species = "Freshwater Carp/Tilapia",
            parameter = "do",
            minOk = 5.0,
            maxOk = 12.0,
            warnLow = 4.0,
            warnHigh = 14.0
        ),
        SafeRange(
            id = "safe-ph",
            species = "Freshwater Carp/Tilapia",
            parameter = "ph",
            minOk = 6.5,
            maxOk = 8.5,
            warnLow = 6.0,
            warnHigh = 9.0
        ),
        SafeRange(
            id = "safe-temp",
            species = "Freshwater Carp/Tilapia",
            parameter = "temp",
            minOk = 24.0,
            maxOk = 32.0,
            warnLow = 18.0,
            warnHigh = 34.0
        ),
        SafeRange(
            id = "safe-ammonia",
            species = "Freshwater Carp/Tilapia",
            parameter = "ammonia",
            minOk = 0.0,
            maxOk = 0.05,
            warnLow = 0.0,
            warnHigh = 0.25
        )
    )

    @Suppress("LongParameterList")
    fun computeAllCycleEconomics(
        ponds: List<Pond>,
        cycles: List<Cycle>,
        stockings: List<Stocking>,
        samplings: List<FishSampling>,
        feedLogs: List<FishFeedLog>,
        events: List<PondEvent>,
        harvests: List<FishHarvest>
    ): List<FishCycleEconomics> {
        val pondById = ponds.associateBy { it.id }
        val stocksByCycle = stockings.groupBy { it.cycleId }
        val samplesByCycle = samplings.groupBy { it.cycleId }
        val feedsByCycle = feedLogs.groupBy { it.cycleId }
        val eventsByCycle = events.groupBy { it.cycleId }
        val harvestsByCycle = harvests.groupBy { it.cycleId }

        return cycles.sortedByDescending { it.startDate }.mapNotNull { cycle ->
            val pond = pondById[cycle.pondId] ?: return@mapNotNull null
            computeSingleCycleEconomics(
                pond = pond,
                cycle = cycle,
                stockings = stocksByCycle[cycle.id].orEmpty(),
                samplings = samplesByCycle[cycle.id].orEmpty(),
                feedLogs = feedsByCycle[cycle.id].orEmpty(),
                events = eventsByCycle[cycle.id].orEmpty(),
                harvests = harvestsByCycle[cycle.id].orEmpty()
            )
        }
    }

    @Suppress("LongParameterList")
    private fun computeSingleCycleEconomics(
        pond: Pond,
        cycle: Cycle,
        stockings: List<Stocking>,
        samplings: List<FishSampling>,
        feedLogs: List<FishFeedLog>,
        events: List<PondEvent>,
        harvests: List<FishHarvest>
    ): FishCycleEconomics {
        val snap = computePondSnapshot(
            pond = pond,
            cycle = cycle,
            stockings = stockings,
            samplings = samplings,
            feedLogs = feedLogs,
            harvests = harvests,
            events = events,
            latestWater = null
        )
        val cost = stockings.sumOf { it.costMinor } +
            feedLogs.sumOf { it.costMinor } +
            events.sumOf { it.costMinor ?: 0L }
        val revenue = harvests.sumOf { it.totalAmountMinor }
        val denomKg = if (snap.totalHarvestKg > 0.0) snap.totalHarvestKg else snap.biomassKg
        val costPerKg = FarmFormulas.breakEvenPrice(cost.toDouble(), denomKg)?.roundToLong()
        return FishCycleEconomics(
            pond = pond,
            cycle = cycle,
            stockedCount = snap.stockedCount,
            survivalPct = snap.survivalPct,
            biomassKg = snap.biomassKg,
            harvestedKg = snap.totalHarvestKg,
            totalFeedKg = snap.totalFeedKg,
            fcr = snap.fcr,
            sgrPct = snap.latestSampling?.sgrPct,
            costMinor = cost,
            revenueMinor = revenue,
            netProfitMinor = revenue - cost,
            costPerKgMinor = costPerKg
        )
    }

    fun compareLatestCycles(economics: List<FishCycleEconomics>): FishCycleComparison? {
        if (economics.size < 2) return null
        val ordered = economics.sortedByDescending { it.cycle.startDate }
        val samePondPair = ordered.groupBy { it.pond.id }.values.firstOrNull { it.size >= 2 }
        val current = samePondPair?.get(0) ?: ordered[0]
        val previous = samePondPair?.get(1) ?: ordered[1]
        val survDelta = if (current.survivalPct != null && previous.survivalPct != null) {
            current.survivalPct - previous.survivalPct
        } else {
            null
        }
        val fcrDelta = if (current.fcr != null && previous.fcr != null) {
            current.fcr - previous.fcr
        } else {
            null
        }
        val costKgDelta = if (current.costPerKgMinor != null && previous.costPerKgMinor != null) {
            current.costPerKgMinor - previous.costPerKgMinor
        } else {
            null
        }
        return FishCycleComparison(
            current = current,
            previous = previous,
            survivalDeltaPct = survDelta,
            fcrDelta = fcrDelta,
            costPerKgDeltaMinor = costKgDelta,
            profitDeltaMinor = current.netProfitMinor - previous.netProfitMinor
        )
    }
}

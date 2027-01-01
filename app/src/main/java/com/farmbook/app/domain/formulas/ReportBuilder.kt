package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.CycleSummary
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.ReportDocument
import com.farmbook.app.domain.model.ReportLabels
import com.farmbook.app.domain.model.ReportTemplate
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure report builder generating tabular data for PDF & CSV/Excel export across all 6 templates.
 */
@Suppress("LongParameterList")
object ReportBuilder {

    fun buildProjectPnlReport(
        projectName: String,
        periodLabel: String,
        entries: List<LedgerEntry>,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReportLabels = ReportLabels(),
        stockOnHandValueMinor: Long = 0L,
        unpaidWagesMinor: Long = 0L,
        receivablesMinor: Long = 0L,
        payablesMinor: Long = 0L
    ): ReportDocument {
        val income = entries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
        val expense = entries.filter { it.kind == LedgerKind.EXPENSE }.sumOf { it.amountMinor }
        val labour = entries.filter { it.kind == LedgerKind.LABOUR }.sumOf { it.amountMinor }
        val net = income - expense - labour

        val rows = entries.sortedByDescending { it.date }.map { e ->
            listOf(
                AppFormatter.formatDate(e.date, formatConfig, DateStyle.MEDIUM),
                labels.resolveLedgerKind(e.kind),
                e.category,
                e.note ?: AppFormatter.EM_DASH,
                AppFormatter.formatMoney(e.amountMinor, formatConfig)
            )
        }
        val summaryLines = buildList {
            add(labels.sumIncome(AppFormatter.formatMoney(income, formatConfig)))
            add(labels.sumExpense(AppFormatter.formatMoney(expense, formatConfig)))
            add(labels.sumLabour(AppFormatter.formatMoney(labour, formatConfig)))
            add(labels.sumNetProfit(AppFormatter.formatMoney(net, formatConfig)))
            if (stockOnHandValueMinor > 0L || unpaidWagesMinor > 0L) {
                if (stockOnHandValueMinor > 0L) {
                    add(labels.sumStockValue(AppFormatter.formatMoney(stockOnHandValueMinor, formatConfig)))
                }
                if (unpaidWagesMinor > 0L) {
                    add(labels.sumUnpaidWages(AppFormatter.formatMoney(unpaidWagesMinor, formatConfig)))
                }
                val adjusted = net + stockOnHandValueMinor - unpaidWagesMinor
                add(labels.sumTrueAdjustedProfit(AppFormatter.formatMoney(adjusted, formatConfig)))
            }
            if (receivablesMinor > 0L || payablesMinor > 0L) {
                add(
                    labels.sumDues(
                        AppFormatter.formatMoney(receivablesMinor, formatConfig),
                        AppFormatter.formatMoney(payablesMinor, formatConfig)
                    )
                )
            }
        }
        return ReportDocument(
            template = ReportTemplate.PROJECT_PNL,
            title = labels.titlePnlTemplate(projectName),
            subtitle = periodLabel,
            headers = labels.pnlHeaders,
            rows = rows,
            summaryLines = summaryLines,
            fxRateNote = labels.fxRateNote
        )
    }

    fun buildAnimalGrowthReport(
        projectName: String,
        periodLabel: String,
        animals: List<Animal>,
        weights: List<AnimalWeight>,
        weightUnit: WeightUnit = WeightUnit.KG,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReportLabels = ReportLabels()
    ): ReportDocument {
        val byAnimal = weights.groupBy { it.animalId }
        val rows = animals.map { animal ->
            val sorted = byAnimal[animal.id].orEmpty().sortedBy { it.date }
            val latest = sorted.lastOrNull()
            val prev = sorted.getOrNull(sorted.size - 2)
            val adg = if (latest != null && prev != null) {
                val days = ChronoUnit.DAYS.between(prev.date, latest.date).toInt()
                FarmFormulas.adg(prev.weightKg, latest.weightKg, days)
            } else {
                null
            }
            val displayName = animal.name?.ifBlank { null }
                ?: animal.breed.ifBlank { null }?.let(labels.resolveBreed)
                ?: AppFormatter.EM_DASH
            val adgText = adg?.let {
                val num = AppFormatter.formatNumber(it, decimals = 2, config = formatConfig, southAsianGrouping = false)
                "$num ${labels.kgPerDaySuffix}"
            } ?: AppFormatter.EM_DASH
            listOf(
                animal.tag,
                displayName,
                labels.resolveAnimalMode(animal.mode),
                latest?.let {
                    AppFormatter.formatWeight(it.weightKg, weightUnit, formatConfig)
                } ?: AppFormatter.EM_DASH,
                latest?.let { labels.resolveWeightMethod(it.method) } ?: AppFormatter.EM_DASH,
                adgText
            )
        }
        return ReportDocument(
            template = ReportTemplate.ANIMAL_GROWTH,
            title = labels.titleAnimalTemplate(projectName),
            subtitle = periodLabel,
            headers = labels.animalHeaders,
            rows = rows,
            summaryLines = listOf(
                labels.sumAnimals(AppFormatter.formatNumber(animals.size, decimals = 0, config = formatConfig))
            ),
            fxRateNote = labels.fxRateNote
        )
    }

    fun buildBatchClosingReport(
        projectName: String,
        periodLabel: String,
        snapshots: List<BatchSnapshot>,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReportLabels = ReportLabels()
    ): ReportDocument {
        val rows = snapshots.map { s ->
            val ageText = AppFormatter.formatNumber(s.ageDays, decimals = 0, config = formatConfig) + labels.daysSuffix
            val aliveStr = AppFormatter.formatNumber(s.liveCount, decimals = 0, config = formatConfig)
            val initStr = AppFormatter.formatNumber(s.batch.initialCount, decimals = 0, config = formatConfig)
            listOf(
                s.batch.batchCode,
                s.batch.strain,
                ageText,
                "$aliveStr/$initStr",
                s.livabilityPct?.let { AppFormatter.formatPercent(it, decimals = 1, config = formatConfig) }
                    ?: AppFormatter.EM_DASH,
                s.fcr?.let {
                    AppFormatter.formatNumber(it, decimals = 2, config = formatConfig, southAsianGrouping = false)
                } ?: AppFormatter.EM_DASH,
                s.epef?.let { AppFormatter.formatNumber(it, decimals = 0, config = formatConfig) }
                    ?: AppFormatter.EM_DASH
            )
        }
        return ReportDocument(
            template = ReportTemplate.BATCH_CLOSING,
            title = labels.titleBatchTemplate(projectName),
            subtitle = periodLabel,
            headers = labels.batchHeaders,
            rows = rows,
            summaryLines = listOf(
                labels.sumBatches(AppFormatter.formatNumber(snapshots.size, decimals = 0, config = formatConfig))
            ),
            fxRateNote = labels.fxRateNote
        )
    }

    fun buildPondCycleReport(
        projectName: String,
        periodLabel: String,
        snapshots: List<PondSnapshot>,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReportLabels = ReportLabels()
    ): ReportDocument {
        val rows = snapshots.map { s ->
            val speciesText = s.speciesSummary.takeIf { it.isNotBlank() }?.let { raw ->
                raw.split(",").joinToString(", ") { part -> labels.resolveSpecies(part.trim()) }
            } ?: AppFormatter.EM_DASH
            listOf(
                s.pond.name,
                s.activeCycle?.code ?: AppFormatter.EM_DASH,
                speciesText,
                AppFormatter.formatWeight(s.biomassKg, WeightUnit.KG, formatConfig),
                s.survivalPct?.let { AppFormatter.formatPercent(it, decimals = 0, config = formatConfig) }
                    ?: AppFormatter.EM_DASH,
                s.fcr?.let {
                    AppFormatter.formatNumber(it, decimals = 2, config = formatConfig, southAsianGrouping = false)
                } ?: AppFormatter.EM_DASH,
                AppFormatter.formatWeight(s.totalHarvestKg, WeightUnit.KG, formatConfig)
            )
        }
        return ReportDocument(
            template = ReportTemplate.POND_CYCLE,
            title = labels.titlePondTemplate(projectName),
            subtitle = periodLabel,
            headers = labels.pondHeaders,
            rows = rows,
            summaryLines = listOf(
                labels.sumPonds(AppFormatter.formatNumber(snapshots.size, decimals = 0, config = formatConfig))
            ),
            fxRateNote = labels.fxRateNote
        )
    }

    fun buildCropSeasonReport(
        projectName: String,
        periodLabel: String,
        summaries: List<CycleSummary>,
        areaUnit: AreaUnit,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReportLabels = ReportLabels()
    ): ReportDocument {
        val areaLabel = labels.areaUnitLabel ?: areaUnit.symbol
        val rows = summaries.map { sum ->
            val yieldText = sum.yieldPerDisplayArea?.let {
                "${AppFormatter.formatWeight(it, WeightUnit.KG, formatConfig)}/$areaLabel"
            } ?: AppFormatter.EM_DASH
            listOf(
                sum.plot.name,
                "${sum.cycle.crop} (${labels.resolveSeason(sum.cycle.season)})",
                yieldText,
                AppFormatter.formatMoney(sum.costMinor, formatConfig),
                AppFormatter.formatMoney(sum.revenueMinor, formatConfig),
                sum.benefitCostRatio?.let {
                    AppFormatter.formatNumber(it, decimals = 2, config = formatConfig, southAsianGrouping = false)
                } ?: AppFormatter.EM_DASH,
                AppFormatter.formatMoney(sum.breakEvenPricePerKgMinor, formatConfig)
            )
        }
        return ReportDocument(
            template = ReportTemplate.CROP_SEASON,
            title = labels.titleCropTemplate(projectName),
            subtitle = periodLabel,
            headers = labels.cropHeaders,
            rows = rows,
            summaryLines = listOf(
                labels.sumCrops(AppFormatter.formatNumber(summaries.size, decimals = 0, config = formatConfig))
            ),
            fxRateNote = labels.fxRateNote
        )
    }

    fun buildLabourSheetReport(
        periodLabel: String,
        from: LocalDate,
        to: LocalDate,
        workers: List<Worker>,
        attendances: List<Attendance>,
        payments: List<WagePayment>,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReportLabels = ReportLabels()
    ): ReportDocument {
        val rows = workers.map { w ->
            val wAtt = attendances.filter { it.workerId == w.id && !it.date.isBefore(from) && !it.date.isAfter(to) }
            val presentUnits = wAtt.sumOf {
                when (it.status) {
                    AttendanceStatus.PRESENT -> 1.0
                    AttendanceStatus.HALF -> 0.5
                    AttendanceStatus.ABSENT -> 0.0
                }
            }
            val earnedMinor = (presentUnits * w.rateMinor).toLong()
            val paidMinor = payments
                .filter { it.workerId == w.id && !it.date.isBefore(from) && !it.date.isAfter(to) }
                .sumOf { it.amountMinor }
            listOf(
                w.name,
                labels.resolvePayType(w.payType),
                AppFormatter.formatMoney(w.rateMinor, formatConfig),
                AppFormatter.formatNumber(presentUnits, decimals = 1, config = formatConfig),
                AppFormatter.formatMoney(earnedMinor, formatConfig),
                AppFormatter.formatMoney(paidMinor, formatConfig)
            )
        }
        val totalPaid = payments
            .filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
            .sumOf { it.amountMinor }
        return ReportDocument(
            template = ReportTemplate.LABOUR_SHEET,
            title = labels.titleLabour,
            subtitle = periodLabel,
            headers = labels.labourHeaders,
            rows = rows,
            summaryLines = listOf(labels.sumWages(AppFormatter.formatMoney(totalPaid, formatConfig))),
            fxRateNote = labels.fxRateNote
        )
    }
}

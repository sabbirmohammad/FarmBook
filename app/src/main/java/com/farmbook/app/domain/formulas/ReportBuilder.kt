package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.AreaUnit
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
import com.farmbook.app.domain.model.ReportTemplate
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Pure report builder generating tabular data for PDF & CSV/Excel export across all 6 templates.
 */
object ReportBuilder {

    fun buildProjectPnlReport(
        projectName: String,
        periodLabel: String,
        entries: List<LedgerEntry>,
        currencyCode: String
    ): ReportDocument {
        val income = entries.filter { it.kind == LedgerKind.INCOME }.sumOf { it.amountMinor }
        val expense = entries.filter { it.kind == LedgerKind.EXPENSE }.sumOf { it.amountMinor }
        val labour = entries.filter { it.kind == LedgerKind.LABOUR }.sumOf { it.amountMinor }
        val net = income - expense - labour

        val rows = entries.sortedByDescending { it.date }.map { e ->
            listOf(
                e.date.toString(),
                e.kind.name,
                e.category,
                e.note ?: MoneyFormatter.EM_DASH,
                MoneyFormatter.format(e.amountMinor, currencyCode)
            )
        }
        return ReportDocument(
            template = ReportTemplate.PROJECT_PNL,
            title = "Project P&L · $projectName",
            subtitle = periodLabel,
            headers = listOf("Date", "Kind", "Category", "Note", "Amount"),
            rows = rows,
            summaryLines = listOf(
                "Income: ${MoneyFormatter.format(income, currencyCode)}",
                "Operating expense: ${MoneyFormatter.format(expense, currencyCode)}",
                "Labour: ${MoneyFormatter.format(labour, currencyCode)}",
                "Net profit: ${MoneyFormatter.format(net, currencyCode)}"
            )
        )
    }

    fun buildAnimalGrowthReport(
        projectName: String,
        periodLabel: String,
        animals: List<Animal>,
        weights: List<AnimalWeight>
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
            listOf(
                animal.tag,
                animal.name?.ifBlank { null } ?: animal.breed.ifBlank { MoneyFormatter.EM_DASH },
                animal.mode.name,
                latest?.weightKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: MoneyFormatter.EM_DASH,
                latest?.method?.name ?: MoneyFormatter.EM_DASH,
                adg?.let { String.format(Locale.US, "%.2f kg/d", it) } ?: MoneyFormatter.EM_DASH
            )
        }
        return ReportDocument(
            template = ReportTemplate.ANIMAL_GROWTH,
            title = "Animal Growth Sheet · $projectName",
            subtitle = periodLabel,
            headers = listOf("Tag", "Name / Breed", "Mode", "Latest weight", "Method", "ADG"),
            rows = rows,
            summaryLines = listOf("Animals tracked: ${animals.size}")
        )
    }

    fun buildBatchClosingReport(
        projectName: String,
        periodLabel: String,
        snapshots: List<BatchSnapshot>
    ): ReportDocument {
        val rows = snapshots.map { s ->
            listOf(
                s.batch.batchCode,
                s.batch.strain,
                "${s.ageDays}d",
                "${s.liveCount}/${s.batch.initialCount}",
                s.livabilityPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: MoneyFormatter.EM_DASH,
                s.fcr?.let { String.format(Locale.US, "%.2f", it) } ?: MoneyFormatter.EM_DASH,
                s.epef?.let { String.format(Locale.US, "%.0f", it) } ?: MoneyFormatter.EM_DASH
            )
        }
        return ReportDocument(
            template = ReportTemplate.BATCH_CLOSING,
            title = "Batch Closing Report · $projectName",
            subtitle = periodLabel,
            headers = listOf("Batch", "Strain", "Age", "Alive / Placed", "Livability", "FCR", "EPEF"),
            rows = rows,
            summaryLines = listOf("Batches: ${snapshots.size}")
        )
    }

    fun buildPondCycleReport(projectName: String, periodLabel: String, snapshots: List<PondSnapshot>): ReportDocument {
        val rows = snapshots.map { s ->
            listOf(
                s.pond.name,
                s.activeCycle?.code ?: MoneyFormatter.EM_DASH,
                s.speciesSummary.ifBlank { MoneyFormatter.EM_DASH },
                String.format(Locale.US, "%.1f kg", s.biomassKg),
                s.survivalPct?.let { String.format(Locale.US, "%.0f%%", it) } ?: MoneyFormatter.EM_DASH,
                s.fcr?.let { String.format(Locale.US, "%.2f", it) } ?: MoneyFormatter.EM_DASH,
                String.format(Locale.US, "%.1f kg", s.totalHarvestKg)
            )
        }
        return ReportDocument(
            template = ReportTemplate.POND_CYCLE,
            title = "Pond Cycle Report · $projectName",
            subtitle = periodLabel,
            headers = listOf("Pond", "Cycle", "Species", "Biomass", "Survival", "FCR", "Harvested"),
            rows = rows,
            summaryLines = listOf("Ponds: ${snapshots.size}")
        )
    }

    fun buildCropSeasonReport(
        projectName: String,
        periodLabel: String,
        summaries: List<CycleSummary>,
        areaUnit: AreaUnit,
        currencyCode: String
    ): ReportDocument {
        val rows = summaries.map { sum ->
            listOf(
                sum.plot.name,
                "${sum.cycle.crop} (${sum.cycle.season})",
                sum.yieldPerDisplayArea?.let { String.format(Locale.US, "%.1f kg/${areaUnit.symbol}", it) }
                    ?: MoneyFormatter.EM_DASH,
                MoneyFormatter.format(sum.costMinor, currencyCode),
                MoneyFormatter.format(sum.revenueMinor, currencyCode),
                sum.benefitCostRatio?.let { String.format(Locale.US, "%.2f", it) } ?: MoneyFormatter.EM_DASH,
                MoneyFormatter.format(sum.breakEvenPricePerKgMinor, currencyCode)
            )
        }
        return ReportDocument(
            template = ReportTemplate.CROP_SEASON,
            title = "Crop Season Report · $projectName",
            subtitle = periodLabel,
            headers = listOf("Plot", "Crop / Season", "Yield / area", "Cost", "Revenue", "B:C", "Break-even/kg"),
            rows = rows,
            summaryLines = listOf("Crop cycles: ${summaries.size}")
        )
    }

    fun buildLabourSheetReport(
        periodLabel: String,
        from: LocalDate,
        to: LocalDate,
        workers: List<Worker>,
        attendances: List<Attendance>,
        payments: List<WagePayment>,
        currencyCode: String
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
                w.payType.name,
                MoneyFormatter.format(w.rateMinor, currencyCode),
                String.format(Locale.US, "%.1f", presentUnits),
                MoneyFormatter.format(earnedMinor, currencyCode),
                MoneyFormatter.format(paidMinor, currencyCode)
            )
        }
        val totalPaid = payments
            .filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
            .sumOf { it.amountMinor }
        return ReportDocument(
            template = ReportTemplate.LABOUR_SHEET,
            title = "Labour Attendance & Wage Sheet",
            subtitle = periodLabel,
            headers = listOf("Worker", "Pay type", "Rate", "Days", "Est. earned", "Paid"),
            rows = rows,
            summaryLines = listOf("Total wages paid: ${MoneyFormatter.format(totalPaid, currencyCode)}")
        )
    }
}

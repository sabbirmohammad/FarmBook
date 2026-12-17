package com.farmbook.app.feature.crop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.HorizontalBreakdownBars
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PairedColumnChart
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.UnitCard
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CropFormulas
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropHarvest
import com.farmbook.app.domain.model.CycleSummary
import com.farmbook.app.domain.model.NpkTotals
import com.farmbook.app.domain.model.PhiWarning
import com.farmbook.app.domain.model.PlotSnapshot
import com.farmbook.app.domain.model.Scouting
import com.farmbook.app.domain.model.SeasonComparison
import com.farmbook.app.feature.cow.CowFormatters
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CropHubActions(
    val onPlotClick: (String) -> Unit,
    val onOpenAddPlot: () -> Unit,
    val onOpenNewCycle: () -> Unit,
    val onOpenLogActivity: () -> Unit,
    val onOpenLogScouting: () -> Unit,
    val onOpenLogRainfall: () -> Unit,
    val onOpenAddSoilTest: () -> Unit,
    val onOpenRecordHarvest: () -> Unit,
    val onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit
)

fun LazyListScope.cropHubTabItems(tabKey: String, state: CropHubUiState, actions: CropHubActions) {
    when (tabKey) {
        "plots" -> cropPlotsItems(state, actions)
        "activities" -> cropActivitiesItems(state, actions)
        "scouting" -> cropScoutingItems(state, actions)
        "weather_soil" -> cropWeatherSoilItems(state, actions)
        "harvest" -> cropHarvestItems(state, actions)
        "money" -> cropMoneyItems(state, actions)
        "insights" -> cropInsightsItems(state)
    }
}

private fun LazyListScope.cropPlotsItems(state: CropHubUiState, actions: CropHubActions) {
    item(key = "crop_plot_controls") {
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.crop_add_plot),
                onClick = actions.onOpenAddPlot,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.crop_new_cycle),
                enabled = state.plots.isNotEmpty(),
                onClick = actions.onOpenNewCycle,
                modifier = Modifier.weight(1f)
            )
        }
    }
    if (state.snapshots.isEmpty()) {
        item(key = "crop_plots_empty") {
            EmptyState(
                title = stringResource(R.string.crop_plots_empty_title),
                message = stringResource(R.string.crop_plots_empty_message),
                ctaText = stringResource(R.string.crop_add_plot),
                onCtaClick = actions.onOpenAddPlot
            )
        }
        return
    }
    items(state.snapshots, key = { "plot_${it.plot.id}" }) { snap ->
        PlotSnapshotCard(snap = snap, state = state, onClick = { actions.onPlotClick(snap.plot.id) })
    }
}

@Composable
private fun PlotSnapshotCard(snap: PlotSnapshot, state: CropHubUiState, onClick: () -> Unit) {
    val areaVal = UnitConversions.areaFromSqm(snap.plot.areaSqm, state.areaUnit)
    val summary = snap.summary
    val cycle = snap.latestCycle
    val subtitleParts = buildList {
        add(String.format(Locale.US, "%.1f %s", areaVal, state.areaUnit.symbol))
        if (cycle != null) add("${cycle.crop} · ${cycle.season}")
        summary?.daysSinceSowing?.let { add("${it}d") }
    }
    val metric = MoneyFormatter.format(summary?.costMinor, state.currencyCode)
    val firstPhi = summary?.phiWarnings?.firstOrNull()
    val dueText = firstPhi?.let { stringResource(R.string.crop_phi_warning_title) }
    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        UnitCard(
            title = snap.plot.name,
            subtitle = subtitleParts.joinToString(" · "),
            projectType = ProjectModuleType.CROP,
            metricValue = metric,
            dueChipText = dueText,
            dueChipIsWarn = firstPhi != null,
            onClick = onClick
        )
        if (cycle != null) {
            StageProgressBar(currentStage = cycle.stage)
        }
    }
}

private fun LazyListScope.cropActivitiesItems(state: CropHubUiState, actions: CropHubActions) {
    item(key = "crop_activity_btn") {
        PrimaryButton(
            text = stringResource(R.string.crop_log_activity),
            enabled = state.cycles.isNotEmpty(),
            onClick = actions.onOpenLogActivity,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.activePhiWarnings.isNotEmpty()) {
        item(key = "crop_phi_card") {
            PhiWarningsCard(warnings = state.activePhiWarnings)
        }
    }
    if (state.activities.isNotEmpty()) {
        val npk = CropFormulas.npkTotals(state.activities)
        if (npk.nKg > 0.0 || npk.pKg > 0.0 || npk.kKg > 0.0) {
            item(key = "crop_npk_summary") { NpkSummaryCard(npk = npk) }
        }
    }
    val cycleNames = state.cycles.associate { it.id to it.crop }
    items(state.activities, key = { "act_${it.id}" }) { act ->
        CropActivityRowCard(act = act, cropName = cycleNames[act.cycleId], currencyCode = state.currencyCode)
    }
}

@Composable
fun PhiWarningsCard(warnings: List<PhiWarning>) {
    val dateFmt = DateTimeFormatter.ofPattern("d MMM")
    FarmCard(containerColor = FarmTheme.colors.lossSoft, borderColor = FarmTheme.colors.loss) {
        Text(
            stringResource(R.string.crop_phi_warning_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.loss
        )
        warnings.forEach { w ->
            Text(
                text = "${w.product} · " +
                    stringResource(R.string.crop_phi_countdown_fmt, w.daysRemaining, w.safeHarvestDate.format(dateFmt)),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink
            )
        }
    }
}

@Composable
fun NpkSummaryCard(npk: NpkTotals) {
    FarmCard {
        Text(stringResource(R.string.crop_npk_summary_title), style = FarmTheme.typography.sectionTitle)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Text(
            text = stringResource(R.string.crop_npk_totals_fmt, npk.nKg, npk.pKg, npk.kKg),
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
        )
    }
}

@Composable
fun CropActivityRowCard(act: CropActivity, cropName: String?, currencyCode: String) {
    FarmCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                val typeLabel = stringResource(cropActivityLabelRes(act.type))
                val heading = listOfNotNull(typeLabel, act.product).joinToString(" · ")
                Text(heading, style = FarmTheme.typography.sectionTitle)
                val meta = buildList {
                    if (!cropName.isNullOrBlank()) add(cropName)
                    add(CowFormatters.formatFullDate(act.date))
                    act.qty?.let { q -> add(String.format(Locale.US, "%.1f %s", q, act.unit ?: "")) }
                    act.hours?.let { h -> add(String.format(Locale.US, "%.1f h", h)) }
                }
                Text(meta.joinToString(" · "), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
            }
            Text(MoneyFormatter.format(act.costMinor, currencyCode), style = FarmTheme.typography.numericBody)
        }
    }
}

private fun LazyListScope.cropScoutingItems(state: CropHubUiState, actions: CropHubActions) {
    item(key = "crop_scouting_btn") {
        PrimaryButton(
            text = stringResource(R.string.crop_log_scouting),
            enabled = state.cycles.isNotEmpty(),
            onClick = actions.onOpenLogScouting,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.scoutings.isEmpty()) {
        item(key = "crop_scouting_empty") {
            EmptyState(
                title = stringResource(R.string.crop_scouting_empty_title),
                message = stringResource(R.string.crop_scouting_empty_message),
                ctaText = stringResource(R.string.crop_log_scouting),
                onCtaClick = actions.onOpenLogScouting
            )
        }
        return
    }
    items(state.scoutings, key = { "scout_${it.id}" }) { s ->
        ScoutingRowCard(scouting = s)
    }
}

@Composable
fun ScoutingRowCard(scouting: Scouting) {
    val sevColor = when {
        scouting.severity1to5 >= 4 -> FarmTheme.colors.loss
        scouting.severity1to5 == 3 -> FarmTheme.colors.warn
        else -> FarmTheme.colors.gain
    }
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            if (!scouting.photoUri.isNullOrBlank()) {
                AsyncImage(
                    model = scouting.photoUri,
                    contentDescription = scouting.note ?: scouting.kind.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(scoutingKindLabelRes(scouting.kind)), style = FarmTheme.typography.sectionTitle)
                Text(
                    CowFormatters.formatFullDate(scouting.date),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                scouting.note?.let { Text(it, style = FarmTheme.typography.body) }
            }
            Text("${scouting.severity1to5}/5", style = FarmTheme.typography.kpi, color = sevColor)
        }
    }
}

private fun LazyListScope.cropWeatherSoilItems(state: CropHubUiState, actions: CropHubActions) {
    item(key = "crop_weather_controls") {
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.crop_log_rainfall),
                onClick = actions.onOpenLogRainfall,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.crop_add_soil_test),
                enabled = state.plots.isNotEmpty(),
                onClick = actions.onOpenAddSoilTest,
                modifier = Modifier.weight(1f)
            )
        }
    }
    if (state.rainfalls.isNotEmpty()) {
        item(key = "crop_rainfall_chart") {
            val title = stringResource(R.string.crop_rainfall_chart_title)
            val rows = state.rainfalls.reversed().map { r ->
                ChartTableRow(
                    CowFormatters.formatFullDate(r.date),
                    String.format(Locale.US, "%.1f mm", r.mm)
                )
            }
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.D30),
                onViewAsTableClick = { actions.onOpenTable(title, "Date", "mm", rows) },
                insight = stringResource(R.string.crop_rainfall_chart_insight)
            ) {
                RainfallBarChart(rainfalls = state.rainfalls)
            }
        }
    }
    val plotNames = state.plots.associate { it.id to it.name }
    items(state.soilTests, key = { "soil_${it.id}" }) { test ->
        FarmCard {
            val pName = plotNames[test.plotId] ?: ""
            Text(
                "$pName · pH ${String.format(Locale.US, "%.1f", test.ph)}",
                style = FarmTheme.typography.sectionTitle
            )
            Text(
                CowFormatters.formatFullDate(test.date) + (test.lab?.let { " · $it" } ?: ""),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            SoilNpkMiniBars(test = test)
        }
    }
}

private fun LazyListScope.cropHarvestItems(state: CropHubUiState, actions: CropHubActions) {
    item(key = "crop_harvest_btn") {
        PrimaryButton(
            text = stringResource(R.string.crop_record_harvest),
            enabled = state.cycles.isNotEmpty(),
            onClick = actions.onOpenRecordHarvest,
            modifier = Modifier.fillMaxWidth()
        )
    }
    items(state.seasonComparisons, key = { "cmp_${it.current.cycle.id}" }) { cmp ->
        SeasonResultCard(summary = cmp.current, areaUnit = state.areaUnit, currencyCode = state.currencyCode)
        if (cmp.previous != null) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            SeasonComparisonCard(comparison = cmp, currencyCode = state.currencyCode)
        }
    }
    items(state.harvests, key = { "har_${it.id}" }) { h ->
        CropHarvestRowCard(harvest = h, currencyCode = state.currencyCode)
    }
}

@Composable
fun SeasonResultCard(summary: CycleSummary, areaUnit: AreaUnit, currencyCode: String) {
    FarmCard {
        Text(
            "${stringResource(R.string.crop_season_result_title)} · ${summary.plot.name} (${summary.cycle.crop})",
            style = FarmTheme.typography.sectionTitle
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.crop_yield_per_area_label, areaUnit.symbol),
                value = summary.yieldPerDisplayArea?.let { String.format(Locale.US, "%.1f kg", it) }
                    ?: MoneyFormatter.EM_DASH,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.crop_cost_per_area_label, areaUnit.symbol),
                value = MoneyFormatter.format(summary.costPerDisplayAreaMinor, currencyCode),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.crop_bc_ratio_label),
                value = summary.benefitCostRatio?.let { String.format(Locale.US, "%.2f", it) }
                    ?: MoneyFormatter.EM_DASH,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.crop_breakeven_label),
                value = MoneyFormatter.format(summary.breakEvenPricePerKgMinor, currencyCode),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.crop_cost_per_kg_label),
                value = MoneyFormatter.format(summary.costPerKgMinor, currencyCode),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.pnl_net_profit),
                value = MoneyFormatter.format(summary.netProfitMinor, currencyCode),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SeasonComparisonCard(comparison: SeasonComparison, currencyCode: String) {
    val prev = comparison.previous ?: return
    FarmCard {
        Text(stringResource(R.string.crop_season_compare_title), style = FarmTheme.typography.sectionTitle)
        Text(
            "${comparison.current.cycle.season} vs ${prev.cycle.season}",
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            comparison.yieldDeltaPct?.let { delta ->
                val dir = when {
                    delta > 0.0 -> DeltaDirection.GAIN
                    delta < 0.0 -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                DeltaPill(text = String.format(Locale.US, "%+.1f%% yield", delta), direction = dir)
            }
            Text(
                text = "Prev profit: ${MoneyFormatter.format(prev.netProfitMinor, currencyCode)}",
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
fun CropHarvestRowCard(harvest: CropHarvest, currencyCode: String) {
    FarmCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(CowFormatters.formatFullDate(harvest.date), style = FarmTheme.typography.sectionTitle)
                Text(
                    String.format(Locale.US, "%.1f kg", harvest.qtyKg) +
                        (harvest.buyer?.let { " · $it" } ?: ""),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Text(
                MoneyFormatter.format(harvest.totalRevenueMinor, currencyCode),
                style = FarmTheme.typography.numericBody
            )
        }
    }
}

private fun LazyListScope.cropMoneyItems(state: CropHubUiState, actions: CropHubActions) {
    val pnl = state.projectPnl
    item(key = "crop_money_pnl") {
        FarmCard {
            Text(stringResource(R.string.pnl_statement_title), style = FarmTheme.typography.sectionTitle)
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    stringResource(R.string.today_income_label),
                    MoneyFormatter.format(pnl?.incomeMinor, state.currencyCode),
                    Modifier.weight(1f)
                )
                KpiTile(
                    stringResource(R.string.pnl_operating_cost),
                    MoneyFormatter.format(pnl?.expenseMinor, state.currencyCode),
                    Modifier.weight(1f)
                )
                KpiTile(
                    stringResource(R.string.pnl_net_profit),
                    MoneyFormatter.format(pnl?.netProfitMinor, state.currencyCode),
                    Modifier.weight(1f)
                )
            }
        }
    }
    if (state.monthlyTrend.isNotEmpty()) {
        item(key = "crop_money_trend") {
            val labels = state.monthlyTrend.map { it.yearMonth.takeLast(5) }
            val inc = state.monthlyTrend.map { MoneyFormatter.toMajorDouble(it.incomeMinor, state.currencyCode) }
            val cost = state.monthlyTrend.map { MoneyFormatter.toMajorDouble(it.costMinor, state.currencyCode) }
            val rows = state.monthlyTrend.map {
                ChartTableRow(
                    it.yearMonth,
                    MoneyFormatter.format(it.incomeMinor, state.currencyCode),
                    MoneyFormatter.format(it.costMinor, state.currencyCode)
                )
            }
            val title = stringResource(R.string.pnl_monthly_trend)
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.Y1,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.Y1),
                onViewAsTableClick = { actions.onOpenTable(title, "Income", "Cost", rows) },
                insight = stringResource(R.string.pnl_monthly_insight)
            ) {
                PairedColumnChart(labels = labels, primarySeries = inc, secondarySeries = cost)
            }
        }
    }
    if (state.costBreakdown.isNotEmpty()) {
        item(key = "crop_money_breakdown") {
            FarmCard {
                Text(stringResource(R.string.pnl_cost_breakdown), style = FarmTheme.typography.sectionTitle)
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, MoneyFormatter.format(it.totalMinor, state.currencyCode))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
                )
            }
        }
    }
}

private fun LazyListScope.cropInsightsItems(state: CropHubUiState) {
    item(key = "crop_insights") {
        FarmCard {
            Text(stringResource(R.string.project_tab_insights), style = FarmTheme.typography.sectionTitle)
            state.snapshots.forEach { snap ->
                val summary = snap.summary
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                Text(
                    "${snap.plot.name} · ${snap.latestCycle?.crop ?: MoneyFormatter.EM_DASH}",
                    style = FarmTheme.typography.label
                )
                Text(
                    text =
                        "B:C ${summary?.benefitCostRatio?.let {
                            String.format(Locale.US, "%.2f", it)
                        } ?: MoneyFormatter.EM_DASH} · " +
                            "Yield ${summary?.totalYieldKg?.takeIf {
                                it > 0.0
                            }?.let { String.format(Locale.US, "%.0f kg", it) } ?: MoneyFormatter.EM_DASH} · " +
                            "Net ${MoneyFormatter.format(summary?.netProfitMinor, state.currencyCode)}",
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

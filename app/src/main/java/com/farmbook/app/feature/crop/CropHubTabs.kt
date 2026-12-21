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
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.formatMonthShort
import com.farmbook.app.core.common.format.poishaToDisplayMajor
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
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
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.resolveCropSeasonLabel
import java.time.YearMonth

data class CropHubActions(
    val onPlotClick: (String) -> Unit,
    val onOpenAddPlot: () -> Unit,
    val onOpenNewCycle: () -> Unit,
    val onOpenLogActivity: () -> Unit,
    val onOpenLogScouting: () -> Unit,
    val onOpenLogRainfall: () -> Unit,
    val onOpenAddSoilTest: () -> Unit,
    val onOpenRecordHarvest: () -> Unit,
    val onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit,
    val onOpenRoutines: () -> Unit = {}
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
    val cfg = FarmTheme.formatConfig
    val summary = snap.summary
    val cycle = snap.latestCycle
    val areaStr = AppFormatter.formatArea(snap.plot.areaSqm, state.areaUnit, cfg)
    val seasonStr = cycle?.let { "${it.crop} · ${resolveCropSeasonLabel(it.season)}" }
    val daysStr = summary?.daysSinceSowing?.let {
        stringResource(R.string.crop_days_short_fmt, AppFormatter.formatNumber(it, decimals = 0, config = cfg))
    }
    val subtitleParts = listOfNotNull(areaStr, seasonStr, daysStr)
    val metric = AppFormatter.formatMoney(summary?.costMinor, cfg)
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
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.crop_log_activity),
                enabled = state.cycles.isNotEmpty(),
                onClick = actions.onOpenLogActivity,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(R.string.routine_hub_btn),
                onClick = actions.onOpenRoutines,
                modifier = Modifier.fillMaxWidth()
            )
        }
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
        CropActivityRowCard(act = act, cropName = cycleNames[act.cycleId])
    }
}

@Composable
fun PhiWarningsCard(warnings: List<PhiWarning>) {
    val cfg = FarmTheme.formatConfig
    FarmCard(containerColor = FarmTheme.colors.lossSoft, borderColor = FarmTheme.colors.loss) {
        Text(
            stringResource(R.string.crop_phi_warning_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.loss
        )
        warnings.forEach { w ->
            val daysStr = AppFormatter.formatNumber(w.daysRemaining, decimals = 0, config = cfg)
            val dateStr = AppFormatter.formatDate(w.safeHarvestDate, cfg, DateStyle.SHORT)
            Text(
                text = "${w.product} · ${stringResource(R.string.crop_phi_countdown_fmt, daysStr, dateStr)}",
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink
            )
        }
    }
}

@Composable
fun NpkSummaryCard(npk: NpkTotals) {
    val cfg = FarmTheme.formatConfig
    FarmCard {
        Text(stringResource(R.string.crop_npk_summary_title), style = FarmTheme.typography.sectionTitle)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Text(
            text = stringResource(
                R.string.crop_npk_totals_fmt,
                AppFormatter.formatNumber(npk.nKg, decimals = 1, config = cfg, southAsianGrouping = false),
                AppFormatter.formatNumber(npk.pKg, decimals = 1, config = cfg, southAsianGrouping = false),
                AppFormatter.formatNumber(npk.kKg, decimals = 1, config = cfg, southAsianGrouping = false)
            ),
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
        )
    }
}

@Composable
fun CropActivityRowCard(act: CropActivity, cropName: String?) {
    val cfg = FarmTheme.formatConfig
    FarmCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                val typeLabel = stringResource(act.type.labelRes())
                val heading = listOfNotNull(typeLabel, act.product).joinToString(" · ")
                Text(heading, style = FarmTheme.typography.sectionTitle)
                val qtyStr = act.qty?.let { q ->
                    val num = AppFormatter.formatNumber(q, decimals = 1, config = cfg, trimTrailingZeros = true)
                    val unitPart = act.unit?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                    "$num$unitPart"
                }
                val hoursStr = act.hours?.let { h ->
                    stringResource(
                        R.string.crop_hours_short_fmt,
                        AppFormatter.formatNumber(h, decimals = 1, config = cfg, trimTrailingZeros = true)
                    )
                }
                val meta = listOfNotNull(
                    cropName?.takeIf { it.isNotBlank() },
                    AppFormatter.formatDate(act.date, cfg),
                    qtyStr,
                    hoursStr
                )
                Text(meta.joinToString(" · "), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
            }
            Text(AppFormatter.formatMoney(act.costMinor, cfg), style = FarmTheme.typography.numericBody)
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
    val cfg = FarmTheme.formatConfig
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
                    contentDescription = scouting.note ?: stringResource(scouting.kind.labelRes()),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(scouting.kind.labelRes()), style = FarmTheme.typography.sectionTitle)
                Text(
                    AppFormatter.formatDate(scouting.date, cfg),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                scouting.note?.let { Text(it, style = FarmTheme.typography.body) }
            }
            Text(
                stringResource(
                    R.string.crop_severity_out_of_five,
                    AppFormatter.formatNumber(scouting.severity1to5, decimals = 0, config = cfg),
                    AppFormatter.formatNumber(5, decimals = 0, config = cfg)
                ),
                style = FarmTheme.typography.kpi,
                color = sevColor
            )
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
            val cfg = FarmTheme.formatConfig
            val title = stringResource(R.string.crop_rainfall_chart_title)
            val dateHeader = stringResource(R.string.crop_table_date_header)
            val mmHeader = stringResource(R.string.crop_table_mm_header)
            val rows = state.rainfalls.reversed().map { r ->
                ChartTableRow(
                    AppFormatter.formatDate(r.date, cfg),
                    stringResource(
                        R.string.crop_rainfall_mm_fmt,
                        AppFormatter.formatNumber(r.mm, decimals = 1, config = cfg)
                    )
                )
            }
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.D30),
                onViewAsTableClick = { actions.onOpenTable(title, dateHeader, mmHeader, rows) },
                insight = stringResource(R.string.crop_rainfall_chart_insight)
            ) {
                RainfallBarChart(rainfalls = state.rainfalls)
            }
        }
    }
    val plotNames = state.plots.associate { it.id to it.name }
    items(state.soilTests, key = { "soil_${it.id}" }) { test ->
        val cfg = FarmTheme.formatConfig
        FarmCard {
            val pName = plotNames[test.plotId].orEmpty()
            Text(
                stringResource(
                    R.string.crop_soil_ph_title,
                    pName,
                    AppFormatter.formatNumber(test.ph, decimals = 1, config = cfg, southAsianGrouping = false)
                ),
                style = FarmTheme.typography.sectionTitle
            )
            Text(
                AppFormatter.formatDate(test.date, cfg) + (test.lab?.let { " · $it" } ?: ""),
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
        SeasonResultCard(summary = cmp.current, areaUnit = state.areaUnit)
        if (cmp.previous != null) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            SeasonComparisonCard(comparison = cmp)
        }
    }
    items(state.harvests, key = { "har_${it.id}" }) { h ->
        CropHarvestRowCard(harvest = h)
    }
}

@Composable
fun SeasonResultCard(summary: CycleSummary, areaUnit: AreaUnit) {
    val cfg = FarmTheme.formatConfig
    val areaLabel = stringResource(areaUnit.labelRes())
    FarmCard {
        Text(
            "${stringResource(R.string.crop_season_result_title)} · ${summary.plot.name} (${summary.cycle.crop})",
            style = FarmTheme.typography.sectionTitle
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.crop_yield_per_area_label, areaLabel),
                value = summary.yieldPerDisplayArea?.let {
                    AppFormatter.formatWeight(it, WeightUnit.KG, cfg)
                } ?: AppFormatter.EM_DASH,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.crop_cost_per_area_label, areaLabel),
                value = AppFormatter.formatMoney(summary.costPerDisplayAreaMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.crop_bc_ratio_label),
                value = summary.benefitCostRatio?.let {
                    AppFormatter.formatNumber(it, decimals = 2, config = cfg, southAsianGrouping = false)
                } ?: AppFormatter.EM_DASH,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.crop_breakeven_label),
                value = AppFormatter.formatMoney(summary.breakEvenPricePerKgMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.crop_cost_per_kg_label),
                value = AppFormatter.formatMoney(summary.costPerKgMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.pnl_net_profit),
                value = AppFormatter.formatMoney(summary.netProfitMinor, cfg),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SeasonComparisonCard(comparison: SeasonComparison) {
    val cfg = FarmTheme.formatConfig
    val prev = comparison.previous ?: return
    FarmCard {
        Text(stringResource(R.string.crop_season_compare_title), style = FarmTheme.typography.sectionTitle)
        Text(
            stringResource(
                R.string.crop_season_compare_vs_fmt,
                resolveCropSeasonLabel(comparison.current.cycle.season),
                resolveCropSeasonLabel(prev.cycle.season)
            ),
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
                val pctStr = AppFormatter.formatPercent(delta, decimals = 1, config = cfg)
                val signed = if (delta > 0.0) "+$pctStr" else pctStr
                DeltaPill(text = stringResource(R.string.crop_yield_delta_fmt, signed), direction = dir)
            }
            Text(
                text = stringResource(
                    R.string.crop_prev_profit_fmt,
                    AppFormatter.formatMoney(prev.netProfitMinor, cfg)
                ),
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
fun CropHarvestRowCard(harvest: CropHarvest) {
    val cfg = FarmTheme.formatConfig
    FarmCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(AppFormatter.formatDate(harvest.date, cfg), style = FarmTheme.typography.sectionTitle)
                Text(
                    AppFormatter.formatWeight(harvest.qtyKg, WeightUnit.KG, cfg) +
                        (harvest.buyer?.let { " · $it" } ?: ""),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Text(
                AppFormatter.formatMoney(harvest.totalRevenueMinor, cfg),
                style = FarmTheme.typography.numericBody
            )
        }
    }
}

private fun LazyListScope.cropMoneyItems(state: CropHubUiState, actions: CropHubActions) {
    val pnl = state.projectPnl
    item(key = "crop_money_pnl") {
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(stringResource(R.string.pnl_statement_title), style = FarmTheme.typography.sectionTitle)
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    stringResource(R.string.today_income_label),
                    AppFormatter.formatMoney(pnl?.incomeMinor, cfg),
                    Modifier.weight(1f)
                )
                KpiTile(
                    stringResource(R.string.pnl_operating_cost),
                    AppFormatter.formatMoney(pnl?.expenseMinor, cfg),
                    Modifier.weight(1f)
                )
                KpiTile(
                    stringResource(R.string.pnl_net_profit),
                    AppFormatter.formatMoney(pnl?.netProfitMinor, cfg),
                    Modifier.weight(1f)
                )
            }
        }
    }
    if (state.monthlyTrend.isNotEmpty()) {
        item(key = "crop_money_trend") {
            val cfg = FarmTheme.formatConfig
            val labels = state.monthlyTrend.map { formatMonthShort(YearMonth.parse(it.yearMonth), cfg) }
            val inc = state.monthlyTrend.map { poishaToDisplayMajor(it.incomeMinor, cfg) }
            val cost = state.monthlyTrend.map { poishaToDisplayMajor(it.costMinor, cfg) }
            val rows = state.monthlyTrend.map {
                ChartTableRow(
                    formatMonthShort(YearMonth.parse(it.yearMonth), cfg),
                    AppFormatter.formatMoney(it.incomeMinor, cfg),
                    AppFormatter.formatMoney(it.costMinor, cfg)
                )
            }
            val title = stringResource(R.string.pnl_monthly_trend)
            val incomeHeader = stringResource(R.string.today_income_label)
            val costHeader = stringResource(R.string.pnl_operating_cost)
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.Y1,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.Y1),
                onViewAsTableClick = { actions.onOpenTable(title, incomeHeader, costHeader, rows) },
                insight = stringResource(R.string.pnl_monthly_insight)
            ) {
                PairedColumnChart(labels = labels, primarySeries = inc, secondarySeries = cost)
            }
        }
    }
    if (state.costBreakdown.isNotEmpty()) {
        item(key = "crop_money_breakdown") {
            val cfg = FarmTheme.formatConfig
            FarmCard {
                Text(stringResource(R.string.pnl_cost_breakdown), style = FarmTheme.typography.sectionTitle)
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, AppFormatter.formatMoney(it.totalMinor, cfg))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.CROP).accent
                )
            }
        }
    }
}

private fun LazyListScope.cropInsightsItems(state: CropHubUiState) {
    item(key = "crop_insights") {
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(stringResource(R.string.project_tab_insights), style = FarmTheme.typography.sectionTitle)
            state.snapshots.forEach { snap ->
                val summary = snap.summary
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                Text(
                    "${snap.plot.name} · ${snap.latestCycle?.crop ?: AppFormatter.EM_DASH}",
                    style = FarmTheme.typography.label
                )
                val bc = summary?.benefitCostRatio?.let {
                    AppFormatter.formatNumber(it, decimals = 2, config = cfg, southAsianGrouping = false)
                } ?: AppFormatter.EM_DASH
                val yieldStr = summary?.totalYieldKg?.takeIf { it > 0.0 }?.let {
                    AppFormatter.formatWeight(it, WeightUnit.KG, cfg)
                } ?: AppFormatter.EM_DASH
                val netStr = AppFormatter.formatMoney(summary?.netProfitMinor, cfg)
                Text(
                    text = stringResource(R.string.crop_insights_summary_fmt, bc, yieldStr, netStr),
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

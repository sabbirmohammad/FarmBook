package com.farmbook.app.feature.fish

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.formatMonthShort
import com.farmbook.app.core.common.format.formatTemperature
import com.farmbook.app.core.common.format.poishaToDisplayMajor
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.TemperatureUnit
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
import com.farmbook.app.core.designsystem.component.VitalStrip
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.model.FishCycleComparison
import com.farmbook.app.domain.model.FishCycleEconomics
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.domain.model.SafeRange
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.localizeWaterVitalLabel
import com.farmbook.app.feature.common.resolveFishSpeciesLabel
import com.farmbook.app.feature.common.resolveFishSpeciesSummary
import java.time.YearMonth

data class FishHubActions(
    val onPondClick: (String) -> Unit,
    val onOpenAddPond: () -> Unit,
    val onOpenNewCycle: () -> Unit,
    val onOpenWaterTest: () -> Unit,
    val onOpenSampling: () -> Unit,
    val onOpenFishFeed: () -> Unit,
    val onOpenPondEvent: () -> Unit,
    val onOpenHarvest: () -> Unit,
    val onSelectWaterMetric: (WaterMetric) -> Unit,
    val onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit,
    val onOpenRoutines: () -> Unit = {}
)

fun LazyListScope.fishHubTabItems(
    tabKey: String,
    state: FishHubUiState,
    selectedWaterMetric: WaterMetric,
    actions: FishHubActions
) {
    when (tabKey) {
        "ponds" -> fishPondsItems(state, actions)
        "water" -> fishWaterItems(state, selectedWaterMetric, actions)
        "growth" -> fishGrowthItems(state, actions)
        "feeding" -> fishFeedingItems(state, actions)
        "events" -> fishEventsItems(state, actions)
        "money" -> fishMoneyItems(state, actions)
        "insights" -> fishInsightsItems(state)
    }
}

private fun LazyListScope.fishPondsItems(state: FishHubUiState, actions: FishHubActions) {
    item(key = "fish_pond_controls") {
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.fish_add_pond),
                onClick = actions.onOpenAddPond,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.fish_new_cycle),
                enabled = state.ponds.isNotEmpty(),
                onClick = actions.onOpenNewCycle,
                modifier = Modifier.weight(1f)
            )
        }
    }
    if (state.snapshots.isEmpty()) {
        item(key = "fish_ponds_empty") {
            EmptyState(
                title = stringResource(R.string.fish_ponds_empty_title),
                message = stringResource(R.string.fish_ponds_empty_message),
                ctaText = stringResource(R.string.fish_add_pond),
                onCtaClick = actions.onOpenAddPond,
                accentColor = FarmTheme.projectAccent(ProjectModuleType.FISH).accent,
                accentSoft = FarmTheme.projectAccent(ProjectModuleType.FISH).accentSoft
            )
        }
    } else {
        items(state.snapshots, key = { "pond_${it.pond.id}" }) { snap ->
            PondSnapshotCard(
                snap = snap,
                areaUnit = state.areaUnit,
                tempUnit = state.tempUnit,
                safeRanges = state.safeRanges,
                onClick = { actions.onPondClick(snap.pond.id) }
            )
        }
    }
}

@Composable
private fun PondSnapshotCard(
    snap: PondSnapshot,
    areaUnit: AreaUnit,
    tempUnit: TemperatureUnit,
    safeRanges: List<SafeRange>,
    onClick: () -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val species = resolveFishSpeciesSummary(snap.speciesSummary)
    val subtitle = buildString {
        append(AppFormatter.formatArea(snap.pond.areaSqm, areaUnit, cfg))
        snap.activeCycle?.let { append(" · ${it.code}") }
        if (species.isNotBlank()) append(" · $species")
    }
    val metric = AppFormatter.formatWeight(snap.biomassKg, WeightUnit.KG, cfg)
    val fcrText = snap.fcr?.let {
        stringResource(R.string.fish_fcr_short, AppFormatter.formatNumber(it, decimals = 2, config = cfg))
    }
    val dueText = if (snap.hasWaterAlert) stringResource(R.string.fish_water_due_chip) else null
    val vitals = FishFormulas.evaluateWaterVitals(snap.latestWater, safeRanges, cfg, tempUnit)
        .map { it.copy(label = localizeWaterVitalLabel(it.label)) }
    UnitCard(
        title = snap.pond.name,
        subtitle = subtitle,
        projectType = ProjectModuleType.FISH,
        metricValue = metric,
        deltaText = fcrText,
        deltaDirection = DeltaDirection.GAIN,
        dueChipText = dueText,
        dueChipIsWarn = dueText != null,
        vitalReadings = vitals,
        onClick = onClick
    )
}

private fun LazyListScope.fishWaterItems(state: FishHubUiState, selectedMetric: WaterMetric, actions: FishHubActions) {
    item(key = "fish_water_cta") {
        val cfg = FarmTheme.formatConfig
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.fish_water_test_add),
                enabled = state.ponds.isNotEmpty(),
                onClick = actions.onOpenWaterTest,
                modifier = Modifier.fillMaxWidth()
            )
            val latest = state.waterTests.lastOrNull()
            val vitals = FishFormulas.evaluateWaterVitals(latest, state.safeRanges, cfg, state.tempUnit)
                .map { it.copy(label = localizeWaterVitalLabel(it.label)) }
            if (vitals.isNotEmpty()) {
                VitalStrip(readings = vitals)
            }
            if (FishFormulas.hasCriticalOrWarningWaterAlert(vitals)) {
                FarmCard(containerColor = FarmTheme.colors.lossSoft, borderColor = FarmTheme.colors.loss) {
                    Text(
                        text = stringResource(R.string.fish_water_alert_title),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.loss
                    )
                    Text(
                        text = stringResource(R.string.fish_water_guidance),
                        style = FarmTheme.typography.body,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
    if (state.waterTests.isNotEmpty()) {
        item(key = "fish_water_chart") {
            val cfg = FarmTheme.formatConfig
            val title = stringResource(R.string.fish_water_chart_title)
            val primaryHeader = selectedMetric.localizedLabel(state.tempUnit)
            val tempHeader = stringResource(R.string.fish_table_temp_header)
            val rows = state.waterTests.reversed().map { t ->
                val v = extractWaterMetricValue(t, selectedMetric, state.tempUnit)
                ChartTableRow(
                    label = state.ponds.firstOrNull { it.id == t.pondId }?.name ?: t.pondId,
                    primaryValue = v?.let {
                        AppFormatter.formatNumber(it, decimals = 2, config = cfg, southAsianGrouping = false)
                    } ?: AppFormatter.EM_DASH,
                    secondaryValue = t.tempC?.let { formatTemperature(it, state.tempUnit, cfg, decimals = 1) }
                )
            }
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.D30),
                onViewAsTableClick = { actions.onOpenTable(title, primaryHeader, tempHeader, rows) },
                insight = stringResource(R.string.fish_water_chart_insight)
            ) {
                WaterSafeBandChart(
                    tests = state.waterTests,
                    safeRanges = state.safeRanges,
                    selectedMetric = selectedMetric,
                    onSelectMetric = actions.onSelectWaterMetric,
                    tempUnit = state.tempUnit
                )
            }
        }
    }
}

private fun LazyListScope.fishGrowthItems(state: FishHubUiState, actions: FishHubActions) {
    item(key = "fish_sample_cta") {
        PrimaryButton(
            text = stringResource(R.string.fish_sample_add),
            enabled = state.cycles.isNotEmpty(),
            onClick = actions.onOpenSampling,
            modifier = Modifier.fillMaxWidth()
        )
    }
    items(state.samplings.sortedByDescending { it.date }, key = { "fs_${it.id}" }) { sample ->
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(AppFormatter.formatDate(sample.date, cfg), style = FarmTheme.typography.sectionTitle)
                    val summary = stringResource(
                        R.string.fish_sample_summary_fmt,
                        AppFormatter.formatNumber(sample.sampleCount, decimals = 0, config = cfg),
                        AppFormatter.formatWeight(sample.biomassKg, WeightUnit.KG, cfg)
                    )
                    val sgr = sample.sgrPct?.let {
                        " · ${stringResource(R.string.fish_sgr_short, AppFormatter.formatPercent(it, 2, cfg))}"
                    }.orEmpty()
                    Text(
                        text = "$summary$sgr",
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    AppFormatter.formatWeight(sample.avgWeightG / 1000.0, WeightUnit.G, cfg),
                    style = FarmTheme.typography.numericBody
                )
            }
        }
    }
}

private fun LazyListScope.fishFeedingItems(state: FishHubUiState, actions: FishHubActions) {
    item(key = "fish_feed_cta") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.fish_feed_add),
                enabled = state.cycles.isNotEmpty(),
                onClick = actions.onOpenFishFeed,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(R.string.routine_hub_btn),
                onClick = actions.onOpenRoutines,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    items(state.feedLogs, key = { "ffl_${it.id}" }) { log ->
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(log.feedName, style = FarmTheme.typography.sectionTitle)
                    val rate = log.feedingRatePctBiomass?.let {
                        " · ${stringResource(R.string.fish_feed_rate_pct, AppFormatter.formatPercent(it, 1, cfg))}"
                    }.orEmpty()
                    Text(
                        text = "${AppFormatter.formatDate(log.date, cfg)}$rate",
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        AppFormatter.formatWeight(log.qtyKg, WeightUnit.KG, cfg),
                        style = FarmTheme.typography.numericBody
                    )
                    if (log.costMinor > 0L) {
                        Text(
                            AppFormatter.formatMoney(log.costMinor, cfg),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.fishEventsItems(state: FishHubUiState, actions: FishHubActions) {
    item(key = "fish_events_cta") {
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.fish_event_add),
                enabled = state.cycles.isNotEmpty(),
                onClick = actions.onOpenPondEvent,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.fish_harvest_add),
                enabled = state.cycles.isNotEmpty(),
                onClick = actions.onOpenHarvest,
                modifier = Modifier.weight(1f)
            )
        }
    }
    items(state.harvests, key = { "fh_${it.id}" }) { h ->
        val cfg = FarmTheme.formatConfig
        val kindRes = if (h.partialOrFinal.equals("Final", ignoreCase = true)) {
            R.string.fish_harvest_final_title
        } else {
            R.string.fish_harvest_partial
        }
        val speciesLabel = resolveFishSpeciesLabel(h.species)
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${stringResource(kindRes)} · $speciesLabel",
                        style = FarmTheme.typography.sectionTitle
                    )
                    Text(
                        AppFormatter.formatDate(h.date, cfg),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    AppFormatter.formatMoney(h.totalAmountMinor, cfg),
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.gain
                )
            }
        }
    }
    items(state.pondEvents, key = { "pe_${it.id}" }) { ev ->
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(
                "${stringResource(ev.type.labelRes())} · ${ev.productOrAction}",
                style = FarmTheme.typography.sectionTitle
            )
            Text(
                AppFormatter.formatDate(ev.date, cfg),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

private fun LazyListScope.fishMoneyItems(state: FishHubUiState, actions: FishHubActions) {
    val pnl = state.projectPnl
    item(key = "fish_money_pnl") {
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
        item(key = "fish_money_trend") {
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
        item(key = "fish_money_breakdown") {
            val cfg = FarmTheme.formatConfig
            FarmCard {
                Text(stringResource(R.string.pnl_cost_breakdown), style = FarmTheme.typography.sectionTitle)
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, AppFormatter.formatMoney(it.totalMinor, cfg))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.FISH).accent
                )
            }
        }
    }
}

private fun LazyListScope.fishInsightsItems(state: FishHubUiState) {
    state.cycleComparison?.let { cmp ->
        item(key = "fish_cycle_comparison") {
            FishCycleComparisonCard(comparison = cmp, cfg = FarmTheme.formatConfig)
        }
    }

    if (state.cycleEconomics.isNotEmpty()) {
        item(key = "fish_cycle_economics") {
            FishCycleEconomicsCard(cycles = state.cycleEconomics, cfg = FarmTheme.formatConfig)
        }
    }

    item(key = "fish_insights") {
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(stringResource(R.string.project_tab_insights), style = FarmTheme.typography.sectionTitle)
            state.snapshots.forEach { snap ->
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                val species = resolveFishSpeciesSummary(snap.speciesSummary)
                Text("${snap.pond.name} ($species)", style = FarmTheme.typography.label)
                val biomass = AppFormatter.formatWeight(snap.biomassKg, WeightUnit.KG, cfg)
                val survival = snap.survivalPct?.let {
                    AppFormatter.formatPercent(it, decimals = 0, config = cfg)
                } ?: AppFormatter.EM_DASH
                val fcr = snap.fcr?.let { AppFormatter.formatNumber(it, decimals = 2, config = cfg) }
                    ?: AppFormatter.EM_DASH
                Text(
                    text = stringResource(R.string.fish_insights_summary_fmt, biomass, survival, fcr),
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

@Composable
private fun FishCycleComparisonCard(
    comparison: FishCycleComparison,
    cfg: com.farmbook.app.core.common.format.FormatConfig
) {
    FarmCard {
        Text(
            text = stringResource(R.string.fish_cycle_compare_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Text(
            text = stringResource(
                R.string.fish_cycle_compare_vs_fmt,
                comparison.current.cycle.code,
                comparison.current.pond.name,
                comparison.previous.cycle.code,
                comparison.previous.pond.name
            ),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            comparison.survivalDeltaPct?.let { delta ->
                val dir = when {
                    delta > 0.0 -> DeltaDirection.GAIN
                    delta < 0.0 -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                val pct = AppFormatter.formatPercent(delta, 1, cfg)
                val signed = if (delta > 0.0) "+$pct" else pct
                DeltaPill(
                    text = stringResource(R.string.fish_survival_delta_fmt, signed),
                    direction = dir
                )
            }
            comparison.fcrDelta?.let { delta ->
                val dir = when {
                    delta < 0.0 -> DeltaDirection.GAIN
                    delta > 0.0 -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                val num = AppFormatter.formatNumber(delta, 2, cfg)
                val signed = if (delta > 0.0) "+$num" else num
                DeltaPill(
                    text = stringResource(R.string.poultry_fcr_delta_fmt, signed),
                    direction = dir
                )
            }
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        val profitDir = when {
            comparison.profitDeltaMinor > 0L -> DeltaDirection.GAIN
            comparison.profitDeltaMinor < 0L -> DeltaDirection.LOSS
            else -> DeltaDirection.NEUTRAL
        }
        DeltaPill(
            text = stringResource(
                R.string.poultry_profit_delta_fmt,
                AppFormatter.formatMoney(comparison.profitDeltaMinor, cfg, showSign = true)
            ),
            direction = profitDir
        )
    }
}

@Composable
private fun FishCycleEconomicsCard(
    cycles: List<FishCycleEconomics>,
    cfg: com.farmbook.app.core.common.format.FormatConfig
) {
    FarmCard {
        Text(
            text = stringResource(R.string.fish_cycle_econ_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            cycles.forEach { item ->
                val dir = when {
                    item.netProfitMinor > 0L -> DeltaDirection.GAIN
                    item.netProfitMinor < 0L -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${item.cycle.code} · ${item.pond.name}",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.ink
                        )
                        val harvestStr = AppFormatter.formatWeight(item.harvestedKg, WeightUnit.KG, cfg)
                        val costKgStr = AppFormatter.formatMoney(item.costPerKgMinor, cfg)
                        Text(
                            "${stringResource(R.string.fish_harvested_label)} $harvestStr · ${
                                stringResource(R.string.poultry_cost_per_kg_label)
                            } $costKgStr",
                            style = FarmTheme.typography.numericLabel,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    DeltaPill(
                        text = AppFormatter.formatMoney(item.netProfitMinor, cfg, showSign = true),
                        direction = dir
                    )
                }
            }
        }
    }
}

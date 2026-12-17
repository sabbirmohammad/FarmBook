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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.DeltaDirection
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
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.feature.cow.CowFormatters
import java.util.Locale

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
    val onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit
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
            PondSnapshotCard(snap = snap, areaUnit = state.areaUnit, onClick = { actions.onPondClick(snap.pond.id) })
        }
    }
}

@Composable
private fun PondSnapshotCard(snap: PondSnapshot, areaUnit: AreaUnit, onClick: () -> Unit) {
    val areaVal = UnitConversions.areaFromSqm(snap.pond.areaSqm, areaUnit)
    val subtitle = buildString {
        append(String.format(Locale.US, "%.1f %s", areaVal, areaUnit.symbol))
        snap.activeCycle?.let { append(" · ${it.code}") }
        if (snap.speciesSummary.isNotBlank()) append(" · ${snap.speciesSummary}")
    }
    val metric = String.format(Locale.US, "%.1f kg", snap.biomassKg)
    val fcrText = snap.fcr?.let { String.format(Locale.US, "FCR %.2f", it) }
    val dueText = if (snap.hasWaterAlert) stringResource(R.string.fish_water_due_chip) else null
    UnitCard(
        title = snap.pond.name,
        subtitle = subtitle,
        projectType = ProjectModuleType.FISH,
        metricValue = metric,
        deltaText = fcrText,
        deltaDirection = DeltaDirection.GAIN,
        dueChipText = dueText,
        dueChipIsWarn = dueText != null,
        vitalReadings = snap.waterVitals,
        onClick = onClick
    )
}

private fun LazyListScope.fishWaterItems(state: FishHubUiState, selectedMetric: WaterMetric, actions: FishHubActions) {
    item(key = "fish_water_cta") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.fish_water_test_add),
                enabled = state.ponds.isNotEmpty(),
                onClick = actions.onOpenWaterTest,
                modifier = Modifier.fillMaxWidth()
            )
            val latest = state.waterTests.lastOrNull()
            val vitals = FishFormulas.evaluateWaterVitals(latest, state.safeRanges)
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
            val title = stringResource(R.string.fish_water_chart_title)
            val rows = state.waterTests.reversed().map { t ->
                val v = extractWaterMetricValue(t, selectedMetric)
                ChartTableRow(
                    label = state.ponds.firstOrNull { it.id == t.pondId }?.name ?: t.pondId,
                    primaryValue = v?.let { String.format(Locale.US, "%.2f", it) } ?: MoneyFormatter.EM_DASH,
                    secondaryValue = t.tempC?.let { String.format(Locale.US, "%.1f°C", it) }
                )
            }
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.D30),
                onViewAsTableClick = { actions.onOpenTable(title, selectedMetric.label, "Temp", rows) },
                insight = stringResource(R.string.fish_water_chart_insight)
            ) {
                WaterSafeBandChart(
                    tests = state.waterTests,
                    safeRanges = state.safeRanges,
                    selectedMetric = selectedMetric,
                    onSelectMetric = actions.onSelectWaterMetric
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
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(CowFormatters.formatFullDate(sample.date), style = FarmTheme.typography.sectionTitle)
                    Text(
                        text =
                            "${sample.sampleCount} fish · Biomass ${String.format(
                                Locale.US,
                                "%.1f kg",
                                sample.biomassKg
                            )}" +
                                (sample.sgrPct?.let { " · SGR ${String.format(Locale.US, "%.2f%%/d", it)}" } ?: ""),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(String.format(Locale.US, "%.1f g", sample.avgWeightG), style = FarmTheme.typography.numericBody)
            }
        }
    }
}

private fun LazyListScope.fishFeedingItems(state: FishHubUiState, actions: FishHubActions) {
    item(key = "fish_feed_cta") {
        PrimaryButton(
            text = stringResource(R.string.fish_feed_add),
            enabled = state.cycles.isNotEmpty(),
            onClick = actions.onOpenFishFeed,
            modifier = Modifier.fillMaxWidth()
        )
    }
    items(state.feedLogs, key = { "ffl_${it.id}" }) { log ->
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(log.feedName, style = FarmTheme.typography.sectionTitle)
                    val rate = log.feedingRatePctBiomass?.let {
                        " · ${String.format(Locale.US, "%.1f%% biomass", it)}"
                    }.orEmpty()
                    Text(
                        text = "${CowFormatters.formatFullDate(log.date)}$rate",
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(String.format(Locale.US, "%.1f kg", log.qtyKg), style = FarmTheme.typography.numericBody)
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
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("${h.partialOrFinal} Harvest · ${h.species}", style = FarmTheme.typography.sectionTitle)
                    Text(
                        CowFormatters.formatFullDate(h.date),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    MoneyFormatter.format(h.totalAmountMinor, state.currencyCode),
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.gain
                )
            }
        }
    }
    items(state.pondEvents, key = { "pe_${it.id}" }) { ev ->
        FarmCard {
            Text("${ev.type.name.replace("_", " ")} · ${ev.productOrAction}", style = FarmTheme.typography.sectionTitle)
            Text(
                CowFormatters.formatFullDate(ev.date),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

private fun LazyListScope.fishMoneyItems(state: FishHubUiState, actions: FishHubActions) {
    val pnl = state.projectPnl
    item(key = "fish_money_pnl") {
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
        item(key = "fish_money_trend") {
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
        item(key = "fish_money_breakdown") {
            FarmCard {
                Text(stringResource(R.string.pnl_cost_breakdown), style = FarmTheme.typography.sectionTitle)
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, MoneyFormatter.format(it.totalMinor, state.currencyCode))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.FISH).accent
                )
            }
        }
    }
}

private fun LazyListScope.fishInsightsItems(state: FishHubUiState) {
    item(key = "fish_insights") {
        FarmCard {
            Text(stringResource(R.string.project_tab_insights), style = FarmTheme.typography.sectionTitle)
            state.snapshots.forEach { snap ->
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                Text("${snap.pond.name} (${snap.speciesSummary})", style = FarmTheme.typography.label)
                Text(
                    text = "Biomass ${String.format(Locale.US, "%.1f kg", snap.biomassKg)} · " +
                        "Survival ${snap.survivalPct?.let {
                            String.format(Locale.US, "%.0f%%", it)
                        } ?: MoneyFormatter.EM_DASH} · " +
                        "FCR ${snap.fcr?.let { String.format(Locale.US, "%.2f", it) } ?: MoneyFormatter.EM_DASH}",
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

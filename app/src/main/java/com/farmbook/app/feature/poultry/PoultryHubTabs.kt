package com.farmbook.app.feature.poultry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.formatMonthShort
import com.farmbook.app.core.common.format.poishaToDisplayMajor
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FilterActionPill
import com.farmbook.app.core.designsystem.component.HorizontalBreakdownBars
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PairedColumnChart
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.UnitCard
import com.farmbook.app.core.designsystem.component.VicoLineChart
import com.farmbook.app.core.designsystem.component.VitalReading
import com.farmbook.app.core.designsystem.component.VitalStatus
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.BatchComparison
import com.farmbook.app.domain.formulas.BatchEconomics
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.feature.common.labelRes
import java.time.YearMonth

data class PoultryHubActions(
    val onBatchClick: (String) -> Unit,
    val onOpenStartBatch: () -> Unit,
    val onOpenDailyLog: () -> Unit,
    val onOpenSampleWeigh: () -> Unit,
    val onOpenLogEggs: () -> Unit,
    val onOpenAddHealth: () -> Unit,
    val onLoadVaccinePlan: (String) -> Unit,
    val onToggleHealthDone: (BatchHealthEvent) -> Unit,
    val onStatusFilterChange: (BatchStatus?) -> Unit,
    val onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit,
    val onOpenRoutines: () -> Unit = {},
    val onEditStandardCurve: (StandardCurve) -> Unit = {}
)

fun LazyListScope.poultryHubTabItems(tabKey: String, state: PoultryHubUiState, actions: PoultryHubActions) {
    when (tabKey) {
        "batches" -> poultryBatchesItems(state, actions)
        "daily_log" -> poultryDailyItems(state, actions)
        "weights" -> poultryWeightsItems(state, actions)
        "eggs" -> poultryEggsItems(state, actions)
        "health" -> poultryHealthItems(state, actions)
        "money" -> poultryMoneyItems(state, actions)
        "insights" -> poultryInsightsItems(state, actions)
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.poultryBatchesItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    item(key = "poultry_batch_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.poultry_start_batch),
                onClick = actions.onOpenStartBatch,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                FilterChip(
                    selected = state.statusFilter == BatchStatus.ACTIVE,
                    onClick = { actions.onStatusFilterChange(BatchStatus.ACTIVE) },
                    label = { Text(stringResource(R.string.poultry_filter_active)) }
                )
                FilterChip(
                    selected = state.statusFilter == BatchStatus.CLOSED,
                    onClick = { actions.onStatusFilterChange(BatchStatus.CLOSED) },
                    label = { Text(stringResource(R.string.poultry_filter_closed)) }
                )
                FilterChip(
                    selected = state.statusFilter == null,
                    onClick = { actions.onStatusFilterChange(null) },
                    label = { Text(stringResource(R.string.poultry_filter_all)) }
                )
            }
        }
    }
    if (state.filteredSnapshots.isEmpty()) {
        item(key = "poultry_batches_empty") {
            EmptyState(
                title = stringResource(R.string.poultry_batches_empty_title),
                message = stringResource(R.string.poultry_batches_empty_message),
                ctaText = stringResource(R.string.poultry_start_batch),
                onCtaClick = actions.onOpenStartBatch,
                accentColor = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accent,
                accentSoft = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accentSoft
            )
        }
    } else {
        items(state.filteredSnapshots, key = { "batch_${it.batch.id}" }) { snap ->
            BatchSnapshotCard(snap = snap, onClick = { actions.onBatchClick(snap.batch.id) })
        }
    }
}

@Composable
private fun BatchSnapshotCard(snap: BatchSnapshot, onClick: () -> Unit) {
    val cfg = FarmTheme.formatConfig
    val typeLabel = stringResource(snap.batch.batchType.labelRes())
    val ageLabel = stringResource(R.string.poultry_age_days, AppFormatter.formatNumber(snap.ageDays, 0, cfg))
    val subtitle = "${snap.batch.strain} · $typeLabel · $ageLabel"
    val metric = stringResource(R.string.poultry_live_birds, AppFormatter.formatNumber(snap.liveCount, 0, cfg))
    val livText = snap.livabilityPct?.let {
        stringResource(R.string.poultry_livability_fmt, AppFormatter.formatNumber(it, 1, cfg))
    }
    val fcrLabel = stringResource(R.string.poultry_fcr_label)
    val avgLabel = stringResource(R.string.poultry_avg_short)
    val henDayLabel = stringResource(R.string.poultry_hen_day_short)
    val vitals = buildList {
        snap.fcr?.let {
            val st = if (it <= 1.8) VitalStatus.OK else VitalStatus.WARN
            add(VitalReading(fcrLabel, AppFormatter.formatNumber(it, 2, cfg), st))
        }
        snap.latestWeighing?.avgWeightG?.let {
            add(VitalReading(avgLabel, AppFormatter.formatWeight(it / 1000.0, WeightUnit.G, cfg), VitalStatus.OK))
        }
        snap.todayHenDayPct?.let {
            add(VitalReading(henDayLabel, AppFormatter.formatPercent(it, 0, cfg), VitalStatus.OK))
        }
    }
    UnitCard(
        title = snap.batch.batchCode,
        subtitle = subtitle,
        projectType = ProjectModuleType.POULTRY,
        metricValue = metric,
        deltaText = livText,
        deltaDirection = DeltaDirection.GAIN,
        vitalReadings = vitals,
        onClick = onClick
    )
}

private fun LazyListScope.poultryDailyItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    item(key = "poultry_daily_cta") {
        PrimaryButton(
            text = stringResource(R.string.poultry_daily_log_add),
            enabled = state.batches.isNotEmpty(),
            onClick = actions.onOpenDailyLog,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.dailies.isEmpty()) {
        item(key = "poultry_daily_empty") {
            EmptyState(
                title = stringResource(R.string.poultry_daily_empty_title),
                message = stringResource(R.string.poultry_daily_empty_message),
                ctaText = stringResource(R.string.poultry_daily_log_add),
                onCtaClick = actions.onOpenDailyLog
            )
        }
    } else {
        items(state.dailies.take(30), key = { "pd_${it.id}" }) { daily ->
            val cfg = FarmTheme.formatConfig
            val batch = state.batches.firstOrNull { it.id == daily.batchId }
            val tempStr = daily.tempC?.let { c ->
                val v = if (state.temperatureUnit == TemperatureUnit.FAHRENHEIT) {
                    UnitConversions.celsiusToFahrenheit(c)
                } else {
                    c
                }
                " · ${AppFormatter.formatNumber(v, 1, cfg)} ${state.temperatureUnit.symbol}"
            }.orEmpty()
            FarmCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            text = "${batch?.batchCode ?: daily.batchId} · ${
                                AppFormatter.formatDate(daily.date, cfg, DateStyle.MEDIUM)
                            }",
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = stringResource(
                                R.string.poultry_dead_cull_fmt,
                                AppFormatter.formatNumber(daily.mortalityCount, 0, cfg),
                                AppFormatter.formatNumber(daily.cullCount, 0, cfg)
                            ) + tempStr,
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = AppFormatter.formatFeed(daily.feedKg, state.feedUnit, cfg),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

private fun LazyListScope.poultryWeightsItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    item(key = "poultry_weights_cta") {
        PrimaryButton(
            text = stringResource(R.string.poultry_sample_weigh_add),
            enabled = state.batches.isNotEmpty(),
            onClick = actions.onOpenSampleWeigh,
            modifier = Modifier.fillMaxWidth()
        )
    }
    val activeSnap = state.filteredSnapshots.firstOrNull() ?: state.snapshots.firstOrNull()
    if (activeSnap != null && state.weighings.isNotEmpty()) {
        val batchWeighs = state.weighings.filter { it.batchId == activeSnap.batch.id }.sortedBy { it.ageDays }
        val curves = state.standardCurves.filter { it.strain.equals(activeSnap.batch.strain, true) }
            .sortedBy { it.dayOrWeek }
        item(key = "poultry_growth_chart") {
            val cfg = FarmTheme.formatConfig
            val tableRows = batchWeighs.map { w ->
                val dayLabel = stringResource(R.string.poultry_age_days, AppFormatter.formatNumber(w.ageDays, 0, cfg))
                ChartTableRow(
                    label = "$dayLabel (${AppFormatter.formatDate(w.date, cfg, DateStyle.SHORT)})",
                    primaryValue = AppFormatter.formatWeight(w.avgWeightG / 1000.0, WeightUnit.G, cfg),
                    secondaryValue = w.fcrSoFar?.let {
                        stringResource(R.string.poultry_fcr_short, AppFormatter.formatNumber(it, 2, cfg))
                    }
                )
            }
            val chartTitle = stringResource(R.string.poultry_growth_chart_title)
            val avgHeader = stringResource(R.string.poultry_avg_weight_g)
            val fcrHeader = stringResource(R.string.poultry_fcr_label)
            ChartCard(
                title = "${activeSnap.batch.batchCode} · $chartTitle",
                selectedPeriod = ChartPeriod.ALL,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.ALL),
                onViewAsTableClick = { actions.onOpenTable(chartTitle, avgHeader, fcrHeader, tableRows) },
                insight = stringResource(R.string.poultry_growth_chart_insight, activeSnap.batch.strain)
            ) {
                PoultryWeightVsStandardChart(weighings = batchWeighs, curves = curves)
            }
        }
    }
    items(state.weighings.sortedByDescending { it.date }, key = { "pw_${it.id}" }) { w ->
        val cfg = FarmTheme.formatConfig
        val batch = state.batches.firstOrNull { it.id == w.batchId }
        val dayStr = stringResource(R.string.poultry_age_days, AppFormatter.formatNumber(w.ageDays, 0, cfg))
        val unifStr = w.uniformityPct?.let {
            " · ${stringResource(R.string.poultry_unif_short, AppFormatter.formatPercent(it, 0, cfg))}"
        }.orEmpty()
        FarmCard(onClick = { actions.onBatchClick(w.batchId) }) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        text = "${batch?.batchCode ?: w.batchId} · $dayStr",
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = stringResource(
                            R.string.poultry_sample_birds_fmt,
                            AppFormatter.formatNumber(w.sampleCount, 0, cfg),
                            AppFormatter.formatWeight(w.totalWeightKg, WeightUnit.KG, cfg)
                        ) + unifStr,
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    text = AppFormatter.formatWeight(w.avgWeightG / 1000.0, WeightUnit.G, cfg),
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.ink
                )
            }
        }
    }
}

private fun LazyListScope.poultryEggsItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    item(key = "poultry_eggs_cta") {
        PrimaryButton(
            text = stringResource(R.string.poultry_eggs_log_add),
            enabled = state.batches.isNotEmpty(),
            onClick = actions.onOpenLogEggs,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (state.eggRecords.isNotEmpty()) {
        item(key = "poultry_eggs_chart") {
            val cfg = FarmTheme.formatConfig
            val dailyEggs = state.eggRecords.groupBy { it.date }.entries.sortedBy { it.key }
            val labels = dailyEggs.map { AppFormatter.formatDate(it.key, cfg, DateStyle.SHORT) }
            val totalLive = state.snapshots.sumOf { it.liveCount }.coerceAtLeast(1)
            val henDayVals = dailyEggs.map { (_, list) ->
                list.sumOf { it.totalCount }.toDouble() * 100.0 / totalLive.toDouble()
            }
            val rows = dailyEggs.reversed().map { (d, list) ->
                ChartTableRow(
                    label = AppFormatter.formatDate(d, cfg, DateStyle.MEDIUM),
                    primaryValue = stringResource(
                        R.string.poultry_eggs_total_count_fmt,
                        AppFormatter.formatNumber(list.sumOf { it.totalCount }, 0, cfg)
                    ),
                    secondaryValue = stringResource(
                        R.string.poultry_trays_count_fmt,
                        AppFormatter.formatNumber(list.sumOf { it.traysSold ?: 0 }, 0, cfg)
                    )
                )
            }
            val title = stringResource(R.string.poultry_hen_day_title)
            val eggsHeader = stringResource(R.string.poultry_eggs_header)
            val traysHeader = stringResource(R.string.poultry_trays_header)
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.D30),
                onViewAsTableClick = { actions.onOpenTable(title, eggsHeader, traysHeader, rows) },
                insight = stringResource(R.string.poultry_hen_day_insight)
            ) {
                VicoLineChart(
                    labels = labels,
                    values = henDayVals,
                    lineColor = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accent
                )
            }
        }
    }
    if (state.eggRecords.isEmpty()) {
        item(key = "poultry_eggs_empty") {
            EmptyState(
                title = stringResource(R.string.poultry_eggs_empty_title),
                message = stringResource(R.string.poultry_eggs_empty_message),
                ctaText = stringResource(R.string.poultry_eggs_log_add),
                onCtaClick = actions.onOpenLogEggs
            )
        }
    } else {
        items(state.eggRecords.sortedByDescending { it.date }, key = { "pe_${it.id}" }) { rec ->
            val cfg = FarmTheme.formatConfig
            val batch = state.batches.firstOrNull { it.id == rec.batchId }
            FarmCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            text = "${batch?.batchCode ?: rec.batchId} · ${
                                AppFormatter.formatDate(rec.date, cfg, DateStyle.MEDIUM)
                            }",
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = stringResource(
                                R.string.poultry_eggs_summary_fmt,
                                AppFormatter.formatNumber(rec.goodCount, 0, cfg),
                                AppFormatter.formatNumber(rec.crackedCount, 0, cfg),
                                AppFormatter.formatNumber(rec.brokenCount, 0, cfg)
                            ),
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = AppFormatter.formatEggs(rec.totalCount, state.eggUnit, cfg),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

private fun LazyListScope.poultryHealthItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    item(key = "poultry_health_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                PrimaryButton(
                    text = stringResource(R.string.poultry_health_add),
                    enabled = state.batches.isNotEmpty(),
                    onClick = actions.onOpenAddHealth,
                    modifier = Modifier.weight(1f)
                )
                val firstBatchId = state.batches.firstOrNull()?.id
                SecondaryButton(
                    text = stringResource(R.string.poultry_load_vaccine_schedule),
                    enabled = firstBatchId != null,
                    onClick = { firstBatchId?.let(actions.onLoadVaccinePlan) },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.poultry_health_disclaimer),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            SecondaryButton(
                text = stringResource(R.string.routine_hub_btn),
                onClick = actions.onOpenRoutines,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    items(state.healthEvents, key = { "ph_${it.id}" }) { ev ->
        val cfg = FarmTheme.formatConfig
        val batch = state.batches.firstOrNull { it.id == ev.batchId }
        FarmCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${batch?.batchCode ?: ev.batchId} · ${ev.name}",
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = "${stringResource(ev.type.labelRes())} · ${
                            AppFormatter.formatDate(ev.date, cfg, DateStyle.MEDIUM)
                        }",
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Checkbox(checked = ev.done, onCheckedChange = { actions.onToggleHealthDone(ev) })
            }
        }
    }
}

private fun LazyListScope.poultryMoneyItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    val pnl = state.projectPnl
    item(key = "poultry_money_pnl") {
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(
                stringResource(R.string.pnl_statement_title),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    label = stringResource(R.string.today_income_label),
                    value = AppFormatter.formatMoney(pnl?.incomeMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_operating_cost),
                    value = AppFormatter.formatMoney(pnl?.expenseMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_net_profit),
                    value = AppFormatter.formatMoney(pnl?.netProfitMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    if (state.monthlyTrend.isNotEmpty()) {
        item(key = "poultry_money_trend") {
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
            val costHeader = stringResource(R.string.today_cost_label)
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
        item(key = "poultry_money_breakdown") {
            val cfg = FarmTheme.formatConfig
            FarmCard {
                Text(
                    stringResource(R.string.pnl_cost_breakdown),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, AppFormatter.formatMoney(it.totalMinor, cfg))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accent
                )
            }
        }
    }
}

private fun LazyListScope.poultryInsightsItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    state.batchComparison?.let { cmp ->
        item(key = "poultry_batch_comparison") {
            BatchComparisonCard(comparison = cmp, cfg = FarmTheme.formatConfig)
        }
    }

    if (state.batchEconomics.isNotEmpty()) {
        item(key = "poultry_batch_economics") {
            BatchEconomicsRankingCard(
                economics = state.batchEconomics,
                cfg = FarmTheme.formatConfig,
                onBatchClick = actions.onBatchClick
            )
        }
    }

    item(key = "poultry_insights_curves") {
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(
                text = stringResource(R.string.poultry_standard_curves_title),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            state.snapshots.forEach { snap ->
                val target = state.standardCurves
                    .filter { it.strain.equals(snap.batch.strain, true) }
                    .minByOrNull { kotlin.math.abs(it.dayOrWeek - snap.ageDays) }
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                val dayLabel =
                    stringResource(R.string.poultry_age_days, AppFormatter.formatNumber(snap.ageDays, 0, cfg))
                Text(
                    text = "${snap.batch.batchCode} (${snap.batch.strain} · $dayLabel)",
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.ink
                )
                val targetStr = target?.let {
                    stringResource(
                        R.string.poultry_standard_target_fmt,
                        AppFormatter.formatWeight(it.targetWeightG / 1000.0, WeightUnit.G, cfg)
                    )
                } ?: AppFormatter.EM_DASH
                val actualStr = snap.latestWeighing?.avgWeightG?.let {
                    AppFormatter.formatWeight(it / 1000.0, WeightUnit.G, cfg)
                } ?: AppFormatter.EM_DASH
                val epefStr = AppFormatter.formatNumber(snap.epef, 0, cfg)
                Text(
                    text = stringResource(R.string.poultry_insights_vs_fmt, actualStr, targetStr, epefStr),
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }

    item(key = "poultry_insights_curve_checkpoints") {
        PoultryStrainCheckpointsSection(
            batches = state.batches,
            curves = state.standardCurves,
            cfg = FarmTheme.formatConfig,
            accentColor = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accentStrong,
            onEditCurve = actions.onEditStandardCurve
        )
    }
}

@Composable
private fun BatchComparisonCard(comparison: BatchComparison, cfg: com.farmbook.app.core.common.format.FormatConfig) {
    FarmCard {
        Text(
            text = stringResource(R.string.poultry_batch_compare_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Text(
            text = stringResource(
                R.string.poultry_batch_compare_vs_fmt,
                comparison.current.snapshot.batch.batchCode,
                comparison.previous.snapshot.batch.batchCode
            ),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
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
            comparison.livabilityDeltaPct?.let { delta ->
                val dir = when {
                    delta > 0.0 -> DeltaDirection.GAIN
                    delta < 0.0 -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                val pct = AppFormatter.formatPercent(delta, 1, cfg)
                val signed = if (delta > 0.0) "+$pct" else pct
                DeltaPill(
                    text = stringResource(R.string.poultry_livability_short_fmt, signed),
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
private fun BatchEconomicsRankingCard(
    economics: List<BatchEconomics>,
    cfg: com.farmbook.app.core.common.format.FormatConfig,
    onBatchClick: (String) -> Unit
) {
    FarmCard {
        Text(
            text = stringResource(R.string.poultry_batch_econ_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            economics.forEach { item ->
                val batch = item.snapshot.batch
                val dir = when {
                    item.netProfitMinor > 0L -> DeltaDirection.GAIN
                    item.netProfitMinor < 0L -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBatchClick(batch.id) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${batch.batchCode} (${batch.strain})",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.ink
                        )
                        val fcrStr = AppFormatter.formatNumber(item.snapshot.fcr, 2, cfg)
                        val costKgStr = AppFormatter.formatMoney(item.closingReport.costPerKgMinor, cfg)
                        Text(
                            "${stringResource(R.string.poultry_fcr_label)} $fcrStr · ${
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

@Composable
private fun PoultryStrainCheckpointsSection(
    batches: List<com.farmbook.app.domain.model.Batch>,
    curves: List<StandardCurve>,
    cfg: com.farmbook.app.core.common.format.FormatConfig,
    accentColor: androidx.compose.ui.graphics.Color,
    onEditCurve: (StandardCurve) -> Unit
) {
    val activeStrains = remember(batches) { batches.map { it.strain.lowercase() }.toSet() }
    val hasActiveMatch = remember(activeStrains, curves) {
        activeStrains.isNotEmpty() && curves.any { it.strain.lowercase() in activeStrains }
    }
    var activeOnly by remember(hasActiveMatch) { mutableStateOf(hasActiveMatch) }
    val visibleCurves = remember(curves, activeStrains, activeOnly) {
        if (activeOnly && hasActiveMatch) {
            curves.filter { it.strain.lowercase() in activeStrains }
        } else {
            curves
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
        Text(
            text = stringResource(R.string.project_breed_targets_section),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        if (hasActiveMatch) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                FilterActionPill(
                    label = stringResource(R.string.poultry_active_strains_only),
                    active = activeOnly,
                    accentColor = accentColor,
                    onClick = { activeOnly = true }
                )
                FilterActionPill(
                    label = stringResource(R.string.poultry_all_strains),
                    active = !activeOnly,
                    accentColor = accentColor,
                    onClick = { activeOnly = false }
                )
            }
        }
        visibleCurves.forEach { curve ->
            val weightText = AppFormatter.formatNumber(curve.targetWeightG, 0, cfg)
            val fcrText = AppFormatter.formatNumber(curve.targetFcr, 2, cfg)
            val dayStr = AppFormatter.formatNumber(curve.dayOrWeek, 0, cfg, southAsianGrouping = false)
            FarmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.poultry_curve_checkpoint_fmt, curve.strain, dayStr),
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = "${stringResource(R.string.poultry_fcr_label)} $fcrText · ${
                                stringResource(R.string.settings_standard_target_label)
                            } $weightText ${stringResource(R.string.unit_gram_short)}",
                            style = FarmTheme.typography.numericLabel,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    SecondaryButton(
                        text = stringResource(R.string.fx_rate_edit_cta),
                        onClick = { onEditCurve(curve) }
                    )
                }
            }
        }
    }
}

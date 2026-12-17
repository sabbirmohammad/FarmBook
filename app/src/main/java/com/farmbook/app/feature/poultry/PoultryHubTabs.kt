package com.farmbook.app.feature.poultry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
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
import com.farmbook.app.core.designsystem.component.VicoLineChart
import com.farmbook.app.core.designsystem.component.VitalReading
import com.farmbook.app.core.designsystem.component.VitalStatus
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.feature.cow.CowFormatters
import java.util.Locale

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
    val onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit
)

fun LazyListScope.poultryHubTabItems(tabKey: String, state: PoultryHubUiState, actions: PoultryHubActions) {
    when (tabKey) {
        "batches" -> poultryBatchesItems(state, actions)
        "daily_log" -> poultryDailyItems(state, actions)
        "weights" -> poultryWeightsItems(state, actions)
        "eggs" -> poultryEggsItems(state, actions)
        "health" -> poultryHealthItems(state, actions)
        "money" -> poultryMoneyItems(state, actions)
        "insights" -> poultryInsightsItems(state)
    }
}

private fun LazyListScope.poultryBatchesItems(state: PoultryHubUiState, actions: PoultryHubActions) {
    item(key = "poultry_batch_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.poultry_start_batch),
                onClick = actions.onOpenStartBatch,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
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
    val typeLabel = stringResource(batchTypeLabelRes(snap.batch.batchType))
    val ageLabel = stringResource(R.string.poultry_age_days, snap.ageDays)
    val subtitle = "${snap.batch.strain} · $typeLabel · $ageLabel"
    val metric = stringResource(R.string.poultry_live_birds, snap.liveCount)
    val livText = snap.livabilityPct?.let { String.format(Locale.US, "%.1f%% alive", it) }
    val vitals = buildList {
        snap.fcr?.let {
            val st = if (it <= 1.8) VitalStatus.OK else VitalStatus.WARN
            add(VitalReading("FCR", String.format(Locale.US, "%.2f", it), st))
        }
        snap.latestWeighing?.avgWeightG?.let {
            add(VitalReading("Avg", String.format(Locale.US, "%.0fg", it), VitalStatus.OK))
        }
        snap.todayHenDayPct?.let {
            add(VitalReading("Hen-day", String.format(Locale.US, "%.0f%%", it), VitalStatus.OK))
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
            val batch = state.batches.firstOrNull { it.id == daily.batchId }
            FarmCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            text = "${batch?.batchCode ?: daily.batchId} · ${CowFormatters.formatFullDate(daily.date)}",
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = "Dead ${daily.mortalityCount} · Cull ${daily.cullCount}" +
                                (daily.tempC?.let { " · %.1f°C".format(it) } ?: ""),
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f kg", daily.feedKg),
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
            val tableRows = batchWeighs.map { w ->
                ChartTableRow(
                    label = "Day ${w.ageDays} (${CowFormatters.formatShortDate(w.date)})",
                    primaryValue = String.format(Locale.US, "%.0f g", w.avgWeightG),
                    secondaryValue = w.fcrSoFar?.let { String.format(Locale.US, "FCR %.2f", it) }
                )
            }
            val chartTitle = stringResource(R.string.poultry_growth_chart_title)
            val avgHeader = stringResource(R.string.poultry_avg_weight_g)
            ChartCard(
                title = "${activeSnap.batch.batchCode} · $chartTitle",
                selectedPeriod = ChartPeriod.ALL,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.ALL),
                onViewAsTableClick = { actions.onOpenTable(chartTitle, avgHeader, "FCR", tableRows) },
                insight = stringResource(R.string.poultry_growth_chart_insight, activeSnap.batch.strain)
            ) {
                PoultryWeightVsStandardChart(weighings = batchWeighs, curves = curves)
            }
        }
    }
    items(state.weighings.sortedByDescending { it.date }, key = { "pw_${it.id}" }) { w ->
        val batch = state.batches.firstOrNull { it.id == w.batchId }
        FarmCard(onClick = { actions.onBatchClick(w.batchId) }) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        text = "${batch?.batchCode ?: w.batchId} · Day ${w.ageDays}",
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = "${w.sampleCount} birds · ${String.format(Locale.US, "%.1f kg", w.totalWeightKg)}" +
                            (w.uniformityPct?.let { " · Unif ${String.format(Locale.US, "%.0f%%", it)}" } ?: ""),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.0f g", w.avgWeightG),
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
            val dailyEggs = state.eggRecords.groupBy { it.date }.entries.sortedBy { it.key }
            val labels = dailyEggs.map { CowFormatters.formatShortDate(it.key) }
            val totalLive = state.snapshots.sumOf { it.liveCount }.coerceAtLeast(1)
            val henDayVals = dailyEggs.map { (_, list) ->
                list.sumOf { it.totalCount }.toDouble() * 100.0 / totalLive.toDouble()
            }
            val rows = dailyEggs.reversed().map { (d, list) ->
                ChartTableRow(
                    label = CowFormatters.formatFullDate(d),
                    primaryValue = "${list.sumOf { it.totalCount }} eggs",
                    secondaryValue = "${list.sumOf { it.traysSold ?: 0 }} trays"
                )
            }
            val title = stringResource(R.string.poultry_hen_day_title)
            ChartCard(
                title = title,
                selectedPeriod = ChartPeriod.D30,
                onPeriodSelected = {},
                periods = listOf(ChartPeriod.D30),
                onViewAsTableClick = { actions.onOpenTable(title, "Eggs", "Trays", rows) },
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
            val batch = state.batches.firstOrNull { it.id == rec.batchId }
            FarmCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            text = "${batch?.batchCode ?: rec.batchId} · ${CowFormatters.formatFullDate(rec.date)}",
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = "Good ${rec.goodCount} · Cracked ${rec.crackedCount} · Broken ${rec.brokenCount}",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = rec.totalCount.toString(),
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
        }
    }
    items(state.healthEvents, key = { "ph_${it.id}" }) { ev ->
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
                        text = "${ev.type.name} · ${CowFormatters.formatFullDate(ev.date)}",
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
                    value = MoneyFormatter.format(pnl?.incomeMinor, state.currencyCode),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_operating_cost),
                    value = MoneyFormatter.format(pnl?.expenseMinor, state.currencyCode),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_net_profit),
                    value = MoneyFormatter.format(pnl?.netProfitMinor, state.currencyCode),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    if (state.monthlyTrend.isNotEmpty()) {
        item(key = "poultry_money_trend") {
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
        item(key = "poultry_money_breakdown") {
            FarmCard {
                Text(
                    stringResource(R.string.pnl_cost_breakdown),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, MoneyFormatter.format(it.totalMinor, state.currencyCode))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.POULTRY).accent
                )
            }
        }
    }
}

private fun LazyListScope.poultryInsightsItems(state: PoultryHubUiState) {
    item(key = "poultry_insights_curves") {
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
                Text(
                    text = "${snap.batch.batchCode} (${snap.batch.strain} · Day ${snap.ageDays})",
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.ink
                )
                val targetStr = target?.let { stringResource(R.string.poultry_standard_target_fmt, it.targetWeightG) }
                    ?: MoneyFormatter.EM_DASH
                val actualStr = snap.latestWeighing?.avgWeightG?.let { String.format(Locale.US, "%.0f g", it) }
                    ?: MoneyFormatter.EM_DASH
                Text(
                    text = "$actualStr vs $targetStr · EPEF ${snap.epef?.let {
                        "%.0f".format(it)
                    } ?: MoneyFormatter.EM_DASH}",
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

package com.farmbook.app.feature.cow

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.WeightUnit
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
import com.farmbook.app.domain.formulas.BreedingStage
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.LedgerKind
import java.time.LocalDate
import java.util.Locale

data class CowHubActions(
    val onAnimalClick: (String) -> Unit,
    val onOpenAddAnimal: () -> Unit,
    val onOpenWeighGroup: () -> Unit,
    val onOpenLogMilk: () -> Unit,
    val onOpenAddBreeding: () -> Unit,
    val onOpenAddHealth: () -> Unit,
    val onOpenAddFeed: () -> Unit,
    val onUpdateFilters: (String, AnimalMode?, HerdSortOption) -> Unit,
    val onMilkPeriodSelected: (ChartPeriod) -> Unit,
    val onOpenMilkTable: (List<ChartTableRow>) -> Unit,
    val onOpenMoneyTable: (List<ChartTableRow>) -> Unit
)

fun LazyListScope.cowHubTabItems(
    tabKey: String,
    state: CowHubUiState,
    milkPeriod: ChartPeriod,
    actions: CowHubActions
) {
    when (tabKey) {
        "herd" -> cowHerdItems(state, actions)
        "milk" -> cowMilkItems(state, milkPeriod, actions)
        "breeding" -> cowBreedingItems(state, actions)
        "health" -> cowHealthItems(state, actions)
        "feed" -> cowFeedItems(state, actions)
        "money" -> cowMoneyItems(state, actions)
        "insights" -> cowInsightsItems(state)
    }
}

private fun LazyListScope.cowHerdItems(state: CowHubUiState, actions: CowHubActions) {
    item(key = "cow_herd_controls") {
        HerdControlsCard(state = state, actions = actions)
    }
    if (state.filteredRows.isEmpty()) {
        item(key = "cow_herd_empty") {
            EmptyState(
                title = stringResource(R.string.cow_herd_empty_title),
                message = stringResource(R.string.cow_herd_empty_message),
                ctaText = stringResource(R.string.cow_add_animal),
                onCtaClick = actions.onOpenAddAnimal,
                accentColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent,
                accentSoft = FarmTheme.projectAccent(ProjectModuleType.COW).accentSoft
            )
        }
    } else {
        items(state.filteredRows, key = { "animal_${it.animal.id}" }) { row ->
            AnimalHerdCard(
                row = row,
                weightUnit = state.weightUnit,
                onClick = { actions.onAnimalClick(row.animal.id) }
            )
        }
    }
}

@Composable
private fun HerdControlsCard(state: CowHubUiState, actions: CowHubActions) {
    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.cow_add_animal),
                onClick = actions.onOpenAddAnimal,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.cow_weigh_group),
                enabled = state.filteredRows.isNotEmpty(),
                onClick = actions.onOpenWeighGroup,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { actions.onUpdateFilters(it, state.modeFilter, state.sortOption) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.cow_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            FilterChip(
                selected = state.modeFilter == null,
                onClick = { actions.onUpdateFilters(state.searchQuery, null, state.sortOption) },
                label = { Text(stringResource(R.string.cow_filter_all)) }
            )
            AnimalMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.modeFilter == mode,
                    onClick = { actions.onUpdateFilters(state.searchQuery, mode, state.sortOption) },
                    label = { Text(stringResource(CowFormatters.modeLabelRes(mode))) }
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            HerdSortChip(
                selected = state.sortOption == HerdSortOption.TAG,
                label = stringResource(R.string.cow_sort_tag),
                onClick = { actions.onUpdateFilters(state.searchQuery, state.modeFilter, HerdSortOption.TAG) }
            )
            HerdSortChip(
                selected = state.sortOption == HerdSortOption.ADG,
                label = stringResource(R.string.cow_sort_adg),
                onClick = { actions.onUpdateFilters(state.searchQuery, state.modeFilter, HerdSortOption.ADG) }
            )
            HerdSortChip(
                selected = state.sortOption == HerdSortOption.LAST_WEIGHED,
                label = stringResource(R.string.cow_sort_last_weighed),
                onClick = {
                    actions.onUpdateFilters(state.searchQuery, state.modeFilter, HerdSortOption.LAST_WEIGHED)
                }
            )
        }
    }
}

@Composable
private fun HerdSortChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun AnimalHerdCard(row: AnimalSummaryRow, weightUnit: WeightUnit, onClick: () -> Unit) {
    val animal = row.animal
    val title = if (!animal.name.isNullOrBlank()) "${animal.tag} · ${animal.name}" else animal.tag
    val ageMonths = CowFormulas.animalAgeMonths(animal.dob)
    val modeLabel = stringResource(CowFormatters.modeLabelRes(animal.mode))
    val subtitle = buildString {
        append(animal.breed)
        if (ageMonths != null) {
            append(" · ")
            append(stringResource(R.string.cow_age_months, ageMonths))
        }
        append(" · ")
        append(modeLabel)
    }
    val metric = row.latestWeight?.let { CowFormatters.formatWeight(it.weightKg, weightUnit) }
        ?: MoneyFormatter.EM_DASH
    val deltaText = CowFormatters.formatSignedWeightDelta(row.deltaKg, weightUnit)
    val deltaDir = when {
        row.deltaKg == null -> DeltaDirection.NEUTRAL
        row.deltaKg >= 0.0 -> DeltaDirection.GAIN
        else -> DeltaDirection.LOSS
    }
    val dueChip = when {
        row.daysSinceLastWeighing == null -> stringResource(R.string.cow_never_weighed_chip)
        row.isOverdueWeighing -> stringResource(R.string.cow_overdue_chip, row.daysSinceLastWeighing)
        else -> null
    }
    UnitCard(
        title = title,
        subtitle = subtitle,
        projectType = ProjectModuleType.COW,
        metricValue = metric,
        photoUri = animal.photoUri,
        deltaText = deltaText,
        deltaDirection = deltaDir,
        dueChipText = dueChip,
        dueChipIsWarn = dueChip != null,
        vitalReadings = buildAnimalVitals(row),
        onClick = onClick
    )
}

private fun buildAnimalVitals(row: AnimalSummaryRow): List<VitalReading> = buildList {
    row.adgKgPerDay?.let { adg ->
        val st = if (adg >= 0.4) VitalStatus.OK else VitalStatus.WARN
        add(VitalReading("ADG", String.format(Locale.US, "%.2f kg/d", adg), st))
    }
    row.latestWeight?.bcs?.let { bcs ->
        val st = if (bcs in 2.5..4.0) VitalStatus.OK else VitalStatus.WARN
        add(VitalReading("BCS", String.format(Locale.US, "%.1f", bcs), st))
    }
}

private fun LazyListScope.cowMilkItems(state: CowHubUiState, milkPeriod: ChartPeriod, actions: CowHubActions) {
    cowMilkSummarySection(state, actions)
    cowMilkChartSection(state, milkPeriod, actions)
    cowMilkHistorySection(state, actions)
}

private fun LazyListScope.cowMilkSummarySection(state: CowHubUiState, actions: CowHubActions) {
    item(key = "milk_kpis") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    label = stringResource(R.string.cow_milk_today_total),
                    value = String.format(Locale.US, "%.1f L", state.todayMilkLitres),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.cow_milk_feed_cost_litre),
                    value = state.feedCostPerLitreMinor?.let { MoneyFormatter.format(it, state.currencyCode) }
                        ?: MoneyFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
            }
            state.activeMilkWithdrawals.entries.firstOrNull()?.let { (animalId, safeDate) ->
                val tag = state.animals.firstOrNull { it.id == animalId }?.tag ?: animalId
                FarmCard(
                    containerColor = FarmTheme.colors.warnSoft,
                    borderColor = FarmTheme.colors.warn
                ) {
                    Text(
                        text = "$tag · " + stringResource(
                            R.string.cow_milk_withdrawal_block,
                            CowFormatters.formatFullDate(safeDate)
                        ),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.warn
                    )
                }
            }
            PrimaryButton(
                text = stringResource(R.string.qa_log_milk),
                onClick = actions.onOpenLogMilk,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun LazyListScope.cowMilkChartSection(state: CowHubUiState, milkPeriod: ChartPeriod, actions: CowHubActions) {
    if (state.dailyMilkTotals.isEmpty()) return
    item(key = "milk_chart") {
        val days = when (milkPeriod) {
            ChartPeriod.D7 -> 7
            ChartPeriod.D30 -> 30
            ChartPeriod.D90 -> 90
            ChartPeriod.Y1 -> 365
            ChartPeriod.ALL -> 3650
        }
        val cutoff = LocalDate.now().minusDays(days.toLong())
        val series = state.dailyMilkTotals.filter { !it.date.isBefore(cutoff) }
            .ifEmpty { state.dailyMilkTotals.takeLast(7) }
        val labels = series.map { CowFormatters.formatShortDate(it.date) }
        val values = series.map { it.totalLitres }
        val tableRows = series.reversed().map {
            ChartTableRow(
                label = CowFormatters.formatFullDate(it.date),
                primaryValue = String.format(Locale.US, "%.1f L", it.totalLitres)
            )
        }
        ChartCard(
            title = stringResource(R.string.cow_milk_trend_title),
            selectedPeriod = milkPeriod,
            onPeriodSelected = actions.onMilkPeriodSelected,
            onViewAsTableClick = { actions.onOpenMilkTable(tableRows) },
            insight = stringResource(R.string.cow_milk_trend_insight)
        ) {
            VicoLineChart(
                labels = labels,
                values = values,
                lineColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent
            )
        }
    }
}

private fun LazyListScope.cowMilkHistorySection(state: CowHubUiState, actions: CowHubActions) {
    val recentMilk = state.milkRecords.sortedByDescending { it.date }.take(20)
    if (recentMilk.isEmpty()) {
        item(key = "milk_empty") {
            EmptyState(
                title = stringResource(R.string.cow_milk_empty_title),
                message = stringResource(R.string.cow_milk_empty_message),
                ctaText = stringResource(R.string.qa_log_milk),
                onCtaClick = actions.onOpenLogMilk
            )
        }
    } else {
        items(recentMilk, key = { "milk_${it.id}" }) { record ->
            val cow = state.animals.firstOrNull { it.id == record.animalId }
            FarmCard(onClick = { actions.onAnimalClick(record.animalId) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = cow?.let { "${it.tag}${it.name?.let { n -> " · $n" }.orEmpty()}" }
                                ?: record.animalId,
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = "${CowFormatters.formatFullDate(record.date)} · " +
                                "AM ${String.format(Locale.US, "%.1f", record.amLitres)} · " +
                                "PM ${String.format(Locale.US, "%.1f", record.pmLitres)}",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f L", record.totalLitres),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

private fun LazyListScope.cowBreedingItems(state: CowHubUiState, actions: CowHubActions) {
    item(key = "breeding_board") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                listOf(
                    BreedingStage.HEAT,
                    BreedingStage.SERVED,
                    BreedingStage.PREGNANT,
                    BreedingStage.DRY,
                    BreedingStage.CALVING_SOON
                ).forEach { stage ->
                    val count = state.breedingStageCounts[stage] ?: 0
                    FarmCard {
                        Text(
                            text = stringResource(CowFormatters.breedingStageLabelRes(stage)),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.inkMuted
                        )
                        Text(
                            text = count.toString(),
                            style = FarmTheme.typography.kpi,
                            color = FarmTheme.colors.ink
                        )
                    }
                }
            }
            PrimaryButton(
                text = stringResource(R.string.cow_breeding_add),
                onClick = actions.onOpenAddBreeding,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (state.breedingEvents.isEmpty()) {
        item(key = "breeding_empty") {
            EmptyState(
                title = stringResource(R.string.cow_breeding_empty_title),
                message = stringResource(R.string.cow_breeding_empty_message),
                ctaText = stringResource(R.string.cow_breeding_add),
                onCtaClick = actions.onOpenAddBreeding
            )
        }
    } else {
        items(state.breedingEvents.sortedByDescending { it.date }, key = { "breed_${it.id}" }) { ev ->
            val cow = state.animals.firstOrNull { it.id == ev.animalId }
            FarmCard(onClick = { actions.onAnimalClick(ev.animalId) }) {
                Text(
                    text = "${cow?.tag ?: ev.animalId} · ${ev.type.name.replace("_", " ")}",
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Text(
                    text = CowFormatters.formatFullDate(ev.date) +
                        ev.bullOrSemenId?.let { " · $it" }.orEmpty() +
                        ev.result?.let { " · $it" }.orEmpty(),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                ev.expectedCalvingDate?.let { due ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.cow_breeding_expected_calving,
                            CowFormatters.formatFullDate(due)
                        ),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.gain
                    )
                }
            }
        }
    }
}

private fun LazyListScope.cowHealthItems(state: CowHubUiState, actions: CowHubActions) {
    item(key = "health_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.cow_health_add),
                onClick = actions.onOpenAddHealth,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.cow_health_disclaimer),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
    if (state.healthEvents.isEmpty()) {
        item(key = "health_empty") {
            EmptyState(
                title = stringResource(R.string.cow_health_empty_title),
                message = stringResource(R.string.cow_health_empty_message),
                ctaText = stringResource(R.string.cow_health_add),
                onCtaClick = actions.onOpenAddHealth
            )
        }
    } else {
        items(state.healthEvents.sortedByDescending { it.date }, key = { "health_${it.id}" }) { ev ->
            val cow = state.animals.firstOrNull { it.id == ev.animalId }
            val milkSafe = state.activeMilkWithdrawals[ev.animalId]
            val meatSafe = state.activeMeatWithdrawals[ev.animalId]
            FarmCard(onClick = { actions.onAnimalClick(ev.animalId) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${cow?.tag ?: ev.animalId} · ${ev.name}",
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    ev.costMinor?.let { cost ->
                        Text(
                            text = MoneyFormatter.format(cost, state.currencyCode),
                            style = FarmTheme.typography.numericBody,
                            color = FarmTheme.colors.loss
                        )
                    }
                }
                Text(
                    text = "${stringResource(CowFormatters.healthTypeLabelRes(ev.type))} · " +
                        CowFormatters.formatFullDate(ev.date) +
                        ev.dose?.let { " · $it" }.orEmpty(),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                if (milkSafe != null) {
                    Text(
                        text = stringResource(
                            R.string.cow_health_milk_safe_from,
                            CowFormatters.formatFullDate(milkSafe)
                        ),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.warn
                    )
                }
                if (meatSafe != null) {
                    Text(
                        text = stringResource(
                            R.string.cow_health_meat_safe_from,
                            CowFormatters.formatFullDate(meatSafe)
                        ),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.warn
                    )
                }
            }
        }
    }
}

private fun LazyListScope.cowFeedItems(state: CowHubUiState, actions: CowHubActions) {
    item(key = "feed_header") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    label = stringResource(R.string.cow_feed_cost_per_day),
                    value = state.feedCostPerDayMinor?.let { MoneyFormatter.format(it, state.currencyCode) }
                        ?: MoneyFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.cow_milk_feed_cost_litre),
                    value = state.feedCostPerLitreMinor?.let { MoneyFormatter.format(it, state.currencyCode) }
                        ?: MoneyFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.cow_feed_beef_fcr),
                    value = state.beefFeedPerKgGain?.let { String.format(Locale.US, "%.2f", it) }
                        ?: MoneyFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
            }
            PrimaryButton(
                text = stringResource(R.string.cow_feed_add),
                onClick = actions.onOpenAddFeed,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (state.feedLogs.isEmpty()) {
        item(key = "feed_empty") {
            EmptyState(
                title = stringResource(R.string.cow_feed_empty_title),
                message = stringResource(R.string.cow_feed_empty_message),
                ctaText = stringResource(R.string.cow_feed_add),
                onCtaClick = actions.onOpenAddFeed
            )
        }
    } else {
        items(state.feedLogs.sortedByDescending { it.date }, key = { "feed_${it.id}" }) { log ->
            FarmCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(log.feedName, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                        Text(
                            text = "${CowFormatters.formatFullDate(log.date)} · " +
                                "${String.format(Locale.US, "%.1f", log.qtyKg)} kg",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = MoneyFormatter.format(log.costMinor, state.currencyCode),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

private fun LazyListScope.cowMoneyItems(state: CowHubUiState, actions: CowHubActions) {
    val pnl = state.projectPnl
    item(key = "cow_money_pnl") {
        FarmCard {
            Text(
                text = stringResource(R.string.pnl_statement_title),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Spacer(modifier = Modifier.height(6.dp))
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
        item(key = "cow_money_trend") {
            val labels = state.monthlyTrend.map { it.yearMonth.takeLast(5) }
            val incomeVals = state.monthlyTrend.map { MoneyFormatter.toMajorDouble(it.incomeMinor, state.currencyCode) }
            val costVals = state.monthlyTrend.map { MoneyFormatter.toMajorDouble(it.costMinor, state.currencyCode) }
            val rows = state.monthlyTrend.map {
                ChartTableRow(
                    label = it.yearMonth,
                    primaryValue = MoneyFormatter.format(it.incomeMinor, state.currencyCode),
                    secondaryValue = MoneyFormatter.format(it.costMinor, state.currencyCode)
                )
            }
            ChartCard(
                title = stringResource(R.string.pnl_monthly_trend),
                selectedPeriod = ChartPeriod.Y1,
                onPeriodSelected = {},
                onViewAsTableClick = { actions.onOpenMoneyTable(rows) },
                periods = listOf(ChartPeriod.Y1),
                insight = stringResource(R.string.pnl_monthly_insight)
            ) {
                PairedColumnChart(labels = labels, primarySeries = incomeVals, secondarySeries = costVals)
            }
        }
    }
    if (state.costBreakdown.isNotEmpty()) {
        item(key = "cow_money_breakdown") {
            FarmCard {
                Text(
                    text = stringResource(R.string.pnl_cost_breakdown),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, MoneyFormatter.format(it.totalMinor, state.currencyCode))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent
                )
            }
        }
    }
    items(state.projectEntries.take(20), key = { "ledger_${it.id}" }) { entry ->
        val isIncome = entry.kind == LedgerKind.INCOME
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(entry.category, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                    Text(
                        text = CowFormatters.formatFullDate(entry.date) + entry.note?.let { " · $it" }.orEmpty(),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    text = MoneyFormatter.format(
                        if (isIncome) entry.amountMinor else -entry.amountMinor,
                        state.currencyCode,
                        showSign = true
                    ),
                    style = FarmTheme.typography.numericBody,
                    color = if (isIncome) FarmTheme.colors.gain else FarmTheme.colors.loss
                )
            }
        }
    }
}

private fun LazyListScope.cowInsightsItems(state: CowHubUiState) {
    item(key = "cow_insights_card") {
        FarmCard {
            Text(
                text = stringResource(R.string.cow_insights_adg_ranking),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Text(
                text = stringResource(R.string.cow_insights_summary),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            val ranked = state.adgRanking.filter { it.adgKgPerDay != null }.take(10)
            if (ranked.isEmpty()) {
                Text(
                    text = stringResource(R.string.animal_compare_need_two),
                    style = FarmTheme.typography.body,
                    color = FarmTheme.colors.inkMuted
                )
            } else {
                HorizontalBreakdownBars(
                    items = ranked.map { rank ->
                        val grams = ((rank.adgKgPerDay ?: 0.0).coerceAtLeast(0.0) * 1000.0).toLong()
                        val label = rank.animal.let { "${it.tag}${it.name?.let { n -> " · $n" }.orEmpty()}" }
                        val valueStr = String.format(Locale.US, "%.2f kg/d", rank.adgKgPerDay)
                        Triple(label, grams, valueStr)
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent
                )
            }
        }
    }
}

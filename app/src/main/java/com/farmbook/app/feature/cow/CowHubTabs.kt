package com.farmbook.app.feature.cow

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.formatMonthShort
import com.farmbook.app.core.common.format.formatSignedWeightDelta
import com.farmbook.app.core.common.format.poishaToDisplayMajor
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FilterDropdownPill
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
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.resolveBreedLabel
import java.time.LocalDate
import java.time.YearMonth

data class CowHubActions(
    val onAnimalClick: (String) -> Unit,
    val onOpenAddAnimal: () -> Unit,
    val onOpenWeighGroup: () -> Unit,
    val onOpenLogMilk: () -> Unit,
    val onOpenAddBreeding: () -> Unit,
    val onOpenAddHealth: () -> Unit,
    val onOpenAddFeed: () -> Unit,
    val onUpdateFilters: (String, AnimalMode?, HerdSortOption) -> Unit,
    val onUpdateStatusFilter: (AnimalStatus?) -> Unit = {},
    val onMilkPeriodSelected: (ChartPeriod) -> Unit,
    val onOpenMilkTable: (List<ChartTableRow>) -> Unit,
    val onOpenMoneyTable: (List<ChartTableRow>) -> Unit,
    val onOpenRoutines: () -> Unit = {},
    val onEditTargetCurve: (TargetCurve) -> Unit = {}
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
        "insights" -> cowInsightsItems(state, actions)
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

private enum class HerdPickerSheet { MODE, SORT, STATUS }

@Composable
private fun HerdControlsCard(state: CowHubUiState, actions: CowHubActions) {
    var activeSheet by remember { mutableStateOf<HerdPickerSheet?>(null) }
    val modeLabel = state.modeFilter?.let { stringResource(it.labelRes()) }
        ?: stringResource(R.string.cow_filter_all)
    val sortLabel = when (state.sortOption) {
        HerdSortOption.TAG -> stringResource(R.string.cow_sort_tag)
        HerdSortOption.ADG -> stringResource(R.string.cow_sort_adg)
        HerdSortOption.LAST_WEIGHED -> stringResource(R.string.cow_sort_last_weighed)
    }
    val statusLabel = state.statusFilter?.let { stringResource(it.labelRes()) }
        ?: stringResource(R.string.cow_filter_all)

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
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cow_herd_filter_pills"),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            item(key = "mode_pill") {
                FilterDropdownPill(
                    label = stringResource(R.string.cow_filter_mode_fmt, modeLabel),
                    active = state.modeFilter != null,
                    onClick = { activeSheet = HerdPickerSheet.MODE }
                )
            }
            item(key = "sort_pill") {
                FilterDropdownPill(
                    label = stringResource(R.string.cow_sort_fmt, sortLabel),
                    active = state.sortOption != HerdSortOption.TAG,
                    onClick = { activeSheet = HerdPickerSheet.SORT }
                )
            }
            item(key = "status_pill") {
                FilterDropdownPill(
                    label = stringResource(R.string.cow_filter_status_fmt, statusLabel),
                    active = state.statusFilter != AnimalStatus.ACTIVE,
                    onClick = { activeSheet = HerdPickerSheet.STATUS }
                )
            }
        }
    }

    when (activeSheet) {
        HerdPickerSheet.MODE -> {
            val options = listOf(
                ChoiceOption<AnimalMode?>(value = null, title = stringResource(R.string.cow_filter_all))
            ) + AnimalMode.entries.map { mode ->
                ChoiceOption<AnimalMode?>(value = mode, title = stringResource(mode.labelRes()))
            }
            ChoiceSheet(
                title = stringResource(R.string.cow_select_mode_title),
                options = options,
                selectedValue = state.modeFilter,
                onSelect = { picked ->
                    actions.onUpdateFilters(state.searchQuery, picked, state.sortOption)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null }
            )
        }

        HerdPickerSheet.SORT -> {
            val options = listOf(
                ChoiceOption(HerdSortOption.TAG, stringResource(R.string.cow_sort_tag)),
                ChoiceOption(HerdSortOption.ADG, stringResource(R.string.cow_sort_adg)),
                ChoiceOption(HerdSortOption.LAST_WEIGHED, stringResource(R.string.cow_sort_last_weighed))
            )
            ChoiceSheet(
                title = stringResource(R.string.cow_select_sort_title),
                options = options,
                selectedValue = state.sortOption,
                onSelect = { picked ->
                    actions.onUpdateFilters(state.searchQuery, state.modeFilter, picked)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null }
            )
        }

        HerdPickerSheet.STATUS -> {
            val options = listOf(
                ChoiceOption<AnimalStatus?>(value = null, title = stringResource(R.string.cow_filter_all))
            ) + AnimalStatus.entries.map { st ->
                ChoiceOption<AnimalStatus?>(value = st, title = stringResource(st.labelRes()))
            }
            ChoiceSheet(
                title = stringResource(R.string.cow_select_status_title),
                options = options,
                selectedValue = state.statusFilter,
                onSelect = { picked ->
                    actions.onUpdateStatusFilter(picked)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null }
            )
        }

        null -> Unit
    }
}

@Composable
private fun AnimalHerdCard(row: AnimalSummaryRow, weightUnit: WeightUnit, onClick: () -> Unit) {
    val cfg = FarmTheme.formatConfig
    val animal = row.animal
    val title = if (!animal.name.isNullOrBlank()) "${animal.tag} · ${animal.name}" else animal.tag
    val ageMonths = CowFormulas.animalAgeMonths(animal.dob)
    val modeLabel = stringResource(animal.mode.labelRes())
    val breedText = resolveBreedLabel(animal.breed)
    val subtitle = buildString {
        append(breedText)
        if (ageMonths != null) {
            append(" · ")
            append(stringResource(R.string.cow_age_months, AppFormatter.formatNumber(ageMonths, 0, cfg)))
        }
        append(" · ")
        append(modeLabel)
    }
    val metric = row.latestWeight?.let { AppFormatter.formatWeight(it.weightKg, weightUnit, cfg) }
        ?: AppFormatter.EM_DASH
    val deltaText = formatSignedWeightDelta(row.deltaKg, weightUnit, cfg)
    val deltaDir = when {
        row.deltaKg == null -> DeltaDirection.NEUTRAL
        row.deltaKg >= 0.0 -> DeltaDirection.GAIN
        else -> DeltaDirection.LOSS
    }
    val dueChip = when {
        row.daysSinceLastWeighing == null -> stringResource(R.string.cow_never_weighed_chip)

        row.isOverdueWeighing -> stringResource(
            R.string.cow_overdue_chip,
            AppFormatter.formatNumber(row.daysSinceLastWeighing, 0, cfg)
        )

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
        vitalReadings = buildAnimalVitals(row, cfg),
        onClick = onClick
    )
}

@Composable
private fun buildAnimalVitals(row: AnimalSummaryRow, cfg: FormatConfig): List<VitalReading> = buildList {
    row.adgKgPerDay?.let { adg ->
        val st = if (adg >= 0.4) VitalStatus.OK else VitalStatus.WARN
        add(
            VitalReading(
                label = stringResource(R.string.cow_adg_title),
                value = stringResource(R.string.cow_adg_format, AppFormatter.formatNumber(adg, 2, cfg)),
                status = st
            )
        )
    }
    row.latestWeight?.bcs?.let { bcs ->
        val st = if (bcs in 2.5..4.0) VitalStatus.OK else VitalStatus.WARN
        add(
            VitalReading(
                label = stringResource(R.string.animal_compare_bcs),
                value = AppFormatter.formatNumber(bcs, 1, cfg),
                status = st
            )
        )
    }
}

private fun LazyListScope.cowMilkItems(state: CowHubUiState, milkPeriod: ChartPeriod, actions: CowHubActions) {
    cowMilkSummarySection(state, actions)
    cowMilkChartSection(state, milkPeriod, actions)
    cowMilkHistorySection(state, actions)
}

private fun LazyListScope.cowMilkSummarySection(state: CowHubUiState, actions: CowHubActions) {
    item(key = "milk_kpis") {
        val cfg = FarmTheme.formatConfig
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    label = stringResource(R.string.cow_milk_today_total),
                    value = stringResource(
                        R.string.cow_milk_litre_fmt,
                        AppFormatter.formatNumber(state.todayMilkLitres, 1, cfg)
                    ),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.cow_milk_feed_cost_litre),
                    value = AppFormatter.formatMoney(state.feedCostPerLitreMinor, cfg),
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
                            AppFormatter.formatDate(safeDate, cfg, DateStyle.MEDIUM)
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
        val cfg = FarmTheme.formatConfig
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
        val labels = series.map { AppFormatter.formatDate(it.date, cfg, DateStyle.SHORT) }
        val values = series.map { it.totalLitres }
        val tableRows = series.reversed().map {
            ChartTableRow(
                label = AppFormatter.formatDate(it.date, cfg, DateStyle.MEDIUM),
                primaryValue = stringResource(
                    R.string.cow_milk_litre_fmt,
                    AppFormatter.formatNumber(it.totalLitres, 1, cfg)
                )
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
            val cfg = FarmTheme.formatConfig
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
                            text = "${AppFormatter.formatDate(record.date, cfg, DateStyle.MEDIUM)} · " +
                                "${stringResource(
                                    R.string.cow_milk_am_short,
                                    AppFormatter.formatNumber(record.amLitres, 1, cfg)
                                )} · " +
                                stringResource(
                                    R.string.cow_milk_pm_short,
                                    AppFormatter.formatNumber(record.pmLitres, 1, cfg)
                                ),
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.cow_milk_litre_fmt,
                            AppFormatter.formatNumber(record.totalLitres, 1, cfg)
                        ),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.cowBreedingItems(state: CowHubUiState, actions: CowHubActions) {
    item(key = "breeding_board") {
        val cfg = FarmTheme.formatConfig
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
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
                            text = stringResource(stage.labelRes()),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.inkMuted
                        )
                        Text(
                            text = AppFormatter.formatNumber(count, 0, cfg),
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
            val cfg = FarmTheme.formatConfig
            val cow = state.animals.firstOrNull { it.id == ev.animalId }
            FarmCard(onClick = { actions.onAnimalClick(ev.animalId) }) {
                Text(
                    text = "${cow?.tag ?: ev.animalId} · ${stringResource(ev.type.labelRes())}",
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Text(
                    text = AppFormatter.formatDate(ev.date, cfg, DateStyle.MEDIUM) +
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
                            AppFormatter.formatDate(due, cfg, DateStyle.MEDIUM)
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
            SecondaryButton(
                text = stringResource(R.string.routine_hub_btn),
                onClick = actions.onOpenRoutines,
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
            val cfg = FarmTheme.formatConfig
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
                            text = AppFormatter.formatMoney(cost, cfg),
                            style = FarmTheme.typography.numericBody,
                            color = FarmTheme.colors.loss
                        )
                    }
                }
                Text(
                    text = "${stringResource(ev.type.labelRes())} · " +
                        AppFormatter.formatDate(ev.date, cfg, DateStyle.MEDIUM) +
                        ev.dose?.let { " · $it" }.orEmpty(),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                if (milkSafe != null) {
                    Text(
                        text = stringResource(
                            R.string.cow_health_milk_safe_from,
                            AppFormatter.formatDate(milkSafe, cfg, DateStyle.MEDIUM)
                        ),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.warn
                    )
                }
                if (meatSafe != null) {
                    Text(
                        text = stringResource(
                            R.string.cow_health_meat_safe_from,
                            AppFormatter.formatDate(meatSafe, cfg, DateStyle.MEDIUM)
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
        val cfg = FarmTheme.formatConfig
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    label = stringResource(R.string.cow_feed_cost_per_day),
                    value = AppFormatter.formatMoney(state.feedCostPerDayMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.cow_milk_feed_cost_litre),
                    value = AppFormatter.formatMoney(state.feedCostPerLitreMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.cow_feed_beef_fcr),
                    value = AppFormatter.formatNumber(state.beefFeedPerKgGain, 2, cfg),
                    modifier = Modifier.weight(1f)
                )
            }
            PrimaryButton(
                text = stringResource(R.string.cow_feed_add),
                onClick = actions.onOpenAddFeed,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryButton(
                text = stringResource(R.string.routine_hub_btn),
                onClick = actions.onOpenRoutines,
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
            val cfg = FarmTheme.formatConfig
            FarmCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(log.feedName, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                        Text(
                            text = "${AppFormatter.formatDate(log.date, cfg, DateStyle.MEDIUM)} · ${
                                AppFormatter.formatWeight(log.qtyKg, WeightUnit.KG, cfg)
                            }",
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                    Text(
                        text = AppFormatter.formatMoney(log.costMinor, cfg),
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
        val cfg = FarmTheme.formatConfig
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
        item(key = "cow_money_trend") {
            val cfg = FarmTheme.formatConfig
            val labels = state.monthlyTrend.map { formatMonthShort(YearMonth.parse(it.yearMonth), cfg) }
            val incomeVals = state.monthlyTrend.map { poishaToDisplayMajor(it.incomeMinor, cfg) }
            val costVals = state.monthlyTrend.map { poishaToDisplayMajor(it.costMinor, cfg) }
            val rows = state.monthlyTrend.map {
                ChartTableRow(
                    label = formatMonthShort(YearMonth.parse(it.yearMonth), cfg),
                    primaryValue = AppFormatter.formatMoney(it.incomeMinor, cfg),
                    secondaryValue = AppFormatter.formatMoney(it.costMinor, cfg)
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
            val cfg = FarmTheme.formatConfig
            FarmCard {
                Text(
                    text = stringResource(R.string.pnl_cost_breakdown),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalBreakdownBars(
                    items = state.costBreakdown.map {
                        Triple(it.category, it.totalMinor, AppFormatter.formatMoney(it.totalMinor, cfg))
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent
                )
            }
        }
    }
    items(state.projectEntries.take(20), key = { "ledger_${it.id}" }) { entry ->
        val cfg = FarmTheme.formatConfig
        val isIncome = entry.kind == LedgerKind.INCOME
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(entry.category, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                    Text(
                        text = AppFormatter.formatDate(entry.date, cfg, DateStyle.MEDIUM) +
                            entry.note?.let { " · $it" }.orEmpty(),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    text = AppFormatter.formatMoney(
                        if (isIncome) entry.amountMinor else -entry.amountMinor,
                        cfg,
                        showSign = true
                    ),
                    style = FarmTheme.typography.numericBody,
                    color = if (isIncome) FarmTheme.colors.gain else FarmTheme.colors.loss
                )
            }
        }
    }
}

private fun LazyListScope.cowInsightsItems(state: CowHubUiState, actions: CowHubActions) {
    item(key = "cow_insights_unit_econ") {
        CowUnitEconomicsCard(unitEcon = state.unitEconomics, cfg = FarmTheme.formatConfig)
    }

    item(key = "cow_insights_animal_pnl") {
        CowAnimalPnlCard(
            profits = state.animalProfits,
            cfg = FarmTheme.formatConfig,
            onAnimalClick = actions.onAnimalClick
        )
    }

    item(key = "cow_insights_card") {
        val cfg = FarmTheme.formatConfig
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
                        val valueStr = stringResource(
                            R.string.cow_adg_format,
                            AppFormatter.formatNumber(rank.adgKgPerDay, 2, cfg)
                        )
                        Triple(label, grams, valueStr)
                    },
                    barColor = FarmTheme.projectAccent(ProjectModuleType.COW).accent
                )
            }
        }
    }

    item(key = "cow_insights_target_curves_header") {
        Text(
            text = stringResource(R.string.cow_target_curves_section),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
    }

    items(state.targetCurves, key = { "cow_curve_${it.breedOrMode}_${it.ageMonths}" }) { curve ->
        val cfg = FarmTheme.formatConfig
        val modeLabel = if (curve.breedOrMode.equals("BEEF", ignoreCase = true)) {
            stringResource(AnimalMode.BEEF.labelRes())
        } else {
            stringResource(AnimalMode.DAIRY.labelRes())
        }
        val ageStr = AppFormatter.formatNumber(curve.ageMonths, 0, cfg, southAsianGrouping = false)
        val weightStr = AppFormatter.formatWeight(curve.targetKg, state.weightUnit, cfg)
        FarmCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cow_target_curve_row_title_fmt, modeLabel, ageStr),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = "${stringResource(R.string.settings_standard_target_label)} $weightStr",
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                SecondaryButton(
                    text = stringResource(R.string.fx_rate_edit_cta),
                    onClick = { actions.onEditTargetCurve(curve) }
                )
            }
        }
    }
}

@Composable
private fun CowUnitEconomicsCard(unitEcon: com.farmbook.app.domain.model.CowUnitEconomicsSummary, cfg: FormatConfig) {
    FarmCard {
        Text(
            text = stringResource(R.string.cow_insights_unit_econ_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            KpiTile(
                label = stringResource(R.string.cow_milk_feed_cost_litre),
                value = AppFormatter.formatMoney(unitEcon.feedCostPerLitreMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.cow_feed_cost_per_day),
                value = AppFormatter.formatMoney(unitEcon.feedCostPerDayMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.cow_feed_beef_fcr),
                value = AppFormatter.formatNumber(unitEcon.beefFeedPerKgGain, 2, cfg),
                modifier = Modifier.weight(1f)
            )
        }
        val margin = unitEcon.recent30dMilkMarginMinor
        if (margin != null) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stringResource(R.string.cow_insights_milk_sales_30d)}: ${
                            AppFormatter.formatMoney(unitEcon.recent30dMilkIncomeMinor, cfg)
                        }",
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = "${stringResource(R.string.cow_insights_feed_cost_30d)}: ${
                            AppFormatter.formatMoney(unitEcon.recent30dFeedCostMinor, cfg)
                        }",
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                val dir = when {
                    margin > 0L -> DeltaDirection.GAIN
                    margin < 0L -> DeltaDirection.LOSS
                    else -> DeltaDirection.NEUTRAL
                }
                DeltaPill(
                    text = AppFormatter.formatMoney(margin, cfg, showSign = true),
                    direction = dir,
                    caption = stringResource(R.string.cow_insights_milk_margin_30d)
                )
            }
        }
    }
}

@Composable
private fun CowAnimalPnlCard(
    profits: List<com.farmbook.app.domain.model.AnimalProfitSummary>,
    cfg: FormatConfig,
    onAnimalClick: (String) -> Unit
) {
    FarmCard {
        Text(
            text = stringResource(R.string.cow_insights_animal_pnl_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Text(
            text = stringResource(R.string.cow_insights_animal_pnl_hint),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        if (profits.isEmpty()) {
            Text(
                text = stringResource(R.string.cow_insights_animal_pnl_empty),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                profits.take(8).forEach { row ->
                    val label = row.animal.let { "${it.tag}${it.name?.let { n -> " · $n" }.orEmpty()}" }
                    val dir = when {
                        row.netMinor > 0L -> DeltaDirection.GAIN
                        row.netMinor < 0L -> DeltaDirection.LOSS
                        else -> DeltaDirection.NEUTRAL
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAnimalClick(row.animal.id) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = FarmTheme.typography.label, color = FarmTheme.colors.ink)
                            Text(
                                text = stringResource(
                                    R.string.cow_animal_cost_summary_fmt,
                                    AppFormatter.formatMoney(row.incomeMinor, cfg),
                                    AppFormatter.formatMoney(row.costMinor, cfg)
                                ),
                                style = FarmTheme.typography.numericLabel,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                        DeltaPill(
                            text = AppFormatter.formatMoney(row.netMinor, cfg, showSign = true),
                            direction = dir
                        )
                    }
                }
            }
        }
    }
}

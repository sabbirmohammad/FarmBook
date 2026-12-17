package com.farmbook.app.feature.cow

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.showUndoSnackbar
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CowFormulas
import com.farmbook.app.domain.formulas.WeightComparison
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.WeightMethod
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private enum class AnimalDetailSheet {
    NONE,
    WEIGHT,
    MILK,
    BREEDING,
    HEALTH,
    EXPENSE,
    WEIGHT_TABLE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalDetailRoute(
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onNavigateToAnimal: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AnimalDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableStateOf(ChartPeriod.ALL) }
    var activeSheet by remember { mutableStateOf(AnimalDetailSheet.NONE) }

    val weightSavedMsg = stringResource(R.string.cow_weight_saved)
    val weightDeletedMsg = stringResource(R.string.cow_weight_deleted)
    val undoLabel = stringResource(R.string.action_undo)
    val milkSavedMsg = stringResource(R.string.cow_milk_saved_batch)

    val animal = state.animal
    if (state.isLoading) {
        Box(
            modifier = modifier.fillMaxSize().background(FarmTheme.colors.bg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = FarmTheme.colors.brand)
        }
        return
    }
    if (animal == null) {
        EmptyState(
            title = stringResource(R.string.cow_herd_empty_title),
            message = stringResource(R.string.cow_herd_empty_message),
            ctaText = stringResource(R.string.action_back),
            onCtaClick = onBackClick
        )
        return
    }

    val cowAccent = FarmTheme.projectAccent(ProjectModuleType.COW)
    val tabs = listOf(
        R.string.animal_tab_growth,
        R.string.project_tab_milk,
        R.string.project_tab_breeding,
        R.string.project_tab_health,
        R.string.animal_tab_family,
        R.string.animal_tab_notes
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        topBar = {
            Column(modifier = Modifier.background(cowAccent.accentSoft)) {
                TopAppBar(
                    title = {
                        Text(animal.tag, style = FarmTheme.typography.screenTitle, color = FarmTheme.colors.ink)
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = FarmTheme.colors.ink
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cowAccent.accentSoft)
                )
                AnimalHeroBanner(
                    animal = animal,
                    dam = state.dam,
                    sire = state.sire,
                    onNavigateToAnimal = onNavigateToAnimal
                )
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = cowAccent.accentSoft,
                    contentColor = cowAccent.accent,
                    edgePadding = FarmTheme.spacing.screenPadding
                ) {
                    tabs.forEachIndexed { index, labelRes ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(stringResource(labelRes), style = FarmTheme.typography.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("animal_detail_list"),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            item(key = "quick_actions") {
                AnimalQuickActionRow(
                    onRecordWeight = { activeSheet = AnimalDetailSheet.WEIGHT },
                    onLogMilk = { activeSheet = AnimalDetailSheet.MILK },
                    onAddEvent = {
                        activeSheet = if (selectedTab == 2) AnimalDetailSheet.BREEDING else AnimalDetailSheet.HEALTH
                    },
                    onAddExpense = { activeSheet = AnimalDetailSheet.EXPENSE }
                )
            }
            when (selectedTab) {
                0 -> growthTabItems(
                    state = state,
                    animal = animal,
                    period = period,
                    onPeriodSelected = { period = it },
                    onOpenTable = { activeSheet = AnimalDetailSheet.WEIGHT_TABLE },
                    onSelectComparison = viewModel::selectComparisonRecords,
                    onDeleteWeight = { weightId ->
                        viewModel.deleteWeight(weightId)
                        scope.launch {
                            snackbarHostState.showUndoSnackbar(weightDeletedMsg, undoLabel) {
                                viewModel.restoreWeight(weightId)
                            }
                        }
                    }
                )

                1 -> milkTabItems(state = state, onOpenMilkSheet = { activeSheet = AnimalDetailSheet.MILK })

                2 -> breedingTabItems(state = state, onOpenBreeding = { activeSheet = AnimalDetailSheet.BREEDING })

                3 -> healthTabItems(state = state, onOpenHealth = { activeSheet = AnimalDetailSheet.HEALTH })

                4 -> familyTabItems(state = state, onNavigateToAnimal = onNavigateToAnimal)

                else -> notesTabItems(state = state, animal = animal, onAttachPhoto = viewModel::attachPhoto)
            }
        }
    }

    AnimalDetailSheetsHost(
        activeSheet = activeSheet,
        state = state,
        animal = animal,
        period = period,
        onDismiss = { activeSheet = AnimalDetailSheet.NONE },
        onSaveWeight = { weight, dualKg ->
            viewModel.saveWeight(weight, dualKg)
            scope.launch { snackbarHostState.showSnackbar(weightSavedMsg) }
        },
        onSaveMilk = { am, pm ->
            viewModel.saveMilkRecord(am, pm)
            scope.launch { snackbarHostState.showSnackbar(milkSavedMsg) }
        },
        onSaveBreeding = { ev, calfTag, calfName, calfSex ->
            viewModel.saveHealthOrBreeding(
                breedingEvent = ev,
                calfTag = calfTag,
                calfName = calfName,
                calfSex = calfSex
            )
        },
        onSaveHealth = { ev -> viewModel.saveHealthOrBreeding(healthEvent = ev) },
        onSaveExpense = viewModel::saveAnimalExpense
    )
}

@Composable
private fun AnimalHeroBanner(animal: Animal, dam: Animal?, sire: Animal?, onNavigateToAnimal: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FarmTheme.spacing.screenPadding, vertical = FarmTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(FarmTheme.colors.surface),
            contentAlignment = Alignment.Center
        ) {
            if (!animal.photoUri.isNullOrBlank()) {
                AsyncImage(
                    model = animal.photoUri,
                    contentDescription = animal.tag,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(CircleShape)
                )
            } else {
                ProjectGlyph(type = ProjectModuleType.COW, size = 28.dp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = animal.name ?: animal.tag,
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            val age = CowFormulas.animalAgeMonths(animal.dob)?.let { stringResource(R.string.cow_age_months, it) }
            val meta = listOfNotNull(
                animal.breed,
                age,
                stringResource(CowFormatters.sexLabelRes(animal.sex)),
                stringResource(CowFormatters.modeLabelRes(animal.mode)),
                stringResource(CowFormatters.statusLabelRes(animal.status))
            ).joinToString(" · ")
            Text(text = meta, style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
            if (dam != null || sire != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    dam?.let { parent ->
                        FilterChip(
                            selected = false,
                            onClick = { onNavigateToAnimal(parent.id) },
                            label = { Text(stringResource(R.string.cow_dam_chip, parent.tag)) }
                        )
                    }
                    sire?.let { parent ->
                        FilterChip(
                            selected = false,
                            onClick = { onNavigateToAnimal(parent.id) },
                            label = { Text(stringResource(R.string.cow_sire_chip, parent.tag)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimalQuickActionRow(
    onRecordWeight: () -> Unit,
    onLogMilk: () -> Unit,
    onAddEvent: () -> Unit,
    onAddExpense: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        PrimaryButton(text = stringResource(R.string.qa_record_weight), onClick = onRecordWeight)
        SecondaryButton(text = stringResource(R.string.qa_log_milk), onClick = onLogMilk)
        SecondaryButton(text = stringResource(R.string.animal_action_add_event), onClick = onAddEvent)
        SecondaryButton(text = stringResource(R.string.animal_action_add_expense), onClick = onAddExpense)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.growthTabItems(
    state: AnimalDetailUiState,
    animal: Animal,
    period: ChartPeriod,
    onPeriodSelected: (ChartPeriod) -> Unit,
    onOpenTable: () -> Unit,
    onSelectComparison: (String, String) -> Unit,
    onDeleteWeight: (String) -> Unit
) {
    item(key = "growth_hero_kpi") {
        GrowthSummaryCard(state = state)
    }
    if (state.weights.isEmpty()) {
        item(key = "growth_empty") {
            EmptyState(
                title = stringResource(R.string.gallery_empty_title),
                message = stringResource(R.string.gallery_empty_message),
                ctaText = stringResource(R.string.qa_record_weight),
                onCtaClick = {}
            )
        }
    } else {
        item(key = "growth_chart") {
            val filtered = filterWeightsForPeriod(state.weights, period)
            val insight = buildGrowthInsight(state, animal)
            ChartCard(
                title = stringResource(R.string.animal_growth_chart_title),
                selectedPeriod = period,
                onPeriodSelected = onPeriodSelected,
                onViewAsTableClick = onOpenTable,
                insight = insight
            ) {
                CattleGrowthChart(
                    animal = animal,
                    weights = filtered,
                    targetCurves = state.targetCurves,
                    projectedTargetDate = state.projectedTargetDate,
                    weightUnit = state.weightUnit
                )
            }
        }
        item(key = "growth_compare") {
            CompareTwoRecordsCard(
                weights = state.weights,
                selectedFirstId = state.compareFirstId,
                selectedSecondId = state.compareSecondId,
                comparison = state.comparison,
                weightUnit = state.weightUnit,
                lengthUnit = state.lengthUnit,
                onSelectPair = onSelectComparison
            )
        }
        item(key = "growth_pnl") {
            val profit = state.unitProfit
            FarmCard {
                Text(
                    stringResource(R.string.animal_profit_summary),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    KpiTile(
                        label = stringResource(R.string.today_income_label),
                        value = MoneyFormatter.format(profit?.incomeMinor, state.currencyCode),
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.today_cost_label),
                        value = MoneyFormatter.format(profit?.costMinor, state.currencyCode),
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.pnl_net_profit),
                        value = MoneyFormatter.format(profit?.netMinor, state.currencyCode),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item(key = "growth_history_header") {
            Text(
                text = stringResource(R.string.animal_weight_history),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
        }
        items(state.weights.sortedByDescending { it.date }, key = { "wt_${it.id}" }) { record ->
            WeightHistoryRow(
                record = record,
                weightUnit = state.weightUnit,
                lengthUnit = state.lengthUnit,
                onDelete = { onDeleteWeight(record.id) }
            )
        }
    }
}

@Composable
private fun GrowthSummaryCard(state: AnimalDetailUiState) {
    val latest = state.latestTwo.latest
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.animal_latest_weight),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                Text(
                    text = CowFormatters.formatWeight(latest?.weightKg, state.weightUnit),
                    style = FarmTheme.typography.heroNumber,
                    color = FarmTheme.colors.ink
                )
                val lastDays = state.daysSinceLastWeighing
                Text(
                    text = if (lastDays != null) {
                        stringResource(R.string.animal_days_since, stringResource(R.string.cow_days_ago, lastDays))
                    } else {
                        MoneyFormatter.EM_DASH
                    },
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val delta = CowFormatters.formatSignedWeightDelta(state.latestTwo.deltaKg, state.weightUnit)
                if (delta != null) {
                    DeltaPill(
                        text = delta,
                        direction = if ((state.latestTwo.deltaKg ?: 0.0) >= 0.0) {
                            DeltaDirection.GAIN
                        } else {
                            DeltaDirection.LOSS
                        }
                    )
                }
                Text(
                    text = state.latestTwo.adgKgPerDay?.let { String.format(Locale.US, "ADG %.2f kg/d", it) }
                        ?: "ADG ${MoneyFormatter.EM_DASH}",
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

@Composable
private fun buildGrowthInsight(state: AnimalDetailUiState, animal: Animal): String? {
    val parts = mutableListOf<String>()
    val projected = state.projectedTargetDate
    val targetKg = animal.targetWeightKg
    if (projected != null && targetKg != null) {
        parts += stringResource(
            R.string.animal_reaches_target,
            CowFormatters.formatWeight(targetKg, state.weightUnit),
            CowFormatters.formatFullDate(projected)
        )
    }
    val adg = state.latestTwo.adgKgPerDay
    val median = state.herdMedianAdg
    if (adg != null && median != null) {
        val diff = adg - median
        parts += if (diff >= 0.0) {
            stringResource(R.string.animal_herd_comparison_faster, diff, median)
        } else {
            stringResource(R.string.animal_herd_comparison_slower, abs(diff), median)
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
}

@Composable
private fun CompareTwoRecordsCard(
    weights: List<AnimalWeight>,
    selectedFirstId: String?,
    selectedSecondId: String?,
    comparison: WeightComparison?,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    onSelectPair: (String, String) -> Unit
) {
    FarmCard {
        Text(
            text = stringResource(R.string.animal_compare_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (weights.size < 2) {
            Text(
                text = stringResource(R.string.animal_compare_need_two),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
            return@FarmCard
        }
        val firstId = selectedFirstId ?: weights.first().id
        val secondId = selectedSecondId ?: weights.last().id
        RecordChipSelector(
            title = stringResource(R.string.animal_compare_a),
            weights = weights,
            selectedId = firstId,
            onSelect = { onSelectPair(it, secondId) }
        )
        RecordChipSelector(
            title = stringResource(R.string.animal_compare_b),
            weights = weights,
            selectedId = secondId,
            onSelect = { onSelectPair(firstId, it) }
        )
        if (comparison != null) {
            ComparisonResultRows(comparison, weightUnit, lengthUnit)
        }
    }
}

@Composable
private fun RecordChipSelector(
    title: String,
    weights: List<AnimalWeight>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    Text(title, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        weights.forEach { w ->
            FilterChip(
                selected = w.id == selectedId,
                onClick = { onSelect(w.id) },
                label = { Text(CowFormatters.formatShortDate(w.date)) }
            )
        }
    }
}

@Composable
private fun ComparisonResultRows(comparison: WeightComparison, weightUnit: WeightUnit, lengthUnit: LengthUnit) {
    Spacer(modifier = Modifier.height(8.dp))
    HorizontalDivider(color = FarmTheme.colors.line)
    Spacer(modifier = Modifier.height(6.dp))
    CompareRow(
        label = stringResource(R.string.animal_latest_weight),
        older = CowFormatters.formatWeight(comparison.older.weightKg, weightUnit),
        newer = CowFormatters.formatWeight(comparison.newer.weightKg, weightUnit),
        delta = CowFormatters.formatSignedWeightDelta(comparison.deltaKg, weightUnit)
            ?: MoneyFormatter.EM_DASH
    )
    CompareRow(
        label = stringResource(R.string.animal_compare_hg),
        older = CowFormatters.formatLength(comparison.older.heartGirthCm, lengthUnit),
        newer = CowFormatters.formatLength(comparison.newer.heartGirthCm, lengthUnit),
        delta = comparison.heartGirthDeltaCm?.let {
            String.format(Locale.US, "%+.1f %s", it, lengthUnit.symbol)
        } ?: MoneyFormatter.EM_DASH
    )
    CompareRow(
        label = stringResource(R.string.animal_compare_bl),
        older = CowFormatters.formatLength(comparison.older.bodyLengthCm, lengthUnit),
        newer = CowFormatters.formatLength(comparison.newer.bodyLengthCm, lengthUnit),
        delta = comparison.bodyLengthDeltaCm?.let {
            String.format(Locale.US, "%+.1f %s", it, lengthUnit.symbol)
        } ?: MoneyFormatter.EM_DASH
    )
    CompareRow(
        label = stringResource(R.string.animal_compare_bcs),
        older = comparison.older.bcs?.let { String.format(Locale.US, "%.1f", it) } ?: MoneyFormatter.EM_DASH,
        newer = comparison.newer.bcs?.let { String.format(Locale.US, "%.1f", it) } ?: MoneyFormatter.EM_DASH,
        delta = comparison.adgKgPerDay?.let { String.format(Locale.US, "%.2f kg/d", it) }
            ?: MoneyFormatter.EM_DASH
    )
}

@Composable
private fun CompareRow(label: String, older: String, newer: String, delta: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            older,
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.ink,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            newer,
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.ink,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            delta,
            style = FarmTheme.typography.numericLabel,
            color = FarmTheme.colors.gain,
            modifier = Modifier.weight(0.9f)
        )
    }
}

@Composable
private fun WeightHistoryRow(
    record: AnimalWeight,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    onDelete: () -> Unit
) {
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CowFormatters.formatWeight(record.weightKg, weightUnit),
                    style = FarmTheme.typography.kpi,
                    color = FarmTheme.colors.ink
                )
                val method = stringResource(
                    if (record.method == WeightMethod.TAPE) R.string.cow_method_tape else R.string.cow_method_scale
                )
                val dims = if (record.heartGirthCm != null && record.bodyLengthCm != null) {
                    " · HG ${CowFormatters.formatLength(record.heartGirthCm, lengthUnit)} · " +
                        "BL ${CowFormatters.formatLength(record.bodyLengthCm, lengthUnit)}"
                } else {
                    ""
                }
                Text(
                    text = "${CowFormatters.formatFullDate(record.date)} · $method$dims",
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.milkTabItems(
    state: AnimalDetailUiState,
    onOpenMilkSheet: () -> Unit
) {
    state.activeMilkSafeDate?.let { safeDate ->
        item(key = "milk_wd_banner") {
            FarmCard(containerColor = FarmTheme.colors.warnSoft, borderColor = FarmTheme.colors.warn) {
                Text(
                    text = stringResource(R.string.cow_milk_withdrawal_block, CowFormatters.formatFullDate(safeDate)),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.warn
                )
            }
        }
    }
    item(key = "milk_add_cta") {
        PrimaryButton(
            text = stringResource(R.string.qa_log_milk),
            onClick = onOpenMilkSheet,
            modifier = Modifier.fillMaxWidth()
        )
    }
    items(state.milkRecords, key = { "am_${it.id}" }) { rec ->
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        CowFormatters.formatFullDate(rec.date),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = "AM ${String.format(Locale.US, "%.1f L", rec.amLitres)} · " +
                            "PM ${String.format(Locale.US, "%.1f L", rec.pmLitres)}",
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    String.format(Locale.US, "%.1f L", rec.totalLitres),
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.ink
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.breedingTabItems(
    state: AnimalDetailUiState,
    onOpenBreeding: () -> Unit
) {
    item(key = "breed_add") {
        PrimaryButton(
            text = stringResource(R.string.cow_breeding_add),
            onClick = onOpenBreeding,
            modifier = Modifier.fillMaxWidth()
        )
    }
    items(state.breedingEvents, key = { "ab_${it.id}" }) { ev ->
        FarmCard {
            Text(
                ev.type.name.replace("_", " "),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Text(
                text = CowFormatters.formatFullDate(ev.date) + ev.bullOrSemenId?.let { " · $it" }.orEmpty(),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            ev.expectedCalvingDate?.let { due ->
                Text(
                    text = stringResource(R.string.cow_breeding_expected_calving, CowFormatters.formatFullDate(due)),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.gain
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.healthTabItems(
    state: AnimalDetailUiState,
    onOpenHealth: () -> Unit
) {
    item(key = "health_add") {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.cow_health_add),
                onClick = onOpenHealth,
                modifier = Modifier.fillMaxWidth()
            )
            state.activeMilkSafeDate?.let { safe ->
                Text(
                    text = stringResource(R.string.cow_health_milk_safe_from, CowFormatters.formatFullDate(safe)),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.warn
                )
            }
            state.activeMeatSafeDate?.let { safe ->
                Text(
                    text = stringResource(R.string.cow_health_meat_safe_from, CowFormatters.formatFullDate(safe)),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.warn
                )
            }
        }
    }
    items(state.healthEvents, key = { "ah_${it.id}" }) { ev ->
        FarmCard {
            Text(ev.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
            Text(
                text = "${stringResource(
                    CowFormatters.healthTypeLabelRes(ev.type)
                )} · ${CowFormatters.formatFullDate(ev.date)}",
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.familyTabItems(
    state: AnimalDetailUiState,
    onNavigateToAnimal: (String) -> Unit
) {
    item(key = "family_parents") {
        FarmCard {
            Text(
                stringResource(R.string.animal_family_dam),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            val dam = state.dam
            if (dam != null) {
                SecondaryButton(
                    text = "${dam.tag}${dam.name?.let {
                        " · $it"
                    }.orEmpty()}",
                    onClick = { onNavigateToAnimal(dam.id) }
                )
            } else {
                Text(
                    stringResource(R.string.animal_family_none),
                    style = FarmTheme.typography.body,
                    color = FarmTheme.colors.ink
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.animal_family_sire),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            val sire = state.sire
            if (sire != null) {
                SecondaryButton(
                    text = "${sire.tag}${sire.name?.let {
                        " · $it"
                    }.orEmpty()}",
                    onClick = { onNavigateToAnimal(sire.id) }
                )
            } else {
                Text(
                    stringResource(R.string.animal_family_none),
                    style = FarmTheme.typography.body,
                    color = FarmTheme.colors.ink
                )
            }
        }
    }
    item(key = "family_offspring_header") {
        Text(
            text = stringResource(R.string.animal_family_offspring, state.offspring.size),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
    }
    items(state.offspring, key = { "calf_${it.id}" }) { calf ->
        FarmCard(onClick = { onNavigateToAnimal(calf.id) }) {
            Text(
                "${calf.tag}${calf.name?.let {
                    " · $it"
                }.orEmpty()}",
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Text(calf.breed, style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.notesTabItems(
    state: AnimalDetailUiState,
    animal: Animal,
    onAttachPhoto: (String) -> Unit
) {
    item(key = "notes_photo") {
        val context = LocalContext.current
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                onAttachPhoto(uri.toString())
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            PrimaryButton(
                text = stringResource(R.string.animal_notes_add_photo),
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            )
            if (!animal.photoUri.isNullOrBlank()) {
                AsyncImage(
                    model = animal.photoUri,
                    contentDescription = animal.tag,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(FarmTheme.shapes.card)
                )
            }
            val notes = state.weights.mapNotNull { w ->
                w.note?.let { CowFormatters.formatFullDate(w.date) to it }
            } + state.healthEvents.mapNotNull { h ->
                h.note?.let { CowFormatters.formatFullDate(h.date) to "${h.name}: $it" }
            }
            if (notes.isEmpty() && animal.photoUri.isNullOrBlank()) {
                Text(
                    stringResource(R.string.animal_notes_empty),
                    style = FarmTheme.typography.body,
                    color = FarmTheme.colors.inkMuted
                )
            } else {
                notes.forEach { (dateStr, note) ->
                    FarmCard {
                        Text(dateStr, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
                        Text(note, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimalDetailSheetsHost(
    activeSheet: AnimalDetailSheet,
    state: AnimalDetailUiState,
    animal: Animal,
    period: ChartPeriod,
    onDismiss: () -> Unit,
    onSaveWeight: (AnimalWeight, Double?) -> Unit,
    onSaveMilk: (Double, Double) -> Unit,
    onSaveBreeding: (
        com.farmbook.app.domain.model.BreedingEvent,
        String?,
        String?,
        com.farmbook.app.domain.model.AnimalSex
    ) -> Unit,
    onSaveHealth: (com.farmbook.app.domain.model.HealthEvent) -> Unit,
    onSaveExpense: (String, Long, String) -> Unit
) {
    when (activeSheet) {
        AnimalDetailSheet.NONE -> Unit

        AnimalDetailSheet.WEIGHT -> {
            val row = AnimalSummaryRow(
                animal = animal,
                latestWeight = state.latestTwo.latest,
                previousWeight = state.latestTwo.previous,
                deltaKg = state.latestTwo.deltaKg,
                adgKgPerDay = state.latestTwo.adgKgPerDay,
                daysSinceLastWeighing = state.daysSinceLastWeighing,
                isOverdueWeighing = false,
                calibrationFactor = state.calibrationFactor
            )
            RecordWeightBottomSheet(
                animals = listOf(row),
                preselectedAnimalId = animal.id,
                weightUnit = state.weightUnit,
                lengthUnit = state.lengthUnit,
                hapticsEnabled = state.hapticsEnabled,
                onDismiss = onDismiss,
                onSave = onSaveWeight
            )
        }

        AnimalDetailSheet.MILK -> SingleAnimalMilkSheet(
            animal = animal,
            onDismiss = onDismiss,
            onSave = onSaveMilk
        )

        AnimalDetailSheet.BREEDING -> AddBreedingBottomSheet(
            animals = listOf(animal),
            preselectedAnimalId = animal.id,
            onDismiss = onDismiss,
            onSave = onSaveBreeding
        )

        AnimalDetailSheet.HEALTH -> AddHealthBottomSheet(
            animals = listOf(animal),
            preselectedAnimalId = animal.id,
            currencyCode = state.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveHealth
        )

        AnimalDetailSheet.EXPENSE -> SingleAnimalExpenseSheet(
            animal = animal,
            currencyCode = state.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveExpense
        )

        AnimalDetailSheet.WEIGHT_TABLE -> ChartTableBottomSheet(
            title = stringResource(R.string.animal_growth_chart_title),
            primaryHeader = stringResource(R.string.animal_latest_weight),
            secondaryHeader = stringResource(R.string.animal_compare_hg),
            rows = buildWeightTableRows(
                filterWeightsForPeriod(state.weights, period),
                state.weightUnit,
                state.lengthUnit
            ),
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SingleAnimalMilkSheet(animal: Animal, onDismiss: () -> Unit, onSave: (Double, Double) -> Unit) {
    var amText by remember { mutableStateOf("") }
    var pmText by remember { mutableStateOf("") }
    FarmBottomSheet(title = "${stringResource(R.string.qa_log_milk)} · ${animal.tag}", onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OutlinedTextField(
                    value = amText,
                    onValueChange = { amText = it },
                    label = { Text(stringResource(R.string.cow_milk_am)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = pmText,
                    onValueChange = { pmText = it },
                    label = { Text(stringResource(R.string.cow_milk_pm)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val am = amText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val pm = pmText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = am > 0.0 || pm > 0.0,
                onClick = {
                    onSave(am, pm)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

@Composable
private fun SingleAnimalExpenseSheet(
    animal: Animal,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (String, Long, String) -> Unit
) {
    var category by remember { mutableStateOf("Feed") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    FarmBottomSheet(
        title = "${stringResource(R.string.animal_action_add_expense)} · ${animal.tag}",
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(stringResource(R.string.qa_category_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(stringResource(R.string.qa_amount_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.qa_note_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val minor = MoneyFormatter.fromMajorString(amountText, currencyCode)
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = minor != null && minor > 0L,
                onClick = {
                    minor?.let { onSave(category, it, note) }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        }
    }
}

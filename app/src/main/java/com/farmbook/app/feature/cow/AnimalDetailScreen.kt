package com.farmbook.app.feature.cow

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.MoneyAudit
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.formatSignedLengthDelta
import com.farmbook.app.core.common.format.formatSignedWeightDelta
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.WeightComparison
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalStatus
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.resolveBreedLabel
import java.time.LocalDate
import kotlin.math.abs

private enum class AnimalDetailSheet {
    NONE,
    WEIGHT,
    MILK,
    BREEDING,
    HEALTH,
    EXPENSE,
    SELL,
    STATUS,
    WEIGHT_TABLE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimalDetailRoute(
    onBackClick: () -> Unit,
    onNavigateToAnimal: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AnimalDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = rememberFarmSnackbarState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var period by rememberSaveable { mutableStateOf(ChartPeriod.ALL) }
    var activeSheet by remember { mutableStateOf(AnimalDetailSheet.NONE) }

    val weightSavedMsg = stringResource(R.string.cow_weight_saved)
    val weightDeletedMsg = stringResource(R.string.cow_weight_deleted)
    val undoLabel = stringResource(R.string.action_undo)
    val milkSavedMsg = stringResource(R.string.cow_milk_saved_batch)
    val saleSavedMsg = stringResource(R.string.cow_sale_saved_msg)
    val statusSavedMsg = stringResource(R.string.cow_status_saved_msg)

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
        snackbarHost = { FarmSnackbarHost(state = snackbar) },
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
                    isActiveAnimal = animal.status == AnimalStatus.ACTIVE,
                    onRecordWeight = { activeSheet = AnimalDetailSheet.WEIGHT },
                    onLogMilk = { activeSheet = AnimalDetailSheet.MILK },
                    onAddEvent = {
                        activeSheet = if (selectedTab == 2) AnimalDetailSheet.BREEDING else AnimalDetailSheet.HEALTH
                    },
                    onAddExpense = { activeSheet = AnimalDetailSheet.EXPENSE },
                    onSellAnimal = { activeSheet = AnimalDetailSheet.SELL },
                    onUpdateStatus = { activeSheet = AnimalDetailSheet.STATUS }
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
                        snackbar.show(weightDeletedMsg, FarmSnackbarTone.DEFAULT, undoLabel) {
                            viewModel.restoreWeight(weightId)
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
            snackbar.show(weightSavedMsg, FarmSnackbarTone.SUCCESS)
        },
        onSaveMilk = { am, pm ->
            viewModel.saveMilkRecord(am, pm)
            snackbar.show(milkSavedMsg, FarmSnackbarTone.SUCCESS)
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
        onSaveExpense = viewModel::saveAnimalExpense,
        onSellAnimal = { req ->
            viewModel.sellAnimal(req)
            snackbar.show(saleSavedMsg, FarmSnackbarTone.SUCCESS)
        },
        onUpdateStatus = { st, dt ->
            viewModel.updateAnimalStatus(st, dt)
            snackbar.show(statusSavedMsg, FarmSnackbarTone.SUCCESS)
        }
    )
}

@Composable
private fun AnimalHeroBanner(animal: Animal, dam: Animal?, sire: Animal?, onNavigateToAnimal: (String) -> Unit) {
    val cfg = FarmTheme.formatConfig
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
            val age = com.farmbook.app.domain.formulas.CowFormulas.animalAgeMonths(animal.dob)?.let {
                stringResource(R.string.cow_age_months, AppFormatter.formatNumber(it, 0, cfg))
            }
            val meta = listOfNotNull(
                resolveBreedLabel(animal.breed),
                age,
                stringResource(animal.sex.labelRes()),
                stringResource(animal.mode.labelRes()),
                stringResource(animal.status.labelRes())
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimalQuickActionRow(
    isActiveAnimal: Boolean,
    onRecordWeight: () -> Unit,
    onLogMilk: () -> Unit,
    onAddEvent: () -> Unit,
    onAddExpense: () -> Unit,
    onSellAnimal: () -> Unit,
    onUpdateStatus: () -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        PrimaryButton(text = stringResource(R.string.qa_record_weight), onClick = onRecordWeight)
        SecondaryButton(text = stringResource(R.string.qa_log_milk), onClick = onLogMilk)
        SecondaryButton(text = stringResource(R.string.animal_action_add_event), onClick = onAddEvent)
        SecondaryButton(text = stringResource(R.string.animal_action_add_expense), onClick = onAddExpense)
        if (isActiveAnimal) {
            SecondaryButton(text = stringResource(R.string.cow_action_sell), onClick = onSellAnimal)
        }
        SecondaryButton(text = stringResource(R.string.cow_action_status), onClick = onUpdateStatus)
    }
}

private fun LazyListScope.growthTabItems(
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
            val cfg = FarmTheme.formatConfig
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
                        value = AppFormatter.formatMoney(profit?.incomeMinor, cfg),
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.today_cost_label),
                        value = AppFormatter.formatMoney(profit?.costMinor, cfg),
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = stringResource(R.string.pnl_net_profit),
                        value = AppFormatter.formatMoney(profit?.netMinor, cfg),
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
    val cfg = FarmTheme.formatConfig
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
                    text = AppFormatter.formatWeight(latest?.weightKg, state.weightUnit, cfg),
                    style = FarmTheme.typography.heroNumber,
                    color = FarmTheme.colors.ink
                )
                val lastDays = state.daysSinceLastWeighing
                Text(
                    text = if (lastDays != null) {
                        stringResource(
                            R.string.animal_days_since,
                            stringResource(R.string.cow_days_ago, AppFormatter.formatNumber(lastDays, 0, cfg))
                        )
                    } else {
                        AppFormatter.EM_DASH
                    },
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val delta = formatSignedWeightDelta(state.latestTwo.deltaKg, state.weightUnit, cfg)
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
                val adgText = state.latestTwo.adgKgPerDay?.let {
                    stringResource(
                        R.string.cow_adg_short_label,
                        stringResource(R.string.cow_adg_format, AppFormatter.formatNumber(it, 2, cfg))
                    )
                } ?: stringResource(R.string.cow_adg_short_label, AppFormatter.EM_DASH)
                Text(
                    text = adgText,
                    style = FarmTheme.typography.numericLabel,
                    color = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

@Composable
private fun buildGrowthInsight(state: AnimalDetailUiState, animal: Animal): String? {
    val cfg = FarmTheme.formatConfig
    val parts = mutableListOf<String>()
    val projected = state.projectedTargetDate
    val targetKg = animal.targetWeightKg
    if (projected != null && targetKg != null) {
        parts += stringResource(
            R.string.animal_reaches_target,
            AppFormatter.formatWeight(targetKg, state.weightUnit, cfg),
            AppFormatter.formatDate(projected, cfg, DateStyle.MEDIUM)
        )
    }
    val adg = state.latestTwo.adgKgPerDay
    val median = state.herdMedianAdg
    if (adg != null && median != null) {
        val diff = adg - median
        val diffStr = stringResource(R.string.cow_adg_format, AppFormatter.formatNumber(abs(diff), 2, cfg))
        val medStr = stringResource(R.string.cow_adg_format, AppFormatter.formatNumber(median, 2, cfg))
        parts += stringResource(
            if (diff >= 0.0) R.string.animal_herd_comparison_faster else R.string.animal_herd_comparison_slower,
            diffStr,
            medStr
        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordChipSelector(
    title: String,
    weights: List<AnimalWeight>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    Text(title, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        weights.forEach { w ->
            FilterChip(
                selected = w.id == selectedId,
                onClick = { onSelect(w.id) },
                label = { Text(AppFormatter.formatDate(w.date, cfg, DateStyle.SHORT)) }
            )
        }
    }
}

@Composable
private fun ComparisonResultRows(comparison: WeightComparison, weightUnit: WeightUnit, lengthUnit: LengthUnit) {
    val cfg = FarmTheme.formatConfig
    Spacer(modifier = Modifier.height(8.dp))
    HorizontalDivider(color = FarmTheme.colors.line)
    Spacer(modifier = Modifier.height(6.dp))
    CompareRow(
        label = stringResource(R.string.animal_latest_weight),
        older = AppFormatter.formatWeight(comparison.older.weightKg, weightUnit, cfg),
        newer = AppFormatter.formatWeight(comparison.newer.weightKg, weightUnit, cfg),
        delta = formatSignedWeightDelta(comparison.deltaKg, weightUnit, cfg) ?: AppFormatter.EM_DASH
    )
    CompareRow(
        label = stringResource(R.string.animal_compare_hg),
        older = AppFormatter.formatLength(comparison.older.heartGirthCm, lengthUnit, cfg),
        newer = AppFormatter.formatLength(comparison.newer.heartGirthCm, lengthUnit, cfg),
        delta = formatSignedLengthDelta(comparison.heartGirthDeltaCm, lengthUnit, cfg) ?: AppFormatter.EM_DASH
    )
    CompareRow(
        label = stringResource(R.string.animal_compare_bl),
        older = AppFormatter.formatLength(comparison.older.bodyLengthCm, lengthUnit, cfg),
        newer = AppFormatter.formatLength(comparison.newer.bodyLengthCm, lengthUnit, cfg),
        delta = formatSignedLengthDelta(comparison.bodyLengthDeltaCm, lengthUnit, cfg) ?: AppFormatter.EM_DASH
    )
    CompareRow(
        label = stringResource(R.string.animal_compare_bcs),
        older = AppFormatter.formatNumber(comparison.older.bcs, 1, cfg),
        newer = AppFormatter.formatNumber(comparison.newer.bcs, 1, cfg),
        delta = comparison.adgKgPerDay?.let {
            stringResource(R.string.cow_adg_format, AppFormatter.formatNumber(it, 2, cfg))
        } ?: AppFormatter.EM_DASH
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
    val cfg = FarmTheme.formatConfig
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppFormatter.formatWeight(record.weightKg, weightUnit, cfg),
                    style = FarmTheme.typography.kpi,
                    color = FarmTheme.colors.ink
                )
                val method = stringResource(
                    if (record.method == WeightMethod.TAPE) R.string.cow_method_tape else R.string.cow_method_scale
                )
                val dims = if (record.heartGirthCm != null && record.bodyLengthCm != null) {
                    val hg = stringResource(
                        R.string.cow_hg_short,
                        AppFormatter.formatLength(record.heartGirthCm, lengthUnit, cfg)
                    )
                    val bl = stringResource(
                        R.string.cow_bl_short,
                        AppFormatter.formatLength(record.bodyLengthCm, lengthUnit, cfg)
                    )
                    " · $hg · $bl"
                } else {
                    ""
                }
                Text(
                    text = "${AppFormatter.formatDate(record.date, cfg, DateStyle.MEDIUM)} · $method$dims",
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

private fun LazyListScope.milkTabItems(state: AnimalDetailUiState, onOpenMilkSheet: () -> Unit) {
    state.activeMilkSafeDate?.let { safeDate ->
        item(key = "milk_wd_banner") {
            val cfg = FarmTheme.formatConfig
            FarmCard(containerColor = FarmTheme.colors.warnSoft, borderColor = FarmTheme.colors.warn) {
                Text(
                    text = stringResource(
                        R.string.cow_milk_withdrawal_block,
                        AppFormatter.formatDate(safeDate, cfg, DateStyle.MEDIUM)
                    ),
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
        val cfg = FarmTheme.formatConfig
        val amText = stringResource(R.string.cow_milk_am_short, AppFormatter.formatNumber(rec.amLitres, 1, cfg))
        val pmText = stringResource(R.string.cow_milk_pm_short, AppFormatter.formatNumber(rec.pmLitres, 1, cfg))
        FarmCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(
                        AppFormatter.formatDate(rec.date, cfg, DateStyle.MEDIUM),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Text(
                        text = "$amText · $pmText",
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                Text(
                    stringResource(R.string.cow_milk_litre_fmt, AppFormatter.formatNumber(rec.totalLitres, 1, cfg)),
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.ink
                )
            }
        }
    }
}

private fun LazyListScope.breedingTabItems(state: AnimalDetailUiState, onOpenBreeding: () -> Unit) {
    item(key = "breed_add") {
        PrimaryButton(
            text = stringResource(R.string.cow_breeding_add),
            onClick = onOpenBreeding,
            modifier = Modifier.fillMaxWidth()
        )
    }
    items(state.breedingEvents, key = { "ab_${it.id}" }) { ev ->
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(
                stringResource(ev.type.labelRes()),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Text(
                text = AppFormatter.formatDate(ev.date, cfg, DateStyle.MEDIUM) +
                    ev.bullOrSemenId?.let { " · $it" }.orEmpty(),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            ev.expectedCalvingDate?.let { due ->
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

private fun LazyListScope.healthTabItems(state: AnimalDetailUiState, onOpenHealth: () -> Unit) {
    item(key = "health_add") {
        val cfg = FarmTheme.formatConfig
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PrimaryButton(
                text = stringResource(R.string.cow_health_add),
                onClick = onOpenHealth,
                modifier = Modifier.fillMaxWidth()
            )
            state.activeMilkSafeDate?.let { safe ->
                Text(
                    text = stringResource(
                        R.string.cow_health_milk_safe_from,
                        AppFormatter.formatDate(safe, cfg, DateStyle.MEDIUM)
                    ),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.warn
                )
            }
            state.activeMeatSafeDate?.let { safe ->
                Text(
                    text = stringResource(
                        R.string.cow_health_meat_safe_from,
                        AppFormatter.formatDate(safe, cfg, DateStyle.MEDIUM)
                    ),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.warn
                )
            }
        }
    }
    items(state.healthEvents, key = { "ah_${it.id}" }) { ev ->
        val cfg = FarmTheme.formatConfig
        FarmCard {
            Text(ev.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
            Text(
                text = "${stringResource(ev.type.labelRes())} · ${
                    AppFormatter.formatDate(ev.date, cfg, DateStyle.MEDIUM)
                }",
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

private fun LazyListScope.familyTabItems(state: AnimalDetailUiState, onNavigateToAnimal: (String) -> Unit) {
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
                    text = "${dam.tag}${dam.name?.let { " · $it" }.orEmpty()}",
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
                    text = "${sire.tag}${sire.name?.let { " · $it" }.orEmpty()}",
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
        val cfg = FarmTheme.formatConfig
        Text(
            text = stringResource(
                R.string.animal_family_offspring,
                AppFormatter.formatNumber(state.offspring.size, 0, cfg)
            ),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
    }
    items(state.offspring, key = { "calf_${it.id}" }) { calf ->
        FarmCard(onClick = { onNavigateToAnimal(calf.id) }) {
            Text(
                "${calf.tag}${calf.name?.let { " · $it" }.orEmpty()}",
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            Text(resolveBreedLabel(calf.breed), style = FarmTheme.typography.label, color = FarmTheme.colors.inkMuted)
        }
    }
}

private fun LazyListScope.notesTabItems(state: AnimalDetailUiState, animal: Animal, onAttachPhoto: (String) -> Unit) {
    item(key = "notes_photo") {
        val cfg = FarmTheme.formatConfig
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
                w.note?.let { AppFormatter.formatDate(w.date, cfg, DateStyle.MEDIUM) to it }
            } + state.healthEvents.mapNotNull { h ->
                h.note?.let { AppFormatter.formatDate(h.date, cfg, DateStyle.MEDIUM) to "${h.name}: $it" }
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
    onSaveBreeding: (BreedingEvent, String?, String?, AnimalSex) -> Unit,
    onSaveHealth: (HealthEvent) -> Unit,
    onSaveExpense: (String, Long, String, MoneyAudit?) -> Unit,
    onSellAnimal: (AnimalSaleRequest) -> Unit,
    onUpdateStatus: (AnimalStatus, LocalDate) -> Unit
) {
    val cfg = FarmTheme.formatConfig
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
            onDismiss = onDismiss,
            onSave = onSaveHealth
        )

        AnimalDetailSheet.EXPENSE -> SingleAnimalExpenseSheet(
            animal = animal,
            cfg = cfg,
            onDismiss = onDismiss,
            onSave = onSaveExpense
        )

        AnimalDetailSheet.SELL -> SellAnimalSheet(
            animal = animal,
            unitProfit = state.unitProfit,
            cfg = cfg,
            onDismiss = onDismiss,
            onConfirmSell = onSellAnimal
        )

        AnimalDetailSheet.STATUS -> AnimalStatusSheet(
            animal = animal,
            cfg = cfg,
            onDismiss = onDismiss,
            onConfirmStatus = onUpdateStatus
        )

        AnimalDetailSheet.WEIGHT_TABLE -> ChartTableBottomSheet(
            title = stringResource(R.string.animal_growth_chart_title),
            primaryHeader = stringResource(R.string.animal_latest_weight),
            secondaryHeader = stringResource(R.string.animal_compare_hg),
            rows = rememberWeightTableRows(
                filterWeightsForPeriod(state.weights, period),
                state.weightUnit,
                state.lengthUnit,
                cfg
            ),
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SingleAnimalMilkSheet(animal: Animal, onDismiss: () -> Unit, onSave: (Double, Double) -> Unit) {
    var amText by remember { mutableStateOf("") }
    var pmText by remember { mutableStateOf("") }
    val am = AppFormatter.parseNumber(amText)?.coerceAtLeast(0.0) ?: 0.0
    val pm = AppFormatter.parseNumber(pmText)?.coerceAtLeast(0.0) ?: 0.0

    FarmSheet(
        title = "${stringResource(R.string.qa_log_milk)} · ${animal.tag}",
        detent = FarmSheetDetent.COMPACT,
        isDirty = amText.isNotBlank() || pmText.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = am > 0.0 || pm > 0.0,
        onPrimaryClick = {
            onSave(am, pm)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = amText,
                onValueChange = { amText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.cow_milk_am)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = pmText,
                onValueChange = { pmText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.cow_milk_pm)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SingleAnimalExpenseSheet(
    animal: Animal,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, MoneyAudit?) -> Unit
) {
    val defaultFeedCat = stringResource(R.string.cow_feed_category)
    var category by remember(defaultFeedCat) { mutableStateOf(defaultFeedCat) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val parsed = AppFormatter.parseMoneyToPoisha(amountText, cfg)

    FarmSheet(
        title = "${stringResource(R.string.animal_action_add_expense)} · ${animal.tag}",
        detent = FarmSheetDetent.HALF,
        isDirty = amountText.isNotBlank() || note.isNotBlank() || category != defaultFeedCat,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = parsed != null && parsed.first.isPositive,
        onPrimaryClick = {
            val (money, audit) = parsed ?: return@FarmSheet
            onSave(category, money.poisha, note, audit)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text(stringResource(R.string.qa_category_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.qa_amount_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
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
    }
}

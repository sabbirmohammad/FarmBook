package com.farmbook.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.module.QuickAction
import com.farmbook.app.feature.cow.AddAnimalBottomSheet
import com.farmbook.app.feature.cow.LogMilkBottomSheet
import com.farmbook.app.feature.cow.RecordWeightBottomSheet
import com.farmbook.app.feature.crop.AddCropActivityBottomSheet
import com.farmbook.app.feature.crop.AddScoutingBottomSheet
import com.farmbook.app.feature.fish.AddFishFeedBottomSheet
import com.farmbook.app.feature.fish.AddSamplingBottomSheet
import com.farmbook.app.feature.fish.AddWaterTestBottomSheet
import com.farmbook.app.feature.poultry.FastDailyLogBottomSheet
import com.farmbook.app.feature.poultry.LogEggsBottomSheet
import com.farmbook.app.feature.poultry.SampleWeighBottomSheet
import com.farmbook.app.feature.routines.RoutineDraft
import com.farmbook.app.feature.routines.RoutineFormSheet
import com.farmbook.app.feature.routines.categoriesForSector

private enum class QuickAddMode(val titleRes: Int) {
    MENU(R.string.quick_add_title),
    EXPENSE(R.string.qa_quick_expense_title),
    INCOME(R.string.qa_quick_income_title),
    TASK(R.string.qa_add_task),
    COW_WEIGHT(R.string.qa_record_weight),
    COW_MILK(R.string.qa_log_milk),
    COW_ADD(R.string.qa_add_animal),
    POULTRY_DAILY(R.string.qa_daily_poultry),
    POULTRY_WEIGH(R.string.qa_sample_weigh),
    POULTRY_EGGS(R.string.qa_log_eggs),
    FISH_WATER(R.string.qa_water_test),
    FISH_SAMPLE(R.string.qa_fish_sampling),
    FISH_FEED(R.string.qa_fish_feed),
    CROP_ACTIVITY(R.string.qa_crop_activity),
    CROP_SCOUT(R.string.qa_crop_scouting),
    ROUTINE(R.string.routine_add_cta)
}

private val quickAddModeById = mapOf(
    "add_expense" to QuickAddMode.EXPENSE,
    "add_income" to QuickAddMode.INCOME,
    "add_task" to QuickAddMode.TASK,
    "add_routine" to QuickAddMode.ROUTINE,
    "cow_weight" to QuickAddMode.COW_WEIGHT,
    "cow_milk" to QuickAddMode.COW_MILK,
    "cow_add" to QuickAddMode.COW_ADD,
    "poultry_daily" to QuickAddMode.POULTRY_DAILY,
    "poultry_weigh" to QuickAddMode.POULTRY_WEIGH,
    "poultry_eggs" to QuickAddMode.POULTRY_EGGS,
    "fish_water" to QuickAddMode.FISH_WATER,
    "fish_sample" to QuickAddMode.FISH_SAMPLE,
    "fish_feed" to QuickAddMode.FISH_FEED,
    "crop_activity" to QuickAddMode.CROP_ACTIVITY,
    "crop_scout" to QuickAddMode.CROP_SCOUT
)

@Composable
fun QuickAddModalSheet(
    contextProjectId: String?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    viewModel: QuickAddViewModel = hiltViewModel()
) {
    LaunchedEffect(contextProjectId) {
        viewModel.setContextProject(contextProjectId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf(QuickAddMode.MENU) }
    val weightSavedMsg = stringResource(R.string.cow_weight_saved)
    val milkSavedMsg = stringResource(R.string.cow_milk_saved_batch)
    val animalSavedMsg = stringResource(R.string.cow_animal_saved)
    val pDailySavedMsg = stringResource(R.string.poultry_daily_saved)
    val pWeighSavedMsg = stringResource(R.string.poultry_weigh_saved)
    val pEggsSavedMsg = stringResource(R.string.poultry_eggs_saved)
    val fishWaterMsg = stringResource(R.string.fish_water_saved)
    val fishSampleMsg = stringResource(R.string.fish_sample_saved)
    val fishFeedMsg = stringResource(R.string.fish_feed_saved)
    val cropActMsg = stringResource(R.string.crop_activity_saved)
    val cropScoutMsg = stringResource(R.string.crop_scouting_saved)
    val routineSavedMsg = stringResource(R.string.routine_saved_msg)

    if (handleDirectModuleQuickAdd(
            mode = mode,
            state = state,
            contextProjectId = contextProjectId,
            viewModel = viewModel,
            onDismiss = onDismiss,
            onFeedback = onFeedback,
            messages = listOf(
                weightSavedMsg,
                milkSavedMsg,
                animalSavedMsg,
                pDailySavedMsg,
                pWeighSavedMsg,
                pEggsSavedMsg,
                fishWaterMsg,
                fishSampleMsg,
                fishFeedMsg,
                cropActMsg,
                cropScoutMsg,
                routineSavedMsg
            )
        )
    ) {
        return
    }

    val cfg = FarmTheme.formatConfig
    val subtitle = state.activeProject?.let {
        stringResource(R.string.quick_add_context_subtitle, it.name)
    } ?: stringResource(R.string.quick_add_all_subtitle)

    FarmSheet(
        title = stringResource(mode.titleRes),
        subtitle = subtitle,
        detent = FarmSheetDetent.EXPANDED,
        onDismissRequest = onDismiss
    ) {
        QuickAddSheetContent(
            mode = mode,
            state = state,
            onModeChange = { mode = it },
            onDismiss = onDismiss,
            onFeedback = onFeedback,
            onSaveLedger = { projectId, kind, category, amount, note, msg ->
                viewModel.saveLedgerEntry(projectId, kind, category, amount, note, cfg) {
                    onDismiss()
                    onFeedback(msg)
                }
            },
            onSaveTask = { projectId, title, msg ->
                viewModel.saveTask(projectId, title) {
                    onDismiss()
                    onFeedback(msg)
                }
            }
        )
    }
}

@Composable
private fun QuickAddSheetContent(
    mode: QuickAddMode,
    state: QuickAddUiState,
    onModeChange: (QuickAddMode) -> Unit,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onSaveLedger: (String, LedgerKind, String, String, String, String) -> Unit,
    onSaveTask: (String?, String, String) -> Unit
) {
    val savedEntryMsg = stringResource(R.string.qa_saved_entry)
    val savedTaskMsg = stringResource(R.string.qa_saved_task)

    when (mode) {
        QuickAddMode.MENU -> QuickAddActionGrid(
            actions = state.prioritizedActions,
            onActionClick = { action ->
                val target = quickAddModeById[action.id]
                if (target != null) {
                    onModeChange(target)
                } else {
                    onDismiss()
                    onFeedback(action.id)
                }
            }
        )

        QuickAddMode.EXPENSE, QuickAddMode.INCOME -> {
            val kind = if (mode == QuickAddMode.EXPENSE) LedgerKind.EXPENSE else LedgerKind.INCOME
            QuickLedgerForm(
                state = state,
                kind = kind,
                onBack = { onModeChange(QuickAddMode.MENU) },
                onSave = { projectId, category, amount, note ->
                    onSaveLedger(projectId, kind, category, amount, note, savedEntryMsg)
                }
            )
        }

        QuickAddMode.TASK -> QuickTaskForm(
            state = state,
            onBack = { onModeChange(QuickAddMode.MENU) },
            onSave = { projectId, title -> onSaveTask(projectId, title, savedTaskMsg) }
        )

        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAddActionGrid(actions: List<QuickAction>, onActionClick: (QuickAction) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        maxItemsInEachRow = 2
    ) {
        actions.forEach { action ->
            val accent = action.type?.let { FarmTheme.projectAccent(it) }
            FarmCard(
                onClick = { onActionClick(action) },
                containerColor = accent?.accentSoft ?: FarmTheme.colors.surfaceAlt,
                borderColor = accent?.accent?.copy(alpha = 0.35f) ?: FarmTheme.colors.line,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(FarmTheme.colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (action.type != null) {
                            ProjectGlyph(type = action.type, size = 18.dp)
                        } else {
                            val icon = when (action.id) {
                                "add_income" -> Icons.Rounded.Payments
                                "add_task" -> Icons.Rounded.CheckCircleOutline
                                "add_routine" -> Icons.Rounded.NotificationsActive
                                else -> Icons.Rounded.AddCard
                            }
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = FarmTheme.colors.brand,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(action.labelRes),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickLedgerForm(
    state: QuickAddUiState,
    kind: LedgerKind,
    onBack: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val defaultCat = stringResource(
        if (kind == LedgerKind.INCOME) R.string.qa_default_cat_sale else R.string.ledger_default_category_feed
    )
    var selectedProjectId by remember(state.activeProject, state.projects) {
        mutableStateOf(state.activeProject?.id ?: state.projects.firstOrNull()?.id.orEmpty())
    }
    var category by remember(defaultCat) { mutableStateOf(defaultCat) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
        if (state.projects.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                state.projects.forEach { proj ->
                    FilterChip(
                        selected = proj.id == selectedProjectId,
                        onClick = { selectedProjectId = proj.id },
                        label = { Text(proj.name) },
                        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                    )
                }
            }
        }

        OutlinedTextField(
            value = amount,
            onValueChange = { raw -> amount = filterDecimalInput(raw) },
            label = { Text(stringResource(R.string.qa_amount_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text(stringResource(R.string.qa_category_label)) },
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FarmTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            SecondaryButton(
                text = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = selectedProjectId.isNotBlank() && (AppFormatter.parseNumber(amount) ?: 0.0) > 0.0,
                onClick = { onSave(selectedProjectId, category, amount, note) },
                modifier = Modifier.weight(1.6f)
            )
        }
    }
}

@Composable
private fun QuickTaskForm(state: QuickAddUiState, onBack: () -> Unit, onSave: (String?, String) -> Unit) {
    var selectedProjectId by remember(state.activeProject, state.projects) {
        mutableStateOf(state.activeProject?.id ?: state.projects.firstOrNull()?.id)
    }
    var title by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.qa_add_task)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            SecondaryButton(
                text = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = title.isNotBlank(),
                onClick = { onSave(selectedProjectId, title) },
                modifier = Modifier.weight(1.6f)
            )
        }
    }
}

@Composable
private fun handleDirectModuleQuickAdd(
    mode: QuickAddMode,
    state: QuickAddUiState,
    contextProjectId: String?,
    viewModel: QuickAddViewModel,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    messages: List<String>
): Boolean = when (mode) {
    QuickAddMode.COW_WEIGHT -> {
        RecordWeightBottomSheet(
            animals = state.cowRows,
            preselectedAnimalId = null,
            weightUnit = state.weightUnit,
            lengthUnit = state.lengthUnit,
            hapticsEnabled = state.hapticsEnabled,
            onDismiss = onDismiss,
            onSave = { weight, dualKg -> viewModel.saveCowWeight(weight, dualKg) { onFeedback(messages[0]) } }
        )
        true
    }

    QuickAddMode.COW_MILK -> {
        LogMilkBottomSheet(
            candidates = state.milkingCandidates,
            milkWithdrawals = state.milkWithdrawals,
            onDismiss = onDismiss,
            onSaveBatch = { date, entries -> viewModel.saveMilkBatch(date, entries) { onFeedback(messages[1]) } }
        )
        true
    }

    QuickAddMode.COW_ADD -> {
        val cowProjId = state.cowProjectId ?: contextProjectId ?: state.projects.firstOrNull()?.id.orEmpty()
        AddAnimalBottomSheet(
            projectId = cowProjId,
            existingAnimals = state.cowRows.map { it.animal },
            onDismiss = onDismiss,
            onSave = { animal -> viewModel.saveCowAnimal(animal) { onFeedback(messages[2]) } }
        )
        true
    }

    QuickAddMode.POULTRY_DAILY -> {
        FastDailyLogBottomSheet(
            batches = state.poultryBatches,
            existingDailies = state.poultryDailies,
            feedInventory = state.poultryFeedInventory,
            preselectedBatchId = null,
            onDismiss = onDismiss,
            onSave = { daily, feedItemId -> viewModel.savePoultryDaily(daily, feedItemId) { onFeedback(messages[3]) } }
        )
        true
    }

    QuickAddMode.POULTRY_WEIGH -> {
        SampleWeighBottomSheet(
            batches = state.poultryBatches,
            preselectedBatchId = null,
            onDismiss = onDismiss,
            onSave = { bId, cnt, kg, list ->
                viewModel.savePoultryWeighing(bId, cnt, kg, list) { onFeedback(messages[4]) }
            }
        )
        true
    }

    QuickAddMode.POULTRY_EGGS -> {
        LogEggsBottomSheet(
            batches = state.poultryBatches,
            onDismiss = onDismiss,
            onSave = { rec -> viewModel.savePoultryEggs(rec) { onFeedback(messages[5]) } }
        )
        true
    }

    else -> handleFishAndCropQuickAdd(mode, state, viewModel, onDismiss, onFeedback, messages)
}

@Composable
private fun handleFishAndCropQuickAdd(
    mode: QuickAddMode,
    state: QuickAddUiState,
    viewModel: QuickAddViewModel,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    messages: List<String>
): Boolean = when (mode) {
    QuickAddMode.FISH_WATER -> {
        AddWaterTestBottomSheet(
            ponds = state.fishPonds,
            preselectedPondId = null,
            onDismiss = onDismiss,
            onSave = { w -> viewModel.saveFishWater(w) { onFeedback(messages[6]) } }
        )
        true
    }

    QuickAddMode.FISH_SAMPLE -> {
        AddSamplingBottomSheet(
            cycles = state.fishCycles,
            preselectedCycleId = null,
            onDismiss = onDismiss,
            onSave = { cId, cnt, kg, surv ->
                viewModel.saveFishSampling(cId, cnt, kg, surv) { onFeedback(messages[7]) }
            }
        )
        true
    }

    QuickAddMode.FISH_FEED -> {
        AddFishFeedBottomSheet(
            cycles = state.fishCycles,
            feedInventory = state.fishFeedInventory,
            onDismiss = onDismiss,
            onSave = { log, createExp ->
                viewModel.saveFishFeed(log, createExp) { onFeedback(messages[8]) }
            }
        )
        true
    }

    QuickAddMode.CROP_ACTIVITY -> {
        AddCropActivityBottomSheet(
            cycles = state.cropCycles,
            plots = state.cropPlots,
            preselectedCycleId = null,
            stockInventory = state.cropStockInventory,
            onDismiss = onDismiss,
            onSave = { act, stockItemId ->
                viewModel.saveCropActivity(act, stockItemId) { onFeedback(messages[9]) }
            }
        )
        true
    }

    QuickAddMode.CROP_SCOUT -> {
        AddScoutingBottomSheet(
            cycles = state.cropCycles,
            plots = state.cropPlots,
            preselectedCycleId = null,
            onDismiss = onDismiss,
            onSave = { sc -> viewModel.saveCropScouting(sc) { onFeedback(messages[10]) } }
        )
        true
    }

    QuickAddMode.ROUTINE -> {
        val sector = state.activeProject?.type ?: ProjectModuleType.COW
        val defaultProjId = state.activeProject?.id ?: state.projects.firstOrNull { it.type == sector }?.id
        RoutineFormSheet(
            initialDraft = RoutineDraft(
                sector = sector,
                projectId = defaultProjId,
                category = categoriesForSector(sector).first()
            ),
            projects = state.projects,
            onDismiss = onDismiss,
            onSave = { draft ->
                viewModel.saveCareRoutine(draft) {
                    onFeedback(messages[11])
                    onDismiss()
                }
            }
        )
        true
    }

    else -> false
}

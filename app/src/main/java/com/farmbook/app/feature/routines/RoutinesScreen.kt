package com.farmbook.app.feature.routines

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.ActionSheet
import com.farmbook.app.core.designsystem.component.AlertBanner
import com.farmbook.app.core.designsystem.component.AlertBannerTone
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmActionItem
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmDialog
import com.farmbook.app.core.designsystem.component.FarmDialogTone
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarState
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.FilterActionPill
import com.farmbook.app.core.designsystem.component.FilterDropdownPill
import com.farmbook.app.core.designsystem.component.PermissionSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory

sealed interface RoutineSheetState {
    data object Closed : RoutineSheetState
    data object SectorPicker : RoutineSheetState
    data object CategoryPicker : RoutineSheetState
    data object TemplatesCatalog : RoutineSheetState
    data class Form(val draft: RoutineDraft) : RoutineSheetState
    data class SnoozeChoice(val routine: CareRoutine) : RoutineSheetState
    data class RowActions(val routine: CareRoutine) : RoutineSheetState
    data class ConfirmDelete(val routine: CareRoutine) : RoutineSheetState
    data object ExactAlarmRationale : RoutineSheetState
}

@Composable
fun RoutinesRoute(
    initialSectorName: String? = null,
    initialProjectId: String? = null,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutinesViewModel = hiltViewModel()
) {
    LaunchedEffect(initialSectorName, initialProjectId) {
        viewModel.applyRouteFilter(initialSectorName, initialProjectId)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshExactAlarmPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = rememberFarmSnackbarState()
    val resources = LocalResources.current
    val cfg = FarmTheme.formatConfig
    var activeSheet by remember { mutableStateOf<RoutineSheetState>(RoutineSheetState.Closed) }

    val savedMsg = stringResource(R.string.routine_saved_msg)
    val deletedMsg = stringResource(R.string.routine_deleted_msg)

    RoutinesScreen(
        state = state,
        snackbar = snackbar,
        onBackClick = onBackClick,
        onOpenSectorPicker = { activeSheet = RoutineSheetState.SectorPicker },
        onOpenCategoryPicker = { activeSheet = RoutineSheetState.CategoryPicker },
        onToggleDueOnly = { viewModel.setDueOnlyFilter(!state.dueOnlyFilter) },
        onOpenTemplates = { activeSheet = RoutineSheetState.TemplatesCatalog },
        onClearFilters = viewModel::clearFilters,
        onOpenCreate = {
            val defaultSector = state.selectedSectorFilter ?: ProjectModuleType.COW
            activeSheet = RoutineSheetState.Form(
                RoutineDraft(
                    sector = defaultSector,
                    projectId = state.selectedProjectIdFilter,
                    category = state.selectedCategoryFilter ?: categoriesForSector(defaultSector).first()
                )
            )
        },
        onOpenExactAlarmRationale = { activeSheet = RoutineSheetState.ExactAlarmRationale },
        onMarkDone = { routine ->
            viewModel.markDone(routine.id) { updated ->
                val nextText = AppFormatter.formatDateMillis(
                    updated?.nextDueAtMillis,
                    cfg,
                    DateStyle.SHORT,
                    includeTime = true
                )
                snackbar.show(
                    resources.getString(R.string.routine_done_msg_fmt, nextText),
                    FarmSnackbarTone.SUCCESS
                )
            }
        },
        onOpenSnooze = { routine -> activeSheet = RoutineSheetState.SnoozeChoice(routine) },
        onOpenRowActions = { routine -> activeSheet = RoutineSheetState.RowActions(routine) },
        onToggleActive = viewModel::toggleActive,
        modifier = modifier
    )

    RoutineSheetsHost(
        activeSheet = activeSheet,
        state = state,
        cfg = cfg,
        savedMsg = savedMsg,
        deletedMsg = deletedMsg,
        onDismiss = { activeSheet = RoutineSheetState.Closed },
        onSelectSector = viewModel::setSectorFilter,
        onSelectCategory = viewModel::setCategoryFilter,
        onOpenDraftForm = { activeSheet = RoutineSheetState.Form(it) },
        onEditSheet = { activeSheet = RoutineSheetState.Form(it.toDraft()) },
        onConfirmDeleteSheet = { activeSheet = RoutineSheetState.ConfirmDelete(it) },
        viewModel = viewModel,
        onShowSnackbar = { msg, tone -> snackbar.show(msg, tone) }
    )
}

@Composable
fun RoutinesScreen(
    state: RoutinesUiState,
    onBackClick: () -> Unit,
    onOpenSectorPicker: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onToggleDueOnly: () -> Unit,
    onOpenTemplates: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenExactAlarmRationale: () -> Unit,
    onMarkDone: (CareRoutine) -> Unit,
    onOpenSnooze: (CareRoutine) -> Unit,
    onOpenRowActions: (CareRoutine) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snackbar: FarmSnackbarState = rememberFarmSnackbarState()
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = {
            FarmSnackbarHost(state = snackbar, modifier = Modifier.navigationBarsPadding())
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreate,
                containerColor = FarmTheme.colors.brand,
                contentColor = FarmTheme.colors.onBrand
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.routine_add_cta)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FarmTheme.colors.bg)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            CollapsingAccentTopBar(
                title = stringResource(R.string.routine_screen_title),
                projectType = state.selectedSectorFilter,
                onBackClick = onBackClick
            )

            RoutinesListBody(
                state = state,
                onOpenSectorPicker = onOpenSectorPicker,
                onOpenCategoryPicker = onOpenCategoryPicker,
                onToggleDueOnly = onToggleDueOnly,
                onOpenTemplates = onOpenTemplates,
                onClearFilters = onClearFilters,
                onOpenCreate = onOpenCreate,
                onOpenExactAlarmRationale = onOpenExactAlarmRationale,
                onMarkDone = onMarkDone,
                onOpenSnooze = onOpenSnooze,
                onOpenRowActions = onOpenRowActions,
                onToggleActive = onToggleActive
            )
        }
    }
}

@Composable
private fun RoutinesListBody(
    state: RoutinesUiState,
    onOpenSectorPicker: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onToggleDueOnly: () -> Unit,
    onOpenTemplates: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenExactAlarmRationale: () -> Unit,
    onMarkDone: (CareRoutine) -> Unit,
    onOpenSnooze: (CareRoutine) -> Unit,
    onOpenRowActions: (CareRoutine) -> Unit,
    onToggleActive: (String, Boolean) -> Unit
) {
    val cfg = FarmTheme.formatConfig

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("routines_list"),
        contentPadding = PaddingValues(
            start = FarmTheme.spacing.screenPadding,
            end = FarmTheme.spacing.screenPadding,
            top = FarmTheme.spacing.xs,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        if (!state.canScheduleExactAlarms) {
            item(key = "exact_alarm_banner") {
                AlertBanner(
                    title = stringResource(R.string.routine_exact_alarm_banner_title),
                    message = stringResource(R.string.routine_exact_alarm_banner_body),
                    tone = AlertBannerTone.WARN,
                    icon = Icons.Rounded.AlarmOn,
                    actionLabel = stringResource(R.string.popup_allow),
                    onAction = onOpenExactAlarmRationale
                )
            }
        }

        item(key = "routine_summary_card") {
            RoutinesOverviewCard(
                dueCount = state.dueCount,
                activeCount = state.activeCount,
                cfg = cfg,
                onOpenTemplates = onOpenTemplates
            )
        }

        item(key = "routine_filter_strip") {
            RoutinesFilterPillStrip(
                state = state,
                onOpenSectorPicker = onOpenSectorPicker,
                onOpenCategoryPicker = onOpenCategoryPicker,
                onToggleDueOnly = onToggleDueOnly,
                onClearFilters = onClearFilters
            )
        }

        if (!state.isLoading && state.dueRoutines.isEmpty() && state.upcomingRoutines.isEmpty()) {
            item(key = "routines_empty") {
                EmptyState(
                    title = stringResource(R.string.routine_empty_title),
                    message = stringResource(R.string.routine_empty_message),
                    ctaText = stringResource(R.string.routine_add_cta),
                    onCtaClick = onOpenCreate
                )
            }
        }

        if (state.dueRoutines.isNotEmpty()) {
            item(key = "due_now_heading") {
                Text(
                    text = stringResource(R.string.routine_due_now_heading),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.warn,
                    modifier = Modifier.semantics { heading() }
                )
            }
            items(state.dueRoutines, key = { "due_${it.id}" }) { routine ->
                CareRoutineCard(
                    routine = routine,
                    projectName = state.projects.firstOrNull { it.id == routine.projectId }?.name,
                    isDue = true,
                    cfg = cfg,
                    onMarkDone = { onMarkDone(routine) },
                    onSnooze = { onOpenSnooze(routine) },
                    onOpenActions = { onOpenRowActions(routine) },
                    onToggleActive = { active -> onToggleActive(routine.id, active) }
                )
            }
        }

        if (state.upcomingRoutines.isNotEmpty()) {
            item(key = "upcoming_heading") {
                Text(
                    text = stringResource(R.string.routine_upcoming_heading),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink,
                    modifier = Modifier.semantics { heading() }
                )
            }
            items(state.upcomingRoutines, key = { "up_${it.id}" }) { routine ->
                CareRoutineCard(
                    routine = routine,
                    projectName = state.projects.firstOrNull { it.id == routine.projectId }?.name,
                    isDue = false,
                    cfg = cfg,
                    onMarkDone = { onMarkDone(routine) },
                    onSnooze = { onOpenSnooze(routine) },
                    onOpenActions = { onOpenRowActions(routine) },
                    onToggleActive = { active -> onToggleActive(routine.id, active) }
                )
            }
        }
    }
}

@Composable
fun RoutinesOverviewCard(dueCount: Int, activeCount: Int, cfg: FormatConfig, onOpenTemplates: () -> Unit) {
    FarmCard(containerColor = FarmTheme.colors.surface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.routine_due_count_label),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
                Text(
                    text = AppFormatter.formatNumber(dueCount, 0, cfg),
                    style = FarmTheme.typography.kpi,
                    color = if (dueCount > 0) FarmTheme.colors.warn else FarmTheme.colors.gain
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.routine_active_count_label),
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
                Text(
                    text = AppFormatter.formatNumber(activeCount, 0, cfg),
                    style = FarmTheme.typography.kpi,
                    color = FarmTheme.colors.ink
                )
            }
            SecondaryButton(
                text = stringResource(R.string.routine_templates_btn),
                leadingIcon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                onClick = onOpenTemplates
            )
        }
    }
}

@Composable
fun RoutinesFilterPillStrip(
    state: RoutinesUiState,
    onOpenSectorPicker: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onToggleDueOnly: () -> Unit,
    onClearFilters: () -> Unit,
    showSectorFilter: Boolean = true
) {
    val sectorLabel = state.selectedSectorFilter?.let { stringResource(it.sectorLabelRes()) }
        ?: stringResource(R.string.routine_filter_all)
    val categoryLabel = state.selectedCategoryFilter?.let { stringResource(it.labelRes()) }
        ?: stringResource(R.string.routine_all_categories)
    val sectorAccent = state.selectedSectorFilter?.let { FarmTheme.projectAccent(it).accentStrong }
        ?: FarmTheme.colors.brand
    val hasActiveFilter = (showSectorFilter && state.selectedSectorFilter != null) ||
        state.selectedCategoryFilter != null ||
        state.dueOnlyFilter

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        if (showSectorFilter) {
            item(key = "pill_sector") {
                FilterDropdownPill(
                    label = sectorLabel,
                    active = state.selectedSectorFilter != null,
                    accentColor = sectorAccent,
                    onClick = onOpenSectorPicker,
                    leadingIcon = state.selectedSectorFilter?.let { mod ->
                        { ProjectGlyph(type = mod, size = 16.dp) }
                    }
                )
            }
        }
        item(key = "pill_category") {
            FilterDropdownPill(
                label = stringResource(R.string.filter_type_fmt, categoryLabel),
                active = state.selectedCategoryFilter != null,
                onClick = onOpenCategoryPicker,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Category,
                        contentDescription = null,
                        tint = if (state.selectedCategoryFilter != null) {
                            FarmTheme.colors.brand
                        } else {
                            FarmTheme.colors.inkMuted
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
        item(key = "pill_due_only") {
            FilterActionPill(
                label = stringResource(R.string.routine_due_only_chip),
                active = state.dueOnlyFilter,
                accentColor = FarmTheme.colors.warn,
                onClick = onToggleDueOnly
            )
        }
        if (hasActiveFilter) {
            item(key = "pill_reset") {
                FilterActionPill(
                    label = stringResource(R.string.filter_reset_cta),
                    icon = Icons.Rounded.Close,
                    onClick = onClearFilters
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareRoutineCard(
    routine: CareRoutine,
    projectName: String?,
    isDue: Boolean,
    cfg: FormatConfig,
    onMarkDone: () -> Unit,
    onSnooze: () -> Unit,
    onOpenActions: () -> Unit,
    onToggleActive: (Boolean) -> Unit
) {
    val accent = FarmTheme.projectAccent(routine.sector)
    val intervalStr = stringResource(
        R.string.routine_every_fmt,
        AppFormatter.formatNumber(routine.intervalAmount, 0, cfg, southAsianGrouping = false),
        stringResource(routine.intervalUnit.labelRes())
    )
    val slots = CareRoutineEvaluator.parseTimeSlots(
        routine.reminderHour,
        routine.reminderMinute,
        routine.extraTimesCsv
    )
    val nextDueStr = stringResource(
        R.string.routine_next_due_fmt,
        AppFormatter.formatDateMillis(
            routine.nextDueAtMillis,
            cfg,
            DateStyle.SHORT,
            includeTime = true
        )
    )

    FarmCard(
        borderColor = when {
            isDue -> FarmTheme.colors.warn
            !routine.active -> FarmTheme.colors.line
            else -> accent.accent.copy(alpha = 0.35f)
        },
        containerColor = if (isDue) FarmTheme.colors.warnSoft else FarmTheme.colors.surface,
        onClick = onOpenActions
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            ProjectGlyph(type = routine.sector, size = 24.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = routine.title,
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                val catText = stringResource(routine.category.labelRes())
                val headerMeta = listOfNotNull(
                    catText,
                    projectName,
                    intervalStr,
                    if (!routine.active) stringResource(R.string.routine_paused_badge) else null
                ).joinToString(" · ")
                Text(
                    text = headerMeta,
                    style = FarmTheme.typography.label,
                    color = accent.accentStrong
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    slots.forEach { (h, m) ->
                        RoutineTimeSlotBadge(timeLabel = AppFormatter.formatTime(h, m, cfg))
                    }
                }
                routine.doseOrQty?.let { dose ->
                    Text(
                        text = dose,
                        style = FarmTheme.typography.body,
                        color = FarmTheme.colors.ink
                    )
                }
                routine.doctorOrAdvisor?.let { advisor ->
                    Text(
                        text = stringResource(R.string.routine_advisor_short_fmt, advisor),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                if (routine.active) {
                    Text(
                        text = nextDueStr,
                        style = FarmTheme.typography.caption,
                        color = if (isDue) FarmTheme.colors.warn else FarmTheme.colors.inkMuted
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = routine.active,
                    onCheckedChange = onToggleActive
                )
                IconButton(
                    onClick = onOpenActions,
                    modifier = Modifier.sizeIn(
                        minWidth = FarmTheme.spacing.minTouchTarget,
                        minHeight = FarmTheme.spacing.minTouchTarget
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.routine_action_menu_title),
                        tint = FarmTheme.colors.inkMuted
                    )
                }
            }
        }

        if (routine.active) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                PrimaryButton(
                    text = stringResource(R.string.routine_mark_done_cta),
                    onClick = onMarkDone,
                    containerColor = accent.accentStrong,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = stringResource(R.string.routine_snooze_cta),
                    onClick = onSnooze,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RoutineTimeSlotBadge(timeLabel: String) {
    Surface(
        shape = FarmTheme.shapes.chip,
        color = FarmTheme.colors.surfaceAlt
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = FarmTheme.colors.inkMuted,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = timeLabel,
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.ink
            )
        }
    }
}

@Composable
private fun RoutineTemplatesSheet(
    state: RoutinesUiState,
    cfg: FormatConfig,
    onSelectTemplate: (RoutineDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val grouped = remember(state.selectedSectorFilter) {
        val visibleSectors = state.selectedSectorFilter?.let { listOf(it) } ?: ProjectModuleType.entries
        visibleSectors.map { sector -> sector to CareRoutinePresets.forSector(sector) }
    }

    FarmSheet(
        title = stringResource(R.string.routine_templates_sheet_title),
        subtitle = stringResource(R.string.routine_templates_sheet_subtitle),
        projectType = state.selectedSectorFilter,
        detent = FarmSheetDetent.EXPANDED,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            grouped.forEachIndexed { idx, (sector, presets) ->
                if (idx > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = FarmTheme.spacing.xxs),
                        thickness = FarmTheme.spacing.hairline,
                        color = FarmTheme.colors.line
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    ProjectGlyph(type = sector, size = 18.dp)
                    Text(
                        text = stringResource(sector.sectorLabelRes()),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.projectAccent(sector).accentStrong
                    )
                }
                presets.forEach { preset ->
                    val titleStr = stringResource(preset.titleRes)
                    val doseStr = preset.doseRes?.let { stringResource(it) }.orEmpty()
                    val advisorStr = preset.advisorRes?.let { stringResource(it) }.orEmpty()
                    val intervalStr = stringResource(
                        R.string.routine_every_fmt,
                        AppFormatter.formatNumber(preset.intervalAmount, 0, cfg, southAsianGrouping = false),
                        stringResource(preset.intervalUnit.labelRes())
                    )
                    val slots = CareRoutineEvaluator.parseTimeSlots(
                        preset.reminderHour,
                        preset.reminderMinute,
                        preset.extraTimesCsv
                    )
                    val timesStr = slots.joinToString(" · ") { (h, m) -> AppFormatter.formatTime(h, m, cfg) }
                    FarmCard(
                        containerColor = FarmTheme.colors.surfaceAlt,
                        onClick = {
                            val defaultProjectId = state.projects.firstOrNull { it.type == preset.sector }?.id
                            onSelectTemplate(
                                RoutineDraft(
                                    sector = preset.sector,
                                    projectId = state.selectedProjectIdFilter ?: defaultProjectId,
                                    category = preset.category,
                                    title = titleStr,
                                    doseOrQty = doseStr,
                                    doctorOrAdvisor = advisorStr,
                                    intervalAmount = preset.intervalAmount,
                                    intervalUnit = preset.intervalUnit,
                                    timeSlots = slots
                                )
                            )
                        }
                    ) {
                        Text(
                            text = titleStr,
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.ink
                        )
                        Text(
                            text = "${stringResource(preset.category.labelRes())} · $intervalStr · $timesStr",
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.inkMuted
                        )
                        if (doseStr.isNotEmpty()) {
                            Text(
                                text = doseStr,
                                style = FarmTheme.typography.label,
                                color = FarmTheme.colors.ink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoutineSheetsHost(
    activeSheet: RoutineSheetState,
    state: RoutinesUiState,
    cfg: FormatConfig,
    savedMsg: String,
    deletedMsg: String,
    onDismiss: () -> Unit,
    onSelectSector: (ProjectModuleType?) -> Unit,
    onSelectCategory: (CareRoutineCategory?) -> Unit,
    onOpenDraftForm: (RoutineDraft) -> Unit,
    onEditSheet: (CareRoutine) -> Unit,
    onConfirmDeleteSheet: (CareRoutine) -> Unit,
    viewModel: RoutinesViewModel,
    onShowSnackbar: (String, FarmSnackbarTone) -> Unit,
    lockedProject: com.farmbook.app.domain.model.Project? = null
) {
    val resources = LocalResources.current
    when (activeSheet) {
        RoutineSheetState.Closed -> Unit

        RoutineSheetState.SectorPicker -> {
            val allOption = ChoiceOption<ProjectModuleType?>(
                value = null,
                title = stringResource(R.string.routine_filter_all)
            )
            val sectorOptions = ProjectModuleType.entries.map { mod ->
                ChoiceOption<ProjectModuleType?>(value = mod, title = stringResource(mod.sectorLabelRes()))
            }
            ChoiceSheet(
                title = stringResource(R.string.routine_select_sector_title),
                options = listOf(allOption) + sectorOptions,
                selectedValue = state.selectedSectorFilter,
                onSelect = {
                    onSelectSector(it)
                    onDismiss()
                },
                onDismiss = onDismiss
            )
        }

        RoutineSheetState.CategoryPicker -> {
            val allOption = ChoiceOption<CareRoutineCategory?>(
                value = null,
                title = stringResource(R.string.routine_all_categories)
            )
            val cats = state.selectedSectorFilter?.let { categoriesForSector(it) } ?: CareRoutineCategory.entries
            val catOptions = cats.map { cat ->
                ChoiceOption<CareRoutineCategory?>(value = cat, title = stringResource(cat.labelRes()))
            }
            ChoiceSheet(
                title = stringResource(R.string.routine_select_category_title),
                options = listOf(allOption) + catOptions,
                selectedValue = state.selectedCategoryFilter,
                onSelect = {
                    onSelectCategory(it)
                    onDismiss()
                },
                onDismiss = onDismiss
            )
        }

        RoutineSheetState.TemplatesCatalog -> RoutineTemplatesSheet(
            state = state,
            cfg = cfg,
            onSelectTemplate = onOpenDraftForm,
            onDismiss = onDismiss
        )

        is RoutineSheetState.Form -> RoutineFormSheet(
            initialDraft = activeSheet.draft,
            projects = state.projects,
            lockedProject = lockedProject,
            onDismiss = onDismiss,
            onSave = { draft ->
                viewModel.saveRoutine(draft) {
                    onDismiss()
                    onShowSnackbar(savedMsg, FarmSnackbarTone.SUCCESS)
                }
            }
        )

        is RoutineSheetState.SnoozeChoice -> ActionSheet(
            title = stringResource(R.string.routine_snooze_cta),
            subtitle = activeSheet.routine.title,
            projectType = activeSheet.routine.sector,
            onDismiss = onDismiss,
            actions = listOf(
                FarmActionItem(
                    id = "snooze_1h",
                    label = stringResource(R.string.routine_snooze_1h),
                    icon = Icons.Rounded.Snooze,
                    onClick = {
                        viewModel.snoozeByHours(activeSheet.routine.id, hours = 1) { updated ->
                            onDismiss()
                            val untilStr = AppFormatter.formatDateMillis(
                                updated?.nextDueAtMillis,
                                cfg,
                                DateStyle.SHORT,
                                includeTime = true
                            )
                            onShowSnackbar(
                                resources.getString(R.string.routine_snoozed_msg_fmt, untilStr),
                                FarmSnackbarTone.DEFAULT
                            )
                        }
                    }
                ),
                FarmActionItem(
                    id = "snooze_tomorrow",
                    label = stringResource(R.string.routine_snooze_tomorrow),
                    icon = Icons.Rounded.WbSunny,
                    onClick = {
                        viewModel.snoozeTomorrowMorning(activeSheet.routine.id) { updated ->
                            onDismiss()
                            val untilStr = AppFormatter.formatDateMillis(
                                updated?.nextDueAtMillis,
                                cfg,
                                DateStyle.SHORT,
                                includeTime = true
                            )
                            onShowSnackbar(
                                resources.getString(R.string.routine_snoozed_msg_fmt, untilStr),
                                FarmSnackbarTone.DEFAULT
                            )
                        }
                    }
                )
            )
        )

        is RoutineSheetState.RowActions -> ActionSheet(
            title = stringResource(R.string.routine_action_menu_title),
            subtitle = activeSheet.routine.title,
            projectType = activeSheet.routine.sector,
            onDismiss = onDismiss,
            actions = listOf(
                FarmActionItem(
                    id = "edit_routine",
                    label = stringResource(R.string.routine_edit_cta),
                    icon = Icons.Rounded.Edit,
                    onClick = { onEditSheet(activeSheet.routine) }
                ),
                FarmActionItem(
                    id = "delete_routine",
                    label = stringResource(R.string.routine_delete_cta),
                    icon = Icons.Rounded.DeleteOutline,
                    destructive = true,
                    onClick = { onConfirmDeleteSheet(activeSheet.routine) }
                )
            )
        )

        is RoutineSheetState.ConfirmDelete -> FarmDialog(
            title = stringResource(R.string.routine_delete_title),
            message = stringResource(R.string.routine_delete_message),
            confirmLabel = stringResource(R.string.routine_delete_cta),
            dismissLabel = stringResource(R.string.action_cancel),
            tone = FarmDialogTone.DANGER,
            onConfirm = {
                viewModel.deleteRoutine(activeSheet.routine.id) {
                    onDismiss()
                    onShowSnackbar(deletedMsg, FarmSnackbarTone.DEFAULT)
                }
            },
            onDismiss = onDismiss
        )

        RoutineSheetState.ExactAlarmRationale -> PermissionSheet(
            title = stringResource(R.string.routine_exact_alarm_perm_title),
            reasonBody = stringResource(R.string.routine_exact_alarm_perm_body),
            benefitSummary = stringResource(R.string.routine_exact_alarm_perm_benefit),
            icon = Icons.Rounded.NotificationsActive,
            onAllow = {
                onDismiss()
                viewModel.openExactAlarmSettings()
            },
            onDismiss = onDismiss
        )
    }
}

package com.farmbook.app.feature.routines

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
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
import com.farmbook.app.core.designsystem.component.ActionSheet
import com.farmbook.app.core.designsystem.component.AlertBanner
import com.farmbook.app.core.designsystem.component.AlertBannerTone
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmActionItem
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmDialog
import com.farmbook.app.core.designsystem.component.FarmDialogTone
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.PermissionSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine

private sealed interface RoutineSheetState {
    data object Closed : RoutineSheetState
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
        onSelectSector = viewModel::setSectorFilter,
        onOpenCreate = {
            val defaultSector = state.selectedSectorFilter ?: ProjectModuleType.COW
            activeSheet = RoutineSheetState.Form(
                RoutineDraft(
                    sector = defaultSector,
                    projectId = state.selectedProjectIdFilter,
                    category = categoriesForSector(defaultSector).first()
                )
            )
        },
        onOpenExactAlarmRationale = { activeSheet = RoutineSheetState.ExactAlarmRationale },
        onTapPreset = { draft -> activeSheet = RoutineSheetState.Form(draft) },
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
    onSelectSector: (ProjectModuleType?) -> Unit,
    onOpenCreate: () -> Unit,
    onOpenExactAlarmRationale: () -> Unit,
    onTapPreset: (RoutineDraft) -> Unit,
    onMarkDone: (CareRoutine) -> Unit,
    onOpenSnooze: (CareRoutine) -> Unit,
    onOpenRowActions: (CareRoutine) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    snackbar: com.farmbook.app.core.designsystem.component.FarmSnackbarState = rememberFarmSnackbarState()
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
                onSelectSector = onSelectSector,
                onOpenExactAlarmRationale = onOpenExactAlarmRationale,
                onTapPreset = onTapPreset,
                onOpenEmptyCreate = onOpenCreate,
                onMarkDone = onMarkDone,
                onOpenSnooze = onOpenSnooze,
                onOpenRowActions = onOpenRowActions,
                onToggleActive = onToggleActive
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutinesListBody(
    state: RoutinesUiState,
    onSelectSector: (ProjectModuleType?) -> Unit,
    onOpenExactAlarmRationale: () -> Unit,
    onTapPreset: (RoutineDraft) -> Unit,
    onOpenEmptyCreate: () -> Unit,
    onMarkDone: (CareRoutine) -> Unit,
    onOpenSnooze: (CareRoutine) -> Unit,
    onOpenRowActions: (CareRoutine) -> Unit,
    onToggleActive: (String, Boolean) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val presets = remember(state.selectedSectorFilter) {
        CareRoutinePresets.forSector(state.selectedSectorFilter)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FarmTheme.spacing.screenPadding,
            end = FarmTheme.spacing.screenPadding,
            top = FarmTheme.spacing.sm,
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

        item(key = "sector_filter_chips") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                FilterChip(
                    selected = state.selectedSectorFilter == null,
                    onClick = { onSelectSector(null) },
                    label = { Text(stringResource(R.string.routine_filter_all)) },
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                )
                ProjectModuleType.entries.forEach { mod ->
                    FilterChip(
                        selected = state.selectedSectorFilter == mod,
                        onClick = { onSelectSector(mod) },
                        leadingIcon = { ProjectGlyph(type = mod, size = 16.dp) },
                        label = { Text(stringResource(mod.sectorLabelRes())) },
                        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                    )
                }
            }
        }

        item(key = "routine_presets_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                Text(
                    text = stringResource(R.string.routine_presets_heading),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted,
                    modifier = Modifier.semantics { heading() }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    items(presets, key = { it.id }) { preset ->
                        val titleStr = stringResource(preset.titleRes)
                        val doseStr = preset.doseRes?.let { stringResource(it) }.orEmpty()
                        val advisorStr = preset.advisorRes?.let { stringResource(it) }.orEmpty()
                        AssistChip(
                            onClick = {
                                val defaultProjectId = state.projects
                                    .firstOrNull { it.type == preset.sector }
                                    ?.id
                                val slots = CareRoutineEvaluator.parseTimeSlots(
                                    preset.reminderHour,
                                    preset.reminderMinute,
                                    preset.extraTimesCsv
                                )
                                onTapPreset(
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
                            },
                            leadingIcon = { ProjectGlyph(type = preset.sector, size = 16.dp) },
                            label = { Text(titleStr) }
                        )
                    }
                }
            }
        }

        if (!state.isLoading && state.dueRoutines.isEmpty() && state.upcomingRoutines.isEmpty()) {
            item(key = "routines_empty") {
                EmptyState(
                    title = stringResource(R.string.routine_empty_title),
                    message = stringResource(R.string.routine_empty_message),
                    ctaText = stringResource(R.string.routine_add_cta),
                    onCtaClick = onOpenEmptyCreate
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareRoutineCard(
    routine: CareRoutine,
    projectName: String?,
    isDue: Boolean,
    cfg: com.farmbook.app.core.common.format.FormatConfig,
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
    val slotsText = CareRoutineEvaluator
        .parseTimeSlots(routine.reminderHour, routine.reminderMinute, routine.extraTimesCsv)
        .joinToString(" · ") { (h, m) -> AppFormatter.formatTime(h, m, cfg) }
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = routine.title,
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                val catText = stringResource(routine.category.labelRes())
                val headerMeta = listOfNotNull(
                    catText,
                    projectName,
                    if (!routine.active) stringResource(R.string.routine_paused_badge) else null
                ).joinToString(" · ")
                Text(
                    text = headerMeta,
                    style = FarmTheme.typography.label,
                    color = accent.accentStrong
                )
                Text(
                    text = "$intervalStr · $slotsText",
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                PrimaryButton(
                    text = stringResource(R.string.routine_mark_done_cta),
                    onClick = onMarkDone,
                    containerColor = accent.accentStrong
                )
                SecondaryButton(
                    text = stringResource(R.string.routine_snooze_cta),
                    onClick = onSnooze
                )
            }
        }
    }
}

@Composable
private fun RoutineSheetsHost(
    activeSheet: RoutineSheetState,
    state: RoutinesUiState,
    cfg: com.farmbook.app.core.common.format.FormatConfig,
    savedMsg: String,
    deletedMsg: String,
    onDismiss: () -> Unit,
    onEditSheet: (CareRoutine) -> Unit,
    onConfirmDeleteSheet: (CareRoutine) -> Unit,
    viewModel: RoutinesViewModel,
    onShowSnackbar: (String, FarmSnackbarTone) -> Unit
) {
    val resources = LocalResources.current
    when (activeSheet) {
        RoutineSheetState.Closed -> Unit

        is RoutineSheetState.Form -> RoutineFormSheet(
            initialDraft = activeSheet.draft,
            projects = state.projects,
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

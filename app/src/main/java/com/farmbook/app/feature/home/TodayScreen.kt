package com.farmbook.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.designsystem.component.AnimatedDeltaPill
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.OfflineChip
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.ProjectCard
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.SkeletonLoadingList
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.feature.routines.labelRes
import java.time.LocalDate
import kotlin.math.max

@Composable
fun TodayRoute(
    onProjectClick: (String) -> Unit,
    onCreateProjectClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    onChecklistWorkersClick: () -> Unit,
    onProjectTabClick: (String, String) -> Unit = { id, _ -> onProjectClick(id) },
    onOpenRoutines: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalFarmSnackbar.current
    val resources = LocalResources.current
    val cfg = FarmTheme.formatConfig
    val completedMsg = stringResource(R.string.today_task_completed)
    val undoLabel = stringResource(R.string.action_undo)

    TodayScreen(
        state = state,
        onProjectClick = onProjectClick,
        onProjectTabClick = onProjectTabClick,
        onCreateProjectClick = onCreateProjectClick,
        onCompleteTask = { taskId ->
            viewModel.completeTask(taskId)
            snackbar?.show(
                message = completedMsg,
                tone = FarmSnackbarTone.DEFAULT,
                actionLabel = undoLabel,
                onAction = { viewModel.reopenTask(taskId) }
            )
        },
        onQuickAddClick = onQuickAddClick,
        onChecklistWorkersClick = onChecklistWorkersClick,
        onOpenRoutines = onOpenRoutines,
        onCompleteRoutine = { routineId ->
            viewModel.completeRoutine(routineId) { updated ->
                val nextText = AppFormatter.formatDateMillis(
                    updated?.nextDueAtMillis,
                    cfg,
                    DateStyle.SHORT,
                    includeTime = true
                )
                snackbar?.show(
                    resources.getString(R.string.routine_done_msg_fmt, nextText),
                    FarmSnackbarTone.SUCCESS
                )
            }
        },
        modifier = modifier
    )
}

@Composable
fun TodayScreen(
    state: TodayUiState,
    onProjectClick: (String) -> Unit,
    onCreateProjectClick: () -> Unit,
    onCompleteTask: (String) -> Unit,
    onQuickAddClick: () -> Unit,
    onChecklistWorkersClick: () -> Unit,
    modifier: Modifier = Modifier,
    onProjectTabClick: (String, String) -> Unit = { id, _ -> onProjectClick(id) },
    onOpenRoutines: () -> Unit = {},
    onCompleteRoutine: (String) -> Unit = {}
) {
    val cfg = FarmTheme.formatConfig
    if (state.isLoading) {
        SkeletonLoadingList(modifier = modifier.fillMaxSize().background(FarmTheme.colors.bg))
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
    ) {
        item(key = "header") {
            TodayHeader(
                farmName = state.farmName.ifBlank { stringResource(R.string.app_name) },
                dateLabel = AppFormatter.formatDate(state.date, cfg, DateStyle.WEEKDAY_SHORT)
            )
        }

        if (state.projects.isEmpty()) {
            item(key = "empty_projects") {
                FarmCard(modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)) {
                    EmptyState(
                        title = stringResource(R.string.today_empty_title),
                        message = stringResource(R.string.today_empty_message),
                        ctaText = stringResource(R.string.today_empty_cta),
                        onCtaClick = onCreateProjectClick
                    )
                }
            }
        } else {
            item(key = "profit_card") {
                FarmProfitCard(
                    state = state,
                    modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
                )
            }

            item(key = "projects_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    Text(
                        text = stringResource(R.string.today_projects_heading),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink,
                        modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = FarmTheme.spacing.screenPadding),
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
                    ) {
                        items(state.projects, key = { it.id }) { proj ->
                            ProjectCard(
                                name = proj.name,
                                type = proj.type,
                                kpiLabel = stringResource(R.string.today_net_profit_label),
                                kpiValue = AppFormatter.formatMoney(proj.netProfitMinor, cfg),
                                sparklinePoints = proj.sparklinePoints,
                                deltaText = proj.deltaMinor?.let {
                                    AppFormatter.formatMoney(it, cfg, showSign = true)
                                },
                                deltaDirection = proj.deltaDirection,
                                isActive = proj.isActive,
                                onClick = { onProjectClick(proj.id) },
                                modifier = Modifier.width(268.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.showStarterChecklist) {
            item(key = "checklist") {
                QuickStartChecklistCard(
                    onQuickAddClick = onQuickAddClick,
                    onWorkersClick = onChecklistWorkersClick,
                    modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
                )
            }
        }

        item(key = "care_routines") {
            val projectNames = state.projects.associate { it.id to it.name }
            CareRoutinesTodayCard(
                routines = state.dueRoutines,
                projectNames = projectNames,
                onCompleteRoutine = onCompleteRoutine,
                onOpenRoutineProject = { projId -> onProjectTabClick(projId, "routines") },
                onOpenRoutines = onOpenRoutines,
                modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
            )
        }

        item(key = "due_tasks") {
            DueTasksSection(
                tasks = state.dueTasks,
                onCompleteTask = onCompleteTask,
                modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
            )
        }

        item(key = "alerts") {
            AlertsSection(
                alerts = state.alerts,
                onAlertClick = { alert ->
                    val projId = alert.projectId ?: return@AlertsSection
                    val tabKey = when (alert.kind) {
                        TodayAlertKind.LOW_STOCK -> "stock"
                        TodayAlertKind.OVERDUE_WEIGHING -> "herd"
                        TodayAlertKind.MILK_WITHDRAWAL -> "health"
                    }
                    onProjectTabClick(projId, tabKey)
                },
                modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
            )
        }

        item(key = "insight") {
            InsightCard(
                projectName = state.topInsightProjectName,
                netMinor = state.topInsightNetMinor,
                modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
            )
        }
    }
}

@Composable
private fun TodayHeader(farmName: String, dateLabel: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(
                start = FarmTheme.spacing.screenPadding,
                end = FarmTheme.spacing.screenPadding,
                top = FarmTheme.spacing.sm
            ),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        val stackHeader = LocalDensity.current.fontScale >= 1.3f
        if (stackHeader) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                Text(
                    text = farmName,
                    style = FarmTheme.typography.screenTitle,
                    color = FarmTheme.colors.ink
                )
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                }
                OfflineChip()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = farmName,
                        style = FarmTheme.typography.screenTitle,
                        color = FarmTheme.colors.ink
                    )
                    if (dateLabel.isNotBlank()) {
                        Text(
                            text = dateLabel,
                            style = FarmTheme.typography.label,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                }
                OfflineChip()
            }
        }
    }
}

@Composable
private fun FarmProfitCard(state: TodayUiState, modifier: Modifier = Modifier) {
    val cfg = FarmTheme.formatConfig
    val deltaMinor = state.monthNetProfitMinor - state.prevMonthNetProfitMinor
    val dir = when {
        deltaMinor > 0L -> DeltaDirection.GAIN
        deltaMinor < 0L -> DeltaDirection.LOSS
        else -> DeltaDirection.NEUTRAL
    }
    val hasHistory = state.monthIncomeMinor != 0L || state.monthCostMinor != 0L || state.prevMonthNetProfitMinor != 0L
    val heroValue = if (state.monthIncomeMinor == 0L && state.monthCostMinor == 0L) {
        AppFormatter.EM_DASH
    } else {
        AppFormatter.formatMoney(state.monthNetProfitMinor, cfg)
    }

    FarmCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.today_net_profit_label),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.inkMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = heroValue,
                    style = FarmTheme.typography.heroNumber,
                    color = FarmTheme.colors.ink
                )
                if (hasHistory) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedDeltaPill(
                        text = AppFormatter.formatMoney(deltaMinor, cfg, showSign = true),
                        direction = dir,
                        caption = stringResource(R.string.today_vs_last_month)
                    )
                }
            }
            MiniIncomeCostColumns(
                incomeMinor = state.monthIncomeMinor,
                costMinor = state.monthCostMinor
            )
        }
    }
}

@Composable
private fun MiniIncomeCostColumns(incomeMinor: Long, costMinor: Long) {
    val cfg = FarmTheme.formatConfig
    val maxVal = max(incomeMinor, costMinor).coerceAtLeast(1L).toFloat()
    val incomeFraction = (incomeMinor.toFloat() / maxVal).coerceIn(0.08f, 1f)
    val costFraction = (costMinor.toFloat() / maxVal).coerceIn(0.08f, 1f)

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height((48f * incomeFraction).dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                    .background(FarmTheme.colors.gain)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AppFormatter.formatMoneyCompact(incomeMinor, cfg),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                text = stringResource(R.string.today_income_label),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height((48f * costFraction).dp)
                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                    .background(FarmTheme.colors.loss)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AppFormatter.formatMoneyCompact(costMinor, cfg),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                text = stringResource(R.string.today_cost_label),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
    }
}

@Composable
private fun QuickStartChecklistCard(
    onQuickAddClick: () -> Unit,
    onWorkersClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FarmCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.today_checklist_heading),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        ChecklistActionRow(stringResource(R.string.today_checklist_record), onQuickAddClick)
        ChecklistActionRow(stringResource(R.string.today_checklist_worker), onWorkersClick)
        ChecklistActionRow(stringResource(R.string.today_checklist_expense), onQuickAddClick)
    }
}

@Composable
private fun ChecklistActionRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = FarmTheme.spacing.minTouchTarget)
            .clip(FarmTheme.shapes.chip)
            .clickable(onClick = onClick)
            .padding(horizontal = FarmTheme.spacing.xs, vertical = FarmTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        Icon(
            imageVector = Icons.Rounded.AddCircleOutline,
            contentDescription = null,
            tint = FarmTheme.colors.brand,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DueTasksSection(tasks: List<TaskItem>, onCompleteTask: (String) -> Unit, modifier: Modifier = Modifier) {
    val cfg = FarmTheme.formatConfig
    FarmCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.today_due_heading),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        if (tasks.isEmpty()) {
            Text(
                text = stringResource(R.string.today_no_due_tasks),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        } else {
            tasks.forEach { task ->
                val cd = stringResource(R.string.cd_complete_task, task.title)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onCompleteTask(task.id) },
                        modifier = Modifier
                            .sizeIn(
                                minWidth = FarmTheme.spacing.minTouchTarget,
                                minHeight = FarmTheme.spacing.minTouchTarget
                            )
                            .semantics { contentDescription = cd }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = FarmTheme.colors.brand
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = task.title, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
                        Text(
                            text = AppFormatter.formatDate(task.dueAt, cfg, DateStyle.MEDIUM),
                            style = FarmTheme.typography.caption,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertsSection(alerts: List<TodayAlert>, onAlertClick: (TodayAlert) -> Unit, modifier: Modifier = Modifier) {
    val cfg = FarmTheme.formatConfig
    FarmCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.today_alerts_heading),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        if (alerts.isEmpty()) {
            Text(
                text = stringResource(R.string.today_no_alerts),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        } else {
            alerts.forEach { alert ->
                val text = when (alert.kind) {
                    TodayAlertKind.LOW_STOCK -> stringResource(
                        R.string.today_alert_low_stock,
                        alert.param1,
                        AppFormatter.formatNumber(alert.double1, 1, cfg, trimTrailingZeros = true),
                        alert.param2
                    )

                    TodayAlertKind.OVERDUE_WEIGHING -> stringResource(
                        R.string.today_alert_overdue_weighing,
                        AppFormatter.formatNumber(alert.int1, 0, cfg),
                        AppFormatter.formatNumber(alert.int2, 0, cfg)
                    )

                    TodayAlertKind.MILK_WITHDRAWAL -> stringResource(
                        R.string.today_alert_withdrawal,
                        alert.param1,
                        AppFormatter.formatDate(alert.date1, cfg, DateStyle.SHORT)
                    )
                }
                val clickModifier = if (alert.projectId != null) {
                    Modifier.clickable { onAlertClick(alert) }
                } else {
                    Modifier
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(clickModifier)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = FarmTheme.colors.warn,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = text.trim(), style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
                        val projName = alert.projectName
                        if (!projName.isNullOrBlank()) {
                            Text(
                                text = projName,
                                style = FarmTheme.typography.caption,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightCard(projectName: String?, netMinor: Long?, modifier: Modifier = Modifier) {
    val cfg = FarmTheme.formatConfig
    FarmCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = FarmTheme.colors.surfaceAlt
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = FarmTheme.colors.brand
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.today_insight_heading),
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
                val body = if (projectName != null && netMinor != null) {
                    stringResource(
                        R.string.today_insight_top_project,
                        projectName,
                        AppFormatter.formatMoney(netMinor, cfg)
                    )
                } else {
                    stringResource(R.string.today_insight_empty)
                }
                Text(text = body, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
            }
        }
    }
}

@Composable
private fun CareRoutinesTodayCard(
    routines: List<CareRoutine>,
    projectNames: Map<String, String>,
    onCompleteRoutine: (String) -> Unit,
    onOpenRoutineProject: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = FarmTheme.formatConfig
    val nowMillis = System.currentTimeMillis()
    FarmCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = FarmTheme.colors.brand
            )
            Text(
                text = stringResource(R.string.routine_today_card_title),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        if (routines.isEmpty()) {
            Text(
                text = stringResource(R.string.routine_today_empty),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted
            )
        } else {
            routines.take(4).forEach { routine ->
                val isOverdue = CareRoutineEvaluator.isDueOrOverdue(routine, nowMillis)
                val projName = routine.projectId?.let { projectNames[it] }
                val rowClickModifier = if (routine.projectId != null) {
                    Modifier.clickable { onOpenRoutineProject(routine.projectId) }
                } else {
                    Modifier
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(rowClickModifier)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    ProjectGlyph(type = routine.sector, size = 20.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = routine.title,
                            style = FarmTheme.typography.body,
                            color = FarmTheme.colors.ink
                        )
                        val baseMeta = "${stringResource(routine.category.labelRes())} · ${
                            AppFormatter.formatDateMillis(
                                routine.nextDueAtMillis,
                                cfg,
                                DateStyle.SHORT,
                                includeTime = true
                            )
                        }"
                        val meta = if (!projName.isNullOrBlank()) "$projName · $baseMeta" else baseMeta
                        Text(
                            text = meta,
                            style = FarmTheme.typography.caption,
                            color = if (isOverdue) FarmTheme.colors.warn else FarmTheme.colors.inkMuted
                        )
                    }
                    PrimaryButton(
                        text = stringResource(R.string.routine_mark_done_cta),
                        onClick = { onCompleteRoutine(routine.id) }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        SecondaryButton(
            text = stringResource(R.string.routine_manage_cta),
            onClick = onOpenRoutines,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayScreenPreview() {
    FarmBookTheme {
        TodayScreen(
            state = TodayUiState(
                isLoading = false,
                farmName = "Green Meadow Farm",
                date = LocalDate.of(2026, 12, 17),
                monthNetProfitMinor = 184_000L,
                monthIncomeMinor = 320_000L,
                monthCostMinor = 136_000L,
                prevMonthNetProfitMinor = 152_000L,
                projects = listOf(
                    TodayProjectSummary(
                        id = "1",
                        name = "Dairy Barn",
                        type = ProjectModuleType.COW,
                        netProfitMinor = 120_000L,
                        deltaMinor = 12_000L,
                        deltaDirection = DeltaDirection.GAIN,
                        sparklinePoints = listOf(1f, 2f, 4f, 3f, 5f, 7f),
                        isActive = true
                    )
                )
            ),
            onProjectClick = {},
            onCreateProjectClick = {},
            onCompleteTask = {},
            onQuickAddClick = {},
            onChecklistWorkersClick = {}
        )
    }
}

package com.farmbook.app.feature.home

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.DeltaDirection
import com.farmbook.app.core.designsystem.component.DeltaPill
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.OfflineChip
import com.farmbook.app.core.designsystem.component.ProjectCard
import com.farmbook.app.core.designsystem.component.showUndoSnackbar
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.TaskItem
import kotlin.math.max
import kotlinx.coroutines.launch

@Composable
fun TodayRoute(
    snackbarHostState: SnackbarHostState,
    onProjectClick: (String) -> Unit,
    onCreateProjectClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    onChecklistWorkersClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val completedMsg = stringResource(R.string.today_task_completed)
    val undoLabel = stringResource(R.string.action_undo)

    TodayScreen(
        state = state,
        onProjectClick = onProjectClick,
        onCreateProjectClick = onCreateProjectClick,
        onCompleteTask = { taskId ->
            viewModel.completeTask(taskId)
            scope.launch {
                snackbarHostState.showUndoSnackbar(
                    message = completedMsg,
                    undoLabel = undoLabel,
                    onUndo = { viewModel.reopenTask(taskId) }
                )
            }
        },
        onQuickAddClick = onQuickAddClick,
        onChecklistWorkersClick = onChecklistWorkersClick,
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
    modifier: Modifier = Modifier
) {
    if (state.isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(FarmTheme.colors.bg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = FarmTheme.colors.brand)
        }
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
                dateLabel = state.dateLabel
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
                            val formattedProfit = MoneyFormatter.format(proj.netProfitMinor, state.currencyCode)
                            ProjectCard(
                                name = proj.name,
                                type = proj.type,
                                kpiLabel = stringResource(R.string.today_net_profit_label),
                                kpiValue = formattedProfit,
                                sparklinePoints = proj.sparklinePoints,
                                deltaText = proj.deltaText?.let {
                                    MoneyFormatter.format(
                                        amountMinor = (it.toLongOrNull() ?: 0L) * 100L,
                                        currencyCode = state.currencyCode,
                                        showSign = true
                                    )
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
                modifier = Modifier.padding(horizontal = FarmTheme.spacing.screenPadding)
            )
        }

        item(key = "insight") {
            InsightCard(
                projectName = state.topInsightProjectName,
                netMinor = state.topInsightNetMinor,
                currencyCode = state.currencyCode,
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

@Composable
private fun FarmProfitCard(state: TodayUiState, modifier: Modifier = Modifier) {
    val deltaMinor = state.monthNetProfitMinor - state.prevMonthNetProfitMinor
    val dir = when {
        deltaMinor > 0L -> DeltaDirection.GAIN
        deltaMinor < 0L -> DeltaDirection.LOSS
        else -> DeltaDirection.NEUTRAL
    }
    val hasHistory = state.monthIncomeMinor != 0L || state.monthCostMinor != 0L || state.prevMonthNetProfitMinor != 0L
    val heroValue = if (state.monthIncomeMinor == 0L && state.monthCostMinor == 0L) {
        MoneyFormatter.EM_DASH
    } else {
        MoneyFormatter.format(state.monthNetProfitMinor, state.currencyCode)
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
                    DeltaPill(
                        text = MoneyFormatter.format(deltaMinor, state.currencyCode, showSign = true),
                        direction = dir,
                        caption = "vs last mo"
                    )
                }
            }
            MiniIncomeCostColumns(
                incomeMinor = state.monthIncomeMinor,
                costMinor = state.monthCostMinor,
                currencyCode = state.currencyCode
            )
        }
    }
}

@Composable
private fun MiniIncomeCostColumns(incomeMinor: Long, costMinor: Long, currencyCode: String) {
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
                text = MoneyFormatter.formatCompact(incomeMinor, currencyCode),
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
                text = MoneyFormatter.formatCompact(costMinor, currencyCode),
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
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(
                minWidth = FarmTheme.spacing.minTouchTarget,
                minHeight = FarmTheme.spacing.minTouchTarget
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircleOutline,
                contentDescription = null,
                tint = FarmTheme.colors.brand
            )
        }
        Text(text = label, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
    }
}

@Composable
private fun DueTasksSection(tasks: List<TaskItem>, onCompleteTask: (String) -> Unit, modifier: Modifier = Modifier) {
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
                            text = task.dueAt.toString(),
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
private fun AlertsSection(alerts: List<TodayAlert>, modifier: Modifier = Modifier) {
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
                    TodayAlertKind.LOW_STOCK ->
                        stringResource(R.string.today_alert_low_stock, alert.param1, alert.param2, "")

                    TodayAlertKind.OVERDUE_WEIGHING ->
                        stringResource(
                            R.string.today_alert_overdue_weighing,
                            alert.param1.toIntOrNull() ?: 0,
                            alert.param2.toIntOrNull() ?: 14
                        )

                    TodayAlertKind.MILK_WITHDRAWAL ->
                        stringResource(R.string.today_alert_withdrawal, alert.param1, alert.param2)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                    Text(text = text.trim(), style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
                }
            }
        }
    }
}

@Composable
private fun InsightCard(projectName: String?, netMinor: Long?, currencyCode: String, modifier: Modifier = Modifier) {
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
                        MoneyFormatter.format(netMinor, currencyCode)
                    )
                } else {
                    stringResource(R.string.today_insight_empty)
                }
                Text(text = body, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
            }
        }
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
                dateLabel = "Thu, 17 Dec",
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
                        deltaText = "12000",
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

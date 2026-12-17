package com.farmbook.app.feature.projects

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectAccent
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.module.ProjectTab

@Composable
fun ProjectHubRoute(
    onBackClick: () -> Unit,
    onQuickAddForProject: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProjectHubScreen(
        state = state,
        onBackClick = onBackClick,
        onTabSelected = viewModel::selectTab,
        onQuickAddClick = { onQuickAddForProject(viewModel.projectId) },
        modifier = modifier
    )
}

@Composable
fun ProjectHubScreen(
    state: ProjectHubUiState,
    onBackClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val project = state.project
    when {
        state.isLoading -> Box(
            modifier = modifier.fillMaxSize().background(FarmTheme.colors.bg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = FarmTheme.colors.brand)
        }

        project == null -> Box(
            modifier = modifier.fillMaxSize().background(FarmTheme.colors.bg),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(
                title = stringResource(R.string.projects_empty_title),
                message = stringResource(R.string.projects_empty_message),
                ctaText = stringResource(R.string.action_back),
                onCtaClick = onBackClick
            )
        }

        else -> ProjectHubScaffold(
            project = project,
            state = state,
            onBackClick = onBackClick,
            onTabSelected = onTabSelected,
            onQuickAddClick = onQuickAddClick,
            modifier = modifier
        )
    }
}

@Composable
private fun ProjectHubScaffold(
    project: Project,
    state: ProjectHubUiState,
    onBackClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = FarmTheme.projectAccent(project.type)
    val listState = rememberLazyListState()
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onQuickAddClick,
                shape = FarmTheme.shapes.pill,
                containerColor = accent.accent,
                contentColor = accent.onAccent
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.nav_quick_add))
            }
        },
        topBar = {
            ProjectHubTopBar(
                project = project,
                kpis = state.kpis,
                tabs = state.tabs,
                selectedTabIndex = state.selectedTabIndex,
                accent = accent,
                collapsed = collapsed,
                onBackClick = onBackClick,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        val activeTab = state.tabs.getOrNull(state.selectedTabIndex)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
        ) {
            item(key = "hub_summary") {
                FarmCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = activeTab?.let { stringResource(it.labelRes) } ?: project.name,
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                    val pnl = state.pnl
                    Text(
                        text = stringResource(R.string.today_income_label) + ": " +
                            MoneyFormatter.format(pnl?.incomeMinor, state.currencyCode) + " · " +
                            stringResource(R.string.today_cost_label) + ": " +
                            MoneyFormatter.format(pnl?.let { it.expenseMinor + it.labourMinor }, state.currencyCode),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectHubTopBar(
    project: Project,
    kpis: List<HubKpiItem>,
    tabs: List<ProjectTab>,
    selectedTabIndex: Int,
    accent: ProjectAccent,
    collapsed: Boolean,
    onBackClick: () -> Unit,
    onTabSelected: (Int) -> Unit
) {
    val statusLabel = stringResource(
        when (project.status) {
            ProjectStatus.ACTIVE -> R.string.project_status_active
            ProjectStatus.PAUSED -> R.string.project_status_paused
            ProjectStatus.CLOSED -> R.string.project_status_closed
        }
    )
    Column {
        CollapsingAccentTopBar(
            title = project.name,
            subtitle = statusLabel,
            projectType = project.type,
            collapsed = collapsed,
            onBackClick = onBackClick
        ) {
            if (kpis.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    kpis.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                        ) {
                            pair.forEach { kpi ->
                                KpiTile(
                                    label = stringResource(kpi.labelRes),
                                    value = kpi.value,
                                    accentColor = accent.accentStrong,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (tabs.isNotEmpty()) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = FarmTheme.colors.surface,
                contentColor = FarmTheme.colors.ink,
                edgePadding = FarmTheme.spacing.screenPadding,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTabIndex),
                        color = accent.accent,
                        height = 3.dp
                    )
                }
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = index == selectedTabIndex,
                        onClick = { onTabSelected(index) },
                        text = {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = FarmTheme.typography.label,
                                color = if (index ==
                                    selectedTabIndex
                                ) {
                                    accent.accentStrong
                                } else {
                                    FarmTheme.colors.inkMuted
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

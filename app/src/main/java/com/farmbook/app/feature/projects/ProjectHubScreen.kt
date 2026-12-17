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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectAccent
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.module.ProjectTab
import com.farmbook.app.feature.cow.AddAnimalBottomSheet
import com.farmbook.app.feature.cow.AddBreedingBottomSheet
import com.farmbook.app.feature.cow.AddFeedLogBottomSheet
import com.farmbook.app.feature.cow.AddHealthBottomSheet
import com.farmbook.app.feature.cow.CowHubActions
import com.farmbook.app.feature.cow.CowHubUiState
import com.farmbook.app.feature.cow.CowHubViewModel
import com.farmbook.app.feature.cow.LogMilkBottomSheet
import com.farmbook.app.feature.cow.WeighGroupBottomSheet
import com.farmbook.app.feature.cow.cowHubTabItems
import com.farmbook.app.feature.poultry.AddBatchHealthBottomSheet
import com.farmbook.app.feature.poultry.FastDailyLogBottomSheet
import com.farmbook.app.feature.poultry.LogEggsBottomSheet
import com.farmbook.app.feature.poultry.PoultryHubActions
import com.farmbook.app.feature.poultry.PoultryHubUiState
import com.farmbook.app.feature.poultry.PoultryHubViewModel
import com.farmbook.app.feature.poultry.SampleWeighBottomSheet
import com.farmbook.app.feature.poultry.StartBatchBottomSheet
import com.farmbook.app.feature.poultry.poultryHubTabItems
import kotlinx.coroutines.launch

private enum class PoultryHubSheet {
    NONE,
    START_BATCH,
    DAILY_LOG,
    SAMPLE_WEIGH,
    LOG_EGGS,
    ADD_HEALTH,
    TABLE
}

private enum class CowHubSheet {
    NONE,
    ADD_ANIMAL,
    WEIGH_GROUP,
    LOG_MILK,
    ADD_BREEDING,
    ADD_HEALTH,
    ADD_FEED,
    MILK_TABLE,
    MONEY_TABLE
}

@Composable
fun ProjectHubRoute(
    onBackClick: () -> Unit,
    onQuickAddForProject: (String) -> Unit,
    onAnimalClick: (String, String) -> Unit,
    onBatchClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectHubViewModel = hiltViewModel(),
    cowViewModel: CowHubViewModel = hiltViewModel(),
    poultryViewModel: PoultryHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cowState by cowViewModel.uiState.collectAsStateWithLifecycle()
    val poultryState by poultryViewModel.uiState.collectAsStateWithLifecycle()
    ProjectHubScreen(
        state = state,
        cowState = cowState,
        poultryState = poultryState,
        onBackClick = onBackClick,
        onTabSelected = viewModel::selectTab,
        onQuickAddClick = { onQuickAddForProject(viewModel.projectId) },
        onAnimalClick = { animalId -> onAnimalClick(viewModel.projectId, animalId) },
        onBatchClick = { batchId -> onBatchClick(viewModel.projectId, batchId) },
        cowViewModel = cowViewModel,
        poultryViewModel = poultryViewModel,
        modifier = modifier
    )
}

@Composable
fun ProjectHubScreen(
    state: ProjectHubUiState,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    onBackClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onQuickAddClick: () -> Unit,
    onAnimalClick: (String) -> Unit,
    onBatchClick: (String) -> Unit,
    cowViewModel: CowHubViewModel?,
    poultryViewModel: PoultryHubViewModel?,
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
            cowState = cowState,
            poultryState = poultryState,
            onBackClick = onBackClick,
            onTabSelected = onTabSelected,
            onQuickAddClick = onQuickAddClick,
            onAnimalClick = onAnimalClick,
            onBatchClick = onBatchClick,
            cowViewModel = cowViewModel,
            poultryViewModel = poultryViewModel,
            modifier = modifier
        )
    }
}

@Composable
private fun ProjectHubScaffold(
    project: Project,
    state: ProjectHubUiState,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    onBackClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onQuickAddClick: () -> Unit,
    onAnimalClick: (String) -> Unit,
    onBatchClick: (String) -> Unit,
    cowViewModel: CowHubViewModel?,
    poultryViewModel: PoultryHubViewModel?,
    modifier: Modifier = Modifier
) {
    val accent = FarmTheme.projectAccent(project.type)
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var cowSheet by remember { mutableStateOf(CowHubSheet.NONE) }
    var poultrySheet by remember { mutableStateOf(PoultryHubSheet.NONE) }
    var milkPeriod by remember { mutableStateOf(ChartPeriod.D30) }
    var tableRows by remember { mutableStateOf<List<ChartTableRow>>(emptyList()) }
    var tableHeaders by remember { mutableStateOf(Triple("", "", null as String?)) }
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    val animalSavedMsg = stringResource(R.string.cow_animal_saved)
    val milkSavedMsg = stringResource(R.string.cow_milk_saved_batch)
    val breedingSavedMsg = stringResource(R.string.cow_breeding_saved)
    val healthSavedMsg = stringResource(R.string.cow_health_saved)
    val feedSavedMsg = stringResource(R.string.cow_feed_saved)
    val weighGroupDoneMsg = stringResource(R.string.cow_weigh_group_done)
    val batchSavedMsg = stringResource(R.string.poultry_batch_saved)
    val dailySavedMsg = stringResource(R.string.poultry_daily_saved)
    val weighSavedMsg = stringResource(R.string.poultry_weigh_saved)
    val eggsSavedMsg = stringResource(R.string.poultry_eggs_saved)
    val pHealthSavedMsg = stringResource(R.string.poultry_health_saved)

    val cowActions = remember(cowViewModel, onAnimalClick) {
        CowHubActions(
            onAnimalClick = onAnimalClick,
            onOpenAddAnimal = { cowSheet = CowHubSheet.ADD_ANIMAL },
            onOpenWeighGroup = { cowSheet = CowHubSheet.WEIGH_GROUP },
            onOpenLogMilk = { cowSheet = CowHubSheet.LOG_MILK },
            onOpenAddBreeding = { cowSheet = CowHubSheet.ADD_BREEDING },
            onOpenAddHealth = { cowSheet = CowHubSheet.ADD_HEALTH },
            onOpenAddFeed = { cowSheet = CowHubSheet.ADD_FEED },
            onUpdateFilters = { q, mode, sort -> cowViewModel?.updateFilters(query = q, mode = mode, sort = sort) },
            onMilkPeriodSelected = { milkPeriod = it },
            onOpenMilkTable = { rows ->
                tableRows = rows
                cowSheet = CowHubSheet.MILK_TABLE
            },
            onOpenMoneyTable = { rows ->
                tableRows = rows
                cowSheet = CowHubSheet.MONEY_TABLE
            }
        )
    }

    val poultryActions = remember(poultryViewModel, onBatchClick) {
        PoultryHubActions(
            onBatchClick = onBatchClick,
            onOpenStartBatch = { poultrySheet = PoultryHubSheet.START_BATCH },
            onOpenDailyLog = { poultrySheet = PoultryHubSheet.DAILY_LOG },
            onOpenSampleWeigh = { poultrySheet = PoultryHubSheet.SAMPLE_WEIGH },
            onOpenLogEggs = { poultrySheet = PoultryHubSheet.LOG_EGGS },
            onOpenAddHealth = { poultrySheet = PoultryHubSheet.ADD_HEALTH },
            onLoadVaccinePlan = { bId -> poultryViewModel?.loadStandardVaccineSchedule(bId) },
            onToggleHealthDone = { ev -> poultryViewModel?.toggleHealthDone(ev) },
            onStatusFilterChange = { st -> poultryViewModel?.setStatusFilter(st) },
            onOpenTable = { title, primary, secondary, rows ->
                tableHeaders = Triple(title, primary, secondary)
                tableRows = rows
                poultrySheet = PoultryHubSheet.TABLE
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
            when {
                project.type == ProjectModuleType.COW && activeTab != null -> cowHubTabItems(
                    tabKey = activeTab.key,
                    state = cowState,
                    milkPeriod = milkPeriod,
                    actions = cowActions
                )

                project.type == ProjectModuleType.POULTRY && activeTab != null -> poultryHubTabItems(
                    tabKey = activeTab.key,
                    state = poultryState,
                    actions = poultryActions
                )

                else -> item(key = "hub_summary") {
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
                                MoneyFormatter.format(
                                    pnl?.let {
                                        it.expenseMinor + it.labourMinor
                                    },
                                    state.currencyCode
                                ),
                            style = FarmTheme.typography.numericBody,
                            color = FarmTheme.colors.inkMuted
                        )
                    }
                }
            }
        }
    }

    if (cowViewModel != null) {
        CowHubSheetsHost(
            sheet = cowSheet,
            projectId = project.id,
            cowState = cowState,
            tableRows = tableRows,
            onDismiss = { cowSheet = CowHubSheet.NONE },
            onSaveAnimal = { animal ->
                cowViewModel.saveAnimal(animal)
                scope.launch { snackbarHostState.showSnackbar(animalSavedMsg) }
            },
            onSaveGroupWeight = { weight -> cowViewModel.saveWeight(weight) },
            onGroupDone = { scope.launch { snackbarHostState.showSnackbar(weighGroupDoneMsg) } },
            onSaveMilkBatch = { date, entries ->
                cowViewModel.saveMilkBatch(date, entries)
                scope.launch { snackbarHostState.showSnackbar(milkSavedMsg) }
            },
            onSaveBreeding = { ev, tag, name, sex ->
                cowViewModel.saveBreedingEvent(ev, tag, name, sex)
                scope.launch { snackbarHostState.showSnackbar(breedingSavedMsg) }
            },
            onSaveHealth = { ev ->
                cowViewModel.saveHealthEvent(ev)
                scope.launch { snackbarHostState.showSnackbar(healthSavedMsg) }
            },
            onSaveFeed = { log, createExp ->
                cowViewModel.saveFeedLog(log, createExp)
                scope.launch { snackbarHostState.showSnackbar(feedSavedMsg) }
            }
        )
    }

    if (poultryViewModel != null) {
        PoultryHubSheetsHost(
            sheet = poultrySheet,
            projectId = project.id,
            poultryState = poultryState,
            tableHeaders = tableHeaders,
            tableRows = tableRows,
            onDismiss = { poultrySheet = PoultryHubSheet.NONE },
            onSaveBatch = { batch ->
                poultryViewModel.saveBatch(batch)
                scope.launch { snackbarHostState.showSnackbar(batchSavedMsg) }
            },
            onSaveDaily = { daily, feedItemId ->
                poultryViewModel.saveDaily(daily, feedItemId)
                scope.launch { snackbarHostState.showSnackbar(dailySavedMsg) }
            },
            onSaveWeighing = { bId, cnt, kg, list ->
                poultryViewModel.saveWeighing(bId, cnt, kg, list)
                scope.launch { snackbarHostState.showSnackbar(weighSavedMsg) }
            },
            onSaveEggs = { rec ->
                poultryViewModel.saveEggRecord(rec)
                scope.launch { snackbarHostState.showSnackbar(eggsSavedMsg) }
            },
            onSaveHealth = { ev ->
                poultryViewModel.saveHealthEvent(ev)
                scope.launch { snackbarHostState.showSnackbar(pHealthSavedMsg) }
            }
        )
    }
}

@Composable
private fun PoultryHubSheetsHost(
    sheet: PoultryHubSheet,
    projectId: String,
    poultryState: PoultryHubUiState,
    tableHeaders: Triple<String, String, String?>,
    tableRows: List<ChartTableRow>,
    onDismiss: () -> Unit,
    onSaveBatch: (com.farmbook.app.domain.model.Batch) -> Unit,
    onSaveDaily: (com.farmbook.app.domain.model.BatchDaily, String?) -> Unit,
    onSaveWeighing: (String, Int, Double, List<Double>) -> Unit,
    onSaveEggs: (com.farmbook.app.domain.model.EggRecord) -> Unit,
    onSaveHealth: (com.farmbook.app.domain.model.BatchHealthEvent) -> Unit
) {
    when (sheet) {
        PoultryHubSheet.NONE -> Unit

        PoultryHubSheet.START_BATCH -> StartBatchBottomSheet(
            projectId = projectId,
            currencyCode = poultryState.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveBatch
        )

        PoultryHubSheet.DAILY_LOG -> FastDailyLogBottomSheet(
            batches = poultryState.batches,
            existingDailies = poultryState.dailies,
            feedInventory = poultryState.feedInventory,
            preselectedBatchId = null,
            onDismiss = onDismiss,
            onSave = onSaveDaily
        )

        PoultryHubSheet.SAMPLE_WEIGH -> SampleWeighBottomSheet(
            batches = poultryState.batches,
            preselectedBatchId = null,
            onDismiss = onDismiss,
            onSave = onSaveWeighing
        )

        PoultryHubSheet.LOG_EGGS -> LogEggsBottomSheet(
            batches = poultryState.batches,
            currencyCode = poultryState.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveEggs
        )

        PoultryHubSheet.ADD_HEALTH -> AddBatchHealthBottomSheet(
            batches = poultryState.batches,
            currencyCode = poultryState.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveHealth
        )

        PoultryHubSheet.TABLE -> ChartTableBottomSheet(
            title = tableHeaders.first,
            primaryHeader = tableHeaders.second,
            secondaryHeader = tableHeaders.third,
            rows = tableRows,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun CowHubSheetsHost(
    sheet: CowHubSheet,
    projectId: String,
    cowState: CowHubUiState,
    tableRows: List<ChartTableRow>,
    onDismiss: () -> Unit,
    onSaveAnimal: (com.farmbook.app.domain.model.Animal) -> Unit,
    onSaveGroupWeight: (com.farmbook.app.domain.model.AnimalWeight) -> Unit,
    onGroupDone: () -> Unit,
    onSaveMilkBatch: (java.time.LocalDate, Map<String, Pair<Double, Double>>) -> Unit,
    onSaveBreeding: (
        com.farmbook.app.domain.model.BreedingEvent,
        String?,
        String?,
        com.farmbook.app.domain.model.AnimalSex
    ) -> Unit,
    onSaveHealth: (com.farmbook.app.domain.model.HealthEvent) -> Unit,
    onSaveFeed: (com.farmbook.app.domain.model.FeedLog, Boolean) -> Unit
) {
    when (sheet) {
        CowHubSheet.NONE -> Unit

        CowHubSheet.ADD_ANIMAL -> AddAnimalBottomSheet(
            projectId = projectId,
            existingAnimals = cowState.animals,
            currencyCode = cowState.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveAnimal
        )

        CowHubSheet.WEIGH_GROUP -> WeighGroupBottomSheet(
            animals = cowState.filteredRows,
            weightUnit = cowState.weightUnit,
            hapticsEnabled = cowState.hapticsEnabled,
            onDismiss = onDismiss,
            onSaveWeight = onSaveGroupWeight,
            onComplete = { onGroupDone() }
        )

        CowHubSheet.LOG_MILK -> LogMilkBottomSheet(
            candidates = cowState.milkingCandidates,
            milkWithdrawals = cowState.activeMilkWithdrawals,
            onDismiss = onDismiss,
            onSaveBatch = onSaveMilkBatch
        )

        CowHubSheet.ADD_BREEDING -> AddBreedingBottomSheet(
            animals = cowState.animals,
            preselectedAnimalId = null,
            onDismiss = onDismiss,
            onSave = onSaveBreeding
        )

        CowHubSheet.ADD_HEALTH -> AddHealthBottomSheet(
            animals = cowState.animals,
            preselectedAnimalId = null,
            currencyCode = cowState.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveHealth
        )

        CowHubSheet.ADD_FEED -> AddFeedLogBottomSheet(
            projectId = projectId,
            feedInventory = cowState.feedInventory,
            currencyCode = cowState.currencyCode,
            onDismiss = onDismiss,
            onSave = onSaveFeed
        )

        CowHubSheet.MILK_TABLE -> ChartTableBottomSheet(
            title = stringResource(R.string.cow_milk_trend_title),
            primaryHeader = stringResource(R.string.cow_milk_table_litres),
            secondaryHeader = null,
            rows = tableRows,
            onDismiss = onDismiss
        )

        CowHubSheet.MONEY_TABLE -> ChartTableBottomSheet(
            title = stringResource(R.string.pnl_monthly_trend),
            primaryHeader = stringResource(R.string.today_income_label),
            secondaryHeader = stringResource(R.string.today_cost_label),
            rows = tableRows,
            onDismiss = onDismiss
        )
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

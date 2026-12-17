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
import com.farmbook.app.feature.fish.AddFishFeedBottomSheet
import com.farmbook.app.feature.fish.AddHarvestBottomSheet
import com.farmbook.app.feature.fish.AddPondBottomSheet
import com.farmbook.app.feature.fish.AddPondEventBottomSheet
import com.farmbook.app.feature.fish.AddSamplingBottomSheet
import com.farmbook.app.feature.fish.AddWaterTestBottomSheet
import com.farmbook.app.feature.fish.FishHubActions
import com.farmbook.app.feature.fish.FishHubUiState
import com.farmbook.app.feature.fish.FishHubViewModel
import com.farmbook.app.feature.fish.NewCycleBottomSheet
import com.farmbook.app.feature.fish.WaterMetric
import com.farmbook.app.feature.fish.fishHubTabItems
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

private enum class FishHubSheet {
    NONE,
    ADD_POND,
    NEW_CYCLE,
    WATER_TEST,
    SAMPLING,
    FEED,
    EVENT,
    HARVEST,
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

data class HubNavCallbacks(
    val onBackClick: () -> Unit,
    val onTabSelected: (Int) -> Unit,
    val onQuickAddClick: () -> Unit,
    val onAnimalClick: (String) -> Unit,
    val onBatchClick: (String) -> Unit,
    val onPondClick: (String) -> Unit
)

data class HubModuleViewModels(
    val cow: CowHubViewModel? = null,
    val poultry: PoultryHubViewModel? = null,
    val fish: FishHubViewModel? = null
)

@Composable
fun ProjectHubRoute(
    onBackClick: () -> Unit,
    onQuickAddForProject: (String) -> Unit,
    onAnimalClick: (String, String) -> Unit,
    onBatchClick: (String, String) -> Unit,
    onPondClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProjectHubViewModel = hiltViewModel(),
    cowViewModel: CowHubViewModel = hiltViewModel(),
    poultryViewModel: PoultryHubViewModel = hiltViewModel(),
    fishViewModel: FishHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cowState by cowViewModel.uiState.collectAsStateWithLifecycle()
    val poultryState by poultryViewModel.uiState.collectAsStateWithLifecycle()
    val fishState by fishViewModel.uiState.collectAsStateWithLifecycle()
    val callbacks = remember(
        viewModel.projectId,
        onBackClick,
        onQuickAddForProject,
        onAnimalClick,
        onBatchClick,
        onPondClick
    ) {
        HubNavCallbacks(
            onBackClick = onBackClick,
            onTabSelected = viewModel::selectTab,
            onQuickAddClick = { onQuickAddForProject(viewModel.projectId) },
            onAnimalClick = { animalId -> onAnimalClick(viewModel.projectId, animalId) },
            onBatchClick = { batchId -> onBatchClick(viewModel.projectId, batchId) },
            onPondClick = { pondId -> onPondClick(viewModel.projectId, pondId) }
        )
    }
    ProjectHubScreen(
        state = state,
        cowState = cowState,
        poultryState = poultryState,
        fishState = fishState,
        callbacks = callbacks,
        moduleViewModels = HubModuleViewModels(cowViewModel, poultryViewModel, fishViewModel),
        modifier = modifier
    )
}

@Composable
fun ProjectHubScreen(
    state: ProjectHubUiState,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    fishState: FishHubUiState,
    callbacks: HubNavCallbacks,
    moduleViewModels: HubModuleViewModels,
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
                onCtaClick = callbacks.onBackClick
            )
        }

        else -> ProjectHubScaffold(
            project = project,
            state = state,
            cowState = cowState,
            poultryState = poultryState,
            fishState = fishState,
            callbacks = callbacks,
            moduleViewModels = moduleViewModels,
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
    fishState: FishHubUiState,
    callbacks: HubNavCallbacks,
    moduleViewModels: HubModuleViewModels,
    modifier: Modifier = Modifier
) {
    val accent = FarmTheme.projectAccent(project.type)
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var cowSheet by remember { mutableStateOf(CowHubSheet.NONE) }
    var poultrySheet by remember { mutableStateOf(PoultryHubSheet.NONE) }
    var fishSheet by remember { mutableStateOf(FishHubSheet.NONE) }
    var milkPeriod by remember { mutableStateOf(ChartPeriod.D30) }
    var waterMetric by remember { mutableStateOf(WaterMetric.DO) }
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
    val pondSavedMsg = stringResource(R.string.fish_pond_saved)
    val cycleSavedMsg = stringResource(R.string.fish_cycle_saved)
    val waterSavedMsg = stringResource(R.string.fish_water_saved)
    val sampleSavedMsg = stringResource(R.string.fish_sample_saved)
    val fishFeedSavedMsg = stringResource(R.string.fish_feed_saved)
    val pondEventSavedMsg = stringResource(R.string.fish_event_saved)
    val harvestSavedMsg = stringResource(R.string.fish_harvest_saved)

    val cowActions = remember(moduleViewModels.cow, callbacks.onAnimalClick) {
        CowHubActions(
            onAnimalClick = callbacks.onAnimalClick,
            onOpenAddAnimal = { cowSheet = CowHubSheet.ADD_ANIMAL },
            onOpenWeighGroup = { cowSheet = CowHubSheet.WEIGH_GROUP },
            onOpenLogMilk = { cowSheet = CowHubSheet.LOG_MILK },
            onOpenAddBreeding = { cowSheet = CowHubSheet.ADD_BREEDING },
            onOpenAddHealth = { cowSheet = CowHubSheet.ADD_HEALTH },
            onOpenAddFeed = { cowSheet = CowHubSheet.ADD_FEED },
            onUpdateFilters = { q, mode, sort ->
                moduleViewModels.cow?.updateFilters(query = q, mode = mode, sort = sort)
            },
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

    val poultryActions = remember(moduleViewModels.poultry, callbacks.onBatchClick) {
        PoultryHubActions(
            onBatchClick = callbacks.onBatchClick,
            onOpenStartBatch = { poultrySheet = PoultryHubSheet.START_BATCH },
            onOpenDailyLog = { poultrySheet = PoultryHubSheet.DAILY_LOG },
            onOpenSampleWeigh = { poultrySheet = PoultryHubSheet.SAMPLE_WEIGH },
            onOpenLogEggs = { poultrySheet = PoultryHubSheet.LOG_EGGS },
            onOpenAddHealth = { poultrySheet = PoultryHubSheet.ADD_HEALTH },
            onLoadVaccinePlan = { bId -> moduleViewModels.poultry?.loadStandardVaccineSchedule(bId) },
            onToggleHealthDone = { ev -> moduleViewModels.poultry?.toggleHealthDone(ev) },
            onStatusFilterChange = { st -> moduleViewModels.poultry?.setStatusFilter(st) },
            onOpenTable = { title, primary, secondary, rows ->
                tableHeaders = Triple(title, primary, secondary)
                tableRows = rows
                poultrySheet = PoultryHubSheet.TABLE
            }
        )
    }

    val fishActions = remember(callbacks.onPondClick) {
        FishHubActions(
            onPondClick = callbacks.onPondClick,
            onOpenAddPond = { fishSheet = FishHubSheet.ADD_POND },
            onOpenNewCycle = { fishSheet = FishHubSheet.NEW_CYCLE },
            onOpenWaterTest = { fishSheet = FishHubSheet.WATER_TEST },
            onOpenSampling = { fishSheet = FishHubSheet.SAMPLING },
            onOpenFishFeed = { fishSheet = FishHubSheet.FEED },
            onOpenPondEvent = { fishSheet = FishHubSheet.EVENT },
            onOpenHarvest = { fishSheet = FishHubSheet.HARVEST },
            onSelectWaterMetric = { waterMetric = it },
            onOpenTable = { title, primary, secondary, rows ->
                tableHeaders = Triple(title, primary, secondary)
                tableRows = rows
                fishSheet = FishHubSheet.TABLE
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = callbacks.onQuickAddClick,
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
                onBackClick = callbacks.onBackClick,
                onTabSelected = callbacks.onTabSelected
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
            renderHubTabItems(
                project = project,
                activeTab = activeTab,
                state = state,
                cowState = cowState,
                poultryState = poultryState,
                fishState = fishState,
                milkPeriod = milkPeriod,
                waterMetric = waterMetric,
                cowActions = cowActions,
                poultryActions = poultryActions,
                fishActions = fishActions
            )
        }
    }

    ProjectHubSheetsOverlay(
        project = project,
        moduleViewModels = moduleViewModels,
        cowSheet = cowSheet,
        poultrySheet = poultrySheet,
        fishSheet = fishSheet,
        cowState = cowState,
        poultryState = poultryState,
        fishState = fishState,
        tableHeaders = tableHeaders,
        tableRows = tableRows,
        snackbarHostState = snackbarHostState,
        scope = scope,
        onDismissCow = { cowSheet = CowHubSheet.NONE },
        onDismissPoultry = { poultrySheet = PoultryHubSheet.NONE },
        onDismissFish = { fishSheet = FishHubSheet.NONE },
        msgs = ProjectHubMessages(
            animalSaved = animalSavedMsg,
            milkSaved = milkSavedMsg,
            breedingSaved = breedingSavedMsg,
            healthSaved = healthSavedMsg,
            feedSaved = feedSavedMsg,
            weighGroupDone = weighGroupDoneMsg,
            batchSaved = batchSavedMsg,
            dailySaved = dailySavedMsg,
            weighSaved = weighSavedMsg,
            eggsSaved = eggsSavedMsg,
            pHealthSaved = pHealthSavedMsg
        )
    )
}

private data class ProjectHubMessages(
    val animalSaved: String,
    val milkSaved: String,
    val breedingSaved: String,
    val healthSaved: String,
    val feedSaved: String,
    val weighGroupDone: String,
    val batchSaved: String,
    val dailySaved: String,
    val weighSaved: String,
    val eggsSaved: String,
    val pHealthSaved: String
)

private fun androidx.compose.foundation.lazy.LazyListScope.renderHubTabItems(
    project: Project,
    activeTab: ProjectTab?,
    state: ProjectHubUiState,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    fishState: FishHubUiState,
    milkPeriod: ChartPeriod,
    waterMetric: WaterMetric,
    cowActions: CowHubActions,
    poultryActions: PoultryHubActions,
    fishActions: FishHubActions
) {
    if (activeTab == null) return
    when (project.type) {
        ProjectModuleType.COW -> cowHubTabItems(
            tabKey = activeTab.key,
            state = cowState,
            milkPeriod = milkPeriod,
            actions = cowActions
        )

        ProjectModuleType.POULTRY -> poultryHubTabItems(
            tabKey = activeTab.key,
            state = poultryState,
            actions = poultryActions
        )

        ProjectModuleType.FISH -> fishHubTabItems(
            tabKey = activeTab.key,
            state = fishState,
            selectedWaterMetric = waterMetric,
            actions = fishActions
        )

        ProjectModuleType.CROP -> item(key = "hub_summary") {
            HubFallbackSummaryCard(activeTab = activeTab, state = state)
        }
    }
}

@Composable
private fun HubFallbackSummaryCard(activeTab: ProjectTab, state: ProjectHubUiState) {
    FarmCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(activeTab.labelRes),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        val pnl = state.pnl
        val expensePlusLabour = pnl?.let { it.expenseMinor + it.labourMinor }
        Text(
            text = stringResource(R.string.today_income_label) + ": " +
                MoneyFormatter.format(pnl?.incomeMinor, state.currencyCode) + " · " +
                stringResource(R.string.today_cost_label) + ": " +
                MoneyFormatter.format(expensePlusLabour, state.currencyCode),
            style = FarmTheme.typography.numericBody,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@Composable
private fun ProjectHubSheetsOverlay(
    project: Project,
    moduleViewModels: HubModuleViewModels,
    cowSheet: CowHubSheet,
    poultrySheet: PoultryHubSheet,
    fishSheet: FishHubSheet,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    fishState: FishHubUiState,
    tableHeaders: Triple<String, String, String?>,
    tableRows: List<ChartTableRow>,
    snackbarHostState: SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope,
    onDismissCow: () -> Unit,
    onDismissPoultry: () -> Unit,
    onDismissFish: () -> Unit,
    msgs: ProjectHubMessages
) {
    moduleViewModels.cow?.let { cowViewModel ->
        CowHubSheetsHost(
            sheet = cowSheet,
            projectId = project.id,
            cowState = cowState,
            tableRows = tableRows,
            onDismiss = onDismissCow,
            onSaveAnimal = { animal ->
                cowViewModel.saveAnimal(animal)
                scope.launch { snackbarHostState.showSnackbar(msgs.animalSaved) }
            },
            onSaveGroupWeight = { weight -> cowViewModel.saveWeight(weight) },
            onGroupDone = { scope.launch { snackbarHostState.showSnackbar(msgs.weighGroupDone) } },
            onSaveMilkBatch = { date, entries ->
                cowViewModel.saveMilkBatch(date, entries)
                scope.launch { snackbarHostState.showSnackbar(msgs.milkSaved) }
            },
            onSaveBreeding = { ev, tag, name, sex ->
                cowViewModel.saveBreedingEvent(ev, tag, name, sex)
                scope.launch { snackbarHostState.showSnackbar(msgs.breedingSaved) }
            },
            onSaveHealth = { ev ->
                cowViewModel.saveHealthEvent(ev)
                scope.launch { snackbarHostState.showSnackbar(msgs.healthSaved) }
            },
            onSaveFeed = { log, createExp ->
                cowViewModel.saveFeedLog(log, createExp)
                scope.launch { snackbarHostState.showSnackbar(msgs.feedSaved) }
            }
        )
    }

    moduleViewModels.poultry?.let { poultryViewModel ->
        PoultryHubSheetsHost(
            sheet = poultrySheet,
            projectId = project.id,
            poultryState = poultryState,
            tableHeaders = tableHeaders,
            tableRows = tableRows,
            onDismiss = onDismissPoultry,
            onSaveBatch = { batch ->
                poultryViewModel.saveBatch(batch)
                scope.launch { snackbarHostState.showSnackbar(msgs.batchSaved) }
            },
            onSaveDaily = { daily, feedItemId ->
                poultryViewModel.saveDaily(daily, feedItemId)
                scope.launch { snackbarHostState.showSnackbar(msgs.dailySaved) }
            },
            onSaveWeighing = { bId, cnt, kg, list ->
                poultryViewModel.saveWeighing(bId, cnt, kg, list)
                scope.launch { snackbarHostState.showSnackbar(msgs.weighSaved) }
            },
            onSaveEggs = { rec ->
                poultryViewModel.saveEggRecord(rec)
                scope.launch { snackbarHostState.showSnackbar(msgs.eggsSaved) }
            },
            onSaveHealth = { ev ->
                poultryViewModel.saveHealthEvent(ev)
                scope.launch { snackbarHostState.showSnackbar(msgs.pHealthSaved) }
            }
        )
    }

    moduleViewModels.fish?.let { fishVm ->
        FishHubSheetsHost(
            sheet = fishSheet,
            projectId = project.id,
            fishState = fishState,
            fishViewModel = fishVm,
            tableHeaders = tableHeaders,
            tableRows = tableRows,
            snackbarHostState = snackbarHostState,
            onDismiss = onDismissFish
        )
    }
}

@Composable
private fun FishHubSheetsHost(
    sheet: FishHubSheet,
    projectId: String,
    fishState: FishHubUiState,
    fishViewModel: FishHubViewModel,
    tableHeaders: Triple<String, String, String?>,
    tableRows: List<ChartTableRow>,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val pondSavedMsg = stringResource(R.string.fish_pond_saved)
    val cycleSavedMsg = stringResource(R.string.fish_cycle_saved)
    val waterSavedMsg = stringResource(R.string.fish_water_saved)
    val sampleSavedMsg = stringResource(R.string.fish_sample_saved)
    val fishFeedSavedMsg = stringResource(R.string.fish_feed_saved)
    val pondEventSavedMsg = stringResource(R.string.fish_event_saved)
    val harvestSavedMsg = stringResource(R.string.fish_harvest_saved)

    when (sheet) {
        FishHubSheet.NONE -> Unit

        FishHubSheet.ADD_POND -> AddPondBottomSheet(
            projectId = projectId,
            defaultAreaUnit = fishState.areaUnit,
            onDismiss = onDismiss,
            onSave = { p ->
                fishViewModel.savePond(p)
                scope.launch { snackbarHostState.showSnackbar(pondSavedMsg) }
            }
        )

        FishHubSheet.NEW_CYCLE -> NewCycleBottomSheet(
            ponds = fishState.ponds,
            preselectedPondId = null,
            currencyCode = fishState.currencyCode,
            onDismiss = onDismiss,
            onSave = { c, s ->
                fishViewModel.saveCycleWithStocking(c, s)
                scope.launch { snackbarHostState.showSnackbar(cycleSavedMsg) }
            }
        )

        FishHubSheet.WATER_TEST -> AddWaterTestBottomSheet(
            ponds = fishState.ponds,
            preselectedPondId = null,
            onDismiss = onDismiss,
            onSave = { w ->
                fishViewModel.saveWaterTest(w)
                scope.launch { snackbarHostState.showSnackbar(waterSavedMsg) }
            }
        )

        FishHubSheet.SAMPLING -> AddSamplingBottomSheet(
            cycles = fishState.cycles,
            preselectedCycleId = null,
            onDismiss = onDismiss,
            onSave = { cId, cnt, kg, surv ->
                fishViewModel.saveSampling(cId, cnt, kg, surv)
                scope.launch { snackbarHostState.showSnackbar(sampleSavedMsg) }
            }
        )

        FishHubSheet.FEED -> AddFishFeedBottomSheet(
            cycles = fishState.cycles,
            feedInventory = fishState.feedInventory,
            currencyCode = fishState.currencyCode,
            onDismiss = onDismiss,
            onSave = { log, createExp ->
                fishViewModel.saveFeedLog(log, createExp)
                scope.launch { snackbarHostState.showSnackbar(fishFeedSavedMsg) }
            }
        )

        FishHubSheet.EVENT -> AddPondEventBottomSheet(
            cycles = fishState.cycles,
            currencyCode = fishState.currencyCode,
            onDismiss = onDismiss,
            onSave = { ev ->
                fishViewModel.savePondEvent(ev)
                scope.launch { snackbarHostState.showSnackbar(pondEventSavedMsg) }
            }
        )

        FishHubSheet.HARVEST -> AddHarvestBottomSheet(
            cycles = fishState.cycles,
            currencyCode = fishState.currencyCode,
            onDismiss = onDismiss,
            onSave = { h, final ->
                fishViewModel.saveHarvest(h, final)
                scope.launch { snackbarHostState.showSnackbar(harvestSavedMsg) }
            }
        )

        FishHubSheet.TABLE -> ChartTableBottomSheet(
            title = tableHeaders.first,
            primaryHeader = tableHeaders.second,
            secondaryHeader = tableHeaders.third,
            rows = tableRows,
            onDismiss = onDismiss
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

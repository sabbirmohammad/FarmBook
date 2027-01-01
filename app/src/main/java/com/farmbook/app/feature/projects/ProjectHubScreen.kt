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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarState
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectAccent
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.ProjectStatus
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.TargetCurve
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
import com.farmbook.app.feature.crop.AddCropActivityBottomSheet
import com.farmbook.app.feature.crop.AddCropHarvestBottomSheet
import com.farmbook.app.feature.crop.AddPlotBottomSheet
import com.farmbook.app.feature.crop.AddRainfallBottomSheet
import com.farmbook.app.feature.crop.AddScoutingBottomSheet
import com.farmbook.app.feature.crop.AddSoilTestBottomSheet
import com.farmbook.app.feature.crop.CropHubActions
import com.farmbook.app.feature.crop.CropHubUiState
import com.farmbook.app.feature.crop.CropHubViewModel
import com.farmbook.app.feature.crop.NewCropCycleBottomSheet
import com.farmbook.app.feature.crop.cropHubTabItems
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
import com.farmbook.app.feature.routines.RoutineDraft
import com.farmbook.app.feature.routines.RoutineSheetState
import com.farmbook.app.feature.routines.RoutineSheetsHost
import com.farmbook.app.feature.routines.RoutinesUiState
import com.farmbook.app.feature.routines.RoutinesViewModel
import com.farmbook.app.feature.routines.categoriesForSector
import com.farmbook.app.feature.routines.toDraft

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

private enum class CropHubSheet {
    NONE,
    ADD_PLOT,
    NEW_CYCLE,
    LOG_ACTIVITY,
    LOG_SCOUTING,
    LOG_RAINFALL,
    ADD_SOIL,
    RECORD_HARVEST,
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
    val onSubTabSelected: (String, String) -> Unit = { _, _ -> },
    val onQuickAddClick: () -> Unit,
    val onAnimalClick: (String) -> Unit,
    val onBatchClick: (String) -> Unit,
    val onPondClick: (String) -> Unit,
    val onPlotClick: (String) -> Unit,
    val onOpenRoutines: () -> Unit = {}
)

data class HubModuleViewModels(
    val cow: CowHubViewModel? = null,
    val poultry: PoultryHubViewModel? = null,
    val fish: FishHubViewModel? = null,
    val crop: CropHubViewModel? = null,
    val stock: ProjectStockViewModel? = null,
    val routines: RoutinesViewModel? = null
)

@Composable
fun ProjectHubRoute(
    onBackClick: () -> Unit,
    onQuickAddForProject: (String) -> Unit,
    onAnimalClick: (String, String) -> Unit,
    onBatchClick: (String, String) -> Unit,
    onPondClick: (String, String) -> Unit,
    onPlotClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    initialTabKey: String? = null,
    onOpenRoutines: (ProjectModuleType, String) -> Unit = { _, _ -> },
    viewModel: ProjectHubViewModel = hiltViewModel(),
    cowViewModel: CowHubViewModel = hiltViewModel(),
    poultryViewModel: PoultryHubViewModel = hiltViewModel(),
    fishViewModel: FishHubViewModel = hiltViewModel(),
    cropViewModel: CropHubViewModel = hiltViewModel(),
    stockViewModel: ProjectStockViewModel = hiltViewModel(),
    routinesViewModel: RoutinesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cowState by cowViewModel.uiState.collectAsStateWithLifecycle()
    val poultryState by poultryViewModel.uiState.collectAsStateWithLifecycle()
    val fishState by fishViewModel.uiState.collectAsStateWithLifecycle()
    val cropState by cropViewModel.uiState.collectAsStateWithLifecycle()
    val stockState by stockViewModel.uiState.collectAsStateWithLifecycle()
    val routinesState by routinesViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialTabKey) {
        if (!initialTabKey.isNullOrBlank()) viewModel.selectTabByKey(initialTabKey)
    }

    LaunchedEffect(state.project?.id, state.project?.type) {
        state.project?.let { proj -> routinesViewModel.lockToProject(proj.type, proj.id) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                routinesViewModel.refreshExactAlarmPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val callbacks = remember(
        viewModel.projectId,
        onBackClick,
        onQuickAddForProject,
        onAnimalClick,
        onBatchClick,
        onPondClick,
        onPlotClick,
        onOpenRoutines,
        state.project?.type
    ) {
        HubNavCallbacks(
            onBackClick = onBackClick,
            onTabSelected = viewModel::selectTab,
            onSubTabSelected = viewModel::selectSubTab,
            onQuickAddClick = { onQuickAddForProject(viewModel.projectId) },
            onAnimalClick = { animalId -> onAnimalClick(viewModel.projectId, animalId) },
            onBatchClick = { batchId -> onBatchClick(viewModel.projectId, batchId) },
            onPondClick = { pondId -> onPondClick(viewModel.projectId, pondId) },
            onPlotClick = { plotId -> onPlotClick(viewModel.projectId, plotId) },
            onOpenRoutines = { viewModel.selectTabByKey("routines") }
        )
    }
    ProjectHubScreen(
        state = state,
        extraStates = HubModuleStates(
            cow = cowState,
            poultry = poultryState,
            fish = fishState,
            crop = cropState,
            stock = stockState,
            routines = routinesState
        ),
        callbacks = callbacks,
        moduleViewModels = HubModuleViewModels(
            cowViewModel,
            poultryViewModel,
            fishViewModel,
            cropViewModel,
            stockViewModel,
            routinesViewModel
        ),
        modifier = modifier
    )
}

@Composable
fun ProjectHubScreen(
    state: ProjectHubUiState,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    fishState: FishHubUiState,
    cropState: CropHubUiState,
    callbacks: HubNavCallbacks,
    moduleViewModels: HubModuleViewModels,
    modifier: Modifier = Modifier
) {
    ProjectHubScreen(
        state = state,
        extraStates = HubModuleStates(cowState, poultryState, fishState, cropState),
        callbacks = callbacks,
        moduleViewModels = moduleViewModels,
        modifier = modifier
    )
}

@Composable
private fun ProjectHubScreen(
    state: ProjectHubUiState,
    extraStates: HubModuleStates,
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
            extraStates = extraStates,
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
    extraStates: HubModuleStates,
    callbacks: HubNavCallbacks,
    moduleViewModels: HubModuleViewModels,
    modifier: Modifier = Modifier
) {
    val cowState = extraStates.cow
    val poultryState = extraStates.poultry
    val fishState = extraStates.fish
    val cropState = extraStates.crop
    val accent = FarmTheme.projectAccent(project.type)
    val cfg = FarmTheme.formatConfig
    val resources = LocalResources.current
    val listState = rememberLazyListState()
    val snackbarState = rememberFarmSnackbarState()
    var cowSheet by remember { mutableStateOf(CowHubSheet.NONE) }
    var poultrySheet by remember { mutableStateOf(PoultryHubSheet.NONE) }
    var fishSheet by remember { mutableStateOf(FishHubSheet.NONE) }
    var cropSheet by remember { mutableStateOf(CropHubSheet.NONE) }
    var showAddStockSheet by remember { mutableStateOf(false) }
    var stockMovementTarget by remember { mutableStateOf<Pair<InventoryItem, StockReason>?>(null) }
    var routineSheetState by remember { mutableStateOf<RoutineSheetState>(RoutineSheetState.Closed) }
    var editingCowCurve by remember { mutableStateOf<TargetCurve?>(null) }
    var editingPoultryCurve by remember { mutableStateOf<StandardCurve?>(null) }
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
    val stockSavedMsg = stringResource(R.string.inv_saved_msg)
    val routineSavedMsg = stringResource(R.string.routine_saved_msg)
    val routineDeletedMsg = stringResource(R.string.routine_deleted_msg)
    val curveSavedMsg = stringResource(R.string.settings_curve_saved)

    val cowActions = remember(moduleViewModels.cow, callbacks.onAnimalClick, callbacks.onOpenRoutines) {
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
            onUpdateStatusFilter = { st ->
                moduleViewModels.cow?.updateFilters(status = st)
            },
            onMilkPeriodSelected = { milkPeriod = it },
            onOpenMilkTable = { rows ->
                tableRows = rows
                cowSheet = CowHubSheet.MILK_TABLE
            },
            onOpenMoneyTable = { rows ->
                tableRows = rows
                cowSheet = CowHubSheet.MONEY_TABLE
            },
            onOpenRoutines = callbacks.onOpenRoutines,
            onEditTargetCurve = { curve -> editingCowCurve = curve }
        )
    }

    val poultryActions = remember(moduleViewModels.poultry, callbacks.onBatchClick, callbacks.onOpenRoutines) {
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
            },
            onOpenRoutines = callbacks.onOpenRoutines,
            onEditStandardCurve = { curve -> editingPoultryCurve = curve }
        )
    }

    val fishActions = remember(callbacks.onPondClick, callbacks.onOpenRoutines) {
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
            },
            onOpenRoutines = callbacks.onOpenRoutines
        )
    }

    val cropActions = rememberCropHubActions(
        onPlotClick = callbacks.onPlotClick,
        onOpenSheet = { cropSheet = it },
        onOpenTable = { title, primary, secondary, rows ->
            tableHeaders = Triple(title, primary, secondary)
            tableRows = rows
            cropSheet = CropHubSheet.TABLE
        },
        onOpenRoutines = callbacks.onOpenRoutines
    )

    val fishWaterAlertCount = remember(fishState.snapshots) {
        fishState.snapshots.count { it.hasWaterAlert }
    }
    val tabBadges = remember(
        project.type,
        cowState.overdueWeighingCount,
        fishWaterAlertCount,
        extraStates.routines.dueCount,
        extraStates.stock.balances
    ) {
        computeHubTabBadges(
            type = project.type,
            cowOverdueCount = cowState.overdueWeighingCount,
            fishWaterAlertCount = fishWaterAlertCount,
            dueRoutinesCount = extraStates.routines.dueCount,
            lowStockCount = extraStates.stock.balances.count { it.isLowStock }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmSnackbarHost(state = snackbarState) },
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
                tabBadges = tabBadges,
                cfg = cfg,
                accent = accent,
                collapsed = collapsed,
                onBackClick = callbacks.onBackClick,
                onTabSelected = callbacks.onTabSelected
            )
        }
    ) { innerPadding ->
        val activeTab = state.tabs.getOrNull(state.selectedTabIndex)
        val stockActions = ProjectStockTabActions(
            onOpenAddItem = { showAddStockSheet = true },
            onAddStock = { item -> stockMovementTarget = item to StockReason.PURCHASE },
            onUseStock = { item -> stockMovementTarget = item to StockReason.USAGE }
        )
        val routinesVm = moduleViewModels.routines
        val routineActions = ProjectRoutinesTabActions(
            onOpenCategoryPicker = { routineSheetState = RoutineSheetState.CategoryPicker },
            onToggleDueOnly = { routinesVm?.setDueOnlyFilter(!extraStates.routines.dueOnlyFilter) },
            onOpenTemplates = { routineSheetState = RoutineSheetState.TemplatesCatalog },
            onClearFilters = { routinesVm?.clearFilters() },
            onOpenCreate = {
                val cats = categoriesForSector(project.type)
                routineSheetState = RoutineSheetState.Form(
                    RoutineDraft(
                        sector = project.type,
                        projectId = project.id,
                        category = extraStates.routines.selectedCategoryFilter ?: cats.first()
                    )
                )
            },
            onOpenExactAlarmRationale = { routineSheetState = RoutineSheetState.ExactAlarmRationale },
            onMarkDone = { routine ->
                routinesVm?.markDone(routine.id) { updated ->
                    val nextText = AppFormatter.formatDateMillis(
                        updated?.nextDueAtMillis,
                        cfg,
                        DateStyle.SHORT,
                        includeTime = true
                    )
                    snackbarState.show(
                        resources.getString(R.string.routine_done_msg_fmt, nextText),
                        FarmSnackbarTone.SUCCESS
                    )
                }
            },
            onOpenSnooze = { routine -> routineSheetState = RoutineSheetState.SnoozeChoice(routine) },
            onOpenRowActions = { routine -> routineSheetState = RoutineSheetState.RowActions(routine) },
            onToggleActive = { id, active -> routinesVm?.toggleActive(id, active) }
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("hub_tab_list"),
            contentPadding = PaddingValues(
                start = FarmTheme.spacing.screenPadding,
                top = FarmTheme.spacing.screenPadding,
                end = FarmTheme.spacing.screenPadding,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
        ) {
            renderHubTabItems(
                project = project,
                activeTab = activeTab,
                selectedSubTabs = state.selectedSubTabs,
                onSelectSubTab = callbacks.onSubTabSelected,
                states = extraStates,
                actions = HubModuleActions(
                    cowActions,
                    poultryActions,
                    fishActions,
                    cropActions,
                    stockActions,
                    routineActions
                ),
                milkPeriod = milkPeriod,
                waterMetric = waterMetric,
                cfg = cfg,
                accentColor = accent.accentStrong
            )
        }
    }

    ProjectHubSheetsOverlay(
        project = project,
        moduleViewModels = moduleViewModels,
        cowSheet = cowSheet,
        poultrySheet = poultrySheet,
        fishSheet = fishSheet,
        cropSheet = cropSheet,
        cowState = cowState,
        poultryState = poultryState,
        fishState = fishState,
        cropState = cropState,
        tableHeaders = tableHeaders,
        tableRows = tableRows,
        snackbarState = snackbarState,
        onDismissCow = { cowSheet = CowHubSheet.NONE },
        onDismissPoultry = { poultrySheet = PoultryHubSheet.NONE },
        onDismissFish = { fishSheet = FishHubSheet.NONE },
        onDismissCrop = { cropSheet = CropHubSheet.NONE },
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

    moduleViewModels.stock?.let { stockVm ->
        ProjectStockSheetsHost(
            project = project,
            stockState = extraStates.stock,
            showAddItem = showAddStockSheet,
            movementTarget = stockMovementTarget,
            cfg = cfg,
            onDismissAddItem = { showAddStockSheet = false },
            onDismissMovement = { stockMovementTarget = null },
            onAddItem = { name, cat, unit, min ->
                stockVm.addItem(name, cat, unit, min)
                snackbarState.show(stockSavedMsg, FarmSnackbarTone.SUCCESS)
            },
            onRecordMovement = { item, qty, cost, reason ->
                stockVm.recordMovement(item, qty, cost, reason, cfg)
                snackbarState.show(stockSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )
    }

    moduleViewModels.routines?.let { routinesVm ->
        RoutineSheetsHost(
            activeSheet = routineSheetState,
            state = extraStates.routines,
            cfg = cfg,
            savedMsg = routineSavedMsg,
            deletedMsg = routineDeletedMsg,
            onDismiss = { routineSheetState = RoutineSheetState.Closed },
            onSelectSector = routinesVm::setSectorFilter,
            onSelectCategory = routinesVm::setCategoryFilter,
            onOpenDraftForm = { draft ->
                routineSheetState = RoutineSheetState.Form(
                    draft.copy(sector = project.type, projectId = project.id)
                )
            },
            onEditSheet = { r -> routineSheetState = RoutineSheetState.Form(r.toDraft()) },
            onConfirmDeleteSheet = { r -> routineSheetState = RoutineSheetState.ConfirmDelete(r) },
            viewModel = routinesVm,
            onShowSnackbar = { msg, tone -> snackbarState.show(msg, tone) },
            lockedProject = project
        )
    }

    ProjectTargetCurveSheetsHost(
        editingCowCurve = editingCowCurve,
        cowWeightUnit = cowState.weightUnit,
        editingPoultryCurve = editingPoultryCurve,
        cfg = cfg,
        onDismissCow = { editingCowCurve = null },
        onSaveCowCurve = { curve, newKg ->
            moduleViewModels.cow?.saveTargetCurve(curve, newKg)
            snackbarState.show(curveSavedMsg, FarmSnackbarTone.SUCCESS)
        },
        onDismissPoultry = { editingPoultryCurve = null },
        onSavePoultryCurve = { curve, newG ->
            moduleViewModels.poultry?.saveProjectStandardCurve(curve, newG)
            snackbarState.show(curveSavedMsg, FarmSnackbarTone.SUCCESS)
        }
    )
}

@Composable
private fun rememberCropHubActions(
    onPlotClick: (String) -> Unit,
    onOpenSheet: (CropHubSheet) -> Unit,
    onOpenTable: (String, String, String?, List<ChartTableRow>) -> Unit,
    onOpenRoutines: () -> Unit
): CropHubActions = remember(onPlotClick, onOpenRoutines) {
    CropHubActions(
        onPlotClick = onPlotClick,
        onOpenAddPlot = { onOpenSheet(CropHubSheet.ADD_PLOT) },
        onOpenNewCycle = { onOpenSheet(CropHubSheet.NEW_CYCLE) },
        onOpenLogActivity = { onOpenSheet(CropHubSheet.LOG_ACTIVITY) },
        onOpenLogScouting = { onOpenSheet(CropHubSheet.LOG_SCOUTING) },
        onOpenLogRainfall = { onOpenSheet(CropHubSheet.LOG_RAINFALL) },
        onOpenAddSoilTest = { onOpenSheet(CropHubSheet.ADD_SOIL) },
        onOpenRecordHarvest = { onOpenSheet(CropHubSheet.RECORD_HARVEST) },
        onOpenTable = onOpenTable,
        onOpenRoutines = onOpenRoutines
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

private data class HubModuleStates(
    val cow: CowHubUiState,
    val poultry: PoultryHubUiState,
    val fish: FishHubUiState,
    val crop: CropHubUiState,
    val stock: ProjectStockUiState = ProjectStockUiState(),
    val routines: RoutinesUiState = RoutinesUiState()
)

private data class HubModuleActions(
    val cow: CowHubActions,
    val poultry: PoultryHubActions,
    val fish: FishHubActions,
    val crop: CropHubActions,
    val stock: ProjectStockTabActions = ProjectStockTabActions(),
    val routines: ProjectRoutinesTabActions = ProjectRoutinesTabActions()
)

private fun androidx.compose.foundation.lazy.LazyListScope.renderHubTabItems(
    project: Project,
    activeTab: ProjectTab?,
    selectedSubTabs: Map<String, String>,
    onSelectSubTab: (String, String) -> Unit,
    states: HubModuleStates,
    actions: HubModuleActions,
    milkPeriod: ChartPeriod,
    waterMetric: WaterMetric,
    cfg: FormatConfig,
    accentColor: androidx.compose.ui.graphics.Color
) {
    if (activeTab == null) return
    val subTabs = ProjectHubTabMapping.subTabsFor(project.type, activeTab.key)
    val resolvedKey = if (subTabs.isEmpty()) {
        activeTab.key
    } else {
        selectedSubTabs[activeTab.key]?.takeIf { sel -> subTabs.any { it.key == sel } }
            ?: subTabs.first().key
    }

    if (subTabs.size > 1) {
        item(key = "hub_subtabs_${activeTab.key}") {
            HubSubTabPillBar(
                subTabs = subTabs,
                selectedKey = resolvedKey,
                accentColor = accentColor,
                onSelectSubTab = { subKey -> onSelectSubTab(activeTab.key, subKey) }
            )
        }
    }

    when (resolvedKey) {
        "stock" -> {
            projectStockTabItems(state = states.stock, cfg = cfg, actions = actions.stock)
            return
        }

        "routines" -> {
            projectRoutinesTabItems(project = project, state = states.routines, cfg = cfg, actions = actions.routines)
            return
        }
    }
    when (project.type) {
        ProjectModuleType.COW -> cowHubTabItems(
            tabKey = resolvedKey,
            state = states.cow,
            milkPeriod = milkPeriod,
            actions = actions.cow
        )

        ProjectModuleType.POULTRY -> poultryHubTabItems(
            tabKey = resolvedKey,
            state = states.poultry,
            actions = actions.poultry
        )

        ProjectModuleType.FISH -> fishHubTabItems(
            tabKey = resolvedKey,
            state = states.fish,
            selectedWaterMetric = waterMetric,
            actions = actions.fish
        )

        ProjectModuleType.CROP -> cropHubTabItems(
            tabKey = resolvedKey,
            state = states.crop,
            actions = actions.crop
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
    cropSheet: CropHubSheet,
    cowState: CowHubUiState,
    poultryState: PoultryHubUiState,
    fishState: FishHubUiState,
    cropState: CropHubUiState,
    tableHeaders: Triple<String, String, String?>,
    tableRows: List<ChartTableRow>,
    snackbarState: FarmSnackbarState,
    onDismissCow: () -> Unit,
    onDismissPoultry: () -> Unit,
    onDismissFish: () -> Unit,
    onDismissCrop: () -> Unit,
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
                snackbarState.show(msgs.animalSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveGroupWeight = { weight -> cowViewModel.saveWeight(weight) },
            onGroupDone = { snackbarState.show(msgs.weighGroupDone, FarmSnackbarTone.SUCCESS) },
            onSaveMilkBatch = { date, entries ->
                cowViewModel.saveMilkBatch(date, entries)
                snackbarState.show(msgs.milkSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveBreeding = { ev, tag, name, sex ->
                cowViewModel.saveBreedingEvent(ev, tag, name, sex)
                snackbarState.show(msgs.breedingSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveHealth = { ev ->
                cowViewModel.saveHealthEvent(ev)
                snackbarState.show(msgs.healthSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveFeed = { log, createExp ->
                cowViewModel.saveFeedLog(log, createExp)
                snackbarState.show(msgs.feedSaved, FarmSnackbarTone.SUCCESS)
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
                snackbarState.show(msgs.batchSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveDaily = { daily, feedItemId ->
                poultryViewModel.saveDaily(daily, feedItemId)
                snackbarState.show(msgs.dailySaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveWeighing = { bId, cnt, kg, list ->
                poultryViewModel.saveWeighing(bId, cnt, kg, list)
                snackbarState.show(msgs.weighSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveEggs = { rec ->
                poultryViewModel.saveEggRecord(rec)
                snackbarState.show(msgs.eggsSaved, FarmSnackbarTone.SUCCESS)
            },
            onSaveHealth = { ev ->
                poultryViewModel.saveHealthEvent(ev)
                snackbarState.show(msgs.pHealthSaved, FarmSnackbarTone.SUCCESS)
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
            snackbarState = snackbarState,
            onDismiss = onDismissFish
        )
    }

    moduleViewModels.crop?.let { cropVm ->
        CropHubSheetsHost(
            sheet = cropSheet,
            projectId = project.id,
            cropState = cropState,
            cropViewModel = cropVm,
            tableHeaders = tableHeaders,
            tableRows = tableRows,
            snackbarState = snackbarState,
            onDismiss = onDismissCrop
        )
    }
}

@Composable
private fun CropHubSheetsHost(
    sheet: CropHubSheet,
    projectId: String,
    cropState: CropHubUiState,
    cropViewModel: CropHubViewModel,
    tableHeaders: Triple<String, String, String?>,
    tableRows: List<ChartTableRow>,
    snackbarState: FarmSnackbarState,
    onDismiss: () -> Unit
) {
    val plotSaved = stringResource(R.string.crop_plot_saved)
    val cycleSaved = stringResource(R.string.crop_cycle_saved)
    val actSaved = stringResource(R.string.crop_activity_saved)
    val scoutSaved = stringResource(R.string.crop_scouting_saved)
    val rainSaved = stringResource(R.string.crop_rainfall_saved)
    val soilSaved = stringResource(R.string.crop_soil_saved)
    val harvestSaved = stringResource(R.string.crop_harvest_saved)

    when (sheet) {
        CropHubSheet.NONE -> Unit

        CropHubSheet.ADD_PLOT -> AddPlotBottomSheet(
            projectId = projectId,
            defaultAreaUnit = cropState.areaUnit,
            onDismiss = onDismiss,
            onSave = { plot ->
                cropViewModel.savePlot(plot)
                snackbarState.show(plotSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.NEW_CYCLE -> NewCropCycleBottomSheet(
            plots = cropState.plots,
            preselectedPlotId = null,
            seedInventory = cropState.stockBalances,
            onDismiss = onDismiss,
            onSave = { cy, seedItemId ->
                cropViewModel.saveCycle(cy, seedItemId)
                snackbarState.show(cycleSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.LOG_ACTIVITY -> AddCropActivityBottomSheet(
            cycles = cropState.cycles,
            plots = cropState.plots,
            preselectedCycleId = null,
            stockInventory = cropState.stockBalances,
            onDismiss = onDismiss,
            onSave = { act, stockItemId ->
                cropViewModel.saveActivity(act, stockItemId)
                snackbarState.show(actSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.LOG_SCOUTING -> AddScoutingBottomSheet(
            cycles = cropState.cycles,
            plots = cropState.plots,
            preselectedCycleId = null,
            onDismiss = onDismiss,
            onSave = { sc ->
                cropViewModel.saveScouting(sc)
                snackbarState.show(scoutSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.LOG_RAINFALL -> AddRainfallBottomSheet(
            projectId = projectId,
            plots = cropState.plots,
            onDismiss = onDismiss,
            onSave = { r ->
                cropViewModel.saveRainfall(r)
                snackbarState.show(rainSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.ADD_SOIL -> AddSoilTestBottomSheet(
            plots = cropState.plots,
            preselectedPlotId = null,
            onDismiss = onDismiss,
            onSave = { t ->
                cropViewModel.saveSoilTest(t)
                snackbarState.show(soilSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.RECORD_HARVEST -> AddCropHarvestBottomSheet(
            cycles = cropState.cycles,
            plots = cropState.plots,
            preselectedCycleId = null,
            onDismiss = onDismiss,
            onSave = { h, complete ->
                cropViewModel.saveHarvest(h, complete)
                snackbarState.show(harvestSaved, FarmSnackbarTone.SUCCESS)
            }
        )

        CropHubSheet.TABLE -> ChartTableBottomSheet(
            title = tableHeaders.first,
            primaryHeader = tableHeaders.second,
            secondaryHeader = tableHeaders.third,
            rows = tableRows,
            onDismiss = onDismiss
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
    snackbarState: FarmSnackbarState,
    onDismiss: () -> Unit
) {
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
                snackbarState.show(pondSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        FishHubSheet.NEW_CYCLE -> NewCycleBottomSheet(
            ponds = fishState.ponds,
            preselectedPondId = null,
            onDismiss = onDismiss,
            onSave = { c, s ->
                fishViewModel.saveCycleWithStocking(c, s)
                snackbarState.show(cycleSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        FishHubSheet.WATER_TEST -> AddWaterTestBottomSheet(
            ponds = fishState.ponds,
            preselectedPondId = null,
            tempUnit = fishState.tempUnit,
            onDismiss = onDismiss,
            onSave = { w ->
                fishViewModel.saveWaterTest(w)
                snackbarState.show(waterSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        FishHubSheet.SAMPLING -> AddSamplingBottomSheet(
            cycles = fishState.cycles,
            preselectedCycleId = null,
            onDismiss = onDismiss,
            onSave = { cId, cnt, kg, surv ->
                fishViewModel.saveSampling(cId, cnt, kg, surv)
                snackbarState.show(sampleSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        FishHubSheet.FEED -> AddFishFeedBottomSheet(
            cycles = fishState.cycles,
            feedInventory = fishState.feedInventory,
            onDismiss = onDismiss,
            onSave = { log, createExp ->
                fishViewModel.saveFeedLog(log, createExp)
                snackbarState.show(fishFeedSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        FishHubSheet.EVENT -> AddPondEventBottomSheet(
            cycles = fishState.cycles,
            onDismiss = onDismiss,
            onSave = { ev ->
                fishViewModel.savePondEvent(ev)
                snackbarState.show(pondEventSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        FishHubSheet.HARVEST -> AddHarvestBottomSheet(
            cycles = fishState.cycles,
            onDismiss = onDismiss,
            onSave = { h, final ->
                fishViewModel.saveHarvest(h, final)
                snackbarState.show(harvestSavedMsg, FarmSnackbarTone.SUCCESS)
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
            onDismiss = onDismiss,
            onSave = onSaveEggs
        )

        PoultryHubSheet.ADD_HEALTH -> AddBatchHealthBottomSheet(
            batches = poultryState.batches,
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
            onDismiss = onDismiss,
            onSave = onSaveHealth
        )

        CowHubSheet.ADD_FEED -> AddFeedLogBottomSheet(
            projectId = projectId,
            feedInventory = cowState.feedInventory,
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
    tabBadges: Map<String, HubTabBadge>,
    cfg: FormatConfig,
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
                    val isSelected = index == selectedTabIndex
                    val badge = tabBadges[tab.key]?.takeIf { it.count > 0 }
                    Tab(
                        selected = isSelected,
                        onClick = { onTabSelected(index) },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = FarmTheme.typography.label,
                                    color = if (isSelected) accent.accentStrong else FarmTheme.colors.inkMuted
                                )
                                if (badge != null) {
                                    val badgeBg = if (badge.isCritical) {
                                        FarmTheme.colors.lossSoft
                                    } else {
                                        FarmTheme.colors.warnSoft
                                    }
                                    val badgeFg = if (badge.isCritical) {
                                        FarmTheme.colors.loss
                                    } else {
                                        FarmTheme.colors.warn
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(badgeBg, shape = FarmTheme.shapes.pill)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = AppFormatter.formatNumber(badge.count, 0, cfg),
                                            style = FarmTheme.typography.caption,
                                            color = badgeFg
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

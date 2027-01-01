package com.farmbook.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.locale.AppLocaleHelper
import com.farmbook.app.core.designsystem.component.DesignGalleryScreen
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.component.rememberPrefersReducedMotion
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.data.backup.FarmbookCrypto
import com.farmbook.app.data.worker.FarmNotificationHelper
import com.farmbook.app.data.worker.WorkScheduler
import com.farmbook.app.domain.formulas.ReminderTarget
import com.farmbook.app.domain.repository.ThemeMode
import com.farmbook.app.domain.repository.UserPreferences
import com.farmbook.app.feature.backup.BackupRoute
import com.farmbook.app.feature.cow.AnimalDetailRoute
import com.farmbook.app.feature.crop.PlotDetailRoute
import com.farmbook.app.feature.finance.MoneyRoute
import com.farmbook.app.feature.fish.PondDetailRoute
import com.farmbook.app.feature.home.QuickAddModalSheet
import com.farmbook.app.feature.home.TodayRoute
import com.farmbook.app.feature.more.MoreRoute
import com.farmbook.app.feature.onboarding.OnboardingRoute
import com.farmbook.app.feature.poultry.BatchDetailRoute
import com.farmbook.app.feature.projects.ProjectHubRoute
import com.farmbook.app.feature.projects.ProjectsRoute
import com.farmbook.app.feature.reports.ReportsRoute
import com.farmbook.app.feature.routines.RoutinesRoute
import com.farmbook.app.feature.settings.SettingsRoute
import com.farmbook.app.feature.update.AppUpdateFlowHost
import com.farmbook.app.feature.update.AppUpdateViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host for FarmBook navigation, 5-slot bottom bar, Quick Add sheet, and edge-to-edge UI.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val deepLinkIntentState = mutableStateOf<Pair<String?, String?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureDeepLink(intent)
        setContent {
            FarmBookRootHost(
                deepLink = deepLinkIntentState.value,
                onConsumedDeepLink = { deepLinkIntentState.value = null },
                onRelockAllowed = { !isChangingConfigurations }
            )
        }
    }

    @Composable
    private fun FarmBookRootHost(
        deepLink: Pair<String?, String?>?,
        onConsumedDeepLink: () -> Unit,
        onRelockAllowed: () -> Boolean
    ) {
        val mainViewModel: MainViewModel = hiltViewModel()
        val appState by mainViewModel.uiState.collectAsStateWithLifecycle()
        var pinInitialized by rememberSaveable { mutableStateOf(false) }
        var pinUnlocked by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(appState.isReady) {
            if (appState.isReady && !pinInitialized) {
                pinInitialized = true
                pinUnlocked = !appState.preferences.appLockEnabled
            }
        }

        PinRelockObserver(
            appLockEnabled = appState.preferences.appLockEnabled,
            onRelockAllowed = onRelockAllowed,
            onRelock = { pinUnlocked = false }
        )
        SyncPreferenceSideEffects(isReady = appState.isReady, preferences = appState.preferences)

        val darkTheme = when (appState.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val isBangla = AppLocaleHelper.isBanglaConfiguration(LocalConfiguration.current)
        val formatConfig = appState.preferences.toFormatConfig(isBangla)

        FarmBookTheme(
            darkTheme = darkTheme,
            highSunMode = appState.preferences.highSunMode,
            dynamicColor = appState.preferences.dynamicColor,
            isBangla = isBangla,
            formatConfig = formatConfig
        ) {
            when {
                !appState.isReady -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FarmTheme.colors.bg),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = FarmTheme.colors.brand)
                }

                appState.preferences.appLockEnabled &&
                    !pinUnlocked &&
                    !appState.preferences.appLockPinHash.isNullOrBlank() -> {
                    PinUnlockScreen(
                        expectedHash = appState.preferences.appLockPinHash.orEmpty(),
                        onUnlocked = { pinUnlocked = true }
                    )
                }

                else -> FarmBookShell(
                    onboardingDone = appState.preferences.onboardingCompleted,
                    autoCheckUpdates = appState.preferences.appUpdate.autoCheckEnabled,
                    deepLink = deepLink,
                    onConsumedDeepLink = onConsumedDeepLink
                )
            }
        }
    }

    @Composable
    private fun PinRelockObserver(appLockEnabled: Boolean, onRelockAllowed: () -> Boolean, onRelock: () -> Unit) {
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, appLockEnabled) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && appLockEnabled && onRelockAllowed()) {
                    onRelock()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }

    @Composable
    private fun SyncPreferenceSideEffects(isReady: Boolean, preferences: UserPreferences) {
        LaunchedEffect(isReady, preferences.notificationsEnabled) {
            if (isReady) {
                WorkScheduler.syncReminderSchedule(applicationContext, preferences.notificationsEnabled)
            }
        }
        LaunchedEffect(
            isReady,
            preferences.appUpdate.autoCheckEnabled,
            preferences.appUpdate.anyNetworkEnabled
        ) {
            if (isReady) {
                WorkScheduler.syncAppUpdateSchedule(
                    applicationContext,
                    preferences.appUpdate.autoCheckEnabled,
                    preferences.appUpdate.anyNetworkEnabled
                )
            }
        }
        LaunchedEffect(isReady, preferences.languageMode) {
            if (isReady) {
                AppLocaleHelper.applyLanguageMode(preferences.languageMode)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureDeepLink(intent)
    }

    private fun captureDeepLink(intent: Intent?) {
        val target = intent?.getStringExtra(FarmNotificationHelper.EXTRA_REMINDER_TARGET) ?: return
        val projId = intent.getStringExtra(FarmNotificationHelper.EXTRA_PROJECT_ID)
        deepLinkIntentState.value = target to projId
    }
}

@Composable
private fun PinUnlockScreen(expectedHash: String, onUnlocked: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var wrongPin by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
            .padding(FarmTheme.spacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.app_name), style = FarmTheme.typography.heroNumber)
        OutlinedTextField(
            value = pin,
            onValueChange = { raw ->
                pin = AppFormatter.normalizeDigits(raw).filter(Char::isDigit).take(8)
                wrongPin = false
            },
            label = { Text(stringResource(R.string.settings_pin_hint)) },
            supportingText = if (wrongPin) {
                { Text(stringResource(R.string.settings_pin_wrong), color = FarmTheme.colors.loss) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            isError = wrongPin,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        PrimaryButton(
            text = stringResource(R.string.action_apply),
            enabled = pin.length >= 4,
            onClick = {
                if (FarmbookCrypto.verifyPin(pin, expectedHash)) {
                    onUnlocked()
                } else {
                    wrongPin = true
                    pin = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FarmBookShell(
    onboardingDone: Boolean,
    autoCheckUpdates: Boolean,
    deepLink: Pair<String?, String?>?,
    onConsumedDeepLink: () -> Unit,
    updateViewModel: AppUpdateViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val farmSnackbarState = rememberFarmSnackbarState()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()

    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var quickAddProjectId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(onboardingDone, autoCheckUpdates) {
        updateViewModel.triggerStartupCheck(onboardingDone, autoCheckUpdates)
    }

    HandleReminderDeepLink(
        navController = navController,
        deepLink = deepLink,
        onboardingDone = onboardingDone,
        onOpenAppUpdates = {
            navigateTopLevel(navController, FarmBookRoute.More)
            updateViewModel.openPromptOrCheck {}
        },
        onConsumedDeepLink = onConsumedDeepLink
    )
    val showBottomBar = shouldShowBottomBar(currentDest)

    CompositionLocalProvider(LocalFarmSnackbar provides farmSnackbarState) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = FarmTheme.colors.bg,
            snackbarHost = { FarmSnackbarHost(state = farmSnackbarState) },
            bottomBar = {
                if (showBottomBar) {
                    FarmBottomBar(
                        currentDestination = currentDest,
                        onSelectTab = { route -> navigateTopLevel(navController, route) },
                        onQuickAddClick = {
                            quickAddProjectId = null
                            showQuickAdd = true
                        }
                    )
                }
            }
        ) { innerPadding ->
            val startDestination: FarmBookRoute = if (onboardingDone) FarmBookRoute.Today else FarmBookRoute.Onboarding
            val animMs = if (rememberPrefersReducedMotion()) 0 else 280
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    enterTransition = { fadeIn(tween(animMs, easing = FastOutSlowInEasing)) },
                    exitTransition = { fadeOut(tween(animMs, easing = FastOutSlowInEasing)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                ) {
                    composable<FarmBookRoute.Onboarding> {
                        OnboardingRoute(
                            onFinished = {
                                navController.navigate(FarmBookRoute.Today) {
                                    popUpTo(FarmBookRoute.Onboarding) { inclusive = true }
                                }
                            },
                            onRestoreFromDriveClick = {
                                navController.navigate(FarmBookRoute.Backup)
                            }
                        )
                    }
                    composable<FarmBookRoute.Today> {
                        TodayRoute(
                            onProjectClick = { id -> navController.navigate(FarmBookRoute.ProjectHub(id)) },
                            onProjectTabClick = { id, tabKey ->
                                navController.navigate(FarmBookRoute.ProjectHub(id, initialTabKey = tabKey))
                            },
                            onCreateProjectClick = { navigateTopLevel(navController, FarmBookRoute.Projects) },
                            onQuickAddClick = {
                                quickAddProjectId = null
                                showQuickAdd = true
                            },
                            onChecklistWorkersClick = { navigateTopLevel(navController, FarmBookRoute.Money(3)) },
                            onOpenRoutines = { navigateTopLevel(navController, FarmBookRoute.Projects) }
                        )
                    }
                    composable<FarmBookRoute.Projects> {
                        ProjectsRoute(
                            onProjectClick = { id -> navController.navigate(FarmBookRoute.ProjectHub(id)) }
                        )
                    }
                    composable<FarmBookRoute.ProjectHub> { entry ->
                        val hubRoute = entry.toRoute<FarmBookRoute.ProjectHub>()
                        ProjectHubRoute(
                            initialTabKey = hubRoute.initialTabKey,
                            onBackClick = { navController.popBackStack() },
                            onQuickAddForProject = { projId ->
                                quickAddProjectId = projId
                                showQuickAdd = true
                            },
                            onAnimalClick = { projId, animalId ->
                                navController.navigate(FarmBookRoute.AnimalDetail(projId, animalId))
                            },
                            onBatchClick = { projId, batchId ->
                                navController.navigate(FarmBookRoute.BatchDetail(projId, batchId))
                            },
                            onPondClick = { projId, pondId ->
                                navController.navigate(FarmBookRoute.PondDetail(projId, pondId))
                            },
                            onPlotClick = { projId, plotId ->
                                navController.navigate(FarmBookRoute.PlotDetail(projId, plotId))
                            },
                            onOpenRoutines = { sector, projId ->
                                navController.navigate(FarmBookRoute.Routines(sector.name, projId))
                            }
                        )
                    }
                    composable<FarmBookRoute.AnimalDetail> { entry ->
                        val route = entry.toRoute<FarmBookRoute.AnimalDetail>()
                        AnimalDetailRoute(
                            onBackClick = { navController.popBackStack() },
                            onNavigateToAnimal = { targetAnimalId ->
                                navController.navigate(FarmBookRoute.AnimalDetail(route.projectId, targetAnimalId))
                            }
                        )
                    }
                    composable<FarmBookRoute.BatchDetail> {
                        BatchDetailRoute(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.PondDetail> {
                        PondDetailRoute(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.PlotDetail> {
                        PlotDetailRoute(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.Money> { entry ->
                        val route = entry.toRoute<FarmBookRoute.Money>()
                        MoneyRoute(initialTab = route.initialTab)
                    }
                    composable<FarmBookRoute.More> {
                        MoreRoute(
                            onOpenReports = { navController.navigate(FarmBookRoute.Reports) },
                            onOpenWorkers = { navigateTopLevel(navController, FarmBookRoute.Money(3)) },
                            onOpenBackup = { navController.navigate(FarmBookRoute.Backup) },
                            onOpenSettings = { navController.navigate(FarmBookRoute.Settings) },
                            onOpenDesignGallery = { navController.navigate(FarmBookRoute.DesignGallery) }
                        )
                    }
                    composable<FarmBookRoute.Routines> { entry ->
                        val route = entry.toRoute<FarmBookRoute.Routines>()
                        RoutinesRoute(
                            initialSectorName = route.sectorName,
                            initialProjectId = route.projectId,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.Reports> {
                        ReportsRoute(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.Settings> {
                        SettingsRoute(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.Backup> {
                        BackupRoute(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable<FarmBookRoute.DesignGallery> {
                        DesignGalleryScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        if (showQuickAdd) {
            QuickAddModalSheet(
                contextProjectId = quickAddProjectId,
                onDismiss = { showQuickAdd = false },
                onFeedback = { msg -> farmSnackbarState.show(msg, FarmSnackbarTone.SUCCESS) }
            )
        }

        AppUpdateFlowHost(state = updateState, cfg = FarmTheme.formatConfig, viewModel = updateViewModel)
    }
}

private fun shouldShowBottomBar(currentDest: NavDestination?): Boolean = currentDest != null && (
    currentDest.hasRoute<FarmBookRoute.Today>() ||
        currentDest.hasRoute<FarmBookRoute.Projects>() ||
        currentDest.hasRoute<FarmBookRoute.Money>() ||
        currentDest.hasRoute<FarmBookRoute.More>()
    )

@Composable
private fun HandleReminderDeepLink(
    navController: NavHostController,
    deepLink: Pair<String?, String?>?,
    onboardingDone: Boolean,
    onOpenAppUpdates: () -> Unit,
    onConsumedDeepLink: () -> Unit
) {
    LaunchedEffect(deepLink, onboardingDone) {
        if (deepLink == null || !onboardingDone) return@LaunchedEffect
        val (targetName, projId) = deepLink
        when (targetName) {
            ReminderTarget.PROJECT_HUB.name ->
                if (projId != null) navController.navigate(FarmBookRoute.ProjectHub(projId))

            ReminderTarget.INVENTORY.name -> if (projId != null) {
                navController.navigate(FarmBookRoute.ProjectHub(projId, initialTabKey = "stock"))
            } else {
                navigateTopLevel(navController, FarmBookRoute.Projects)
            }

            ReminderTarget.ROUTINES.name -> if (projId != null) {
                navController.navigate(FarmBookRoute.ProjectHub(projId, initialTabKey = "routines"))
            } else {
                navController.navigate(FarmBookRoute.Routines())
            }

            ReminderTarget.APP_UPDATE.name -> onOpenAppUpdates()

            else -> navigateTopLevel(navController, FarmBookRoute.Today)
        }
        onConsumedDeepLink()
    }
}

private fun navigateTopLevel(navController: NavHostController, route: FarmBookRoute) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun FarmBottomBar(
    currentDestination: NavDestination?,
    onSelectTab: (FarmBookRoute) -> Unit,
    onQuickAddClick: () -> Unit
) {
    Surface(
        color = FarmTheme.colors.surface,
        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                label = stringResource(R.string.nav_today),
                icon = Icons.Rounded.Home,
                selected = currentDestination?.hasRoute<FarmBookRoute.Today>() == true,
                onClick = { onSelectTab(FarmBookRoute.Today) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                label = stringResource(R.string.nav_projects),
                icon = Icons.Rounded.Apps,
                selected = currentDestination?.hasRoute<FarmBookRoute.Projects>() == true,
                onClick = { onSelectTab(FarmBookRoute.Projects) },
                modifier = Modifier.weight(1f)
            )

            // Center full-round Add button
            val addCd = stringResource(R.string.nav_quick_add)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(FarmTheme.colors.brand)
                    .clickable(role = Role.Button, onClick = onQuickAddClick)
                    .semantics { contentDescription = addCd },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = FarmTheme.colors.onBrand,
                    modifier = Modifier.size(28.dp)
                )
            }

            BottomTabItem(
                label = stringResource(R.string.nav_money),
                icon = Icons.Rounded.AccountBalanceWallet,
                selected = currentDestination?.hasRoute<FarmBookRoute.Money>() == true,
                onClick = { onSelectTab(FarmBookRoute.Money()) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                label = stringResource(R.string.nav_more),
                icon = Icons.Rounded.MoreHoriz,
                selected = currentDestination?.hasRoute<FarmBookRoute.More>() == true,
                onClick = { onSelectTab(FarmBookRoute.More) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) FarmTheme.colors.brand else FarmTheme.colors.inkMuted
    Column(
        modifier = modifier
            .sizeIn(minWidth = FarmTheme.spacing.minTouchTarget, minHeight = FarmTheme.spacing.minTouchTarget)
            .heightIn(min = 48.dp)
            .clip(FarmTheme.shapes.chip)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = FarmTheme.typography.caption,
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

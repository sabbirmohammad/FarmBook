package com.farmbook.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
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
import com.farmbook.app.core.designsystem.component.DesignGalleryScreen
import com.farmbook.app.core.designsystem.component.FarmUndoSnackbarHost
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.navigation.FarmBookRoute
import com.farmbook.app.domain.repository.ThemeMode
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
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * Single-activity host for FarmBook navigation, 5-slot bottom bar, Quick Add sheet, and edge-to-edge UI.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val appState by mainViewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (appState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            FarmBookTheme(
                darkTheme = darkTheme,
                highSunMode = appState.preferences.highSunMode,
                dynamicColor = appState.preferences.dynamicColor
            ) {
                if (!appState.isReady) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(FarmTheme.colors.bg),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FarmTheme.colors.brand)
                    }
                } else {
                    FarmBookShell(onboardingDone = appState.preferences.onboardingCompleted)
                }
            }
        }
    }
}

@Composable
private fun FarmBookShell(onboardingDone: Boolean) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var quickAddProjectId by rememberSaveable { mutableStateOf<String?>(null) }

    val showBottomBar = currentDest != null && (
        currentDest.hasRoute<FarmBookRoute.Today>() ||
            currentDest.hasRoute<FarmBookRoute.Projects>() ||
            currentDest.hasRoute<FarmBookRoute.Money>() ||
            currentDest.hasRoute<FarmBookRoute.More>()
        )

    val drivePendingMsg = stringResource(R.string.drive_backup_pending)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmUndoSnackbarHost(hostState = snackbarHostState) },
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
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable<FarmBookRoute.Onboarding> {
                OnboardingRoute(
                    onFinished = {
                        navController.navigate(FarmBookRoute.Today) {
                            popUpTo(FarmBookRoute.Onboarding) { inclusive = true }
                        }
                    },
                    onRestoreFromDriveClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar(drivePendingMsg)
                        }
                    }
                )
            }
            composable<FarmBookRoute.Today> {
                TodayRoute(
                    snackbarHostState = snackbarHostState,
                    onProjectClick = { id -> navController.navigate(FarmBookRoute.ProjectHub(id)) },
                    onCreateProjectClick = { navigateTopLevel(navController, FarmBookRoute.Projects) },
                    onQuickAddClick = {
                        quickAddProjectId = null
                        showQuickAdd = true
                    },
                    onChecklistWorkersClick = { navigateTopLevel(navController, FarmBookRoute.Money(3)) }
                )
            }
            composable<FarmBookRoute.Projects> {
                ProjectsRoute(
                    onProjectClick = { id -> navController.navigate(FarmBookRoute.ProjectHub(id)) }
                )
            }
            composable<FarmBookRoute.ProjectHub> {
                ProjectHubRoute(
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
                    }
                )
            }
            composable<FarmBookRoute.AnimalDetail> { entry ->
                val route = entry.toRoute<FarmBookRoute.AnimalDetail>()
                AnimalDetailRoute(
                    snackbarHostState = snackbarHostState,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToAnimal = { targetAnimalId ->
                        navController.navigate(FarmBookRoute.AnimalDetail(route.projectId, targetAnimalId))
                    }
                )
            }
            composable<FarmBookRoute.BatchDetail> {
                BatchDetailRoute(
                    snackbarHostState = snackbarHostState,
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable<FarmBookRoute.PondDetail> {
                PondDetailRoute(
                    snackbarHostState = snackbarHostState,
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable<FarmBookRoute.PlotDetail> {
                PlotDetailRoute(
                    snackbarHostState = snackbarHostState,
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable<FarmBookRoute.Money> { entry ->
                val route = entry.toRoute<FarmBookRoute.Money>()
                MoneyRoute(
                    initialTab = route.initialTab,
                    snackbarHostState = snackbarHostState
                )
            }
            composable<FarmBookRoute.More> {
                MoreRoute(
                    snackbarHostState = snackbarHostState,
                    onOpenWorkers = { navigateTopLevel(navController, FarmBookRoute.Money(3)) },
                    onOpenInventory = { navigateTopLevel(navController, FarmBookRoute.Money(4)) },
                    onOpenDesignGallery = { navController.navigate(FarmBookRoute.DesignGallery) }
                )
            }
            composable<FarmBookRoute.DesignGallery> {
                DesignGalleryScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }

    if (showQuickAdd) {
        QuickAddModalSheet(
            contextProjectId = quickAddProjectId,
            onDismiss = { showQuickAdd = false },
            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
        )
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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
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
        Text(text = label, style = FarmTheme.typography.caption, color = tint, maxLines = 1)
    }
}

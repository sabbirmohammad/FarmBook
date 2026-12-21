package com.farmbook.app.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.farmbook.app.BuildConfig
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.repository.DemoSeedProvider
import com.farmbook.app.feature.routines.RoutinesViewModel
import com.farmbook.app.feature.update.AppUpdateFlowHost
import com.farmbook.app.feature.update.AppUpdateViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class MoreViewModel @Inject constructor(private val demoSeedProvider: DemoSeedProvider) : ViewModel() {
    fun loadDemoData(onDone: () -> Unit) {
        viewModelScope.launch {
            demoSeedProvider.seedDemoData()
            onDone()
        }
    }
}

@Composable
fun MoreRoute(
    onOpenReports: () -> Unit,
    onOpenWorkers: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDesignGallery: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRoutines: () -> Unit = {},
    viewModel: MoreViewModel = hiltViewModel(),
    routinesViewModel: RoutinesViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel()
) {
    val snackbar = LocalFarmSnackbar.current
    val routineState by routinesViewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val cfg = FarmTheme.formatConfig
    val routineActiveStr = AppFormatter.formatNumber(routineState.activeCount, decimals = 0, config = cfg)
    val routineDueStr = AppFormatter.formatNumber(routineState.dueCount, decimals = 0, config = cfg)
    val routineSubtitle = if (routineState.dueCount > 0) {
        stringResource(R.string.routine_more_subtitle_due_fmt, routineActiveStr, routineDueStr)
    } else {
        stringResource(R.string.routine_more_subtitle_fmt, routineActiveStr)
    }
    val demoMsg = stringResource(R.string.more_demo_loaded)
    val upToDateMsg = stringResource(R.string.update_up_to_date_snackbar, updateState.installedVersionName)
    val updateSubtitle = updateState.availableUpdate?.let {
        stringResource(R.string.update_status_available_fmt, it.versionName)
    } ?: stringResource(
        R.string.update_current_version_fmt,
        updateState.installedVersionName,
        AppFormatter.formatNumber(updateState.installedVersionCode, decimals = 0, config = cfg)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(title = stringResource(R.string.more_title))

        LazyColumn(
            contentPadding = PaddingValues(
                start = FarmTheme.spacing.screenPadding,
                end = FarmTheme.spacing.screenPadding,
                top = FarmTheme.spacing.md,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            item {
                MoreMenuRow(
                    icon = Icons.Rounded.NotificationsActive,
                    label = stringResource(R.string.routine_screen_title),
                    subtitle = routineSubtitle,
                    highlightSubtitle = routineState.dueCount > 0,
                    onClick = onOpenRoutines
                )
            }
            item { MoreMenuRow(Icons.Rounded.Description, stringResource(R.string.more_reports), onOpenReports) }
            item { MoreMenuRow(Icons.Rounded.Badge, stringResource(R.string.more_workers), onOpenWorkers) }
            item { MoreMenuRow(Icons.Rounded.Inventory2, stringResource(R.string.more_inventory), onOpenInventory) }
            item { MoreMenuRow(Icons.Rounded.Backup, stringResource(R.string.more_backup), onOpenBackup) }
            item { MoreMenuRow(Icons.Rounded.Settings, stringResource(R.string.more_settings), onOpenSettings) }
            item {
                MoreMenuRow(
                    icon = Icons.Rounded.SystemUpdate,
                    label = stringResource(R.string.update_menu_row_title),
                    subtitle = updateSubtitle,
                    highlightSubtitle = updateState.availableUpdate != null,
                    onClick = {
                        updateViewModel.openPromptOrCheck {
                            snackbar?.show(upToDateMsg, FarmSnackbarTone.SUCCESS)
                        }
                    }
                )
            }

            if (BuildConfig.DEBUG) {
                item {
                    MoreMenuRow(
                        Icons.Rounded.Palette,
                        stringResource(R.string.more_design_gallery),
                        onOpenDesignGallery
                    )
                }
                item {
                    MoreMenuRow(
                        icon = Icons.Rounded.BugReport,
                        label = stringResource(R.string.more_load_demo),
                        onClick = {
                            viewModel.loadDemoData {
                                snackbar?.show(demoMsg, FarmSnackbarTone.SUCCESS)
                            }
                        }
                    )
                }
            }

            item {
                FarmCard(containerColor = FarmTheme.colors.surfaceAlt) {
                    Text(
                        text = stringResource(R.string.more_disclaimer),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
                    )
                }
            }
        }
    }

    AppUpdateFlowHost(state = updateState, cfg = cfg, viewModel = updateViewModel)
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    highlightSubtitle: Boolean = false
) {
    FarmCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Icon(icon, contentDescription = null, tint = FarmTheme.colors.brand)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = FarmTheme.typography.caption,
                        color = if (highlightSubtitle) FarmTheme.colors.gain else FarmTheme.colors.inkMuted
                    )
                }
            }
        }
    }
}

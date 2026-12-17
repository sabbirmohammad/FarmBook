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
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.BuildConfig
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.repository.DemoSeedProvider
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
    snackbarHostState: SnackbarHostState,
    onOpenReports: () -> Unit,
    onOpenWorkers: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDesignGallery: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoreViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val demoMsg = stringResource(R.string.more_demo_loaded)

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
            item { MoreMenuRow(Icons.Rounded.Description, stringResource(R.string.more_reports), onOpenReports) }
            item { MoreMenuRow(Icons.Rounded.Badge, stringResource(R.string.more_workers), onOpenWorkers) }
            item { MoreMenuRow(Icons.Rounded.Inventory2, stringResource(R.string.more_inventory), onOpenInventory) }
            item { MoreMenuRow(Icons.Rounded.Backup, stringResource(R.string.more_backup), onOpenBackup) }
            item { MoreMenuRow(Icons.Rounded.Settings, stringResource(R.string.more_settings), onOpenSettings) }

            if (BuildConfig.DEBUG) {
                item {
                    MoreMenuRow(
                        Icons.Rounded.Palette,
                        stringResource(R.string.more_design_gallery),
                        onOpenDesignGallery
                    )
                }
                item {
                    MoreMenuRow(Icons.Rounded.BugReport, stringResource(R.string.more_load_demo)) {
                        viewModel.loadDemoData {
                            scope.launch { snackbarHostState.showSnackbar(demoMsg) }
                        }
                    }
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
}

@Composable
private fun MoreMenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    FarmCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Icon(icon, contentDescription = null, tint = FarmTheme.colors.brand)
            Text(text = label, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
        }
    }
}

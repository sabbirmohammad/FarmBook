package com.farmbook.app.feature.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.feature.inventory.InventoryTabRoute
import com.farmbook.app.feature.labour.LabourTabRoute

@Composable
fun MoneyRoute(
    initialTab: Int,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    viewModel: MoneyViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 4)) }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 4)
    }

    val tabLabels = listOf(
        R.string.money_tab_ledger,
        R.string.money_tab_pnl,
        R.string.money_tab_assets,
        R.string.money_tab_labour,
        R.string.money_tab_inventory
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(title = stringResource(R.string.nav_money))

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = FarmTheme.colors.surface,
            contentColor = FarmTheme.colors.ink,
            edgePadding = FarmTheme.spacing.screenPadding,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedTab),
                    color = FarmTheme.colors.brand,
                    height = 3.dp
                )
            }
        ) {
            tabLabels.forEachIndexed { index, titleRes ->
                Tab(
                    selected = index == selectedTab,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = stringResource(titleRes),
                            style = FarmTheme.typography.label,
                            color = if (index == selectedTab) FarmTheme.colors.brand else FarmTheme.colors.inkMuted
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> LedgerTabContent(
                state = state,
                snackbarHostState = snackbarHostState,
                onProjectFilter = viewModel::setProjectFilter,
                onKindFilter = viewModel::setKindFilter,
                onPeriodFilter = viewModel::setPeriod,
                onSearchQuery = viewModel::setSearchQuery,
                onSaveEntry = viewModel::saveEntry,
                onDeleteEntry = viewModel::deleteEntry,
                onRestoreEntry = viewModel::restoreEntry
            )

            1 -> PnlTabContent(
                state = state,
                onPeriodSelected = viewModel::setPeriod
            )

            2 -> AssetsTabContent(
                state = state,
                onAddAsset = { projectId, name, cost, salvage, life, cls ->
                    viewModel.saveAsset(projectId, name, cost, salvage, life, cls, state.currencyCode)
                },
                onDeleteAsset = viewModel::deleteAsset
            )

            3 -> LabourTabRoute(snackbarHostState = snackbarHostState)

            4 -> InventoryTabRoute()
        }
    }
}

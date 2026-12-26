package com.farmbook.app.feature.crop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarState
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CropStage
import com.farmbook.app.feature.common.resolveCropSeasonLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private enum class PlotDetailSheet {
    NONE,
    CYCLE,
    ACTIVITY,
    SCOUT,
    SOIL,
    HARVEST
}

@Composable
fun PlotDetailRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlotDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarState = rememberFarmSnackbarState()
    var sheet by remember { mutableStateOf(PlotDetailSheet.NONE) }

    if (state.isLoading) {
        Box(modifier.fillMaxSize().background(FarmTheme.colors.bg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = FarmTheme.colors.brand)
        }
        return
    }
    if (state.plot == null) {
        EmptyState(
            title = stringResource(R.string.crop_plots_empty_title),
            message = stringResource(R.string.crop_plots_empty_message),
            ctaText = stringResource(R.string.action_back),
            onCtaClick = onBackClick
        )
        return
    }

    PlotDetailContent(
        state = state,
        snackbarState = snackbarState,
        onBackClick = onBackClick,
        onStageSelect = { viewModel.advanceStage(it) },
        onOpenSheet = { sheet = it },
        modifier = modifier
    )
    PlotDetailSheetsHost(
        sheet = sheet,
        state = state,
        snackbarState = snackbarState,
        scope = scope,
        viewModel = viewModel,
        onDismiss = { sheet = PlotDetailSheet.NONE }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlotDetailContent(
    state: PlotDetailUiState,
    snackbarState: FarmSnackbarState,
    onBackClick: () -> Unit,
    onStageSelect: (CropStage) -> Unit,
    onOpenSheet: (PlotDetailSheet) -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = FarmTheme.formatConfig
    val plot = state.plot ?: return
    val accent = FarmTheme.projectAccent(ProjectModuleType.CROP)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmSnackbarHost(snackbarState) },
        topBar = {
            TopAppBar(
                title = { Text(plot.name, style = FarmTheme.typography.screenTitle, color = FarmTheme.colors.ink) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = FarmTheme.colors.ink
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = accent.accentSoft)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            item(key = "plot_hero") { PlotHeroCard(state = state, onStageSelect = onStageSelect) }
            val phiWarnings = state.summary?.phiWarnings.orEmpty()
            if (phiWarnings.isNotEmpty()) {
                item(key = "plot_phi") { PhiWarningsCard(warnings = phiWarnings) }
            }
            item(key = "plot_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    if (state.activeCycle == null) {
                        PrimaryButton(
                            text = stringResource(R.string.crop_new_cycle),
                            onClick = { onOpenSheet(PlotDetailSheet.CYCLE) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        PrimaryButton(
                            text = stringResource(R.string.crop_log_activity),
                            onClick = { onOpenSheet(PlotDetailSheet.ACTIVITY) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = stringResource(R.string.crop_record_harvest),
                            onClick = { onOpenSheet(PlotDetailSheet.HARVEST) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item(key = "plot_sec_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    SecondaryButton(
                        text = stringResource(R.string.crop_log_scouting),
                        enabled = state.activeCycle != null,
                        onClick = { onOpenSheet(PlotDetailSheet.SCOUT) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = stringResource(R.string.crop_add_soil_test),
                        onClick = { onOpenSheet(PlotDetailSheet.SOIL) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            state.summary?.let { sum ->
                item(key = "plot_result") {
                    SeasonResultCard(summary = sum, areaUnit = state.areaUnit)
                }
                val npk = sum.npkTotals
                if (npk.nKg > 0.0 || npk.pKg > 0.0 || npk.kKg > 0.0) {
                    item(key = "plot_npk") { NpkSummaryCard(npk = npk) }
                }
            }
            state.seasonComparison?.takeIf { it.previous != null }?.let { cmp ->
                item(key = "plot_compare") { SeasonComparisonCard(comparison = cmp) }
            }
            items(state.activities, key = { "p_act_${it.id}" }) { act ->
                CropActivityRowCard(act = act, cropName = state.activeCycle?.crop)
            }
            items(state.scoutings, key = { "p_sct_${it.id}" }) { s ->
                ScoutingRowCard(scouting = s)
            }
            items(state.soilTests, key = { "p_soil_${it.id}" }) { t ->
                FarmCard {
                    Text(
                        stringResource(
                            R.string.crop_soil_ph_single,
                            AppFormatter.formatNumber(t.ph, decimals = 1, config = cfg, southAsianGrouping = false)
                        ),
                        style = FarmTheme.typography.sectionTitle
                    )
                    Text(
                        AppFormatter.formatDate(t.date, cfg),
                        style = FarmTheme.typography.label,
                        color = FarmTheme.colors.inkMuted
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                    SoilNpkMiniBars(test = t)
                }
            }
            items(state.harvests, key = { "p_har_${it.id}" }) { h ->
                CropHarvestRowCard(harvest = h)
            }
        }
    }
}

@Composable
private fun PlotHeroCard(state: PlotDetailUiState, onStageSelect: (CropStage) -> Unit) {
    val cfg = FarmTheme.formatConfig
    val plot = state.plot ?: return
    val areaStr = AppFormatter.formatArea(plot.areaSqm, state.areaUnit, cfg)
    val cycle = state.activeCycle
    FarmCard {
        val header = if (cycle != null) {
            val seasonStr = resolveCropSeasonLabel(cycle.season)
            "${cycle.crop}${cycle.variety?.let { " · $it" } ?: ""} ($seasonStr)"
        } else {
            areaStr
        }
        Text(header, style = FarmTheme.typography.sectionTitle)
        state.summary?.daysSinceSowing?.let { days ->
            val daysStr = AppFormatter.formatNumber(days, decimals = 0, config = cfg)
            Text(
                text = "${stringResource(R.string.crop_days_after_sowing_fmt, daysStr)} · $areaStr",
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
        }
        if (cycle != null) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            StageProgressBar(currentStage = cycle.stage, onSelectStage = onStageSelect)
        }
    }
}

@Composable
private fun PlotDetailSheetsHost(
    sheet: PlotDetailSheet,
    state: PlotDetailUiState,
    snackbarState: FarmSnackbarState,
    scope: CoroutineScope,
    viewModel: PlotDetailViewModel,
    onDismiss: () -> Unit
) {
    val plot = state.plot ?: return
    val cycleSaved = stringResource(R.string.crop_cycle_saved)
    val actSaved = stringResource(R.string.crop_activity_saved)
    val scoutSaved = stringResource(R.string.crop_scouting_saved)
    val soilSaved = stringResource(R.string.crop_soil_saved)
    val harvestSaved = stringResource(R.string.crop_harvest_saved)

    when (sheet) {
        PlotDetailSheet.NONE -> Unit

        PlotDetailSheet.CYCLE -> NewCropCycleBottomSheet(
            plots = listOf(plot),
            preselectedPlotId = plot.id,
            seedInventory = state.stockBalances,
            onDismiss = onDismiss,
            onSave = { cy, seedItemId ->
                viewModel.saveCycle(cy, seedItemId)
                scope.launch { snackbarState.show(cycleSaved, FarmSnackbarTone.SUCCESS) }
            }
        )

        PlotDetailSheet.ACTIVITY -> AddCropActivityBottomSheet(
            cycles = listOfNotNull(state.activeCycle),
            plots = listOf(plot),
            preselectedCycleId = state.activeCycle?.id,
            stockInventory = state.stockBalances,
            onDismiss = onDismiss,
            onSave = { act, stockItemId ->
                viewModel.saveActivity(act, stockItemId)
                scope.launch { snackbarState.show(actSaved, FarmSnackbarTone.SUCCESS) }
            }
        )

        PlotDetailSheet.SCOUT -> AddScoutingBottomSheet(
            cycles = listOfNotNull(state.activeCycle),
            plots = listOf(plot),
            preselectedCycleId = state.activeCycle?.id,
            onDismiss = onDismiss,
            onSave = { sc ->
                viewModel.saveScouting(sc)
                scope.launch { snackbarState.show(scoutSaved, FarmSnackbarTone.SUCCESS) }
            }
        )

        PlotDetailSheet.SOIL -> AddSoilTestBottomSheet(
            plots = listOf(plot),
            preselectedPlotId = plot.id,
            onDismiss = onDismiss,
            onSave = { t ->
                viewModel.saveSoilTest(t)
                scope.launch { snackbarState.show(soilSaved, FarmSnackbarTone.SUCCESS) }
            }
        )

        PlotDetailSheet.HARVEST -> AddCropHarvestBottomSheet(
            cycles = listOfNotNull(state.activeCycle),
            plots = listOf(plot),
            preselectedCycleId = state.activeCycle?.id,
            onDismiss = onDismiss,
            onSave = { h, complete ->
                viewModel.saveHarvest(h, complete)
                scope.launch { snackbarState.show(harvestSaved, FarmSnackbarTone.SUCCESS) }
            }
        )
    }
}

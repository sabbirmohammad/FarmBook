package com.farmbook.app.feature.fish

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
import com.farmbook.app.core.common.format.formatTemperature
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarState
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.VitalStrip
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.FishFormulas
import com.farmbook.app.domain.model.FishSampling
import com.farmbook.app.domain.model.PondSnapshot
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.localizeWaterVitalLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private enum class PondDetailSheet {
    NONE,
    CYCLE,
    WATER,
    SAMPLE,
    WATER_TABLE
}

@Composable
fun PondDetailRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PondDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarState = rememberFarmSnackbarState()
    var sheet by remember { mutableStateOf(PondDetailSheet.NONE) }
    var metric by remember { mutableStateOf(WaterMetric.DO) }

    val snap = state.snapshot
    if (state.isLoading) {
        Box(modifier.fillMaxSize().background(FarmTheme.colors.bg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = FarmTheme.colors.brand)
        }
        return
    }
    if (snap == null) {
        EmptyState(
            title = stringResource(R.string.fish_ponds_empty_title),
            message = stringResource(R.string.fish_ponds_empty_message),
            ctaText = stringResource(R.string.action_back),
            onCtaClick = onBackClick
        )
        return
    }

    PondDetailContent(
        state = state,
        snap = snap,
        metric = metric,
        snackbarState = snackbarState,
        onBackClick = onBackClick,
        onSelectMetric = { metric = it },
        onOpenSheet = { sheet = it },
        modifier = modifier
    )

    PondDetailSheetsHost(
        sheet = sheet,
        state = state,
        snap = snap,
        metric = metric,
        snackbarState = snackbarState,
        scope = scope,
        viewModel = viewModel,
        onDismiss = { sheet = PondDetailSheet.NONE }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PondDetailContent(
    state: PondDetailUiState,
    snap: PondSnapshot,
    metric: WaterMetric,
    snackbarState: FarmSnackbarState,
    onBackClick: () -> Unit,
    onSelectMetric: (WaterMetric) -> Unit,
    onOpenSheet: (PondDetailSheet) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = FarmTheme.projectAccent(ProjectModuleType.FISH)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmSnackbarHost(snackbarState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(snap.pond.name, style = FarmTheme.typography.screenTitle, color = FarmTheme.colors.ink)
                },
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
            item(key = "pond_hero") { PondHeroCard(state) }
            if (snap.hasWaterAlert) {
                item(key = "pond_water_alert") {
                    FarmCard(containerColor = FarmTheme.colors.lossSoft, borderColor = FarmTheme.colors.loss) {
                        Text(
                            stringResource(R.string.fish_water_alert_title),
                            style = FarmTheme.typography.sectionTitle,
                            color = FarmTheme.colors.loss
                        )
                        Text(stringResource(R.string.fish_water_guidance), style = FarmTheme.typography.body)
                    }
                }
            }
            item(key = "pond_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    PrimaryButton(
                        text = stringResource(R.string.fish_water_test_add),
                        onClick = { onOpenSheet(PondDetailSheet.WATER) },
                        modifier = Modifier.weight(1f)
                    )
                    if (snap.activeCycle == null) {
                        SecondaryButton(
                            text = stringResource(R.string.fish_new_cycle),
                            onClick = { onOpenSheet(PondDetailSheet.CYCLE) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryButton(
                            text = stringResource(R.string.fish_sample_add),
                            onClick = { onOpenSheet(PondDetailSheet.SAMPLE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (state.waterTests.isNotEmpty()) {
                item(key = "pond_water_chart") {
                    ChartCard(
                        title = stringResource(R.string.fish_water_chart_title),
                        selectedPeriod = ChartPeriod.D30,
                        onPeriodSelected = {},
                        periods = listOf(ChartPeriod.D30),
                        onViewAsTableClick = { onOpenSheet(PondDetailSheet.WATER_TABLE) },
                        insight = stringResource(R.string.fish_water_chart_insight)
                    ) {
                        WaterSafeBandChart(
                            tests = state.waterTests,
                            safeRanges = state.safeRanges,
                            selectedMetric = metric,
                            onSelectMetric = onSelectMetric,
                            tempUnit = state.tempUnit
                        )
                    }
                }
            }
            items(state.samplings.sortedByDescending { it.date }, key = { "ps_${it.id}" }) { s ->
                SamplingHistoryRow(s)
            }
        }
    }
}

@Composable
private fun SamplingHistoryRow(s: FishSampling) {
    val cfg = FarmTheme.formatConfig
    FarmCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(AppFormatter.formatDate(s.date, cfg), style = FarmTheme.typography.sectionTitle)
                val summary = stringResource(
                    R.string.fish_sample_summary_fmt,
                    AppFormatter.formatNumber(s.sampleCount, decimals = 0, config = cfg),
                    AppFormatter.formatWeight(s.biomassKg, WeightUnit.KG, cfg)
                )
                val sgrSuffix = s.sgrPct?.let {
                    " · ${stringResource(R.string.fish_sgr_short, AppFormatter.formatPercent(it, 2, cfg))}"
                }.orEmpty()
                Text(
                    text = "$summary$sgrSuffix",
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            Text(
                AppFormatter.formatWeight(s.avgWeightG / 1000.0, WeightUnit.G, cfg),
                style = FarmTheme.typography.numericBody
            )
        }
    }
}

@Composable
private fun PondDetailSheetsHost(
    sheet: PondDetailSheet,
    state: PondDetailUiState,
    snap: PondSnapshot,
    metric: WaterMetric,
    snackbarState: FarmSnackbarState,
    scope: CoroutineScope,
    viewModel: PondDetailViewModel,
    onDismiss: () -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val waterSavedMsg = stringResource(R.string.fish_water_saved)
    val sampleSavedMsg = stringResource(R.string.fish_sample_saved)
    val cycleSavedMsg = stringResource(R.string.fish_cycle_saved)

    when (sheet) {
        PondDetailSheet.NONE -> Unit

        PondDetailSheet.CYCLE -> NewCycleBottomSheet(
            ponds = listOf(snap.pond),
            preselectedPondId = snap.pond.id,
            onDismiss = onDismiss,
            onSave = { cy, st ->
                viewModel.saveCycleWithStocking(cy, st)
                scope.launch { snackbarState.show(cycleSavedMsg, FarmSnackbarTone.SUCCESS) }
            }
        )

        PondDetailSheet.WATER -> AddWaterTestBottomSheet(
            ponds = listOf(snap.pond),
            preselectedPondId = snap.pond.id,
            tempUnit = state.tempUnit,
            onDismiss = onDismiss,
            onSave = { w ->
                viewModel.saveWaterTest(w)
                scope.launch { snackbarState.show(waterSavedMsg, FarmSnackbarTone.SUCCESS) }
            }
        )

        PondDetailSheet.SAMPLE -> AddSamplingBottomSheet(
            cycles = listOfNotNull(snap.activeCycle),
            preselectedCycleId = snap.activeCycle?.id,
            onDismiss = onDismiss,
            onSave = { _, cnt, kg, surv ->
                viewModel.saveSampling(cnt, kg, surv)
                scope.launch { snackbarState.show(sampleSavedMsg, FarmSnackbarTone.SUCCESS) }
            }
        )

        PondDetailSheet.WATER_TABLE -> ChartTableBottomSheet(
            title = stringResource(R.string.fish_water_chart_title),
            primaryHeader = metric.localizedLabel(state.tempUnit),
            secondaryHeader = stringResource(R.string.fish_table_temp_header),
            rows = state.waterTests.reversed().map { t ->
                ChartTableRow(
                    label = snap.pond.name,
                    primaryValue = extractWaterMetricValue(t, metric, state.tempUnit)?.let {
                        AppFormatter.formatNumber(it, decimals = 2, config = cfg, southAsianGrouping = false)
                    } ?: AppFormatter.EM_DASH,
                    secondaryValue = t.tempC?.let { formatTemperature(it, state.tempUnit, cfg, decimals = 1) }
                )
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun PondHeroCard(state: PondDetailUiState) {
    val cfg = FarmTheme.formatConfig
    val snap = state.snapshot ?: return
    val header = snap.activeCycle?.code ?: stringResource(snap.pond.waterSource.labelRes())
    val vitals = FishFormulas.evaluateWaterVitals(snap.latestWater, state.safeRanges, cfg, state.tempUnit)
        .map { it.copy(label = localizeWaterVitalLabel(it.label)) }
    FarmCard {
        Text(header, style = FarmTheme.typography.sectionTitle)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.fish_kpi_biomass),
                value = AppFormatter.formatWeight(snap.biomassKg, WeightUnit.KG, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.fish_kpi_survival),
                value = snap.survivalPct?.let { AppFormatter.formatPercent(it, 0, cfg) } ?: AppFormatter.EM_DASH,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.pnl_net_profit),
                value = AppFormatter.formatMoney(state.unitProfit?.netMinor, cfg),
                modifier = Modifier.weight(1f)
            )
        }
        if (vitals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            VitalStrip(readings = vitals)
        }
    }
}

package com.farmbook.app.feature.poultry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.filterIntInput
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.DatePickerSheet
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.BatchSnapshot
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.feature.common.DueAndPaymentMethodSection
import com.farmbook.app.feature.common.PaymentMethodOption
import com.farmbook.app.feature.common.computePaidAndDueMinor
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

private enum class BatchDetailSheet {
    NONE,
    DAILY,
    WEIGH,
    TABLE,
    CLOSE_CONFIRM
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchDetailRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BatchDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cfg = FarmTheme.formatConfig
    val snackbar = rememberFarmSnackbarState()
    var sheet by remember { mutableStateOf(BatchDetailSheet.NONE) }
    val dailySavedMsg = stringResource(R.string.poultry_daily_saved)
    val weighSavedMsg = stringResource(R.string.poultry_weigh_saved)
    val batchClosedMsg = stringResource(R.string.poultry_batch_closed_msg)

    val snap = state.snapshot
    if (state.isLoading) {
        Box(modifier.fillMaxSize().background(FarmTheme.colors.bg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = FarmTheme.colors.brand)
        }
        return
    }
    if (snap == null) {
        EmptyState(
            title = stringResource(R.string.poultry_batches_empty_title),
            message = stringResource(R.string.poultry_batches_empty_message),
            ctaText = stringResource(R.string.action_back),
            onCtaClick = onBackClick
        )
        return
    }

    val accent = FarmTheme.projectAccent(ProjectModuleType.POULTRY)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = { FarmSnackbarHost(state = snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(snap.batch.batchCode, style = FarmTheme.typography.screenTitle, color = FarmTheme.colors.ink)
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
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
            item(key = "batch_hero") { BatchDetailHeroCard(snap) }
            item(key = "batch_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                    PrimaryButton(
                        text = stringResource(R.string.poultry_daily_log_add),
                        onClick = { sheet = BatchDetailSheet.DAILY },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = stringResource(R.string.poultry_sample_weigh_add),
                        onClick = { sheet = BatchDetailSheet.WEIGH },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (state.weighings.isNotEmpty() || state.strainCurves.isNotEmpty()) {
                item(key = "batch_chart") {
                    ChartCard(
                        title = stringResource(R.string.poultry_growth_chart_title),
                        selectedPeriod = ChartPeriod.ALL,
                        onPeriodSelected = {},
                        periods = listOf(ChartPeriod.ALL),
                        onViewAsTableClick = { sheet = BatchDetailSheet.TABLE },
                        insight = stringResource(R.string.poultry_growth_chart_insight, snap.batch.strain)
                    ) {
                        PoultryWeightVsStandardChart(weighings = state.weighings, curves = state.strainCurves)
                    }
                }
            }
            item(key = "batch_closing") {
                BatchClosingCard(
                    state = state,
                    onOpenCloseDialog = { sheet = BatchDetailSheet.CLOSE_CONFIRM },
                    onLoadVaccines = viewModel::loadStandardVaccines
                )
            }
            items(state.healthEvents, key = { "bh_${it.id}" }) { ev ->
                FarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                            Text(
                                text = AppFormatter.formatDate(ev.date, cfg, DateStyle.MEDIUM),
                                style = FarmTheme.typography.label,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                        Checkbox(checked = ev.done, onCheckedChange = { viewModel.toggleHealthDone(ev) })
                    }
                }
            }
            items(state.dailies, key = { "bd_${it.id}" }) { daily ->
                FarmCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                text = AppFormatter.formatDate(daily.date, cfg, DateStyle.MEDIUM),
                                style = FarmTheme.typography.sectionTitle,
                                color = FarmTheme.colors.ink
                            )
                            Text(
                                text = stringResource(
                                    R.string.poultry_dead_cull_fmt,
                                    AppFormatter.formatNumber(daily.mortalityCount, 0, cfg),
                                    AppFormatter.formatNumber(daily.cullCount, 0, cfg)
                                ),
                                style = FarmTheme.typography.label,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                        Text(
                            text = AppFormatter.formatFeed(daily.feedKg, state.feedUnit, cfg),
                            style = FarmTheme.typography.numericBody,
                            color = FarmTheme.colors.ink
                        )
                    }
                }
            }
        }
    }

    when (sheet) {
        BatchDetailSheet.NONE -> Unit

        BatchDetailSheet.DAILY -> FastDailyLogBottomSheet(
            batches = listOf(snap.batch),
            existingDailies = state.dailies,
            feedInventory = state.feedInventory,
            preselectedBatchId = snap.batch.id,
            onDismiss = { sheet = BatchDetailSheet.NONE },
            onSave = { daily, feedItemId ->
                viewModel.saveDaily(daily, feedItemId)
                snackbar.show(dailySavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        BatchDetailSheet.WEIGH -> SampleWeighBottomSheet(
            batches = listOf(snap.batch),
            preselectedBatchId = snap.batch.id,
            onDismiss = { sheet = BatchDetailSheet.NONE },
            onSave = { _, cnt, kg, list ->
                viewModel.saveWeighing(cnt, kg, list)
                snackbar.show(weighSavedMsg, FarmSnackbarTone.SUCCESS)
            }
        )

        BatchDetailSheet.TABLE -> ChartTableBottomSheet(
            title = stringResource(R.string.poultry_growth_chart_title),
            primaryHeader = stringResource(R.string.poultry_avg_weight_g),
            secondaryHeader = stringResource(R.string.poultry_fcr_label),
            rows = state.weighings.map {
                ChartTableRow(
                    label = stringResource(R.string.poultry_age_days, AppFormatter.formatNumber(it.ageDays, 0, cfg)),
                    primaryValue = AppFormatter.formatWeight(it.avgWeightG / 1000.0, WeightUnit.G, cfg),
                    secondaryValue = it.fcrSoFar?.let { f -> AppFormatter.formatNumber(f, 2, cfg) }
                )
            },
            onDismiss = { sheet = BatchDetailSheet.NONE }
        )

        BatchDetailSheet.CLOSE_CONFIRM -> CloseBatchSaleSheet(
            snap = snap,
            totalBatchCostMinor = state.totalBatchCostMinor,
            onDismiss = { sheet = BatchDetailSheet.NONE },
            onConfirmClose = { request ->
                viewModel.closeBatch(request)
                sheet = BatchDetailSheet.NONE
                snackbar.show(batchClosedMsg, FarmSnackbarTone.SUCCESS)
            }
        )
    }
}

@Composable
private fun CloseBatchSaleSheet(
    snap: BatchSnapshot,
    totalBatchCostMinor: Long,
    onDismiss: () -> Unit,
    onConfirmClose: (BatchCloseSaleRequest) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val initialBirds = remember(snap.liveCount, cfg) {
        AppFormatter.formatNumber(snap.liveCount, 0, cfg, southAsianGrouping = false)
    }
    val estTotalKg = remember(snap) {
        snap.latestWeighing?.avgWeightG?.let { avgG ->
            (snap.liveCount * avgG / 1000.0).takeIf { it > 0.0 }
        }
    }
    val initialKg = remember(estTotalKg, cfg) {
        estTotalKg?.let { AppFormatter.formatNumber(it, 1, cfg, southAsianGrouping = false) }.orEmpty()
    }
    var closedDate by remember { mutableStateOf(LocalDate.now()) }
    var birdsText by remember(initialBirds) { mutableStateOf(initialBirds) }
    var kgText by remember(initialKg) { mutableStateOf(initialKg) }
    var revenueText by remember { mutableStateOf("") }
    var buyerName by remember { mutableStateOf("") }
    var isFullPaid by remember { mutableStateOf(true) }
    var paidText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethodOption.CASH.storageKey) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedRevenue = AppFormatter.parseMoneyToPoisha(revenueText, cfg)
    val revenueMinor = parsedRevenue?.first?.poisha ?: 0L

    FarmSheet(
        title = "${stringResource(R.string.poultry_close_batch)} · ${snap.batch.batchCode}",
        subtitle = stringResource(
            R.string.poultry_close_total_cost_fmt,
            AppFormatter.formatMoney(totalBatchCostMinor, cfg)
        ),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = revenueText.isNotBlank() || buyerName.isNotBlank() || note.isNotBlank(),
        primaryLabel = stringResource(R.string.poultry_close_batch),
        onPrimaryClick = {
            val (paidMinor, _) = computePaidAndDueMinor(
                totalMinor = revenueMinor,
                isFullPaid = isFullPaid,
                paidText = paidText,
                cfg = cfg
            )
            onConfirmClose(
                BatchCloseSaleRequest(
                    closedDate = closedDate,
                    soldBirdsCount = AppFormatter.parseLong(birdsText)?.toInt()?.coerceAtLeast(0),
                    soldWeightKg = AppFormatter.parseNumber(kgText)?.takeIf { it > 0.0 },
                    revenueMinor = revenueMinor,
                    paidMinor = paidMinor,
                    buyerName = buyerName,
                    paymentMethod = paymentMethod,
                    note = note,
                    audit = parsedRevenue?.second
                )
            )
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FarmTheme.shapes.input)
                .clickable { showDatePicker = true }
                .padding(vertical = FarmTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = FarmTheme.colors.brand)
            Text(
                text = AppFormatter.formatDate(closedDate, cfg, DateStyle.MEDIUM),
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.ink
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = birdsText,
                onValueChange = { birdsText = filterIntInput(it) },
                label = { Text(stringResource(R.string.poultry_close_birds_sold_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = kgText,
                onValueChange = { kgText = filterDecimalInput(it) },
                label = { Text(stringResource(R.string.poultry_close_weight_kg_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = revenueText,
            onValueChange = { revenueText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.poultry_close_revenue_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = buyerName,
            onValueChange = { buyerName = it },
            label = { Text(stringResource(R.string.money_party_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (revenueMinor > 0L) {
            DueAndPaymentMethodSection(
                cfg = cfg,
                totalMinor = revenueMinor,
                isFullPaid = isFullPaid,
                onFullPaidChange = { isFullPaid = it },
                paidText = paidText,
                onPaidTextChange = { paidText = it },
                paymentMethod = paymentMethod,
                onPaymentMethodChange = { paymentMethod = it }
            )
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(R.string.qa_note_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showDatePicker) {
        DatePickerSheet(
            title = stringResource(R.string.picker_pick_date),
            initialDate = closedDate,
            onDateSelected = {
                closedDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
            config = cfg
        )
    }
}

@Composable
private fun BatchDetailHeroCard(snap: BatchSnapshot) {
    val cfg = FarmTheme.formatConfig
    FarmCard {
        val typeLabel = stringResource(snap.batch.batchType.labelRes())
        val ageLabel = stringResource(R.string.poultry_age_days, AppFormatter.formatNumber(snap.ageDays, 0, cfg))
        Text(
            text = "${snap.batch.strain} · $typeLabel · $ageLabel",
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        snap.batch.closedDate?.let { closed ->
            Text(
                text = stringResource(
                    R.string.poultry_batch_closed_badge,
                    AppFormatter.formatDate(closed, cfg, DateStyle.MEDIUM)
                ),
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.unit_batch),
                value = "${AppFormatter.formatNumber(snap.liveCount, 0, cfg)}/${
                    AppFormatter.formatNumber(snap.batch.initialCount, 0, cfg)
                }",
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.poultry_fcr_label),
                value = AppFormatter.formatNumber(snap.fcr, 2, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.poultry_epef_label),
                value = AppFormatter.formatNumber(snap.epef, 0, cfg),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BatchClosingCard(state: BatchDetailUiState, onOpenCloseDialog: () -> Unit, onLoadVaccines: () -> Unit) {
    val cfg = FarmTheme.formatConfig
    val report = state.closingReport ?: return
    val snap = state.snapshot ?: return
    FarmCard {
        Text(
            stringResource(R.string.poultry_closing_report),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            KpiTile(
                label = stringResource(R.string.poultry_cost_per_bird),
                value = AppFormatter.formatMoney(report.costPerBirdMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.poultry_cost_per_kg),
                value = AppFormatter.formatMoney(report.costPerKgMinor, cfg),
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.pnl_net_profit),
                value = AppFormatter.formatMoney(state.unitProfit?.netMinor, cfg),
                modifier = Modifier.weight(1f)
            )
        }
        if ((state.unitProfit?.incomeMinor ?: 0L) > 0L) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                KpiTile(
                    label = stringResource(R.string.today_income_label),
                    value = AppFormatter.formatMoney(state.unitProfit?.incomeMinor, cfg),
                    accentColor = FarmTheme.colors.gain,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.today_cost_label),
                    value = AppFormatter.formatMoney(state.totalBatchCostMinor, cfg),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (state.consumedFeedCostMinor > 0L) {
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            Text(
                text = stringResource(
                    R.string.poultry_feed_cost_summary_fmt,
                    AppFormatter.formatMoney(state.consumedFeedCostMinor, cfg)
                ),
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            SecondaryButton(
                text = stringResource(R.string.poultry_load_vaccine_schedule),
                onClick = onLoadVaccines,
                modifier = Modifier.weight(1f)
            )
            if (snap.batch.status == BatchStatus.ACTIVE) {
                PrimaryButton(
                    text = stringResource(R.string.poultry_close_batch),
                    onClick = onOpenCloseDialog,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

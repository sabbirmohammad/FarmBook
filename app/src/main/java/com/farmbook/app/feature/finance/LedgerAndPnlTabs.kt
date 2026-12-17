package com.farmbook.app.feature.finance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.HorizontalBreakdownBars
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PairedColumnChart
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.showUndoSnackbar
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun LedgerTabContent(
    state: MoneyUiState,
    snackbarHostState: SnackbarHostState,
    onProjectFilter: (String?) -> Unit,
    onKindFilter: (LedgerKind?) -> Unit,
    onPeriodFilter: (ChartPeriod) -> Unit,
    onSearchQuery: (String) -> Unit,
    onSaveEntry: (LedgerEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onRestoreEntry: (String) -> Unit
) {
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val deletedMsg = stringResource(R.string.money_deleted_entry)
    val undoLabel = stringResource(R.string.action_undo)

    Column(modifier = Modifier.fillMaxSize()) {
        LedgerFilterHeader(
            state = state,
            onProjectFilter = onProjectFilter,
            onKindFilter = onKindFilter,
            onPeriodFilter = onPeriodFilter,
            onSearchQuery = onSearchQuery,
            onAddClick = {
                editingEntry = null
                showAddSheet = true
            }
        )

        if (state.filteredEntries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.money_tab_ledger),
                    message = stringResource(R.string.today_insight_empty),
                    ctaText = stringResource(R.string.money_add_entry),
                    onCtaClick = { showAddSheet = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = FarmTheme.spacing.screenPadding,
                    end = FarmTheme.spacing.screenPadding,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                items(state.filteredEntries, key = { it.id }) { entry ->
                    val projectName = state.projects.firstOrNull { it.id == entry.projectId }?.name.orEmpty()
                    LedgerEntryRowCard(
                        entry = entry,
                        projectName = projectName,
                        currencyCode = state.currencyCode,
                        onClick = {
                            editingEntry = entry
                            showAddSheet = true
                        },
                        onDelete = {
                            onDeleteEntry(entry.id)
                            scope.launch {
                                snackbarHostState.showUndoSnackbar(deletedMsg, undoLabel) {
                                    onRestoreEntry(entry.id)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        LedgerEntryEditorSheet(
            state = state,
            existing = editingEntry,
            onDismiss = { showAddSheet = false },
            onSave = { entry ->
                onSaveEntry(entry)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun LedgerFilterHeader(
    state: MoneyUiState,
    onProjectFilter: (String?) -> Unit,
    onKindFilter: (LedgerKind?) -> Unit,
    onPeriodFilter: (ChartPeriod) -> Unit,
    onSearchQuery: (String) -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FarmTheme.spacing.screenPadding, vertical = FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQuery,
            placeholder = { Text(stringResource(R.string.money_search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = FarmTheme.shapes.input,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            FilterChip(
                selected = state.selectedProjectId == null,
                onClick = { onProjectFilter(null) },
                label = { Text(stringResource(R.string.money_all_projects)) }
            )
            state.projects.forEach { proj ->
                FilterChip(
                    selected = state.selectedProjectId == proj.id,
                    onClick = { onProjectFilter(proj.id) },
                    label = { Text(proj.name) }
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            FilterChip(
                selected = state.selectedKind == null,
                onClick = { onKindFilter(null) },
                label = { Text(stringResource(R.string.money_all_kinds)) }
            )
            LedgerKind.entries.forEach { kind ->
                FilterChip(
                    selected = state.selectedKind == kind,
                    onClick = { onKindFilter(kind) },
                    label = { Text(stringResource(kind.labelRes())) }
                )
            }
            ChartPeriod.entries.forEach { period ->
                FilterChip(
                    selected = state.selectedPeriod == period,
                    onClick = { onPeriodFilter(period) },
                    label = { Text(stringResource(period.labelRes)) }
                )
            }
        }

        FarmCard(containerColor = FarmTheme.colors.surfaceAlt) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        stringResource(R.string.today_income_label),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
                    )
                    Text(
                        MoneyFormatter.format(state.filteredIncomeMinor, state.currencyCode),
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.gain
                    )
                }
                Column {
                    Text(
                        stringResource(R.string.today_cost_label),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
                    )
                    Text(
                        MoneyFormatter.format(state.filteredCostMinor, state.currencyCode),
                        style = FarmTheme.typography.numericLabel,
                        color = FarmTheme.colors.loss
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.money_net_label),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
                    )
                    Text(
                        MoneyFormatter.format(state.filteredNetMinor, state.currencyCode, showSign = true),
                        style = FarmTheme.typography.numericBody,
                        color = FarmTheme.colors.ink
                    )
                }
            }
        }

        SecondaryButton(
            text = stringResource(R.string.money_add_entry),
            onClick = onAddClick,
            leadingIcon = Icons.Rounded.Add,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LedgerEntryRowCard(
    entry: LedgerEntry,
    projectName: String,
    currencyCode: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    FarmCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.category, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                val subtitle = listOfNotNull(
                    projectName.ifBlank { null },
                    entry.date.toString(),
                    entry.partyName
                ).joinToString(" · ")
                Text(subtitle, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
            }
            val signed = when (entry.kind) {
                LedgerKind.INCOME -> entry.amountMinor
                LedgerKind.EXPENSE, LedgerKind.LABOUR, LedgerKind.INVESTMENT -> -entry.amountMinor
            }
            Text(
                text = MoneyFormatter.format(signed, currencyCode, showSign = true),
                style = FarmTheme.typography.numericBody,
                color = if (signed >= 0L) FarmTheme.colors.gain else FarmTheme.colors.loss
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.sizeIn(
                    minWidth = FarmTheme.spacing.minTouchTarget,
                    minHeight = FarmTheme.spacing.minTouchTarget
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.money_delete_entry),
                    tint = FarmTheme.colors.inkMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerEntryEditorSheet(
    state: MoneyUiState,
    existing: LedgerEntry?,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit
) {
    var projectId by remember(existing, state.projects) {
        mutableStateOf(existing?.projectId ?: state.selectedProjectId ?: state.projects.firstOrNull()?.id.orEmpty())
    }
    var kind by remember(existing) { mutableStateOf(existing?.kind ?: LedgerKind.EXPENSE) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Feed") }
    var amountText by remember(existing) {
        mutableStateOf(
            existing?.let {
                MoneyFormatter.toMajorDouble(it.amountMinor, state.currencyCode).toString()
            }.orEmpty()
        )
    }
    var party by remember(existing) { mutableStateOf(existing?.partyName.orEmpty()) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var receiptUri by remember(existing) { mutableStateOf(existing?.receiptUri) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { receiptUri = it.toString() }
    }

    FarmBottomSheet(
        title = stringResource(if (existing == null) R.string.money_add_entry else R.string.money_edit_entry),
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            LedgerKindAndProjectSelector(
                projects = state.projects,
                selectedKind = kind,
                onSelectKind = { kind = it },
                selectedProjectId = projectId,
                onSelectProject = { projectId = it }
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw -> amountText = raw.filter { it.isDigit() || it == '.' } },
                label = { Text(stringResource(R.string.qa_amount_label)) },
                suffix = { Text(state.currencyCode) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text(stringResource(R.string.qa_category_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = party,
                onValueChange = { party = it },
                label = { Text(stringResource(R.string.money_party_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.qa_note_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SecondaryButton(
                text = if (receiptUri == null) {
                    stringResource(R.string.money_attach_receipt)
                } else {
                    stringResource(R.string.money_receipt_attached)
                },
                onClick = { photoPicker.launch("image/*") },
                leadingIcon = Icons.Rounded.PhotoCamera,
                modifier = Modifier.fillMaxWidth()
            )

            val parsedMinor = MoneyFormatter.fromMajorString(amountText, state.currencyCode) ?: 0L
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = projectId.isNotBlank() && parsedMinor > 0L,
                onClick = {
                    onSave(
                        buildLedgerEntry(existing, projectId, kind, category, parsedMinor, party, note, receiptUri)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerKindAndProjectSelector(
    projects: List<com.farmbook.app.domain.model.Project>,
    selectedKind: LedgerKind,
    onSelectKind: (LedgerKind) -> Unit,
    selectedProjectId: String,
    onSelectProject: (String) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        LedgerKind.entries.forEach { k ->
            FilterChip(
                selected = selectedKind == k,
                onClick = { onSelectKind(k) },
                label = { Text(stringResource(k.labelRes())) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FarmTheme.colors.brand,
                    selectedLabelColor = FarmTheme.colors.onBrand
                )
            )
        }
    }
    if (projects.isNotEmpty()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            projects.forEach { proj ->
                FilterChip(
                    selected = selectedProjectId == proj.id,
                    onClick = { onSelectProject(proj.id) },
                    label = { Text(proj.name) },
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line)
                )
            }
        }
    }
}

private fun buildLedgerEntry(
    existing: LedgerEntry?,
    projectId: String,
    kind: LedgerKind,
    category: String,
    amountMinor: Long,
    party: String,
    note: String,
    receiptUri: String?
): LedgerEntry = existing?.copy(
    projectId = projectId,
    kind = kind,
    category = category.ifBlank { "General" },
    amountMinor = amountMinor,
    paidAmountMinor = amountMinor,
    partyName = party.ifBlank { null },
    note = note.ifBlank { null },
    receiptUri = receiptUri
) ?: LedgerEntry(
    projectId = projectId,
    kind = kind,
    category = category.ifBlank { "General" },
    amountMinor = amountMinor,
    date = LocalDate.now(),
    partyName = party.ifBlank { null },
    receiptUri = receiptUri,
    note = note.ifBlank { null }
)

@Composable
fun PnlTabContent(state: MoneyUiState, onPeriodSelected: (ChartPeriod) -> Unit) {
    var showTrendTable by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FarmTheme.spacing.screenPadding,
            end = FarmTheme.spacing.screenPadding,
            top = FarmTheme.spacing.sm,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
    ) {
        item(key = "pnl_statement") {
            FarmCard {
                Text(
                    stringResource(R.string.pnl_statement_title),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                StatementLine(
                    stringResource(R.string.today_income_label),
                    MoneyFormatter.format(state.pnl.incomeMinor, state.currencyCode),
                    FarmTheme.colors.gain
                )
                StatementLine(
                    stringResource(R.string.pnl_operating_cost),
                    MoneyFormatter.format(state.pnl.expenseMinor, state.currencyCode),
                    FarmTheme.colors.ink
                )
                StatementLine(
                    stringResource(R.string.pnl_labour_cost),
                    MoneyFormatter.format(state.pnl.labourMinor, state.currencyCode),
                    FarmTheme.colors.ink
                )
                StatementLine(
                    stringResource(R.string.pnl_depreciation),
                    MoneyFormatter.format(state.pnl.depreciationMinor, state.currencyCode),
                    FarmTheme.colors.inkMuted
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
                    color = FarmTheme.colors.line
                )
                StatementLine(
                    stringResource(R.string.pnl_net_profit),
                    MoneyFormatter.format(state.pnl.netProfitMinor, state.currencyCode, showSign = true),
                    if (state.pnl.netProfitMinor >= 0L) FarmTheme.colors.gain else FarmTheme.colors.loss
                )
            }
        }

        item(key = "pnl_kpis") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                KpiTile(
                    label = stringResource(R.string.pnl_roi),
                    value =
                        state.pnl.roiPct?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: MoneyFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_payback),
                    value =
                        state.pnl.paybackMonths?.let { stringResource(R.string.pnl_months_suffix, it) }
                            ?: MoneyFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_break_even),
                    value = MoneyFormatter.format(state.pnl.breakEvenPerUnitMinor, state.currencyCode),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "pnl_chart") {
            ChartCard(
                title = stringResource(R.string.pnl_monthly_trend),
                selectedPeriod = state.selectedPeriod,
                onPeriodSelected = onPeriodSelected,
                onViewAsTableClick = { showTrendTable = true },
                insight = stringResource(R.string.pnl_monthly_insight)
            ) {
                PairedColumnChart(
                    labels = state.monthlyTrend.map { it.yearMonth.takeLast(2) },
                    primarySeries = state.monthlyTrend.map {
                        MoneyFormatter.toMajorDouble(it.incomeMinor, state.currencyCode)
                    },
                    secondarySeries = state.monthlyTrend.map {
                        MoneyFormatter.toMajorDouble(it.costMinor, state.currencyCode)
                    }
                )
            }
        }

        if (state.topDrivers.isNotEmpty()) {
            item(key = "cost_breakdown") {
                FarmCard {
                    Text(
                        stringResource(R.string.pnl_top_drivers),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                    HorizontalBreakdownBars(
                        items = state.topDrivers.map {
                            Triple(it.category, it.totalMinor, MoneyFormatter.format(it.totalMinor, state.currencyCode))
                        },
                        barColor = FarmTheme.colors.loss
                    )
                }
            }
        }

        if (state.budgetProgress.isNotEmpty()) {
            item(key = "budget_actual") {
                FarmCard {
                    Text(
                        stringResource(R.string.pnl_budget_vs_actual),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        state.budgetProgress.forEach { b ->
                            val barColor = when {
                                b.ratio >= 1f -> FarmTheme.colors.loss
                                b.ratio >= 0.8f -> FarmTheme.colors.warn
                                else -> FarmTheme.colors.brand
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        b.projectName,
                                        style = FarmTheme.typography.label,
                                        color = FarmTheme.colors.ink
                                    )
                                    Text(
                                        "${MoneyFormatter.format(
                                            b.actualMinor,
                                            state.currencyCode
                                        )} / ${MoneyFormatter.format(b.budgetMinor, state.currencyCode)}",
                                        style = FarmTheme.typography.numericLabel,
                                        color = FarmTheme.colors.inkMuted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(FarmTheme.colors.surfaceAlt)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(b.ratio.coerceIn(0.03f, 1f))
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTrendTable) {
        ChartTableBottomSheet(
            title = stringResource(R.string.pnl_monthly_trend),
            primaryHeader = stringResource(R.string.today_income_label),
            secondaryHeader = stringResource(R.string.today_cost_label),
            rows = state.monthlyTrend.map { point ->
                ChartTableRow(
                    label = point.yearMonth,
                    primaryValue = MoneyFormatter.format(point.incomeMinor, state.currencyCode),
                    secondaryValue = MoneyFormatter.format(point.costMinor, state.currencyCode)
                )
            },
            onDismiss = { showTrendTable = false }
        )
    }
}

@Composable
private fun StatementLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
        Text(value, style = FarmTheme.typography.numericBody, color = valueColor)
    }
}

private fun LedgerKind.labelRes(): Int = when (this) {
    LedgerKind.INVESTMENT -> R.string.money_kind_investment
    LedgerKind.EXPENSE -> R.string.money_kind_expense
    LedgerKind.LABOUR -> R.string.money_kind_labour
    LedgerKind.INCOME -> R.string.money_kind_income
}

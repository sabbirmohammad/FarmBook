package com.farmbook.app.feature.finance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.MoneyAudit
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.common.format.formatMonthShort
import com.farmbook.app.core.common.format.poishaToDisplayMajor
import com.farmbook.app.core.designsystem.component.ChartCard
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.component.ChartTableBottomSheet
import com.farmbook.app.core.designsystem.component.ChartTableRow
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.DatePickerSheet
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.FilterActionPill
import com.farmbook.app.core.designsystem.component.FilterDropdownPill
import com.farmbook.app.core.designsystem.component.HorizontalBreakdownBars
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.PairedColumnChart
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.FinanceEngineFormulas
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.feature.common.DueAndPaymentMethodSection
import com.farmbook.app.feature.common.PaymentMethodOption
import com.farmbook.app.feature.common.computePaidAndDueMinor
import com.farmbook.app.feature.common.labelRes
import com.farmbook.app.feature.common.resolvePaymentMethodLabelRes
import java.time.LocalDate
import java.time.YearMonth

private enum class LedgerFilterPicker {
    NONE,
    PROJECT,
    KIND,
    PERIOD
}

@Composable
fun LedgerTabContent(
    state: MoneyUiState,
    onProjectFilter: (String?) -> Unit,
    onKindFilter: (LedgerKind?) -> Unit,
    onPeriodFilter: (ChartPeriod) -> Unit,
    onSearchQuery: (String) -> Unit,
    onSaveEntry: (LedgerEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onRestoreEntry: (String) -> Unit,
    onDueOnlyFilter: (Boolean) -> Unit = {},
    onSettleDue: (LedgerEntry, Long) -> Unit = { _, _ -> }
) {
    val cfg = FarmTheme.formatConfig
    val snackbar = LocalFarmSnackbar.current
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showDueReportSheet by remember { mutableStateOf(false) }
    var settleTarget by remember { mutableStateOf<LedgerEntry?>(null) }
    var activePicker by remember { mutableStateOf(LedgerFilterPicker.NONE) }
    val deletedMsg = stringResource(R.string.money_deleted_entry)
    val savedMsg = stringResource(R.string.ledger_saved_msg)
    val settledMsg = stringResource(R.string.money_settle_saved_msg)
    val undoLabel = stringResource(R.string.action_undo)
    val unnamedParty = stringResource(R.string.money_due_unnamed_party)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = FarmTheme.spacing.screenPadding,
            end = FarmTheme.spacing.screenPadding,
            top = FarmTheme.spacing.xs,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        item(key = "ledger_controls") {
            LedgerCompactControlsBar(
                state = state,
                onSearchQuery = onSearchQuery,
                onOpenPicker = { activePicker = it },
                onToggleDueOnly = { onDueOnlyFilter(!state.dueOnly) },
                onResetFilters = {
                    onProjectFilter(null)
                    onKindFilter(null)
                    onPeriodFilter(ChartPeriod.D30)
                    onDueOnlyFilter(false)
                    onSearchQuery("")
                }
            )
        }

        item(key = "ledger_summary") {
            LedgerSummaryCard(
                state = state,
                cfg = cfg,
                showAddButton = state.filteredEntries.isNotEmpty(),
                onAddClick = {
                    editingEntry = null
                    showAddSheet = true
                }
            )
        }

        if (state.dueTotals.openEntryCount > 0) {
            item(key = "ledger_due_card") {
                DuePartySummaryCard(
                    dueTotals = state.dueTotals,
                    cfg = cfg,
                    dueOnlyActive = state.dueOnly,
                    onFilterDueOnly = { onDueOnlyFilter(!state.dueOnly) },
                    onOpenDuesReport = { showDueReportSheet = true }
                )
            }
        }

        if (state.filteredEntries.isEmpty()) {
            item(key = "ledger_empty") {
                EmptyState(
                    title = stringResource(R.string.money_tab_ledger),
                    message = stringResource(R.string.today_insight_empty),
                    ctaText = stringResource(R.string.money_add_entry),
                    onCtaClick = {
                        editingEntry = null
                        showAddSheet = true
                    }
                )
            }
        } else {
            items(state.filteredEntries, key = { it.id }) { entry ->
                val projectName = state.projects.firstOrNull { it.id == entry.projectId }?.name.orEmpty()
                LedgerEntryRowCard(
                    entry = entry,
                    projectName = projectName,
                    cfg = cfg,
                    onClick = {
                        editingEntry = entry
                        showAddSheet = true
                    },
                    onSettleClick = { settleTarget = entry },
                    onDelete = {
                        onDeleteEntry(entry.id)
                        snackbar?.show(deletedMsg, FarmSnackbarTone.DEFAULT, undoLabel) {
                            onRestoreEntry(entry.id)
                        }
                    }
                )
            }
        }
    }

    LedgerFilterPickerHost(
        activePicker = activePicker,
        state = state,
        onProjectFilter = onProjectFilter,
        onKindFilter = onKindFilter,
        onPeriodFilter = onPeriodFilter,
        onDismiss = { activePicker = LedgerFilterPicker.NONE }
    )

    if (showAddSheet) {
        LedgerEntryEditorSheet(
            state = state,
            cfg = cfg,
            existing = editingEntry,
            onDismiss = { showAddSheet = false },
            onSave = { entry ->
                onSaveEntry(entry)
                showAddSheet = false
                snackbar?.show(savedMsg, FarmSnackbarTone.SUCCESS)
            }
        )
    }

    if (showDueReportSheet) {
        val openDueEntries = state.allEntries
            .filter { FinanceEngineFormulas.entryDueMinor(it) > 0L }
            .sortedByDescending { FinanceEngineFormulas.entryDueMinor(it) }
        DueReportSheet(
            dueTotals = state.dueTotals,
            openEntries = openDueEntries,
            projects = state.projects,
            cfg = cfg,
            unnamedPartyLabel = unnamedParty,
            onDismiss = { showDueReportSheet = false },
            onFilterParty = { partyName ->
                onSearchQuery(partyName)
                onDueOnlyFilter(true)
            },
            onSelectEntryToSettle = { entry ->
                showDueReportSheet = false
                settleTarget = entry
            }
        )
    }

    settleTarget?.let { target ->
        SettleDueSheet(
            entry = target,
            cfg = cfg,
            onDismiss = { settleTarget = null },
            onConfirmSettle = { paidNow ->
                onSettleDue(target, paidNow)
                snackbar?.show(settledMsg, FarmSnackbarTone.SUCCESS)
            }
        )
    }
}

@Composable
private fun LedgerCompactControlsBar(
    state: MoneyUiState,
    onSearchQuery: (String) -> Unit,
    onOpenPicker: (LedgerFilterPicker) -> Unit,
    onToggleDueOnly: () -> Unit,
    onResetFilters: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xxs)) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQuery,
            placeholder = { Text(stringResource(R.string.money_search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQuery("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.money_clear_search_cd)
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = FarmTheme.shapes.input,
            modifier = Modifier.fillMaxWidth()
        )
        LedgerFilterPillsRow(
            state = state,
            onOpenPicker = onOpenPicker,
            onToggleDueOnly = onToggleDueOnly,
            onResetFilters = onResetFilters
        )
    }
}

@Composable
private fun LedgerFilterPillsRow(
    state: MoneyUiState,
    onOpenPicker: (LedgerFilterPicker) -> Unit,
    onToggleDueOnly: () -> Unit,
    onResetFilters: () -> Unit
) {
    val allProjectsLabel = stringResource(R.string.money_all_projects)
    val allKindsLabel = stringResource(R.string.money_all_kinds)
    val selectedProjName = state.projects.firstOrNull { it.id == state.selectedProjectId }?.name
    val selectedKindName = state.selectedKind?.let { stringResource(it.labelRes()) }
    val selectedPeriodName = stringResource(state.selectedPeriod.labelRes)
    val hasActiveFilter = state.selectedProjectId != null ||
        state.selectedKind != null ||
        state.selectedPeriod != ChartPeriod.D30 ||
        state.dueOnly ||
        state.searchQuery.isNotBlank()

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_filter_pills"),
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        item(key = "pill_project") {
            FilterDropdownPill(
                label = stringResource(
                    R.string.filter_project_fmt,
                    selectedProjName ?: allProjectsLabel
                ),
                active = state.selectedProjectId != null,
                onClick = { onOpenPicker(LedgerFilterPicker.PROJECT) },
                leadingIcon = {
                    FilterPillIcon(
                        vector = Icons.Rounded.Folder,
                        active = state.selectedProjectId != null
                    )
                }
            )
        }
        item(key = "pill_kind") {
            val kindTint = ledgerKindAccent(state.selectedKind)
            FilterDropdownPill(
                label = stringResource(
                    R.string.filter_type_fmt,
                    selectedKindName ?: allKindsLabel
                ),
                active = state.selectedKind != null,
                accentColor = kindTint,
                onClick = { onOpenPicker(LedgerFilterPicker.KIND) },
                leadingIcon = {
                    FilterPillIcon(
                        vector = Icons.Rounded.Category,
                        active = state.selectedKind != null,
                        tint = kindTint
                    )
                }
            )
        }
        item(key = "pill_period") {
            FilterDropdownPill(
                label = stringResource(R.string.filter_period_fmt, selectedPeriodName),
                active = state.selectedPeriod != ChartPeriod.D30,
                onClick = { onOpenPicker(LedgerFilterPicker.PERIOD) },
                leadingIcon = {
                    FilterPillIcon(
                        vector = Icons.Rounded.DateRange,
                        active = state.selectedPeriod != ChartPeriod.D30
                    )
                }
            )
        }
        item(key = "pill_due") {
            FilterActionPill(
                label = stringResource(R.string.money_due_only_chip),
                active = state.dueOnly,
                accentColor = FarmTheme.colors.warn,
                onClick = onToggleDueOnly
            )
        }
        if (hasActiveFilter) {
            item(key = "pill_reset") {
                FilterActionPill(
                    label = stringResource(R.string.filter_reset_cta),
                    icon = Icons.Rounded.Close,
                    onClick = onResetFilters
                )
            }
        }
    }
}

@Composable
private fun ledgerKindAccent(kind: LedgerKind?): Color = when (kind) {
    LedgerKind.INCOME -> FarmTheme.colors.gain
    LedgerKind.EXPENSE -> FarmTheme.colors.loss
    LedgerKind.LABOUR -> FarmTheme.colors.warn
    else -> FarmTheme.colors.brand
}

@Composable
private fun FilterPillIcon(
    vector: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    tint: Color = FarmTheme.colors.brand
) {
    Icon(
        imageVector = vector,
        contentDescription = null,
        tint = if (active) tint else FarmTheme.colors.inkMuted,
        modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
    )
}

@Composable
private fun LedgerSummaryCard(state: MoneyUiState, cfg: FormatConfig, showAddButton: Boolean, onAddClick: () -> Unit) {
    val periodText = stringResource(state.selectedPeriod.labelRes)
    val countText = AppFormatter.formatNumber(state.filteredEntries.size, 0, cfg)
    FarmCard(containerColor = FarmTheme.colors.surface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$periodText · ${stringResource(R.string.money_entries_count_fmt, countText)}",
                style = FarmTheme.typography.caption,
                color = FarmTheme.colors.inkMuted
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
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
                    AppFormatter.formatMoney(state.filteredIncomeMinor, cfg),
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
                    AppFormatter.formatMoney(state.filteredCostMinor, cfg),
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
                    AppFormatter.formatMoney(state.filteredNetMinor, cfg, showSign = true),
                    style = FarmTheme.typography.numericBody,
                    color = FarmTheme.colors.ink
                )
            }
        }
        if (showAddButton) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
                thickness = FarmTheme.spacing.hairline,
                color = FarmTheme.colors.line
            )
            SecondaryButton(
                text = stringResource(R.string.money_add_entry),
                onClick = onAddClick,
                leadingIcon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun LedgerFilterPickerHost(
    activePicker: LedgerFilterPicker,
    state: MoneyUiState,
    onProjectFilter: (String?) -> Unit,
    onKindFilter: (LedgerKind?) -> Unit,
    onPeriodFilter: (ChartPeriod) -> Unit,
    onDismiss: () -> Unit
) {
    when (activePicker) {
        LedgerFilterPicker.NONE -> Unit

        LedgerFilterPicker.PROJECT -> {
            val allOption = ChoiceOption<String?>(
                value = null,
                title = stringResource(R.string.money_all_projects)
            )
            val projOptions = state.projects.map { proj ->
                ChoiceOption<String?>(value = proj.id, title = proj.name)
            }
            ChoiceSheet(
                title = stringResource(R.string.money_select_project_title),
                options = listOf(allOption) + projOptions,
                selectedValue = state.selectedProjectId,
                onSelect = {
                    onProjectFilter(it)
                    onDismiss()
                },
                onDismiss = onDismiss
            )
        }

        LedgerFilterPicker.KIND -> {
            val allKindOption = ChoiceOption<LedgerKind?>(
                value = null,
                title = stringResource(R.string.money_all_kinds)
            )
            val kindOptions = LedgerKind.entries.map { kind ->
                ChoiceOption<LedgerKind?>(value = kind, title = stringResource(kind.labelRes()))
            }
            ChoiceSheet(
                title = stringResource(R.string.money_select_kind_title),
                options = listOf(allKindOption) + kindOptions,
                selectedValue = state.selectedKind,
                onSelect = {
                    onKindFilter(it)
                    onDismiss()
                },
                onDismiss = onDismiss
            )
        }

        LedgerFilterPicker.PERIOD -> {
            val periodOptions = ChartPeriod.entries.map { period ->
                ChoiceOption(value = period, title = stringResource(period.labelRes))
            }
            ChoiceSheet(
                title = stringResource(R.string.money_select_period_title),
                options = periodOptions,
                selectedValue = state.selectedPeriod,
                onSelect = {
                    onPeriodFilter(it)
                    onDismiss()
                },
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun LedgerEntryRowCard(
    entry: LedgerEntry,
    projectName: String,
    cfg: FormatConfig,
    onClick: () -> Unit,
    onSettleClick: () -> Unit,
    onDelete: () -> Unit
) {
    val kindColor = when (entry.kind) {
        LedgerKind.INCOME -> FarmTheme.colors.gain
        LedgerKind.EXPENSE -> FarmTheme.colors.loss
        LedgerKind.LABOUR -> FarmTheme.colors.warn
        LedgerKind.INVESTMENT -> FarmTheme.colors.brand
    }
    val signed = when (entry.kind) {
        LedgerKind.INCOME -> entry.amountMinor
        LedgerKind.EXPENSE, LedgerKind.LABOUR, LedgerKind.INVESTMENT -> -entry.amountMinor
    }
    val dueMinor = FinanceEngineFormulas.entryDueMinor(entry)
    val isReceivable = FinanceEngineFormulas.isReceivableKind(entry.kind)
    val methodText = stringResource(resolvePaymentMethodLabelRes(entry.paymentMethod))
    FarmCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(kindColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.category, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                val subtitle = listOfNotNull(
                    stringResource(entry.kind.labelRes()),
                    projectName.ifBlank { null },
                    AppFormatter.formatDate(entry.date, cfg, DateStyle.MEDIUM),
                    entry.partyName,
                    methodText.takeIf { entry.paymentMethod != PaymentMethodOption.CASH.storageKey }
                ).joinToString(" · ")
                Text(subtitle, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
                if (dueMinor > 0L) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(FarmTheme.shapes.chip)
                                .background(
                                    if (isReceivable) FarmTheme.colors.gainSoft else FarmTheme.colors.warnSoft
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.money_entry_due_badge_fmt,
                                    AppFormatter.formatMoney(dueMinor, cfg)
                                ),
                                style = FarmTheme.typography.caption,
                                color = if (isReceivable) FarmTheme.colors.gain else FarmTheme.colors.warn
                            )
                        }
                        FilterActionPill(
                            label = stringResource(R.string.money_settle_btn),
                            active = true,
                            accentColor = if (isReceivable) FarmTheme.colors.gain else FarmTheme.colors.brand,
                            onClick = onSettleClick
                        )
                    }
                }
            }
            Text(
                text = AppFormatter.formatMoney(signed, cfg, showSign = true),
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

@Composable
private fun LedgerEntryEditorSheet(
    state: MoneyUiState,
    cfg: FormatConfig,
    existing: LedgerEntry?,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit
) {
    val defaultFeedCat = stringResource(R.string.ledger_default_category_feed)
    val defaultGeneralCat = stringResource(R.string.ledger_default_category_general)
    val baseline = remember(existing, state.projects, state.selectedProjectId, cfg, defaultFeedCat) {
        buildLedgerEditorBaseline(existing, state.projects, state.selectedProjectId, cfg, defaultFeedCat)
    }
    var projectId by remember(baseline) { mutableStateOf(baseline.projectId) }
    var kind by remember(baseline) { mutableStateOf(baseline.kind) }
    var category by remember(baseline) { mutableStateOf(baseline.category) }
    var amountText by remember(baseline) { mutableStateOf(baseline.amountText) }
    var date by remember(baseline) { mutableStateOf(baseline.date) }
    var party by remember(baseline) { mutableStateOf(baseline.party) }
    var note by remember(baseline) { mutableStateOf(baseline.note) }
    var isFullPaid by remember(baseline) { mutableStateOf(baseline.isFullPaid) }
    var paidText by remember(baseline) { mutableStateOf(baseline.paidText) }
    var paymentMethod by remember(baseline) { mutableStateOf(baseline.paymentMethod) }
    var receiptUri by remember(baseline) { mutableStateOf(baseline.receiptUri) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { receiptUri = it.toString() }
    }
    val currentDraft = LedgerEditorInputs(
        projectId = projectId,
        kind = kind,
        category = category,
        amountText = amountText,
        date = date,
        party = party,
        note = note,
        isFullPaid = isFullPaid,
        paidText = paidText,
        paymentMethod = paymentMethod,
        receiptUri = receiptUri
    )
    val parsed = AppFormatter.parseMoneyToPoisha(amountText, cfg)

    FarmSheet(
        title = stringResource(if (existing == null) R.string.money_add_entry else R.string.money_edit_entry),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = baseline.isChanged(currentDraft),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = projectId.isNotBlank() && parsed != null && parsed.first.isPositive,
        onPrimaryClick = {
            val (money, audit) = parsed ?: return@FarmSheet
            val (paidMinor, _) = computePaidAndDueMinor(
                totalMinor = money.poisha,
                isFullPaid = kind == LedgerKind.INVESTMENT || isFullPaid,
                paidText = paidText,
                cfg = cfg
            )
            onSave(
                buildLedgerEntry(
                    LedgerEntryDraft(
                        existing = existing,
                        projectId = projectId,
                        kind = kind,
                        category = category.ifBlank { defaultGeneralCat },
                        amountMinor = money.poisha,
                        paidAmountMinor = paidMinor,
                        paymentMethod = paymentMethod,
                        audit = audit,
                        date = date,
                        party = party,
                        note = note,
                        receiptUri = receiptUri
                    )
                )
            )
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        LedgerKindAndProjectSelector(
            projects = state.projects,
            selectedKind = kind,
            onSelectKind = { kind = it },
            selectedProjectId = projectId,
            onSelectProject = { projectId = it }
        )

        LedgerEditorFields(
            cfg = cfg,
            amountText = amountText,
            onAmountChange = { amountText = filterDecimalInput(it) },
            date = date,
            onPickDate = { showDatePicker = true },
            category = category,
            onCategoryChange = { category = it },
            party = party,
            onPartyChange = { party = it },
            note = note,
            onNoteChange = { note = it },
            receiptAttached = receiptUri != null,
            onAttachReceipt = { photoPicker.launch("image/*") }
        )

        DueAndPaymentMethodSection(
            cfg = cfg,
            totalMinor = parsed?.first?.poisha,
            isFullPaid = isFullPaid,
            onFullPaidChange = { isFullPaid = it },
            paidText = paidText,
            onPaidTextChange = { paidText = it },
            paymentMethod = paymentMethod,
            onPaymentMethodChange = { paymentMethod = it },
            allowPartialDue = kind != LedgerKind.INVESTMENT
        )
    }

    if (showDatePicker) {
        DatePickerSheet(
            title = stringResource(R.string.picker_pick_date),
            initialDate = date,
            onDateSelected = { picked ->
                date = picked
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
            config = cfg
        )
    }
}

private data class LedgerEditorInputs(
    val projectId: String,
    val kind: LedgerKind,
    val category: String,
    val amountText: String,
    val date: LocalDate,
    val party: String,
    val note: String,
    val isFullPaid: Boolean,
    val paidText: String,
    val paymentMethod: String,
    val receiptUri: String?
) {
    fun isChanged(other: LedgerEditorInputs): Boolean = this != other
}

private fun buildLedgerEditorBaseline(
    existing: LedgerEntry?,
    projects: List<Project>,
    selectedProjectId: String?,
    cfg: FormatConfig,
    defaultCategory: String
): LedgerEditorInputs {
    val isFullPaid = existing == null || existing.paidAmountMinor >= existing.amountMinor
    val paidText = existing?.takeIf { !isFullPaid }?.let {
        AppFormatter.formatMoneyMajorForInput(it.paidAmountMinor, cfg)
    }.orEmpty()
    return LedgerEditorInputs(
        projectId = existing?.projectId ?: selectedProjectId ?: projects.firstOrNull()?.id.orEmpty(),
        kind = existing?.kind ?: LedgerKind.EXPENSE,
        category = existing?.category ?: defaultCategory,
        amountText = existing?.let { AppFormatter.formatMoneyMajorForInput(it.amountMinor, cfg) }.orEmpty(),
        date = existing?.date ?: LocalDate.now(),
        party = existing?.partyName.orEmpty(),
        note = existing?.note.orEmpty(),
        isFullPaid = isFullPaid,
        paidText = paidText,
        paymentMethod = existing?.paymentMethod ?: PaymentMethodOption.CASH.storageKey,
        receiptUri = existing?.receiptUri
    )
}

private data class LedgerEntryDraft(
    val existing: LedgerEntry?,
    val projectId: String,
    val kind: LedgerKind,
    val category: String,
    val amountMinor: Long,
    val paidAmountMinor: Long,
    val paymentMethod: String,
    val audit: MoneyAudit,
    val date: LocalDate,
    val party: String,
    val note: String,
    val receiptUri: String?
)

@Composable
private fun LedgerEditorFields(
    cfg: FormatConfig,
    amountText: String,
    onAmountChange: (String) -> Unit,
    date: LocalDate,
    onPickDate: () -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    party: String,
    onPartyChange: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    receiptAttached: Boolean,
    onAttachReceipt: () -> Unit
) {
    OutlinedTextField(
        value = amountText,
        onValueChange = onAmountChange,
        label = { Text(stringResource(R.string.qa_amount_label)) },
        suffix = { Text(cfg.displayCurrency.symbol) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FarmTheme.shapes.input)
            .clickable(onClick = onPickDate)
            .padding(vertical = FarmTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = FarmTheme.colors.brand)
        Text(
            text = AppFormatter.formatDate(date, cfg, DateStyle.MEDIUM),
            style = FarmTheme.typography.body,
            color = FarmTheme.colors.ink
        )
    }
    OutlinedTextField(
        value = category,
        onValueChange = onCategoryChange,
        label = { Text(stringResource(R.string.qa_category_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = party,
        onValueChange = onPartyChange,
        label = { Text(stringResource(R.string.money_party_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = note,
        onValueChange = onNoteChange,
        label = { Text(stringResource(R.string.qa_note_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    SecondaryButton(
        text = stringResource(
            if (receiptAttached) R.string.money_receipt_attached else R.string.money_attach_receipt
        ),
        onClick = onAttachReceipt,
        leadingIcon = Icons.Rounded.PhotoCamera,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun LedgerKindAndProjectSelector(
    projects: List<Project>,
    selectedKind: LedgerKind,
    onSelectKind: (LedgerKind) -> Unit,
    selectedProjectId: String,
    onSelectProject: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
        items(LedgerKind.entries, key = { it.name }) { k ->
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
        LazyRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            items(projects, key = { it.id }) { proj ->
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

private fun buildLedgerEntry(draft: LedgerEntryDraft): LedgerEntry = draft.existing?.copy(
    projectId = draft.projectId,
    kind = draft.kind,
    category = draft.category,
    amountMinor = draft.amountMinor,
    paidAmountMinor = draft.paidAmountMinor,
    paymentMethod = draft.paymentMethod,
    date = draft.date,
    partyName = draft.party.ifBlank { null },
    note = draft.note.ifBlank { null },
    receiptUri = draft.receiptUri,
    enteredCurrency = draft.audit.enteredCurrency,
    enteredAmountMinor = draft.audit.enteredAmountMinor,
    fxRateUsed = draft.audit.fxRateUsed
) ?: LedgerEntry(
    projectId = draft.projectId,
    kind = draft.kind,
    category = draft.category,
    amountMinor = draft.amountMinor,
    paidAmountMinor = draft.paidAmountMinor,
    paymentMethod = draft.paymentMethod,
    date = draft.date,
    partyName = draft.party.ifBlank { null },
    receiptUri = draft.receiptUri,
    note = draft.note.ifBlank { null },
    enteredCurrency = draft.audit.enteredCurrency,
    enteredAmountMinor = draft.audit.enteredAmountMinor,
    fxRateUsed = draft.audit.fxRateUsed
)

@Composable
fun PnlTabContent(state: MoneyUiState, onPeriodSelected: (ChartPeriod) -> Unit) {
    val cfg = FarmTheme.formatConfig
    var showTrendTable by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pnl_list"),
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
                    AppFormatter.formatMoney(state.pnl.incomeMinor, cfg),
                    FarmTheme.colors.gain
                )
                StatementLine(
                    stringResource(R.string.pnl_operating_cost),
                    AppFormatter.formatMoney(state.pnl.expenseMinor, cfg),
                    FarmTheme.colors.ink
                )
                StatementLine(
                    stringResource(R.string.pnl_labour_cost),
                    AppFormatter.formatMoney(state.pnl.labourMinor, cfg),
                    FarmTheme.colors.ink
                )
                StatementLine(
                    stringResource(R.string.pnl_depreciation),
                    AppFormatter.formatMoney(state.pnl.depreciationMinor, cfg),
                    FarmTheme.colors.inkMuted
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
                    color = FarmTheme.colors.line
                )
                StatementLine(
                    stringResource(R.string.pnl_net_profit),
                    AppFormatter.formatMoney(state.pnl.netProfitMinor, cfg, showSign = true),
                    if (state.pnl.netProfitMinor >= 0L) FarmTheme.colors.gain else FarmTheme.colors.loss
                )
            }
        }

        if (state.stockOnHandValueMinor > 0L || state.unpaidWagesMinor > 0L) {
            item(key = "pnl_stock_valuation") {
                PnlAccrualAdjustmentCard(state = state, cfg = cfg)
            }
        }

        if (state.farmNetWorth.hasAnyComponent) {
            item(key = "pnl_net_worth") {
                FarmNetWorthCard(netWorth = state.farmNetWorth, cfg = cfg)
            }
        }

        if (state.dueTotals.openEntryCount > 0) {
            item(key = "pnl_dues_card") {
                FarmCard {
                    Text(
                        stringResource(R.string.money_due_report_title),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                    StatementLine(
                        stringResource(R.string.money_due_receivable_label),
                        AppFormatter.formatMoney(state.dueTotals.totalReceivableMinor, cfg),
                        FarmTheme.colors.gain
                    )
                    StatementLine(
                        stringResource(R.string.money_due_payable_label),
                        AppFormatter.formatMoney(state.dueTotals.totalPayableMinor, cfg),
                        FarmTheme.colors.loss
                    )
                }
            }
        }

        item(key = "pnl_kpis") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
            ) {
                KpiTile(
                    label = stringResource(R.string.pnl_roi),
                    value = AppFormatter.formatPercent(state.pnl.roiPct, 1, cfg),
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_payback),
                    value = state.pnl.paybackMonths?.let {
                        stringResource(R.string.pnl_months_suffix, AppFormatter.formatNumber(it, 1, cfg))
                    } ?: AppFormatter.EM_DASH,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.pnl_break_even),
                    value = AppFormatter.formatMoney(state.pnl.breakEvenPerUnitMinor, cfg),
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
                    labels = state.monthlyTrend.map {
                        formatMonthShort(YearMonth.parse(it.yearMonth), cfg)
                    },
                    primarySeries = state.monthlyTrend.map { poishaToDisplayMajor(it.incomeMinor, cfg) },
                    secondarySeries = state.monthlyTrend.map { poishaToDisplayMajor(it.costMinor, cfg) }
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
                            Triple(it.category, it.totalMinor, AppFormatter.formatMoney(it.totalMinor, cfg))
                        },
                        barColor = FarmTheme.colors.loss
                    )
                }
            }
        }

        if (state.budgetProgress.isNotEmpty()) {
            item(key = "budget_actual") {
                BudgetProgressCard(state.budgetProgress, cfg)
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
                    label = formatMonthShort(YearMonth.parse(point.yearMonth), cfg),
                    primaryValue = AppFormatter.formatMoney(point.incomeMinor, cfg),
                    secondaryValue = AppFormatter.formatMoney(point.costMinor, cfg)
                )
            },
            onDismiss = { showTrendTable = false }
        )
    }
}

@Composable
private fun BudgetProgressCard(budgetProgress: List<BudgetProgressItem>, cfg: FormatConfig) {
    FarmCard {
        Text(
            stringResource(R.string.pnl_budget_vs_actual),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            budgetProgress.forEach { b ->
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
                            "${AppFormatter.formatMoney(b.actualMinor, cfg)} / ${
                                AppFormatter.formatMoney(b.budgetMinor, cfg)
                            }",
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
                    val projMinor = b.projectedMinor
                    val projRatio = b.projectedRatio
                    if (projMinor != null && projRatio != null && projRatio >= 0.85f) {
                        val pctText = AppFormatter.formatPercent(projRatio * 100.0, 0, cfg)
                        Text(
                            text = stringResource(
                                R.string.pnl_budget_burn_pace_fmt,
                                AppFormatter.formatMoney(projMinor, cfg),
                                pctText
                            ),
                            style = FarmTheme.typography.caption,
                            color = if (projRatio > 1.0f) FarmTheme.colors.loss else FarmTheme.colors.warn
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmNetWorthCard(netWorth: com.farmbook.app.domain.formulas.FarmNetWorthSummary, cfg: FormatConfig) {
    FarmCard {
        Text(
            stringResource(R.string.pnl_net_worth_title),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        if (netWorth.assetBookValueMinor > 0L) {
            StatementLine(
                stringResource(R.string.pnl_assets_book_value),
                AppFormatter.formatMoney(netWorth.assetBookValueMinor, cfg),
                FarmTheme.colors.ink
            )
        }
        if (netWorth.stockValueMinor > 0L) {
            StatementLine(
                stringResource(R.string.pnl_unused_stock_value),
                AppFormatter.formatMoney(netWorth.stockValueMinor, cfg),
                FarmTheme.colors.brand
            )
        }
        if (netWorth.receivablesMinor > 0L) {
            StatementLine(
                stringResource(R.string.money_due_receivable_label),
                AppFormatter.formatMoney(netWorth.receivablesMinor, cfg),
                FarmTheme.colors.gain
            )
        }
        if (netWorth.payablesMinor > 0L) {
            StatementLine(
                stringResource(R.string.money_due_payable_label),
                AppFormatter.formatMoney(-netWorth.payablesMinor, cfg, showSign = true),
                FarmTheme.colors.loss
            )
        }
        if (netWorth.unpaidWagesMinor > 0L) {
            StatementLine(
                stringResource(R.string.pnl_unpaid_wages_label),
                AppFormatter.formatMoney(-netWorth.unpaidWagesMinor, cfg, showSign = true),
                FarmTheme.colors.loss
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
            color = FarmTheme.colors.line
        )
        StatementLine(
            stringResource(R.string.pnl_net_business_value),
            AppFormatter.formatMoney(netWorth.netPositionMinor, cfg, showSign = true),
            if (netWorth.netPositionMinor >= 0L) FarmTheme.colors.gain else FarmTheme.colors.loss
        )
    }
}

@Composable
private fun PnlAccrualAdjustmentCard(state: MoneyUiState, cfg: FormatConfig) {
    val titleRes = if (state.stockOnHandValueMinor > 0L) {
        R.string.pnl_stock_adjustment_title
    } else {
        R.string.pnl_accrual_adjustment_title
    }
    val hintRes = if (state.unpaidWagesMinor > 0L) {
        R.string.pnl_accrual_adjustment_hint
    } else {
        R.string.pnl_stock_adjustment_hint
    }
    val finalLabelRes = if (state.unpaidWagesMinor > 0L) {
        R.string.pnl_adjusted_true_profit
    } else {
        R.string.pnl_adjusted_profit_incl_stock
    }
    val adjustedNet = state.pnl.netProfitMinor + state.stockOnHandValueMinor - state.unpaidWagesMinor
    FarmCard {
        Text(
            stringResource(titleRes),
            style = FarmTheme.typography.sectionTitle,
            color = FarmTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
        if (state.stockOnHandValueMinor > 0L) {
            StatementLine(
                stringResource(R.string.pnl_unused_stock_value),
                AppFormatter.formatMoney(state.stockOnHandValueMinor, cfg, showSign = true),
                FarmTheme.colors.brand
            )
        }
        if (state.unpaidWagesMinor > 0L) {
            val workerCount = AppFormatter.formatNumber(state.unpaidWageWorkersCount, 0, cfg)
            StatementLine(
                stringResource(R.string.pnl_unpaid_accrued_wages_fmt, workerCount),
                AppFormatter.formatMoney(-state.unpaidWagesMinor, cfg, showSign = true),
                FarmTheme.colors.loss
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
            color = FarmTheme.colors.line
        )
        StatementLine(
            stringResource(finalLabelRes),
            AppFormatter.formatMoney(adjustedNet, cfg, showSign = true),
            if (adjustedNet >= 0L) FarmTheme.colors.gain else FarmTheme.colors.loss
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Text(
            text = stringResource(hintRes),
            style = FarmTheme.typography.caption,
            color = FarmTheme.colors.inkMuted
        )
    }
}

@Composable
private fun StatementLine(label: String, value: String, valueColor: Color) {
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

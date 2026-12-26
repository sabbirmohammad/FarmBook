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
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.feature.common.labelRes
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
    onRestoreEntry: (String) -> Unit
) {
    val cfg = FarmTheme.formatConfig
    val snackbar = LocalFarmSnackbar.current
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf(LedgerFilterPicker.NONE) }
    val deletedMsg = stringResource(R.string.money_deleted_entry)
    val savedMsg = stringResource(R.string.ledger_saved_msg)
    val undoLabel = stringResource(R.string.action_undo)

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
                onResetFilters = {
                    onProjectFilter(null)
                    onKindFilter(null)
                    onPeriodFilter(ChartPeriod.D30)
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
}

@Composable
private fun LedgerCompactControlsBar(
    state: MoneyUiState,
    onSearchQuery: (String) -> Unit,
    onOpenPicker: (LedgerFilterPicker) -> Unit,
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
            onResetFilters = onResetFilters
        )
    }
}

@Composable
private fun LedgerFilterPillsRow(
    state: MoneyUiState,
    onOpenPicker: (LedgerFilterPicker) -> Unit,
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
                    entry.partyName
                ).joinToString(" · ")
                Text(subtitle, style = FarmTheme.typography.caption, color = FarmTheme.colors.inkMuted)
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
    val initialCategory = existing?.category ?: defaultFeedCat
    val initialAmount = remember(existing, cfg) {
        existing?.let { AppFormatter.formatMoneyMajorForInput(it.amountMinor, cfg) }.orEmpty()
    }
    var projectId by remember(existing, state.projects) {
        mutableStateOf(existing?.projectId ?: state.selectedProjectId ?: state.projects.firstOrNull()?.id.orEmpty())
    }
    var kind by remember(existing) { mutableStateOf(existing?.kind ?: LedgerKind.EXPENSE) }
    var category by remember(existing, initialCategory) { mutableStateOf(initialCategory) }
    var amountText by remember(initialAmount) { mutableStateOf(initialAmount) }
    var date by remember(existing) { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var party by remember(existing) { mutableStateOf(existing?.partyName.orEmpty()) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var receiptUri by remember(existing) { mutableStateOf(existing?.receiptUri) }
    var showDatePicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { receiptUri = it.toString() }
    }
    val parsed = AppFormatter.parseMoneyToPoisha(amountText, cfg)
    val isDirty = hasLedgerEditorChanges(
        existing = existing,
        initialAmount = initialAmount,
        initialCategory = initialCategory,
        amountText = amountText,
        category = category,
        party = party,
        note = note,
        receiptUri = receiptUri,
        kind = kind,
        date = date
    )

    FarmSheet(
        title = stringResource(if (existing == null) R.string.money_add_entry else R.string.money_edit_entry),
        detent = FarmSheetDetent.EXPANDED,
        isDirty = isDirty,
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = projectId.isNotBlank() && parsed != null && parsed.first.isPositive,
        onPrimaryClick = {
            val (money, audit) = parsed ?: return@FarmSheet
            onSave(
                buildLedgerEntry(
                    existing = existing,
                    projectId = projectId,
                    kind = kind,
                    category = category.ifBlank { defaultGeneralCat },
                    amountMinor = money.poisha,
                    audit = audit,
                    date = date,
                    party = party,
                    note = note,
                    receiptUri = receiptUri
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

private fun hasLedgerEditorChanges(
    existing: LedgerEntry?,
    initialAmount: String,
    initialCategory: String,
    amountText: String,
    category: String,
    party: String,
    note: String,
    receiptUri: String?,
    kind: LedgerKind,
    date: LocalDate
): Boolean = amountText != initialAmount ||
    category != initialCategory ||
    party != existing?.partyName.orEmpty() ||
    note != existing?.note.orEmpty() ||
    receiptUri != existing?.receiptUri ||
    kind != (existing?.kind ?: LedgerKind.EXPENSE) ||
    date != (existing?.date ?: LocalDate.now())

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

private fun buildLedgerEntry(
    existing: LedgerEntry?,
    projectId: String,
    kind: LedgerKind,
    category: String,
    amountMinor: Long,
    audit: MoneyAudit,
    date: LocalDate,
    party: String,
    note: String,
    receiptUri: String?
): LedgerEntry = existing?.copy(
    projectId = projectId,
    kind = kind,
    category = category,
    amountMinor = amountMinor,
    paidAmountMinor = amountMinor,
    date = date,
    partyName = party.ifBlank { null },
    note = note.ifBlank { null },
    receiptUri = receiptUri,
    enteredCurrency = audit.enteredCurrency,
    enteredAmountMinor = audit.enteredAmountMinor,
    fxRateUsed = audit.fxRateUsed
) ?: LedgerEntry(
    projectId = projectId,
    kind = kind,
    category = category,
    amountMinor = amountMinor,
    date = date,
    partyName = party.ifBlank { null },
    receiptUri = receiptUri,
    note = note.ifBlank { null },
    enteredCurrency = audit.enteredCurrency,
    enteredAmountMinor = audit.enteredAmountMinor,
    fxRateUsed = audit.fxRateUsed
)

@Composable
fun PnlTabContent(state: MoneyUiState, onPeriodSelected: (ChartPeriod) -> Unit) {
    val cfg = FarmTheme.formatConfig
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

        if (state.stockOnHandValueMinor > 0L) {
            item(key = "pnl_stock_valuation") {
                FarmCard {
                    Text(
                        stringResource(R.string.pnl_stock_adjustment_title),
                        style = FarmTheme.typography.sectionTitle,
                        color = FarmTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                    StatementLine(
                        stringResource(R.string.pnl_unused_stock_value),
                        AppFormatter.formatMoney(state.stockOnHandValueMinor, cfg, showSign = true),
                        FarmTheme.colors.brand
                    )
                    val adjustedNet = state.pnl.netProfitMinor + state.stockOnHandValueMinor
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
                        color = FarmTheme.colors.line
                    )
                    StatementLine(
                        stringResource(R.string.pnl_adjusted_profit_incl_stock),
                        AppFormatter.formatMoney(adjustedNet, cfg, showSign = true),
                        if (adjustedNet >= 0L) FarmTheme.colors.gain else FarmTheme.colors.loss
                    )
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                    Text(
                        text = stringResource(R.string.pnl_stock_adjustment_hint),
                        style = FarmTheme.typography.caption,
                        color = FarmTheme.colors.inkMuted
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
                }
            }
        }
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

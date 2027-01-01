package com.farmbook.app.feature.labour

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.FilterDropdownPill
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.Worker
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate

@Composable
fun LabourTabRoute(viewModel: LabourViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cfg = FarmTheme.formatConfig
    val snackbar = LocalFarmSnackbar.current
    val paidMsg = stringResource(R.string.labour_payment_saved)

    LabourTabContent(
        state = state,
        cfg = cfg,
        onSelectDate = viewModel::selectDate,
        onSelectProject = viewModel::selectProject,
        onAddWorker = { name, phone, payType, rate ->
            viewModel.addWorker(name, phone, payType, rate, cfg)
        },
        onRecordAttendance = { workerId, status ->
            val projId = state.selectedProjectId ?: return@LabourTabContent
            viewModel.recordAttendance(workerId, projId, status)
        },
        onPayWorker = { worker, amount, payType, note ->
            val projId = state.selectedProjectId ?: return@LabourTabContent
            viewModel.payWorker(worker, projId, amount, payType, cfg, note)
            snackbar?.show(paidMsg, FarmSnackbarTone.SUCCESS)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabourTabContent(
    state: LabourUiState,
    cfg: FormatConfig = FarmTheme.formatConfig,
    onSelectDate: (LocalDate) -> Unit,
    onSelectProject: (String) -> Unit,
    onAddWorker: (String, String, PayType, String) -> Unit,
    onRecordAttendance: (String, AttendanceStatus) -> Unit,
    onPayWorker: (Worker, String, WagePaymentType, String) -> Unit
) {
    var showAddWorker by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<WorkerSummary?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showProjectPicker by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val daysWindow = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("labour_list"),
        contentPadding = PaddingValues(
            start = FarmTheme.spacing.screenPadding,
            end = FarmTheme.spacing.screenPadding,
            top = FarmTheme.spacing.sm,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
    ) {
        item(key = "payroll_kpi") {
            KpiTile(
                label = stringResource(R.string.pnl_labour_cost),
                value = AppFormatter.formatMoney(state.monthPayrollMinor, cfg),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.workers.isEmpty()) {
            item(key = "empty") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.labour_empty_title),
                        message = stringResource(R.string.labour_empty_message),
                        ctaText = stringResource(R.string.labour_add_worker),
                        onCtaClick = { showAddWorker = true }
                    )
                }
            }
        } else {
            item(key = "attendance_calendar") {
                val projName = state.projects.firstOrNull { it.id == state.selectedProjectId }?.name
                    ?: stringResource(R.string.missing_value_dash)
                val dateLabel = AppFormatter.formatDate(state.selectedDate, cfg, DateStyle.MEDIUM)
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("labour_filter_pills"),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    item(key = "pill_labour_date") {
                        FilterDropdownPill(
                            label = stringResource(R.string.labour_filter_date_fmt, dateLabel),
                            active = state.selectedDate != today,
                            onClick = { showDatePicker = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = if (state.selectedDate != today) {
                                        FarmTheme.colors.brand
                                    } else {
                                        FarmTheme.colors.inkMuted
                                    },
                                    modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                                )
                            }
                        )
                    }
                    if (state.projects.isNotEmpty()) {
                        item(key = "pill_labour_project") {
                            FilterDropdownPill(
                                label = stringResource(R.string.filter_project_fmt, projName),
                                active = true,
                                onClick = { showProjectPicker = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = FarmTheme.colors.brand,
                                        modifier = Modifier.sizeIn(maxWidth = 16.dp, maxHeight = 16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item(key = "add_worker_btn") {
                SecondaryButton(
                    text = stringResource(R.string.labour_add_worker),
                    onClick = { showAddWorker = true },
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(state.workers, key = { it.worker.id }) { summary ->
                WorkerCard(
                    summary = summary,
                    cfg = cfg,
                    onStatusClick = { status -> onRecordAttendance(summary.worker.id, status) },
                    onPayClick = { payTarget = summary }
                )
            }
        }
    }

    if (showAddWorker) {
        AddWorkerSheet(
            cfg = cfg,
            onDismiss = { showAddWorker = false },
            onSave = { name, phone, payType, rate ->
                onAddWorker(name, phone, payType, rate)
                showAddWorker = false
            }
        )
    }

    payTarget?.let { summary ->
        PayWorkerSheet(
            summary = summary,
            cfg = cfg,
            onDismiss = { payTarget = null },
            onPay = { amount, type, note ->
                onPayWorker(summary.worker, amount, type, note)
                payTarget = null
            }
        )
    }

    if (showDatePicker) {
        ChoiceSheet(
            title = stringResource(R.string.labour_select_date_title),
            options = daysWindow.reversed().map { d ->
                ChoiceOption(value = d, title = AppFormatter.formatDate(d, cfg, DateStyle.MEDIUM))
            },
            selectedValue = state.selectedDate,
            onSelect = { picked ->
                onSelectDate(picked)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showProjectPicker) {
        ChoiceSheet(
            title = stringResource(R.string.money_select_project_title),
            options = state.projects.map { proj -> ChoiceOption(value = proj.id, title = proj.name) },
            selectedValue = state.selectedProjectId,
            onSelect = { id ->
                onSelectProject(id)
                showProjectPicker = false
            },
            onDismiss = { showProjectPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerCard(
    summary: WorkerSummary,
    cfg: FormatConfig,
    onStatusClick: (AttendanceStatus) -> Unit,
    onPayClick: () -> Unit
) {
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(summary.worker.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                Text(
                    "${stringResource(summary.worker.payType.labelRes())} · ${
                        AppFormatter.formatMoney(summary.worker.rateMinor, cfg)
                    }",
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
            }
            SecondaryButton(
                text = stringResource(R.string.labour_pay_action),
                onClick = onPayClick,
                leadingIcon = Icons.Rounded.Payments
            )
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${stringResource(R.string.labour_earned)}: ${AppFormatter.formatMoney(summary.earnedMinor, cfg)}",
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                "${stringResource(R.string.labour_paid)}: ${AppFormatter.formatMoney(summary.paidMinor, cfg)}",
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                "${stringResource(R.string.labour_due)}: ${AppFormatter.formatMoney(summary.dueMinor, cfg)}",
                style = FarmTheme.typography.numericLabel,
                color = if (summary.dueMinor > 0L) FarmTheme.colors.warn else FarmTheme.colors.gain
            )
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            AttendanceStatus.entries.forEach { status ->
                val label = stringResource(
                    when (status) {
                        AttendanceStatus.PRESENT -> R.string.labour_present
                        AttendanceStatus.HALF -> R.string.labour_half
                        AttendanceStatus.ABSENT -> R.string.labour_absent
                    }
                )
                val selected = summary.selectedDateStatus == status
                FilterChip(
                    selected = selected,
                    onClick = { onStatusClick(status) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("worker_status_${summary.worker.name}_${status.name}"),
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (status == AttendanceStatus.ABSENT) {
                            FarmTheme.colors.lossSoft
                        } else {
                            FarmTheme.colors.gainSoft
                        },
                        selectedLabelColor = if (status == AttendanceStatus.ABSENT) {
                            FarmTheme.colors.loss
                        } else {
                            FarmTheme.colors.gain
                        }
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWorkerSheet(
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onSave: (String, String, PayType, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var payType by remember { mutableStateOf(PayType.DAILY) }
    var rate by remember { mutableStateOf("") }
    val parsedRate = AppFormatter.parseMoneyToPoisha(rate, cfg)?.first

    FarmSheet(
        title = stringResource(R.string.labour_add_worker),
        detent = FarmSheetDetent.HALF,
        isDirty = name.isNotBlank() || phone.isNotBlank() || rate.isNotBlank(),
        primaryLabel = stringResource(R.string.qa_save),
        primaryEnabled = name.isNotBlank() && parsedRate != null && parsedRate.isPositive,
        onPrimaryClick = { onSave(name, phone, payType, rate) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.labour_worker_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(stringResource(R.string.labour_worker_phone)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            PayType.entries.forEach { pt ->
                FilterChip(
                    selected = payType == pt,
                    onClick = { payType = pt },
                    label = { Text(stringResource(pt.labelRes())) }
                )
            }
        }
        OutlinedTextField(
            value = rate,
            onValueChange = { raw -> rate = filterDecimalInput(raw) },
            label = { Text(stringResource(R.string.labour_rate_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayWorkerSheet(
    summary: WorkerSummary,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onPay: (String, WagePaymentType, String) -> Unit
) {
    val defaultDue = summary.dueMinor.coerceAtLeast(summary.worker.rateMinor)
    val initialAmount = remember(summary, cfg) {
        AppFormatter.formatMoneyMajorForInput(defaultDue, cfg)
    }
    var amount by remember(initialAmount) { mutableStateOf(initialAmount) }
    var type by remember { mutableStateOf(WagePaymentType.SALARY) }
    var note by remember { mutableStateOf("") }
    val parsedAmount = AppFormatter.parseMoneyToPoisha(amount, cfg)?.first

    FarmSheet(
        title = stringResource(R.string.labour_pay_title, summary.worker.name),
        detent = FarmSheetDetent.HALF,
        isDirty = amount != initialAmount || note.isNotBlank() || type != WagePaymentType.SALARY,
        primaryLabel = stringResource(R.string.labour_pay_action),
        primaryEnabled = parsedAmount != null && parsedAmount.isPositive,
        onPrimaryClick = { onPay(amount, type, note) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            WagePaymentType.entries.forEach { wt ->
                FilterChip(
                    selected = type == wt,
                    onClick = { type = wt },
                    label = { Text(stringResource(wt.labelRes())) }
                )
            }
        }
        OutlinedTextField(
            value = amount,
            onValueChange = { raw -> amount = filterDecimalInput(raw) },
            label = { Text(stringResource(R.string.qa_amount_label)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
    }
}

package com.farmbook.app.feature.labour

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.money.MoneyFormatter
import com.farmbook.app.core.designsystem.component.EmptyState
import com.farmbook.app.core.designsystem.component.FarmBottomSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.WagePaymentType
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun LabourTabRoute(snackbarHostState: SnackbarHostState, viewModel: LabourViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val paidMsg = stringResource(R.string.labour_payment_saved)

    LabourTabContent(
        state = state,
        onSelectDate = viewModel::selectDate,
        onSelectProject = viewModel::selectProject,
        onAddWorker = { name, phone, payType, rate ->
            viewModel.addWorker(name, phone, payType, rate, state.currencyCode)
        },
        onRecordAttendance = { workerId, status ->
            val projId = state.selectedProjectId ?: return@LabourTabContent
            viewModel.recordAttendance(workerId, projId, status)
        },
        onPayWorker = { worker, amount, payType, note ->
            val projId = state.selectedProjectId ?: return@LabourTabContent
            viewModel.payWorker(worker, projId, amount, payType, state.currencyCode, note)
            scope.launch { snackbarHostState.showSnackbar(paidMsg) }
        }
    )
}

@Composable
fun LabourTabContent(
    state: LabourUiState,
    onSelectDate: (LocalDate) -> Unit,
    onSelectProject: (String) -> Unit,
    onAddWorker: (String, String, PayType, String) -> Unit,
    onRecordAttendance: (String, AttendanceStatus) -> Unit,
    onPayWorker: (Worker, String, WagePaymentType, String) -> Unit
) {
    var showAddWorker by remember { mutableStateOf(false) }
    var payTarget by remember { mutableStateOf<WorkerSummary?>(null) }

    val today = LocalDate.now()
    val dayFmt = remember { DateTimeFormatter.ofPattern("EEE d") }
    val daysWindow = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                value = MoneyFormatter.format(state.monthPayrollMinor, state.currencyCode),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "attendance_calendar") {
            FarmCard {
                Text(
                    stringResource(R.string.labour_attendance_title),
                    style = FarmTheme.typography.sectionTitle,
                    color = FarmTheme.colors.ink
                )
                Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                ) {
                    daysWindow.forEach { d ->
                        FilterChip(
                            selected = d == state.selectedDate,
                            onClick = { onSelectDate(d) },
                            label = { Text(d.format(dayFmt)) }
                        )
                    }
                }
                if (state.projects.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
                    ) {
                        state.projects.forEach { proj ->
                            FilterChip(
                                selected = proj.id == state.selectedProjectId,
                                onClick = { onSelectProject(proj.id) },
                                label = { Text(proj.name) }
                            )
                        }
                    }
                }
            }
        }

        if (state.workers.isNotEmpty()) {
            item(key = "add_worker_btn") {
                SecondaryButton(
                    text = stringResource(R.string.labour_add_worker),
                    onClick = { showAddWorker = true },
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
            items(state.workers, key = { it.worker.id }) { summary ->
                WorkerCard(
                    summary = summary,
                    currencyCode = state.currencyCode,
                    onStatusClick = { status -> onRecordAttendance(summary.worker.id, status) },
                    onPayClick = { payTarget = summary }
                )
            }
        }
    }

    if (showAddWorker) {
        AddWorkerSheet(
            currencyCode = state.currencyCode,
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
            currencyCode = state.currencyCode,
            onDismiss = { payTarget = null },
            onPay = { amount, type, note ->
                onPayWorker(summary.worker, amount, type, note)
                payTarget = null
            }
        )
    }
}

@Composable
private fun WorkerCard(
    summary: WorkerSummary,
    currencyCode: String,
    onStatusClick: (AttendanceStatus) -> Unit,
    onPayClick: () -> Unit
) {
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(summary.worker.name, style = FarmTheme.typography.sectionTitle, color = FarmTheme.colors.ink)
                Text(
                    "${summary.worker.payType.name.lowercase().replaceFirstChar { it.uppercase() }} · " +
                        MoneyFormatter.format(summary.worker.rateMinor, currencyCode),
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
                "${stringResource(
                    R.string.labour_earned
                )}: ${MoneyFormatter.format(summary.earnedMinor, currencyCode)}",
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                "${stringResource(R.string.labour_paid)}: ${MoneyFormatter.format(summary.paidMinor, currencyCode)}",
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                "${stringResource(R.string.labour_due)}: ${MoneyFormatter.format(summary.dueMinor, currencyCode)}",
                style = FarmTheme.typography.numericLabel,
                color = if (summary.dueMinor > 0L) FarmTheme.colors.warn else FarmTheme.colors.gain
            )
        }

        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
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
                    border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (status ==
                            AttendanceStatus.ABSENT
                        ) {
                            FarmTheme.colors.lossSoft
                        } else {
                            FarmTheme.colors.gainSoft
                        },
                        selectedLabelColor = if (status ==
                            AttendanceStatus.ABSENT
                        ) {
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

@Composable
private fun AddWorkerSheet(
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (String, String, PayType, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var payType by remember { mutableStateOf(PayType.DAILY) }
    var rate by remember { mutableStateOf("") }

    FarmBottomSheet(title = stringResource(R.string.labour_add_worker), onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                PayType.entries.forEach { pt ->
                    FilterChip(
                        selected = payType == pt,
                        onClick = { payType = pt },
                        label = { Text(pt.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            OutlinedTextField(
                value = rate,
                onValueChange = { raw -> rate = raw.filter { it.isDigit() || it == '.' } },
                label = { Text(stringResource(R.string.labour_rate_label)) },
                suffix = { Text(currencyCode) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = name.isNotBlank() && (rate.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onSave(name, phone, payType, rate) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PayWorkerSheet(
    summary: WorkerSummary,
    currencyCode: String,
    onDismiss: () -> Unit,
    onPay: (String, WagePaymentType, String) -> Unit
) {
    var amount by remember(summary) {
        val defaultDue = summary.dueMinor.coerceAtLeast(summary.worker.rateMinor)
        mutableStateOf(MoneyFormatter.toMajorDouble(defaultDue, currencyCode).toString())
    }
    var type by remember { mutableStateOf(WagePaymentType.SALARY) }
    var note by remember { mutableStateOf("") }

    FarmBottomSheet(
        title = stringResource(R.string.labour_pay_title, summary.worker.name),
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                WagePaymentType.entries.forEach { wt ->
                    FilterChip(
                        selected = type == wt,
                        onClick = { type = wt },
                        label = { Text(wt.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { raw -> amount = raw.filter { it.isDigit() || it == '.' } },
                label = { Text(stringResource(R.string.qa_amount_label)) },
                suffix = { Text(currencyCode) },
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
            PrimaryButton(
                text = stringResource(R.string.labour_pay_action),
                enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = { onPay(amount, type, note) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

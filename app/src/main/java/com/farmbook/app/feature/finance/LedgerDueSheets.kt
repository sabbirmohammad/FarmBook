package com.farmbook.app.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSheetDetent
import com.farmbook.app.core.designsystem.component.FilterActionPill
import com.farmbook.app.core.designsystem.component.KpiTile
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.formulas.DueTotalsSummary
import com.farmbook.app.domain.formulas.FinanceEngineFormulas
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.Project

@Composable
internal fun DuePartySummaryCard(
    dueTotals: DueTotalsSummary,
    cfg: FormatConfig,
    dueOnlyActive: Boolean,
    onFilterDueOnly: () -> Unit,
    onOpenDuesReport: () -> Unit
) {
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            KpiTile(
                label = stringResource(R.string.money_due_receivable_label),
                value = AppFormatter.formatMoney(dueTotals.totalReceivableMinor, cfg),
                accentColor = if (dueTotals.totalReceivableMinor > 0L) FarmTheme.colors.gain else FarmTheme.colors.ink,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.money_due_payable_label),
                value = AppFormatter.formatMoney(dueTotals.totalPayableMinor, cfg),
                accentColor = if (dueTotals.totalPayableMinor > 0L) FarmTheme.colors.loss else FarmTheme.colors.ink,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            FilterActionPill(
                label = stringResource(
                    R.string.money_due_filter_count_fmt,
                    AppFormatter.formatNumber(dueTotals.openEntryCount, 0, cfg)
                ),
                active = dueOnlyActive,
                accentColor = FarmTheme.colors.warn,
                icon = Icons.Rounded.AccountBalanceWallet,
                onClick = onFilterDueOnly,
                modifier = Modifier.weight(1f)
            )
            FilterActionPill(
                label = stringResource(R.string.money_due_report_btn),
                active = false,
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                onClick = onOpenDuesReport,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun SettleDueSheet(
    entry: LedgerEntry,
    cfg: FormatConfig,
    onDismiss: () -> Unit,
    onConfirmSettle: (Long) -> Unit
) {
    val dueMinor = FinanceEngineFormulas.entryDueMinor(entry)
    val initialInput = remember(entry.id, dueMinor, cfg) {
        AppFormatter.formatMoneyMajorForInput(dueMinor, cfg)
    }
    var settleText by remember(initialInput) { mutableStateOf(initialInput) }
    val parsed = AppFormatter.parseMoneyToPoisha(settleText, cfg)
    val isReceivable = FinanceEngineFormulas.isReceivableKind(entry.kind)
    val validPay = parsed?.first?.poisha?.takeIf { it > 0L }?.coerceAtMost(dueMinor)

    FarmSheet(
        title = stringResource(
            if (isReceivable) R.string.money_settle_collect_title else R.string.money_settle_pay_title
        ),
        subtitle = listOfNotNull(entry.category, entry.partyName).joinToString(" · "),
        detent = FarmSheetDetent.COMPACT,
        isDirty = settleText != initialInput,
        primaryLabel = stringResource(R.string.money_settle_confirm_btn),
        primaryEnabled = validPay != null && validPay > 0L,
        onPrimaryClick = {
            val pay = validPay ?: return@FarmSheet
            onConfirmSettle(pay)
            onDismiss()
        },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.money_total_amount_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                text = AppFormatter.formatMoney(entry.amountMinor, cfg),
                style = FarmTheme.typography.numericLabel,
                color = FarmTheme.colors.ink
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.money_remaining_due_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            Text(
                text = AppFormatter.formatMoney(dueMinor, cfg),
                style = FarmTheme.typography.numericBody,
                color = if (isReceivable) FarmTheme.colors.gain else FarmTheme.colors.loss
            )
        }
        OutlinedTextField(
            value = settleText,
            onValueChange = { settleText = filterDecimalInput(it) },
            label = { Text(stringResource(R.string.money_settle_amount_input)) },
            suffix = { Text(cfg.displayCurrency.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun DueReportSheet(
    dueTotals: DueTotalsSummary,
    openEntries: List<LedgerEntry>,
    projects: List<Project>,
    cfg: FormatConfig,
    unnamedPartyLabel: String,
    onDismiss: () -> Unit,
    onFilterParty: (String) -> Unit,
    onSelectEntryToSettle: (LedgerEntry) -> Unit
) {
    FarmSheet(
        title = stringResource(R.string.money_due_report_title),
        detent = FarmSheetDetent.EXPANDED,
        primaryLabel = stringResource(R.string.action_close),
        onPrimaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            KpiTile(
                label = stringResource(R.string.money_due_receivable_label),
                value = AppFormatter.formatMoney(dueTotals.totalReceivableMinor, cfg),
                accentColor = FarmTheme.colors.gain,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = stringResource(R.string.money_due_payable_label),
                value = AppFormatter.formatMoney(dueTotals.totalPayableMinor, cfg),
                accentColor = FarmTheme.colors.loss,
                modifier = Modifier.weight(1f)
            )
        }

        if (dueTotals.partySummaries.isNotEmpty()) {
            Text(
                text = stringResource(R.string.money_due_by_party_heading),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            dueTotals.partySummaries.forEach { party ->
                val clickableFilter = party.partyName != unnamedPartyLabel
                FarmCard(
                    onClick = if (clickableFilter) {
                        {
                            onFilterParty(party.partyName)
                            onDismiss()
                        }
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = party.partyName,
                                style = FarmTheme.typography.sectionTitle,
                                color = FarmTheme.colors.ink
                            )
                            Text(
                                text = stringResource(
                                    R.string.money_due_open_bills_fmt,
                                    AppFormatter.formatNumber(party.openEntryCount, 0, cfg)
                                ),
                                style = FarmTheme.typography.caption,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (party.receivableMinor > 0L) {
                                Text(
                                    text = stringResource(
                                        R.string.money_due_receivable_amt_fmt,
                                        AppFormatter.formatMoney(party.receivableMinor, cfg)
                                    ),
                                    style = FarmTheme.typography.numericLabel,
                                    color = FarmTheme.colors.gain
                                )
                            }
                            if (party.payableMinor > 0L) {
                                Text(
                                    text = stringResource(
                                        R.string.money_due_payable_amt_fmt,
                                        AppFormatter.formatMoney(party.payableMinor, cfg)
                                    ),
                                    style = FarmTheme.typography.numericLabel,
                                    color = FarmTheme.colors.loss
                                )
                            }
                        }
                    }
                }
            }
        }

        if (openEntries.isNotEmpty()) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = FarmTheme.spacing.xs),
                color = FarmTheme.colors.line
            )
            Text(
                text = stringResource(R.string.money_due_open_entries_heading),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink
            )
            openEntries.forEach { entry ->
                val projName = projects.firstOrNull { it.id == entry.projectId }?.name
                val dueMinor = FinanceEngineFormulas.entryDueMinor(entry)
                val isRec = FinanceEngineFormulas.isReceivableKind(entry.kind)
                FarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.partyName?.ifBlank { null } ?: entry.category,
                                style = FarmTheme.typography.sectionTitle,
                                color = FarmTheme.colors.ink
                            )
                            Text(
                                text = listOfNotNull(
                                    entry.category,
                                    projName,
                                    AppFormatter.formatDate(entry.date, cfg, DateStyle.SHORT)
                                ).joinToString(" · "),
                                style = FarmTheme.typography.caption,
                                color = FarmTheme.colors.inkMuted
                            )
                            Text(
                                text = stringResource(
                                    R.string.payment_remaining_due_fmt,
                                    AppFormatter.formatMoney(dueMinor, cfg)
                                ),
                                style = FarmTheme.typography.numericLabel,
                                color = if (isRec) FarmTheme.colors.gain else FarmTheme.colors.loss
                            )
                        }
                        SecondaryButton(
                            text = stringResource(R.string.money_settle_btn),
                            onClick = { onSelectEntryToSettle(entry) }
                        )
                    }
                }
            }
        }
    }
}

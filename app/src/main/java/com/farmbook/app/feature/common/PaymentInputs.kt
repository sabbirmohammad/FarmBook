package com.farmbook.app.feature.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.theme.FarmTheme

enum class PaymentMethodOption(val storageKey: String, @StringRes val labelRes: Int) {
    CASH("Cash", R.string.payment_method_cash),
    MOBILE("Mobile", R.string.payment_method_mfs),
    BANK("Bank", R.string.payment_method_bank)
}

@StringRes
fun resolvePaymentMethodLabelRes(raw: String): Int = when {
    raw.equals("Mobile", ignoreCase = true) || raw.contains("bkash", ignoreCase = true) ->
        R.string.payment_method_mfs

    raw.equals("Bank", ignoreCase = true) -> R.string.payment_method_bank

    else -> R.string.payment_method_cash
}

fun resolvePaymentMethodOption(raw: String): PaymentMethodOption = when (resolvePaymentMethodLabelRes(raw)) {
    R.string.payment_method_mfs -> PaymentMethodOption.MOBILE
    R.string.payment_method_bank -> PaymentMethodOption.BANK
    else -> PaymentMethodOption.CASH
}

fun computePaidAndDueMinor(
    totalMinor: Long,
    isFullPaid: Boolean,
    paidText: String,
    cfg: FormatConfig
): Pair<Long, Long> {
    if (totalMinor <= 0L) return 0L to 0L
    if (isFullPaid) return totalMinor to 0L
    val parsedPaid = AppFormatter.parseMoneyToPoisha(paidText, cfg)?.first?.poisha ?: 0L
    val clampedPaid = parsedPaid.coerceIn(0L, totalMinor)
    return clampedPaid to (totalMinor - clampedPaid)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DueAndPaymentMethodSection(
    cfg: FormatConfig,
    totalMinor: Long?,
    isFullPaid: Boolean,
    onFullPaidChange: (Boolean) -> Unit,
    paidText: String,
    onPaidTextChange: (String) -> Unit,
    paymentMethod: String,
    onPaymentMethodChange: (String) -> Unit,
    allowPartialDue: Boolean = true
) {
    if (allowPartialDue) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            FilterChip(
                selected = isFullPaid,
                onClick = { onFullPaidChange(true) },
                label = { Text(stringResource(R.string.payment_status_full_paid)) }
            )
            FilterChip(
                selected = !isFullPaid,
                onClick = { onFullPaidChange(false) },
                label = { Text(stringResource(R.string.payment_status_due_partial)) }
            )
        }
        if (!isFullPaid) {
            OutlinedTextField(
                value = paidText,
                onValueChange = { onPaidTextChange(filterDecimalInput(it)) },
                label = { Text(stringResource(R.string.payment_paid_now_label)) },
                suffix = { Text(cfg.displayCurrency.symbol) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (totalMinor != null && totalMinor > 0L) {
                val (_, dueMinor) = computePaidAndDueMinor(totalMinor, false, paidText, cfg)
                Text(
                    text = stringResource(
                        R.string.payment_remaining_due_fmt,
                        AppFormatter.formatMoney(dueMinor, cfg)
                    ),
                    style = FarmTheme.typography.numericLabel,
                    color = if (dueMinor > 0L) FarmTheme.colors.warn else FarmTheme.colors.gain
                )
            }
        }
    }
    val selectedOption = resolvePaymentMethodOption(paymentMethod)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
    ) {
        PaymentMethodOption.entries.forEach { option ->
            FilterChip(
                selected = selectedOption == option,
                onClick = { onPaymentMethodChange(option.storageKey) },
                label = { Text(stringResource(option.labelRes)) }
            )
        }
    }
}

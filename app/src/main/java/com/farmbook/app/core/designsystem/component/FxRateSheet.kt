package com.farmbook.app.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.format.filterDecimalInput
import com.farmbook.app.core.designsystem.theme.FarmTheme

/**
 * Compact bottom sheet for setting or editing the manual USD-to-BDT exchange rate (`1 USD = ৳ __`).
 */
@Composable
fun FxRateSheet(
    currentRate: Double?,
    onSaveRate: (Double) -> Unit,
    onDismiss: () -> Unit,
    config: FormatConfig = FarmTheme.formatConfig
) {
    val initialText = remember(currentRate, config.useBengaliDigits) {
        currentRate?.takeIf { it > 0.0 }?.let {
            AppFormatter.formatNumber(it, 2, config, southAsianGrouping = false, trimTrailingZeros = true)
        } ?: ""
    }
    var rateText by remember(initialText) { mutableStateOf(initialText) }
    val parsed = AppFormatter.parseNumber(rateText)
    val isValid = parsed != null && parsed > 0.0

    FarmSheet(
        title = stringResource(R.string.fx_rate_entry_title),
        subtitle = stringResource(R.string.fx_rate_entry_subtitle),
        detent = FarmSheetDetent.COMPACT,
        isDirty = rateText != initialText,
        primaryLabel = stringResource(R.string.fx_rate_save_cta),
        primaryEnabled = isValid,
        onPrimaryClick = { parsed?.let(onSaveRate) },
        secondaryLabel = stringResource(R.string.action_cancel),
        onSecondaryClick = onDismiss,
        onDismissRequest = onDismiss
    ) {
        OutlinedTextField(
            value = rateText,
            onValueChange = { raw -> rateText = filterDecimalInput(raw) },
            label = { Text(stringResource(R.string.fx_rate_input_label)) },
            placeholder = { Text(stringResource(R.string.fx_rate_input_hint)) },
            singleLine = true,
            isError = rateText.isNotBlank() && !isValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )
        if (rateText.isNotBlank() && !isValid) {
            Text(
                text = stringResource(R.string.fx_rate_invalid_error),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.loss
            )
        }
    }
}

/**
 * Shared banner showing the active USD-to-BDT exchange rate (`Rate: ৳120 · updated on ... · Edit`)
 * or prompting the user to set a rate when USD is active without a saved conversion factor.
 */
@Composable
fun UsdRateBanner(
    usdToBdtRate: Double?,
    updatedAtMillis: Long?,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    config: FormatConfig = FarmTheme.formatConfig
) {
    if (usdToBdtRate != null && usdToBdtRate > 0.0) {
        val rateStr = AppFormatter.formatNumber(
            usdToBdtRate,
            2,
            config,
            southAsianGrouping = false,
            trimTrailingZeros = true
        )
        val dateStr = AppFormatter.formatDateMillis(updatedAtMillis, config)
        AlertBanner(
            title = stringResource(R.string.fx_rate_banner_fmt, rateStr, dateStr),
            message = stringResource(R.string.fx_rate_entry_subtitle),
            tone = AlertBannerTone.INFO,
            actionLabel = stringResource(R.string.fx_rate_edit_cta),
            onAction = onEditClick,
            modifier = modifier
        )
    } else {
        AlertBanner(
            title = stringResource(R.string.fx_rate_not_set_banner),
            message = stringResource(R.string.fx_rate_entry_subtitle),
            tone = AlertBannerTone.WARN,
            actionLabel = stringResource(R.string.fx_rate_edit_cta),
            onAction = onEditClick,
            modifier = modifier
        )
    }
}

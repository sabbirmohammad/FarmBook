package com.farmbook.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DigitStylePreference
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.locale.AppLanguageMode
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.AlertBanner
import com.farmbook.app.core.designsystem.component.AlertBannerTone
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FxRateSheet
import com.farmbook.app.core.designsystem.component.NumberInputSheet
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.StandardCurve
import kotlin.math.roundToInt

internal sealed interface SettingsActiveSheet {
    data object None : SettingsActiveSheet
    data object Language : SettingsActiveSheet
    data object DigitStyle : SettingsActiveSheet
    data object Currency : SettingsActiveSheet
    data object FxRate : SettingsActiveSheet
    data object WeightUnitChoice : SettingsActiveSheet
    data object AreaUnitChoice : SettingsActiveSheet
    data object EggUnitChoice : SettingsActiveSheet
    data object FeedUnitChoice : SettingsActiveSheet
    data object LengthUnitChoice : SettingsActiveSheet
    data object TempUnitChoice : SettingsActiveSheet
    data object EditMaundKg : SettingsActiveSheet
    data object EditBighaDecimals : SettingsActiveSheet
    data object EditEggTray : SettingsActiveSheet
    data object EditFeedBagKg : SettingsActiveSheet
    data object EditWeighInterval : SettingsActiveSheet
    data object EditReminderHour : SettingsActiveSheet
    data class EditStandardCurve(val curve: StandardCurve) : SettingsActiveSheet
    data object NotificationPermission : SettingsActiveSheet
}

@Composable
internal fun LanguageAndDigitsCard(state: SettingsUiState, onOpenLanguage: () -> Unit, onOpenDigitStyle: () -> Unit) {
    val languageSummary = when (state.prefs.languageMode) {
        AppLanguageMode.BANGLA -> stringResource(R.string.language_option_bangla)
        AppLanguageMode.ENGLISH -> stringResource(R.string.language_option_english)
        AppLanguageMode.SYSTEM -> stringResource(R.string.language_option_follow_phone)
    }
    val digitSummary = when (state.prefs.digitStyle) {
        DigitStylePreference.AUTO -> stringResource(R.string.digit_style_auto)
        DigitStylePreference.BENGALI -> stringResource(R.string.digit_style_bengali)
        DigitStylePreference.ENGLISH -> stringResource(R.string.digit_style_english)
    }
    FarmCard {
        Text(stringResource(R.string.settings_language_section), style = FarmTheme.typography.sectionTitle)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_language_label),
            value = languageSummary,
            onClick = onOpenLanguage
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_digit_style_label),
            value = digitSummary,
            onClick = onOpenDigitStyle
        )
    }
}

@Composable
internal fun CurrencyAndUnitsCard(
    state: SettingsUiState,
    cfg: FormatConfig,
    onOpenCurrency: () -> Unit,
    onOpenFxRate: () -> Unit,
    onOpenWeightUnit: () -> Unit,
    onOpenAreaUnit: () -> Unit,
    onOpenEggUnit: () -> Unit,
    onOpenFeedUnit: () -> Unit,
    onOpenLengthUnit: () -> Unit,
    onOpenTempUnit: () -> Unit,
    onOpenMaundKg: () -> Unit,
    onOpenBighaDecimals: () -> Unit,
    onOpenEggTray: () -> Unit,
    onOpenFeedBagKg: () -> Unit
) {
    val prefs = state.prefs
    val currencySummary = if (prefs.displayCurrency == DisplayCurrency.BDT) {
        stringResource(R.string.currency_bdt_label)
    } else {
        stringResource(R.string.currency_usd_label)
    }

    FarmCard {
        Text(stringResource(R.string.settings_units_currency), style = FarmTheme.typography.sectionTitle)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_display_currency_label),
            value = currencySummary,
            onClick = onOpenCurrency
        )
        if (prefs.displayCurrency == DisplayCurrency.USD) {
            val rate = prefs.usdToBdtRate
            if (rate != null && rate > 0.0) {
                val rateStr = AppFormatter.formatNumber(
                    rate,
                    2,
                    cfg,
                    southAsianGrouping = false,
                    trimTrailingZeros = true
                )
                val dateStr = AppFormatter.formatDateMillis(prefs.usdRateUpdatedAtMillis, cfg)
                AlertBanner(
                    title = stringResource(R.string.fx_rate_banner_fmt, rateStr, dateStr),
                    message = stringResource(R.string.fx_rate_entry_subtitle),
                    tone = AlertBannerTone.INFO,
                    actionLabel = stringResource(R.string.fx_rate_edit_cta),
                    onAction = onOpenFxRate
                )
            } else {
                AlertBanner(
                    title = stringResource(R.string.fx_rate_not_set_banner),
                    message = stringResource(R.string.fx_rate_entry_subtitle),
                    tone = AlertBannerTone.WARN,
                    actionLabel = stringResource(R.string.fx_rate_edit_cta),
                    onAction = onOpenFxRate
                )
            }
        }
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.onboarding_weight_unit_label),
            value = weightUnitLabel(prefs.weightUnit),
            onClick = onOpenWeightUnit
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.onboarding_area_unit_label),
            value = areaUnitLabel(prefs.areaUnit),
            onClick = onOpenAreaUnit
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_egg_unit_label),
            value = eggUnitLabel(prefs.eggUnit),
            onClick = onOpenEggUnit
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_feed_unit_label),
            value = feedUnitLabel(prefs.feedUnit),
            onClick = onOpenFeedUnit
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_length_unit_label),
            value = lengthUnitLabel(prefs.lengthUnit),
            onClick = onOpenLengthUnit
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_temp_unit_label),
            value = prefs.temperatureUnit.symbol,
            onClick = onOpenTempUnit
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        Text(
            text = stringResource(R.string.settings_local_conversions_title),
            style = FarmTheme.typography.label,
            color = FarmTheme.colors.brand,
            modifier = Modifier.padding(top = 6.dp)
        )
        SettingsSelectionRow(
            title = stringResource(R.string.settings_maund_kg_label),
            value = AppFormatter.formatNumber(prefs.maundKg, 1, cfg, trimTrailingZeros = true),
            onClick = onOpenMaundKg
        )
        SettingsSelectionRow(
            title = stringResource(R.string.settings_bigha_decimals_label),
            value = AppFormatter.formatNumber(prefs.bighaDecimals, 1, cfg, trimTrailingZeros = true),
            onClick = onOpenBighaDecimals
        )
        SettingsSelectionRow(
            title = stringResource(R.string.settings_egg_tray_label),
            value = AppFormatter.formatNumber(prefs.eggTrayCount, 0, cfg),
            onClick = onOpenEggTray
        )
        SettingsSelectionRow(
            title = stringResource(R.string.settings_feed_bag_kg_label),
            value = AppFormatter.formatNumber(prefs.feedBagKg, 1, cfg, trimTrailingZeros = true),
            onClick = onOpenFeedBagKg
        )
    }
}

@Composable
internal fun SettingsSelectionRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = FarmTheme.typography.body, color = FarmTheme.colors.ink)
            Text(text = value, style = FarmTheme.typography.label, color = FarmTheme.colors.brand)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = FarmTheme.colors.inkMuted
        )
    }
}

@Composable
internal fun SettingsActiveSheetHost(
    activeSheet: SettingsActiveSheet,
    state: SettingsUiState,
    cfg: FormatConfig,
    viewModel: SettingsViewModel,
    onRequestNotificationPermission: () -> Unit,
    onCurveSaved: () -> Unit,
    onOpenFxRate: () -> Unit,
    onDismiss: () -> Unit
) {
    when (activeSheet) {
        SettingsActiveSheet.None -> Unit

        SettingsActiveSheet.Language -> ChoiceSheet(
            title = stringResource(R.string.settings_language_label),
            options = listOf(
                ChoiceOption(
                    AppLanguageMode.BANGLA,
                    stringResource(R.string.language_option_bangla),
                    leadingIcon = Icons.Rounded.Language
                ),
                ChoiceOption(
                    AppLanguageMode.ENGLISH,
                    stringResource(R.string.language_option_english),
                    leadingIcon = Icons.Rounded.Language
                ),
                ChoiceOption(
                    AppLanguageMode.SYSTEM,
                    stringResource(R.string.language_option_follow_phone),
                    leadingIcon = Icons.Rounded.Language
                )
            ),
            selectedValue = state.prefs.languageMode,
            onSelect = {
                viewModel.setLanguageMode(it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.DigitStyle -> ChoiceSheet(
            title = stringResource(R.string.settings_digit_style_label),
            options = listOf(
                ChoiceOption(
                    DigitStylePreference.AUTO,
                    stringResource(R.string.digit_style_auto),
                    leadingIcon = Icons.Rounded.Numbers
                ),
                ChoiceOption(
                    DigitStylePreference.BENGALI,
                    stringResource(R.string.digit_style_bengali),
                    leadingIcon = Icons.Rounded.Numbers
                ),
                ChoiceOption(
                    DigitStylePreference.ENGLISH,
                    stringResource(R.string.digit_style_english),
                    leadingIcon = Icons.Rounded.Numbers
                )
            ),
            selectedValue = state.prefs.digitStyle,
            onSelect = {
                viewModel.setDigitStyle(it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.Currency -> ChoiceSheet(
            title = stringResource(R.string.settings_display_currency_label),
            options = listOf(
                ChoiceOption(
                    DisplayCurrency.BDT,
                    stringResource(R.string.currency_bdt_label),
                    leadingIcon = Icons.Rounded.CurrencyExchange
                ),
                ChoiceOption(
                    DisplayCurrency.USD,
                    stringResource(R.string.currency_usd_label),
                    leadingIcon = Icons.Rounded.CurrencyExchange
                )
            ),
            selectedValue = state.prefs.displayCurrency,
            onSelect = { chosen ->
                if (chosen == DisplayCurrency.USD &&
                    (state.prefs.usdToBdtRate == null || state.prefs.usdToBdtRate <= 0.0)
                ) {
                    onOpenFxRate()
                } else {
                    viewModel.selectDisplayCurrency(chosen)
                    onDismiss()
                }
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.FxRate -> FxRateSheet(
            currentRate = state.prefs.usdToBdtRate,
            onSaveRate = { newRate ->
                viewModel.selectDisplayCurrency(DisplayCurrency.USD, newRate)
                onDismiss()
            },
            onDismiss = onDismiss,
            config = cfg
        )

        SettingsActiveSheet.WeightUnitChoice,
        SettingsActiveSheet.AreaUnitChoice,
        SettingsActiveSheet.EggUnitChoice,
        SettingsActiveSheet.FeedUnitChoice,
        SettingsActiveSheet.LengthUnitChoice,
        SettingsActiveSheet.TempUnitChoice -> SettingsUnitChoiceSheets(
            activeSheet = activeSheet,
            state = state,
            viewModel = viewModel,
            onDismiss = onDismiss
        )

        else -> SettingsNumberAndPermSheets(
            activeSheet = activeSheet,
            state = state,
            cfg = cfg,
            viewModel = viewModel,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onCurveSaved = onCurveSaved,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SettingsUnitChoiceSheets(
    activeSheet: SettingsActiveSheet,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit
) {
    when (activeSheet) {
        SettingsActiveSheet.WeightUnitChoice -> ChoiceSheet(
            title = stringResource(R.string.onboarding_weight_unit_label),
            options = WeightUnit.entries.map {
                ChoiceOption(it, weightUnitLabel(it), leadingIcon = Icons.Rounded.Scale)
            },
            selectedValue = state.prefs.weightUnit,
            onSelect = {
                viewModel.setUnits(weight = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.AreaUnitChoice -> ChoiceSheet(
            title = stringResource(R.string.onboarding_area_unit_label),
            options = AreaUnit.entries.map {
                ChoiceOption(it, areaUnitLabel(it), leadingIcon = Icons.Rounded.SquareFoot)
            },
            selectedValue = state.prefs.areaUnit,
            onSelect = {
                viewModel.setUnits(area = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.EggUnitChoice -> ChoiceSheet(
            title = stringResource(R.string.settings_egg_unit_label),
            options = EggUnit.entries.map { ChoiceOption(it, eggUnitLabel(it)) },
            selectedValue = state.prefs.eggUnit,
            onSelect = {
                viewModel.setLocalConversionSettings(eggUnit = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.FeedUnitChoice -> ChoiceSheet(
            title = stringResource(R.string.settings_feed_unit_label),
            options = FeedUnit.entries.map { ChoiceOption(it, feedUnitLabel(it)) },
            selectedValue = state.prefs.feedUnit,
            onSelect = {
                viewModel.setLocalConversionSettings(feedUnit = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.LengthUnitChoice -> ChoiceSheet(
            title = stringResource(R.string.settings_length_unit_label),
            options = LengthUnit.entries.map { ChoiceOption(it, lengthUnitLabel(it)) },
            selectedValue = state.prefs.lengthUnit,
            onSelect = {
                viewModel.setUnits(length = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.TempUnitChoice -> ChoiceSheet(
            title = stringResource(R.string.settings_temp_unit_label),
            options = TemperatureUnit.entries.map { ChoiceOption(it, it.symbol) },
            selectedValue = state.prefs.temperatureUnit,
            onSelect = {
                viewModel.setUnits(temp = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        else -> Unit
    }
}

@Composable
private fun SettingsNumberAndPermSheets(
    activeSheet: SettingsActiveSheet,
    state: SettingsUiState,
    cfg: FormatConfig,
    viewModel: SettingsViewModel,
    onRequestNotificationPermission: () -> Unit,
    onCurveSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    when (activeSheet) {
        SettingsActiveSheet.EditMaundKg -> NumberInputSheet(
            title = stringResource(R.string.settings_maund_kg_label),
            initialText = AppFormatter.formatNumber(state.prefs.maundKg, 1, cfg, trimTrailingZeros = true),
            unitSymbol = stringResource(R.string.unit_weight_kg),
            allowDecimal = true,
            isValidNumber = { it in 1.0..200.0 },
            onConfirm = {
                viewModel.setLocalConversionSettings(maundKg = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.EditBighaDecimals -> NumberInputSheet(
            title = stringResource(R.string.settings_bigha_decimals_label),
            initialText = AppFormatter.formatNumber(state.prefs.bighaDecimals, 1, cfg, trimTrailingZeros = true),
            unitSymbol = stringResource(R.string.unit_area_decimal),
            allowDecimal = true,
            isValidNumber = { it in 1.0..200.0 },
            onConfirm = {
                viewModel.setLocalConversionSettings(bighaDecimals = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.EditEggTray -> NumberInputSheet(
            title = stringResource(R.string.settings_egg_tray_label),
            initialText = AppFormatter.formatNumber(state.prefs.eggTrayCount, 0, cfg),
            unitSymbol = stringResource(R.string.unit_egg_piece),
            allowDecimal = false,
            isValidNumber = { it in 1.0..200.0 },
            onConfirm = {
                viewModel.setLocalConversionSettings(eggTrayCount = it.roundToInt())
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.EditFeedBagKg -> NumberInputSheet(
            title = stringResource(R.string.settings_feed_bag_kg_label),
            initialText = AppFormatter.formatNumber(state.prefs.feedBagKg, 1, cfg, trimTrailingZeros = true),
            unitSymbol = stringResource(R.string.unit_weight_kg),
            allowDecimal = true,
            isValidNumber = { it in 1.0..200.0 },
            onConfirm = {
                viewModel.setLocalConversionSettings(feedBagKg = it)
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.EditWeighInterval -> NumberInputSheet(
            title = stringResource(R.string.settings_weigh_interval_label),
            initialText = AppFormatter.formatNumber(state.prefs.reminderWeighIntervalDays, 0, cfg),
            allowDecimal = false,
            isValidNumber = { it in 1.0..365.0 },
            onConfirm = {
                viewModel.setWeighIntervalDays(it.roundToInt())
                onDismiss()
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.EditReminderHour -> NumberInputSheet(
            title = stringResource(R.string.settings_evening_hour_label),
            initialText = AppFormatter.formatNumber(state.prefs.reminderHour, 0, cfg),
            allowDecimal = false,
            isValidNumber = { it in 0.0..23.0 },
            onConfirm = {
                viewModel.setNotifications(state.prefs.notificationsEnabled, it.roundToInt())
                onDismiss()
            },
            onDismiss = onDismiss
        )

        is SettingsActiveSheet.EditStandardCurve -> NumberInputSheet(
            title = stringResource(
                R.string.settings_unit_edit_title,
                "${activeSheet.curve.strain} · D${activeSheet.curve.dayOrWeek}"
            ),
            initialText = AppFormatter.formatNumber(activeSheet.curve.targetWeightG, 0, cfg),
            unitSymbol = stringResource(R.string.unit_gram_short),
            allowDecimal = true,
            isValidNumber = { it > 0.0 },
            onConfirm = { newG ->
                viewModel.updateCurveTargetWeight(activeSheet.curve, newG) {
                    onCurveSaved()
                    onDismiss()
                }
            },
            onDismiss = onDismiss
        )

        SettingsActiveSheet.NotificationPermission -> com.farmbook.app.core.designsystem.component.PermissionSheet(
            title = stringResource(R.string.settings_notif_perm_title),
            reasonBody = stringResource(R.string.settings_notif_perm_body),
            benefitSummary = stringResource(R.string.settings_notif_perm_benefit),
            icon = Icons.Rounded.Notifications,
            onAllow = {
                onDismiss()
                onRequestNotificationPermission()
            },
            onDismiss = onDismiss
        )

        else -> Unit
    }
}

@Composable
private fun weightUnitLabel(unit: WeightUnit): String = when (unit) {
    WeightUnit.KG -> stringResource(R.string.unit_weight_kg)
    WeightUnit.G -> stringResource(R.string.unit_weight_g)
    WeightUnit.MAUND -> stringResource(R.string.unit_weight_maund)
    WeightUnit.LB -> stringResource(R.string.unit_weight_lb)
}

@Composable
private fun areaUnitLabel(unit: AreaUnit): String = when (unit) {
    AreaUnit.DECIMAL -> stringResource(R.string.unit_area_decimal)
    AreaUnit.ACRE -> stringResource(R.string.unit_area_acre)
    AreaUnit.BIGHA -> stringResource(R.string.unit_area_bigha)
    AreaUnit.HECTARE -> stringResource(R.string.unit_area_hectare)
    AreaUnit.SQM -> stringResource(R.string.unit_area_sqm)
}

@Composable
private fun eggUnitLabel(unit: EggUnit): String = when (unit) {
    EggUnit.PIECE -> stringResource(R.string.unit_egg_piece)
    EggUnit.HALI -> stringResource(R.string.unit_egg_hali)
    EggUnit.DOZEN -> stringResource(R.string.unit_egg_dozen)
    EggUnit.TRAY -> stringResource(R.string.unit_egg_tray)
}

@Composable
private fun feedUnitLabel(unit: FeedUnit): String = when (unit) {
    FeedUnit.KG -> stringResource(R.string.unit_feed_kg)
    FeedUnit.BAG -> stringResource(R.string.unit_feed_bag)
}

@Composable
private fun lengthUnitLabel(unit: LengthUnit): String = when (unit) {
    LengthUnit.CM -> stringResource(R.string.tape_dial_unit_cm)
    LengthUnit.IN -> stringResource(R.string.tape_dial_unit_in)
}

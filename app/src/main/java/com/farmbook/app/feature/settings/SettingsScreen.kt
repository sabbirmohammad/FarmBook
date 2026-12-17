package com.farmbook.app.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.repository.ThemeMode
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val farmSavedMsg = stringResource(R.string.settings_farm_name_saved)
    val pinSavedMsg = stringResource(R.string.settings_pin_saved)
    val curveSavedMsg = stringResource(R.string.settings_curve_saved)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), style = FarmTheme.typography.screenTitle) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FarmTheme.colors.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(FarmTheme.colors.bg)
                .padding(innerPadding),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            item(key = "settings_farm") {
                FarmProfileSettingsCard(
                    initialName = state.farm?.name ?: "",
                    onSave = { name ->
                        viewModel.saveFarmName(name) {
                            scope.launch { snackbarHostState.showSnackbar(farmSavedMsg) }
                        }
                    }
                )
            }
            item(key = "settings_appearance") {
                AppearanceSettingsCard(state = state, viewModel = viewModel)
            }
            item(key = "settings_units") {
                UnitsAndCurrencyCard(state = state, viewModel = viewModel)
            }
            item(key = "settings_reminders") {
                ReminderSettingsCard(state = state, viewModel = viewModel)
            }
            item(key = "settings_lock") {
                AppLockSettingsCard(
                    enabled = state.prefs.appLockEnabled,
                    onSave = { en, pin ->
                        viewModel.saveAppLockPin(en, pin) {
                            scope.launch { snackbarHostState.showSnackbar(pinSavedMsg) }
                        }
                    }
                )
            }
            item(key = "settings_curves_header") {
                Text(stringResource(R.string.settings_curves_section), style = FarmTheme.typography.sectionTitle)
            }
            items(state.standardCurves.take(24), key = { "curve_${it.id}" }) { curve ->
                StandardCurveEditRow(
                    curve = curve,
                    onSave = { newG ->
                        viewModel.updateCurveTargetWeight(curve, newG) {
                            scope.launch { snackbarHostState.showSnackbar(curveSavedMsg) }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FarmProfileSettingsCard(initialName: String, onSave: (String) -> Unit) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    FarmCard {
        Text(stringResource(R.string.settings_farm_profile), style = FarmTheme.typography.sectionTitle)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.onboarding_farm_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        PrimaryButton(
            text = stringResource(R.string.qa_save),
            enabled = name.isNotBlank(),
            onClick = { onSave(name) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AppearanceSettingsCard(state: SettingsUiState, viewModel: SettingsViewModel) {
    FarmCard {
        Text(stringResource(R.string.settings_theme_label), style = FarmTheme.typography.sectionTitle)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            listOf(
                ThemeMode.SYSTEM to R.string.settings_theme_system,
                ThemeMode.LIGHT to R.string.settings_theme_light,
                ThemeMode.DARK to R.string.settings_theme_dark
            ).forEach { (mode, labelRes) ->
                FilterChip(
                    selected = state.prefs.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    label = { Text(stringResource(labelRes)) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_high_sun), style = FarmTheme.typography.body)
            Switch(checked = state.prefs.highSunMode, onCheckedChange = viewModel::setHighSunMode)
        }
    }
}

@Composable
private fun UnitsAndCurrencyCard(state: SettingsUiState, viewModel: SettingsViewModel) {
    val currencies = listOf("USD", "BDT", "INR", "EUR", "GBP")
    FarmCard {
        Text(stringResource(R.string.settings_units_currency), style = FarmTheme.typography.sectionTitle)
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            currencies.forEach { c ->
                FilterChip(
                    selected = state.prefs.currencyCode == c,
                    onClick = { viewModel.setCurrency(c) },
                    label = { Text(c) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            WeightUnit.entries.forEach { wu ->
                FilterChip(
                    selected = state.prefs.weightUnit == wu,
                    onClick = { viewModel.setUnits(weight = wu) },
                    label = { Text(wu.symbol) }
                )
            }
            LengthUnit.entries.forEach { lu ->
                FilterChip(
                    selected = state.prefs.lengthUnit == lu,
                    onClick = { viewModel.setUnits(length = lu) },
                    label = { Text(lu.symbol) }
                )
            }
            TemperatureUnit.entries.forEach { tu ->
                FilterChip(
                    selected = state.prefs.temperatureUnit == tu,
                    onClick = { viewModel.setUnits(temp = tu) },
                    label = { Text(tu.symbol) }
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            AreaUnit.entries.forEach { au ->
                FilterChip(
                    selected = state.prefs.areaUnit == au,
                    onClick = { viewModel.setUnits(area = au) },
                    label = { Text(au.symbol) }
                )
            }
        }
    }
}

@Composable
private fun ReminderSettingsCard(state: SettingsUiState, viewModel: SettingsViewModel) {
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
    }
    var intervalText by remember(state.prefs.reminderWeighIntervalDays) {
        mutableStateOf(state.prefs.reminderWeighIntervalDays.toString())
    }
    var hourText by remember(state.prefs.reminderHour) { mutableStateOf(state.prefs.reminderHour.toString()) }

    FarmCard {
        Text(stringResource(R.string.settings_reminders_section), style = FarmTheme.typography.sectionTitle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_notifications_enable), style = FarmTheme.typography.body)
            Switch(
                checked = state.prefs.notificationsEnabled,
                onCheckedChange = { enable ->
                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setNotifications(enable)
                    }
                }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
            OutlinedTextField(
                value = intervalText,
                onValueChange = { txt ->
                    val filtered = txt.filter(Char::isDigit)
                    intervalText = filtered
                    filtered.toIntOrNull()?.takeIf { it > 0 }?.let { viewModel.setWeighIntervalDays(it) }
                },
                label = { Text(stringResource(R.string.settings_weigh_interval_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = hourText,
                onValueChange = { txt ->
                    val filtered = txt.filter(Char::isDigit)
                    hourText = filtered
                    filtered.toIntOrNull()?.takeIf { it in 0..23 }?.let {
                        viewModel.setNotifications(state.prefs.notificationsEnabled, it)
                    }
                },
                label = { Text(stringResource(R.string.settings_evening_hour_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AppLockSettingsCard(enabled: Boolean, onSave: (Boolean, String?) -> Unit) {
    var toggle by remember(enabled) { mutableStateOf(enabled) }
    var pinText by remember { mutableStateOf("") }

    FarmCard {
        Text(stringResource(R.string.settings_app_lock_section), style = FarmTheme.typography.sectionTitle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_app_lock_enable), style = FarmTheme.typography.body)
            Switch(
                checked = toggle,
                onCheckedChange = {
                    toggle = it
                    if (!it) onSave(false, null)
                }
            )
        }
        if (toggle) {
            OutlinedTextField(
                value = pinText,
                onValueChange = { pinText = it.filter(Char::isDigit).take(8) },
                label = { Text(stringResource(R.string.settings_pin_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            PrimaryButton(
                text = stringResource(R.string.qa_save),
                enabled = pinText.length in 4..8,
                onClick = {
                    onSave(true, pinText)
                    pinText = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StandardCurveEditRow(curve: StandardCurve, onSave: (Double) -> Unit) {
    var wtText by remember(curve.id, curve.targetWeightG) {
        mutableStateOf(String.format(Locale.US, "%.0f", curve.targetWeightG))
    }
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${curve.strain} · D${curve.dayOrWeek}", style = FarmTheme.typography.sectionTitle)
                Text(
                    "FCR ${String.format(Locale.US, "%.2f", curve.targetFcr)}",
                    style = FarmTheme.typography.caption,
                    color = FarmTheme.colors.inkMuted
                )
            }
            OutlinedTextField(
                value = wtText,
                onValueChange = { wtText = it },
                label = { Text(stringResource(R.string.unit_gram_short)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.width(96.dp)
            )
            val parsed = wtText.toDoubleOrNull()
            SecondaryButton(
                text = stringResource(R.string.action_apply),
                enabled = parsed != null && parsed > 0.0,
                onClick = { parsed?.let(onSave) }
            )
        }
    }
}

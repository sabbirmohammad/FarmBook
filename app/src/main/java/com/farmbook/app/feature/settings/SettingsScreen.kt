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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.LocalFarmSnackbar
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.repository.ThemeMode
import com.farmbook.app.feature.update.AppUpdateFlowHost
import com.farmbook.app.feature.update.AppUpdateSettingsCard
import com.farmbook.app.feature.update.AppUpdateViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarState = rememberFarmSnackbarState()
    var activeSheet by remember { mutableStateOf<SettingsActiveSheet>(SettingsActiveSheet.None) }
    val cfg = FarmTheme.formatConfig

    val farmSavedMsg = stringResource(R.string.settings_farm_name_saved)
    val pinSavedMsg = stringResource(R.string.settings_pin_saved)
    val curveSavedMsg = stringResource(R.string.settings_curve_saved)
    val upToDateMsg = stringResource(R.string.update_up_to_date_snackbar, updateState.installedVersionName)

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setNotifications(granted)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = FarmTheme.colors.bg,
        snackbarHost = {
            FarmSnackbarHost(state = snackbarState, modifier = Modifier.navigationBarsPadding())
        },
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
                .padding(innerPadding)
                .testTag("settings_list"),
            contentPadding = PaddingValues(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            item(key = "settings_farm") {
                FarmProfileSettingsCard(
                    initialName = state.farm?.name ?: "",
                    onSave = { name ->
                        viewModel.saveFarmName(name) {
                            snackbarState.show(farmSavedMsg, FarmSnackbarTone.SUCCESS)
                        }
                    }
                )
            }
            item(key = "settings_language_digits") {
                LanguageAndDigitsCard(
                    state = state,
                    onOpenLanguage = { activeSheet = SettingsActiveSheet.Language },
                    onOpenDigitStyle = { activeSheet = SettingsActiveSheet.DigitStyle }
                )
            }
            item(key = "settings_units") {
                CurrencyAndUnitsCard(
                    state = state,
                    cfg = cfg,
                    onOpenCurrency = { activeSheet = SettingsActiveSheet.Currency },
                    onOpenFxRate = { activeSheet = SettingsActiveSheet.FxRate },
                    onOpenWeightUnit = { activeSheet = SettingsActiveSheet.WeightUnitChoice },
                    onOpenAreaUnit = { activeSheet = SettingsActiveSheet.AreaUnitChoice },
                    onOpenEggUnit = { activeSheet = SettingsActiveSheet.EggUnitChoice },
                    onOpenFeedUnit = { activeSheet = SettingsActiveSheet.FeedUnitChoice },
                    onOpenLengthUnit = { activeSheet = SettingsActiveSheet.LengthUnitChoice },
                    onOpenTempUnit = { activeSheet = SettingsActiveSheet.TempUnitChoice },
                    onOpenMaundKg = { activeSheet = SettingsActiveSheet.EditMaundKg },
                    onOpenBighaDecimals = { activeSheet = SettingsActiveSheet.EditBighaDecimals },
                    onOpenEggTray = { activeSheet = SettingsActiveSheet.EditEggTray },
                    onOpenFeedBagKg = { activeSheet = SettingsActiveSheet.EditFeedBagKg }
                )
            }
            item(key = "settings_appearance") {
                AppearanceSettingsCard(state = state, viewModel = viewModel)
            }
            item(key = "settings_reminders") {
                ReminderSettingsCard(
                    state = state,
                    cfg = cfg,
                    onToggleNotifications = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            activeSheet = SettingsActiveSheet.NotificationPermission
                        } else {
                            viewModel.setNotifications(enable)
                        }
                    },
                    onEditInterval = { activeSheet = SettingsActiveSheet.EditWeighInterval },
                    onEditHour = { activeSheet = SettingsActiveSheet.EditReminderHour }
                )
            }
            item(key = "settings_lock") {
                AppLockSettingsCard(
                    enabled = state.prefs.appLockEnabled,
                    onSave = { en, pin ->
                        viewModel.saveAppLockPin(en, pin) {
                            snackbarState.show(pinSavedMsg, FarmSnackbarTone.SUCCESS)
                        }
                    }
                )
            }
            item(key = "settings_updates") {
                AppUpdateSettingsCard(
                    state = updateState,
                    cfg = cfg,
                    onToggleAutoCheck = { auto ->
                        updateViewModel.setUpdatePreferences(
                            autoCheckEnabled = auto,
                            anyNetworkEnabled = updateState.prefs.anyNetworkEnabled
                        )
                    },
                    onToggleAnyNetwork = { anyNet ->
                        updateViewModel.setUpdatePreferences(
                            autoCheckEnabled = updateState.prefs.autoCheckEnabled,
                            anyNetworkEnabled = anyNet
                        )
                    },
                    onActionClick = {
                        updateViewModel.openPromptOrCheck {
                            snackbarState.show(upToDateMsg, FarmSnackbarTone.SUCCESS)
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
                    cfg = cfg,
                    onEdit = { activeSheet = SettingsActiveSheet.EditStandardCurve(curve) }
                )
            }
        }
    }

    SettingsActiveSheetHost(
        activeSheet = activeSheet,
        state = state,
        cfg = cfg,
        viewModel = viewModel,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onCurveSaved = { snackbarState.show(curveSavedMsg, FarmSnackbarTone.SUCCESS) },
        onOpenFxRate = { activeSheet = SettingsActiveSheet.FxRate },
        onDismiss = { activeSheet = SettingsActiveSheet.None }
    )

    CompositionLocalProvider(LocalFarmSnackbar provides snackbarState) {
        AppUpdateFlowHost(state = updateState, cfg = cfg, viewModel = updateViewModel)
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
private fun ReminderSettingsCard(
    state: SettingsUiState,
    cfg: FormatConfig,
    onToggleNotifications: (Boolean) -> Unit,
    onEditInterval: () -> Unit,
    onEditHour: () -> Unit
) {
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
                onCheckedChange = onToggleNotifications
            )
        }
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_weigh_interval_label),
            value = AppFormatter.formatNumber(state.prefs.reminderWeighIntervalDays, 0, cfg),
            onClick = onEditInterval
        )
        HorizontalDivider(thickness = FarmTheme.spacing.hairline, color = FarmTheme.colors.line)
        SettingsSelectionRow(
            title = stringResource(R.string.settings_evening_hour_label),
            value = AppFormatter.formatNumber(state.prefs.reminderHour, 0, cfg),
            onClick = onEditHour
        )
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
                onValueChange = { raw ->
                    pinText = AppFormatter.normalizeDigits(raw).filter(Char::isDigit).take(8)
                },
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
private fun StandardCurveEditRow(curve: StandardCurve, cfg: FormatConfig, onEdit: () -> Unit) {
    val weightText = AppFormatter.formatNumber(curve.targetWeightG, 0, cfg)
    val fcrText = AppFormatter.formatNumber(curve.targetFcr, 2, cfg)
    FarmCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${curve.strain} · D${curve.dayOrWeek}", style = FarmTheme.typography.sectionTitle)
                Text(
                    "${stringResource(R.string.poultry_fcr_label)} $fcrText · ${
                        stringResource(R.string.settings_standard_target_label)
                    } $weightText ${stringResource(R.string.unit_gram_short)}",
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.inkMuted
                )
            }
            SecondaryButton(
                text = stringResource(R.string.fx_rate_edit_cta),
                onClick = onEdit
            )
        }
    }
}

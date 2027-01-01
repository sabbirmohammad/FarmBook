package com.farmbook.app.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.farmbook.app.BuildConfig
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.locale.AppLanguageMode
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.FarmCard
import com.farmbook.app.core.designsystem.component.FxRateSheet
import com.farmbook.app.core.designsystem.component.PrimaryButton
import com.farmbook.app.core.designsystem.component.SecondaryButton
import com.farmbook.app.core.designsystem.icon.ProjectGlyph
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    onRestoreFromDriveClick: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultFarmName = stringResource(R.string.onboarding_farm_name_default)
    val defaultOwnerName = stringResource(R.string.onboarding_owner_name_default)
    val requiredFieldMsg = stringResource(R.string.validation_required_field)
    val pickProjectMsg = stringResource(R.string.validation_pick_project)
    val projectDefaultNames = mapOf(
        ProjectModuleType.COW to stringResource(R.string.onboarding_cow_title),
        ProjectModuleType.POULTRY to stringResource(R.string.onboarding_poultry_title),
        ProjectModuleType.FISH to stringResource(R.string.onboarding_fish_title),
        ProjectModuleType.CROP to stringResource(R.string.onboarding_crop_title)
    )

    OnboardingScreen(
        state = state,
        onSelectInitialLanguage = viewModel::chooseInitialLanguage,
        onRestoreFromDriveClick = onRestoreFromDriveClick,
        onBack = {
            val prev = when (state.step) {
                OnboardingStep.WELCOME -> null
                OnboardingStep.FARM_SETUP -> OnboardingStep.WELCOME
                OnboardingStep.PICK_PROJECTS -> OnboardingStep.FARM_SETUP
                OnboardingStep.STARTER -> OnboardingStep.PICK_PROJECTS
            }
            prev?.let(viewModel::goToStep)
        },
        onFarmNameChange = viewModel::updateFarmName,
        onOwnerNameChange = viewModel::updateOwnerName,
        onDisplayCurrencyChange = viewModel::selectDisplayCurrency,
        onWeightUnitChange = viewModel::selectWeightUnit,
        onAreaUnitChange = viewModel::selectAreaUnit,
        onNextFromFarm = { viewModel.advanceFromFarmSetup(defaultFarmName, defaultOwnerName, requiredFieldMsg) },
        onToggleProject = viewModel::toggleProject,
        onNextFromProjects = { viewModel.advanceFromProjects(pickProjectMsg) },
        onFinish = {
            viewModel.completeOnboarding(defaultFarmName, defaultOwnerName, projectDefaultNames, onFinished)
        },
        onLoadDemo = { viewModel.loadDemoAndFinish(onFinished) }
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onSelectInitialLanguage: (AppLanguageMode) -> Unit,
    onRestoreFromDriveClick: () -> Unit,
    onBack: () -> Unit,
    onFarmNameChange: (String) -> Unit,
    onOwnerNameChange: (String) -> Unit,
    onDisplayCurrencyChange: (DisplayCurrency, Double?) -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onAreaUnitChange: (AreaUnit) -> Unit,
    onNextFromFarm: () -> Unit,
    onToggleProject: (ProjectModuleType) -> Unit,
    onNextFromProjects: () -> Unit,
    onFinish: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state.step) {
        OnboardingStep.WELCOME -> WelcomeLanguageChooserStep(
            onSelectLanguage = onSelectInitialLanguage,
            onRestoreFromDriveClick = onRestoreFromDriveClick,
            modifier = modifier
        )

        OnboardingStep.FARM_SETUP -> FarmSetupStep(
            state = state,
            onBack = onBack,
            onFarmNameChange = onFarmNameChange,
            onOwnerNameChange = onOwnerNameChange,
            onDisplayCurrencyChange = onDisplayCurrencyChange,
            onWeightUnitChange = onWeightUnitChange,
            onAreaUnitChange = onAreaUnitChange,
            onNext = onNextFromFarm,
            modifier = modifier
        )

        OnboardingStep.PICK_PROJECTS -> PickProjectsStep(
            state = state,
            onBack = onBack,
            onToggleProject = onToggleProject,
            onNext = onNextFromProjects,
            modifier = modifier
        )

        OnboardingStep.STARTER -> StarterStep(
            isSaving = state.isSaving,
            onBack = onBack,
            onFinish = onFinish,
            onLoadDemo = onLoadDemo,
            modifier = modifier
        )
    }
}

@Composable
private fun WelcomeLanguageChooserStep(
    onSelectLanguage: (AppLanguageMode) -> Unit,
    onRestoreFromDriveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
            .safeDrawingPadding()
            .padding(FarmTheme.spacing.xl),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(FarmTheme.spacing.lg))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)) {
                ProjectModuleType.entries.forEach { type ->
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(FarmTheme.projectAccent(type).accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        ProjectGlyph(type = type, size = 28.dp)
                    }
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = FarmTheme.typography.heroNumber,
                color = FarmTheme.colors.brand
            )
            Text(
                text = stringResource(R.string.onboarding_tagline),
                style = FarmTheme.typography.sectionTitle,
                color = FarmTheme.colors.ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = "আপনার ভাষা বেছে নিন · Choose your language",
                style = FarmTheme.typography.body,
                color = FarmTheme.colors.inkMuted,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            Button(
                onClick = { onSelectLanguage(AppLanguageMode.BANGLA) },
                shape = FarmTheme.shapes.input,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FarmTheme.colors.brand,
                    contentColor = FarmTheme.colors.onBrand
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text(
                    text = stringResource(R.string.language_option_bangla),
                    style = FarmTheme.typography.sectionTitle
                )
            }
            OutlinedButton(
                onClick = { onSelectLanguage(AppLanguageMode.ENGLISH) },
                shape = FarmTheme.shapes.input,
                border = BorderStroke(1.dp, FarmTheme.colors.brand),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FarmTheme.colors.brand),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text(
                    text = stringResource(R.string.language_option_english),
                    style = FarmTheme.typography.sectionTitle
                )
            }
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
            SecondaryButton(
                text = stringResource(R.string.onboarding_restore_drive),
                onClick = onRestoreFromDriveClick,
                leadingIcon = Icons.Rounded.CloudDownload,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FarmSetupStep(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onFarmNameChange: (String) -> Unit,
    onOwnerNameChange: (String) -> Unit,
    onDisplayCurrencyChange: (DisplayCurrency, Double?) -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onAreaUnitChange: (AreaUnit) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFxSheet by remember { mutableStateOf(false) }
    val cfg = FarmTheme.formatConfig

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(
            title = stringResource(R.string.onboarding_farm_setup_title),
            subtitle = stringResource(R.string.onboarding_farm_setup_subtitle),
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
        ) {
            OutlinedTextField(
                value = state.farmName,
                onValueChange = onFarmNameChange,
                label = { Text(stringResource(R.string.onboarding_farm_name_label)) },
                placeholder = { Text(stringResource(R.string.onboarding_farm_name_default)) },
                singleLine = true,
                isError = state.validationError != null,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.ownerName,
                onValueChange = onOwnerNameChange,
                label = { Text(stringResource(R.string.onboarding_owner_name_label)) },
                placeholder = { Text(stringResource(R.string.onboarding_owner_name_default)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.settings_display_currency_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                OnboardingChoiceChip(
                    label = stringResource(R.string.currency_bdt_label),
                    selected = state.displayCurrency == DisplayCurrency.BDT,
                    onClick = { onDisplayCurrencyChange(DisplayCurrency.BDT, state.usdToBdtRate) }
                )
                OnboardingChoiceChip(
                    label = stringResource(R.string.currency_usd_label),
                    selected = state.displayCurrency == DisplayCurrency.USD,
                    onClick = {
                        if (state.usdToBdtRate == null || state.usdToBdtRate <= 0.0) {
                            showFxSheet = true
                        } else {
                            onDisplayCurrencyChange(DisplayCurrency.USD, state.usdToBdtRate)
                        }
                    }
                )
            }
            if (state.displayCurrency == DisplayCurrency.USD && state.usdToBdtRate != null) {
                SecondaryButton(
                    text = "${stringResource(R.string.fx_rate_input_label)} ${
                        AppFormatter.formatNumber(
                            state.usdToBdtRate,
                            2,
                            cfg,
                            southAsianGrouping = false,
                            trimTrailingZeros = true
                        )
                    } · ${stringResource(R.string.fx_rate_edit_cta)}",
                    onClick = { showFxSheet = true }
                )
            }

            Text(
                text = stringResource(R.string.onboarding_weight_unit_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                WeightUnit.entries.forEach { unit ->
                    OnboardingChoiceChip(
                        label = onboardingWeightUnitLabel(unit),
                        selected = state.weightUnit == unit,
                        onClick = { onWeightUnitChange(unit) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.onboarding_area_unit_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                listOf(AreaUnit.DECIMAL, AreaUnit.BIGHA, AreaUnit.ACRE, AreaUnit.HECTARE).forEach { unit ->
                    OnboardingChoiceChip(
                        label = onboardingAreaUnitLabel(unit),
                        selected = state.areaUnit == unit,
                        onClick = { onAreaUnitChange(unit) }
                    )
                }
            }

            if (state.validationError != null) {
                Text(
                    text = state.validationError,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.loss
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(FarmTheme.spacing.screenPadding)
        ) {
            PrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showFxSheet) {
        FxRateSheet(
            currentRate = state.usdToBdtRate,
            onSaveRate = { newRate ->
                onDisplayCurrencyChange(DisplayCurrency.USD, newRate)
                showFxSheet = false
            },
            onDismiss = { showFxSheet = false }
        )
    }
}

@Composable
private fun PickProjectsStep(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onToggleProject: (ProjectModuleType) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(
            title = stringResource(R.string.onboarding_pick_projects_title),
            subtitle = stringResource(R.string.onboarding_pick_projects_subtitle),
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(FarmTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            ProjectModuleType.entries.forEach { type ->
                val selected = type in state.selectedProjects
                val accent = FarmTheme.projectAccent(type)
                val (titleRes, promiseRes) = when (type) {
                    ProjectModuleType.COW -> R.string.onboarding_cow_title to R.string.onboarding_cow_promise

                    ProjectModuleType.POULTRY ->
                        R.string.onboarding_poultry_title to
                            R.string.onboarding_poultry_promise

                    ProjectModuleType.FISH -> R.string.onboarding_fish_title to R.string.onboarding_fish_promise

                    ProjectModuleType.CROP -> R.string.onboarding_crop_title to R.string.onboarding_crop_promise
                }
                FarmCard(
                    onClick = { onToggleProject(type) },
                    containerColor = if (selected) accent.accentSoft else FarmTheme.colors.surface,
                    borderColor = if (selected) accent.accent else FarmTheme.colors.line
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            ProjectGlyph(type = type, size = 26.dp, tint = accent.accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(titleRes),
                                style = FarmTheme.typography.sectionTitle,
                                color = FarmTheme.colors.ink
                            )
                            Text(
                                text = stringResource(promiseRes),
                                style = FarmTheme.typography.label,
                                color = FarmTheme.colors.inkMuted
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accent.accent
                            )
                        }
                    }
                }
            }

            if (state.validationError != null) {
                Text(
                    text = state.validationError,
                    style = FarmTheme.typography.label,
                    color = FarmTheme.colors.loss
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(FarmTheme.spacing.screenPadding)
        ) {
            PrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = onNext,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StarterStep(
    isSaving: Boolean,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitleRes = if (BuildConfig.DEBUG) {
        R.string.onboarding_starter_subtitle
    } else {
        R.string.onboarding_starter_subtitle_release
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(
            title = stringResource(R.string.onboarding_starter_title),
            subtitle = stringResource(subtitleRes),
            onBackClick = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(FarmTheme.spacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryButton(
                text = stringResource(R.string.onboarding_finish),
                onClick = onFinish,
                loading = isSaving,
                modifier = Modifier.fillMaxWidth()
            )
            if (BuildConfig.DEBUG) {
                Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
                SecondaryButton(
                    text = stringResource(R.string.onboarding_skip_starter),
                    onClick = onFinish,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(FarmTheme.spacing.md))
                SecondaryButton(
                    text = stringResource(R.string.onboarding_load_demo),
                    onClick = onLoadDemo,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun onboardingWeightUnitLabel(unit: WeightUnit): String = when (unit) {
    WeightUnit.KG -> stringResource(R.string.unit_weight_kg)
    WeightUnit.G -> stringResource(R.string.unit_weight_g)
    WeightUnit.MAUND -> stringResource(R.string.unit_weight_maund)
    WeightUnit.LB -> stringResource(R.string.unit_weight_lb)
}

@Composable
private fun onboardingAreaUnitLabel(unit: AreaUnit): String = when (unit) {
    AreaUnit.DECIMAL -> stringResource(R.string.unit_area_decimal)
    AreaUnit.ACRE -> stringResource(R.string.unit_area_acre)
    AreaUnit.BIGHA -> stringResource(R.string.unit_area_bigha)
    AreaUnit.HECTARE -> stringResource(R.string.unit_area_hectare)
    AreaUnit.SQM -> stringResource(R.string.unit_area_sqm)
}

@Composable
private fun OnboardingChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, style = FarmTheme.typography.label) },
        shape = FarmTheme.shapes.chip,
        border = BorderStroke(FarmTheme.spacing.hairline, FarmTheme.colors.line),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = FarmTheme.colors.brand,
            selectedLabelColor = FarmTheme.colors.onBrand,
            containerColor = FarmTheme.colors.surface,
            labelColor = FarmTheme.colors.ink
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun OnboardingWelcomePreview() {
    FarmBookTheme {
        OnboardingScreen(
            state = OnboardingUiState(),
            onSelectInitialLanguage = {},
            onRestoreFromDriveClick = {},
            onBack = {},
            onFarmNameChange = {},
            onOwnerNameChange = {},
            onDisplayCurrencyChange = { _, _ -> },
            onWeightUnitChange = {},
            onAreaUnitChange = {},
            onNextFromFarm = {},
            onToggleProject = {},
            onNextFromProjects = {},
            onFinish = {},
            onLoadDemo = {}
        )
    }
}

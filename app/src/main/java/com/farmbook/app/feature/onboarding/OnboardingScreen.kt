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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.component.CollapsingAccentTopBar
import com.farmbook.app.core.designsystem.component.FarmCard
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
        onGetStarted = { viewModel.goToStep(OnboardingStep.FARM_SETUP) },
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
        onCurrencyChange = viewModel::selectCurrency,
        onWeightUnitChange = viewModel::selectWeightUnit,
        onAreaUnitChange = viewModel::selectAreaUnit,
        onLanguageChange = viewModel::selectLanguage,
        onNextFromFarm = { viewModel.advanceFromFarmSetup(requiredFieldMsg) },
        onToggleProject = viewModel::toggleProject,
        onNextFromProjects = { viewModel.advanceFromProjects(pickProjectMsg) },
        onFinish = { viewModel.completeOnboarding(projectDefaultNames, onFinished) },
        onLoadDemo = { viewModel.loadDemoAndFinish(onFinished) }
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onGetStarted: () -> Unit,
    onRestoreFromDriveClick: () -> Unit,
    onBack: () -> Unit,
    onFarmNameChange: (String) -> Unit,
    onOwnerNameChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onAreaUnitChange: (AreaUnit) -> Unit,
    onLanguageChange: (String) -> Unit,
    onNextFromFarm: () -> Unit,
    onToggleProject: (ProjectModuleType) -> Unit,
    onNextFromProjects: () -> Unit,
    onFinish: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state.step) {
        OnboardingStep.WELCOME -> WelcomeStep(
            onGetStarted = onGetStarted,
            onRestoreFromDriveClick = onRestoreFromDriveClick,
            modifier = modifier
        )

        OnboardingStep.FARM_SETUP -> FarmSetupStep(
            state = state,
            onBack = onBack,
            onFarmNameChange = onFarmNameChange,
            onOwnerNameChange = onOwnerNameChange,
            onCurrencyChange = onCurrencyChange,
            onWeightUnitChange = onWeightUnitChange,
            onAreaUnitChange = onAreaUnitChange,
            onLanguageChange = onLanguageChange,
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
private fun WelcomeStep(onGetStarted: () -> Unit, onRestoreFromDriveClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
            .safeDrawingPadding()
            .padding(FarmTheme.spacing.xl),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(FarmTheme.spacing.xl))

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
            Spacer(modifier = Modifier.height(FarmTheme.spacing.xs))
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
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(FarmTheme.spacing.sm)
        ) {
            PrimaryButton(
                text = stringResource(R.string.onboarding_get_started),
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth()
            )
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
    onCurrencyChange: (String) -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onAreaUnitChange: (AreaUnit) -> Unit,
    onLanguageChange: (String) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                singleLine = true,
                isError = state.validationError != null,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.ownerName,
                onValueChange = onOwnerNameChange,
                label = { Text(stringResource(R.string.onboarding_owner_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.onboarding_currency_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                listOf("USD", "BDT", "INR", "EUR", "GBP").forEach { code ->
                    OnboardingChoiceChip(
                        label = code,
                        selected = state.currency == code,
                        onClick = { onCurrencyChange(code) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.onboarding_weight_unit_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                WeightUnit.entries.forEach { unit ->
                    OnboardingChoiceChip(
                        label = unit.symbol,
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
                listOf(AreaUnit.ACRE, AreaUnit.DECIMAL, AreaUnit.HECTARE, AreaUnit.BIGHA).forEach { unit ->
                    OnboardingChoiceChip(
                        label = unit.symbol,
                        selected = state.areaUnit == unit,
                        onClick = { onAreaUnitChange(unit) }
                    )
                }
            }

            Text(
                text = stringResource(R.string.onboarding_language_label),
                style = FarmTheme.typography.label,
                color = FarmTheme.colors.inkMuted
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(FarmTheme.spacing.xs)) {
                listOf("en" to "English", "bn" to "বাংলা (preview)").forEach { (tag, label) ->
                    OnboardingChoiceChip(
                        label = label,
                        selected = state.languageTag == tag,
                        onClick = { onLanguageChange(tag) }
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FarmTheme.colors.bg)
    ) {
        CollapsingAccentTopBar(
            title = stringResource(R.string.onboarding_starter_title),
            subtitle = stringResource(R.string.onboarding_starter_subtitle),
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
            Spacer(modifier = Modifier.height(FarmTheme.spacing.sm))
            SecondaryButton(
                text = stringResource(R.string.onboarding_skip_starter),
                onClick = onFinish,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            )
            if (BuildConfig.DEBUG) {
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
            onGetStarted = {},
            onRestoreFromDriveClick = {},
            onBack = {},
            onFarmNameChange = {},
            onOwnerNameChange = {},
            onCurrencyChange = {},
            onWeightUnitChange = {},
            onAreaUnitChange = {},
            onLanguageChange = {},
            onNextFromFarm = {},
            onToggleProject = {},
            onNextFromProjects = {},
            onFinish = {},
            onLoadDemo = {}
        )
    }
}

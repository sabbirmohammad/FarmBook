package com.farmbook.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.repository.DemoSeedProvider
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingStep {
    WELCOME,
    FARM_SETUP,
    PICK_PROJECTS,
    STARTER
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val farmName: String = "My Farm",
    val ownerName: String = "Owner",
    val currency: String = "USD",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val areaUnit: AreaUnit = AreaUnit.ACRE,
    val languageTag: String = "en",
    val selectedProjects: Set<ProjectModuleType> = setOf(ProjectModuleType.COW),
    val validationError: String? = null,
    val isSaving: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val farmRepository: FarmRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val demoSeedProvider: DemoSeedProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun goToStep(step: OnboardingStep) {
        _uiState.update { it.copy(step = step, validationError = null) }
    }

    fun updateFarmName(name: String) {
        _uiState.update { it.copy(farmName = name, validationError = null) }
    }

    fun updateOwnerName(name: String) {
        _uiState.update { it.copy(ownerName = name, validationError = null) }
    }

    fun selectCurrency(currency: String) {
        _uiState.update { it.copy(currency = currency) }
    }

    fun selectWeightUnit(unit: WeightUnit) {
        _uiState.update { it.copy(weightUnit = unit) }
    }

    fun selectAreaUnit(unit: AreaUnit) {
        _uiState.update { it.copy(areaUnit = unit) }
    }

    fun selectLanguage(tag: String) {
        _uiState.update { it.copy(languageTag = tag) }
    }

    fun toggleProject(type: ProjectModuleType) {
        _uiState.update { state ->
            val next = if (type in state.selectedProjects) {
                state.selectedProjects - type
            } else {
                state.selectedProjects + type
            }
            state.copy(selectedProjects = next, validationError = null)
        }
    }

    fun advanceFromFarmSetup(emptyNameMessage: String) {
        if (_uiState.value.farmName.isBlank()) {
            _uiState.update { it.copy(validationError = emptyNameMessage) }
            return
        }
        _uiState.update { it.copy(step = OnboardingStep.PICK_PROJECTS, validationError = null) }
    }

    fun advanceFromProjects(pickAtLeastOneMessage: String) {
        if (_uiState.value.selectedProjects.isEmpty()) {
            _uiState.update { it.copy(validationError = pickAtLeastOneMessage) }
            return
        }
        _uiState.update { it.copy(step = OnboardingStep.STARTER, validationError = null) }
    }

    fun completeOnboarding(defaultNames: Map<ProjectModuleType, String>, onDone: () -> Unit) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        val snapshot = _uiState.value

        viewModelScope.launch {
            val farm = Farm(
                name = snapshot.farmName.trim().ifBlank { "My Farm" },
                ownerName = snapshot.ownerName.trim().ifBlank { "Owner" },
                currency = snapshot.currency,
                defaultAreaUnit = snapshot.areaUnit,
                defaultWeightUnit = snapshot.weightUnit
            )
            farmRepository.saveFarm(farm)

            val today = LocalDate.now()
            snapshot.selectedProjects.forEach { type ->
                farmRepository.saveProject(
                    Project(
                        farmId = farm.id,
                        type = type,
                        name = defaultNames[type] ?: type.name,
                        startDate = today
                    )
                )
            }

            preferencesRepository.setUnitsAndCurrency(
                currencyCode = snapshot.currency,
                weightUnit = snapshot.weightUnit,
                areaUnit = snapshot.areaUnit,
                lengthUnit = if (snapshot.weightUnit == WeightUnit.LB) LengthUnit.IN else LengthUnit.CM,
                temperatureUnit = TemperatureUnit.CELSIUS
            )
            preferencesRepository.setLanguageTag(snapshot.languageTag)
            preferencesRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(isSaving = false) }
            onDone()
        }
    }

    fun loadDemoAndFinish(onDone: () -> Unit) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            demoSeedProvider.seedDemoData()
            preferencesRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(isSaving = false) }
            onDone()
        }
    }
}

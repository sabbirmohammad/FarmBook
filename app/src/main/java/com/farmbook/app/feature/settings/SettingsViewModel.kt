package com.farmbook.app.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farmbook.app.core.common.format.DigitStylePreference
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.locale.AppLanguageMode
import com.farmbook.app.core.common.locale.AppLocaleHelper
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.data.backup.FarmbookCrypto
import com.farmbook.app.data.worker.WorkScheduler
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.StandardCurve
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.PoultryRepository
import com.farmbook.app.domain.repository.ThemeMode
import com.farmbook.app.domain.repository.UserPreferences
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val farm: Farm? = null,
    val prefs: UserPreferences = UserPreferences(),
    val standardCurves: List<StandardCurve> = emptyList()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val farmRepository: FarmRepository,
    private val poultryRepository: PoultryRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    init {
        viewModelScope.launch { poultryRepository.ensureDefaultStandardCurves() }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        farmRepository.observePrimaryFarm(),
        preferencesRepository.preferences,
        poultryRepository.observeStandardCurves()
    ) { farm, prefs, curves ->
        SettingsUiState(isLoading = false, farm = farm, prefs = prefs, standardCurves = curves)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(isLoading = true)
    )

    fun saveFarmName(name: String, onDone: () -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val existing = uiState.value.farm ?: Farm(
            name = trimmed,
            ownerName = "",
            currency = DisplayCurrency.BDT.code
        )
        viewModelScope.launch {
            farmRepository.saveFarm(existing.copy(name = trimmed))
            onDone()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setHighSunMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHighSunMode(enabled) }
    }

    fun setLanguageMode(mode: AppLanguageMode) {
        viewModelScope.launch {
            preferencesRepository.setLanguageTag(mode.tag)
            AppLocaleHelper.applyLanguageMode(mode)
        }
    }

    fun setDigitStyle(style: DigitStylePreference) {
        viewModelScope.launch { preferencesRepository.setDigitStyle(style) }
    }

    fun selectDisplayCurrency(currency: DisplayCurrency, newRate: Double? = uiState.value.prefs.usdToBdtRate) {
        val updatedMillis = when {
            newRate == null -> uiState.value.prefs.usdRateUpdatedAtMillis
            newRate != uiState.value.prefs.usdToBdtRate -> System.currentTimeMillis()
            else -> uiState.value.prefs.usdRateUpdatedAtMillis ?: System.currentTimeMillis()
        }
        viewModelScope.launch {
            preferencesRepository.setDisplayCurrencyAndRate(
                currency = currency,
                usdToBdtRate = newRate,
                updatedAtMillis = updatedMillis
            )
        }
    }

    fun setUnits(
        weight: WeightUnit = uiState.value.prefs.weightUnit,
        area: AreaUnit = uiState.value.prefs.areaUnit,
        length: LengthUnit = uiState.value.prefs.lengthUnit,
        temp: TemperatureUnit = uiState.value.prefs.temperatureUnit
    ) {
        viewModelScope.launch {
            preferencesRepository.setUnitsAndCurrency(
                currencyCode = uiState.value.prefs.displayCurrency.code,
                weightUnit = weight,
                areaUnit = area,
                lengthUnit = length,
                temperatureUnit = temp
            )
        }
    }

    fun setLocalConversionSettings(
        eggUnit: EggUnit = uiState.value.prefs.eggUnit,
        feedUnit: FeedUnit = uiState.value.prefs.feedUnit,
        maundKg: Double = uiState.value.prefs.maundKg,
        bighaDecimals: Double = uiState.value.prefs.bighaDecimals,
        eggTrayCount: Int = uiState.value.prefs.eggTrayCount,
        feedBagKg: Double = uiState.value.prefs.feedBagKg
    ) {
        viewModelScope.launch {
            preferencesRepository.setLocalConversionSettings(
                eggUnit = eggUnit,
                feedUnit = feedUnit,
                maundKg = maundKg,
                bighaDecimals = bighaDecimals,
                eggTrayCount = eggTrayCount,
                feedBagKg = feedBagKg
            )
        }
    }

    fun setNotifications(enabled: Boolean, hour: Int = uiState.value.prefs.reminderHour) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(enabled, hour)
            WorkScheduler.syncReminderSchedule(context, enabled)
        }
    }

    fun setWeighIntervalDays(days: Int) {
        viewModelScope.launch { preferencesRepository.setWeighIntervalDays(days) }
    }

    fun saveAppLockPin(enabled: Boolean, rawPin: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            val hash = if (enabled && !rawPin.isNullOrBlank()) {
                FarmbookCrypto.hashPin(rawPin.trim())
            } else {
                uiState.value.prefs.appLockPinHash
            }
            val effectiveEnabled = enabled && !hash.isNullOrBlank()
            preferencesRepository.setAppLock(effectiveEnabled, hash)
            onDone()
        }
    }

    fun updateCurveTargetWeight(curve: StandardCurve, newWeightG: Double, onDone: () -> Unit) {
        if (newWeightG <= 0.0) return
        viewModelScope.launch {
            poultryRepository.saveStandardCurves(listOf(curve.copy(targetWeightG = newWeightG)))
            onDone()
        }
    }
}

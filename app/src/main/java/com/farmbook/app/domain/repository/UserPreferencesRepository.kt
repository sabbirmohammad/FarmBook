package com.farmbook.app.domain.repository

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import kotlinx.coroutines.flow.Flow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val highSunMode: Boolean = false,
    val dynamicColor: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val areaUnit: AreaUnit = AreaUnit.ACRE,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val currencyCode: String = "USD",
    val languageTag: String = "en",
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String? = null,
    val reminderWeighIntervalDays: Int = 14
)

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setHighSunMode(enabled: Boolean)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setUnitsAndCurrency(
        currencyCode: String,
        weightUnit: WeightUnit,
        areaUnit: AreaUnit,
        lengthUnit: LengthUnit,
        temperatureUnit: TemperatureUnit
    )
    suspend fun setLanguageTag(tag: String)
    suspend fun setAppLock(enabled: Boolean, pinHash: String?)
    suspend fun setWeighIntervalDays(days: Int)
}

interface DemoSeedProvider {
    suspend fun seedDemoData(): String?
}

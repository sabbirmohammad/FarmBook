package com.farmbook.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.domain.repository.ThemeMode
import com.farmbook.app.domain.repository.UserPreferences
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.farmBookDataStore: DataStore<Preferences> by preferencesDataStore(name = "farmbook_prefs")

@Singleton
class DataStoreUserPreferencesRepository @Inject constructor(@ApplicationContext private val context: Context) :
    UserPreferencesRepository {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_SUN = booleanPreferencesKey("high_sun")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val LENGTH_UNIT = stringPreferencesKey("length_unit")
        val AREA_UNIT = stringPreferencesKey("area_unit")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val CURRENCY = stringPreferencesKey("currency_code")
        val LANGUAGE = stringPreferencesKey("language_tag")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val WEIGH_INTERVAL = intPreferencesKey("weigh_interval_days")
    }

    override val preferences: Flow<UserPreferences> = context.farmBookDataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            highSunMode = prefs[Keys.HIGH_SUN] ?: false,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            weightUnit = prefs[Keys.WEIGHT_UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() }
                ?: WeightUnit.KG,
            lengthUnit = prefs[Keys.LENGTH_UNIT]?.let { runCatching { LengthUnit.valueOf(it) }.getOrNull() }
                ?: LengthUnit.CM,
            areaUnit = prefs[Keys.AREA_UNIT]?.let { runCatching { AreaUnit.valueOf(it) }.getOrNull() }
                ?: AreaUnit.ACRE,
            temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { runCatching { TemperatureUnit.valueOf(it) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            currencyCode = prefs[Keys.CURRENCY] ?: "USD",
            languageTag = prefs[Keys.LANGUAGE] ?: "en",
            appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
            appLockPinHash = prefs[Keys.PIN_HASH],
            reminderWeighIntervalDays = prefs[Keys.WEIGH_INTERVAL] ?: 14
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.farmBookDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.farmBookDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setHighSunMode(enabled: Boolean) {
        context.farmBookDataStore.edit { it[Keys.HIGH_SUN] = enabled }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        context.farmBookDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.farmBookDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    override suspend fun setUnitsAndCurrency(
        currencyCode: String,
        weightUnit: WeightUnit,
        areaUnit: AreaUnit,
        lengthUnit: LengthUnit,
        temperatureUnit: TemperatureUnit
    ) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.CURRENCY] = currencyCode
            prefs[Keys.WEIGHT_UNIT] = weightUnit.name
            prefs[Keys.AREA_UNIT] = areaUnit.name
            prefs[Keys.LENGTH_UNIT] = lengthUnit.name
            prefs[Keys.TEMP_UNIT] = temperatureUnit.name
        }
    }

    override suspend fun setLanguageTag(tag: String) {
        context.farmBookDataStore.edit { it[Keys.LANGUAGE] = tag }
    }

    override suspend fun setAppLock(enabled: Boolean, pinHash: String?) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK] = enabled
            if (pinHash != null) prefs[Keys.PIN_HASH] = pinHash else prefs.remove(Keys.PIN_HASH)
        }
    }

    override suspend fun setWeighIntervalDays(days: Int) {
        context.farmBookDataStore.edit { it[Keys.WEIGH_INTERVAL] = days.coerceIn(1, 180) }
    }
}

package com.farmbook.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.domain.repository.BackupPreferences
import com.farmbook.app.domain.repository.BackupSchedule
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
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val BACKUP_SCHEDULE = stringPreferencesKey("backup_schedule")
        val BACKUP_WIFI_ONLY = booleanPreferencesKey("backup_wifi_only")
        val BACKUP_INCLUDE_PHOTOS = booleanPreferencesKey("backup_include_photos")
        val BACKUP_PASSPHRASE = booleanPreferencesKey("backup_passphrase_enabled")
        val BACKUP_EMAIL = stringPreferencesKey("backup_account_email")
        val BACKUP_LAST_AT = longPreferencesKey("backup_last_at")
        val BACKUP_LAST_SIZE = longPreferencesKey("backup_last_size")
        val BACKUP_LAST_STATUS = stringPreferencesKey("backup_last_status")
        val BACKUP_FAILURES = intPreferencesKey("backup_failures")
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
            reminderWeighIntervalDays = prefs[Keys.WEIGH_INTERVAL] ?: 14,
            notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 19,
            backup = BackupPreferences(
                schedule = prefs[Keys.BACKUP_SCHEDULE]?.let {
                    runCatching { BackupSchedule.valueOf(it) }.getOrNull()
                } ?: BackupSchedule.OFF,
                wifiOnly = prefs[Keys.BACKUP_WIFI_ONLY] ?: true,
                includePhotos = prefs[Keys.BACKUP_INCLUDE_PHOTOS] ?: true,
                passphraseEnabled = prefs[Keys.BACKUP_PASSPHRASE] ?: false,
                accountEmail = prefs[Keys.BACKUP_EMAIL],
                lastBackupAtMillis = prefs[Keys.BACKUP_LAST_AT],
                lastBackupSizeBytes = prefs[Keys.BACKUP_LAST_SIZE],
                lastBackupStatus = prefs[Keys.BACKUP_LAST_STATUS],
                failureCount = prefs[Keys.BACKUP_FAILURES] ?: 0
            )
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

    override suspend fun setNotificationSettings(enabled: Boolean, reminderHour: Int) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.NOTIF_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = reminderHour.coerceIn(0, 23)
        }
    }

    override suspend fun updateBackupSettings(
        schedule: BackupSchedule,
        wifiOnly: Boolean,
        includePhotos: Boolean,
        passphraseEnabled: Boolean
    ) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.BACKUP_SCHEDULE] = schedule.name
            prefs[Keys.BACKUP_WIFI_ONLY] = wifiOnly
            prefs[Keys.BACKUP_INCLUDE_PHOTOS] = includePhotos
            prefs[Keys.BACKUP_PASSPHRASE] = passphraseEnabled
        }
    }

    override suspend fun setBackupAccountEmail(email: String?) {
        context.farmBookDataStore.edit { prefs ->
            if (email != null) prefs[Keys.BACKUP_EMAIL] = email else prefs.remove(Keys.BACKUP_EMAIL)
        }
    }

    override suspend fun recordBackupOutcome(atMillis: Long, sizeBytes: Long, status: String, resetFailures: Boolean) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.BACKUP_LAST_AT] = atMillis
            prefs[Keys.BACKUP_LAST_SIZE] = sizeBytes
            prefs[Keys.BACKUP_LAST_STATUS] = status
            if (resetFailures) prefs[Keys.BACKUP_FAILURES] = 0
        }
    }

    override suspend fun incrementBackupFailures() {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.BACKUP_FAILURES] = (prefs[Keys.BACKUP_FAILURES] ?: 0) + 1
        }
    }
}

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

enum class BackupSchedule {
    OFF,
    DAILY,
    WEEKLY
}

data class BackupPreferences(
    val schedule: BackupSchedule = BackupSchedule.OFF,
    val wifiOnly: Boolean = true,
    val includePhotos: Boolean = true,
    val passphraseEnabled: Boolean = false,
    val accountEmail: String? = null,
    val lastBackupAtMillis: Long? = null,
    val lastBackupSizeBytes: Long? = null,
    val lastBackupStatus: String? = null,
    val failureCount: Int = 0
)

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
    val reminderWeighIntervalDays: Int = 14,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 19,
    val backup: BackupPreferences = BackupPreferences()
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
    suspend fun setNotificationSettings(enabled: Boolean, reminderHour: Int)
    suspend fun updateBackupSettings(
        schedule: BackupSchedule,
        wifiOnly: Boolean,
        includePhotos: Boolean,
        passphraseEnabled: Boolean
    )
    suspend fun setBackupAccountEmail(email: String?)
    suspend fun recordBackupOutcome(atMillis: Long, sizeBytes: Long, status: String, resetFailures: Boolean)
    suspend fun incrementBackupFailures()
}

interface DemoSeedProvider {
    suspend fun seedDemoData(): String?
}

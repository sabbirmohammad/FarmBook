package com.farmbook.app.domain.repository

import com.farmbook.app.core.common.format.DigitStylePreference
import com.farmbook.app.core.common.format.DisplayCurrency
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.common.locale.AppLanguageMode
import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.LengthUnit
import com.farmbook.app.core.common.units.TemperatureUnit
import com.farmbook.app.core.common.units.UnitConversions
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.domain.model.AppUpdateInfo
import com.farmbook.app.domain.model.AppUpdatePreferences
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
    val areaUnit: AreaUnit = AreaUnit.DECIMAL,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val eggUnit: EggUnit = EggUnit.PIECE,
    val feedUnit: FeedUnit = FeedUnit.KG,
    val maundKg: Double = UnitConversions.DEFAULT_MAUND_KG,
    val bighaDecimals: Double = UnitConversions.DEFAULT_BIGHA_DECIMALS,
    val eggTrayCount: Int = UnitConversions.DEFAULT_EGG_TRAY_COUNT,
    val feedBagKg: Double = UnitConversions.DEFAULT_FEED_BAG_KG,
    val displayCurrency: DisplayCurrency = DisplayCurrency.BDT,
    val usdToBdtRate: Double? = null,
    val usdRateUpdatedAtMillis: Long? = null,
    val digitStyle: DigitStylePreference = DigitStylePreference.AUTO,
    val languageTag: String = AppLanguageMode.SYSTEM.tag,
    val currencyCode: String = displayCurrency.code,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String? = null,
    val reminderWeighIntervalDays: Int = 14,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 19,
    val backup: BackupPreferences = BackupPreferences(),
    val appUpdate: AppUpdatePreferences = AppUpdatePreferences()
) {
    val languageMode: AppLanguageMode
        get() = AppLanguageMode.fromTag(languageTag)

    fun toFormatConfig(isBangla: Boolean): FormatConfig = FormatConfig(
        isBangla = isBangla,
        useBengaliDigits = digitStyle.resolveBengaliDigits(isBangla),
        displayCurrency = displayCurrency,
        usdToBdtRate = usdToBdtRate,
        maundKg = maundKg,
        bighaDecimals = bighaDecimals,
        eggTrayCount = eggTrayCount,
        feedBagKg = feedBagKg
    )
}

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
    suspend fun setDisplayCurrencyAndRate(currency: DisplayCurrency, usdToBdtRate: Double?, updatedAtMillis: Long?)
    suspend fun setDigitStyle(style: DigitStylePreference)
    suspend fun setLocalConversionSettings(
        eggUnit: EggUnit,
        feedUnit: FeedUnit,
        maundKg: Double,
        bighaDecimals: Double,
        eggTrayCount: Int,
        feedBagKg: Double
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
    suspend fun updateAppUpdateSettings(autoCheckEnabled: Boolean, anyNetworkEnabled: Boolean)
    suspend fun recordAppUpdateState(
        checkedAtMillis: Long? = null,
        availableInfo: AppUpdateInfo? = null,
        clearAvailable: Boolean = false,
        dismissedVersionCode: Int? = null
    )
}

interface DemoSeedProvider {
    suspend fun seedDemoData(): String?
}

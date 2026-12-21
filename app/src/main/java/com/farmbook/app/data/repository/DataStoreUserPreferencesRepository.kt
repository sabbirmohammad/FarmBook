package com.farmbook.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.farmbook.app.core.common.format.DigitStylePreference
import com.farmbook.app.core.common.format.DisplayCurrency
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
        val EGG_UNIT = stringPreferencesKey("egg_unit")
        val FEED_UNIT = stringPreferencesKey("feed_unit")
        val MAUND_KG = doublePreferencesKey("maund_kg")
        val BIGHA_DECIMALS = doublePreferencesKey("bigha_decimals")
        val EGG_TRAY_COUNT = intPreferencesKey("egg_tray_count")
        val FEED_BAG_KG = doublePreferencesKey("feed_bag_kg")
        val DISPLAY_CURRENCY = stringPreferencesKey("display_currency")
        val USD_TO_BDT_RATE = doublePreferencesKey("usd_to_bdt_rate")
        val USD_RATE_UPDATED_AT = longPreferencesKey("usd_rate_updated_at")
        val DIGIT_STYLE = stringPreferencesKey("digit_style")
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
        val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check")
        val UPDATE_ANY_NETWORK = booleanPreferencesKey("update_any_network")
        val UPDATE_LAST_CHECK = longPreferencesKey("update_last_check")
        val UPDATE_DISMISSED_CODE = intPreferencesKey("update_dismissed_code")
        val UPDATE_AVAIL_CODE = intPreferencesKey("update_avail_code")
        val UPDATE_AVAIL_NAME = stringPreferencesKey("update_avail_name")
        val UPDATE_AVAIL_TAG = stringPreferencesKey("update_avail_tag")
        val UPDATE_AVAIL_URL = stringPreferencesKey("update_avail_url")
        val UPDATE_AVAIL_SHA = stringPreferencesKey("update_avail_sha")
        val UPDATE_AVAIL_SIZE = longPreferencesKey("update_avail_size")
        val UPDATE_AVAIL_CHANGELOG = stringPreferencesKey("update_avail_changelog")
        val UPDATE_AVAIL_PUBLISHED = stringPreferencesKey("update_avail_published")
    }

    override val preferences: Flow<UserPreferences> = context.farmBookDataStore.data.map { prefs ->
        val displayCurrency = prefs[Keys.DISPLAY_CURRENCY]?.let(DisplayCurrency::fromCode) ?: DisplayCurrency.BDT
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
                ?: AreaUnit.DECIMAL,
            temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { runCatching { TemperatureUnit.valueOf(it) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            eggUnit = prefs[Keys.EGG_UNIT]?.let { runCatching { EggUnit.valueOf(it) }.getOrNull() }
                ?: EggUnit.PIECE,
            feedUnit = prefs[Keys.FEED_UNIT]?.let { runCatching { FeedUnit.valueOf(it) }.getOrNull() }
                ?: FeedUnit.KG,
            maundKg = prefs[Keys.MAUND_KG]?.takeIf { it > 0.0 } ?: UnitConversions.DEFAULT_MAUND_KG,
            bighaDecimals = prefs[Keys.BIGHA_DECIMALS]?.takeIf { it > 0.0 } ?: UnitConversions.DEFAULT_BIGHA_DECIMALS,
            eggTrayCount = prefs[Keys.EGG_TRAY_COUNT]?.takeIf { it > 0 } ?: UnitConversions.DEFAULT_EGG_TRAY_COUNT,
            feedBagKg = prefs[Keys.FEED_BAG_KG]?.takeIf { it > 0.0 } ?: UnitConversions.DEFAULT_FEED_BAG_KG,
            displayCurrency = displayCurrency,
            usdToBdtRate = prefs[Keys.USD_TO_BDT_RATE]?.takeIf { it > 0.0 },
            usdRateUpdatedAtMillis = prefs[Keys.USD_RATE_UPDATED_AT],
            digitStyle = prefs[Keys.DIGIT_STYLE]?.let {
                runCatching { DigitStylePreference.valueOf(it) }.getOrNull()
            } ?: DigitStylePreference.AUTO,
            languageTag = prefs[Keys.LANGUAGE] ?: AppLanguageMode.SYSTEM.tag,
            currencyCode = displayCurrency.code,
            appLockEnabled = prefs[Keys.APP_LOCK] ?: false,
            appLockPinHash = prefs[Keys.PIN_HASH],
            reminderWeighIntervalDays = prefs[Keys.WEIGH_INTERVAL] ?: 14,
            notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 19,
            backup = readBackupPrefs(prefs),
            appUpdate = readAppUpdatePrefs(prefs)
        )
    }

    private fun readAppUpdatePrefs(prefs: Preferences): AppUpdatePreferences {
        val availCode = prefs[Keys.UPDATE_AVAIL_CODE] ?: 0
        val availName = prefs[Keys.UPDATE_AVAIL_NAME]
        val availUrl = prefs[Keys.UPDATE_AVAIL_URL]
        val cached = if (availCode > 0 && !availName.isNullOrBlank() && !availUrl.isNullOrBlank()) {
            AppUpdateInfo(
                versionCode = availCode,
                versionName = availName,
                tagName = prefs[Keys.UPDATE_AVAIL_TAG] ?: "v$availName",
                apkUrl = availUrl,
                sha256 = prefs[Keys.UPDATE_AVAIL_SHA],
                sizeBytes = prefs[Keys.UPDATE_AVAIL_SIZE],
                changelog = prefs[Keys.UPDATE_AVAIL_CHANGELOG].orEmpty(),
                publishedAt = prefs[Keys.UPDATE_AVAIL_PUBLISHED]
            )
        } else {
            null
        }
        return AppUpdatePreferences(
            autoCheckEnabled = prefs[Keys.UPDATE_AUTO_CHECK] ?: true,
            anyNetworkEnabled = prefs[Keys.UPDATE_ANY_NETWORK] ?: true,
            lastCheckAtMillis = prefs[Keys.UPDATE_LAST_CHECK],
            dismissedVersionCode = prefs[Keys.UPDATE_DISMISSED_CODE] ?: 0,
            cachedAvailable = cached
        )
    }

    private fun readBackupPrefs(prefs: Preferences) = BackupPreferences(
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
            prefs[Keys.DISPLAY_CURRENCY] = DisplayCurrency.fromCode(currencyCode).code
            prefs[Keys.WEIGHT_UNIT] = weightUnit.name
            prefs[Keys.AREA_UNIT] = areaUnit.name
            prefs[Keys.LENGTH_UNIT] = lengthUnit.name
            prefs[Keys.TEMP_UNIT] = temperatureUnit.name
        }
    }

    override suspend fun setDisplayCurrencyAndRate(
        currency: DisplayCurrency,
        usdToBdtRate: Double?,
        updatedAtMillis: Long?
    ) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_CURRENCY] = currency.code
            if (usdToBdtRate != null && usdToBdtRate > 0.0) {
                prefs[Keys.USD_TO_BDT_RATE] = usdToBdtRate
            } else {
                prefs.remove(Keys.USD_TO_BDT_RATE)
            }
            if (updatedAtMillis != null) {
                prefs[Keys.USD_RATE_UPDATED_AT] = updatedAtMillis
            } else {
                prefs.remove(Keys.USD_RATE_UPDATED_AT)
            }
        }
    }

    override suspend fun setDigitStyle(style: DigitStylePreference) {
        context.farmBookDataStore.edit { it[Keys.DIGIT_STYLE] = style.name }
    }

    override suspend fun setLocalConversionSettings(
        eggUnit: EggUnit,
        feedUnit: FeedUnit,
        maundKg: Double,
        bighaDecimals: Double,
        eggTrayCount: Int,
        feedBagKg: Double
    ) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.EGG_UNIT] = eggUnit.name
            prefs[Keys.FEED_UNIT] = feedUnit.name
            if (maundKg > 0.0) prefs[Keys.MAUND_KG] = maundKg
            if (bighaDecimals > 0.0) prefs[Keys.BIGHA_DECIMALS] = bighaDecimals
            if (eggTrayCount > 0) prefs[Keys.EGG_TRAY_COUNT] = eggTrayCount
            if (feedBagKg > 0.0) prefs[Keys.FEED_BAG_KG] = feedBagKg
        }
    }

    override suspend fun setLanguageTag(tag: String) {
        context.farmBookDataStore.edit { it[Keys.LANGUAGE] = AppLanguageMode.fromTag(tag).tag }
    }

    override suspend fun setAppLock(enabled: Boolean, pinHash: String?) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.APP_LOCK] = enabled
            if (pinHash == null) prefs.remove(Keys.PIN_HASH) else prefs[Keys.PIN_HASH] = pinHash
        }
    }

    override suspend fun setWeighIntervalDays(days: Int) {
        context.farmBookDataStore.edit { it[Keys.WEIGH_INTERVAL] = days }
    }

    override suspend fun setNotificationSettings(enabled: Boolean, reminderHour: Int) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.NOTIF_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = reminderHour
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
            if (email.isNullOrBlank()) prefs.remove(Keys.BACKUP_EMAIL) else prefs[Keys.BACKUP_EMAIL] = email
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

    override suspend fun updateAppUpdateSettings(autoCheckEnabled: Boolean, anyNetworkEnabled: Boolean) {
        context.farmBookDataStore.edit { prefs ->
            prefs[Keys.UPDATE_AUTO_CHECK] = autoCheckEnabled
            prefs[Keys.UPDATE_ANY_NETWORK] = anyNetworkEnabled
        }
    }

    override suspend fun recordAppUpdateState(
        checkedAtMillis: Long?,
        availableInfo: AppUpdateInfo?,
        clearAvailable: Boolean,
        dismissedVersionCode: Int?
    ) {
        context.farmBookDataStore.edit { prefs ->
            if (checkedAtMillis != null) prefs[Keys.UPDATE_LAST_CHECK] = checkedAtMillis
            if (dismissedVersionCode != null) prefs[Keys.UPDATE_DISMISSED_CODE] = dismissedVersionCode
            if (clearAvailable) {
                prefs.remove(Keys.UPDATE_AVAIL_CODE)
                prefs.remove(Keys.UPDATE_AVAIL_NAME)
                prefs.remove(Keys.UPDATE_AVAIL_TAG)
                prefs.remove(Keys.UPDATE_AVAIL_URL)
                prefs.remove(Keys.UPDATE_AVAIL_SHA)
                prefs.remove(Keys.UPDATE_AVAIL_SIZE)
                prefs.remove(Keys.UPDATE_AVAIL_CHANGELOG)
                prefs.remove(Keys.UPDATE_AVAIL_PUBLISHED)
            } else if (availableInfo != null) {
                prefs[Keys.UPDATE_AVAIL_CODE] = availableInfo.versionCode
                prefs[Keys.UPDATE_AVAIL_NAME] = availableInfo.versionName
                prefs[Keys.UPDATE_AVAIL_TAG] = availableInfo.tagName
                prefs[Keys.UPDATE_AVAIL_URL] = availableInfo.apkUrl
                availableInfo.sha256?.let { prefs[Keys.UPDATE_AVAIL_SHA] = it } ?: prefs.remove(Keys.UPDATE_AVAIL_SHA)
                availableInfo.sizeBytes?.let { prefs[Keys.UPDATE_AVAIL_SIZE] = it }
                    ?: prefs.remove(Keys.UPDATE_AVAIL_SIZE)
                prefs[Keys.UPDATE_AVAIL_CHANGELOG] = availableInfo.changelog
                availableInfo.publishedAt?.let { prefs[Keys.UPDATE_AVAIL_PUBLISHED] = it }
                    ?: prefs.remove(Keys.UPDATE_AVAIL_PUBLISHED)
            }
        }
    }
}

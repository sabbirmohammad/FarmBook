package com.farmbook.app.core.common.locale

import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * In-app language selection persisted in preferences and applied via AppCompatDelegate.
 */
enum class AppLanguageMode(val tag: String) {
    SYSTEM("system"),
    BANGLA("bn"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguageMode = when (tag?.lowercase(Locale.US)) {
            "bn", "bn-bd" -> BANGLA
            "en", "en-us", "en-gb" -> ENGLISH
            else -> SYSTEM
        }
    }
}

/**
 * Bridges Compose/Settings language choices to AppCompat per-app locales without restarts.
 */
object AppLocaleHelper {
    fun applyLanguageMode(mode: AppLanguageMode) {
        val target = when (mode) {
            AppLanguageMode.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
            AppLanguageMode.BANGLA -> LocaleListCompat.forLanguageTags("bn")
            AppLanguageMode.ENGLISH -> LocaleListCompat.forLanguageTags("en")
        }
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.toLanguageTags() != target.toLanguageTags()) {
            AppCompatDelegate.setApplicationLocales(target)
        }
    }

    fun isBanglaConfiguration(config: Configuration): Boolean {
        val locale = if (config.locales.isEmpty) Locale.getDefault() else config.locales[0]
        return locale.language.equals("bn", ignoreCase = true)
    }
}

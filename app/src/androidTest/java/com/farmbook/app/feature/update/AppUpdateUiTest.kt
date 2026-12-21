package com.farmbook.app.feature.update

import android.app.NotificationManager
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.data.worker.FarmNotificationHelper
import com.farmbook.app.domain.model.AppUpdateInfo
import com.farmbook.app.domain.model.AppUpdatePreferences
import java.util.Locale
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AppUpdateUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun updateSettingsCardDisplaysAnyNetworkModeInBanglaAndCreatesChannel() {
        var actionTapped = false
        var anyNetToggled = false
        val info = AppUpdateInfo(
            versionCode = 102,
            versionName = "0.1.2",
            tagName = "v0.1.2",
            apkUrl = "https://github.com/sabbirmohammad/FarmBook/releases/download/v0.1.2/FarmBook-v0.1.2.apk",
            sha256 = "abc",
            sizeBytes = 5_100_000L,
            changelog = "Improved auto-update",
            publishedAt = null
        )
        val uiState = AppUpdateUiState(
            installedVersionCode = 101,
            installedVersionName = "0.1.1",
            prefs = AppUpdatePreferences(autoCheckEnabled = true, anyNetworkEnabled = true),
            availableUpdate = info
        )

        composeRule.setContent {
            val baseCtx = LocalContext.current
            val baseCfg = LocalConfiguration.current
            val bnCfg = remember { Configuration(baseCfg).apply { setLocale(Locale.forLanguageTag("bn")) } }
            val bnCtx = remember { baseCtx.createConfigurationContext(bnCfg) }
            val cfg = FormatConfig(isBangla = true, useBengaliDigits = true)

            CompositionLocalProvider(
                LocalContext provides bnCtx,
                LocalConfiguration provides bnCfg,
                LocalResources provides bnCtx.resources
            ) {
                FarmBookTheme(isBangla = true, formatConfig = cfg) {
                    AppUpdateSettingsCard(
                        state = uiState,
                        cfg = cfg,
                        onToggleAutoCheck = {},
                        onToggleAnyNetwork = { anyNetToggled = true },
                        onActionClick = { actionTapped = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("অ্যাপ আপডেট").assertIsDisplayed()
        composeRule.onNodeWithText("নতুন আপডেট আছে: v0.1.2").assertIsDisplayed()
        composeRule.onNode(hasText("যেকোনো নেটওয়ার্কে ডাউনলোড", substring = true)).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("আপডেট v0.1.2 দেখুন").assertIsDisplayed().performClick()

        assertTrue(anyNetToggled)
        assertTrue(actionTapped)

        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        FarmNotificationHelper.ensureChannels(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        assertNotNull(nm?.getNotificationChannel(FarmNotificationHelper.CHANNEL_UPDATES))
    }
}

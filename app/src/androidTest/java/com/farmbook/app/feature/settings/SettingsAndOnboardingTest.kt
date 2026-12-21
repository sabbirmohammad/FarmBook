package com.farmbook.app.feature.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.farmbook.app.MainActivity
import com.farmbook.app.core.common.locale.AppLanguageMode
import com.farmbook.app.core.common.locale.AppLocaleHelper
import org.junit.After
import org.junit.Rule
import org.junit.Test

class SettingsAndOnboardingTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun restoreDefaultLocale() {
        composeRule.runOnUiThread {
            AppLocaleHelper.applyLanguageMode(AppLanguageMode.SYSTEM)
        }
    }

    @Test
    fun switchLanguageLiveAndConfigureUsdExchangeRateAndLocalUnitWithBengaliDigits() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("বাংলা")).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasText("Your projects")).fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodes(hasText("বাংলা")).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("English").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Start FarmBook").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("More")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("More").performClick()
        composeRule.onNodeWithText("Settings").performClick()

        // Switch Display Currency to US Dollar -> triggers FxRateSheet, type Bengali digits "১২০"
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("Display currency"))
        composeRule.onNodeWithText("Display currency").performClick()
        composeRule.onNodeWithText("US Dollar ($)").performClick()
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))
            .onLast()
            .performTextReplacement("১২০")
        composeRule.onNodeWithText("Save rate").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Rate: ৳120", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Rate: ৳120", substring = true)).assertIsDisplayed()

        // Edit 1 maund weight with Bengali digits "৪২"
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("1 maund weight (kg)"))
        composeRule.onNodeWithText("1 maund weight (kg)").performClick()
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))
            .onLast()
            .performTextReplacement("৪২")
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("42").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("42").onLast().assertIsDisplayed()

        // Switch app language live to Bangla -> verify Settings title turns into "সেটিংস"
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("App language"))
        composeRule.onNodeWithText("App language").performClick()
        composeRule.onNodeWithText("বাংলা").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("সেটিংস")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("সেটিংস").assertIsDisplayed()

        // Switch to Today tab first, then simulate Activity restart (recreate) and verify Bangla + USD rate persist
        composeRule.onNodeWithContentDescription("পিছনে যান").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("আজ")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("আজ").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("সেটিংস")).fetchSemanticsNodes().isEmpty()
        }
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("আরও")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("আরও").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("সেটিংস")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("সেটিংস").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("হার: ৳১২০", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("হার: ৳১২০", substring = true)).assertIsDisplayed()

        // Verify App Updates section renders in Bangla inside Settings (online check may show available release CTA)
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("অ্যাপ আপডেট"))
        composeRule.onNodeWithText("অ্যাপ আপডেট").assertIsDisplayed()
        val updateActionMatcher = hasText("আপডেট যাচাই করুন") or
            hasText("আপডেট যাচাই করা হচ্ছে") or
            hasText("দেখুন", substring = true)
        composeRule.onNodeWithTag("settings_list").performScrollToNode(updateActionMatcher)
        composeRule.onNode(updateActionMatcher).assertIsDisplayed()

        // Restore defaults cleanly for subsequent tests
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("প্রদর্শিত মুদ্রা"))
        composeRule.onNodeWithText("প্রদর্শিত মুদ্রা").performClick()
        composeRule.onNodeWithText("বাংলাদেশি টাকা (৳)").performClick()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasText("অ্যাপের ভাষা"))
        composeRule.onNodeWithText("অ্যাপের ভাষা").performClick()
        composeRule.onNodeWithText("English").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Settings")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
    }
}

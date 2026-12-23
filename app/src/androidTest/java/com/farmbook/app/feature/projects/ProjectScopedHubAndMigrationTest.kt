package com.farmbook.app.feature.projects

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.farmbook.app.MainActivity
import org.junit.Rule
import org.junit.Test

class ProjectScopedHubAndMigrationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun ensureOnboardedEnglish() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("English").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("বাংলা").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("English").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("English").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Start FarmBook").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun settingsAndMoneyAreFreeOfUniversalStockRoutinesAndBreedCurves() {
        ensureOnboardedEnglish()

        // Money tab only shows financial tabs (no universal Inventory tab)
        composeRule.onNodeWithText("Money").performClick()
        composeRule.onAllNodesWithText("Ledger").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Stock").assertCountEquals(0)

        // More screen does not expose universal Inventory or standalone Routines
        composeRule.onNodeWithText("More").performClick()
        composeRule.onAllNodesWithText("Inventory").assertCountEquals(0)
        composeRule.onAllNodesWithText("Care & vaccines").assertCountEquals(0)

        // Settings no longer contains universal breed standard curves section
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Currency & units").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Editable breed standard curves").assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
    }

    @Test
    fun cowProjectHubHostsScopedStockRoutinesAndTargetWeights() {
        ensureOnboardedEnglish()

        composeRule.onNodeWithText("Projects").performClick()
        composeRule.onAllNodesWithText("Cow farm").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Herd").fetchSemanticsNodes().isNotEmpty()
        }

        // Project-scoped Stock tab allows adding project-specific stock
        composeRule.onNodeWithText("Stock").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Add inventory item").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Add inventory item").onFirst().performClick()
        composeRule.onNodeWithText("Item name").performTextInput("Napier Silage")
        composeRule.onNodeWithText("Save entry").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Napier Silage").fetchSemanticsNodes().isNotEmpty()
        }

        // Project-scoped Care & Vaccines tab lives inside the Project Hub
        composeRule.onNodeWithText("Care & Vaccines").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Add routine").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Add routine").onFirst().assertIsDisplayed()

        // Project-scoped Insights tab contains Cow target weight editor
        composeRule.onNodeWithText("Insights").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Herd age & breed target weights").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Herd age & breed target weights").assertIsDisplayed()
    }
}

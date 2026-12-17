package com.farmbook.app.feature.fish

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.farmbook.app.MainActivity
import org.junit.Rule
import org.junit.Test

class Phase8FishJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun journeyM3AddPondStockCycleAndLowDoCreatesAlertAndTask() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Get started").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText("Get started").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Get started").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Start FarmBook").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Projects").performClick()
        if (composeRule.onAllNodesWithText("Fish pond").fetchSemanticsNodes().isEmpty() &&
            composeRule.onAllNodesWithText("North Pond").fetchSemanticsNodes().isEmpty()
        ) {
            composeRule.onNodeWithText("New project").performClick()
            composeRule.onAllNodesWithText("Project name").onLast().performTextInput("North Pond")
            composeRule.onAllNodesWithText("Fish pond").onLast().performClick()
            composeRule.onAllNodesWithText("Create project").onLast().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("North Pond").fetchSemanticsNodes().isNotEmpty()
            }
        }
        val projLabel = if (composeRule.onAllNodesWithText("North Pond").fetchSemanticsNodes().isNotEmpty()) {
            "North Pond"
        } else {
            "Fish pond"
        }
        composeRule.onAllNodesWithText(projLabel).onFirst().performClick()
        composeRule.onAllNodesWithText("Ponds").onFirst().assertIsDisplayed()

        // Add a pond and stock a new cycle
        composeRule.onAllNodesWithText("Add pond").onFirst().performClick()
        composeRule.onAllNodesWithText("Pond name").onLast().performTextInput("Pond-A")
        composeRule.onAllNodesWithText("Add pond").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Pond-A").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodesWithText("New cycle").onFirst().performClick()
        composeRule.onAllNodesWithText("New cycle").onLast().performClick()

        // Log low DO water reading (3.2 mg/L) inside Pond Detail
        composeRule.onAllNodesWithText("Pond-A").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Add water test").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Add water test").onFirst().performClick()
        composeRule.onAllNodesWithText("Dissolved O₂ (mg/L)").onLast().performTextReplacement("3.2")
        composeRule.onAllNodesWithText("pH").onLast().performTextReplacement("7.5")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Water quality out of safe range").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Water quality out of safe range").assertIsDisplayed()

        // Verify urgent Task appears on Today screen
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.onNodeWithText("Today").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Check aeration & water exchange · Pond-A")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("Check aeration & water exchange · Pond-A").assertIsDisplayed()
    }
}

package com.farmbook.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingCreatesFarmAndProjectsAndBottomNavWorks() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Get started").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText("Get started").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Get started").performClick()
            composeRule.onNodeWithText("Set up your farm").assertIsDisplayed()
            composeRule.onNodeWithText("Continue").performClick()

            composeRule.onNodeWithText("Pick your projects").assertIsDisplayed()
            composeRule.onNodeWithText("Continue").performClick()

            composeRule.onNodeWithText("Start FarmBook").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Offline · all saved on this phone").assertIsDisplayed()

        // Navigate across bottom bar tabs and open Cow Project Hub
        composeRule.onNodeWithText("Projects").performClick()
        composeRule.onAllNodesWithText("Cow farm").onFirst().performClick()
        composeRule.onAllNodesWithText("Herd").onFirst().assertIsDisplayed()

        // Context-aware Quick Add inside Cow Hub shows Cow actions and saves an expense
        composeRule.onNodeWithContentDescription("Quick add").performClick()
        composeRule.onNodeWithText("Record weight").assertIsDisplayed()
        composeRule.onNodeWithText("Add expense").performClick()
        composeRule.onNodeWithText("Amount").performTextInput("25")
        composeRule.onNodeWithText("Save entry").performClick()

        // Back from Cow Hub to Projects, then Money & More tabs
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.onNodeWithText("Money").performClick()
        composeRule.onAllNodesWithText("Feed").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("More").performClick()
        composeRule.onAllNodesWithText("More").onFirst().assertIsDisplayed()
    }
}

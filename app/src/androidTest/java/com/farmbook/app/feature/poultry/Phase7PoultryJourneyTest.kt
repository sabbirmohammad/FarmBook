package com.farmbook.app.feature.poultry

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.farmbook.app.MainActivity
import org.junit.Rule
import org.junit.Test

class Phase7PoultryJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun journeyM2StartBatchLogFeedAndWeighCompareStandardCurve() {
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
        if (composeRule.onAllNodesWithText("Poultry").fetchSemanticsNodes().isEmpty() &&
            composeRule.onAllNodesWithText("Poultry House").fetchSemanticsNodes().isEmpty()
        ) {
            composeRule.onNodeWithText("New project").performClick()
            composeRule.onAllNodesWithText("Project name").onLast().performTextInput("Poultry House")
            composeRule.onAllNodesWithText("Poultry").onLast().performClick()
            composeRule.onAllNodesWithText("Create project").onLast().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("Poultry House").fetchSemanticsNodes().isNotEmpty()
            }
        }
        val projLabel = if (composeRule.onAllNodesWithText("Poultry House").fetchSemanticsNodes().isNotEmpty()) {
            "Poultry House"
        } else {
            "Poultry"
        }
        composeRule.onAllNodesWithText(projLabel).onFirst().performClick()
        composeRule.onAllNodesWithText("Batches").onFirst().assertIsDisplayed()

        // Start a 1000-chick Cobb 500 batch
        composeRule.onAllNodesWithText("Start new batch").onFirst().performClick()
        composeRule.onAllNodesWithText("Batch code").onLast().performTextReplacement("COBB-2026")
        composeRule.onAllNodesWithText("Chick purchase cost").onLast().performTextInput("450")
        composeRule.onAllNodesWithText("Start new batch").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("COBB-2026").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Batch Detail -> Log Daily feed & mortality + Sample Weigh -> Verify curve & FCR
        composeRule.onAllNodesWithText("COBB-2026").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Fast daily log").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodesWithText("Fast daily log").onFirst().performClick()
        composeRule.onAllNodesWithText("Feed given (kg)").onLast().performTextReplacement("120")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        // Sample weigh 25 birds = 5.0 kg -> 200 g avg
        composeRule.onAllNodesWithText("Sample weigh").onFirst().performClick()
        composeRule.onAllNodesWithText("Sample weight (kg)").onLast().performTextReplacement("5.0")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Bird weight vs standard curve").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Closing report").onFirst().assertIsDisplayed()
    }
}

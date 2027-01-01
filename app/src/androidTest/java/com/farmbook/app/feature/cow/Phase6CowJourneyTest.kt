package com.farmbook.app.feature.cow

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.farmbook.app.MainActivity
import org.junit.Rule
import org.junit.Test

class Phase6CowJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun journeyM1AddCowsWeighByTapeAndScaleAndInspectGrowth() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("বাংলা").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText("বাংলা").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("English").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("Start FarmBook").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Your projects").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Projects").performClick()
        composeRule.onAllNodesWithText("Cow farm").onFirst().performClick()
        composeRule.onAllNodesWithText("Herd").onFirst().assertIsDisplayed()

        // Add 3 cows
        addCow(tag = "C-201", name = "Rani")
        addCow(tag = "C-202", name = "Tara")
        addCow(tag = "C-203", name = "Moti")

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("C-201 · Rani").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Never weighed").onFirst().assertIsDisplayed()

        // Open Animal Detail for C-201
        composeRule.onNodeWithText("C-201 · Rani").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Record weight").fetchSemanticsNodes().isNotEmpty()
        }

        // Weigh #1 via 3-step guided Tape wizard
        composeRule.onAllNodesWithText("Record weight").onFirst().performClick()
        composeRule.onAllNodesWithText("Tape").onLast().performClick()
        composeRule.onAllNodesWithText("Step 1 of 3 · Heart girth").onLast().assertIsDisplayed()
        composeRule.onAllNodesWithText("Next").onLast().performClick()
        composeRule.onAllNodesWithText("Step 2 of 3 · Body length").onLast().assertIsDisplayed()
        composeRule.onAllNodesWithText("Next").onLast().performClick()
        composeRule.onAllNodesWithText("Estimate ±5–10%").onLast().assertIsDisplayed()
        composeRule.onAllNodesWithText("Save estimate").onLast().performClick()

        // Weigh #2 via Scale Type-instead (+~6 kg so Delta pill appears without big-change alert)
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Weight curve vs target band").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Record weight").onFirst().performClick()
        composeRule.onAllNodesWithText("Type instead").onLast().performClick()
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))
            .onLast()
            .performTextReplacement("305")
        composeRule.onAllNodesWithText("Apply").onLast().performClick()
        composeRule.onAllNodesWithText("Save weight").onLast().performClick()

        // Verify Compare two records, updated Scale weight, and Weight history render
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Compare two records").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("305.0 kg").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("animal_detail_list").performScrollToNode(hasText("Weight history"))
        composeRule.onAllNodesWithText("Weight history").onFirst().assertIsDisplayed()

        // Back to Cow Hub and smoke check consolidated 5 tabs & sub-tabs
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("C-201 · Rani").fetchSemanticsNodes().isNotEmpty()
        }
        listOf(
            "Milk & Feed",
            "Feed",
            "Care & Vaccines",
            "Health",
            "Breeding",
            "Stock",
            "Money & Insights",
            "Insights"
        ).forEach { tab ->
            composeRule.onAllNodesWithText(tab).onFirst().performClick()
        }
    }

    private fun addCow(tag: String, name: String) {
        composeRule.onAllNodesWithText("Add animal").onFirst().performClick()
        composeRule.onAllNodesWithText("Ear tag / ID").onLast().performTextInput(tag)
        composeRule.onAllNodesWithText("Name (optional)").onLast().performTextInput(name)
        composeRule.onAllNodesWithText("Add animal").onLast().performClick()
    }
}

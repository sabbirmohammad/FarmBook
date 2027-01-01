package com.farmbook.app.feature.crop

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.farmbook.app.MainActivity
import org.junit.Rule
import org.junit.Test

class Phase9CropJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun journeyM4AddPlotCycleActivitiesAndHarvestShowsBcRatio() {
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
        if (composeRule.onAllNodesWithText("Crop land").fetchSemanticsNodes().isEmpty() &&
            composeRule.onAllNodesWithText("West Field").fetchSemanticsNodes().isEmpty()
        ) {
            composeRule.onNodeWithText("New project").performClick()
            composeRule.onAllNodesWithText("Project name").onLast().performTextInput("West Field")
            composeRule.onAllNodesWithText("Crop land").onLast().performClick()
            composeRule.onAllNodesWithText("Create project").onLast().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("West Field").fetchSemanticsNodes().isNotEmpty()
            }
        }
        val projLabel = if (composeRule.onAllNodesWithText("West Field").fetchSemanticsNodes().isNotEmpty()) {
            "West Field"
        } else {
            "Crop land"
        }
        composeRule.onAllNodesWithText(projLabel).onFirst().performClick()
        composeRule.onAllNodesWithText("Plots").onFirst().assertIsDisplayed()

        // Add plot
        composeRule.onAllNodesWithText("Add plot").onFirst().performClick()
        composeRule.onAllNodesWithText("Plot name").onLast().performTextInput("Plot A")
        composeRule.onAllNodesWithText("Add plot").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Plot A").fetchSemanticsNodes().isNotEmpty()
        }

        // Start crop cycle (sowing)
        composeRule.onAllNodesWithText("New crop cycle").onFirst().performClick()
        composeRule.onAllNodesWithText("Crop").onLast().performTextInput("Rice")
        composeRule.onAllNodesWithText("Seed qty (kg)").onLast().performTextInput("20")
        composeRule.onAllNodesWithText("Seed cost").onLast().performTextInput("40")
        composeRule.onAllNodesWithText("New crop cycle").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Germination").fetchSemanticsNodes().isNotEmpty()
        }

        // Work & Harvest tab: Activities (default sub-tab) -> Irrigation + Fertilizer
        composeRule.onNodeWithText("Work & Harvest").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Log activity").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Log activity").onFirst().performClick()
        composeRule.onAllNodesWithText("Product / method").onLast().performTextInput("Pump irrigation")
        composeRule.onAllNodesWithText("Cost").onLast().performTextInput("30")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Irrigation · Pump irrigation").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodesWithText("Log activity").onFirst().performClick()
        composeRule.onAllNodesWithText("Fertilizer").onLast().performScrollTo().performClick()
        composeRule.onAllNodesWithText("Product / method").onLast().performTextInput("Urea")
        composeRule.onAllNodesWithText("Quantity").onLast().performTextInput("50")
        composeRule.onAllNodesWithText("N %").onLast().performTextInput("46")
        composeRule.onAllNodesWithText("Cost").onLast().performTextInput("30")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("N 23.0 kg · P 0.0 kg · K 0.0 kg").fetchSemanticsNodes().isNotEmpty()
        }

        // Harvest sub-pill -> verify B:C ratio result card (cost 40+30+30=100, revenue=1000*0.45=450 -> B:C 4.50)
        composeRule.onAllNodesWithText("Harvest").onFirst().performClick()
        composeRule.onAllNodesWithText("Record harvest").onFirst().performClick()
        composeRule.onAllNodesWithText("Harvest weight (kg)").onLast().performTextInput("1000")
        composeRule.onAllNodesWithText("Sold qty (kg)").onLast().performTextInput("1000")
        composeRule.onAllNodesWithText("Price per kg").onLast().performTextInput("0.45")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("4.50").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("B:C ratio").assertIsDisplayed()
        composeRule.onNodeWithText("4.50").assertIsDisplayed()
    }
}

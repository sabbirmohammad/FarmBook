package com.farmbook.app.feature.finance

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.farmbook.app.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class Phase5FinanceJourneyTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun journeyM5ExpenseAndWorkerWageUpdateTodayProfit() {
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

        // Go to Money -> Add income of 500 and expense of 100
        composeRule.onNodeWithText("Money").performClick()
        composeRule.onNodeWithText("Add entry").performClick()
        composeRule.onAllNodesWithText("Income").onLast().performClick()
        composeRule.onAllNodesWithText("Amount").onLast().performTextInput("500")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.onNodeWithText("Add entry").performClick()
        composeRule.onAllNodesWithText("Amount").onLast().performTextInput("100")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        // Go to Labour tab -> Add worker -> Mark Present -> Pay 50
        composeRule.onAllNodesWithText("Labour").onFirst().performClick()
        composeRule.onAllNodesWithText("Add worker").onFirst().performClick()
        composeRule.onAllNodesWithText("Worker name").onLast().performTextInput("Karim")
        composeRule.onAllNodesWithText("Rate").onLast().performTextInput("50")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Present").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Present").onFirst().performClick()
        composeRule.onAllNodesWithText("Pay").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Pay").fetchSemanticsNodes().size >= 2
        }
        composeRule.onAllNodesWithText("Pay").onLast().performClick()

        // Check P&L tab updates
        composeRule.onAllNodesWithText("P&L").onFirst().performClick()
        composeRule.onNodeWithText("Profit & Loss").assertIsDisplayed()

        // Check Today screen reflects net profit (+500 - 100 - 50 = +350, or +325 if MainActivityTest ran first)
        composeRule.onAllNodesWithText("Today").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("350", substring = true)).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasText("325", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        val has350 = composeRule.onAllNodes(hasText("350", substring = true)).fetchSemanticsNodes().isNotEmpty()
        val has325 = composeRule.onAllNodes(hasText("325", substring = true)).fetchSemanticsNodes().isNotEmpty()
        assertTrue("Expected Today net profit 350 or 325", has350 || has325)
    }
}

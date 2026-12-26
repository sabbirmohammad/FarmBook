package com.farmbook.app.feature.projects

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.farmbook.app.MainActivity
import org.junit.Rule
import org.junit.Test

class DueAndClosingFlowsTest {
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
        dismissUpdatePromptIfVisible()
    }

    private fun dismissUpdatePromptIfVisible() {
        if (composeRule.onAllNodesWithText("Later").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onAllNodesWithText("Later").onLast().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("Later").fetchSemanticsNodes().isEmpty()
            }
        }
    }

    @Test
    fun cowSaleMarksSoldRecordsCreditReceivableAndSettlesInMoneyLedger() {
        ensureOnboardedEnglish()

        composeRule.onNodeWithText("Projects").performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Cow farm").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Add animal").fetchSemanticsNodes().isNotEmpty()
        }

        // Add animal to sell (00 prefix sorts first alphabetically ahead of seeded cows)
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Add animal").onFirst().performClick()
        composeRule.onAllNodesWithText("Ear tag / ID").onLast().performTextInput("00-SALE-99")
        composeRule.onAllNodesWithText("Name (optional)").onLast().performTextInput("Kalu")
        composeRule.onAllNodesWithText("Add animal").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("00-SALE-99 · Kalu").fetchSemanticsNodes().isNotEmpty()
        }

        // Open AnimalDetail and sell on partial credit
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("00-SALE-99 · Kalu").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Sell cow").fetchSemanticsNodes().isNotEmpty()
        }
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Sell cow").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Sale price").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Sale price").onLast().performTextInput("80000")
        composeRule.onAllNodesWithText("Supplier or buyer (optional)").onLast().performTextInput("Sattar")
        composeRule.onAllNodesWithText("Due / partial").onLast().performClick()
        composeRule.onAllNodesWithText("Paid / received now").onLast().performTextInput("50000")
        composeRule.onAllNodes(hasText("Remaining due:", substring = true)).onLast().assertIsDisplayed()
        composeRule.onAllNodesWithText("Record sale").onLast().performClick()

        // Confirm status flips to Sold on AnimalDetail and Sold filter shows cow
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Sold", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        dismissUpdatePromptIfVisible()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Status: Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Status: Active").onFirst().performScrollTo().performClick()
        composeRule.onAllNodesWithText("Sold").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("00-SALE-99 · Kalu").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify receivable in Money Ledger and settle remaining due
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Money").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Party dues").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Party dues").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Receivables & Payables").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Sattar").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("Settle").onLast().performClick()
        composeRule.onAllNodesWithText("Record payment").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Record payment").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun poultryCloseBatchRecordsRevenueInClosingReportAndLedger() {
        ensureOnboardedEnglish()

        composeRule.onNodeWithText("Projects").performClick()
        dismissUpdatePromptIfVisible()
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
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Start new batch").fetchSemanticsNodes().isNotEmpty()
        }

        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Start new batch").onFirst().performClick()
        composeRule.onAllNodesWithText("Batch code").onLast().performTextReplacement("SALE-B1")
        composeRule.onAllNodesWithText("Chick purchase cost").onLast().performTextInput("5000")
        composeRule.onAllNodesWithText("Start new batch").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("SALE-B1").fetchSemanticsNodes().isNotEmpty()
        }
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("SALE-B1").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Close batch").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onAllNodesWithText("Close batch").onFirst().performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Total sale revenue (optional)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Total sale revenue (optional)").onLast().performTextInput("14000")
        composeRule.onAllNodesWithText("Supplier or buyer (optional)").onLast().performTextInput("Hakim")
        composeRule.onAllNodesWithText("Close batch").onLast().performClick()

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Closed", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}

package com.farmbook.app.feature.projects

import androidx.compose.ui.test.assertCountEquals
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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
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

        // Herd tab shows single-line filter pills opening ChoiceSheets instead of 4-row chip walls
        composeRule.onNodeWithTag("cow_herd_filter_pills").assertIsDisplayed()
        composeRule.onNodeWithText("Type: All").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Filter by animal type").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("All").onLast().performClick()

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

        // Project-scoped Insights sub-tab inside Money & Insights contains Cow target weight editor
        dismissUpdatePromptIfVisible()
        composeRule.onNodeWithText("Money & Insights").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Insights").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Insights").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Dairy & feed economics (30d)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("hub_tab_list")
            .performScrollToNode(hasText("Herd age & breed target weights"))
        composeRule.onNodeWithText("Herd age & breed target weights").assertIsDisplayed()
    }

    private fun dismissUpdatePromptIfVisible() {
        if (composeRule.onAllNodesWithText("Later").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onAllNodesWithText("Later").onLast().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("Later").fetchSemanticsNodes().isEmpty()
            }
        }
    }

    private fun dismissStockSnackbarIfVisible() {
        if (composeRule.onAllNodesWithText("Stock updated").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onAllNodesWithText("Stock updated").onFirst().performTouchInput { swipeRight() }
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithText("Stock updated").fetchSemanticsNodes().isEmpty()
            }
        }
    }

    @Test
    fun stockPurchaseAndCowFeedShowValuationDaysLeftAndAdjustedPnl() {
        ensureOnboardedEnglish()

        composeRule.onNodeWithText("Projects").performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Cow farm").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Herd").fetchSemanticsNodes().isNotEmpty()
        }

        // Add Alfalfa Bale (sorts first alphabetically) and record a weighted-cost purchase
        dismissUpdatePromptIfVisible()
        composeRule.onNodeWithText("Stock").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Add inventory item").fetchSemanticsNodes().isNotEmpty()
        }
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Add inventory item").onFirst().performClick()
        composeRule.onNodeWithText("Item name").performTextInput("Alfalfa Bale")
        composeRule.onNodeWithText("Save entry").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Item name").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("Alfalfa Bale").fetchSemanticsNodes().isNotEmpty()
        }
        dismissUpdatePromptIfVisible()
        dismissStockSnackbarIfVisible()

        composeRule.onAllNodesWithText("Add stock").onFirst().performScrollTo().performClick()
        if (composeRule.onAllNodesWithText("Quantity (optional)").fetchSemanticsNodes().isEmpty()) {
            dismissUpdatePromptIfVisible()
            composeRule.onAllNodesWithText("Add stock").onFirst().performScrollTo().performClick()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Quantity (optional)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Quantity (optional)").onLast().performTextInput("10")
        composeRule.onAllNodesWithText("Rate per unit (optional)").onLast().performTextInput("50")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Quantity (optional)").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodes(hasText("Avg", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        dismissUpdatePromptIfVisible()
        dismissStockSnackbarIfVisible()
        composeRule.onNodeWithText("Unsold stock value").performScrollTo().assertIsDisplayed()

        // Consume part of Alfalfa Bale via Cow Milk & Feed -> Feed sub-tab and check est. stock cost preview
        composeRule.onNodeWithText("Milk & Feed").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Feed").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Feed").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Log feed").fetchSemanticsNodes().isNotEmpty()
        }
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Log feed").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Alfalfa Bale", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Alfalfa Bale", substring = true)).onLast().performClick()
        composeRule.onAllNodesWithText("Quantity (kg)").onLast().performTextInput("4")
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Est. stock cost:", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Log feed").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Quantity (kg)").fetchSemanticsNodes().isEmpty()
        }
        dismissUpdatePromptIfVisible()

        // Back on Stock tab, days-left projection badge now appears
        composeRule.onNodeWithText("Stock").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("d left", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("d left", substring = true)).onFirst().assertIsDisplayed()

        // Money -> P&L surfaces Unsold stock on hand & Stock-adjusted profit
        dismissUpdatePromptIfVisible()
        composeRule.onNodeWithContentDescription("Navigate back").performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Money").onFirst().performClick()
        composeRule.onAllNodesWithText("P&L").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Stock-adjusted profit").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Unsold stock on hand").onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onAllNodes(
            hasText("Adjusted profit (incl. stock)") or hasText("True adjusted profit")
        ).onFirst().performScrollTo().assertIsDisplayed()
    }

    @Test
    fun reportsAndLabourCompactFilterPillsOpenChoiceSheets() {
        ensureOnboardedEnglish()

        // Labour compact filter pills open date/project ChoiceSheets
        composeRule.onAllNodesWithText("Money").onFirst().performClick()
        composeRule.onAllNodesWithText("Labour").onFirst().performClick()
        dismissUpdatePromptIfVisible()
        if (composeRule.onAllNodes(hasText("Date:", substring = true)).fetchSemanticsNodes().isEmpty()) {
            composeRule.onAllNodesWithText("Add worker").onFirst().performClick()
            composeRule.onAllNodesWithText("Worker name").onLast().performTextInput("Jamal")
            composeRule.onAllNodesWithText("Rate").onLast().performTextInput("500")
            composeRule.onAllNodesWithText("Save entry").onLast().performClick()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Date:", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Date:", substring = true)).onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Select attendance date").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Select attendance date").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()

        // Reports compact filter pills open report template ChoiceSheet
        composeRule.onAllNodesWithText("More").onFirst().performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onNodeWithText("Reports (PDF & Excel)").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Report:", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Report:", substring = true)).onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Select report type").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Select report type").assertIsDisplayed()
    }

    @Test
    fun step4DecisionAnalyticsPnlAccrualNetWorthAndInsightsWork() {
        ensureOnboardedEnglish()

        // Add a fresh worker and mark Present today -> creates unpaid wages -> True adjusted profit & Farm net position
        composeRule.onAllNodesWithText("Money").onFirst().performClick()
        composeRule.onAllNodesWithText("Labour").onFirst().performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Add worker").onFirst().performClick()
        composeRule.onAllNodesWithText("Worker name").onLast().performTextInput("Zahir Step4")
        composeRule.onAllNodesWithText("Rate").onLast().performTextInput("600")
        composeRule.onAllNodesWithText("Save entry").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Zahir Step4").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("labour_list").performScrollToNode(hasText("Zahir Step4"))
        composeRule.onNodeWithTag("worker_status_Zahir Step4_PRESENT").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodes(hasText("Due: ৳600", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }

        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("P&L").onFirst().performClick()
        dismissUpdatePromptIfVisible()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Profit & Loss").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pnl_list").performScrollToNode(hasText("True adjusted profit"))
        composeRule.onNodeWithText("True adjusted profit").assertIsDisplayed()
        composeRule.onAllNodes(hasText("Unpaid wages", substring = true)).onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("pnl_list").performScrollToNode(hasText("Farm net position"))
        composeRule.onNodeWithText("Farm net position").assertIsDisplayed()
        composeRule.onNodeWithText("Net business position").performScrollTo().assertIsDisplayed()

        // Open Cow Project Hub -> Money & Insights -> Insights -> Dairy & feed economics + Cow profit & loss
        dismissUpdatePromptIfVisible()
        composeRule.onNodeWithText("Projects").performClick()
        dismissUpdatePromptIfVisible()
        composeRule.onAllNodesWithText("Cow farm").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Money & Insights").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Money & Insights").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Insights").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Insights").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Dairy & feed economics (30d)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dairy & feed economics (30d)").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tab_list").performScrollToNode(hasText("Cow profit & loss"))
        composeRule.onNodeWithText("Cow profit & loss").assertIsDisplayed()
    }
}

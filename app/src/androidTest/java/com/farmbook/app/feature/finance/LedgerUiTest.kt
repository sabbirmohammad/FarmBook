package com.farmbook.app.feature.finance

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.R
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.ChartPeriod
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.FinanceEngineFormulas
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.Project
import com.farmbook.app.feature.common.labelRes
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LedgerUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ledgerCompactFilterPillsOpenChoiceSheetsInBanglaAndFilterEntries() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val bnCfg = Configuration(ctx.resources.configuration).apply { setLocale(Locale.forLanguageTag("bn")) }
        val bnRes = ctx.createConfigurationContext(bnCfg).resources

        val allProjPill = bnRes.getString(R.string.filter_project_fmt, bnRes.getString(R.string.money_all_projects))
        val allKindPill = bnRes.getString(R.string.filter_type_fmt, bnRes.getString(R.string.money_all_kinds))
        val periodPill = bnRes.getString(R.string.filter_period_fmt, bnRes.getString(ChartPeriod.D30.labelRes))
        val expenseLabel = bnRes.getString(LedgerKind.EXPENSE.labelRes())
        val expenseTitle = bnRes.getString(R.string.money_select_kind_title)
        val resetLabel = bnRes.getString(R.string.filter_reset_cta)

        val proj = Project(
            id = "p1",
            farmId = "f1",
            type = ProjectModuleType.COW,
            name = "গরুর খামার",
            startDate = LocalDate.now()
        )
        val sampleEntry = LedgerEntry(
            id = "e1",
            projectId = "p1",
            kind = LedgerKind.EXPENSE,
            category = "খাবার ক্রয়",
            amountMinor = 250_000L,
            date = LocalDate.now()
        )
        var pickedKind: LedgerKind? = null

        composeRule.setContent {
            val baseCtx = LocalContext.current
            val baseCfg = LocalConfiguration.current
            val localBnCfg = remember { Configuration(baseCfg).apply { setLocale(Locale.forLanguageTag("bn")) } }
            val bnCtx = remember { baseCtx.createConfigurationContext(localBnCfg) }
            val cfg = FormatConfig(isBangla = true, useBengaliDigits = true)
            var currentKind by remember { mutableStateOf<LedgerKind?>(null) }

            CompositionLocalProvider(
                LocalContext provides bnCtx,
                LocalConfiguration provides localBnCfg,
                LocalResources provides bnCtx.resources
            ) {
                FarmBookTheme(isBangla = true, formatConfig = cfg) {
                    LedgerTabContent(
                        state = MoneyUiState(
                            projects = listOf(proj),
                            selectedKind = currentKind,
                            selectedPeriod = ChartPeriod.D30,
                            filteredEntries = listOf(sampleEntry),
                            filteredCostMinor = 250_000L,
                            filteredNetMinor = -250_000L
                        ),
                        onProjectFilter = {},
                        onKindFilter = {
                            currentKind = it
                            pickedKind = it
                        },
                        onPeriodFilter = {},
                        onSearchQuery = {},
                        onSaveEntry = {},
                        onDeleteEntry = {},
                        onRestoreEntry = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(allProjPill).assertIsDisplayed()
        composeRule.onNodeWithText(allKindPill).assertIsDisplayed()
        composeRule.onNodeWithText(periodPill).assertIsDisplayed()

        composeRule.onNodeWithText(allKindPill).performClick()
        composeRule.onNodeWithText(expenseTitle).assertIsDisplayed()
        composeRule.onNode(hasText(expenseLabel) and hasClickAction()).performClick()

        assertEquals(LedgerKind.EXPENSE, pickedKind)
        composeRule.onNodeWithText(bnRes.getString(R.string.filter_type_fmt, expenseLabel)).assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_filter_pills").performScrollToNode(hasText(resetLabel))
        composeRule.onNodeWithText(resetLabel).assertIsDisplayed().performClick()
        assertEquals(null, pickedKind)
    }

    @Test
    fun ledgerDueSummaryReportAndSettleSheetWorkInBangla() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val bnCfg = Configuration(ctx.resources.configuration).apply { setLocale(Locale.forLanguageTag("bn")) }
        val bnRes = ctx.createConfigurationContext(bnCfg).resources

        val proj = Project(
            id = "p1",
            farmId = "f1",
            type = ProjectModuleType.POULTRY,
            name = "পোল্ট্রি ঘর",
            startDate = LocalDate.now()
        )
        val openCredit = LedgerEntry(
            id = "e-credit",
            projectId = "p1",
            kind = LedgerKind.INCOME,
            category = "ব্যাচ বিক্রি",
            amountMinor = 5_000_00L,
            paidAmountMinor = 2_000_00L,
            partyName = "সাত্তার ব্যাপারী",
            date = LocalDate.now()
        )
        var settledMinor = 0L

        composeRule.setContent {
            val baseCtx = LocalContext.current
            val baseCfg = LocalConfiguration.current
            val localBnCfg = remember { Configuration(baseCfg).apply { setLocale(Locale.forLanguageTag("bn")) } }
            val bnCtx = remember { baseCtx.createConfigurationContext(localBnCfg) }
            val cfg = FormatConfig(isBangla = true, useBengaliDigits = true)
            val entriesState = remember { mutableStateOf(listOf(openCredit)) }
            val dues = FinanceEngineFormulas.computeDueSummary(
                entriesState.value,
                bnRes.getString(R.string.money_due_unnamed_party)
            )

            CompositionLocalProvider(
                LocalContext provides bnCtx,
                LocalConfiguration provides localBnCfg,
                LocalResources provides bnCtx.resources
            ) {
                FarmBookTheme(isBangla = true, formatConfig = cfg) {
                    LedgerTabContent(
                        state = MoneyUiState(
                            projects = listOf(proj),
                            selectedPeriod = ChartPeriod.D30,
                            allEntries = entriesState.value,
                            filteredEntries = entriesState.value,
                            dueTotals = dues
                        ),
                        onProjectFilter = {},
                        onKindFilter = {},
                        onPeriodFilter = {},
                        onSearchQuery = {},
                        onSaveEntry = {},
                        onDeleteEntry = {},
                        onRestoreEntry = {},
                        onSettleDue = { entry, paid ->
                            settledMinor = paid
                            entriesState.value = listOf(FinanceEngineFormulas.applyDuePayment(entry, paid))
                        }
                    )
                }
            }
        }

        val partyDuesBtn = bnRes.getString(R.string.money_due_report_btn)
        val reportTitle = bnRes.getString(R.string.money_due_report_title)
        val settleBtn = bnRes.getString(R.string.money_settle_btn)
        val confirmPayBtn = bnRes.getString(R.string.money_settle_confirm_btn)

        composeRule.onNodeWithText(partyDuesBtn).assertIsDisplayed().performClick()
        composeRule.onNodeWithText(reportTitle).assertIsDisplayed()
        composeRule.onAllNodesWithText("সাত্তার ব্যাপারী").onFirst().assertIsDisplayed()

        composeRule.onAllNodesWithText(settleBtn).onLast().performClick()
        composeRule.onNodeWithText(confirmPayBtn).performClick()
        assertEquals(3_000_00L, settledMinor)
    }
}

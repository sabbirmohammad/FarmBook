package com.farmbook.app.core.designsystem

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.component.ActionSheet
import com.farmbook.app.core.designsystem.component.AlertBanner
import com.farmbook.app.core.designsystem.component.AlertBannerTone
import com.farmbook.app.core.designsystem.component.ChoiceOption
import com.farmbook.app.core.designsystem.component.ChoiceSheet
import com.farmbook.app.core.designsystem.component.DatePickerSheet
import com.farmbook.app.core.designsystem.component.DesignGalleryScreen
import com.farmbook.app.core.designsystem.component.FarmActionItem
import com.farmbook.app.core.designsystem.component.FarmDialog
import com.farmbook.app.core.designsystem.component.FarmDialogTone
import com.farmbook.app.core.designsystem.component.FarmSheet
import com.farmbook.app.core.designsystem.component.FarmSnackbarHost
import com.farmbook.app.core.designsystem.component.FarmSnackbarTone
import com.farmbook.app.core.designsystem.component.InfoSheet
import com.farmbook.app.core.designsystem.component.PermissionSheet
import com.farmbook.app.core.designsystem.component.ProgressSheet
import com.farmbook.app.core.designsystem.component.ProgressSheetState
import com.farmbook.app.core.designsystem.component.rememberFarmSnackbarState
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.FarmTheme
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PopupSystemTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun banglaDark200PercentGalleryRendersAllPopupTriggers() {
        composeRule.setContent {
            FarmBookTheme {
                DesignGalleryScreen(onBackClick = {})
            }
        }
        composeRule.onNodeWithText("Dark").performClick()
        composeRule.onNodeWithText("200% text").performClick()
        composeRule.onNodeWithText("বাংলা").performClick()

        composeRule.onNodeWithTag("gallery_list").performScrollToNode(hasText("FarmDialog"))
        composeRule.onNodeWithText("FarmDialog").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("এই গরুটি মুছে ফেলবেন?").assertIsDisplayed()
        composeRule.onNodeWithText("রাখুন").assertIsDisplayed().performClick()
    }

    @Test
    fun farmSheetDirtyGuardConfirmsDiscardWithoutStackingLayers() {
        var closed = false
        composeRule.setContent {
            FarmBookTheme {
                FarmSheet(
                    title = "Add animal",
                    isDirty = true,
                    primaryLabel = "Save animal",
                    onPrimaryClick = {},
                    onDismissRequest = { closed = true }
                ) {
                    Text("Body field")
                }
            }
        }
        composeRule.onNodeWithText("Add animal").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.onNodeWithText("Discard").performClick()
        assertTrue(closed)
    }

    @Test
    fun allRemainingPopupsWorkInBanglaWithMinimumTouchTargets() {
        var active by mutableStateOf("choice")
        composeRule.setContent {
            val baseCtx = LocalContext.current
            val baseCfg = LocalConfiguration.current
            val bnCfg = remember {
                Configuration(baseCfg).apply { setLocale(Locale.forLanguageTag("bn")) }
            }
            val bnCtx = remember { baseCtx.createConfigurationContext(bnCfg) }
            val density = LocalDensity.current
            val snackbar = rememberFarmSnackbarState()

            CompositionLocalProvider(
                LocalContext provides bnCtx,
                LocalConfiguration provides bnCfg,
                LocalResources provides bnCtx.resources,
                LocalDensity provides Density(density.density, fontScale = 1.5f)
            ) {
                FarmBookTheme(
                    darkTheme = true,
                    isBangla = true,
                    formatConfig = FormatConfig(isBangla = true, useBengaliDigits = true)
                ) {
                    Box {
                        Column {
                            AlertBanner(
                                title = "পানির মান সতর্কতা",
                                message = "দ্রবীভূত অক্সিজেন কম।",
                                tone = AlertBannerTone.WARN,
                                actionLabel = "পরীক্ষা লিখুন",
                                onAction = { snackbar.show("সংরক্ষিত", FarmSnackbarTone.SUCCESS) }
                            )
                            FarmSnackbarHost(state = snackbar)
                        }
                        when (active) {
                            "choice" -> ChoiceSheet(
                                title = "মাছের প্রজাতি",
                                options = (1..10).map { ChoiceOption("k$it", "রুই $it") },
                                selectedValue = "k1",
                                onSelect = { active = "picker" },
                                onAddNew = {},
                                onDismiss = {}
                            )

                            "picker" -> DatePickerSheet(
                                title = "তারিখ বাছুন",
                                initialDate = LocalDate.of(2026, 12, 17),
                                onDateSelected = { active = "action" },
                                onDismiss = {}
                            )

                            "action" -> ActionSheet(
                                title = "বিকল্প",
                                actions = listOf(
                                    FarmActionItem("e", "সম্পাদনা", Icons.Rounded.Edit) { active = "info" },
                                    FarmActionItem("d", "মুছে ফেলুন", Icons.Rounded.Delete, destructive = true) {}
                                ),
                                onDismiss = {}
                            )

                            "info" -> InfoSheet(
                                title = "এফসিআর হিসাব",
                                explanation = "মোট খাবার / জীবিত ওজন বৃদ্ধি",
                                formulaText = "FCR = Feed / Gain",
                                onDismiss = { active = "perm" }
                            )

                            "perm" -> PermissionSheet(
                                title = "ছবি তুলতে ক্যামেরা লাগবে",
                                reasonBody = "গরু ও রসিদের ছবি সংযুক্ত করতে",
                                benefitSummary = "অফলাইন সংরক্ষণ",
                                icon = Icons.Rounded.CameraAlt,
                                onAllow = { active = "progress" },
                                onDismiss = {}
                            )

                            "progress" -> ProgressSheet(
                                title = "ব্যাকআপ চলছে",
                                stepText = "সম্পন্ন হয়েছে",
                                state = ProgressSheetState.SUCCESS,
                                actionLabel = "বুঝেছি",
                                onActionClick = { active = "dialog" }
                            )

                            "dialog" -> FarmDialog(
                                title = "এই গরুটি মুছে ফেলবেন?",
                                message = "সব রেকর্ড মুছে যাবে।",
                                confirmLabel = "মুছে ফেলুন",
                                dismissLabel = "রাখুন",
                                tone = FarmDialogTone.DANGER,
                                onConfirm = {},
                                onDismiss = {}
                            )
                        }
                    }
                }
            }
        }

        // ChoiceSheet with search bar (> 8 options) + "নতুন যোগ করুন"
        composeRule.waitForIdle()
        composeRule.onNodeWithText("মাছের প্রজাতি").assertIsDisplayed()
        composeRule.onNodeWithText("নতুন যোগ করুন").performScrollTo().assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithText("রুই 1").performScrollTo().performClick()

        // DatePickerSheet with Bangla month ডিসেম্বর
        composeRule.onNodeWithText("প্রয়োগ করুন").assertHeightIsAtLeast(56.dp).performClick()

        // ActionSheet
        composeRule.onNodeWithText("সম্পাদনা").assertHeightIsAtLeast(56.dp).performClick()

        // InfoSheet
        composeRule.onNodeWithText("বুঝেছি").assertHeightIsAtLeast(56.dp).performClick()

        // PermissionSheet
        composeRule.onNodeWithText("অনুমতি দিন").assertHeightIsAtLeast(56.dp).performClick()

        // ProgressSheet
        composeRule.onNodeWithText("বুঝেছি").assertHeightIsAtLeast(56.dp).performClick()

        // FarmDialog in Bangla Dark
        composeRule.onNodeWithText("এই গরুটি মুছে ফেলবেন?").assertIsDisplayed()
        composeRule.onNodeWithText("রাখুন").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun banglaConjunctsRenderAt100And200PercentIn360dpWithoutClipping() {
        val scaleState = mutableFloatStateOf(1.0f)
        val samples = listOf(
            "কৃষি ও গবাদি খামার",
            "স্বাস্থ্য ও টিকা প্রতিবেদন",
            "পূর্বাবস্থায় ফেরান",
            "৳১২,৩৪,৫৬৭ · +৩.৪ কেজি"
        )
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = scaleState.floatValue)
            ) {
                FarmBookTheme(isBangla = true) {
                    Column(
                        modifier = Modifier
                            .width(360.dp)
                            .testTag("bangla_360_root")
                    ) {
                        Text(samples[0], style = FarmTheme.typography.screenTitle)
                        Text(samples[1], style = FarmTheme.typography.sectionTitle)
                        Text(samples[2], style = FarmTheme.typography.body)
                        Text(samples[3], style = FarmTheme.typography.heroNumber)
                    }
                }
            }
        }
        listOf(1.0f, 2.0f).forEach { scale ->
            scaleState.floatValue = scale
            composeRule.waitForIdle()
            val containerBounds = composeRule.onNodeWithTag("bangla_360_root").getUnclippedBoundsInRoot()
            samples.forEach { sample ->
                val node = composeRule.onNodeWithText(sample)
                node.assertIsDisplayed()
                val bounds = node.getUnclippedBoundsInRoot()
                assertTrue(
                    "Text '$sample' clipped at ${scale * 100}%",
                    bounds.right <= containerBounds.right + 1.dp
                )
                assertTrue(
                    "Text '$sample' collapsed vertically at ${scale * 100}%",
                    bounds.bottom > bounds.top
                )
            }
        }
    }

    @Test
    fun backClosesOnlyTopPopupLayerAndTalkBackReadsPaneTitles() {
        var sheetOpen by mutableStateOf(true)
        var dialogOpen by mutableStateOf(true)
        composeRule.setContent {
            FarmBookTheme(isBangla = true) {
                if (sheetOpen) {
                    FarmSheet(
                        title = "পশু যোগ করুন",
                        isDirty = true,
                        primaryLabel = "সংরক্ষণ করুন",
                        onPrimaryClick = {},
                        onDismissRequest = { sheetOpen = false }
                    ) {
                        Text("গরুর তথ্য")
                    }
                }
                if (dialogOpen) {
                    FarmDialog(
                        title = "সতর্কতা নিশ্চিত করুন",
                        message = "এটি কেবল উপরের স্তর।",
                        confirmLabel = "হ্যাঁ",
                        dismissLabel = "না",
                        tone = FarmDialogTone.CAUTION,
                        onConfirm = { dialogOpen = false },
                        onDismiss = { dialogOpen = false }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "পশু যোগ করুন"))
            .assertIsDisplayed()
        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "সতর্কতা নিশ্চিত করুন"))
            .assertIsDisplayed()

        Espresso.pressBack()
        composeRule.waitForIdle()

        assertFalse("Top dialog should close on Back", dialogOpen)
        assertTrue("Underlying sheet should remain open when top dialog closes", sheetOpen)
        composeRule.onNodeWithText("পশু যোগ করুন").assertIsDisplayed()
    }
}

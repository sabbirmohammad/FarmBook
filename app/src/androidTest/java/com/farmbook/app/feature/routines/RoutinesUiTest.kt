package com.farmbook.app.feature.routines

import android.app.NotificationManager
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.farmbook.app.R
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.worker.FarmNotificationHelper
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.RoutineIntervalUnit
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class RoutinesUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun routinesScreenDisplaysDueAndScheduledRoutinesAndRegistersHighImportanceChannel() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val bnCfg = Configuration(ctx.resources.configuration).apply { setLocale(Locale.forLanguageTag("bn")) }
        val bnRes = ctx.createConfigurationContext(bnCfg).resources
        val doneLabel = bnRes.getString(R.string.routine_mark_done_cta)
        val bannerTitle = bnRes.getString(R.string.routine_exact_alarm_banner_title)
        val screenTitle = bnRes.getString(R.string.routine_screen_title)
        val sectorAllLabel = bnRes.getString(R.string.routine_filter_all)
        val typeFilterLabel = bnRes.getString(
            R.string.filter_type_fmt,
            bnRes.getString(R.string.routine_all_categories)
        )
        val dueOnlyLabel = bnRes.getString(R.string.routine_due_only_chip)
        val templatesBtnLabel = bnRes.getString(R.string.routine_templates_btn)

        val (sampleProject, dueFeeding, futureSpray) = sampleRoutines()

        var doneRoutineId: String? = null
        var sectorPickerOpened = false
        var categoryPickerOpened = false
        var dueOnlyToggled = false
        var templatesOpened = false
        var alarmRationaleClicked = false

        composeRule.setContent {
            val baseCtx = LocalContext.current
            val baseCfg = LocalConfiguration.current
            val localBnCfg = remember { Configuration(baseCfg).apply { setLocale(Locale.forLanguageTag("bn")) } }
            val bnCtx = remember { baseCtx.createConfigurationContext(localBnCfg) }
            val cfg = FormatConfig(isBangla = true, useBengaliDigits = true)

            CompositionLocalProvider(
                LocalContext provides bnCtx,
                LocalConfiguration provides localBnCfg,
                LocalResources provides bnCtx.resources
            ) {
                FarmBookTheme(isBangla = true, formatConfig = cfg) {
                    RoutinesScreen(
                        state = RoutinesUiState(
                            isLoading = false,
                            projects = listOf(sampleProject),
                            dueRoutines = listOf(dueFeeding),
                            upcomingRoutines = listOf(futureSpray),
                            totalRoutineCount = 2,
                            activeCount = 2,
                            dueCount = 1,
                            canScheduleExactAlarms = false
                        ),
                        onBackClick = {},
                        onOpenSectorPicker = { sectorPickerOpened = true },
                        onOpenCategoryPicker = { categoryPickerOpened = true },
                        onToggleDueOnly = { dueOnlyToggled = true },
                        onOpenTemplates = { templatesOpened = true },
                        onClearFilters = {},
                        onOpenCreate = {},
                        onOpenExactAlarmRationale = { alarmRationaleClicked = true },
                        onMarkDone = { doneRoutineId = it.id },
                        onOpenSnooze = {},
                        onOpenRowActions = {},
                        onToggleActive = { _, _ -> }
                    )
                }
            }
        }

        composeRule.onNodeWithText(screenTitle).assertIsDisplayed()
        composeRule.onNodeWithText(bannerTitle).assertIsDisplayed()
        composeRule.onNodeWithText(templatesBtnLabel).assertIsDisplayed().performClick()
        assertEquals(true, templatesOpened)

        composeRule.onNodeWithText(sectorAllLabel).assertIsDisplayed().performClick()
        assertEquals(true, sectorPickerOpened)

        composeRule.onNodeWithText(typeFilterLabel).assertIsDisplayed().performClick()
        assertEquals(true, categoryPickerOpened)

        composeRule.onNodeWithText(dueOnlyLabel).performScrollTo().performClick()
        assertEquals(true, dueOnlyToggled)

        composeRule.onNodeWithText(bnRes.getString(R.string.popup_allow)).performClick()
        assertEquals(true, alarmRationaleClicked)

        composeRule.onNodeWithTag("routines_list").performScrollToNode(hasText("সকাল ৭:০০"))
        composeRule.onNodeWithText("সকাল-দুপুর-রাত খাবার").assertIsDisplayed()
        composeRule.onNodeWithText("সকাল ৭:০০").assertIsDisplayed()

        composeRule.onNodeWithTag("routines_list").performScrollToNode(hasText(doneLabel))
        composeRule.onAllNodesWithText(doneLabel)[0].performClick()
        assertEquals("r-feed", doneRoutineId)

        composeRule.onNodeWithTag("routines_list").performScrollToNode(hasText("ধানের ব্লাস্ট স্প্রে"))
        composeRule.onNodeWithText("ধানের ব্লাস্ট স্প্রে").assertIsDisplayed()

        FarmNotificationHelper.ensureChannels(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val channel = nm?.getNotificationChannel(FarmNotificationHelper.CHANNEL_ROUTINES)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel?.importance)
    }

    private fun sampleRoutines(): Triple<Project, CareRoutine, CareRoutine> {
        val nowMillis = System.currentTimeMillis()
        val sampleProject = Project(
            id = "proj-1",
            farmId = "farm-1",
            type = ProjectModuleType.COW,
            name = "Dairy Barn",
            startDate = LocalDate.now()
        )
        val dueFeeding = CareRoutine(
            id = "r-feed",
            projectId = "proj-1",
            sector = ProjectModuleType.COW,
            category = CareRoutineCategory.FEEDING,
            title = "সকাল-দুপুর-রাত খাবার",
            doseOrQty = "ঘাস + দানাদার + পানি",
            intervalAmount = 1,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 7,
            reminderMinute = 0,
            extraTimesCsv = "13:00,19:00",
            nextDueAtMillis = nowMillis - 60_000L,
            active = true
        )
        val futureSpray = CareRoutine(
            id = "r-spray",
            projectId = null,
            sector = ProjectModuleType.CROP,
            category = CareRoutineCategory.CROP_MEDICINE,
            title = "ধানের ব্লাস্ট স্প্রে",
            doctorOrAdvisor = "উপজেলা কৃষি অফিসার",
            intervalAmount = 10,
            intervalUnit = RoutineIntervalUnit.DAYS,
            reminderHour = 7,
            reminderMinute = 30,
            nextDueAtMillis = nowMillis + 86_400_000L,
            active = true
        )
        return Triple(sampleProject, dueFeeding, futureSpray)
    }

    @Test
    fun routineFormSheetParsesBengaliDigitsAndSavesCropMedicineRoutine() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val bnCfg = Configuration(ctx.resources.configuration).apply { setLocale(Locale.forLanguageTag("bn")) }
        val bnRes = ctx.createConfigurationContext(bnCfg).resources

        val cropLabel = bnRes.getString(R.string.onboarding_crop_title)
        val intervalFieldLabel = bnRes.getString(R.string.routine_field_interval_num)
        val titleFieldLabel = bnRes.getString(R.string.routine_field_title)
        val saveLabel = bnRes.getString(R.string.routine_save_cta)
        var savedDraft: RoutineDraft? = null

        composeRule.setContent {
            val baseCtx = LocalContext.current
            val baseCfg = LocalConfiguration.current
            val localBnCfg = remember { Configuration(baseCfg).apply { setLocale(Locale.forLanguageTag("bn")) } }
            val bnCtx = remember { baseCtx.createConfigurationContext(localBnCfg) }
            val cfg = FormatConfig(isBangla = true, useBengaliDigits = true)

            CompositionLocalProvider(
                LocalContext provides bnCtx,
                LocalConfiguration provides localBnCfg,
                LocalResources provides bnCtx.resources
            ) {
                FarmBookTheme(isBangla = true, formatConfig = cfg) {
                    RoutineFormSheet(
                        initialDraft = RoutineDraft(
                            sector = ProjectModuleType.COW,
                            category = CareRoutineCategory.VACCINE,
                            intervalAmount = 1,
                            intervalUnit = RoutineIntervalUnit.DAYS,
                            timeSlots = listOf(8 to 0)
                        ),
                        projects = emptyList(),
                        onDismiss = {},
                        onSave = { savedDraft = it }
                    )
                }
            }
        }

        composeRule.onNodeWithText("সকাল ৮:০০").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(cropLabel).performScrollTo().performClick()
        composeRule.onNodeWithText(titleFieldLabel).performScrollTo().performTextReplacement("মাকড়নাশক স্প্রে")
        composeRule.onNodeWithText(intervalFieldLabel).performScrollTo().performTextReplacement("১২")
        composeRule.onNode(hasText(saveLabel)).performClick()

        assertNotNull(savedDraft)
        assertEquals(ProjectModuleType.CROP, savedDraft?.sector)
        assertEquals(CareRoutineCategory.CROP_MEDICINE, savedDraft?.category)
        assertEquals("মাকড়নাশক স্প্রে", savedDraft?.title)
        assertEquals(12, savedDraft?.intervalAmount)
    }
}

package com.farmbook.app.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.farmbook.app.core.designsystem.component.TapeDial
import com.farmbook.app.core.designsystem.component.TapeUnit
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TapeDialTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tapeDialSupportsDragUnitToggleKeypadAndTalkBack() {
        var canonicalKg by mutableDoubleStateOf(312.4)
        var unit by mutableStateOf<TapeUnit>(TapeUnit.Kg)

        composeRule.setContent {
            FarmBookTheme {
                TapeDial(
                    label = "Cow weight",
                    valueCanonical = canonicalKg,
                    onValueCanonicalChange = { canonicalKg = it },
                    previousCanonical = 309.0,
                    unit = unit,
                    onUnitChange = { unit = it },
                    reducedMotion = true
                )
            }
        }

        // Initial display + ghost marker
        composeRule.onNodeWithText("312.4").assertIsDisplayed()
        composeRule.onNodeWithText("Prev 309.0 kg").assertIsDisplayed()

        // Dragging ruler left increases weight
        val beforeDrag = canonicalKg
        composeRule.onNodeWithTag("tape_dial_ruler").performTouchInput {
            swipeLeft()
        }
        composeRule.waitForIdle()
        assertTrue("Expected drag left to increase weight", canonicalKg > beforeDrag)

        // Toggle kg -> lb preserves canonical weight approximately and updates label
        val kgBeforeToggle = canonicalKg
        composeRule.onNodeWithText("kg ⇄ lb").performClick()
        composeRule.onNodeWithText("lb ⇄ kg").assertIsDisplayed()
        assertEquals(kgBeforeToggle, canonicalKg, 0.2)

        // Switch back to kg and test keypad entry
        composeRule.onNodeWithText("lb ⇄ kg").performClick()
        composeRule.onNodeWithText("Type instead").performClick()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText))
            .performTextReplacement("325.0")
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.onNodeWithText("325.0").assertIsDisplayed()
        assertEquals(325.0, canonicalKg, 0.05)

        // TalkBack custom increment/decrement & setProgress
        val incActions = composeRule.onNodeWithContentDescription("Cow weight")
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
        composeRule.runOnIdle {
            incActions.first { it.label == "Increase by 1" }.action()
        }
        composeRule.onNodeWithText("326.0").assertIsDisplayed()

        val decActions = composeRule.onNodeWithContentDescription("Cow weight")
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
        composeRule.runOnIdle {
            decActions.first { it.label == "Decrease by 0.1" }.action()
        }
        composeRule.onNodeWithText("325.9").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Cow weight").performSemanticsAction(
            SemanticsActions.SetProgress
        ) { setProgress ->
            setProgress(310.5f)
        }
        composeRule.onNodeWithText("310.5").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Cow weight").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "310.5 kg")
        )
    }

    @Test
    fun tapeDialWorksWithLengthUnitsCmAndIn() {
        var lengthCm by mutableDoubleStateOf(165.0)
        var unit by mutableStateOf<TapeUnit>(TapeUnit.Cm)

        composeRule.setContent {
            FarmBookTheme {
                TapeDial(
                    label = "Heart girth",
                    valueCanonical = lengthCm,
                    onValueCanonicalChange = { lengthCm = it },
                    minCanonical = 80.0,
                    maxCanonical = 250.0,
                    unit = unit,
                    onUnitChange = { unit = it },
                    reducedMotion = true
                )
            }
        }

        composeRule.onNodeWithText("165.0").assertIsDisplayed()
        composeRule.onNodeWithText("cm ⇄ in").performClick()
        composeRule.onNodeWithText("65.0").assertIsDisplayed()
        composeRule.onNodeWithText("in ⇄ cm").assertIsDisplayed()
    }
}

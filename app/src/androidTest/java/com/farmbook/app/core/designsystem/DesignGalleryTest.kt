package com.farmbook.app.core.designsystem

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.farmbook.app.core.designsystem.component.DesignGalleryScreen
import com.farmbook.app.core.designsystem.theme.FarmBookTheme
import org.junit.Rule
import org.junit.Test

class DesignGalleryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun galleryRendersAllThemesAndEnforcesTouchTargets() {
        composeRule.setContent {
            FarmBookTheme {
                DesignGalleryScreen(onBackClick = {})
            }
        }

        composeRule.onNodeWithText("Design gallery").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Navigate back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("gallery_list").performScrollToNode(hasText("Save weight"))
        composeRule.onNodeWithText("Save weight")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(56.dp)

        composeRule.onNodeWithText("I have a scale reading too")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithTag("gallery_list")
            .performScrollToNode(hasContentDescription("Increase Good eggs"))
        composeRule.onNodeWithContentDescription("Increase Good eggs")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithText("421 eggs").assertIsDisplayed()

        composeRule.onNodeWithText("Dark").performClick()
        composeRule.onNodeWithText("High sun").performClick()
        composeRule.onNodeWithText("200% text").performClick()
        composeRule.onNodeWithText("Design gallery").assertIsDisplayed()
    }
}

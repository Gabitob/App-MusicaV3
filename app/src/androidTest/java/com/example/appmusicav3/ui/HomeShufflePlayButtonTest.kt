package com.example.appmusicav3.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.appmusicav3.HomeShufflePlayButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeShufflePlayButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun shufflePlayButtonHasComfortableHeightAndInvokesPlayAction() {
        val clicks = mutableStateOf(0)
        composeRule.setContent {
            MottaTheme {
                HomeShufflePlayButton(onClick = { clicks.value += 1 })
            }
        }

        composeRule.onNodeWithTag("home-shuffle-play-button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Reproduzir aleatoriamente").assertIsDisplayed()
        val buttonHeight = with(composeRule.density) {
            composeRule.onNodeWithTag("home-shuffle-play-button")
                .fetchSemanticsNode().boundsInRoot.height.toDp()
        }
        assertTrue(buttonHeight.value in 36f..40f)

        composeRule.onNodeWithTag("home-shuffle-play-button").performClick()
        composeRule.runOnIdle { assertEquals(1, clicks.value) }
    }
}
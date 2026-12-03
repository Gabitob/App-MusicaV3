package com.example.appmusicav3.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Rule
import org.junit.Test

class LibraryTabPagerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tabSelectionAndHorizontalSwipesStaySynchronized() {
        composeRule.setContent {
            var selectedPage by remember { mutableStateOf(0) }
            Column(Modifier.fillMaxSize()) {
                LibraryTabPager(
                    labels = listOf("Músicas", "Playlists", "Artistas", "Pastas"),
                    initialPage = 0,
                    onPageChanged = { selectedPage = it },
                    modifier = Modifier.weight(1f)
                ) { page ->
                    Box(Modifier.fillMaxSize().testTag("page-$page")) {
                        Text("Página $page")
                    }
                }
                Text("Página selecionada: $selectedPage", modifier = Modifier.testTag("selected-page"))
            }
        }

        composeRule.onNodeWithText("Músicas").assertIsSelected()
        composeRule.onNodeWithText("Página selecionada: 0").assertIsDisplayed()
        composeRule.onNodeWithText("Artistas").performClick()
        composeRule.onNodeWithTag("page-2").assertIsDisplayed()
        composeRule.onNodeWithText("Artistas").assertIsSelected()
        composeRule.onNodeWithText("Página selecionada: 2").assertIsDisplayed()

        composeRule.onNodeWithTag("page-2").performTouchInput { swipeLeft(durationMillis = 600) }
        composeRule.onNodeWithText("Página selecionada: 3").assertIsDisplayed()
        composeRule.onNodeWithTag("page-3").assertIsDisplayed()
        composeRule.onNodeWithText("Pastas").assertIsSelected()

        composeRule.onNodeWithTag("page-3").performTouchInput { swipeRight(durationMillis = 600) }
        composeRule.onNodeWithTag("page-2").assertIsDisplayed()
        composeRule.onNodeWithText("Artistas").assertIsSelected()
        composeRule.onNodeWithText("Página selecionada: 2").assertIsDisplayed()
    }
}
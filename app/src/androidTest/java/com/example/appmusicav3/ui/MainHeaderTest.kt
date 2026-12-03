package com.example.appmusicav3.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.appmusicav3.data.library.filterSongsByQuery
import com.example.appmusicav3.data.model.Song
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class MainHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun headerIsOneRowAndSearchMatchesTitlesAndArtists() {
        val query = mutableStateOf("")
        val headerWidth = mutableStateOf(320.dp)
        var settingsOpened = false
        val songs = listOf(
            song(1, "Northern Lights", "Synth Artist"),
            song(2, "Other Track", "Northern Artist"),
            song(3, "Unrelated Song", "Another Artist")
        )

        composeRule.setContent {
            MottaTheme {
                Column {
                    Box(Modifier.width(headerWidth.value)) {
                        MainHeader(
                            searchQuery = query.value,
                            onSearchQueryChange = { query.value = it },
                            onSettingsClick = { settingsOpened = true }
                        )
                    }
                    filterSongsByQuery(songs, query.value).forEach { song ->
                        Text(song.title, modifier = Modifier.testTag("song-${song.id}"))
                    }
                }
            }
        }

        composeRule.onNodeWithText("MOTTA Music").assertExists()
        composeRule.onNodeWithText("Pesquisar").assertExists()
        composeRule.onNodeWithContentDescription("Configurações").assertExists()
        composeRule.onNodeWithTag("main-header-search-capsule").assertIsDisplayed()
        with(composeRule.density) {
            assertTrue(
                composeRule.onNodeWithTag("main-header-search-capsule")
                    .fetchSemanticsNode().boundsInRoot.height >= 48.dp.toPx()
            )
        }

        composeRule.runOnIdle { headerWidth.value = 411.dp }
        composeRule.onNodeWithText("Pesquisar").assertExists()
        composeRule.onNodeWithTag("main-header-search-capsule").assertIsDisplayed()

        val brandCenter = composeRule.onNodeWithTag("main-header-brand").fetchSemanticsNode().boundsInRoot.center.y
        val searchCenter = composeRule.onNodeWithTag("main-header-search").fetchSemanticsNode().boundsInRoot.center.y
        val settingsCenter = composeRule.onNodeWithTag("main-header-settings").fetchSemanticsNode().boundsInRoot.center.y
        assertTrue(abs(brandCenter - searchCenter) < 2f)
        assertTrue(abs(searchCenter - settingsCenter) < 2f)

        composeRule.runOnIdle { headerWidth.value = 320.dp }
        composeRule.onNodeWithTag("main-header-search").performTextInput("NORTHERN")
        composeRule.onNodeWithText("Northern Lights").assertExists()
        composeRule.onNodeWithText("Other Track").assertExists()
        composeRule.onNodeWithText("Unrelated Song").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Limpar busca").performClick()
        composeRule.onNodeWithText("Pesquisar").assertExists()
        composeRule.onNodeWithText("Unrelated Song").assertExists()

        composeRule.onNodeWithContentDescription("Configurações").performClick()
        composeRule.runOnIdle { assertTrue(settingsOpened) }
    }

    private fun song(id: Long, title: String, artist: String) = Song(
        id = id,
        title = title,
        artist = artist,
        uri = Uri.parse("content://media/external/audio/media/$id"),
        albumId = 1,
        displayName = "$title.mp3",
        durationMillis = 45_000
    )
}
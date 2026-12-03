package com.example.appmusicav3.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.appmusicav3.AlphabetScroller
import com.example.appmusicav3.SongItem
import com.example.appmusicav3.data.library.findFirstSongIndexForLetter
import com.example.appmusicav3.data.model.Song
import kotlinx.coroutines.launch
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AlphabetScrollerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun indexKeepsVerticalMarginsAndReportsLetterAndNonLetterSelections() {
        composeRule.setContent {
            var selectedLetter by remember { mutableStateOf("") }
            Box(Modifier.fillMaxSize().testTag("alphabet-test-root")) {
                AlphabetScroller(
                    onAlphabetClick = { selectedLetter = it },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
                Text("Selected: $selectedLetter")
            }
        }

        val rootBounds = composeRule.onNodeWithTag("alphabet-test-root").fetchSemanticsNode().boundsInRoot
        val indexBounds = composeRule.onNodeWithTag("alphabet-index").fetchSemanticsNode().boundsInRoot
        val topMargin = with(composeRule.density) { (indexBounds.top - rootBounds.top).toDp() }
        val bottomMargin = with(composeRule.density) { (rootBounds.bottom - indexBounds.bottom).toDp() }
        val indexWidth = with(composeRule.density) { indexBounds.width.toDp() }
        assertTrue(topMargin.value in 8f..12f)
        assertTrue(bottomMargin.value in 8f..12f)
        assertTrue(indexWidth >= 80.dp)

        composeRule.onNodeWithText("A").performClick()
        composeRule.onNodeWithText("Selected: A").assertIsDisplayed()
        composeRule.onNodeWithText("#").performClick()
        composeRule.onNodeWithText("Selected: #").assertIsDisplayed()
    }

    @Test
    fun indexScrollsToLetterAndNumberTargets() {
        val songs = buildList {
            repeat(60) { index -> add(song(index.toLong(), "A Track $index")) }
            add(song(100, "Bravo"))
            repeat(60) { index -> add(song(200L + index, "C Track $index")) }
            add(song(300, "7 Days"))
            add(song(301, "!Bang"))
        }

        composeRule.setContent {
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()
            Row(Modifier.fillMaxSize()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
                    itemsIndexed(songs, key = { _, song -> song.id }) { _, song ->
                        Column(Modifier.fillMaxWidth().testTag("song-${song.id}")) {
                            Text(song.title)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                AlphabetScroller(
                    onAlphabetClick = { letter ->
                        val index = findFirstSongIndexForLetter(songs, letter)
                        if (index >= 0) coroutineScope.launch { listState.scrollToItem(index) }
                    },
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }

        composeRule.onNodeWithTag("song-100").assertDoesNotExist()
        composeRule.onNodeWithTag("song-300").assertDoesNotExist()
        composeRule.onNodeWithText("B").performClick()
        composeRule.onNodeWithTag("song-100").assertIsDisplayed()
        composeRule.onNodeWithText("#").performClick()
        composeRule.onNodeWithTag("song-300").assertIsDisplayed()
        composeRule.onNodeWithText("D").performClick()
        composeRule.onNodeWithTag("song-300").assertIsDisplayed()
    }

    @Test
    fun songCardLeavesSmallGapBeforeAlphabetIndex() {
        val song = song(1L, "Song")
        composeRule.setContent {
            MottaTheme {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        SongItem(
                            song = song,
                            isSelected = false,
                            onClick = {},
                            onLongClick = {},
                            playlists = emptyList(),
                            onAddToPlaylist = {},
                            onRemoveFromPlaylist = {}
                        )
                    }
                    AlphabetScroller(onAlphabetClick = {}, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
        }

        val cardBounds = composeRule.onNodeWithTag("song-card-${song.id}").fetchSemanticsNode().boundsInRoot
        val indexBounds = composeRule.onNodeWithTag("alphabet-index").fetchSemanticsNode().boundsInRoot
        val gap = with(composeRule.density) { (indexBounds.left - cardBounds.right).toDp() }
        assertTrue(gap.value in 4f..8f)
    }

    @Test
    fun draggingAcrossIndexUpdatesLettersAndHidesBubbleOnRelease() {
        val selectedLetters = androidx.compose.runtime.mutableStateListOf<String>()
        composeRule.setContent {
            Box(Modifier.fillMaxSize()) {
                AlphabetScroller(
                    onAlphabetClick = { selectedLetters.add(it) },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }

        val indexBounds = composeRule.onNodeWithTag("alphabet-index").fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("alphabet-index").performTouchInput {
            val x = indexBounds.width / 2f
            down(position = Offset(x, 1f))
            for (step in 1..36) {
                val y = 1f + (indexBounds.height - 2f) * step / 36f
                moveTo(Offset(x, y), delayMillis = 30)
            }
            up()
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            assertTrue(selectedLetters.size > 2)
            assertTrue(selectedLetters.first() == "A")
            assertTrue(selectedLetters.last() == "#")
        }
        composeRule.onNodeWithTag("alphabet-bubble").assertDoesNotExist()

        composeRule.onNodeWithTag("alphabet-index").performTouchInput {
            val x = indexBounds.width / 2f
            down(position = Offset(x, 1f))
            moveTo(Offset(x, indexBounds.height / 2f), delayMillis = 50)
            cancel()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("alphabet-bubble").assertDoesNotExist()
    }

    private fun song(id: Long, title: String) = Song(
        id = id,
        title = title,
        artist = "Artist",
        uri = Uri.parse("content://media/external/audio/media/$id"),
        albumId = 1,
        displayName = "$title.mp3",
        durationMillis = 45_000
    )
}
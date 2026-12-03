package com.example.appmusicav3.ui

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.appmusicav3.PlaybackControls
import com.example.appmusicav3.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlaybackControlsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun minimizedControlsShowMetadataProgressAndPlaybackActions() {
        val song = Song(
            id = 12L,
            title = "Quiet Song",
            artist = "Test Artist",
            uri = Uri.parse("content://media/external/audio/media/12"),
            albumId = 0L,
            displayName = "quiet-song.mp3",
            durationMillis = 100_000L
        )
        val currentPosition = mutableStateOf(25_000f)
        val isPlaying = mutableStateOf(false)
        val isShuffleEnabled = mutableStateOf(false)
        val isMinimized = mutableStateOf(true)
        val wasStopped = mutableStateOf(false)

        composeRule.setContent {
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.weight(1f))
                MottaTheme {
                    PlaybackControls(
                        song = song,
                        isPlaying = isPlaying.value,
                        currentPosition = currentPosition.value,
                        duration = 100_000f,
                        isMinimized = isMinimized.value,
                        onToggleMinimize = { isMinimized.value = !isMinimized.value },
                        onPlayPauseClick = { isPlaying.value = !isPlaying.value },
                        onNextClick = {},
                        onPreviousClick = {},
                        onSeek = { currentPosition.value = it },
                        onStop = { wasStopped.value = true },
                        isShuffleEnabled = isShuffleEnabled.value,
                        onShuffleToggle = { isShuffleEnabled.value = !isShuffleEnabled.value }
                    )
                }
            }
        }

        composeRule.onNodeWithText(song.title).assertIsDisplayed()
        composeRule.onNodeWithText(song.artist).assertIsDisplayed()
        composeRule.onNodeWithText("M").assertIsDisplayed()
        assertProgress(0.25f)

        composeRule.onNodeWithContentDescription("Aleatório").performClick()
        composeRule.onNodeWithContentDescription("Reproduzir").performClick()
        composeRule.runOnIdle {
            assertTrue(isShuffleEnabled.value)
            assertTrue(isPlaying.value)
            currentPosition.value = 75_000f
        }
        assertProgress(0.75f)

        composeRule.onNodeWithContentDescription("Expandir").performClick()
        composeRule.runOnIdle { assertFalse(isMinimized.value) }
        composeRule.onNodeWithContentDescription("Anterior").assertExists()
        composeRule.onNodeWithContentDescription("Próxima").assertExists()

        composeRule.onNodeWithContentDescription("Minimizar").performClick()
        composeRule.onNodeWithContentDescription("Fechar").performClick()
        composeRule.runOnIdle { assertTrue(wasStopped.value) }
    }

    private fun assertProgress(expected: Float) {
        val progress = composeRule.onNodeWithTag("mini-player-progress")
            .fetchSemanticsNode()
            .config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(expected, progress.current, 0.01f)
    }
}
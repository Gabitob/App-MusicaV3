package com.example.appmusicav3.player

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.appmusicav3.data.model.Song
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MusicViewModelTest {
    @Test
    fun playbackRemainsAvailableAfterViewModelReconnection() = runBlocking {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val audioFile = createSilentWav(application, "view-model-session-test.wav")
        val song = Song(
            id = 987_654L,
            title = "ViewModel Test Track",
            artist = "Test Artist",
            uri = Uri.fromFile(audioFile),
            albumId = 0L,
            displayName = audioFile.name,
            durationMillis = 30_000L
        )
        val firstStore = ViewModelStore()
        val firstOwner = TestViewModelStoreOwner(firstStore)
        var firstViewModel: MusicViewModel? = null
        var secondStore: ViewModelStore? = null
        var secondViewModel: MusicViewModel? = null

        try {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                firstViewModel = createViewModel(application, firstOwner)
            }
            val initialViewModel = checkNotNull(firstViewModel)
            withTimeout(10_000L) { initialViewModel.playbackState.first { it.isConnected } }
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                initialViewModel.play(listOf(song), song)
            }
            val initialPlayback = withTimeout(10_000L) {
                initialViewModel.playbackState.first { it.mediaId == song.id.toString() && it.isPlaying }
            }
            assertEquals(song.title, initialPlayback.title)

            InstrumentationRegistry.getInstrumentation().runOnMainSync { firstStore.clear() }

            val recreatedStore = ViewModelStore()
            secondStore = recreatedStore
            lateinit var recreatedViewModel: MusicViewModel
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                recreatedViewModel = createViewModel(application, TestViewModelStoreOwner(recreatedStore))
            }
            secondViewModel = recreatedViewModel
            val restoredPlayback = withTimeout(10_000L) {
                recreatedViewModel.playbackState.first { it.mediaId == song.id.toString() && it.isPlaying }
            }

            assertEquals(song.title, restoredPlayback.title)
            assertEquals(song.artist, restoredPlayback.artist)
            assertTrue(restoredPlayback.isConnected)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                secondViewModel?.stop()
                secondStore?.clear()
                firstStore.clear()
            }
            audioFile.delete()
        }
    }

    @Test
    fun shuffleStartsRandomQueueAndAdvancesWithSingleTrackFallback() = runBlocking {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val audioFile = createSilentWav(application, "shuffle-session-test.wav")
        val songs = listOf(
            song(321_001L, "First Shuffle Track", audioFile),
            song(321_002L, "Second Shuffle Track", audioFile)
        )
        val songIds = songs.map { it.id.toString() }.toSet()
        val store = ViewModelStore()
        var viewModel: MusicViewModel? = null

        try {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                viewModel = createViewModel(application, TestViewModelStoreOwner(store))
            }
            val playerViewModel = checkNotNull(viewModel)
            awaitState(playerViewModel, "shuffle controller connection") { it.isConnected }
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.startShuffle(songs)
            }

            val initialPlayback = awaitState(playerViewModel, "shuffle start") {
                it.mediaId in songIds && it.isPlaying && it.isShuffleEnabled && it.queueItemCount == 2
            }
            val startingMediaId = initialPlayback.mediaId
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.toggleShuffle()
            }
            val shuffleDisabledPlayback = awaitState(playerViewModel, "shuffle disabled without changing track") {
                it.mediaId == startingMediaId && it.isPlaying && !it.isShuffleEnabled
            }
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.toggleShuffle()
            }
            val shuffleEnabledPlayback = awaitState(playerViewModel, "shuffle enabled without changing track") {
                it.mediaId == startingMediaId && it.isPlaying && it.isShuffleEnabled
            }
            assertEquals(startingMediaId, shuffleDisabledPlayback.mediaId)
            assertEquals(startingMediaId, shuffleEnabledPlayback.mediaId)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.skipToNext()
            }
            val nextPlayback = awaitState(playerViewModel, "shuffle next") {
                it.mediaId != startingMediaId && it.isPlaying && it.queueItemCount == 2
            }
            assertTrue(songIds.contains(nextPlayback.mediaId))

            val onlySong = songs.first()
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.startShuffle(listOf(onlySong))
            }
            val singleTrackPlayback = awaitState(playerViewModel, "single track shuffle") {
                it.mediaId == onlySong.id.toString() && it.isPlaying && it.isShuffleEnabled && it.queueItemCount == 1
            }
            assertEquals(onlySong.id.toString(), singleTrackPlayback.mediaId)

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.skipToNext()
            }
            delay(300L)
            assertEquals(onlySong.id.toString(), playerViewModel.playbackState.value.mediaId)
            assertEquals(1, playerViewModel.playbackState.value.queueItemCount)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                viewModel?.stop()
                store.clear()
            }
            audioFile.delete()
        }
    }

    @Test
    fun sleepTimerCanBeCancelledAndStopsPlaybackWhenItExpires() = runBlocking {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val audioFile = createSilentWav(application, "sleep-timer-test.wav")
        val song = song(654_321L, "Sleep Timer Track", audioFile)
        val store = ViewModelStore()
        var viewModel: MusicViewModel? = null

        try {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                viewModel = createViewModel(application, TestViewModelStoreOwner(store))
            }
            val playerViewModel = checkNotNull(viewModel)
            withTimeout(10_000L) { playerViewModel.playbackState.first { it.isConnected } }
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.play(listOf(song), song)
            }
            withTimeout(10_000L) { playerViewModel.playbackState.first { it.isPlaying } }

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.startSleepTimer(300L)
                playerViewModel.cancelSleepTimer()
            }
            delay(450L)
            assertTrue(playerViewModel.playbackState.value.isPlaying)
            assertEquals(0L, playerViewModel.playbackState.value.sleepTimerRemainingMs)

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                playerViewModel.startSleepTimer(300L)
            }
            val stoppedPlayback = withTimeout(5_000L) {
                playerViewModel.playbackState.first {
                    it.mediaId == null && !it.isPlaying && it.queueItemCount == 0
                }
            }
            assertEquals(0L, stoppedPlayback.sleepTimerRemainingMs)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                viewModel?.stop()
                store.clear()
            }
            audioFile.delete()
        }
    }

    private fun song(id: Long, title: String, audioFile: java.io.File) = Song(
        id = id,
        title = title,
        artist = "Test Artist",
        uri = Uri.fromFile(audioFile),
        albumId = 0L,
        displayName = audioFile.name,
        durationMillis = 30_000L
    )

    private fun createViewModel(application: Application, owner: ViewModelStoreOwner): MusicViewModel =
        ViewModelProvider(owner, ViewModelProvider.AndroidViewModelFactory.getInstance(application))
            .get(MusicViewModel::class.java)

    private suspend fun awaitState(
        viewModel: MusicViewModel,
        stage: String,
        predicate: (MusicPlaybackState) -> Boolean
    ): MusicPlaybackState = try {
        withTimeout(10_000L) { viewModel.playbackState.first(predicate) }
    } catch (timeout: TimeoutCancellationException) {
        throw AssertionError("Timed out during $stage; current state=${viewModel.playbackState.value}", timeout)
    }

    private class TestViewModelStoreOwner(override val viewModelStore: ViewModelStore) : ViewModelStoreOwner
}
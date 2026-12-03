package com.example.appmusicav3.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.app.Notification
import android.app.NotificationManager
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MusicServiceTest {
    @Test
    fun sessionAcceptsQueueMetadataAndShuffleCommands() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val controllerFuture = MediaController.Builder(context, token).buildAsync()
        val audioFile = createSilentWav(context)
        var controller: MediaController? = null
        var stopCommandSent = false

        try {
            val connectedController = controllerFuture.get(10, TimeUnit.SECONDS)
            controller = connectedController
            val items = listOf(
                mediaItem("first", "First Track", audioFile),
                mediaItem("second", "Second Track", audioFile)
            )
            var itemCount = 0
            var currentId: String? = null
            var currentTitle: String? = null
            var shuffleEnabled = false
            var playRequested = false
            var pauseRequested = true
            var seekPosition = 0L
            val previousTransition = CountDownLatch(1)
            val nextTransition = CountDownLatch(1)
            val ready = CountDownLatch(1)
            val seekCompleted = CountDownLatch(1)
            val playbackStarted = CountDownLatch(1)
            var movedBack = false
            val listener = object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    when (mediaItem?.mediaId) {
                        "first" -> {
                            movedBack = true
                            previousTransition.countDown()
                        }
                        "second" -> if (movedBack) nextTransition.countDown()
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) ready.countDown()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) playbackStarted.countDown()
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                        seekPosition = newPosition.positionMs
                        seekCompleted.countDown()
                    }
                }
            }

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                connectedController.addListener(listener)
                connectedController.setMediaItems(items, 1, 0L)
                connectedController.prepare()
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS))

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                itemCount = connectedController.mediaItemCount
                currentId = connectedController.currentMediaItem?.mediaId
                currentTitle = connectedController.currentMediaItem?.mediaMetadata?.title?.toString()
                connectedController.seekToPreviousMediaItem()
            }
            assertTrue(previousTransition.await(5, TimeUnit.SECONDS))

            var previousId: String? = null
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                previousId = connectedController.currentMediaItem?.mediaId
                connectedController.seekToNextMediaItem()
            }
            assertTrue(nextTransition.await(5, TimeUnit.SECONDS))

            var nextId: String? = null
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                nextId = connectedController.currentMediaItem?.mediaId
                connectedController.seekTo(1_500L)
            }
            assertTrue(seekCompleted.await(5, TimeUnit.SECONDS))

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                connectedController.setShuffleModeEnabled(false)
            }
            lateinit var shuffleCommandFuture: ListenableFuture<SessionResult>
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                shuffleCommandFuture = connectedController.sendCustomCommand(
                    SessionCommand(MusicService.ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            }
            val shuffleResult = shuffleCommandFuture.get(5, TimeUnit.SECONDS)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                shuffleEnabled = connectedController.shuffleModeEnabled
                connectedController.play()
                playRequested = connectedController.playWhenReady
            }
            assertTrue(playbackStarted.await(5, TimeUnit.SECONDS))

            val mediaNotification = context.getSystemService(NotificationManager::class.java)
                .activeNotifications
                .firstOrNull {
                    it.packageName == context.packageName &&
                        it.notification.category == Notification.CATEGORY_TRANSPORT
                }
            assertNotNull(mediaNotification)
            val actionTitles = mediaNotification!!.notification.actions
                ?.map { it.title.toString() }
                .orEmpty()
            assertTrue(actionTitles.contains("Parar"))
            assertTrue(actionTitles.any { it.startsWith("Aleatório") })

            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                connectedController.pause()
                pauseRequested = connectedController.playWhenReady
                connectedController.removeListener(listener)
            }

            lateinit var stopCommandFuture: ListenableFuture<SessionResult>
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                stopCommandFuture = connectedController.sendCustomCommand(
                    SessionCommand(MusicService.ACTION_STOP_PLAYBACK, Bundle.EMPTY),
                    Bundle.EMPTY
                )
            }
            val stopResult = stopCommandFuture.get(5, TimeUnit.SECONDS)
            stopCommandSent = true

            assertEquals(2, itemCount)
            assertEquals("second", currentId)
            assertEquals("Second Track", currentTitle)
            assertTrue(shuffleEnabled)
            assertEquals("first", previousId)
            assertEquals("second", nextId)
            assertEquals(1_500L, seekPosition)
            assertTrue(playRequested)
            assertFalse(pauseRequested)
            assertEquals(SessionResult.RESULT_SUCCESS, shuffleResult.resultCode)
            assertTrue(shuffleEnabled)
            assertEquals(SessionResult.RESULT_SUCCESS, stopResult.resultCode)
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                if (!stopCommandSent) {
                    controller?.stop()
                    controller?.clearMediaItems()
                }
                MediaController.releaseFuture(controllerFuture)
            }
            audioFile.delete()
        }
    }

    private fun mediaItem(id: String, title: String, audioFile: File): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.fromFile(audioFile))
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist("Test Artist").build())
            .build()

}

internal fun createSilentWav(context: Context, name: String = "media-session-test.wav"): File {
    val sampleRate = 8_000
    val dataSize = sampleRate * 30 * 2
    val bytes = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray(Charsets.US_ASCII))
        putInt(36 + dataSize)
        put("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        putInt(16)
        putShort(1)
        putShort(1)
        putInt(sampleRate)
        putInt(sampleRate * 2)
        putShort(2)
        putShort(16)
        put("data".toByteArray(Charsets.US_ASCII))
        putInt(dataSize)
        put(ByteArray(dataSize))
    }.array()
    return File(context.cacheDir, name).apply { writeBytes(bytes) }
}
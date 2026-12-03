package com.example.appmusicav3.player

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.appmusicav3.data.model.Song
import com.example.appmusicav3.ui.albumArtworkUri
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

data class MusicPlaybackState(
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queueItemCount: Int = 0,
    val sleepTimerRemainingMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val isConnected: Boolean = false
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val mutablePlaybackState = MutableStateFlow(MusicPlaybackState())
    val playbackState = mutablePlaybackState.asStateFlow()

    private var mediaController: MediaController? = null
    private var pendingPlayback: PendingPlayback? = null
    private var sleepTimerJob: Job? = null
    private val controllerFuture = MediaController.Builder(
        application,
        SessionToken(application, ComponentName(application, MusicService::class.java))
    ).buildAsync()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publishState(player)
        }
    }

    init {
        controllerFuture.addListener({
            runCatching { controllerFuture.get() }
                .onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    publishState(controller)
                    pendingPlayback?.let { request ->
                        pendingPlayback = null
                        startPlayback(controller, request)
                    }
                }
        }, ContextCompat.getMainExecutor(application))

        viewModelScope.launch {
            while (isActive) {
                mediaController?.let(::publishState)
                delay(250L)
            }
        }
    }

    fun play(songs: List<Song>, selectedSong: Song) {
        val request = PendingPlayback(songs.toList(), selectedSong.id, shuffleEnabled = null)
        submitPlayback(request)
    }

    fun startShuffle(songs: List<Song>) {
        val queue = songs.distinctBy { it.id }
        val selectedSong = chooseShuffleStartSong(queue) ?: return
        submitPlayback(PendingPlayback(queue, selectedSong.id, shuffleEnabled = true))
    }

    private fun submitPlayback(request: PendingPlayback) {
        val controller = mediaController
        if (controller == null) {
            pendingPlayback = request
        } else {
            startPlayback(controller, request)
        }
    }

    fun togglePlayPause() {
        mediaController?.let { controller ->
            if (controller.isPlaying || controller.playWhenReady) {
                controller.pause()
            } else {
                controller.play()
            }
        }
    }


    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun startSleepTimer(durationMs: Long) {
        require(durationMs > 0L)
        cancelSleepTimer()
        val timerEndElapsedMs = SystemClock.elapsedRealtime() + durationMs
        sleepTimerJob = viewModelScope.launch {
            while (isActive) {
                val remainingMs = (timerEndElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                mutablePlaybackState.value = mutablePlaybackState.value.copy(sleepTimerRemainingMs = remainingMs)
                if (remainingMs == 0L) {
                    sleepTimerJob = null
                    stopPlayback()
                    return@launch
                }
                delay(minOf(remainingMs, 1_000L))
            }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        mutablePlaybackState.value = mutablePlaybackState.value.copy(sleepTimerRemainingMs = 0L)
    }

    fun requestAudioSessionId(onResult: (Int?) -> Unit) {
        val controller = mediaController
        if (controller == null) {
            onResult(null)
            return
        }

        val resultFuture = controller.sendCustomCommand(
            SessionCommand(MusicService.ACTION_GET_AUDIO_SESSION_ID, Bundle.EMPTY),
            Bundle.EMPTY
        )
        resultFuture.addListener({
            val result = runCatching { resultFuture.get() }.getOrNull()
            val audioSessionId = result
                ?.takeIf { it.resultCode == androidx.media3.session.SessionResult.RESULT_SUCCESS }
                ?.extras
                ?.getInt(MusicService.EXTRA_AUDIO_SESSION_ID)
                ?.takeIf { it > 0 }
            onResult(audioSessionId)
        }, ContextCompat.getMainExecutor(getApplication()))
    }

    fun skipToNext() {
        mediaController?.seekToNextMediaItem()
    }

    fun skipToPrevious() {
        mediaController?.seekToPreviousMediaItem()
    }

    fun toggleShuffle() {
        mediaController?.let { controller ->
            setShuffleMode(controller, !controller.shuffleModeEnabled)
            publishState(controller)
        }
    }

    fun stop() {
        cancelSleepTimer()
        stopPlayback()
    }

    private fun stopPlayback() {
        mediaController?.let { controller ->
            controller.sendCustomCommand(
                SessionCommand(MusicService.ACTION_STOP_PLAYBACK, Bundle.EMPTY),
                Bundle.EMPTY
            )
        }
        pendingPlayback = null
    }

    override fun onCleared() {
        mediaController?.removeListener(playerListener)
        MediaController.releaseFuture(controllerFuture)
        mediaController = null
        super.onCleared()
    }

    private fun startPlayback(controller: MediaController, request: PendingPlayback) {
        val startIndex = request.songs.indexOfFirst { it.id == request.selectedSongId }
        if (startIndex < 0) return

        request.shuffleEnabled?.let { setShuffleMode(controller, it) }
        controller.setMediaItems(request.songs.map(::mediaItem), startIndex, 0L)
        controller.prepare()
        controller.play()
    }

    private fun mediaItem(song: Song): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setArtworkUri(albumArtworkUri(song.albumId))
                    .build()
            )
            .build()

    private fun publishState(player: Player) {
        val mediaItem = player.currentMediaItem
        val duration = player.duration
        mutablePlaybackState.value = MusicPlaybackState(
            mediaId = mediaItem?.mediaId,
            title = mediaItem?.mediaMetadata?.title?.toString().orEmpty(),
            artist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty(),
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = if (duration == C.TIME_UNSET) 0L else duration.coerceAtLeast(0L),
            queueItemCount = player.mediaItemCount,
            isShuffleEnabled = player.shuffleModeEnabled,
            isConnected = true
        )
    }

    private fun setShuffleMode(controller: MediaController, isEnabled: Boolean) {
        controller.shuffleModeEnabled = isEnabled
        controller.repeatMode = if (isEnabled) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }

    private data class PendingPlayback(
        val songs: List<Song>,
        val selectedSongId: Long,
        val shuffleEnabled: Boolean?
    )
}

internal fun chooseShuffleStartSong(songs: List<Song>, random: Random = Random.Default): Song? =
    songs.distinctBy { it.id }.randomOrNull(random)
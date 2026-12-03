package com.example.appmusicav3.player

import android.content.Intent
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.appmusicav3.R
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class MusicService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val shuffleCommand = SessionCommand(ACTION_TOGGLE_SHUFFLE, Bundle.EMPTY)
    private val stopCommand = SessionCommand(ACTION_STOP_PLAYBACK, Bundle.EMPTY)
    private val audioSessionCommand = SessionCommand(ACTION_GET_AUDIO_SESSION_ID, Bundle.EMPTY)

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val defaultCommands = super.onConnect(session, controller)
            val availableSessionCommands = defaultCommands.availableSessionCommands.buildUpon()
                .add(shuffleCommand)
                .add(stopCommand)
                .add(audioSessionCommand)
                .build()
            return MediaSession.ConnectionResult.accept(
                availableSessionCommands,
                defaultCommands.availablePlayerCommands
            )
        }

        override fun onPlayerCommandRequest(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            playerCommand: Int
        ): Int {
            if (playerCommand == Player.COMMAND_STOP) {
                stopPlayback(session.player)
                return SessionResult.RESULT_SUCCESS
            }
            return super.onPlayerCommandRequest(session, controller, playerCommand)
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_GET_AUDIO_SESSION_ID) {
                val extras = Bundle().apply {
                    putInt(EXTRA_AUDIO_SESSION_ID, player?.audioSessionId ?: 0)
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS, extras))
            }

            val resultCode = when (customCommand.customAction) {
                ACTION_TOGGLE_SHUFFLE -> {
                    val shuffleEnabled = !session.player.shuffleModeEnabled
                    session.player.shuffleModeEnabled = shuffleEnabled
                    session.player.repeatMode = if (shuffleEnabled) {
                        Player.REPEAT_MODE_ALL
                    } else {
                        Player.REPEAT_MODE_OFF
                    }
                    SessionResult.RESULT_SUCCESS
                }
                ACTION_STOP_PLAYBACK -> {
                    stopPlayback(session.player)
                    SessionResult.RESULT_SUCCESS
                }
                else -> SessionResult.RESULT_ERROR_NOT_SUPPORTED
            }
            return Futures.immediateFuture(SessionResult(resultCode))
        }
    }

    override fun onCreate() {
        super.onCreate()
        val exoPlayer = ExoPlayer.Builder(this).build()
        player = exoPlayer
        exoPlayer.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                mediaSession?.setCustomLayout(notificationButtons(shuffleModeEnabled))
            }
        })
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setCallback(sessionCallback)
            .setCustomLayout(notificationButtons(exoPlayer.shuffleModeEnabled))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        } else {
            super.onTaskRemoved(rootIntent)
        }
    }

    override fun onDestroy() {
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    private fun notificationButtons(shuffleEnabled: Boolean) = listOf(
        CommandButton.Builder()
            .setDisplayName(if (shuffleEnabled) "Aleatório ativado" else "Aleatório")
            .setIconResId(R.drawable.ic_shuffle)
            .setSessionCommand(shuffleCommand)
            .build(),
        CommandButton.Builder()
            .setDisplayName("Parar")
            .setIconResId(R.drawable.ic_stop)
            .setSessionCommand(stopCommand)
            .build()
    )

    private fun stopPlayback(player: Player) {
        player.stop()
        player.clearMediaItems()
        stopSelf()
    }

    companion object {
        const val ACTION_TOGGLE_SHUFFLE = "com.example.appmusicav3.action.TOGGLE_SHUFFLE"
        const val ACTION_STOP_PLAYBACK = "com.example.appmusicav3.action.STOP_PLAYBACK"
        const val ACTION_GET_AUDIO_SESSION_ID = "com.example.appmusicav3.action.GET_AUDIO_SESSION_ID"
        const val EXTRA_AUDIO_SESSION_ID = "com.example.appmusicav3.extra.AUDIO_SESSION_ID"
    }
}
package com.example.audioplayer.audio

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Plays through the media session instead of holding the player directly.
 *
 * PlaybackService owns the player and publishes the media session; this connects to it as a
 * MediaController and forwards the view model's commands, so the notification, the lock screen,
 * Bluetooth and headset buttons all act on the same session the app does. The track is kept from
 * the request that started playback, because the session reports media item metadata only.
 */
class MediaControllerPlayback(context: Context) : PlaybackController {

    private val appContext: Context = context.applicationContext

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    @Volatile
    private var controller: MediaController? = null

    @Volatile
    private var requestedTrack: Track? = null

    private val controllerFuture: ListenableFuture<MediaController> = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
    ).buildAsync()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) = publish()

        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publish()

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.value = PlaybackState.Error(error.message ?: "Unknown error")
        }
    }

    init {
        controllerFuture.addListener(
            {
                val connected = runCatching { controllerFuture.get() }.getOrNull() ?: return@addListener
                controller = connected
                connected.addListener(listener)
                publish()
            },
            MoreExecutors.directExecutor()
        )
    }

    override fun loadTrack(track: Track, autoPlay: Boolean) {
        val player = controller ?: return
        requestedTrack = track
        player.setMediaItem(track.toMediaItem())
        player.prepare()
        if (autoPlay) player.play() else player.pause()
    }

    override fun play() {
        controller?.play()
    }

    override fun pause() {
        controller?.pause()
    }

    /** Releases the controller connection; the session and its player keep running. */
    fun release() {
        val connected = controller ?: return
        connected.removeListener(listener)
        controller = null
        MediaController.releaseFuture(controllerFuture)
    }

    private fun publish() {
        val player = controller ?: return
        val track = requestedTrack
        _playbackState.value = when (player.playbackState) {
            Player.STATE_IDLE -> PlaybackState.Idle
            Player.STATE_BUFFERING ->
                if (track != null) PlaybackState.Buffering(track) else PlaybackState.Idle
            Player.STATE_READY -> when {
                track == null -> PlaybackState.Idle
                player.isPlaying -> PlaybackState.Playing(track, player.currentPosition)
                else -> PlaybackState.Paused(track, player.currentPosition)
            }
            Player.STATE_ENDED -> PlaybackState.Completed
            else -> PlaybackState.Idle
        }
    }
}

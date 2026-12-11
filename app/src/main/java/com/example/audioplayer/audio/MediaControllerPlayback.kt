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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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

    private val _positionMs = MutableStateFlow(0L)
    override val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var tickerJob: Job? = null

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
                startTicker()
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

    override fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _positionMs.value = positionMs.coerceAtLeast(0L)
    }

    override fun seekToNext() {
        controller?.seekToNextMediaItem()
    }

    override fun seekToPrevious() {
        controller?.seekToPreviousMediaItem()
    }

    /**
     * Publishes the position about once a second while playing.
     *
     * The session reports position only on player events, which arrive at seek and track changes,
     * so the progress display would otherwise sit still for the length of a track.
     */
    private fun startTicker() {
        if (tickerJob != null) return
        tickerJob = scope.launch {
            while (isActive) {
                val player = controller
                if (player != null && player.isPlaying) {
                    _positionMs.value = player.currentPosition.coerceAtLeast(0L)
                }
                delay(1000L)
            }
        }
    }

    /** Releases the controller connection; the session and its player keep running. */
    fun release() {
        val connected = controller ?: return
        connected.removeListener(listener)
        controller = null
        tickerJob?.cancel()
        tickerJob = null
        MediaController.releaseFuture(controllerFuture)
    }

    private fun publish() {
        val player = controller ?: return
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)
        _durationMs.value = player.duration.coerceAtLeast(0L)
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

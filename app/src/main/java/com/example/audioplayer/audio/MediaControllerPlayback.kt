package com.example.audioplayer.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audioplayer.crash.PlaybackLog
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Crossfade
import com.example.audioplayer.domain.QueueEdits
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
 * Bluetooth and headset buttons all act on the same session the app does.
 *
 * The connection is made on the first command rather than in the constructor: connecting starts the
 * service, and doing that while the app is still being created is both unnecessary and fragile.
 * The service is started explicitly before the controller is built, because binding alone does not
 * always bring the session up. Every step is recorded in PlaybackLog, because this seam has failed
 * twice without leaving a trace.
 */
class MediaControllerPlayback(context: Context) : PlaybackController {

    private val appContext: Context = context.applicationContext

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    override val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs: StateFlow<Long> = _durationMs.asStateFlow()


    private val _speed = MutableStateFlow(1f)
    override val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    override val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _queueIndex = MutableStateFlow(-1)
    override val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    private val _diagnostics = MutableStateFlow("path=none")
    override val diagnostics: StateFlow<String> = _diagnostics.asStateFlow()


    @Volatile
    private var queueStartIndex = 0

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var tickerJob: Job? = null

    @Volatile
    private var controller: MediaController? = null

    @Volatile
    private var controllerFuture: ListenableFuture<MediaController>? = null

    @Volatile
    private var requestedTrack: Track? = null


    @Volatile
    private var queuedTracks: List<Track> = emptyList()

    @Volatile
    private var pendingAction: ((MediaController) -> Unit)? = null

    @Volatile
    private var connectAttempts = 0

    @Volatile
    private var usingLocalPlayer = false

    @Volatile
    private var lastAutoPlay = true

    /** Fade length between tracks, in seconds. Zero turns it off. */
    @Volatile
    private var crossfadeSeconds = 0

    /** Set while a skip is fading out by hand, so the position ticker leaves the volume alone. */
    private var manualFade = false
    private var skipFadeJob: Job? = null

    /** The gain the current track's tags ask for, so the fade and the levelling multiply. */
    @Volatile
    private var trackGain = 1f

    private var fallbackJob: Job? = null

    private val localPlayer: ExoPlayerWrapper by lazy { ExoPlayerWrapper.getInstance(appContext) }

    private var lastRecordedState: String? = null

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) = publish()

        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // The queue moved: the track the UI shows has to move with it, and so does the index
            // the queue screen highlights.
            trackForMediaId(queuedTracks, mediaItem?.mediaId)?.let { requestedTrack = it }
            controller?.let { _queueIndex.value = it.currentMediaItemIndex }
            PlaybackLog.record(
                appContext,
                "session media item -> ${mediaItem?.mediaId ?: "none"} (reason $reason)"
            )
            publish()
        }

        override fun onPlayerError(error: PlaybackException) {
            PlaybackLog.record(appContext, "session player error: ${error.errorCodeName} ${error.message}")
            _playbackState.value = PlaybackState.Error(error.message ?: "Unknown error")
        }
    }

    override fun loadTrack(track: Track, autoPlay: Boolean) {
        requestedTrack = track
        queuedTracks = listOf(track)
        _queue.value = listOf(track)
        _queueIndex.value = 0
        queueStartIndex = 0
        lastAutoPlay = autoPlay
        if (usingLocalPlayer) {
            localPlayer.loadTrack(track, autoPlay)
            PlaybackLog.record(appContext, "load applied on the in-process player for ${track.title}")
            return
        }
        val connected = controller
        if (connected != null) {
            applyLoad(connected, track, autoPlay)
            verifyApplied(connected, track)
            return
        }
        pendingAction = { player -> applyLoad(player, track, autoPlay) }
        PlaybackLog.record(appContext, "load queued for ${track.title}, connecting")
        connect()
        scheduleFallback()
    }

    /**
     * Loads the list the track was tapped in, so next and previous move through the library
     * instead of having nothing to move to.
     */
    override fun loadQueue(tracks: List<Track>, startIndex: Int, autoPlay: Boolean) {
        if (tracks.isEmpty()) return
        val index = startIndex.coerceIn(0, tracks.lastIndex)
        queueStartIndex = index
        queuedTracks = tracks
        _queue.value = tracks
        _queueIndex.value = index
        requestedTrack = tracks[index]
        lastAutoPlay = autoPlay
        if (usingLocalPlayer) {
            localPlayer.loadPlaylist(tracks, index, autoPlay)
            PlaybackLog.record(appContext, "queue applied on the in-process player at $index")
            return
        }
        val connected = controller
        if (connected != null) {
            applyQueue(connected, tracks, index, autoPlay)
            verifyApplied(connected, tracks[index])
            return
        }
        pendingAction = { player -> applyQueue(player, tracks, index, autoPlay) }
        PlaybackLog.record(appContext, "queue of ${tracks.size} queued at $index, connecting")
        connect()
        scheduleFallback()
    }


    override fun playNext(track: Track) {
        applyEditedQueue(QueueEdits.insertNext(queuedTracks, _queueIndex.value, track))
    }


    override fun removeFromQueue(index: Int) {
        applyEditedQueue(QueueEdits.remove(queuedTracks, _queueIndex.value, index))
    }


    override fun moveInQueue(from: Int, to: Int) {
        applyEditedQueue(QueueEdits.move(queuedTracks, _queueIndex.value, from, to))
    }


    /**
     * Applies an edited queue without losing his place.
     *
     * The same track is loaded again at the position he was at, so an edit changes the order around
     * him and not what he is listening to. The play or pause state is left exactly as it was.
     */
    private fun applyEditedQueue(edited: QueueEdits.Edited) {
        if (edited.queue.isEmpty()) {
            queuedTracks = emptyList()
            _queue.value = emptyList()
            _queueIndex.value = -1
            return
        }
        val position = _positionMs.value
        queuedTracks = edited.queue
        _queue.value = edited.queue
        _queueIndex.value = edited.currentIndex
        queueStartIndex = edited.currentIndex
        requestedTrack = edited.queue[edited.currentIndex]
        if (usingLocalPlayer) {
            localPlayer.setQueue(edited.queue, edited.currentIndex, position)
            return
        }
        withController("queue edit") { player ->
            player.setMediaItems(
                edited.queue.map { it.toMediaItem() },
                edited.currentIndex,
                position
            )
            player.prepare()
        }
    }


    override fun play() {
        if (usingLocalPlayer) {
            localPlayer.play()
            return
        }
        withController("play") { it.play() }
    }

    override fun pause() {
        if (usingLocalPlayer) {
            localPlayer.pause()
            return
        }
        withController("pause") { it.pause() }
    }

    override fun seekTo(positionMs: Long) {
        _positionMs.value = positionMs.coerceAtLeast(0L)
        if (usingLocalPlayer) {
            localPlayer.seekTo(positionMs)
            return
        }
        withController("seekTo $positionMs") { it.seekTo(positionMs) }
    }

    override fun setSpeed(speed: Float) {
        val safe = speed.coerceIn(0.25f, 3f)
        _speed.value = safe
        if (usingLocalPlayer) {
            localPlayer.setSpeed(safe)
            return
        }
        // PlaybackParameters keeps the pitch at 1, so a faster track does not turn into a chipmunk.
        withController("speed") { player ->
            player.playbackParameters = androidx.media3.common.PlaybackParameters(safe, 1f)
        }
    }


    override fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 15)
    }


    override fun setGain(gain: Float) {
        trackGain = gain.coerceIn(0.1f, 4f)
        val player = controller
        if (player != null) {
            applyVolume(player.currentPosition.coerceAtLeast(0L), player.duration.coerceAtLeast(0L))
        }
    }


    /**
     * Applies the fade and the track's gain to the player's volume.
     *
     * Called from the ticker, so the fade follows the position rather than being scheduled in
     * advance and lost when a track is skipped.
     */
    private fun applyVolume(positionMs: Long, durationMs: Long) {
        if (usingLocalPlayer) {
            localPlayer.setVolume(1f)
            return
        }
        // A skip fades the volume itself; the ticker would otherwise put it back mid-fade.
        if (manualFade) return
        val fadeMs = crossfadeSeconds * 1000
        val fade = Crossfade.volumeFor(positionMs, durationMs, fadeMs, fadeMs)
        val target = (fade * trackGain).coerceIn(0f, 1f)
        val player = controller ?: return
        if (kotlin.math.abs(player.volume - target) > 0.01f) {
            player.volume = target
        }
    }


    override fun seekToNext() {
        if (usingLocalPlayer) {
            recordMove("next", localPlayer.player)
            localPlayer.seekToNext()
            return
        }
        fadeOutThen { player ->
            recordMove("next", player)
            player.seekToNextMediaItem()
        }
    }

    /**
     * Comes down over a short moment before a skip, instead of cutting.
     *
     * A skip is his own hand, so it should not wait for the fade between tracks and it should not
     * take the whole of it either: this is about a tenth of a second, enough that the cut is heard
     * as an ending rather than a click. When the fade between tracks is off there is nothing to
     * come down from, and the skip is exactly as immediate as it was.
     */
    private fun fadeOutThen(move: (Player) -> Unit) {
        val player = controller
        val playing = player != null && player.isPlaying
        if (player == null || !playing || crossfadeSeconds <= 0) {
            withController("skip") { move(it) }
            return
        }
        skipFadeJob?.cancel()
        manualFade = true
        skipFadeJob = scope.launch {
            val from = player.volume.coerceIn(0f, 1f)
            for (step in 1..SKIP_FADE_STEPS) {
                runCatching { player.volume = from * (1f - step.toFloat() / SKIP_FADE_STEPS) }
                delay(SKIP_FADE_STEP_MS)
            }
            withController("skip") { move(it) }
            // The new track starts at zero and the ticker brings it up from its own position, which
            // is what makes the far side of the skip a fade in rather than a jump to full volume.
            delay(SKIP_FADE_SETTLE_MS)
            manualFade = false
        }
    }


    /** Records where a skip started and where the player ended up, for the device report. */
    private fun recordMove(label: String, player: Player) {
        PlaybackLog.record(
            appContext,
            "$label: items=${player.mediaItemCount} at=${player.currentMediaItemIndex} " +
                "path=${if (usingLocalPlayer) "in-process" else "session"}"
        )
    }

    override fun seekToPrevious() {
        if (usingLocalPlayer) {
            recordMove("previous", localPlayer.player)
            localPlayer.seekToPrevious()
            return
        }
        fadeOutThen { player ->
            recordMove("previous", player)
            player.seekToPreviousMediaItem()
        }
    }

    override fun setRepeatMode(repeatMode: Int) {
        if (usingLocalPlayer) {
            localPlayer.setRepeatMode(repeatMode)
            return
        }
        withController("repeat $repeatMode") { player -> player.repeatMode = repeatMode }
    }

    override fun setShuffleModeEnabled(enabled: Boolean) {
        if (usingLocalPlayer) {
            localPlayer.setShuffleModeEnabled(enabled)
            return
        }
        withController("shuffle $enabled") { player -> player.shuffleModeEnabled = enabled }
    }

    /** Releases the controller connection; the session and its player keep running. */
    fun release() {
        tickerJob?.cancel()
        tickerJob = null
        val connected = controller
        connected?.removeListener(listener)
        controller = null
        controllerFuture?.let { future -> runCatching { MediaController.releaseFuture(future) } }
        controllerFuture = null
    }

    /**
     * Falls back to the in-process player when the session path does not come up in time.
     *
     * The session is built over that same player instance, so the notification, lock screen and
     * headset controls keep working; only the command route changes. This exists because the
     * controller route twice left the app silent, and a silent player is worse than a route that
     * bypasses the controller.
     */
    private fun scheduleFallback() {
        if (usingLocalPlayer || fallbackJob != null) return
        fallbackJob = scope.launch {
            delay(1500L)
            if (controller == null && !usingLocalPlayer) {
                engageLocalPlayer("controller did not connect within 1.5 s")
            }
        }
    }

    private fun verifyApplied(player: MediaController, track: Track) {
        scope.launch {
            delay(700L)
            if (!usingLocalPlayer && player.mediaItemCount == 0) {
                engageLocalPlayer("controller connected but the player has no media item")
                localPlayer.loadTrack(track, lastAutoPlay)
            }
        }
    }

    private fun engageLocalPlayer(reason: String) {
        if (usingLocalPlayer) return
        usingLocalPlayer = true
        PlaybackLog.record(appContext, "using the in-process player: $reason")
        fallbackJob?.cancel()
        fallbackJob = null
        controllerFuture?.let { future -> runCatching { MediaController.releaseFuture(future) } }
        controllerFuture = null
        val connected = controller
        connected?.removeListener(listener)
        controller = null
        pendingAction = null
        _diagnostics.value = diagnosticsLine(
            path = "in-process",
            queueSize = queuedTracks.size,
            startIndex = queueStartIndex,
            itemCount = localPlayer.player.mediaItemCount,
            currentIndex = localPlayer.player.currentMediaItemIndex
        )
        scope.launch { localPlayer.playbackState.collect { _playbackState.value = it } }
        scope.launch { localPlayer.positionMs.collect { _positionMs.value = it } }
        scope.launch { localPlayer.durationMs.collect { _durationMs.value = it } }
        requestedTrack?.let { localPlayer.loadTrack(it, lastAutoPlay) }
    }

    private fun applyLoad(player: MediaController, track: Track, autoPlay: Boolean) {
        player.setMediaItem(track.toMediaItem())
        player.prepare()
        if (autoPlay) player.play() else player.pause()
        PlaybackLog.record(
            appContext,
            "load applied for ${track.title}, state=${stateName(player.playbackState)}, " +
                "items=${player.mediaItemCount}"
        )
    }

    private fun applyQueue(
        player: MediaController,
        tracks: List<Track>,
        startIndex: Int,
        autoPlay: Boolean
    ) {
        player.setMediaItems(tracks.map { it.toMediaItem() }, startIndex, 0L)
        player.prepare()
        if (autoPlay) player.play() else player.pause()
        PlaybackLog.record(
            appContext,
            "queue applied at $startIndex of ${tracks.size}, state=${stateName(player.playbackState)}, " +
                "items=${player.mediaItemCount}"
        )
    }


    private fun withController(label: String, action: (MediaController) -> Unit) {
        val connected = controller
        if (connected != null) {
            action(connected)
            return
        }
        pendingAction = action
        PlaybackLog.record(appContext, "$label queued, connecting")
        connect()
    }

    /** Names the step and the real reason, so the banner says why instead of only that it failed. */
    private fun recordBuildFailure(step: String, error: Throwable) {
        PlaybackLog.record(
            appContext,
            "controller build FAILED at $step: ${error.javaClass.simpleName}: ${error.message}"
        )
    }

    private fun connect() {
        if (controllerFuture != null) return
        connectAttempts += 1
        // Plain startService, not startForegroundService: the service no longer posts a hand-built
        // notification, so Media3 promotes it to the foreground when playback starts. Starting it
        // in the foreground would demand a startForeground() within five seconds that nothing is
        // standing by to make.
        try {
            appContext.startService(
                Intent(appContext, SessionPlaybackService::class.java)
            )
        } catch (error: RuntimeException) {
            recordBuildFailure("service start", error)
        }
        // Each step keeps its own reason. The session token is resolved here, in its constructor,
        // and it throws when the manifest does not declare the session action for the service.
        val token = try {
            SessionToken(appContext, ComponentName(appContext, SessionPlaybackService::class.java))
        } catch (error: RuntimeException) {
            recordBuildFailure("SessionToken", error)
            return
        }
        val future = try {
            MediaController.Builder(appContext, token).buildAsync()
        } catch (error: RuntimeException) {
            recordBuildFailure("buildAsync", error)
            return
        }
        controllerFuture = future
        PlaybackLog.record(appContext, "controller connecting (attempt $connectAttempts)")
        future.addListener(
            {
                val outcome = runCatching { future.get() }
                val connected = outcome.getOrNull()
                if (connected == null) {
                    val error = outcome.exceptionOrNull()
                    PlaybackLog.record(
                        appContext,
                        "controller connect FAILED at get(): " +
                            "${error?.javaClass?.simpleName}: ${error?.message} " +
                            "(attempt $connectAttempts)"
                    )
                    controllerFuture = null
                    if (connectAttempts < 2) connect()
                    return@addListener
                }
                controller = connected
                connected.addListener(listener)
                PlaybackLog.record(appContext, "controller connected")
                publish()
                startTicker()
                val pending = pendingAction
                pendingAction = null
                pending?.invoke(connected)
            },
            MoreExecutors.directExecutor()
        )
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
                    applyVolume(
                        player.currentPosition.coerceAtLeast(0L),
                        player.duration.coerceAtLeast(0L)
                    )
                }
                // Four times a second, which is fine enough for a fade of a few seconds.
                delay(250L)
            }
        }
    }

    private fun publish() {
        val player = controller ?: return
        _diagnostics.value = diagnosticsLine(
            path = "session",
            queueSize = queuedTracks.size,
            startIndex = queueStartIndex,
            itemCount = player.mediaItemCount,
            currentIndex = player.currentMediaItemIndex
        )
        _positionMs.value = player.currentPosition.coerceAtLeast(0L)
        _durationMs.value = player.duration.coerceAtLeast(0L)
        val track = requestedTrack
        val name = stateName(player.playbackState)
        if (name != lastRecordedState) {
            lastRecordedState = name
            PlaybackLog.record(
                appContext,
                "session state=$name playing=${player.isPlaying} items=${player.mediaItemCount}"
            )
        }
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

    private fun stateName(state: Int): String = when (state) {
        Player.STATE_IDLE -> "IDLE"
        Player.STATE_BUFFERING -> "BUFFERING"
        Player.STATE_READY -> "READY"
        Player.STATE_ENDED -> "ENDED"
        else -> "UNKNOWN($state)"
    }

    private companion object {
        /** Steps and spacing of the skip fade: eight steps of twenty milliseconds, so 160 ms. */
        const val SKIP_FADE_STEPS = 8
        const val SKIP_FADE_STEP_MS = 20L

        /** How long the new track is left alone before the position ticker takes the volume back. */
        const val SKIP_FADE_SETTLE_MS = 120L
    }
}



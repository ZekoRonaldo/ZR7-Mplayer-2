package com.example.audioplayer.audio

import android.content.Context
import com.example.audioplayer.data.AudioPermission
import com.example.audioplayer.domain.VisualizerGate
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import android.content.Intent
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue

class ExoPlayerWrapper private constructor(
    private val context: Context,
    private val dataSourceFactory: DataSource.Factory
) {

    val player: ExoPlayer = ExoPlayer.Builder(
        context,
        // Audio offload hands decoding to the hardware and the mix never reaches this process, so a
        // Visualizer on the session reads silence while the user hears sound. Off, so the
        // visualiser has real data to draw.
        WaveformRenderersFactory(context).setEnableAudioOffload(false)
    )
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        // Unplugging headphones or a car cable pauses instead of playing out loud. Focus is already
        // held by the line above, which is what makes a call pause the music and the end of the call
        // start it again.
        .setHandleAudioBecomingNoisy(true)
        // A wake lock while playing, so a long stretch with the screen off is not a stretch where
        // the system is free to put the process to sleep in the middle of a track.
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _speed = MutableStateFlow(1f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _repeatMode = MutableStateFlow(player.repeatMode)
    /** How the queue repeats: 0 off, 2 all, 1 one. */
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(player.shuffleModeEnabled)
    /** Whether the queue plays shuffled. */
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _audioSessionId = MutableStateFlow(player.audioSessionId)
    /** The player's audio session, or 0 until it has an audio track. */
    val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val listeners = ConcurrentLinkedQueue<() -> Unit>()

    /** The visualiser this player owns: one reader for the whole app, attached to this session. */
    private val visualizer = VisualizerReader.getInstance()

    /** The tracks currently loaded, so a transition can be mapped back to one of them. */
    private var loadedTracks: List<Track> = emptyList()

    init {
        AudioEffectController.getInstance(context).bind(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onRepeatModeChanged(repeatMode: Int) {
                _repeatMode.value = repeatMode
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _shuffleEnabled.value = shuffleModeEnabled
            }

            override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
                _playbackState.value = PlaybackStateResolver.forPlaybackState(
                    playbackState = playbackState,
                    track = _currentTrack.value,
                    isPlaying = player.isPlaying,
                    positionMs = player.currentPosition
                )
                notifyListeners()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                _positionMs.value = player.currentPosition
                _durationMs.value = player.duration.coerceAtLeast(0L).coerceAtLeast(0L)
                notifyListeners()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                // Capture follows the music, not a screen: it starts when audio starts and stops
                // when it stops, whether or not Now Playing is on screen.
                attachVisualizer()
                _playbackState.value = PlaybackStateResolver.forIsPlayingChanged(
                    current = _playbackState.value,
                    track = _currentTrack.value,
                    isPlaying = isPlaying,
                    positionMs = player.currentPosition
                )
                _positionMs.value = player.currentPosition
                notifyListeners()
            }

            override fun onMediaItemTransition(
                mediaItem: androidx.media3.common.MediaItem?,
                reason: Int
            ) {
                trackForMediaId(loadedTracks, mediaItem?.mediaId)?.let { _currentTrack.value = it }
                _positionMs.value = player.currentPosition
                notifyListeners()
            }

            override fun onPlayerError(error: PlaybackException) {
                _playbackState.value = PlaybackState.Error(error.message ?: "Unknown error")
                notifyListeners()
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                _audioSessionId.value = audioSessionId
                AudioEffectController.getInstance(context).bind(audioSessionId)
                attachVisualizer()
                notifyListeners()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                _durationMs.value = player.duration.coerceAtLeast(0L)
                notifyListeners()
            }
        })
    }

    /**
     * Starts or stops the visualiser for the session that is playing now.
     *
     * The player calls this itself when playback and the audio session change, and the Now Playing
     * screen calls it once when he grants the recording permission. Ownership sits here, next to the
     * player the music service keeps alive, so the visualiser is no longer stopped by a screen going
     * away - which is what used to happen.
     */
    fun attachVisualizer() {
        val wanted = VisualizerGate.shouldCapture(
            permitted = AudioPermission.granted(context),
            playing = _isPlaying.value,
            sessionId = _audioSessionId.value
        )
        if (!wanted) {
            visualizer.stopCapture()
            return
        }
        try {
            if (visualizer.bindTo(_audioSessionId.value)) {
                visualizer.setEnabled(true)
                visualizer.startCapture()
            }
        } catch (_: RuntimeException) {
            // Visualization is optional; unsupported devices must still play audio.
        }
    }

    fun registerListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun unregisterListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        listeners.forEach { it() }
    }

    fun loadTrack(track: Track, autoPlay: Boolean = true) {
        if (autoPlay) {
            // startService, not startForegroundService: Media3 promotes the session service to the
            // foreground itself when playback starts, through its own media notification.
            context.startService(Intent(context, SessionPlaybackService::class.java))
        }
        val mediaItem = track.toMediaItem()
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(mediaItem)
        _positionMs.value = 0
        loadedTracks = listOf(track)
        // The track is published before prepare: prepare reports a state change from inside the
        // call, and that callback has to see the track it is reporting on.
        TrackLoadOrder.run(
            track = track,
            publish = { _currentTrack.value = it },
            prepare = {
                player.setMediaSource(mediaSource)
                player.prepare()
            }
        )
        _durationMs.value = player.duration.coerceAtLeast(0L)
        if (autoPlay) {
            player.play()
        } else {
            player.pause()
        }
        notifyListeners()
    }

    fun loadPlaylist(tracks: List<Track>, startIndex: Int = 0, autoPlay: Boolean = true) {
        val mediaItems = tracks.map { it.toMediaItem() }
        val first = tracks.getOrNull(startIndex) ?: tracks.firstOrNull()
        _positionMs.value = 0
        loadedTracks = tracks
        if (first == null) return
        TrackLoadOrder.run(
            track = first,
            publish = { _currentTrack.value = it },
            prepare = {
                player.setMediaItems(mediaItems, startIndex, 0L)
                player.prepare()
            }
        )
        _durationMs.value = player.duration.coerceAtLeast(0L)
        if (autoPlay) {
            player.play()
        } else {
            player.pause()
        }
        notifyListeners()
    }

    /**
     * Replaces the queue with an edited one, keeping the current item and where he was in it.
     *
     * Play or pause is untouched: the player keeps its own playWhenReady, so an edit never starts
     * or stops playback on its own.
     */
    /**
     * Sets the speed with the pitch left natural, so a faster track does not sound like a cartoon.
     */
    fun setSpeed(speed: Float) {
        player.playbackParameters = androidx.media3.common.PlaybackParameters(
            speed.coerceIn(0.25f, 3f),
            1f
        )
        notifyListeners()
    }

    fun setQueue(tracks: List<Track>, startIndex: Int, positionMs: Long) {
        if (tracks.isEmpty()) return
        val index = startIndex.coerceIn(0, tracks.lastIndex)
        loadedTracks = tracks
        _currentTrack.value = tracks[index]
        player.setMediaItems(tracks.map { it.toMediaItem() }, index, positionMs.coerceAtLeast(0L))
        player.prepare()
        _positionMs.value = positionMs.coerceAtLeast(0L)
        notifyListeners()
    }

    fun play() = player.play()
    fun pause() = player.pause()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun seekToNext() = player.seekToNextMediaItem()
    fun seekToPrevious() = player.seekToPreviousMediaItem()

    /** Empties the drawn waveform so a new track does not start with the last one's shape. */
    fun resetWaveform() = WaveformTap.reset()

    fun setRepeatMode(repeatMode: Int) {
        player.repeatMode = repeatMode
        _repeatMode.value = repeatMode
    }

    fun setShuffleModeEnabled(enabled: Boolean) {
        player.shuffleModeEnabled = enabled
        _shuffleEnabled.value = enabled
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackParameters(player.playbackParameters.withSpeed(speed))
        _speed.value = speed
    }

    fun setVolume(volume: Float) {
        player.setVolume(volume)
        _volume.value = volume
    }

    fun release() {
        visualizer.release()
        player.release()
    }

    companion object {
        @Volatile
        private var INSTANCE: ExoPlayerWrapper? = null

        fun getInstance(context: Context): ExoPlayerWrapper {
            return INSTANCE ?: synchronized(this) {
                val dataSourceFactory = DefaultDataSource.Factory(
                    context,
                    DefaultHttpDataSource.Factory()
                )
                INSTANCE = ExoPlayerWrapper(context.applicationContext, dataSourceFactory)
                INSTANCE!!
            }
        }
    }
}




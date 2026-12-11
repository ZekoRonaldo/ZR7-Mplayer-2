package com.example.audioplayer.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.core.content.ContextCompat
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
) : PlaybackController {

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .build()

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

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

    private val listeners = ConcurrentLinkedQueue<() -> Unit>()

    init {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
                // A state change can arrive before a track is loaded, so the track is optional here
                // rather than something to throw over: without one there is no Playing/Paused/
                // Buffering state to publish, and the previous state stays until a track arrives.
                val track = _currentTrack.value
                when (playbackState) {
                    Player.STATE_IDLE -> _playbackState.value = PlaybackState.Idle
                    Player.STATE_READY -> if (track != null) {
                        _playbackState.value = if (player.isPlaying) {
                            PlaybackState.Playing(track, player.currentPosition)
                        } else {
                            PlaybackState.Paused(track, player.currentPosition)
                        }
                    }
                    Player.STATE_BUFFERING -> if (track != null) {
                        _playbackState.value = PlaybackState.Buffering(track)
                    }
                    Player.STATE_ENDED -> _playbackState.value = PlaybackState.Completed
                }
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
                val current = _playbackState.value
                val track = _currentTrack.value
                val pos = player.currentPosition
                _playbackState.value = when {
                    track == null -> current
                    current is PlaybackState.Playing -> if (isPlaying) current else PlaybackState.Paused(track, pos)
                    current is PlaybackState.Paused -> if (isPlaying) PlaybackState.Playing(track, pos) else current
                    else -> current
                }
                _positionMs.value = player.currentPosition
                notifyListeners()
            }

            override fun onPlayerError(error: PlaybackException) {
                _playbackState.value = PlaybackState.Error(error.message ?: "Unknown error")
                notifyListeners()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                _durationMs.value = player.duration.coerceAtLeast(0L)
                notifyListeners()
            }
        })
    }

    /**
     * Builds the media item with the track's own metadata.
     *
     * The media session publishes its notification from the media item, so the title, artist,
     * album and artwork have to travel with it; the URI alone would leave the notification blank.
     */
    private fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(filePath)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(albumArtUri?.let { Uri.parse(it) })
                .build()
        )
        .build()

    fun registerListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun unregisterListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        listeners.forEach { it() }
    }

    override fun loadTrack(track: Track, autoPlay: Boolean) {
        if (autoPlay) {
            ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
        }
        val mediaItem = track.toMediaItem()
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(mediaItem)
        player.setMediaSource(mediaSource)
        player.prepare()
        _currentTrack.value = track
        _positionMs.value = 0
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
        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        _currentTrack.value = tracks[startIndex]
        _positionMs.value = 0
        _durationMs.value = player.duration.coerceAtLeast(0L)
        if (autoPlay) {
            player.play()
        } else {
            player.pause()
        }
        notifyListeners()
    }

    override fun play() = player.play()
    override fun pause() = player.pause()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun seekToNext() = player.seekToNext()
    fun seekToPrevious() = player.seekToPrevious()

    fun setRepeatMode(repeatMode: Int) {
        player.repeatMode = repeatMode
    }

    fun setShuffleModeEnabled(enabled: Boolean) {
        player.shuffleModeEnabled = enabled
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


package com.example.audioplayer.audio

import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import kotlinx.coroutines.flow.StateFlow

/**
 * The part of the player the view model drives: what is playing now, starting a track, and
 * play/pause.
 *
 * The view model depends on this rather than on [ExoPlayerWrapper] so it can be tested without an
 * Android player instance. Nothing else about the player is exposed here.
 */
interface PlaybackController {
    val playbackState: StateFlow<PlaybackState>

    fun loadTrack(track: Track, autoPlay: Boolean)

    fun play()

    fun pause()
}

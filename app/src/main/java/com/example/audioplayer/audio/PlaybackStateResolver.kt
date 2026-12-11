package com.example.audioplayer.audio

import androidx.media3.common.Player
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track

/**
 * Turns the player's callbacks into the app's playback state without ever throwing.
 *
 * The player can call back before a track has been published, and a throw there kills the app in
 * the middle of a load. With no track the honest state is Idle.
 */
object PlaybackStateResolver {

    fun forPlaybackState(
        playbackState: Int,
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long
    ): PlaybackState = when (playbackState) {
        Player.STATE_IDLE -> PlaybackState.Idle
        Player.STATE_READY -> when {
            track == null -> PlaybackState.Idle
            isPlaying -> PlaybackState.Playing(track, positionMs)
            else -> PlaybackState.Paused(track, positionMs)
        }
        Player.STATE_BUFFERING -> if (track == null) PlaybackState.Idle else PlaybackState.Buffering(track)
        Player.STATE_ENDED -> PlaybackState.Completed
        else -> PlaybackState.Idle
    }

    fun forIsPlayingChanged(
        current: PlaybackState,
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long
    ): PlaybackState = when {
        track == null -> PlaybackState.Idle
        current is PlaybackState.Playing && !isPlaying -> PlaybackState.Paused(track, positionMs)
        current is PlaybackState.Paused && isPlaying -> PlaybackState.Playing(track, positionMs)
        else -> current
    }
}

/**
 * Publishes the track before anything that can call back synchronously.
 *
 * ExoPlayer.prepare() reports a state change from inside the call, so assigning the current track
 * after it means the first callback always runs with no track. Keeping the order in one place
 * makes it testable and keeps it from drifting back.
 */
object TrackLoadOrder {
    inline fun <T : Any> run(track: T, publish: (T) -> Unit, prepare: () -> Unit) {
        publish(track)
        prepare()
    }
}

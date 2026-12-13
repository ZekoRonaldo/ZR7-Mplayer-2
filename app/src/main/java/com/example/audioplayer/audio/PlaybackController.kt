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


    /** Position of the current track, updated about once a second while playing. */
    val positionMs: StateFlow<Long>


    /** Duration of the current track, 0 until the player knows it. */
    val durationMs: StateFlow<Long>


    /**
     * One line naming the live playback route and what that route holds.
     *
     * The device is the only place this seam can be judged and a phone has no logcat, so the
     * Now Playing screen shows this instead of us guessing which path ran.
     */
    val diagnostics: StateFlow<String>


    fun loadTrack(track: Track, autoPlay: Boolean)


    /**
     * Loads a queue and starts at [startIndex], so next and previous have somewhere to go.
     *
     * A player holding one media item has no neighbours: next has nothing to move to and previous
     * can only start the same track again.
     */
    fun loadQueue(tracks: List<Track>, startIndex: Int, autoPlay: Boolean)


    fun play()


    fun pause()


    fun seekTo(positionMs: Long)


    /**
     * The queue as the player holds it, in order.
     *
     * The player owns this rather than the screen: the queue moves on its own when a track ends,
     * and a second copy in the view model would drift from it.
     */
    val queue: StateFlow<List<Track>>


    /** Which item of the queue is loaded, or -1 when nothing is. */
    val queueIndex: StateFlow<Int>


    /** Puts a track straight after the one playing, without interrupting it. */
    fun playNext(track: Track)


    /** Drops the item at [index]. Removing what is playing moves on to the next one. */
    fun removeFromQueue(index: Int)


    /** Moves the item at [from] so it sits at [to]. */
    fun moveInQueue(from: Int, to: Int)


    /** The speed playback runs at, with the pitch left natural. */
    val speed: StateFlow<Float>


    /** Sets the speed. The pitch stays natural so voices do not go up with it. */
    fun setSpeed(speed: Float)


    /** The fade between tracks in seconds. Zero turns it off. */
    fun setCrossfadeSeconds(seconds: Int)


    /** The gain the current track's own tags ask for. 1 when it asks for nothing. */
    fun setGain(gain: Float)


    fun seekToNext()


    fun seekToPrevious()


    /** How the queue repeats, using the values in the companion below. */
    fun setRepeatMode(repeatMode: Int)


    /** Whether the queue plays shuffled. */
    fun setShuffleModeEnabled(enabled: Boolean)


    companion object {
        /** Same values the player uses, so the view model never has to import media3. */
        const val REPEAT_OFF = 0
        const val REPEAT_ONE = 1
        const val REPEAT_ALL = 2
    }
}

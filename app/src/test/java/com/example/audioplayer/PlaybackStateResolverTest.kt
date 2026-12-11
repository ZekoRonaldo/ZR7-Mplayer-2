package com.example.audioplayer

import androidx.media3.common.Player
import com.example.audioplayer.audio.PlaybackStateResolver
import com.example.audioplayer.audio.TrackLoadOrder
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The crash in debug-0.10 was a "No track" throw from the playback callback, triggered because
 * loadTrack prepared the player before publishing the track. These cover both halves of that.
 */
class PlaybackStateResolverTest {

    private fun track(id: Long = 1L) = Track(
        id = id,
        title = "Title",
        artist = "Artist",
        album = "Album",
        durationMs = 1000L,
        filePath = "/music/song.mp3"
    )

    @Test
    fun stateCallbackWithNoTrackDoesNotThrow() {
        val idle = PlaybackStateResolver.forPlaybackState(Player.STATE_BUFFERING, null, false, 0L)
        val ready = PlaybackStateResolver.forPlaybackState(Player.STATE_READY, null, true, 0L)

        assertEquals(PlaybackState.Idle, idle)
        assertEquals(PlaybackState.Idle, ready)
    }

    @Test
    fun stateCallbackWithATrackReportsTheTrack() {
        val playing = PlaybackStateResolver.forPlaybackState(Player.STATE_READY, track(), true, 420L)
        val buffering = PlaybackStateResolver.forPlaybackState(Player.STATE_BUFFERING, track(), false, 0L)

        assertTrue(playing is PlaybackState.Playing)
        assertEquals(420L, (playing as PlaybackState.Playing).positionMs)
        assertTrue(buffering is PlaybackState.Buffering)
    }

    @Test
    fun isPlayingChangeWithNoTrackFallsBackToIdle() {
        val state = PlaybackStateResolver.forIsPlayingChanged(
            current = PlaybackState.Playing(track(), 0L),
            track = null,
            isPlaying = false,
            positionMs = 0L
        )

        assertEquals(PlaybackState.Idle, state)
    }

    @Test
    fun isPlayingChangeTogglesBetweenPlayingAndPaused() {
        val paused = PlaybackStateResolver.forIsPlayingChanged(
            current = PlaybackState.Playing(track(), 0L),
            track = track(),
            isPlaying = false,
            positionMs = 250L
        )
        val resumed = PlaybackStateResolver.forIsPlayingChanged(
            current = PlaybackState.Paused(track(), 250L),
            track = track(),
            isPlaying = true,
            positionMs = 250L
        )

        assertTrue(paused is PlaybackState.Paused)
        assertTrue(resumed is PlaybackState.Playing)
    }

    @Test
    fun theTrackIsPublishedBeforePrepareRuns() {
        var published: Track? = null
        var seenDuringPrepare: Track? = null

        // Stands in for the player: prepare calls back synchronously, like ExoPlayer does.
        TrackLoadOrder.run(
            track = track(),
            publish = { published = it },
            prepare = { seenDuringPrepare = published }
        )

        assertNotNull(published)
        assertEquals(published, seenDuringPrepare)
    }
}

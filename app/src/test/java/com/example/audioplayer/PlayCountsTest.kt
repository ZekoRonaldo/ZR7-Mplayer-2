package com.example.audioplayer

import com.example.audioplayer.domain.PlayCounts
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * What counts as a play.
 *
 * One listen must add one to the count: not one per position update, and not a second one when the
 * same track is resumed after a pause.
 */
class PlayCountsTest {

    private fun track(id: Long) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        durationMs = 180_000,
        filePath = "/music/$id.mp3"
    )

    @Test
    fun `a track starting to play is counted`() {
        val state = PlaybackState.Playing(track(7), 0L)
        assertEquals(7L, PlayCounts.trackToCount(state, lastCountedTrackId = -1))
    }

    @Test
    fun `the same track is not counted twice`() {
        val state = PlaybackState.Playing(track(7), 0L)
        assertNull(PlayCounts.trackToCount(state, lastCountedTrackId = 7))
    }

    @Test
    fun `a paused track is not counted`() {
        val state = PlaybackState.Paused(track(7), 0L)
        assertNull(PlayCounts.trackToCount(state, lastCountedTrackId = -1))
    }

    @Test
    fun `nothing loaded is not counted`() {
        assertNull(PlayCounts.trackToCount(PlaybackState.Idle, lastCountedTrackId = -1))
    }

    @Test
    fun `a track with no id yet is not counted`() {
        assertNull(PlayCounts.trackToCount(PlaybackState.Playing(track(0), 0L), lastCountedTrackId = -1))
    }
}

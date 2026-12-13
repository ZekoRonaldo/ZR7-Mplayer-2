package com.example.audioplayer

import com.example.audioplayer.domain.PlaylistAdd
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What happens when a track is added to a playlist.
 *
 * The duplicate case is the one that matters: the same track twice in one playlist is a mistake he
 * would only notice much later, so it is reported instead of added.
 */
class PlaylistAddTest {

    @Test
    fun `a new entry goes after the last one`() {
        assertEquals(4, PlaylistAdd.nextPosition(listOf(0, 1, 2, 3)))
    }

    @Test
    fun `an entry goes at the start of an empty playlist`() {
        assertEquals(0, PlaylistAdd.nextPosition(emptyList()))
    }

    @Test
    fun `positions that are not in order still append after the highest`() {
        assertEquals(9, PlaylistAdd.nextPosition(listOf(7, 1, 8)))
    }

    @Test
    fun `a track already in the playlist is reported rather than added`() {
        assertEquals(PlaylistAdd.Outcome.ALREADY_THERE, PlaylistAdd.outcome(alreadyIn = true))
        assertEquals(PlaylistAdd.Outcome.ADDED, PlaylistAdd.outcome(alreadyIn = false))
    }

    @Test
    fun `the message names the playlist`() {
        assertEquals(
            "Added to Late night",
            PlaylistAdd.message(PlaylistAdd.Outcome.ADDED, "Late night")
        )
        assertEquals(
            "Already in Late night",
            PlaylistAdd.message(PlaylistAdd.Outcome.ALREADY_THERE, "Late night")
        )
    }
}

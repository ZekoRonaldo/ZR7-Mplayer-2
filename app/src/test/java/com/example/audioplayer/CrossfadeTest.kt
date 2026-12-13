package com.example.audioplayer

import com.example.audioplayer.domain.Crossfade
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The fade between tracks.
 *
 * The two things that matter: the middle of a track is untouched, and the volume reaches zero at
 * the end rather than cutting from full.
 */
class CrossfadeTest {

    @Test
    fun `the middle of a track is at full volume`() {
        assertEquals(1f, Crossfade.volumeFor(120_000, 240_000, fadeOutMs = 5_000, fadeInMs = 5_000))
    }

    @Test
    fun `the start of a track comes up from silence`() {
        assertEquals(0f, Crossfade.volumeFor(0, 240_000, fadeOutMs = 5_000, fadeInMs = 5_000))
        assertEquals(0.5f, Crossfade.volumeFor(2_500, 240_000, fadeOutMs = 5_000, fadeInMs = 5_000))
    }

    @Test
    fun `the end of a track comes down to silence`() {
        assertEquals(0f, Crossfade.volumeFor(240_000, 240_000, fadeOutMs = 5_000, fadeInMs = 5_000))
        assertEquals(0.5f, Crossfade.volumeFor(237_500, 240_000, fadeOutMs = 5_000, fadeInMs = 5_000))
    }

    @Test
    fun `no fade leaves the volume alone`() {
        assertEquals(1f, Crossfade.volumeFor(0, 240_000, fadeOutMs = 0, fadeInMs = 0))
        assertEquals(1f, Crossfade.volumeFor(240_000, 240_000, fadeOutMs = 0, fadeInMs = 0))
    }

    @Test
    fun `a track with no known length is not faded`() {
        assertEquals(1f, Crossfade.volumeFor(1_000, 0, fadeOutMs = 5_000, fadeInMs = 5_000))
    }

    @Test
    fun `a very short track still stays inside silence and full volume`() {
        val volume = Crossfade.volumeFor(500, 1_000, fadeOutMs = 5_000, fadeInMs = 5_000)
        assertTrue(volume in 0f..1f)
    }
}

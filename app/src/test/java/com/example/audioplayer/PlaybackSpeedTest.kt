package com.example.audioplayer

import com.example.audioplayer.domain.PlaybackSpeed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The speed labels and the rule that a session always starts at normal speed.
 *
 * A speed left on from last time is the kind of thing nobody notices until a track sounds wrong, so
 * the value only ever lives for the session.
 */
class PlaybackSpeedTest {

    @Test
    fun `normal speed is labelled plainly`() {
        assertEquals("1x", PlaybackSpeed.label(1.0f))
    }

    @Test
    fun `a slower speed keeps its decimal`() {
        assertEquals("0.75x", PlaybackSpeed.label(0.75f))
    }

    @Test
    fun `a faster speed keeps its decimal`() {
        assertEquals("1.25x", PlaybackSpeed.label(1.25f))
    }

    @Test
    fun `double speed has no decimal`() {
        assertEquals("2x", PlaybackSpeed.label(2.0f))
    }

    @Test
    fun `an odd value lands on the nearest allowed speed`() {
        assertEquals(1.25f, PlaybackSpeed.clamp(1.2f))
        assertEquals(0.5f, PlaybackSpeed.clamp(0.1f))
        assertEquals(2.0f, PlaybackSpeed.clamp(9f))
    }

    @Test
    fun `only normal speed counts as unaltered`() {
        assertFalse(PlaybackSpeed.isAltered(1.0f))
        assertTrue(PlaybackSpeed.isAltered(1.25f))
    }
}

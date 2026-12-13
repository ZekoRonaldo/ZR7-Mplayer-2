package com.example.audioplayer

import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.domain.PlaybackOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The repeat cycle and the labels the transport row shows.
 *
 * The cycle is the part that is easy to get wrong: three states that wrap, and "one" has to be
 * reachable, because that is the mode a listener uses for a single track.
 */
class PlaybackOptionsTest {

    @Test
    fun `repeat cycles off, all, one and back to off`() {
        assertEquals(PlaybackController.REPEAT_ALL, PlaybackOptions.nextRepeatMode(PlaybackController.REPEAT_OFF))
        assertEquals(PlaybackController.REPEAT_ONE, PlaybackOptions.nextRepeatMode(PlaybackController.REPEAT_ALL))
        assertEquals(PlaybackController.REPEAT_OFF, PlaybackOptions.nextRepeatMode(PlaybackController.REPEAT_ONE))
    }

    @Test
    fun `an unknown mode falls back to off`() {
        assertEquals(PlaybackController.REPEAT_OFF, PlaybackOptions.nextRepeatMode(-1))
    }

    @Test
    fun `every mode has a label of its own`() {
        val labels = listOf(
            PlaybackOptions.repeatLabel(PlaybackController.REPEAT_OFF),
            PlaybackOptions.repeatLabel(PlaybackController.REPEAT_ALL),
            PlaybackOptions.repeatLabel(PlaybackController.REPEAT_ONE)
        )
        assertEquals(labels.size, labels.toSet().size)
    }

    @Test
    fun `only off leaves the repeat button unaccented`() {
        assertFalse(PlaybackOptions.repeatIsActive(PlaybackController.REPEAT_OFF))
        assertTrue(PlaybackOptions.repeatIsActive(PlaybackController.REPEAT_ALL))
        assertTrue(PlaybackOptions.repeatIsActive(PlaybackController.REPEAT_ONE))
    }
}

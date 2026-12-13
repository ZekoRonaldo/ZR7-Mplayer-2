package com.example.audioplayer

import com.example.audioplayer.domain.SleepFade
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The shape of the sleep timer fade.
 *
 * The point of the fade is that nobody is startled by the music stopping, so the volume has to be
 * full until the window opens and reach silence exactly at zero, not before and not after.
 */
class SleepFadeTest {

    @Test
    fun `full volume while the fade window is still far away`() {
        assertEquals(1f, SleepFade.volumeFor(60, 10))
    }

    @Test
    fun `full volume at the very start of the window`() {
        assertEquals(1f, SleepFade.volumeFor(10, 10))
    }

    @Test
    fun `half volume halfway through the window`() {
        assertEquals(0.5f, SleepFade.volumeFor(5, 10))
    }

    @Test
    fun `silent at zero`() {
        assertEquals(0f, SleepFade.volumeFor(0, 10))
    }

    @Test
    fun `silent past zero rather than negative`() {
        assertEquals(0f, SleepFade.volumeFor(-4, 10))
    }

    @Test
    fun `a timer with no fade keeps full volume`() {
        assertEquals(1f, SleepFade.volumeFor(0, 0))
    }
}

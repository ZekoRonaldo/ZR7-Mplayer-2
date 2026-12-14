package com.example.audioplayer

import com.example.audioplayer.ui.Motion
import org.junit.Test
import kotlin.test.assertEquals

/**
 * The rule every animation in the app is held to: it moves only when the system is moving, and it
 * never asks for a duration that would make Compose misbehave.
 */
class MotionTest {

    @Test
    fun `a duration is the one asked for when the system animates`() {
        assertEquals(220, Motion.durationMs(Motion.TRACK_CHANGE_MS))
    }

    @Test
    fun `reduced motion means no duration at all`() {
        assertEquals(0, Motion.durationMs(Motion.TRACK_CHANGE_MS, enabled = false))
    }

    @Test
    fun `a negative duration is never handed to an animation`() {
        assertEquals(0, Motion.durationMs(-50))
    }

    @Test
    fun `the track change is short enough not to feel slow`() {
        assertEquals(true, Motion.TRACK_CHANGE_MS in 120..300)
    }

    @Test
    fun `the playing row eases faster than a track change`() {
        assertEquals(true, Motion.ROW_FOCUS_MS in 100..200)
        assertEquals(true, Motion.ROW_FOCUS_MS < Motion.TRACK_CHANGE_MS)
    }

    @Test
    fun `the playing row does not move at all under reduced motion`() {
        assertEquals(0, Motion.durationMs(Motion.ROW_FOCUS_MS, enabled = false))
    }

    @Test
    fun `a row artwork change is short and never outlasts the track change`() {
        assertEquals(true, Motion.ARTWORK_MS in 120..300)
        assertEquals(true, Motion.ARTWORK_MS <= Motion.TRACK_CHANGE_MS)
        assertEquals(0, Motion.durationMs(Motion.ARTWORK_MS, enabled = false))
    }
}

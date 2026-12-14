package com.example.audioplayer

import com.example.audioplayer.domain.VisualizerGate
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The visualiser follows the music and nothing else: it captures while audio plays, and stops for
 * every reason that means there is nothing to draw.
 */
class VisualizerGateTest {

    @Test
    fun `capture runs while audio plays on a real session with permission`() {
        assertTrue(VisualizerGate.shouldCapture(permitted = true, playing = true, sessionId = 42))
    }

    @Test
    fun `no permission means no capture, whatever else is true`() {
        assertFalse(VisualizerGate.shouldCapture(permitted = false, playing = true, sessionId = 42))
    }

    @Test
    fun `paused music is not captured`() {
        assertFalse(VisualizerGate.shouldCapture(permitted = true, playing = false, sessionId = 42))
    }

    @Test
    fun `a player without an audio session yet is not captured`() {
        assertFalse(VisualizerGate.shouldCapture(permitted = true, playing = true, sessionId = 0))
    }
}

package com.example.audioplayer

import com.example.audioplayer.audio.needsRebind
import com.example.audioplayer.audio.waveformAmplitudes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The visualizer only draws what the audio session gives it. It has to attach to the session the
 * player really uses, which only exists once playback has started, and the captured bytes have to
 * become amplitudes around a zero line rather than around the middle of the canvas.
 */
class VisualizerBindingTest {

    @Test
    fun aRealSessionIsAttached() {
        assertTrue(needsRebind(boundSessionId = 0, requestedSessionId = 7))
        assertTrue(needsRebind(boundSessionId = 7, requestedSessionId = 9))
    }

    @Test
    fun theSameSessionIsNotAttachedTwice() {
        assertFalse(needsRebind(boundSessionId = 7, requestedSessionId = 7))
    }

    @Test
    fun sessionZeroIsNeverAttached() {
        assertFalse(needsRebind(boundSessionId = 0, requestedSessionId = 0))
        assertFalse(needsRebind(boundSessionId = 7, requestedSessionId = 0))
    }

    @Test
    fun silenceSitsOnTheZeroLine() {
        val amplitudes = waveformAmplitudes(ByteArray(4) { 0x80.toByte() })

        assertTrue(amplitudes.all { it == 0f })
    }

    @Test
    fun capturedBytesBecomeSignedAmplitudes() {
        val amplitudes = waveformAmplitudes(byteArrayOf(0, 255.toByte(), 0x80.toByte()))

        assertEquals(-1f, amplitudes[0], 0.001f)
        assertEquals(0.992f, amplitudes[1], 0.001f)
        assertEquals(0f, amplitudes[2], 0.001f)
    }

    @Test
    fun anEmptyCaptureDrawsNothing() {
        assertEquals(0, waveformAmplitudes(ByteArray(0)).size)
    }
}

package com.example.audioplayer

import com.example.audioplayer.audio.WaveformTap
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The shape the card draws when the samples come from our own tap rather than the platform.
 *
 * Silence has to sit on the centre line, a loud sample has to move away from it, and a reset has to
 * leave the card empty, or a new track starts with the last one's shape.
 */
class WaveformTapTest {

    private fun pcm(vararg samples: Short): ByteBuffer {
        val buffer = ByteBuffer.allocate(samples.size * 2)
        samples.forEach { buffer.put((it.toInt() and 0xFF).toByte()); buffer.put((it.toInt() shr 8).toByte()) }
        buffer.flip()
        return buffer
    }

    @Test
    fun `silence draws a flat line on the centre`() {
        WaveformTap.reset()
        WaveformTap.accept(pcm(*ShortArray(256) { 0 }))
        val frame = WaveformTap.waveform.value
        assertEquals(WaveformTap.POINTS, frame.size)
        assertTrue(frame.all { it == 128.toByte() })
        assertEquals(1, WaveformTap.frameCount())
    }

    @Test
    fun `a loud sample moves away from the centre`() {
        WaveformTap.reset()
        WaveformTap.accept(pcm(*ShortArray(256) { Short.MAX_VALUE }))
        val frame = WaveformTap.waveform.value
        assertTrue(frame.all { it == 255.toByte() })
    }

    @Test
    fun `a reset empties the card`() {
        WaveformTap.reset()
        WaveformTap.accept(pcm(*ShortArray(256) { 0 }))
        WaveformTap.reset()
        assertEquals(0, WaveformTap.waveform.value.size)
        assertEquals(0, WaveformTap.frameCount())
    }

    @Test
    fun `a buffer too short to hold one point draws nothing`() {
        WaveformTap.reset()
        WaveformTap.accept(pcm(0))
        assertEquals(0, WaveformTap.frameCount())
    }
}

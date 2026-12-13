package com.example.audioplayer

import com.example.audioplayer.domain.VisualizerStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The stored visualiser style has to survive a restart, and a value from a build that offered a
 * style we no longer draw has to land on one we do.
 */
class VisualizerStyleTest {

    @Test
    fun `every style has a name of its own`() {
        val names = VisualizerStyle.values().map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun `every style has a label of its own`() {
        val labels = VisualizerStyle.values().map { it.label }
        assertEquals(labels.size, labels.toSet().size)
        assertTrue(labels.none { it.isBlank() })
    }

    @Test
    fun `a stored name resolves back to its style`() {
        VisualizerStyle.values().forEach { style ->
            assertEquals(style, VisualizerStyle.fromName(style.name))
        }
    }

    @Test
    fun `nothing stored means bars`() {
        assertEquals(VisualizerStyle.BARS, VisualizerStyle.fromName(null))
    }

    @Test
    fun `an unknown stored name falls back to bars`() {
        assertEquals(VisualizerStyle.BARS, VisualizerStyle.fromName("spectrogram"))
    }
}

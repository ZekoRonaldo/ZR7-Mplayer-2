package com.example.audioplayer

import com.example.audioplayer.domain.EqualizerPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerPresetTest {

    @Test
    fun builtInPresetsAreOffered() {
        assertTrue("the equalizer screen needs at least one preset", EqualizerPreset.BUILT_IN.isNotEmpty())
    }

    @Test
    fun builtInPresetNamesAreUnique() {
        val names = EqualizerPreset.BUILT_IN.map { it.name }
        assertEquals("preset names are the chip labels, so they must not repeat", names.size, names.toSet().size)
    }

    @Test
    fun builtInBandLevelsStayInsideTheEffectRange() {
        EqualizerPreset.BUILT_IN.forEach { preset ->
            assertTrue("${preset.name} needs band levels", preset.bandLevels.isNotEmpty())
            preset.bandLevels.forEach { level ->
                assertTrue("${preset.name} level $level is outside -1500..1500", level in -1500..1500)
            }
        }
    }

    @Test
    fun builtInBassBoostStaysInsideTheEffectRange() {
        EqualizerPreset.BUILT_IN.forEach { preset ->
            assertTrue("${preset.name} bass boost ${preset.bassBoost} is outside 0..1000", preset.bassBoost in 0..1000)
        }
    }

    @Test
    fun everyPresetListsTheSameNumberOfBands() {
        val sizes = EqualizerPreset.BUILT_IN.map { it.bandLevels.size }.toSet()
        assertEquals("presets share one band layout so switching between them is comparable", 1, sizes.size)
    }
}

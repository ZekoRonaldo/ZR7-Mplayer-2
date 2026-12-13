package com.example.audioplayer.domain

data class EqualizerPreset(
    val id: Long = 0,
    val name: String,
    val bandLevels: List<Int>, // one value per EQ band (millibels)
    val bassBoost: Int = 0,
    val reverbPreset: Int = 0, // EnvironmentalReverb preset
    val isSystem: Boolean = false
) {
    companion object {
        /**
         * The presets the equaliser screen offers.
         *
         * Five band levels each, in millibels, ordered low to high frequency. Devices with more
         * bands than a preset lists keep the remaining bands flat, which is what
         * [com.example.audioplayer.audio.AudioEffectController.applyPreset] does.
         */
        val BUILT_IN: List<EqualizerPreset> = listOf(
            EqualizerPreset(name = "Flat", bandLevels = listOf(0, 0, 0, 0, 0)),
            EqualizerPreset(name = "Bass boost", bandLevels = listOf(600, 400, 0, -100, -200), bassBoost = 800),
            EqualizerPreset(name = "Vocal", bandLevels = listOf(-200, 0, 400, 300, 100)),
            EqualizerPreset(name = "Rock", bandLevels = listOf(400, 200, -100, 200, 400)),
            EqualizerPreset(name = "Jazz", bandLevels = listOf(300, 100, 0, 100, 300)),
            EqualizerPreset(name = "Treble boost", bandLevels = listOf(-200, -100, 0, 400, 600)),
            EqualizerPreset(name = "Pop", bandLevels = listOf(-100, 200, 400, 200, -100)),
            EqualizerPreset(name = "Classical", bandLevels = listOf(400, 200, -100, 200, 400), reverbPreset = 4),
            EqualizerPreset(name = "Electronic", bandLevels = listOf(500, 300, -100, 300, 500), bassBoost = 400),
            EqualizerPreset(name = "Acoustic", bandLevels = listOf(200, 100, 200, 300, 200)),
            EqualizerPreset(name = "Loudness", bandLevels = listOf(600, 0, -100, 0, 600), bassBoost = 500),
            EqualizerPreset(name = "Podcast", bandLevels = listOf(-400, -100, 500, 400, -100)),
            EqualizerPreset(name = "Night", bandLevels = listOf(-200, 100, 300, 100, -200), bassBoost = 300)
        )
    }
}

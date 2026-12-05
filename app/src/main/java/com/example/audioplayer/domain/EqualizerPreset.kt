package com.example.audioplayer.domain

data class EqualizerPreset(
    val id: Long = 0,
    val name: String,
    val bandLevels: List<Int>, // one value per EQ band (millibels)
    val bassBoost: Int = 0,
    val reverbPreset: Int = 0, // EnvironmentalReverb preset
    val isSystem: Boolean = false
)
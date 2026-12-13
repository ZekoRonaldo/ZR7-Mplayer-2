package com.example.audioplayer.domain

/**
 * The ways the visualiser card can draw the same tapped audio.
 *
 * They differ in shape and motion, not in colour: every one of them draws in the theme accent, so
 * the choice is about how the sound moves rather than about a palette.
 */
enum class VisualizerStyle(val label: String) {

    /** Discrete bars hanging from the centre line, the shape the card shipped with. */
    BARS("Bars"),

    /** The same bars mirrored above and below the line, so the card reads as one waveform. */
    MIRROR("Mirror"),

    /** A smooth filled envelope instead of discrete bars, so the motion flows rather than steps. */
    ENVELOPE("Envelope"),

    /** A ring of spokes whose lengths follow the audio, turning as it plays. */
    RADIAL("Radial");

    companion object {
        /** The stored style, or [BARS] when nothing has been chosen or the value is unknown. */
        fun fromName(name: String?): VisualizerStyle =
            values().firstOrNull { it.name == name } ?: BARS
    }
}

package com.example.audioplayer.domain

import com.example.audioplayer.audio.PlaybackController

/**
 * The repeat and shuffle rules, kept away from the player so they can be tested on their own.
 *
 * Repeat is a three-state cycle: off, all, one, back to off. Shuffle is a plain switch, and the
 * track that is playing keeps playing when it is turned on, because the player only changes the
 * order of what comes next.
 */
object PlaybackOptions {

    /** The mode after [current]: off, all, one, off. */
    fun nextRepeatMode(current: Int): Int = when (current) {
        PlaybackController.REPEAT_OFF -> PlaybackController.REPEAT_ALL
        PlaybackController.REPEAT_ALL -> PlaybackController.REPEAT_ONE
        else -> PlaybackController.REPEAT_OFF
    }

    /** What the repeat button says, for the accessibility label and the on-screen state. */
    fun repeatLabel(mode: Int): String = when (mode) {
        PlaybackController.REPEAT_ALL -> "Repeat all"
        PlaybackController.REPEAT_ONE -> "Repeat one"
        else -> "Repeat off"
    }

    /** True when the mode draws the accent, which is every mode except off. */
    fun repeatIsActive(mode: Int): Boolean = mode != PlaybackController.REPEAT_OFF
}

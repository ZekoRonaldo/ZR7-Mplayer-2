package com.example.audioplayer.domain

/**
 * The speeds playback can run at, and what to call them.
 *
 * The list is deliberately short and ordinary: speeds people actually use, not every value the
 * player would accept. The current speed lives for the session only, so opening the app again is
 * always normal speed rather than whatever he left it at.
 */
object PlaybackSpeed {

    val CHOICES = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    const val NORMAL = 1.0f

    /** The nearest allowed speed, so a value from anywhere lands on something he can pick. */
    fun clamp(speed: Float): Float =
        CHOICES.minByOrNull { kotlin.math.abs(it - speed) } ?: NORMAL

    /** "1x", "0.75x", "1.25x": the trailing zeros a float would print are dropped. */
    fun label(speed: Float): String {
        val value = clamp(speed)
        val text = if (value == value.toInt().toFloat()) {
            value.toInt().toString()
        } else {
            value.toString().trimEnd('0').trimEnd('.')
        }
        return text + "x"
    }

    /** Whether playback is running at something other than normal speed. */
    fun isAltered(speed: Float): Boolean = clamp(speed) != NORMAL
}

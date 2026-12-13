package com.example.audioplayer.domain

/**
 * How loud playback should be with a given number of seconds left on a fading sleep timer.
 *
 * Kept apart from the timer itself so the shape of the fade can be checked without an Android
 * player: full volume until the fade window opens, a straight line down through it, silence at
 * zero.
 */
object SleepFade {

    fun volumeFor(remainingSeconds: Long, fadeSeconds: Int): Float {
        if (fadeSeconds <= 0) return 1f
        if (remainingSeconds <= 0L) return 0f
        if (remainingSeconds >= fadeSeconds.toLong()) return 1f
        return remainingSeconds.toFloat() / fadeSeconds
    }
}

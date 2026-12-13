package com.example.audioplayer.domain

/**
 * The volume between two tracks: down at the end of one, up at the start of the next.
 *
 * This is a fade out and a fade in, not an overlap. An overlap needs two players holding two tracks
 * at once, which this app does not do, so the curve here is honest about what it is: the ending
 * track comes down and the next one comes up, with a moment of near silence between them.
 */
object Crossfade {

    /**
     * How loud to play at [positionMs] of a track that lasts [durationMs].
     *
     * Full volume in the middle, a straight line down through the last [fadeOutMs] and a straight
     * line up through the first [fadeInMs]. A zero length on either side turns that side off.
     */
    fun volumeFor(positionMs: Long, durationMs: Long, fadeOutMs: Int, fadeInMs: Int): Float {
        if (durationMs <= 0L) return 1f
        var volume = 1f
        if (fadeInMs > 0 && positionMs < fadeInMs) {
            volume = (positionMs.toFloat() / fadeInMs).coerceIn(0f, 1f)
        }
        if (fadeOutMs > 0) {
            val remaining = durationMs - positionMs
            if (remaining < fadeOutMs) {
                volume = minOf(volume, (remaining.toFloat() / fadeOutMs).coerceIn(0f, 1f))
            }
        }
        return volume.coerceIn(0f, 1f)
    }
}

package com.example.audioplayer.domain

/**
 * When a play is worth counting.
 *
 * Counting every position update would turn one listen into hundreds, and counting on pause would
 * count a track he skipped. A play is counted when playback starts on a track that is not the one
 * already counted, which is also what keeps a resume from counting the same track twice.
 */
object PlayCounts {

    fun trackToCount(state: PlaybackState, lastCountedTrackId: Long): Long? = when (state) {
        is PlaybackState.Playing ->
            state.track.id.takeIf { it != 0L && it != lastCountedTrackId }
        else -> null
    }
}

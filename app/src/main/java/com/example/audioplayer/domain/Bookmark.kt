package com.example.audioplayer.domain

/**
 * A place in a track, kept so he can come back to it.
 *
 * Long mixes, lectures and concerts are the reason this exists: a track is not always something to
 * play from the beginning. A bookmark belongs to the file, by path, the same way a correction does,
 * so it survives a rescan.
 */
data class Bookmark(
    val id: String,
    val trackPath: String,
    val positionMs: Long,
    val label: String,
    val createdAt: Long
) {
    val positionLabel: String get() = Bookmarks.timeLabel(positionMs)
    val displayLabel: String get() = label.ifBlank { positionLabel }
}

object Bookmarks {

    /** Two bookmarks closer together than this are the same place, not two. */
    const val SAME_PLACE_MS = 2_000L

    /** Minutes and seconds, and hours when the track is long enough to need them. */
    fun timeLabel(positionMs: Long): String {
        val safe = positionMs.coerceAtLeast(0L)
        val totalSeconds = safe / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            hours.toString() + ":" + pad(minutes) + ":" + pad(seconds)
        } else {
            minutes.toString() + ":" + pad(seconds)
        }
    }

    fun forTrack(bookmarks: List<Bookmark>, trackPath: String): List<Bookmark> =
        bookmarks.filter { it.trackPath == trackPath }.sortedBy { it.positionMs }

    fun isSamePlace(existing: List<Bookmark>, trackPath: String, positionMs: Long): Boolean =
        existing.any {
            it.trackPath == trackPath && kotlin.math.abs(it.positionMs - positionMs) < SAME_PLACE_MS
        }

    private fun pad(value: Long): String = if (value < 10) "0" + value else value.toString()
}

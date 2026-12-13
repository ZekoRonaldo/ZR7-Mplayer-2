package com.example.audioplayer.domain

/**
 * The orders the library can be shown in.
 *
 * Kept pure and separate from the screen so each order can be checked against a list of tracks
 * without a database or a device.
 */
object LibrarySort {

    enum class Order(val label: String, val stored: String) {
        ARTIST("Artist", "artist"),
        ALBUM("Album", "album"),
        TITLE("Title", "title"),
        RECENTLY_ADDED("Recently added", "recent"),
        MOST_PLAYED("Most played", "most-played");

        companion object {
            /** The order saved last time, or artist when there is nothing usable stored. */
            fun fromStored(value: String?): Order =
                values().firstOrNull { it.stored == value } ?: ARTIST
        }
    }

    fun apply(tracks: List<Track>, order: Order): List<Track> = when (order) {
        Order.ARTIST -> tracks.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.album }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.title }
        )
        Order.ALBUM -> tracks.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.album }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.title }
        )
        Order.TITLE -> tracks.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.title }
        )
        // Newest first, which is the order a scan adds them in.
        Order.RECENTLY_ADDED -> tracks.sortedByDescending { track: Track -> track.dateAdded }
        // Most played first, and among equals the one played most recently.
        Order.MOST_PLAYED -> tracks.sortedWith(
            compareByDescending<Track> { track -> track.playCount }
                .thenByDescending { track -> track.lastPlayedAt }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { track -> track.title }
        )
    }
}

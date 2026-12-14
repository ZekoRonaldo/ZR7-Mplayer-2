package com.example.audioplayer.domain

/**
 * Shuffling that keeps an album or an artist together instead of cutting across them.
 *
 * Plain shuffle picks the next track at random from the whole library, which is how a shuffle ends
 * up playing track two of an album, then something from a different decade, then track five. This
 * shuffles the things that belong together and plays them in order, so a shuffle sounds like
 * somebody choosing records rather than a dice roll.
 *
 * Nothing here is stored: a session is a value the caller keeps for as long as it is playing, and a
 * fresh session is a fresh order.
 */
object SmartShuffle {

    enum class Mode(val id: String, val label: String) {
        OFF("off", "Off"),
        TRACKS("tracks", "Shuffle tracks"),
        ALBUMS("albums", "Shuffle albums"),
        ARTISTS("artists", "Shuffle artists");

        companion object {
            fun of(id: String?): Mode = values().firstOrNull { it.id == id } ?: OFF
        }
    }

    /**
     * One shuffle, in the order it will play.
     *
     * [startWith] is the track he actually tapped: it goes first whatever the shuffle decided, so
     * tapping a track always plays that track.
     */
    fun order(
        tracks: List<Track>,
        mode: Mode,
        startWith: Track? = null,
        random: java.util.Random = java.util.Random()
    ): List<Track> {
        if (tracks.isEmpty()) return emptyList()
        val ordered = when (mode) {
            Mode.OFF -> tracks
            Mode.TRACKS -> tracks.shuffled(random)
            Mode.ALBUMS -> grouped(tracks) { albumKey(it) }.shuffled(random).flatten()
            Mode.ARTISTS -> grouped(tracks) { artistKey(it) }.shuffled(random).flatten()
        }
        if (startWith == null) return ordered
        val index = ordered.indexOfFirst { it.id == startWith.id }
        if (index <= 0) return ordered
        return ordered.drop(index) + ordered.take(index)
    }

    /**
     * Groups that stay together, in the order they already have.
     *
     * An album keeps its own track order, which is the order the library already sorts it into, so
     * a shuffled album still plays from its first track to its last.
     */
    private fun grouped(tracks: List<Track>, key: (Track) -> String): List<List<Track>> =
        tracks.groupBy(key).values.toList()

    /** Albums are told apart by their name and the artist, the same way the library tells them apart. */
    private fun albumKey(track: Track): String =
        LibraryNames.album(track.album, track.relativePath, track.filePath).name + "|" +
            LibraryNames.artist(track.artist, track.relativePath, track.filePath).name

    private fun artistKey(track: Track): String =
        LibraryNames.artist(track.artist, track.relativePath, track.filePath).name
}

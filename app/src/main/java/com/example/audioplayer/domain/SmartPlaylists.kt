package com.example.audioplayer.domain

/**
 * The lists that build themselves from what he actually does.
 *
 * Nothing here is saved and nothing is edited: each list is worked out from the tracks that are
 * already loaded, so there is no second index to keep in step with the scan and no rules table to
 * migrate. Play counts and the date a file was added are on every track row already.
 */
object SmartPlaylists {

    /** How many tracks a time-based list holds. A list he cannot finish is not a list. */
    const val LIMIT = 100

    enum class Kind(val id: String, val label: String, val description: String) {
        MOST_PLAYED(
            "most_played",
            "Most played",
            "The tracks you have played most, counted from your own listening."
        ),
        RECENTLY_ADDED(
            "recently_added",
            "Recently added",
            "The newest files in your library, by the date the scan read from the file."
        ),
        NEVER_PLAYED(
            "never_played",
            "Never played",
            "Everything you have not played yet, in alphabetical order."
        ),
        TOP_RATED(
            "top_rated",
            "Highest rated",
            "The tracks you rated, best first. Nothing here until you rate something."
        ),
        BY_ARTIST(
            "by_artist",
            "By artist",
            "Every artist in your library. Open one to see the tracks of theirs you have."
        );

        companion object {
            fun of(id: String?): Kind? = values().firstOrNull { it.id == id }
        }
    }

    /** The tracks for one list, or an empty list when there is nothing to show yet. */
    fun tracks(kind: Kind, tracks: List<Track>): List<Track> = when (kind) {
        Kind.MOST_PLAYED -> mostPlayed(tracks)
        Kind.RECENTLY_ADDED -> recentlyAdded(tracks)
        Kind.NEVER_PLAYED -> neverPlayed(tracks)
        Kind.TOP_RATED -> topRated(tracks)
        Kind.BY_ARTIST -> emptyList()
    }

    fun mostPlayed(tracks: List<Track>, limit: Int = LIMIT): List<Track> =
        tracks
            .filter { it.playCount > 0 }
            .sortedWith(
                compareByDescending<Track> { it.playCount }
                    .thenByDescending { it.lastPlayedAt }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            .take(limit)

    fun recentlyAdded(tracks: List<Track>, limit: Int = LIMIT): List<Track> =
        tracks
            .sortedWith(
                compareByDescending<Track> { it.dateAdded }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            .take(limit)

    fun neverPlayed(tracks: List<Track>, limit: Int = LIMIT): List<Track> =
        tracks
            .filter { it.playCount == 0 }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            .take(limit)

    /** The tracks he rated, best first, with the unrated ones left out. */
    fun topRated(tracks: List<Track>, limit: Int = LIMIT): List<Track> =
        tracks
            .filter { it.rating > 0 }
            .sortedWith(
                compareByDescending<Track> { it.rating }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            .take(limit)

    /** What the list says when it has nothing in it, or null when there is something to show. */
    fun emptyMessage(kind: Kind, total: Int, shown: Int): String? {
        if (shown > 0) return null
        return when (kind) {
            Kind.MOST_PLAYED -> "Nothing played yet. Play a few tracks and this list fills itself."
            Kind.RECENTLY_ADDED -> "No tracks in the library yet."
            Kind.NEVER_PLAYED -> if (total == 0) {
                "No tracks in the library yet."
            } else {
                "Every track in your library has been played at least once."
            }
            Kind.TOP_RATED -> "Nothing rated yet. Rate a track from its menu and it appears here."
            Kind.BY_ARTIST -> if (total == 0) "No tracks in the library yet." else null
        }
    }
}

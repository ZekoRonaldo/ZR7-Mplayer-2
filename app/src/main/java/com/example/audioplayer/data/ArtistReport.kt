package com.example.audioplayer.data

/**
 * How much of a scanned library has no artist, and which kind of missing it is.
 *
 * The app shows "Unknown artist" for a row MediaStore had no artist for, but that one label hides
 * four different problems, and they need different work to fix. Counting them separately is what
 * decides whether the next step is reading the file's own tags or inferring from the file name.
 */
data class ArtistReport(
    val scanned: Int = 0,
    val missingArtist: Int = 0,
    val albumArtistOnly: Int = 0,
    val titleOnly: Int = 0,
    val noTagsAtAll: Int = 0
) {

    /** The one line the library shows after a scan, or null when every row has an artist. */
    fun summary(): String? {
        if (scanned == 0 || missingArtist == 0) return null
        val parts = buildList {
            if (albumArtistOnly > 0) {
                add("$albumArtistOnly carry one in the album-artist field")
            }
            if (titleOnly > 0) {
                add("$titleOnly have a title but no artist")
            }
            if (noTagsAtAll > 0) {
                add("$noTagsAtAll have nothing to read")
            }
        }
        val detail = if (parts.isEmpty()) "" else ": " + parts.joinToString(", ")
        return "$missingArtist of $scanned tracks have no artist tag$detail."
    }

    enum class Cause {
        /** MediaStore had a real artist. Nothing to do. */
        HAS_ARTIST,

        /** No artist, but an album artist: the name is in the file, in a field we do not read yet. */
        ALBUM_ARTIST_ONLY,

        /** No artist and no album artist, but a title: the file has tags, just not this one. */
        TITLE_ONLY,

        /** No artist, no album artist and no title: nothing to read, so the file name is all there is. */
        NO_TAGS
    }

    companion object {

        val EMPTY = ArtistReport()

        /** What the platform writes when it has no artist, in place of NULL on some builds. */
        private val UNKNOWN = setOf("<unknown>", "unknown", "")

        /** True when the value carries no artist, whether it is null, blank or the platform's word. */
        fun isMissing(value: String?): Boolean =
            value == null || value.trim().lowercase() in UNKNOWN

        /** Which kind of missing one row is. */
        fun causeOf(artist: String?, albumArtist: String?, title: String?): Cause = when {
            !isMissing(artist) -> Cause.HAS_ARTIST
            !isMissing(albumArtist) -> Cause.ALBUM_ARTIST_ONLY
            isMissing(title) -> Cause.NO_TAGS
            else -> Cause.TITLE_ONLY
        }

        /** Folds one scan's rows into the report the library shows. */
        fun of(causes: List<Cause>): ArtistReport = ArtistReport(
            scanned = causes.size,
            missingArtist = causes.count { it != Cause.HAS_ARTIST },
            albumArtistOnly = causes.count { it == Cause.ALBUM_ARTIST_ONLY },
            titleOnly = causes.count { it == Cause.TITLE_ONLY },
            noTagsAtAll = causes.count { it == Cause.NO_TAGS }
        )
    }
}

package com.example.audioplayer.domain

/**
 * Which album a cover belongs to, and which of several found covers is worth showing.
 *
 * A cover is looked up once per album rather than once per track, so a folder of twelve tracks
 * costs one lookup and one image. Everything here is pure, so the matching rules can be tested
 * without a network or a database.
 */
object ArtworkKey {

    /** One cover that was found somewhere, before anything has been downloaded. */
    data class Candidate(
        val id: String,
        val url: String,
        val source: String,
        val albumLabel: String,
        val artistLabel: String
    )

    const val SOURCE_ITUNES = "itunes"
    const val SOURCE_COVER_ART = "coverart"

    /**
     * The key a cover is stored under. An album with a name is keyed on the artist and the album,
     * so every track in it shares the cover. A track with no album name can only be keyed on its
     * own path.
     */
    fun albumKey(artist: String?, album: String?, path: String): String {
        val albumName = normalise(album)
        if (albumName.isEmpty()) return "path:" + path
        return "album:" + normalise(artist) + "|" + albumName
    }

    /** Lower case, punctuation and spacing removed, so "Nour El Ain" and "nour el-ain" agree. */
    fun normalise(value: String?): String {
        if (value.isNullOrBlank()) return ""
        val kept = StringBuilder()
        var lastWasSpace = false
        for (character in value.lowercase()) {
            when {
                character.isLetterOrDigit() -> {
                    kept.append(character)
                    lastWasSpace = false
                }
                !lastWasSpace && kept.isNotEmpty() -> {
                    kept.append(' ')
                    lastWasSpace = true
                }
            }
        }
        return kept.toString().trim()
    }

    /**
     * How well a found cover matches the album it was found for. An album name that matches
     * exactly is worth most, a partial one less, and the artist on top of that confirms it.
     */
    fun scoreOf(candidate: Candidate, artist: String?, album: String?): Int {
        val wantedAlbum = normalise(album)
        val wantedArtist = normalise(artist)
        val foundAlbum = normalise(candidate.albumLabel)
        val foundArtist = normalise(candidate.artistLabel)

        val albumScore = when {
            wantedAlbum.isEmpty() || foundAlbum.isEmpty() -> 0
            foundAlbum == wantedAlbum -> 100
            foundAlbum.contains(wantedAlbum) || wantedAlbum.contains(foundAlbum) -> 60
            else -> 0
        }
        if (albumScore == 0) return 0

        val artistScore = when {
            wantedArtist.isEmpty() || foundArtist.isEmpty() -> 0
            foundArtist == wantedArtist -> 40
            foundArtist.contains(wantedArtist) || wantedArtist.contains(foundArtist) -> 20
            else -> 0
        }
        return albumScore + artistScore
    }

    /**
     * The covers worth offering, best first. A cover for a different album is dropped rather than
     * shown, because a wrong cover is worse than no cover.
     */
    fun rank(candidates: List<Candidate>, artist: String?, album: String?): List<Candidate> =
        candidates
            .map { it to scoreOf(it, artist, album) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }

    /**
     * Drops the covers he has already turned down.
     *
     * The record of a rejection is kept with the album, so the same image is never offered again on
     * the next scan. A different cover for the same album is still allowed through.
     */
    fun withoutRejected(candidates: List<Candidate>, rejectedIds: Set<String>): List<Candidate> =
        candidates.filter { it.id !in rejectedIds }
}

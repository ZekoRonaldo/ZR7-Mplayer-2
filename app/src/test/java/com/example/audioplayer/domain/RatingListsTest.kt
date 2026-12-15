package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RatingListsTest {

    private fun track(id: Long, title: String, artist: String = "Someone", rating: Int = 0) =
        Track(
            id = id,
            title = title,
            artist = artist,
            album = "Album",
            durationMs = 1000L,
            filePath = "/music/" + title + ".mp3",
            rating = rating
        )

    @Test
    fun unratedTracksAreNotInTheRatedList() {
        val tracks = listOf(track(1, "A", rating = 0), track(2, "B", rating = 3))
        assertEquals(listOf(2L), SmartPlaylists.topRated(tracks).map { it.id })
    }

    @Test
    fun theBestRatingComesFirstAndTiesKeepTheirNamesInOrder() {
        val tracks = listOf(
            track(1, "Zed", artist = "A", rating = 4),
            track(2, "Anna", artist = "A", rating = 4),
            track(3, "Top", artist = "B", rating = 5)
        )
        assertEquals(listOf(3L, 2L, 1L), SmartPlaylists.topRated(tracks).map { it.id })
    }

    @Test
    fun theListIsReachableByItsKindId() {
        val kind = SmartPlaylists.Kind.of("top_rated")
        assertEquals(SmartPlaylists.Kind.TOP_RATED, kind)
        val tracks = listOf(track(1, "A", rating = 5))
        assertEquals(listOf(1L), SmartPlaylists.tracks(kind!!, tracks).map { it.id })
    }

    @Test
    fun anEmptyRatedListSaysWhyItIsEmpty() {
        assertEquals(
            "Nothing rated yet. Rate a track from its menu and it appears here.",
            SmartPlaylists.emptyMessage(SmartPlaylists.Kind.TOP_RATED, total = 10, shown = 0)
        )
        assertNull(SmartPlaylists.emptyMessage(SmartPlaylists.Kind.TOP_RATED, total = 10, shown = 3))
    }
}

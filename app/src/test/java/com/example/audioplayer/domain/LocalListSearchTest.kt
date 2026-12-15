package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalListSearchTest {

    private fun track(id: Long, title: String, artist: String = "Someone", album: String = "Something") =
        Track(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationMs = 1000L,
            filePath = "/music/" + title + ".mp3"
        )

    private val list = listOf(
        track(1, "Midnight Drive", "Nour El Aïn", "Night"),
        track(2, "Morning Walk", "Other Band", "Day"),
        track(3, "Drive Slow", "Third", "Night")
    )

    @Test
    fun emptyQueryLeavesTheListAlone() {
        assertEquals(list, LibrarySearch.narrow(list, ""))
        assertEquals(list, LibrarySearch.narrow(list, "   "))
    }

    @Test
    fun keepsTheOrderItWasGiven() {
        assertEquals(listOf(1L, 3L), LibrarySearch.narrow(list, "drive").map { it.id })
    }

    @Test
    fun matchesTitleArtistAndAlbum() {
        assertEquals(listOf(2L), LibrarySearch.narrow(list, "other band").map { it.id })
        assertEquals(listOf(1L, 3L), LibrarySearch.narrow(list, "night").map { it.id })
    }

    @Test
    fun ignoresAccentsAndCase() {
        assertEquals(listOf(1L), LibrarySearch.narrow(list, "nour el ain").map { it.id })
    }

    @Test
    fun oneTrackAgainstAQuery() {
        assertTrue(LibrarySearch.matches(list[1], "morning"))
        assertFalse(LibrarySearch.matches(list[1], "midnight"))
        assertTrue(LibrarySearch.matches(list[1], ""))
    }

    @Test
    fun aFolderNameMatchesTheSameWay() {
        assertTrue(LibrarySearch.matchesName("Road Trip", "road"))
        assertFalse(LibrarySearch.matchesName("Road Trip", "gym"))
        assertTrue(LibrarySearch.matchesName("Road Trip", ""))
    }
}

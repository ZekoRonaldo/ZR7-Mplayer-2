package com.example.audioplayer

import com.example.audioplayer.domain.Bookmark
import com.example.audioplayer.domain.Bookmarks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkTest {

    private fun bookmark(id: String, path: String, at: Long, label: String = "") =
        Bookmark(id = id, trackPath = path, positionMs = at, label = label, createdAt = 0L)

    @Test
    fun `a place is written as minutes and seconds`() {
        assertEquals("0:00", Bookmarks.timeLabel(0))
        assertEquals("1:05", Bookmarks.timeLabel(65_000))
        assertEquals("12:34", Bookmarks.timeLabel(754_000))
    }

    @Test
    fun `a long track gets hours`() {
        assertEquals("1:02:03", Bookmarks.timeLabel(3_723_000))
    }

    @Test
    fun `a negative place reads as the start`() {
        assertEquals("0:00", Bookmarks.timeLabel(-5_000))
    }

    @Test
    fun `the bookmarks of one track come in the order they are in the track`() {
        val all = listOf(
            bookmark("a", "/music/long.mp3", 900_000),
            bookmark("b", "/music/long.mp3", 60_000),
            bookmark("c", "/music/other.mp3", 30_000)
        )
        assertEquals(listOf("b", "a"), Bookmarks.forTrack(all, "/music/long.mp3").map { it.id })
    }

    @Test
    fun `a second tap at the same place is the same bookmark`() {
        val existing = listOf(bookmark("a", "/music/long.mp3", 60_000))
        assertTrue(Bookmarks.isSamePlace(existing, "/music/long.mp3", 61_000))
        assertFalse(Bookmarks.isSamePlace(existing, "/music/long.mp3", 70_000))
        assertFalse(Bookmarks.isSamePlace(existing, "/music/other.mp3", 60_000))
    }

    @Test
    fun `a bookmark with no label shows the time`() {
        assertEquals("1:05", bookmark("a", "/music/x.mp3", 65_000).displayLabel)
        assertEquals("Chorus", bookmark("a", "/music/x.mp3", 65_000, "Chorus").displayLabel)
    }
}

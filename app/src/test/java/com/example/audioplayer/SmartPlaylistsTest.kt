package com.example.audioplayer

import com.example.audioplayer.domain.SmartPlaylists
import com.example.audioplayer.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The lists that build themselves: what they take, what they leave out, and what they say when
 * there is nothing to show.
 */
class SmartPlaylistsTest {

    private fun track(
        id: Long,
        title: String,
        plays: Int = 0,
        added: Long = 0,
        lastPlayed: Long = 0
    ) = Track(
        id = id,
        title = title,
        artist = "Artist",
        album = "Album",
        durationMs = 180_000,
        filePath = "/music/$id.mp3",
        playCount = plays,
        dateAdded = added,
        lastPlayedAt = lastPlayed
    )

    @Test
    fun `most played counts what was played and leaves the rest out`() {
        val tracks = listOf(
            track(1, "One", plays = 3),
            track(2, "Two", plays = 9),
            track(3, "Three", plays = 0)
        )
        val list = SmartPlaylists.mostPlayed(tracks)
        assertEquals(listOf(2L, 1L), list.map { it.id })
    }

    @Test
    fun `the same count falls back to what was played most recently`() {
        val tracks = listOf(
            track(1, "Older", plays = 4, lastPlayed = 1_000),
            track(2, "Newer", plays = 4, lastPlayed = 5_000)
        )
        assertEquals(listOf(2L, 1L), SmartPlaylists.mostPlayed(tracks).map { it.id })
    }

    @Test
    fun `recently added is the newest first`() {
        val tracks = listOf(
            track(1, "Old", added = 100),
            track(2, "New", added = 900),
            track(3, "Middle", added = 500)
        )
        assertEquals(listOf(2L, 3L, 1L), SmartPlaylists.recentlyAdded(tracks).map { it.id })
    }

    @Test
    fun `never played holds only what has no plays, alphabetically`() {
        val tracks = listOf(
            track(1, "Zebra"),
            track(2, "Apple", plays = 2),
            track(3, "Banana")
        )
        assertEquals(listOf(3L, 1L), SmartPlaylists.neverPlayed(tracks).map { it.id })
    }

    @Test
    fun `a list stops at the limit rather than growing without end`() {
        val tracks = (1..150).map { track(it.toLong(), "Track $it", added = it.toLong()) }
        assertEquals(SmartPlaylists.LIMIT, SmartPlaylists.recentlyAdded(tracks).size)
        assertEquals(SmartPlaylists.LIMIT, SmartPlaylists.recentlyAdded(tracks, limit = 10).size)
    }

    @Test
    fun `an empty list says why it is empty`() {
        assertEquals(
            "Nothing played yet. Play a few tracks and this list fills itself.",
            SmartPlaylists.emptyMessage(SmartPlaylists.Kind.MOST_PLAYED, total = 10, shown = 0)
        )
        assertEquals(
            "Every track in your library has been played at least once.",
            SmartPlaylists.emptyMessage(SmartPlaylists.Kind.NEVER_PLAYED, total = 10, shown = 0)
        )
        assertNull(SmartPlaylists.emptyMessage(SmartPlaylists.Kind.NEVER_PLAYED, total = 10, shown = 3))
        assertTrue(
            SmartPlaylists.emptyMessage(SmartPlaylists.Kind.BY_ARTIST, total = 0, shown = 0)!!.isNotEmpty()
        )
    }

    @Test
    fun `a kind is found by the id the route carries`() {
        assertEquals(SmartPlaylists.Kind.MOST_PLAYED, SmartPlaylists.Kind.of("most_played"))
        assertNull(SmartPlaylists.Kind.of("nonsense"))
    }
}

package com.example.audioplayer

import com.example.audioplayer.domain.LibrarySort
import com.example.audioplayer.domain.Track
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The library orders.
 *
 * A sort that quietly drops a track or mixes two artists together is worse than no sort, so each
 * order is checked for the thing it promises.
 */
class LibrarySortTest {

    private fun track(id: Long, title: String, artist: String, album: String, added: Long) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000,
        filePath = "/music/$id.mp3",
        dateAdded = added
    )

    private val library = listOf(
        track(1, "Nour El Ain", "Amr Diab", "Nour El Ain", added = 30),
        track(2, "Li Beirut", "Fairuz", "Live", added = 10),
        track(3, "Bahebbak", "Amr Diab", "Amarain", added = 20)
    )

    @Test
    fun `artist order groups one artist together`() {
        val ordered = LibrarySort.apply(library, LibrarySort.Order.ARTIST)
        assertEquals(listOf("Amr Diab", "Amr Diab", "Fairuz"), ordered.map { it.artist })
    }

    @Test
    fun `artist order breaks a tie by album then title`() {
        val ordered = LibrarySort.apply(library, LibrarySort.Order.ARTIST)
        assertEquals(listOf("Amarain", "Nour El Ain", "Live"), ordered.map { it.album })
    }

    @Test
    fun `album order starts from the first album alphabetically`() {
        val ordered = LibrarySort.apply(library, LibrarySort.Order.ALBUM)
        assertEquals("Amarain", ordered.first().album)
    }

    @Test
    fun `title order ignores case`() {
        val ordered = LibrarySort.apply(library, LibrarySort.Order.TITLE)
        assertEquals(listOf("Bahebbak", "Li Beirut", "Nour El Ain"), ordered.map { it.title })
    }

    @Test
    fun `recently added puts the newest first`() {
        val ordered = LibrarySort.apply(library, LibrarySort.Order.RECENTLY_ADDED)
        assertEquals(listOf(1L, 3L, 2L), ordered.map { it.id })
    }

    @Test
    fun `no order loses a track`() {
        LibrarySort.Order.values().forEach { order ->
            assertEquals(library.size, LibrarySort.apply(library, order).size)
        }
    }

    @Test
    fun `most played puts the most played first`() {
        val played = listOf(
            track(1, "Nour El Ain", "Amr Diab", "Nour El Ain", added = 30).copy(playCount = 2),
            track(2, "Li Beirut", "Fairuz", "Live", added = 10).copy(playCount = 9),
            track(3, "Bahebbak", "Amr Diab", "Amarain", added = 20).copy(playCount = 0)
        )
        val ordered = LibrarySort.apply(played, LibrarySort.Order.MOST_PLAYED)
        assertEquals(listOf(2L, 1L, 3L), ordered.map { it.id })
    }

    @Test
    fun `an unusable stored order falls back to artist`() {
        assertEquals(LibrarySort.Order.ARTIST, LibrarySort.Order.fromStored("shuffled"))
        assertEquals(LibrarySort.Order.ALBUM, LibrarySort.Order.fromStored("album"))
        assertEquals(LibrarySort.Order.MOST_PLAYED, LibrarySort.Order.fromStored("most-played"))
    }
}

package com.example.audioplayer

import com.example.audioplayer.domain.LibrarySearch
import com.example.audioplayer.domain.Track
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * One box that reaches everything: the matching rules, the grouping, and the limits that stop one
 * letter from filling the screen.
 */
class LibrarySearchTest {

    private fun track(
        id: Long,
        title: String,
        artist: String = "Amadou Balake",
        album: String = "Live",
        folder: String = "Music/Amadou"
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 200000,
        filePath = "/storage/emulated/0/$folder/$title.mp3",
        relativePath = folder
    )

    private val library = listOf(
        track(1, "Balaya"),
        track(2, "Nour El Aïn", artist = "Amr Diab", album = "Nour El Ain"),
        track(3, "Wahashtiny", artist = "Amr Diab", album = "Live", folder = "Music/Amr Diab"),
        track(4, "Tamally Maak", artist = "Amr Diab", album = "Tamally Maak", folder = "Music/Amr Diab")
    )

    @Test
    fun `an empty query reaches nothing, so the library list is left alone`() {
        val results = LibrarySearch.search("", library, emptyList())

        assertTrue(results.isEmpty)
        assertEquals(0, results.total)
    }

    @Test
    fun `a title is found whatever its case`() {
        val results = LibrarySearch.search("BALAYA", library, emptyList())

        assertEquals(listOf("Balaya"), results.tracks.map { it.title })
    }

    @Test
    fun `an accent or a harakat is not needed to find a name`() {
        val accented = LibrarySearch.search("nour el ain", library, emptyList())
        assertEquals(listOf("Nour El Aïn"), accented.tracks.map { it.title })

        val withMarks = listOf(track(9, "واحشني", artist = "عمرو دياب", album = "ليلى"))
        assertTrue(LibrarySearch.search("واحشني", withMarks, emptyList()).tracks.isNotEmpty())
        assertTrue(LibrarySearch.search("واحشني", withMarks, emptyList()).tracks.isNotEmpty())
    }

    @Test
    fun `a track is found by its artist and by its album as well as its title`() {
        val byArtist = LibrarySearch.search("amr diab", library, emptyList())
        assertEquals(3, byArtist.tracks.size)

        val byAlbum = LibrarySearch.search("tamally", library, emptyList())
        assertEquals(listOf("Tamally Maak"), byAlbum.tracks.map { it.title })
    }

    @Test
    fun `a query that names a folder and a track returns both`() {
        val results = LibrarySearch.search("amadou", library, emptyList())

        assertEquals(listOf("Balaya"), results.tracks.map { it.title })
        assertEquals(listOf("Amadou"), results.folders.map { it.name })
    }

    @Test
    fun `albums, artists and folders come from the same groupings the browse screens use`() {
        val results = LibrarySearch.search("amr", library, emptyList())

        assertEquals(listOf("Amr Diab"), results.artists.map { it.artist })
        // An album is found through its artist as well as its own name, and a folder by its name.
        assertTrue(results.albums.isNotEmpty())
        assertTrue(results.folders.any { it.name == "Amr Diab" })
    }

    @Test
    fun `an album name on its own is found without dragging in other albums`() {
        val results = LibrarySearch.search("tamally", library, emptyList())

        assertEquals(listOf("Tamally Maak"), results.albums.map { it.album })
        assertTrue(results.artists.isEmpty())
        assertTrue(results.folders.isEmpty())
    }

    @Test
    fun `playlists are searched by name`() {
        val playlists = listOf(
            LibrarySearch.Named(1, "Late night"),
            LibrarySearch.Named(2, "Morning")
        )

        val results = LibrarySearch.search("night", library, playlists)

        assertEquals(listOf(1L), results.playlists.map { it.id })
    }

    @Test
    fun `one letter cannot flood a group`() {
        val many = (1L..40L).map { track(it, "Song $it") }

        val results = LibrarySearch.search("s", many, emptyList(), limit = 5)

        assertEquals(5, results.tracks.size)
    }

    @Test
    fun `a query that matches nothing is empty rather than everything`() {
        val results = LibrarySearch.search("zzzz", library, emptyList())

        assertTrue(results.isEmpty)
        assertFalse(results.isEmpty.not())
    }
}

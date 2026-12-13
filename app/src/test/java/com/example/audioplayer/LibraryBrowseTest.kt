package com.example.audioplayer

import com.example.audioplayer.domain.LibraryBrowse
import com.example.audioplayer.domain.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The three ways of browsing, worked out from tracks alone.
 *
 * The rules that matter: an album holds every track of it, an artist holds their albums, and the
 * folder tree matches the folders the files are actually in.
 */
class LibraryBrowseTest {

    private fun track(
        id: Long,
        title: String,
        artist: String,
        album: String,
        folder: String,
        cover: String? = null
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000,
        filePath = "/storage/emulated/0/$folder/$title.mp3",
        albumArtUri = cover,
        relativePath = folder
    )

    private val library = listOf(
        track(1, "Nour El Ain", "Amr Diab", "Nour El Ain", "Music/Amr Diab/Nour El Ain", "cover1"),
        track(2, "Bahebbak", "Amr Diab", "Amarain", "Music/Amr Diab/Amarain"),
        track(3, "Li Beirut", "Fairuz", "Live", "Music/Fairuz"),
        track(4, "Kifak Inta", "Fairuz", "Live", "Music/Fairuz")
    )

    @Test
    fun `an album holds every track of it`() {
        val live = LibraryBrowse.albums(library).first { it.album == "Live" }
        assertEquals(2, live.trackCount)
    }

    @Test
    fun `an album takes its cover from its tracks`() {
        val nour = LibraryBrowse.albums(library).first { it.album == "Nour El Ain" }
        assertEquals("cover1", nour.coverUri)
    }

    @Test
    fun `albums are alphabetical`() {
        val names = LibraryBrowse.albums(library).map { it.album }
        assertEquals(listOf("Amarain", "Live", "Nour El Ain"), names)
    }

    @Test
    fun `an artist holds their albums and their track count`() {
        val fairuz = LibraryBrowse.artists(library).first { it.artist == "Fairuz" }
        assertEquals(listOf("Live"), fairuz.albums.map { it.album })
        assertEquals(2, fairuz.trackCount)
    }

    @Test
    fun `artists are alphabetical`() {
        assertEquals(listOf("Amr Diab", "Fairuz"), LibraryBrowse.artists(library).map { it.artist })
    }

    @Test
    fun `the folder tree follows the paths the files are in`() {
        val roots = LibraryBrowse.folders(library)
        assertEquals(listOf("Music"), roots.map { it.name })
        val music = roots.first()
        assertEquals(listOf("Amr Diab", "Fairuz"), music.children.map { it.name })
        assertEquals(4, music.trackCount)
    }

    @Test
    fun `a folder holds the tracks directly in it`() {
        val music = LibraryBrowse.folders(library).first()
        val fairuz = music.children.first { it.name == "Fairuz" }
        assertEquals(2, fairuz.tracks.size)
        assertTrue(fairuz.children.isEmpty())
    }

    @Test
    fun `a track with no album still appears under a name`() {
        val loose = listOf(track(9, "Voice note", "Unknown", "", "Recordings"))
        val albums = LibraryBrowse.albums(loose)
        assertEquals("Unknown album", albums.first().album)
        assertEquals(1, albums.first().trackCount)
    }
}

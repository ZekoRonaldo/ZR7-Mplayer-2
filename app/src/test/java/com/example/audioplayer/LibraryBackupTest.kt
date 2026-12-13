package com.example.audioplayer

import com.example.audioplayer.domain.LibraryBackup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How a saved playlist entry finds its track again after a scan has rebuilt the library.
 *
 * A restore that quietly drops entries is worse than no restore, so the matching rules are checked
 * here rather than trusted.
 */
class LibraryBackupTest {

    private fun ref(path: String, title: String, durationMs: Long) =
        LibraryBackup.TrackRef(path = path, title = title, artist = "Amr Diab", durationMs = durationMs)

    @Test
    fun `an entry is found by its path`() {
        val known = listOf(
            LibraryBackup.KnownTrack("/music/a.mp3", "Nour El Ain", 240_000L),
            LibraryBackup.KnownTrack("/music/b.mp3", "Other", 200_000L)
        )
        assertEquals(0, LibraryBackup.matchIndex(ref("/music/a.mp3", "Nour El Ain", 240_000L), known))
    }

    @Test
    fun `a moved file is found by its title and length`() {
        val known = listOf(LibraryBackup.KnownTrack("/new/folder/a.mp3", "Nour El Ain", 241_000L))
        assertEquals(0, LibraryBackup.matchIndex(ref("/old/folder/a.mp3", "Nour El Ain", 240_000L), known))
    }

    @Test
    fun `a different length is not the same track`() {
        val known = listOf(LibraryBackup.KnownTrack("/new/folder/a.mp3", "Nour El Ain", 300_000L))
        assertEquals(-1, LibraryBackup.matchIndex(ref("/old/folder/a.mp3", "Nour El Ain", 240_000L), known))
    }

    @Test
    fun `a track that is gone is reported as missing`() {
        val known = listOf(LibraryBackup.KnownTrack("/music/b.mp3", "Other", 200_000L))
        assertEquals(-1, LibraryBackup.matchIndex(ref("/music/a.mp3", "Nour El Ain", 240_000L), known))
    }

    @Test
    fun `restoring twice does not create two playlists with one name`() {
        val name = LibraryBackup.freeName("Late night", setOf("Late night"))
        assertEquals("Late night (2)", name)
    }

    @Test
    fun `a third restore keeps counting up`() {
        val name = LibraryBackup.freeName("Late night", setOf("Late night", "Late night (2)"))
        assertEquals("Late night (3)", name)
    }

    @Test
    fun `an unused name is kept as it is`() {
        assertEquals("Late night", LibraryBackup.freeName("Late night", setOf("Something else")))
    }

    @Test
    fun `an empty snapshot says so`() {
        val empty = LibraryBackup.Snapshot(1, 0L, emptyList(), emptyList())
        assertTrue(empty.isEmpty)
        assertEquals(0, empty.trackCount)
    }
}

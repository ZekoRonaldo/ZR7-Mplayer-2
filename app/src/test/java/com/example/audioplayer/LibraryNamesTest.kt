package com.example.audioplayer

import com.example.audioplayer.domain.LibraryNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the library calls a group when the file said nothing, and which names are a guess.
 *
 * His library is the reason this exists: most of his tracks carry no artist tag, so the untagged
 * case is the one that has to read well.
 */
class LibraryNamesTest {

    @Test
    fun `a real tag is used as it stands and is not marked as a guess`() {
        val named = LibraryNames.album("Nour El Ain", "Music/Amr Diab/Nour El Ain")
        assertEquals("Nour El Ain", named.name)
        assertFalse(named.fromFolder)
    }

    @Test
    fun `an untagged album takes the folder it sits in, and says it did`() {
        val named = LibraryNames.album("<unknown>", "Music/Amr Diab/Nour El Ain")
        assertEquals("Nour El Ain", named.name)
        assertTrue(named.fromFolder)
    }

    @Test
    fun `an untagged artist takes the folder above the album`() {
        val named = LibraryNames.artist("", "Music/Amr Diab/Nour El Ain")
        assertEquals("Amr Diab", named.name)
        assertTrue(named.fromFolder)
    }

    @Test
    fun `a folder that only says where music is kept is not a name`() {
        assertEquals("Unknown album", LibraryNames.album(null, "Music").name)
        assertEquals("Unknown album", LibraryNames.album("<unknown>", "Music/Download").name)
        assertEquals("Unknown artist", LibraryNames.artist(null, "Music/Album").name)
    }

    @Test
    fun `a single folder is the album, and there is no artist above it`() {
        val named = LibraryNames.album("<unknown>", "Music/Amr Diab")
        assertEquals("Amr Diab", named.name)
        assertTrue(named.fromFolder)
        assertEquals("Unknown artist", LibraryNames.artist("<unknown>", "Music/Amr Diab").name)
    }

    @Test
    fun `the placeholders a scan can leave all count as missing`() {
        listOf(null, "", "  ", "<unknown>", "Unknown", "(unknown)", "Unknown album", "Unknown artist").forEach {
            assertTrue("expected missing: " + it, LibraryNames.isMissing(it))
        }
        assertFalse(LibraryNames.isMissing("Amr Diab"))
    }

    @Test
    fun `a folder with no letters in it is not a name`() {
        assertNull(LibraryNames.albumGuess(listOf("Music", "2024")))
        assertEquals("Amr Diab", LibraryNames.albumGuess(listOf("Music", "Amr Diab")))
    }

    @Test
    fun `the folders come from the recorded folder, and from the path only when it is absent`() {
        assertEquals(
            listOf("Music", "Amr Diab", "Nour El Ain"),
            LibraryNames.foldersOf("Music/Amr Diab/Nour El Ain/", "")
        )
        assertEquals(
            listOf("emulated", "0", "Music", "Amr Diab"),
            LibraryNames.foldersOf("", "file:///storage/emulated/0/Music/Amr Diab/01.mp3")
        )
        assertEquals(emptyList<String>(), LibraryNames.foldersOf("", "01.mp3"))
    }
}

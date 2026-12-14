package com.example.audioplayer

import com.example.audioplayer.domain.M3uPlaylist
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The format is simple, which is exactly why it is worth pinning: a round trip has to give back the
 * same paths in the same order, and a file from another player has to survive its comments, its
 * blank lines and its byte-order mark.
 */
class M3uPlaylistTest {

    @Test
    fun `an exported playlist says it is one and where it came from`() {
        val text = M3uPlaylist.export(listOf("/music/a.mp3", "/music/b.mp3"))
        val lines = text.trimEnd().lines()

        assertEquals(M3uPlaylist.HEADER, lines.first())
        assertTrue(lines[1].startsWith("#"))
        assertEquals(listOf("/music/a.mp3", "/music/b.mp3"), M3uPlaylist.parse(text))
    }

    @Test
    fun `a path with spaces, brackets and a hash inside survives a round trip`() {
        val awkward = "/storage/emulated/0/Music/Amr Diab/Nour El Ain (Live) #1.mp3"
        val text = M3uPlaylist.export(listOf(awkward))

        assertEquals(listOf(awkward), M3uPlaylist.parse(text))
    }

    @Test
    fun `a track with no path is left out instead of written as a line pointing nowhere`() {
        val text = M3uPlaylist.export(listOf("/music/a.mp3", "", "   ", "/music/b.mp3"))

        assertEquals(listOf("/music/a.mp3", "/music/b.mp3"), M3uPlaylist.parse(text))
        assertFalse(text.contains("\n\n"))
    }

    @Test
    fun `another player's file keeps its paths and loses its comments`() {
        val text = "\uFEFF#EXTM3U\n#EXTINF:214,Amadou Balake - Balaya\n/music/balaya.mp3\n\n" +
            "# a note\n/music/other.mp3\n"

        assertEquals(listOf("/music/balaya.mp3", "/music/other.mp3"), M3uPlaylist.parse(text))
    }

    @Test
    fun `an empty file gives no paths rather than one blank one`() {
        assertTrue(M3uPlaylist.parse("").isEmpty())
        assertTrue(M3uPlaylist.parse("\n\n  \n").isEmpty())
    }

    @Test
    fun `the name comes from the file, without its extension`() {
        assertEquals("Late night", M3uPlaylist.nameFrom("Late night.m3u"))
        assertEquals("Late night.v2", M3uPlaylist.nameFrom("Late night.v2.m3u8"))
        assertEquals("Imported playlist", M3uPlaylist.nameFrom("   "))
        assertEquals("noextension", M3uPlaylist.nameFrom("noextension"))
    }
}

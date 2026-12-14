package com.example.audioplayer

import com.example.audioplayer.domain.M3uPlaylist
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The name at the end of a path, which is how an imported playlist finds a track when the path it
 * carries names a computer the phone has never seen.
 */
class M3uImportMatchTest {

    @Test
    fun `a windows path gives the file name`() {
        assertEquals("song.mp3", M3uPlaylist.fileNameOf("D:\\Music\\Amr Diab\\song.mp3"))
    }

    @Test
    fun `a phone path gives the file name`() {
        assertEquals(
            "song.mp3",
            M3uPlaylist.fileNameOf("/storage/emulated/0/Music/Amr Diab/song.mp3")
        )
    }

    @Test
    fun `a bare name is its own file name`() {
        assertEquals("song.mp3", M3uPlaylist.fileNameOf("song.mp3"))
        assertEquals("song.mp3", M3uPlaylist.fileNameOf("  song.mp3  "))
    }

    @Test
    fun `a trailing separator does not produce an empty name`() {
        assertEquals("song.mp3", M3uPlaylist.fileNameOf("/Music/song.mp3/"))
    }
}

package com.example.audioplayer

import com.example.audioplayer.domain.LibraryBackup
import com.example.audioplayer.domain.UnavailableTracks
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The two questions the missing-file marking rests on: what the scan did not see, and where a
 * stored track is now. The second one is the backup matcher, so these tests also hold the promise
 * that a moved file is recognised by one rule rather than two.
 */
class UnavailableTracksTest {

    private fun stored(
        id: Long,
        path: String,
        title: String = "Song $id",
        durationMs: Long = 180000
    ) = UnavailableTracks.Stored(id, path, title, "Amr Hassan", durationMs)

    private fun onDevice(path: String, title: String, durationMs: Long) =
        LibraryBackup.KnownTrack(path, title, durationMs)

    @Test
    fun `a track the scan did not see is unavailable`() {
        val missing = UnavailableTracks.missingFrom(
            listOf(stored(1, "/music/a.mp3"), stored(2, "/music/b.mp3")),
            setOf("/music/a.mp3")
        )

        assertEquals(setOf(2L), missing)
    }

    @Test
    fun `a track the scan saw is available again`() {
        val missing = UnavailableTracks.missingFrom(
            listOf(stored(1, "/music/a.mp3")),
            setOf("/music/a.mp3")
        )

        assertTrue(missing.isEmpty())
    }

    @Test
    fun `a scan that saw nothing marks everything it was asked about`() {
        val missing = UnavailableTracks.missingFrom(
            listOf(stored(1, "/music/a.mp3"), stored(2, "/music/b.mp3")),
            emptySet()
        )

        assertEquals(setOf(1L, 2L), missing)
    }

    @Test
    fun `a file that moved is found by its title and length`() {
        val track = stored(7, "/old/balaya.mp3", "Balaya", 214000)
        val device = listOf(
            onDevice("/music/other.mp3", "Other", 100000),
            onDevice("/music/amadou/balaya.mp3", "Balaya", 214500)
        )

        assertEquals(1, UnavailableTracks.locate(track, device))
    }

    @Test
    fun `the path wins over a same-named file somewhere else`() {
        val track = stored(8, "/music/balaya.mp3", "Balaya", 214000)
        val device = listOf(
            onDevice("/music/copy/balaya.mp3", "Balaya", 214000),
            onDevice("/music/balaya.mp3", "Balaya", 214000)
        )

        assertEquals(1, UnavailableTracks.locate(track, device))
    }

    @Test
    fun `a file whose length moved further than two seconds is another track`() {
        val track = stored(9, "/old/x.mp3", "X", 200000)
        val device = listOf(onDevice("/new/x.mp3", "X", 205000))

        assertEquals(-1, UnavailableTracks.locate(track, device))
    }

    @Test
    fun `a track nothing on the device matches is not found`() {
        assertEquals(-1, UnavailableTracks.locate(stored(3, "/music/gone.mp3"), emptyList()))
    }

    @Test
    fun `the row label is one string for every list`() {
        assertEquals("File not found", UnavailableTracks.NOT_FOUND)
    }
}

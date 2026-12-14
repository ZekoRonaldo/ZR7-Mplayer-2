package com.example.audioplayer

import com.example.audioplayer.domain.AppFacts
import com.example.audioplayer.domain.AppReport
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The self-check has one job: be readable, and be safe to paste.
 *
 * So these tests hold the shape of the text, the way an unknown fact is written, and - the one that
 * matters most - that nothing resembling a file path or a folder name ever reaches it.
 */
class AppReportTest {

    private fun facts() = AppFacts(
        versionName = "1.0.0",
        commit = "b97f5e4aa1b2c3d4",
        buildTime = "14 Dec 2026 02:35",
        permissionGranted = true,
        foldersChosen = 2,
        libraryTracks = 240,
        shownTracks = 12,
        missingTracks = 3,
        playlists = 5,
        favourites = 18,
        playbackState = "playing",
        outputRoute = "Bluetooth",
        equaliserSupported = true,
        equaliserEnabled = true,
        scanMessage = "Scanned the whole device: 3 added, 237 already there.",
        diagnostics = "buffered 0 ms"
    )

    @Test
    fun `every fact gets its own line`() {
        assertEquals(14, AppReport.text(facts()).trimEnd().lines().size)
    }

    @Test
    fun `the commit is shortened to the seven characters that name a build`() {
        assertTrue(AppReport.text(facts()).contains("commit b97f5e4 "))
    }

    @Test
    fun `a fact the app does not have reads as unknown`() {
        val text = AppReport.text(facts().copy(scanMessage = "", playbackState = "   ", commit = ""))

        assertTrue(text.contains("Last scan: unknown"))
        assertTrue(text.contains("Playback: unknown"))
        assertTrue(text.contains("commit unknown"))
    }

    @Test
    fun `nothing in the report looks like a file path or a folder`() {
        val text = AppReport.text(facts())

        assertFalse(text.contains("/storage/"))
        assertFalse(text.contains("content://"))
        assertFalse(text.contains("/Music"))
        assertFalse(text.contains(".mp3"))
    }

    @Test
    fun `an equaliser the output does not support says so`() {
        assertTrue(
            AppReport.text(facts().copy(equaliserSupported = false))
                .contains("Equaliser: not supported on this output")
        )
        assertTrue(AppReport.text(facts().copy(equaliserEnabled = false)).contains("Equaliser: off"))
    }
}

package com.example.audioplayer

import com.example.audioplayer.domain.CoverSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The cover search always ends in something he can read: either covers, or a sentence that says
 * why there are none. Silence is the failure he reported.
 */
class CoverSearchTest {

    @Test
    fun `a tagged album is searched as it stands`() {
        val query = CoverSearch.albumQuery("Nour El Ain", "Music/Amr Diab/Nour El Ain/01.mp3")
        assertEquals("Nour El Ain", query.text)
        assertFalse(query.usedFolder)
    }

    @Test
    fun `a file with no album tag is searched by its folder, and says so`() {
        val query = CoverSearch.albumQuery("", "Music/Amr Diab/01 - Tamally Maak.mp3")
        assertEquals("Amr Diab", query.text)
        assertTrue(query.usedFolder)
    }

    @Test
    fun `the literal unknown album MediaStore returns counts as no album`() {
        val query = CoverSearch.albumQuery("<unknown>", "Music/Mixed/01.mp3")
        assertEquals("Mixed", query.text)
        assertTrue(query.usedFolder)
    }

    @Test
    fun `a file at the top of storage has no folder to fall back on`() {
        val query = CoverSearch.albumQuery("", "song.mp3")
        assertEquals("", query.text)
        assertTrue(query.usedFolder)
    }

    @Test
    fun `covers on screen mean nothing to say`() {
        assertNull(
            CoverSearch.outcomeMessage(
                CoverSearch.Query("Nour El Ain", false),
                reachedSources = true,
                candidates = 3,
                downloaded = 3
            )
        )
    }

    @Test
    fun `an unreachable source is not reported as no covers`() {
        val message = CoverSearch.outcomeMessage(
            CoverSearch.Query("Nour El Ain", false),
            reachedSources = false,
            candidates = 0,
            downloaded = 0
        )
        assertEquals("Could not reach the cover sources. Check the connection and try again.", message)
    }

    @Test
    fun `covers that were found but not downloaded say so`() {
        val message = CoverSearch.outcomeMessage(
            CoverSearch.Query("Nour El Ain", false),
            reachedSources = true,
            candidates = 2,
            downloaded = 0
        )
        assertEquals("Covers were found but could not be downloaded. Check the connection and try again.", message)
    }

    @Test
    fun `nothing found for a folder name names the folder and the missing tag`() {
        val message = CoverSearch.outcomeMessage(
            CoverSearch.Query("Amr Diab", true),
            reachedSources = true,
            candidates = 0,
            downloaded = 0
        )
        assertTrue(message!!.contains("folder name \"Amr Diab\""))
        assertTrue(message.contains("no album tag"))
    }

    @Test
    fun `nothing found for a tagged album names the album`() {
        val message = CoverSearch.outcomeMessage(
            CoverSearch.Query("Nour El Ain", false),
            reachedSources = true,
            candidates = 0,
            downloaded = 0
        )
        assertEquals("No covers found for \"Nour El Ain\".", message)
    }

    @Test
    fun `a track with no album and no folder says there is nothing to search for`() {
        val message = CoverSearch.outcomeMessage(
            CoverSearch.Query("", true),
            reachedSources = true,
            candidates = 0,
            downloaded = 0
        )
        assertEquals(
            "This track has no album tag and no folder name, so there is nothing to search for.",
            message
        )
    }
}

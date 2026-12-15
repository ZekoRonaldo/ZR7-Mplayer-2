package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverFetchTest {

    private fun album(name: String, hasCover: Boolean) =
        CoverFetch.Album(key = name, artist = "Someone", album = name, hasCover = hasCover)

    @Test
    fun onlyAlbumsWithoutACoverArePicked() {
        val albums = listOf(album("A", true), album("B", false), album("C", false))
        assertEquals(listOf("B", "C"), CoverFetch.missing(albums).map { it.key })
    }

    @Test
    fun theOrderOfTheLibraryIsKept() {
        val albums = listOf(album("C", false), album("A", false), album("B", false))
        assertEquals(listOf("C", "A", "B"), CoverFetch.missing(albums).map { it.key })
    }

    @Test
    fun progressCountsWhatIsLeft() {
        assertEquals("0 of 12 albums", CoverFetch.progressLabel(0, 12))
        assertEquals("12 of 12 albums", CoverFetch.progressLabel(12, 12))
        assertEquals("Every album already has a cover.", CoverFetch.progressLabel(0, 0))
    }

    @Test
    fun theSummarySaysWhatWasKept() {
        assertEquals("Kept 3 covers for 5 albums that had none.", CoverFetch.summary(3, 5, false))
        assertEquals("Kept 1 cover for 1 album that had none.", CoverFetch.summary(1, 1, false))
    }

    @Test
    fun aPassThatFoundNothingDoesNotPretendOtherwise() {
        assertEquals("Looked at 4 albums and found no cover for them.", CoverFetch.summary(0, 4, false))
    }

    @Test
    fun aStoppedPassSaysItWasStopped() {
        assertEquals("Stopped after 2 albums, having kept 1 cover.", CoverFetch.summary(1, 2, true))
    }
}

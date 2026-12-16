package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetStateTest {

    private fun track(title: String, artist: String, album: String = "Album") = Track(
        id = 1,
        title = title,
        artist = artist,
        album = album,
        durationMs = 1000L,
        filePath = "/music/1.mp3"
    )

    @Test
    fun aNarrowWidgetGetsTheSmallLayoutAndAWideOneGetsTheTransportRow() {
        assertEquals(WidgetState.Size.SMALL, WidgetState.sizeFor(110))
        assertEquals(WidgetState.Size.SMALL, WidgetState.sizeFor(219))
        assertEquals(WidgetState.Size.WIDE, WidgetState.sizeFor(220))
        assertEquals(WidgetState.Size.WIDE, WidgetState.sizeFor(320))
    }

    @Test
    fun nothingPlayingSaysSoInsteadOfShowingAnEmptyRow() {
        assertEquals("Nothing playing", WidgetState.title(null))
        assertEquals("Tap to open the player", WidgetState.subtitle(null))
        assertFalse(WidgetState.canControl(null))
    }

    @Test
    fun aTrackShowsItsTitleAndItsArtist() {
        val playing = track("Balaya", "Amadou Balake")
        assertEquals("Balaya", WidgetState.title(playing))
        assertEquals("Amadou Balake", WidgetState.subtitle(playing))
        assertTrue(WidgetState.canControl(playing))
    }

    @Test
    fun aTrackWithNoArtistFallsBackToItsAlbum() {
        assertEquals("Live", WidgetState.subtitle(track("Balaya", "   ", album = "Live")))
    }
}

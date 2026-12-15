package com.example.audioplayer

import com.example.audioplayer.domain.RadioStationRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What counts as a stream, and what a station is called when he does not name it.
 */
class RadioStationTest {

    @Test
    fun `an http address is a stream`() {
        assertTrue(RadioStationRules.isStreamUrl("http://stream.example.com:8000/live.mp3"))
        assertTrue(RadioStationRules.isStreamUrl("https://radio.example.org/live"))
    }

    @Test
    fun `a file path or a made up scheme is not a stream`() {
        assertFalse(RadioStationRules.isStreamUrl("/storage/emulated/0/Music/a.mp3"))
        assertFalse(RadioStationRules.isStreamUrl("content://media/external/audio/media/1"))
        assertFalse(RadioStationRules.isStreamUrl("ftp://example.com/a.mp3"))
        assertFalse(RadioStationRules.isStreamUrl(""))
    }

    @Test
    fun `an address with no host is not a stream`() {
        assertFalse(RadioStationRules.isStreamUrl("http://"))
        assertFalse(RadioStationRules.isStreamUrl("https:///live"))
    }

    @Test
    fun `a station keeps the name he gave it`() {
        assertEquals(
            "Jazz FM",
            RadioStationRules.displayName("  Jazz FM ", "http://stream.example.com/live")
        )
    }

    @Test
    fun `a station with no name is called by its host`() {
        assertEquals(
            "stream.example.com:8000",
            RadioStationRules.displayName("", "http://stream.example.com:8000/live.mp3")
        )
    }

    @Test
    fun `a station is only made from an address the player can open`() {
        assertNull(RadioStationRules.create("Radio", "not a url", "1"))
        assertEquals(
            "http://stream.example.com/live",
            RadioStationRules.create("Radio", "  http://stream.example.com/live ", "1")?.url
        )
    }
}

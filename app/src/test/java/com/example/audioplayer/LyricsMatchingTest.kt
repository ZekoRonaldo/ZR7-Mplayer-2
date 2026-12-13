package com.example.audioplayer

import com.example.audioplayer.lyrics.LyricsMatching
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tag cleanup the online lyrics lookup depends on.
 *
 * An exact artist and title match is what the lyrics site needs, and real tags are rarely exact:
 * a featured artist or a remaster note in the title is enough for the lookup to find nothing.
 */
class LyricsMatchingTest {

    @Test
    fun `a featured artist is cut away`() {
        assertEquals("Amr Diab", LyricsMatching.artist("Amr Diab feat. Someone"))
        assertEquals("Amr Diab", LyricsMatching.artist("Amr Diab ft. Someone"))
        assertEquals("Amr Diab", LyricsMatching.artist("Amr Diab featuring Someone"))
    }

    @Test
    fun `a second artist after an ampersand is cut away`() {
        assertEquals("Simon", LyricsMatching.artist("Simon & Garfunkel"))
    }

    @Test
    fun `a plain artist is left alone`() {
        assertEquals("Fairuz", LyricsMatching.artist("Fairuz"))
    }

    @Test
    fun `a remaster note is cut away`() {
        assertEquals("Song", LyricsMatching.title("Song - Remastered 2011"))
    }

    @Test
    fun `a bracketed note is cut away`() {
        assertEquals("Song", LyricsMatching.title("Song (Live)"))
        assertEquals("Song", LyricsMatching.title("Song [Deluxe Edition]"))
    }

    @Test
    fun `a plain title is left alone`() {
        assertEquals("Nour El Ain", LyricsMatching.title("Nour El Ain"))
    }

    @Test
    fun `a title that is only a bracket is not emptied`() {
        assertEquals("(Intro)", LyricsMatching.title("(Intro)"))
    }
}

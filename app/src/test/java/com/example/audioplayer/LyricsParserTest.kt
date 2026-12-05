package com.example.audioplayer

import com.example.audioplayer.lyrics.LyricsParser
import com.example.audioplayer.lyrics.LyricsLine
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LyricsParserTest {

    private val parser = LyricsParser()

    @Test
    fun `parses standard LRC format`() {
        val lrc = """
            [00:12.34]Verse one line one
            [00:15.67]Verse one line two
            [00:30.00]Chorus starts here
        """.trimIndent()

        val lines = parser.parse(lrc)

        assertEquals(3, lines.size)
        assertEquals(12340L, lines[0].timeMs)
        assertEquals("Verse one line one", lines[0].text)
        assertEquals(15670L, lines[1].timeMs)
        assertEquals("Verse one line two", lines[1].text)
        assertEquals(30000L, lines[2].timeMs)
        assertEquals("Chorus starts here", lines[2].text)
    }

    @Test
    fun `strips multiple time tags from same line`() {
        val lrc = """
            [00:10.00][00:10.50]Dual timestamp line
        """.trimIndent()

        val lines = parser.parse(lrc)
        assertEquals(2, lines.size)
        assertEquals(10000L, lines[0].timeMs)
        assertEquals(10500L, lines[1].timeMs)
        assertEquals("Dual timestamp line", lines[0].text)
        assertEquals("Dual timestamp line", lines[1].text)
    }

    @Test
    fun `sorts lines by time`() {
        val lrc = """
            [00:30.00]Third line
            [00:10.00]First line
            [00:20.00]Second line
        """.trimIndent()

        val lines = parser.parse(lrc)
        assertEquals(3, lines.size)
        assertEquals("First line", lines[0].text)
        assertEquals("Second line", lines[1].text)
        assertEquals("Third line", lines[2].text)
    }

    @Test
    fun `empty input returns empty list`() {
        val lines = parser.parse("")
        assertTrue(lines.isEmpty())
    }

    @Test
    fun `ignores non-lyric metadata tags`() {
        val lrc = """
            [ti:Song Title]
            [ar:Artist Name]
            [al:Album Name]
            [00:05.00]Actual lyric line
        """.trimIndent()

        val lines = parser.parse(lrc)
        assertEquals(1, lines.size)
        assertEquals("Actual lyric line", lines[0].text)
        assertEquals(5000L, lines[0].timeMs)
    }
}
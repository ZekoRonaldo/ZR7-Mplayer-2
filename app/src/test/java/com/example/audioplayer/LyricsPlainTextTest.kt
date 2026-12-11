package com.example.audioplayer

import com.example.audioplayer.lyrics.LyricsParser
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The public lyrics source returns plain lyrics when it has no synced version, so the parser needs
 * to keep those lines instead of dropping them for having no timestamps.
 */
class LyricsPlainTextTest {

    private val parser = LyricsParser()

    @Test
    fun `keeps every plain lyric line`() {
        val plain = """
            First line of the song
            Second line of the song

            Third line after a blank line
        """.trimIndent()

        val lines = parser.parsePlainText(plain)

        assertEquals(3, lines.size)
        assertEquals("First line of the song", lines[0].text)
        assertEquals("Third line after a blank line", lines[2].text)
    }

    @Test
    fun `skips metadata tags in plain lyrics`() {
        val plain = """
            [ti:Song Title]
            [ar:Artist Name]
            An actual lyric line
        """.trimIndent()

        val lines = parser.parsePlainText(plain)

        assertEquals(1, lines.size)
        assertEquals("An actual lyric line", lines[0].text)
    }

    @Test
    fun `plain lines carry no timing`() {
        val lines = parser.parsePlainText("One line only")

        assertEquals(1, lines.size)
        assertTrue(lines.all { it.timeMs == 0L })
    }

    @Test
    fun `timed parsing still wins over plain parsing`() {
        val lrc = "[00:05.00]A timed line"

        assertTrue(parser.parse(lrc).isNotEmpty())
    }
}

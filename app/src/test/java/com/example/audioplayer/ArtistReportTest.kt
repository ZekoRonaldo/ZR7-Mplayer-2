package com.example.audioplayer

import com.example.audioplayer.data.ArtistReport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The four kinds of "no artist" the scan report separates.
 *
 * The whole point of the count is to say whether the next step is reading tags the file already
 * has, or inferring from the file name, so the split has to be right.
 */
class ArtistReportTest {

    @Test
    fun `a real artist is not missing`() {
        assertFalse(ArtistReport.isMissing("Amr Diab"))
    }

    @Test
    fun `null, blank and the platform word all count as missing`() {
        assertTrue(ArtistReport.isMissing(null))
        assertTrue(ArtistReport.isMissing(""))
        assertTrue(ArtistReport.isMissing("   "))
        assertTrue(ArtistReport.isMissing("<unknown>"))
        assertTrue(ArtistReport.isMissing("<UNKNOWN>"))
    }

    @Test
    fun `an album artist alone means the name is in the file`() {
        assertEquals(
            ArtistReport.Cause.ALBUM_ARTIST_ONLY,
            ArtistReport.causeOf(artist = "<unknown>", albumArtist = "Fairuz", title = "Song")
        )
    }

    @Test
    fun `a title without any artist means inference, not reading`() {
        assertEquals(
            ArtistReport.Cause.TITLE_ONLY,
            ArtistReport.causeOf(artist = null, albumArtist = null, title = "Song")
        )
    }

    @Test
    fun `nothing at all means there is nothing to read`() {
        assertEquals(
            ArtistReport.Cause.NO_TAGS,
            ArtistReport.causeOf(artist = null, albumArtist = "", title = "<unknown>")
        )
    }

    @Test
    fun `the report counts each cause once`() {
        val report = ArtistReport.of(
            listOf(
                ArtistReport.Cause.HAS_ARTIST,
                ArtistReport.Cause.HAS_ARTIST,
                ArtistReport.Cause.ALBUM_ARTIST_ONLY,
                ArtistReport.Cause.TITLE_ONLY,
                ArtistReport.Cause.NO_TAGS
            )
        )
        assertEquals(5, report.scanned)
        assertEquals(3, report.missingArtist)
        assertEquals(1, report.albumArtistOnly)
        assertEquals(1, report.titleOnly)
        assertEquals(1, report.noTagsAtAll)
    }

    @Test
    fun `a library with every artist known has nothing to say`() {
        val report = ArtistReport.of(List(10) { ArtistReport.Cause.HAS_ARTIST })
        assertNull(report.summary())
    }

    @Test
    fun `the summary names the count and the split`() {
        val report = ArtistReport.of(
            List(8) { ArtistReport.Cause.HAS_ARTIST } +
                listOf(ArtistReport.Cause.ALBUM_ARTIST_ONLY) +
                listOf(ArtistReport.Cause.TITLE_ONLY, ArtistReport.Cause.TITLE_ONLY) +
                listOf(ArtistReport.Cause.NO_TAGS)
        )
        val summary = report.summary()
        assertTrue(summary != null && summary.contains("4 of 12"))
        assertTrue(summary != null && summary.contains("album-artist"))
        assertTrue(summary != null && summary.contains("2 have a title"))
        assertTrue(summary != null && summary.contains("1 have nothing to read"))
    }

    @Test
    fun `an empty scan says nothing`() {
        assertNull(ArtistReport.EMPTY.summary())
    }
}

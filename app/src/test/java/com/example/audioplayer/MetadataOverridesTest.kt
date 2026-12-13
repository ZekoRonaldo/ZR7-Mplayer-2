package com.example.audioplayer

import com.example.audioplayer.data.MetadataOverrides
import com.example.audioplayer.data.TrackOverrideEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How a correction finds its track again after the file has been renamed, moved, or both.
 *
 * The order is the contract: the path first, then the document id, then the title and length that
 * were recorded when the correction was made.
 */
class MetadataOverridesTest {

    private fun override(
        path: String,
        documentId: String = "42",
        field: String = TrackOverrideEntity.FIELD_ARTIST,
        value: String = "Amr Diab",
        source: String = TrackOverrideEntity.SOURCE_TAG,
        title: String = "Nour El Ain",
        durationMs: Long = 240_000L
    ) = TrackOverrideEntity(
        path = path,
        documentId = documentId,
        field = field,
        value = value,
        source = source,
        titleAtWrite = title,
        artistAtWrite = "Unknown artist",
        durationMs = durationMs,
        createdAt = 0L
    )

    @Test
    fun `a correction is found by its path`() {
        val resolved = MetadataOverrides.resolve(
            listOf(override("/music/a.mp3")),
            path = "/music/a.mp3",
            documentId = "",
            title = "x",
            artist = "y",
            durationMs = 0L
        )
        assertEquals("Amr Diab", resolved[TrackOverrideEntity.FIELD_ARTIST]?.value)
    }

    @Test
    fun `a renamed file is found by its document id`() {
        val resolved = MetadataOverrides.resolve(
            listOf(override("/music/old name.mp3")),
            path = "/music/new name.mp3",
            documentId = "42",
            title = "different",
            artist = "different",
            durationMs = 0L
        )
        assertEquals("Amr Diab", resolved[TrackOverrideEntity.FIELD_ARTIST]?.value)
    }

    @Test
    fun `a file that moved volume is found by its title and length`() {
        val resolved = MetadataOverrides.resolve(
            listOf(override("/storage/emulated/0/music/a.mp3", documentId = "42")),
            path = "/storage/1A2B-3C4D/music/a.mp3",
            documentId = "99",
            title = "Nour El Ain",
            artist = "Unknown artist",
            durationMs = 241_500L
        )
        assertEquals("Amr Diab", resolved[TrackOverrideEntity.FIELD_ARTIST]?.value)
    }

    @Test
    fun `a different length does not match`() {
        val resolved = MetadataOverrides.resolve(
            listOf(override("/storage/emulated/0/music/a.mp3", documentId = "42")),
            path = "/storage/1A2B-3C4D/music/a.mp3",
            documentId = "99",
            title = "Nour El Ain",
            artist = "Unknown artist",
            durationMs = 300_000L
        )
        assertTrue(resolved.isEmpty())
    }

    @Test
    fun `a user correction beats a tag and a tag beats a suggestion`() {
        val overrides = listOf(
            override("/a.mp3", source = TrackOverrideEntity.SOURCE_INFERRED, value = "Guessed"),
            override("/a.mp3", source = TrackOverrideEntity.SOURCE_TAG, value = "From tag"),
            override("/a.mp3", source = TrackOverrideEntity.SOURCE_USER, value = "Typed")
        )
        val resolved = MetadataOverrides.resolve(overrides, "/a.mp3", "", "t", "a", 0L)
        assertEquals("Typed", resolved[TrackOverrideEntity.FIELD_ARTIST]?.value)
    }

    @Test
    fun `only an inferred value is shown as a suggestion`() {
        val resolved = MetadataOverrides.resolve(
            listOf(override("/a.mp3", source = TrackOverrideEntity.SOURCE_INFERRED)),
            "/a.mp3", "", "t", "a", 0L
        )
        assertEquals(true, resolved[TrackOverrideEntity.FIELD_ARTIST]?.isSuggestion)
    }

    @Test
    fun `a correction whose file is gone is reported, not dropped`() {
        val waiting = MetadataOverrides.waitingForTheirFile(
            overrides = listOf(override("/gone/a.mp3")),
            knownPaths = setOf("/here/b.mp3"),
            knownDocuments = setOf("7"),
            knownTitles = setOf("Other")
        )
        assertEquals(1, waiting.size)
    }

    @Test
    fun `a correction whose file is present is not reported as waiting`() {
        val waiting = MetadataOverrides.waitingForTheirFile(
            overrides = listOf(override("/here/a.mp3")),
            knownPaths = setOf("/here/a.mp3"),
            knownDocuments = emptySet(),
            knownTitles = emptySet()
        )
        assertTrue(waiting.isEmpty())
    }
}

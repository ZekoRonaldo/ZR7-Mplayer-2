package com.example.audioplayer

import com.example.audioplayer.domain.ArtworkKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Which album a cover belongs to, and which of the covers found is worth offering.
 *
 * The rules matter because a cover is applied to a whole album: one wrong match puts the wrong
 * picture on twelve tracks at once, so a cover for a different album is dropped rather than shown.
 */
class ArtworkKeyTest {

    private fun candidate(
        id: String,
        album: String,
        artist: String
    ) = ArtworkKey.Candidate(
        id = id,
        url = "https://example.invalid/$id.jpg",
        source = ArtworkKey.SOURCE_ITUNES,
        albumLabel = album,
        artistLabel = artist
    )

    @Test
    fun `every track of an album shares one key`() {
        val first = ArtworkKey.albumKey("Amr Diab", "Nour El Ain", "/music/a.mp3")
        val second = ArtworkKey.albumKey("Amr Diab", "Nour El Ain", "/music/b.mp3")
        assertEquals(first, second)
    }

    @Test
    fun `spacing and punctuation do not split an album in two`() {
        val plain = ArtworkKey.albumKey("Amr Diab", "Nour El Ain", "/a.mp3")
        val noisy = ArtworkKey.albumKey("amr  diab", "Nour  el-Ain!", "/b.mp3")
        assertEquals(plain, noisy)
    }

    @Test
    fun `a track with no album is keyed on its own path`() {
        val key = ArtworkKey.albumKey("Unknown", "", "/music/single.mp3")
        assertTrue(key.startsWith("path:"))
    }

    @Test
    fun `an exact album and artist match comes first`() {
        val ranked = ArtworkKey.rank(
            listOf(
                candidate("other", "Some Other Album", "Amr Diab"),
                candidate("exact", "Nour El Ain", "Amr Diab")
            ),
            artist = "Amr Diab",
            album = "Nour El Ain"
        )
        assertEquals("exact", ranked.first().id)
    }

    @Test
    fun `a cover for a different album is dropped`() {
        val ranked = ArtworkKey.rank(
            listOf(candidate("other", "Some Other Album", "Amr Diab")),
            artist = "Amr Diab",
            album = "Nour El Ain"
        )
        assertTrue(ranked.isEmpty())
    }

    @Test
    fun `a cover he turned down is not offered again`() {
        val candidates = listOf(candidate("itunes:1", "Nour El Ain", "Amr Diab"))
        val kept = ArtworkKey.withoutRejected(candidates, setOf("itunes:1"))
        assertTrue(kept.isEmpty())
    }

    @Test
    fun `turning one cover down still allows a different one`() {
        val candidates = listOf(
            candidate("itunes:1", "Nour El Ain", "Amr Diab"),
            candidate("coverart:2", "Nour El Ain", "Amr Diab")
        )
        val kept = ArtworkKey.withoutRejected(candidates, setOf("itunes:1"))
        assertEquals(listOf("coverart:2"), kept.map { it.id })
    }
}

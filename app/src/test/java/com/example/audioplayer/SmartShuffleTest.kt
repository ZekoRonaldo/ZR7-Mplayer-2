package com.example.audioplayer

import com.example.audioplayer.domain.SmartShuffle
import com.example.audioplayer.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Shuffling that keeps albums and artists together, and never loses a track.
 */
class SmartShuffleTest {

    private fun track(id: Long, album: String, artist: String, title: String = "Track $id") = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 180_000,
        filePath = "/music/$id.mp3",
        relativePath = "Music/$artist/$album"
    )

    private val library = listOf(
        track(1, "First", "A"), track(2, "First", "A"), track(3, "First", "A"),
        track(4, "Second", "B"), track(5, "Second", "B"),
        track(6, "Third", "C"), track(7, "Third", "C"), track(8, "Third", "C")
    )

    @Test
    fun `shuffling albums keeps each album together and in its own order`() {
        val order = SmartShuffle.order(library, SmartShuffle.Mode.ALBUMS, random = Random(7))
        assertEquals(library.size, order.size)
        assertEquals(library.map { it.id }.toSet(), order.map { it.id }.toSet())
        // Each album's tracks appear next to each other, in the order they already had.
        val albums = order.map { it.album }.distinct()
        var index = 0
        for (album in albums) {
            val run = order.drop(index).takeWhile { it.album == album }
            assertEquals(library.filter { it.album == album }.map { it.id }, run.map { it.id })
            index += run.size
        }
        assertEquals(3, albums.size)
    }

    @Test
    fun `shuffling artists keeps every album of one artist together`() {
        val order = SmartShuffle.order(library, SmartShuffle.Mode.ARTISTS, random = Random(3))
        val artists = order.map { it.artist }.distinct()
        assertEquals(library.map { it.id }.toSet(), order.map { it.id }.toSet())
        for (artist in artists) {
            val indices = order.withIndex().filter { it.value.artist == artist }.map { it.index }
            assertEquals(indices.last() - indices.first() + 1, indices.size)
        }
    }

    @Test
    fun `shuffling tracks changes the order but keeps every track`() {
        val order = SmartShuffle.order(library, SmartShuffle.Mode.TRACKS, random = Random(1))
        assertEquals(library.map { it.id }.toSet(), order.map { it.id }.toSet())
        assertTrue(order.map { it.id } != library.map { it.id })
    }

    @Test
    fun `the track he tapped plays first`() {
        val tapped = library[5]
        val order = SmartShuffle.order(library, SmartShuffle.Mode.ALBUMS, startWith = tapped, random = Random(2))
        assertEquals(tapped.id, order.first().id)
        assertEquals(library.size, order.size)
    }

    @Test
    fun `off leaves the order exactly as it was`() {
        assertEquals(library.map { it.id }, SmartShuffle.order(library, SmartShuffle.Mode.OFF).map { it.id })
    }

    @Test
    fun `an empty library shuffles to nothing instead of failing`() {
        assertTrue(SmartShuffle.order(emptyList(), SmartShuffle.Mode.ALBUMS).isEmpty())
    }

    @Test
    fun `two sessions of the same shuffle are two different orders`() {
        val first = SmartShuffle.order(library, SmartShuffle.Mode.TRACKS, random = Random(11)).map { it.id }
        val second = SmartShuffle.order(library, SmartShuffle.Mode.TRACKS, random = Random(12)).map { it.id }
        assertTrue(first != second)
    }
}

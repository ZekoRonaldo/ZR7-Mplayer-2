package com.example.audioplayer

import com.example.audioplayer.domain.QueueEdits
import com.example.audioplayer.domain.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Queue edits, including the index that is playing afterwards.
 *
 * The index is the part nobody notices until it is wrong: drop a track above the one playing and
 * the player would otherwise jump forward by one.
 */
class QueueEditsTest {

    private fun track(id: Long) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        durationMs = 180_000,
        filePath = "/music/$id.mp3"
    )

    private val queue = listOf(track(1), track(2), track(3), track(4))

    @Test
    fun `play next lands straight after the playing track`() {
        val edited = QueueEdits.insertNext(queue, 1, track(9))
        assertEquals(listOf(1L, 2L, 9L, 3L, 4L), edited.queue.map { it.id })
        assertEquals(1, edited.currentIndex)
    }

    @Test
    fun `play next into an empty queue starts the queue with it`() {
        val edited = QueueEdits.insertNext(emptyList(), -1, track(9))
        assertEquals(listOf(9L), edited.queue.map { it.id })
        assertEquals(0, edited.currentIndex)
    }

    @Test
    fun `removing above the playing track keeps the same track playing`() {
        val edited = QueueEdits.remove(queue, currentIndex = 2, index = 0)
        assertEquals(listOf(2L, 3L, 4L), edited.queue.map { it.id })
        assertEquals(1, edited.currentIndex)
        assertEquals(3L, edited.queue[edited.currentIndex].id)
    }

    @Test
    fun `removing the playing track moves on to the one that took its place`() {
        val edited = QueueEdits.remove(queue, currentIndex = 1, index = 1)
        assertEquals(listOf(1L, 3L, 4L), edited.queue.map { it.id })
        assertEquals(3L, edited.queue[edited.currentIndex].id)
    }

    @Test
    fun `removing the last playing track steps back to the new last track`() {
        val edited = QueueEdits.remove(queue, currentIndex = 3, index = 3)
        assertEquals(listOf(1L, 2L, 3L), edited.queue.map { it.id })
        assertEquals(3L, edited.queue[edited.currentIndex].id)
    }

    @Test
    fun `removing the only track empties the queue`() {
        val edited = QueueEdits.remove(listOf(track(1)), currentIndex = 0, index = 0)
        assertTrue(edited.queue.isEmpty())
        assertEquals(-1, edited.currentIndex)
    }

    @Test
    fun `moving the playing track keeps it playing`() {
        val edited = QueueEdits.move(queue, currentIndex = 1, from = 1, to = 3)
        assertEquals(listOf(1L, 3L, 4L, 2L), edited.queue.map { it.id })
        assertEquals(3, edited.currentIndex)
        assertEquals(2L, edited.queue[edited.currentIndex].id)
    }

    @Test
    fun `moving a track from above down past the playing one shifts the index back`() {
        val edited = QueueEdits.move(queue, currentIndex = 2, from = 0, to = 3)
        assertEquals(1, edited.currentIndex)
        assertEquals(3L, edited.queue[edited.currentIndex].id)
    }

    @Test
    fun `moving a track from below up past the playing one shifts the index forward`() {
        val edited = QueueEdits.move(queue, currentIndex = 1, from = 3, to = 0)
        assertEquals(2, edited.currentIndex)
        assertEquals(2L, edited.queue[edited.currentIndex].id)
    }

    @Test
    fun `an out of range edit changes nothing`() {
        val edited = QueueEdits.move(queue, currentIndex = 1, from = 9, to = 0)
        assertEquals(queue, edited.queue)
        assertEquals(1, edited.currentIndex)
    }
}

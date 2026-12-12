package com.example.audioplayer

import com.example.audioplayer.data.LibraryMergePolicy
import com.example.audioplayer.data.TrackEntity
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The rules a folder-scoped scan has to obey: it merges into the library instead of replacing it,
 * and it refuses to act at all when the scan looks too small to be believed.
 */
class LibraryMergePolicyTest {

    private fun stored(id: Long, path: String, favorite: Boolean = false) = TrackEntity(
        id = id, title = "Stored $id", artist = "Artist", album = "Album",
        durationMs = 180000, filePath = path, albumArtUri = null, genre = null,
        dateAdded = id, isFavorite = favorite
    )

    private fun scanned(path: String, title: String = "Scanned") = TrackEntity(
        id = 0, title = title, artist = "Artist", album = "Album",
        durationMs = 180000, filePath = path, albumArtUri = null, genre = null,
        dateAdded = 0, isFavorite = false
    )

    @Test
    fun `a scan without prune keeps every track it did not see`() {
        val existing = listOf(stored(1, "/a.mp3"), stored(2, "/b.mp3"), stored(3, "/c.mp3"))

        val plan = LibraryMergePolicy.plan(existing, listOf(scanned("/a.mp3")), prune = false)

        assertFalse(plan.refused)
        assertTrue(plan.idsToDelete.isEmpty(), "a merge never deletes")
        assertEquals(2, plan.keptMissing)
        assertEquals(0, plan.added)
        assertEquals(1, plan.updated)
        assertEquals(1, plan.toInsert.size)
    }

    @Test
    fun `a track seen again keeps its stored id and favourite flag`() {
        val existing = listOf(stored(7, "/a.mp3", favorite = true))

        val plan = LibraryMergePolicy.plan(existing, listOf(scanned("/a.mp3", "New title")), prune = false)

        assertEquals(1, plan.toInsert.size)
        assertEquals(7, plan.toInsert[0].id)
        assertTrue(plan.toInsert[0].isFavorite)
        assertEquals("New title", plan.toInsert[0].title)
    }

    @Test
    fun `prune removes missing tracks when the scan keeps most of the library`() {
        val existing = (1L..10L).map { stored(it, "/t$it.mp3") }
        val scan = (1L..9L).map { scanned("/t$it.mp3") }

        val plan = LibraryMergePolicy.plan(existing, scan, prune = true)

        assertFalse(plan.refused)
        assertEquals(listOf(10L), plan.idsToDelete)
        assertEquals(0, plan.keptMissing)
    }

    @Test
    fun `prune is refused when the scan would drop a large share of the library`() {
        val existing = (1L..30L).map { stored(it, "/t$it.mp3") }
        val scan = (1L..10L).map { scanned("/t$it.mp3") }

        val plan = LibraryMergePolicy.plan(existing, scan, prune = true)

        assertTrue(plan.refused)
        assertTrue(plan.idsToDelete.isEmpty(), "a refused scan deletes nothing")
        assertTrue(plan.toInsert.isEmpty(), "a refused scan inserts nothing")
        assertEquals(20, plan.keptMissing)
        assertTrue(plan.refusalReason?.isNotBlank() == true)
    }

    @Test
    fun `a small library is pruned without the guard stepping in`() {
        val existing = (1L..5L).map { stored(it, "/t$it.mp3") }

        val plan = LibraryMergePolicy.plan(existing, listOf(scanned("/t1.mp3")), prune = true)

        assertFalse(plan.refused)
        assertEquals(4, plan.idsToDelete.size)
    }
}

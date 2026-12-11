package com.example.audioplayer

import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.data.TrackRepositoryImpl
import com.example.audioplayer.data.TrackDao
import com.example.audioplayer.data.TrackEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.thenReturn
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals

class TrackRepositoryTest {

    @Test
    fun `getAllTracks returns tracks from DAO`() = runTest {
        val dao = mock<TrackDao>()
        val expected = listOf(
            TrackEntity(id = 1, title = "Song A", artist = "Artist A", album = "Album A",
                durationMs = 180000, filePath = "/path/a.mp3", albumArtUri = null, genre = null,
                dateAdded = 1000, isFavorite = false),
            TrackEntity(id = 2, title = "Song B", artist = "Artist B", album = "Album B",
                durationMs = 240000, filePath = "/path/b.mp3", albumArtUri = null, genre = null,
                dateAdded = 2000, isFavorite = true)
        )

        whenever(dao.getAllTracks()) thenReturn flowOf(expected)

        val repository = TrackRepositoryImpl(dao)
        val result = repository.getAllTracks().first()

        assertEquals(2, result.size)
        assertEquals("Song A", result[0].title)
        assertEquals("Song B", result[1].title)
    }

    @Test
    fun `searchTracks filters by query`() = runTest {
        val dao = mock<TrackDao>()
        val expected = listOf(
            TrackEntity(id = 1, title = "Summer Vibes", artist = "Artist", album = "Album",
                durationMs = 200000, filePath = "/path/summer.mp3", albumArtUri = null, genre = null,
                dateAdded = 1000, isFavorite = false)
        )

        whenever(dao.searchTracks("summer")) thenReturn flowOf(expected)

        val repository = TrackRepositoryImpl(dao)
        val result = repository.searchTracks("summer").first()

        assertEquals(1, result.size)
        assertEquals("Summer Vibes", result[0].title)
    }
}


package com.example.audioplayer

import android.content.Context
import androidx.room.Room
import com.example.audioplayer.data.AppDatabase
import com.example.audioplayer.data.PlaylistDao
import com.example.audioplayer.data.PlaylistEntity
import com.example.audioplayer.data.PlaylistRepositoryImpl
import com.example.audioplayer.data.PlaylistTrackCrossRef
import com.example.audioplayer.data.TrackDao
import com.example.audioplayer.data.TrackEntity
import com.example.audioplayer.data.TrackRepositoryImpl
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pointing a missing track at the file it moved to must not cost him anything.
 *
 * These run against a real Room database with the foreign keys live, because the thing that is
 * being checked is exactly what the cascade does: a row that is re-inserted is a row that is
 * deleted first, and that would take its playlist entries with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MissingFileRecoveryTest {

    private lateinit var database: AppDatabase
    private lateinit var trackDao: TrackDao
    private lateinit var playlistDao: PlaylistDao
    private lateinit var trackRepository: TrackRepositoryImpl
    private lateinit var playlistRepository: PlaylistRepositoryImpl

    @Before
    fun setUp() {
        val context: Context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        trackDao = database.trackDao()
        playlistDao = database.playlistDao()
        trackRepository = TrackRepositoryImpl(trackDao)
        playlistRepository = PlaylistRepositoryImpl(playlistDao)
    }

    @After
    fun tearDown() = database.close()

    private fun track(path: String, title: String, favourite: Boolean = false) = TrackEntity(
        id = 0,
        title = title,
        artist = "Amadou Balake",
        album = "Live",
        durationMs = 214000,
        filePath = path,
        albumArtUri = null,
        genre = null,
        dateAdded = 1L,
        isFavorite = favourite,
        volumeName = "external_primary",
        relativePath = "Music/Amadou"
    )

    private suspend fun playlist(name: String = "Late night"): Long =
        playlistDao.insertPlaylist(PlaylistEntity(name = name, coverArtUri = null, createdAt = 1L))

    @Test
    fun `pointing a track at the file it moved to keeps its place and its plays`() = runTest {
        val listId = playlist()
        val id = trackDao.insertTrack(track("/old/balaya.mp3", "Balaya", favourite = true))
        trackDao.recordPlay(id, 5_000L)
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(listId, id, 0))

        trackRepository.repathTrack(id, "/music/amadou/balaya.mp3", "external_primary", "Music/Amadou")

        val stored = trackDao.getTrackById(id)
        assertEquals("/music/amadou/balaya.mp3", stored?.filePath)
        assertEquals("Music/Amadou", stored?.relativePath)
        assertTrue(stored?.isFavorite == true)
        assertEquals(1, stored?.playCount)
        assertEquals(5_000L, stored?.lastPlayedAt)
        assertEquals(listOf(id), playlistDao.getPlaylistTrackRefs(listId).map { it.trackId })
    }

    @Test
    fun `folding a missing entry into the row the scan found keeps one entry and the history`() = runTest {
        val listId = playlist()
        val stale = trackDao.insertTrack(track("/old/balaya.mp3", "Balaya", favourite = true))
        trackDao.recordPlay(stale, 9_000L)
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(listId, stale, 0))
        val found = trackDao.insertTrack(track("/music/amadou/balaya.mp3", "Balaya"))

        // The three steps locateTrack runs when the scan has already stored the moved file.
        trackRepository.carryOver(stale, found)
        playlistRepository.moveTrackReferences(stale, found)
        trackRepository.deleteTrack(stale)

        val kept = trackDao.getTrackById(found)
        assertTrue(kept?.isFavorite == true)
        assertEquals(1, kept?.playCount)
        assertEquals(9_000L, kept?.lastPlayedAt)
        assertEquals(listOf(found), playlistDao.getPlaylistTrackRefs(listId).map { it.trackId })
        assertNull(trackDao.getTrackById(stale))
    }

    @Test
    fun `folding does not put the same track in a playlist twice`() = runTest {
        val listId = playlist()
        val stale = trackDao.insertTrack(track("/old/balaya.mp3", "Balaya"))
        val found = trackDao.insertTrack(track("/music/amadou/balaya.mp3", "Balaya"))
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(listId, stale, 0))
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(listId, found, 1))

        playlistRepository.moveTrackReferences(stale, found)

        assertEquals(listOf(found), playlistDao.getPlaylistTrackRefs(listId).map { it.trackId })
    }

    @Test
    fun `removing a track from the library takes its playlist entries with it`() = runTest {
        val listId = playlist()
        val id = trackDao.insertTrack(track("/music/gone.mp3", "Gone"))
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(listId, id, 0))

        trackRepository.deleteTrack(id)

        assertEquals(emptyList(), playlistDao.getPlaylistTrackRefs(listId))
    }
}

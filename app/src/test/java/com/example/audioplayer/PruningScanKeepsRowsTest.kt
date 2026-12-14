package com.example.audioplayer

import android.content.Context
import androidx.room.Room
import com.example.audioplayer.data.AppDatabase
import com.example.audioplayer.data.PlaylistEntity
import com.example.audioplayer.data.PlaylistTrackCrossRef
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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A scan that no longer sees a file must not take the row with it.
 *
 * The library is the only place a row is deleted now, on his tap, after a question. A scan that
 * looked in the wrong place - a card that was not in, a folder whose permission lapsed - has to
 * leave the row, its favourite flag and its playlist place exactly where they were, and say the
 * file was not found.
 *
 * These run against a real Room database with the foreign keys live, because the thing being
 * checked is the cascade: a deleted row takes its playlist entries with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PruningScanKeepsRowsTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TrackRepositoryImpl

    @Before
    fun setUp() {
        val context: Context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TrackRepositoryImpl(database.trackDao())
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
        isFavorite = favourite
    )

    @Test
    fun `a whole-device scan that no longer sees a file keeps its row and its playlist place`() = runTest {
        val listId = database.playlistDao().insertPlaylist(
            PlaylistEntity(name = "Late night", coverArtUri = null, createdAt = 1L)
        )
        val staying = database.trackDao().insertTrack(track("/music/here.mp3", "Here"))
        val gone = database.trackDao().insertTrack(track("/music/gone.mp3", "Gone", favourite = true))
        database.playlistDao().insertPlaylistTrack(PlaylistTrackCrossRef(listId, gone, 0))

        // The scan sees one of the two files and nothing else.
        val plan = repository.mergeTracks(listOf(track("/music/here.mp3", "Here")), prune = true)

        assertEquals(1, plan.notFound)
        assertEquals(2, database.trackDao().getAllTracksOnce().size)
        val kept = database.trackDao().getTrackById(gone)
        assertNotNull(kept, "a scan must not delete the row of a file it did not see")
        assertTrue(kept.isFavorite, "the favourite flag survives the scan")
        assertEquals("Gone", kept.title)
        assertEquals(listOf(gone), database.playlistDao().getPlaylistTrackRefs(listId).map { it.trackId })
        assertNotNull(database.trackDao().getTrackById(staying))
    }

    @Test
    fun `removing a row from the library is the only thing that takes a playlist entry`() = runTest {
        val listId = database.playlistDao().insertPlaylist(
            PlaylistEntity(name = "Late night", coverArtUri = null, createdAt = 1L)
        )
        val id = database.trackDao().insertTrack(track("/music/gone.mp3", "Gone"))
        database.playlistDao().insertPlaylistTrack(PlaylistTrackCrossRef(listId, id, 0))

        repository.deleteTrack(id)

        assertEquals(emptyList(), database.playlistDao().getPlaylistTrackRefs(listId))
    }
}

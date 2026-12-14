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
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A rescan must not take playlist membership with it.
 *
 * `TrackDao.insertTracks` uses `OnConflictStrategy.REPLACE`, and SQLite implements REPLACE as a
 * delete followed by an insert. `PlaylistTrackCrossRef` cascades on delete, so re-inserting a track
 * that was already stored quietly removed it from every playlist. These tests run against a real
 * Room database with the foreign keys enforced, so the cascade is live rather than mocked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScanKeepsPlaylistMembershipTest {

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
        artist = "Amr Hassan",
        album = "Live",
        durationMs = 240000,
        filePath = path,
        albumArtUri = null,
        genre = null,
        dateAdded = 1L,
        isFavorite = favourite
    )

    @Test
    fun theForeignKeysAreEnforced() {
        database.openHelper.writableDatabase.query("PRAGMA foreign_keys").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0), "the cascade has to be live for this test to mean anything")
        }
    }

    @Test
    fun rescanningATrackKeepsItsPlaylistEntryAndFavourite() = runTest {
        val trackDao = database.trackDao()
        val playlistDao = database.playlistDao()

        val trackId = trackDao.insertTrack(track("/music/live.mp3", "Wahashtiny", favourite = true))
        val playlistId = playlistDao.insertPlaylist(
            PlaylistEntity(name = "Late night", coverArtUri = null, createdAt = 1L)
        )
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId, position = 0))

        // The same file comes back from a scan with fresh metadata, which is what a rescan does.
        repository.mergeTracks(listOf(track("/music/live.mp3", "Wahashtiny (live)")), prune = true)

        val stored = trackDao.getTrackById(trackId)
        assertEquals("Wahashtiny (live)", stored?.title, "the scan should update the row in place")
        assertTrue(stored?.isFavorite == true, "the favourite flag must survive a rescan")
        assertEquals(
            listOf(trackId),
            playlistDao.getPlaylistTrackRefs(playlistId).map { it.trackId },
            "the playlist entry must still point at the track"
        )
    }

    @Test
    fun aTrackThatIsGoneStillLeavesItsPlaylist() = runTest {
        val trackDao = database.trackDao()
        val playlistDao = database.playlistDao()

        val gone = trackDao.insertTrack(track("/music/gone.mp3", "Gone"))
        val kept = trackDao.insertTrack(track("/music/kept.mp3", "Kept"))
        val playlistId = playlistDao.insertPlaylist(
            PlaylistEntity(name = "Mixed", coverArtUri = null, createdAt = 1L)
        )
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(playlistId = playlistId, trackId = gone, position = 0))
        playlistDao.insertPlaylistTrack(PlaylistTrackCrossRef(playlistId = playlistId, trackId = kept, position = 1))

        repository.mergeTracks(listOf(track("/music/kept.mp3", "Kept")), prune = true)

        // Changed deliberately: a scan no longer deletes the row of a file it did not see, so the
        // entry stays too. The library's clean-up is the only thing that removes a row, and only on
        // his tap; PruningScanKeepsRowsTest holds that side.
        assertEquals(
            listOf(gone, kept),
            playlistDao.getPlaylistTrackRefs(playlistId).map { it.trackId },
            "a scan must leave the playlist entry of a file it did not see where it is"
        )
        assertNotNull(trackDao.getTrackById(gone), "the row of a missing file stays until he removes it")
    }
}

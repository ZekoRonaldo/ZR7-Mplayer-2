package com.example.audioplayer

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.example.audioplayer.data.AppDatabase
import com.example.audioplayer.data.MIGRATION_6_7
import com.example.audioplayer.data.TrackEntity
import com.example.audioplayer.data.TrackLoudnessEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertEquals

/**
 * The upgrade that adds the loudness table, run the way it will run on his phone.
 *
 * A database is built at the current version, then put back to the version before the table existed
 * and opened again through Room with the migration registered. Room runs the migration and then
 * validates the whole schema against the entities, so a migration that gets a column type wrong
 * fails here rather than on his phone after an update. The track that was in the library has to
 * still be there afterwards, and a measurement has to be storable in the new table.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoudnessMigrationTest {

    private lateinit var context: Context
    private lateinit var file: File

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        file = File(context.cacheDir, "loudness-migration.db")
        file.delete()
    }

    @After
    fun tearDown() {
        file.delete()
    }

    @Test
    fun `a library from before the loudness table keeps its tracks and gains the table`() = runTest {
        var database = open()
        database.trackDao().insertTrack(
            TrackEntity(
                title = "Kept",
                artist = "Artist",
                album = "Album",
                durationMs = 180_000,
                filePath = "content://media/external/audio/media/1",
                albumArtUri = null,
                genre = null,
                dateAdded = 1L,
                isFavorite = true,
                volumeName = "external_primary",
                relativePath = "Music/Artist/Album"
            )
        )
        database.close()

        // Back to the version before this table existed, which is what an installed library is.
        SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { raw ->
            raw.execSQL("DROP TABLE IF EXISTS `track_loudness`")
            raw.version = 6
        }

        database = open()
        database.trackLoudnessDao().upsert(
            TrackLoudnessEntity(path = "content://media/external/audio/media/1", lufs = -18.5, measuredAt = 2L)
        )
        assertEquals(1, database.trackLoudnessDao().count())
        assertEquals(
            -18.5,
            database.trackLoudnessDao().forPath("content://media/external/audio/media/1")?.lufs ?: 0.0,
            0.001
        )
        database.close()

        SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
            raw.rawQuery("SELECT COUNT(*) FROM tracks", null).use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    private fun open(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, file.absolutePath)
        .addMigrations(MIGRATION_6_7)
        .allowMainThreadQueries()
        .build()
}

package com.example.audioplayer

import android.content.Context
import androidx.room.Room
import com.example.audioplayer.data.AppDatabase
import com.example.audioplayer.data.LoudnessRepository
import com.example.audioplayer.data.TrackEntity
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
import kotlin.test.assertNull

/**
 * The loudness table, on a database that already holds a library.
 *
 * The table is created on first use rather than by a schema version, so the thing to prove is that
 * asking for it on a library that predates it leaves that library exactly as it was and stores a
 * measurement afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoudnessStorageTest {

    private lateinit var context: Context
    private lateinit var file: File

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        file = File(context.cacheDir, "loudness-storage.db")
        file.delete()
    }

    @After
    fun tearDown() {
        file.delete()
    }

    @Test
    fun `a library that predates the table keeps its tracks and gains the table`() = runTest {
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

        val store = LoudnessRepository(context)
        assertNull(store.forPath("content://media/external/audio/media/1"))
        store.save("content://media/external/audio/media/1", -18.5)
        assertEquals(1, store.count())
        assertEquals(-18.5, store.forPath("content://media/external/audio/media/1")?.lufs ?: 0.0, 0.001)
        assertEquals(1, store.all().size)

        database = open()
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM tracks").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
        database.close()
    }

    private fun open(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, file.absolutePath)
        .allowMainThreadQueries()
        .build()
}

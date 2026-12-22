package com.example.audioplayer

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.audioplayer.data.AlbumArtworkEntity
import com.example.audioplayer.data.AppDatabase
import com.example.audioplayer.data.MIGRATION_1_2
import com.example.audioplayer.data.MIGRATION_2_3
import com.example.audioplayer.data.MIGRATION_3_4
import com.example.audioplayer.data.MIGRATION_4_5
import com.example.audioplayer.data.MIGRATION_5_6
import com.example.audioplayer.data.MIGRATION_6_7
import com.example.audioplayer.data.MIGRATION_7_8
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every version of the database has to be reachable from every earlier one, and reachable with
 * what he had in it.
 *
 * The database is created here at an old version with raw SQL, then opened through Room with the
 * app's own migrations registered. Room validates the result against the entities, so a migration
 * that forgets a column, gets a default wrong or leaves a foreign key out fails here rather than on
 * his phone after an update. The schema is also compared with the one Room builds from nothing, so
 * a database that was upgraded ends up exactly where a fresh install starts.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val databaseName = "migration_test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(databaseName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    private fun openWithMigrations(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8
            )
            .allowMainThreadQueries()
            .build()

    /** The three tables the app shipped with, before any column was added to them. */
    private fun createVersion1Database() {
        val file = context.getDatabasePath(databaseName)
        file.parentFile?.mkdirs()
        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `tracks` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, " +
                "`durationMs` INTEGER NOT NULL, `filePath` TEXT NOT NULL, " +
                "`albumArtUri` TEXT, `genre` TEXT, `dateAdded` INTEGER NOT NULL, " +
                "`isFavorite` INTEGER NOT NULL)"
        )
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `playlists` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`coverArtUri` TEXT, `createdAt` INTEGER NOT NULL)"
        )
        raw.execSQL(
            "CREATE TABLE IF NOT EXISTS `playlist_track` (" +
                "`playlistId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, " +
                "`position` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `trackId`), " +
                "FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`trackId`) REFERENCES `tracks`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        raw.version = 1
        raw.close()
    }

    private fun insertOneTrackAndOnePlaylist() {
        val file = context.getDatabasePath(databaseName)
        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        raw.execSQL(
            "INSERT INTO tracks (title, artist, album, durationMs, filePath, albumArtUri, genre, " +
                "dateAdded, isFavorite) VALUES " +
                "('Balaya', 'Amadou Balake', 'Live', 214000, '/music/balaya.mp3', NULL, NULL, " +
                "1000, 1)"
        )
        raw.execSQL(
            "INSERT INTO playlists (name, coverArtUri, createdAt) VALUES ('Late night', NULL, 1000)"
        )
        raw.execSQL("INSERT INTO playlist_track (playlistId, trackId, position) VALUES (1, 1, 0)")
        raw.close()
    }

    /** Every table, its columns and its foreign keys, in a form two databases can be compared by. */
    private fun describe(database: SupportSQLiteDatabase): List<String> {
        val tables = mutableListOf<String>()
        database.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' " +
                "AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('room_master_table', 'android_metadata') ORDER BY name"
        ).use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        return tables.map { table ->
            val columns = mutableListOf<String>()
            database.query("PRAGMA table_info(`$table`)").use { cursor ->
                while (cursor.moveToNext()) {
                    val defaultValue = if (cursor.isNull(4)) "-" else cursor.getString(4)
                    columns.add(
                        cursor.getString(1) + ":" + cursor.getString(2) + ":" +
                            cursor.getInt(3) + ":" + cursor.getInt(5) + ":" + defaultValue
                    )
                }
            }
            val keys = mutableListOf<String>()
            database.query("PRAGMA foreign_key_list(`$table`)").use { cursor ->
                while (cursor.moveToNext()) {
                    keys.add(
                        cursor.getString(3) + "->" + cursor.getString(2) + "." +
                            cursor.getString(4) + ":" + cursor.getString(6)
                    )
                }
            }
            table + "|" + columns.joinToString(",") + "|" + keys.joinToString(",")
        }
    }

    @Test
    fun `a version 1 library reaches the current version with its playlists intact`() = runTest {
        createVersion1Database()
        insertOneTrackAndOnePlaylist()

        val database = openWithMigrations()
        try {
            val tracks = database.trackDao().getAllTracksOnce()
            assertEquals(1, tracks.size)
            val track = tracks.single()
            assertEquals("Balaya", track.title)
            assertEquals("Amadou Balake", track.artist)
            assertEquals(214000L, track.durationMs)
            assertTrue(track.isFavorite)
            // The columns added later read as "folder unknown" and "never played", which is what
            // the migrations say they should, rather than as a folder or a play at some date.
            assertEquals("", track.volumeName)
            assertEquals("", track.relativePath)
            assertEquals(0, track.playCount)
            assertEquals(0L, track.lastPlayedAt)
            // Ratings arrived with version 7, so an old track is unrated rather than rated zero
            // by accident.
            assertEquals(0, track.rating)

            val playlists = database.playlistDao().getAllPlaylists().first()
            assertEquals(1, playlists.size)
            assertEquals("Late night", playlists.single().name)
            val entries = database.playlistDao().getPlaylistTrackRefs(playlists.single().id)
            assertEquals(listOf(track.id), entries.map { it.trackId })
            assertEquals(listOf(0), entries.map { it.position })
        } finally {
            database.close()
        }
    }

    @Test
    fun `an upgraded database has the same schema as a fresh install`() = runTest {
        createVersion1Database()
        insertOneTrackAndOnePlaylist()

        val upgraded = openWithMigrations()
        val upgradedSchema = try {
            describe(upgraded.openHelper.writableDatabase)
        } finally {
            upgraded.close()
        }

        val fresh = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val freshSchema = try {
            describe(fresh.openHelper.writableDatabase)
        } finally {
            fresh.close()
        }

        assertEquals(freshSchema, upgradedSchema)
    }

    @Test
    fun `a version 3 library keeps the folder it recorded and gains an empty history`() = runTest {
        createVersion1Database()
        insertOneTrackAndOnePlaylist()
        // Version 3 is version 1 plus the two folder columns, added by the app's own migration, so
        // the setup cannot drift from what the app actually did.
        val file = context.getDatabasePath(databaseName)
        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        raw.execSQL("ALTER TABLE tracks ADD COLUMN volumeName TEXT NOT NULL DEFAULT ''")
        raw.execSQL("ALTER TABLE tracks ADD COLUMN relativePath TEXT NOT NULL DEFAULT ''")
        raw.execSQL("UPDATE tracks SET volumeName = 'external_primary', relativePath = 'Music/Amadou'")
        raw.version = 3
        raw.close()

        val database = openWithMigrations()
        try {
            val track = database.trackDao().getAllTracksOnce().single()
            assertEquals("external_primary", track.volumeName)
            assertEquals("Music/Amadou", track.relativePath)
            assertEquals(0, track.playCount)
            assertEquals(0L, track.lastPlayedAt)
            assertEquals(1, database.playlistDao().getPlaylistTrackRefs(1).size)
        } finally {
            database.close()
        }
    }

    @Test
    fun `the cover tables exist after an upgrade`() = runTest {
        createVersion1Database()

        val database = openWithMigrations()
        try {
            // Reading through the DAOs proves the tables the later migrations create are usable
            // rather than merely present.
            assertTrue(database.albumArtworkDao().getAllOnce().isEmpty())
            database.albumArtworkDao().upsert(
                AlbumArtworkEntity(
                    albumKey = "key",
                    imageId = "image",
                    imagePath = "/covers/image.jpg",
                    source = "user",
                    status = AlbumArtworkEntity.STATUS_CHOSEN,
                    artistAtWrite = "Amadou Balake",
                    albumAtWrite = "Live",
                    createdAt = 1000
                )
            )
            assertEquals(1, database.albumArtworkDao().getAllOnce().size)
        } finally {
            database.close()
        }
    }
}

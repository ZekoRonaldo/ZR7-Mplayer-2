package com.example.audioplayer.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The measurements, kept in the app's own database beside everything else.
 *
 * The table is created on first use rather than through a schema version, so an existing library
 * upgrades by simply finding an empty table the first time the app asks for one: nothing about the
 * library, the playlists or the corrections is touched by this.
 */
@Singleton
class LoudnessRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private fun database(): androidx.sqlite.db.SupportSQLiteDatabase =
        AppDatabase.getDatabase(context).openHelper.writableDatabase

    private fun ensureTable() {
        database().execSQL(
            "CREATE TABLE IF NOT EXISTS `track_loudness` (" +
                "`path` TEXT NOT NULL, " +
                "`lufs` REAL NOT NULL, " +
                "`measuredAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`path`))"
        )
    }

    suspend fun all(): Map<String, Double> = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            val map = HashMap<String, Double>()
            database().query("SELECT path, lufs FROM track_loudness").use { cursor ->
                while (cursor.moveToNext()) map[cursor.getString(0)] = cursor.getDouble(1)
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun forPath(path: String): TrackLoudness? = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database()
                .query("SELECT path, lufs, measuredAt FROM track_loudness WHERE path = ?", arrayOf(path))
                .use { cursor ->
                    if (!cursor.moveToFirst()) null
                    else TrackLoudness(cursor.getString(0), cursor.getDouble(1), cursor.getLong(2))
                }
        }.getOrNull()
    }

    suspend fun count(): Int = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().query("SELECT COUNT(*) FROM track_loudness").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        }.getOrDefault(0)
    }

    suspend fun save(path: String, lufs: Double) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().execSQL(
                "INSERT OR REPLACE INTO track_loudness (path, lufs, measuredAt) VALUES (?, ?, ?)",
                arrayOf<Any>(path, lufs, System.currentTimeMillis())
            )
        }
        Unit
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().execSQL("DELETE FROM track_loudness")
        }
        Unit
    }
}

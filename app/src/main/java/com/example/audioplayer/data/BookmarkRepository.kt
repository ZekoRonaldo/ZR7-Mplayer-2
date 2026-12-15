package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.Bookmark
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The places he has kept, in the app's own database.
 *
 * Same pattern as the stations and the measurements: the table appears the first time it is asked
 * for, so nothing about an existing library changes when this feature arrives.
 */
@Singleton
class BookmarkRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private fun database(): androidx.sqlite.db.SupportSQLiteDatabase =
        AppDatabase.getDatabase(context).openHelper.writableDatabase

    private fun ensureTable() {
        database().execSQL(
            "CREATE TABLE IF NOT EXISTS `bookmarks` (" +
                "`id` TEXT NOT NULL, `trackPath` TEXT NOT NULL, `positionMs` INTEGER NOT NULL, " +
                "`label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }

    suspend fun all(): List<Bookmark> = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            val marks = ArrayList<Bookmark>()
            database()
                .query("SELECT id, trackPath, positionMs, label, createdAt FROM bookmarks ORDER BY positionMs")
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        marks.add(
                            Bookmark(
                                id = cursor.getString(0),
                                trackPath = cursor.getString(1),
                                positionMs = cursor.getLong(2),
                                label = cursor.getString(3),
                                createdAt = cursor.getLong(4)
                            )
                        )
                    }
                }
            marks
        }.getOrDefault(emptyList())
    }

    suspend fun save(bookmark: Bookmark) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().execSQL(
                "INSERT OR REPLACE INTO bookmarks (id, trackPath, positionMs, label, createdAt) " +
                    "VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any>(bookmark.id, bookmark.trackPath, bookmark.positionMs, bookmark.label, bookmark.createdAt)
            )
        }
        Unit
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().execSQL("DELETE FROM bookmarks WHERE id = ?", arrayOf<Any>(id))
        }
        Unit
    }
}

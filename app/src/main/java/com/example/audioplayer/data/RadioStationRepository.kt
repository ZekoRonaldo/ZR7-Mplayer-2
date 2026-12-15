package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.RadioStation
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The stations he keeps, in the app's own database.
 *
 * The table is made when it is first asked for, so an existing library gains the feature without a
 * schema version moving and without touching anything already stored.
 */
@Singleton
class RadioStationRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private fun database(): androidx.sqlite.db.SupportSQLiteDatabase =
        AppDatabase.getDatabase(context).openHelper.writableDatabase

    private fun ensureTable() {
        database().execSQL(
            "CREATE TABLE IF NOT EXISTS `radio_stations` (" +
                "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `url` TEXT NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
    }

    suspend fun all(): List<RadioStation> = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            val stations = ArrayList<RadioStation>()
            database().query("SELECT id, name, url FROM radio_stations ORDER BY name").use { cursor ->
                while (cursor.moveToNext()) {
                    stations.add(RadioStation(cursor.getString(0), cursor.getString(1), cursor.getString(2)))
                }
            }
            stations
        }.getOrDefault(emptyList())
    }

    suspend fun save(station: RadioStation) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().execSQL(
                "INSERT OR REPLACE INTO radio_stations (id, name, url) VALUES (?, ?, ?)",
                arrayOf<Any>(station.id, station.name, station.url)
            )
        }
        Unit
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        runCatching {
            ensureTable()
            database().execSQL("DELETE FROM radio_stations WHERE id = ?", arrayOf<Any>(id))
        }
        Unit
    }
}

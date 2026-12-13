package com.example.audioplayer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        TrackOverrideEntity::class
    ],
    version = 4
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun trackOverrideDao(): TrackOverrideDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "audio_player_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Future schema migrations go here
    }
}

/**
 * Adds the two columns that say where a track lives.
 *
 * Existing rows get empty values, which the library reads as "folder unknown" rather than as a
 * folder match, so upgrading cannot make an old track look like it is inside a chosen folder.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE tracks ADD COLUMN volumeName TEXT NOT NULL DEFAULT ''")
        database.execSQL("ALTER TABLE tracks ADD COLUMN relativePath TEXT NOT NULL DEFAULT ''")
    }
}

/**
 * Adds the table that holds the app's own corrections.
 *
 * Its primary key is the pair of the file path and the field, so a second correction for the same
 * field replaces the first instead of piling up.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `track_overrides` (" +
                "`path` TEXT NOT NULL, " +
                "`documentId` TEXT NOT NULL, " +
                "`field` TEXT NOT NULL, " +
                "`value` TEXT NOT NULL, " +
                "`source` TEXT NOT NULL, " +
                "`titleAtWrite` TEXT NOT NULL, " +
                "`artistAtWrite` TEXT NOT NULL, " +
                "`durationMs` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`path`, `field`))"
        )
    }
}

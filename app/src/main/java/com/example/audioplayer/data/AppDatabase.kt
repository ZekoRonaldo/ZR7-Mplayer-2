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
        TrackOverrideEntity::class,
        AlbumArtworkEntity::class,
        TrackLoudnessEntity::class
    ],
    version = 7
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun trackOverrideDao(): TrackOverrideDao
    abstract fun albumArtworkDao(): AlbumArtworkDao
    abstract fun trackLoudnessDao(): TrackLoudnessDao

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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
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

/**
 * Adds the table that holds an album's cover, and the covers he turned down.
 *
 * Keyed on the album and the image together, so choosing a cover and rejecting one cannot collide,
 * and a rejection of one image does not stop a different cover for the same album being offered.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `album_artwork` (" +
                "`albumKey` TEXT NOT NULL, " +
                "`imageId` TEXT NOT NULL, " +
                "`imagePath` TEXT NOT NULL, " +
                "`source` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`artistAtWrite` TEXT NOT NULL, " +
                "`albumAtWrite` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`albumKey`, `imageId`))"
        )
    }
}


/**
 * Adds the play count and the last-played time to every track.
 *
 * Both default to zero, which reads as "never played" rather than as a track played at the start of
 * 1970, so the library he already has shows no history instead of a false one.
 */
/**
 * The measured loudness of each track, for the levelling that used to depend on a tag he does not
 * have. A new table rather than a column on the track, because a measurement is about the file and
 * is keyed by its path, the same way his corrections are.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE IF NOT EXISTS `track_loudness` (" +
                "`path` TEXT NOT NULL, " +
                "`lufs` REAL NOT NULL, " +
                "`measuredAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`path`))"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE tracks ADD COLUMN playCount INTEGER NOT NULL DEFAULT 0")
        database.execSQL("ALTER TABLE tracks ADD COLUMN lastPlayedAt INTEGER NOT NULL DEFAULT 0")
    }
}

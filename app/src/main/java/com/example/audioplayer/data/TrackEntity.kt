package com.example.audioplayer.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val filePath: String,
    val albumArtUri: String?,
    val genre: String?,
    val dateAdded: Long,
    val isFavorite: Boolean,
    /**
     * The volume the file sits on, in MediaStore's naming ("external_primary" for internal
     * storage), and its path inside that volume ("Music/WhatsApp Audio"). Together they decide
     * whether the track falls inside the folders the user chose to scan.
     *
     * Both default to empty, which is what a row stored before this was recorded looks like.
     */
    @ColumnInfo(defaultValue = "") val volumeName: String = "",
    @ColumnInfo(defaultValue = "") val relativePath: String = "",

    /**
     * How many times he has played this track, and when he last did.
     *
     * Both are zero until he plays it, which is also what a row stored before this was recorded
     * looks like, so nothing has to be guessed for the tracks already in his library.
     */
    @ColumnInfo(defaultValue = "0") val playCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val lastPlayedAt: Long = 0,

    /**
     * His own rating for the track: 0 for unrated, up to 5.
     *
     * Zero is also what every row stored before ratings existed reads as, so an upgrade cannot
     * make a track look rated, and nothing has to be guessed for the library he already has.
     */
    @ColumnInfo(defaultValue = "0") val rating: Int = 0
)

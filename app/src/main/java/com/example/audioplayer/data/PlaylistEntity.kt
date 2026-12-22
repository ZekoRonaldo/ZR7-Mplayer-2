package com.example.audioplayer.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val coverArtUri: String?,
    val createdAt: Long,
    /**
     * The one character shown on the playlist's card, chosen when it is made.
     *
     * Empty on every playlist written before playlists had an icon, which the card reads as "draw
     * the app's own tile instead" rather than as a missing value.
     */
    @ColumnInfo(defaultValue = "''")
    val emoji: String = ""
)

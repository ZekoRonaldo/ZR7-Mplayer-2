package com.example.audioplayer.data

import androidx.room.Entity

/**
 * A cover he chose for an album, or one he turned down.
 *
 * The image itself is a file in the app's own cache; nothing is written into the audio file, and
 * the audio folder is never touched. A rejection is stored for the same reason a choice is: so the
 * next scan cannot quietly offer him the same picture again.
 */
@Entity(tableName = "album_artwork", primaryKeys = ["albumKey", "imageId"])
data class AlbumArtworkEntity(
    val albumKey: String,
    val imageId: String,
    val imagePath: String,
    val source: String,
    val status: String,
    val artistAtWrite: String,
    val albumAtWrite: String,
    val createdAt: Long
) {
    companion object {
        const val STATUS_CHOSEN = "chosen"
        const val STATUS_REJECTED = "rejected"
    }
}

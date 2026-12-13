package com.example.audioplayer.data

import androidx.room.Entity

/**
 * One correction to a track's metadata, kept in the app's own database.
 *
 * The track row itself is always what the scan read; this table holds what the app should show
 * instead, and where that came from. Nothing here is ever written to the audio file.
 *
 * The identity is deliberately three-way. [path] is the first key, because a correction belongs to
 * a file. [documentId] is the second, because a rename inside a volume keeps the same document.
 * [titleAtWrite], [artistAtWrite] and [durationMs] are the third, so a file that moved to another
 * volume - where both the path and the document id change - can still be recognised.
 */
@Entity(tableName = "track_overrides", primaryKeys = ["path", "field"])
data class TrackOverrideEntity(
    val path: String,
    val documentId: String,
    val field: String,
    val value: String,
    val source: String,
    val titleAtWrite: String,
    val artistAtWrite: String,
    val durationMs: Long,
    val createdAt: Long
) {
    companion object {
        const val FIELD_ARTIST = "artist"
        const val FIELD_TITLE = "title"
        const val FIELD_ALBUM = "album"

        /** Read from the file itself, so it is a fact. */
        const val SOURCE_TAG = "tag"

        /** Worked out from the file name or folder, so it is a suggestion. */
        const val SOURCE_INFERRED = "inferred"

        /** Typed or chosen by the user, so it wins over everything else. */
        const val SOURCE_USER = "user"
    }
}

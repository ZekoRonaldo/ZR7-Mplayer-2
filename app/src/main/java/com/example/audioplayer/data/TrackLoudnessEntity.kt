package com.example.audioplayer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * What one track measured, so it is measured once and not on every play.
 *
 * Keyed by the path the scan recorded, the same key the corrections use, so a track keeps its
 * measurement across a rescan. A measurement is not a correction: it says what the file is, not
 * what he wants it to be called.
 */
@Entity(tableName = "track_loudness")
data class TrackLoudnessEntity(
    @PrimaryKey val path: String,
    /** Integrated loudness in LUFS. */
    val lufs: Double,
    val measuredAt: Long
)

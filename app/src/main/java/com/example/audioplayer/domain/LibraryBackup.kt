package com.example.audioplayer.domain

import kotlin.math.abs

/**
 * What a backup holds, and how a saved entry finds its track again.
 *
 * A backup is a list of names and references, not a copy of the library: playlists by name, and
 * each entry by its file path first and its title and length second. That way a restore still works
 * after the scan has given a track a new database id, and a file that moved to another folder is
 * recognised by what it is rather than where it was.
 */
object LibraryBackup {

    const val VERSION = 1

    /** How close two lengths have to be for a moved file to still be recognised. */
    const val DURATION_TOLERANCE_MS = 2000L

    /** One saved entry. */
    data class TrackRef(
        val path: String,
        val title: String,
        val artist: String,
        val durationMs: Long
    )

    /** One saved playlist, in the order it was played. */
    data class PlaylistBackup(val name: String, val tracks: List<TrackRef>)

    /** Everything the backup keeps. */
    data class Snapshot(
        val version: Int,
        val createdAt: Long,
        val favourites: List<TrackRef>,
        val playlists: List<PlaylistBackup>
    ) {
        val trackCount: Int get() = favourites.size + playlists.sumOf { it.tracks.size }
        val isEmpty: Boolean get() = favourites.isEmpty() && playlists.isEmpty()
    }

    /** A track as the library knows it now, for matching a saved reference against. */
    data class KnownTrack(val path: String, val title: String, val durationMs: Long)

    /**
     * The index of the track a saved entry belongs to, or -1 when the library has no such track.
     *
     * The path is tried first. When no path matches, the title and the length are tried, which is
     * what survives a file being moved to another folder.
     */
    fun matchIndex(ref: TrackRef, known: List<KnownTrack>): Int {
        val byPath = known.indexOfFirst { it.path == ref.path }
        if (byPath >= 0) return byPath

        val wantedTitle = ref.title.trim().lowercase()
        if (wantedTitle.isEmpty()) return -1
        return known.indexOfFirst { candidate ->
            candidate.title.trim().lowercase() == wantedTitle &&
                (ref.durationMs <= 0L || candidate.durationMs <= 0L ||
                    abs(candidate.durationMs - ref.durationMs) <= DURATION_TOLERANCE_MS)
        }
    }

    /**
     * A name that can be created without overwriting a playlist that already exists.
     *
     * Restoring the same backup twice must not leave two playlists with one name, and must not
     * replace the list he has been using since.
     */
    fun freeName(wanted: String, taken: Set<String>): String {
        if (wanted !in taken) return wanted
        var suffix = 2
        while ("$wanted ($suffix)" in taken) suffix++
        return "$wanted ($suffix)"
    }
}

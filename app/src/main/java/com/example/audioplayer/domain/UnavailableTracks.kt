package com.example.audioplayer.domain

/**
 * A track whose file is not where the library last saw it.
 *
 * Two questions, and nothing else: which stored tracks the last scan did not see, and which file on
 * the device a stored track is now. The second one is [LibraryBackup.matchIndex] rather than a rule
 * of its own, so a moved file is recognised the same way a restored playlist finds its tracks: one
 * re-find rule in the app, and no second matcher to disagree with the first.
 */
object UnavailableTracks {

    /** What a row says when its file was not there. One string, so every list says the same words. */
    const val NOT_FOUND = "File not found"

    /** A stored row, in the terms the matching needs. */
    data class Stored(
        val id: Long,
        val path: String,
        val title: String,
        val artist: String,
        val durationMs: Long
    )

    /**
     * The ids of the stored tracks the scan did not see.
     *
     * Not seeing a file is not the same as the file being gone: a refused scan, or a folder that
     * could not be read, leaves rows out for reasons that have nothing to do with the files. This
     * reports only what it was asked about; the caller decides whether the scan could account for
     * them at all, and asks for nothing when it could not.
     */
    fun missingFrom(stored: List<Stored>, scannedPaths: Set<String>): Set<Long> =
        stored.filterNot { it.path in scannedPaths }.map { it.id }.toSet()

    /** The saved-reference form of a stored row. */
    fun refOf(track: Stored): LibraryBackup.TrackRef = LibraryBackup.TrackRef(
        path = track.path,
        title = track.title,
        artist = track.artist,
        durationMs = track.durationMs
    )

    /**
     * Which of the files on the device this track is now, as an index into [onDevice], or -1.
     *
     * Path first, then title and length within two seconds: the same rule a backup uses, so a file
     * that moved to another folder is recognised instead of being read as a second track.
     */
    fun locate(track: Stored, onDevice: List<LibraryBackup.KnownTrack>): Int =
        LibraryBackup.matchIndex(refOf(track), onDevice)
}

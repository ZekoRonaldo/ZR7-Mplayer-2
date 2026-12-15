package com.example.audioplayer.domain

data class Track(
    val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val filePath: String,
    val albumArtUri: String? = null,
    val genre: String? = null,
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,

    /** His own rating, 0 for unrated and up to 5. Zero is the value for a track never rated. */
    val rating: Int = 0,
    /**
     * Where the artist, title and album came from, when the app is showing something other than
     * what the scan read: "tag" for the file's own tag, "inferred" for a guess, "user" for a
     * correction he made. Null means the scan's own value, which is the normal case.
     */
    val artistSource: String? = null,
    val titleSource: String? = null,
    val albumSource: String? = null,

    /**
     * The folder the file sits in, as the scan recorded it ("Music/Amr Diab/Nour El Ain").
     *
     * Empty for a track stored before this was recorded, which the folder tree treats as no folder
     * rather than as a folder called "".
     */
    val relativePath: String = "",

    /** How many times it has been played, and when it last was. Zero until it is played. */
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0,

    /**
     * The cover the app itself is showing for this album, or null when the art comes from the file.
     *
     * Kept apart from [albumArtUri] so the screen can say which one it is looking at: a cover the
     * app chose can be dropped, while art inside the file cannot be removed without rewriting the
     * file, which this app never does.
     */
    val appCoverPath: String? = null
)

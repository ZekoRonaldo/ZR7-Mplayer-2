package com.example.audioplayer.domain

/**
 * What to call an album or an artist when the file did not say.
 *
 * A library of untagged files is the normal case here, not the edge: most of the user's tracks carry
 * no artist tag, so a screen that says "Unknown album" over and over is what he actually sees. When
 * the file says nothing, the folder it sits in is the name he will recognise, and every name worked
 * out that way is marked so the screen can say where it came from rather than passing it off as a
 * tag the file never had.
 */
object LibraryNames {

    const val UNKNOWN_ALBUM = "Unknown album"
    const val UNKNOWN_ARTIST = "Unknown artist"

    /** Folder names that say where music is kept, not what it is. */
    private val GENERIC = setOf(
        "music", "audio", "sounds", "sound", "song", "songs", "track", "tracks",
        "download", "downloads", "recordings", "record", "recorder", "voice recorder",
        "sdcard", "storage", "emulated", "0", "my music", "media", "audio files",
        "music files", "unknown", "unknown album", "unknown artist", "bluetooth"
    )

    /** A name to show, and whether the app worked it out from the folder rather than from the file. */
    data class Named(val name: String, val fromFolder: Boolean)

    /** True when a name says nothing: blank, null, or one of the placeholders a scan leaves behind. */
    fun isMissing(name: String?): Boolean {
        if (name == null) return true
        val trimmed = name.trim().lowercase()
        return trimmed.isEmpty() ||
            trimmed == "<unknown>" ||
            trimmed == "unknown" ||
            trimmed == "(unknown)" ||
            trimmed == "null" ||
            trimmed == UNKNOWN_ALBUM.lowercase() ||
            trimmed == UNKNOWN_ARTIST.lowercase()
    }

    /** The album to show: the file's own album, else the folder it sits in, else a plain label. */
    fun album(stored: String?, relativePath: String, filePath: String = ""): Named {
        if (!isMissing(stored)) return Named(stored.orEmpty().trim(), false)
        val guess = albumGuess(foldersOf(relativePath, filePath))
        return if (guess != null) Named(guess, true) else Named(UNKNOWN_ALBUM, false)
    }

    /** The artist to show: the file's own artist, else the folder above the album's, else a label. */
    fun artist(stored: String?, relativePath: String, filePath: String = ""): Named {
        if (!isMissing(stored)) return Named(stored.orEmpty().trim(), false)
        val guess = artistGuess(foldersOf(relativePath, filePath))
        return if (guess != null) Named(guess, true) else Named(UNKNOWN_ARTIST, false)
    }

    /** The folder name to use as an album, or null when that folder is only a place to keep music. */
    fun albumGuess(folders: List<String>): String? {
        val folder = folders.lastOrNull() ?: return null
        return folder.trim().takeIf { usable(it) }
    }

    /** The folder name to use as an artist: the folder the album folder sits in. */
    fun artistGuess(folders: List<String>): String? {
        if (folders.size < 2) return null
        return folders[folders.size - 2].trim().takeIf { usable(it) }
    }

    /**
     * The folders a track sits in, nearest last.
     *
     * The scan records the folder on its own, so that is used when it is there. A file path names
     * the whole storage, so the root it starts with is dropped: "storage" is not a name of his.
     */
    fun foldersOf(relativePath: String, filePath: String): List<String> {
        val relative = relativePath.replace('\\', '/').trim().trim('/')
        if (relative.isNotEmpty()) {
            return relative.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        }
        val path = filePath
            .replace('\\', '/')
            .substringAfter("://", filePath.replace('\\', '/'))
            .substringBeforeLast('/', "")
            .trim('/')
        if (path.isEmpty()) return emptyList()
        return path.split('/').map { it.trim() }.filter { it.isNotEmpty() }.drop(1)
    }

    private fun usable(folder: String): Boolean {
        val name = folder.trim()
        if (name.isEmpty()) return false
        if (name.lowercase() in GENERIC) return false
        return name.any { it.isLetter() }
    }
}

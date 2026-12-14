package com.example.audioplayer.domain

/**
 * A .m3u playlist: the plain list of file paths that every other player and every car stereo reads.
 *
 * Only what the format actually needs. One path per line, a line starting with '#' is a comment,
 * blank lines mean nothing. A path that contains a '#' is left exactly as it is - only a leading
 * '#' starts a comment - so a file called "Track #1.mp3" survives a round trip.
 */
object M3uPlaylist {

    const val HEADER = "#EXTM3U"

    /** The file for one playlist, in the order it plays. */
    fun export(paths: List<String>): String = buildString {
        appendLine(HEADER)
        appendLine("# Written by ZR7 Mplayer")
        paths.forEach { path ->
            val clean = path.trim()
            // A track with no path cannot be found again by any player, so it is left out rather
            // than written as a line that points nowhere.
            if (clean.isNotEmpty()) appendLine(clean)
        }
    }

    /** The paths a file holds, in order, with comments and blank lines dropped. */
    fun parse(text: String): List<String> =
        text.removePrefix("\uFEFF")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()

    /**
     * The playlist name a file suggests, from its own name.
     *
     * A file called "Late night.m3u" holds a playlist called "Late night". The name is only a
     * suggestion: the caller makes it unique before using it, so an import never overwrites a
     * playlist he already has.
     */
    /**
     * The last part of a path, which is how a track is found when the full path does not match.
     *
     * A file written on a computer names a drive the phone does not have ("D:\\Music\\song.mp3"),
     * and a file written by another app may hold a relative path. The name at the end is the part
     * that survives all of that.
     */
    fun fileNameOf(entry: String): String {
        val normalised = entry.trim().replace('\\', '/').trimEnd('/')
        return normalised.substringAfterLast('/').trim()
    }

    fun nameFrom(fileName: String): String {
        val trimmed = fileName.trim()
        val withoutExtension = trimmed.substringBeforeLast('.', trimmed)
        return withoutExtension.ifBlank { "Imported playlist" }
    }
}

package com.example.audioplayer.domain

/**
 * Guesses an artist, title or album from what is visible without tags: the file name and the
 * folders it sits in.
 *
 * Everything it produces is a suggestion. It never overwrites a tag, and the caller stores it with
 * the source "inferred" so the screen can say so and let the user correct it.
 */
object MetadataInference {

    /** One guess, with how much it should be trusted and the reason to show the user. */
    data class Suggestion(val value: String, val confidence: Int, val reason: String)

    private val TRACK_NUMBER = Regex("^\\d{1,3}[\\s._-]+")
    private val BRACKETS = Regex("\\s*[\\[(].*?[\\])]")
    private val EXTENSION = Regex("\\.[A-Za-z0-9]{2,4}$")

    /**
     * Artist and title from a name such as "Artist - Title.mp3", "01 - Artist - Title.mp3" or
     * "Artist - Album - 01 - Title.mp3". The last separator splits artist from title, because the
     * title is the part closest to the end.
     */
    fun fromFileName(fileName: String): Pair<Suggestion?, Suggestion?> {
        val withoutExtension = fileName.replace(EXTENSION, "")
        val cleaned = withoutExtension.replace(BRACKETS, "").trim()
        if (cleaned.isEmpty()) return null to null

        val parts = cleaned.split(" - ").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) {
            val title = cleanTrackNumber(cleaned)
            return null to title.takeIf { it.isNotEmpty() }
                ?.let { Suggestion(it, CONFIDENCE_TITLE_ONLY, "from the file name") }
        }

        val title = cleanTrackNumber(parts.last())
        val artistPart = parts[parts.size - 2]
        val artist = cleanTrackNumber(artistPart)
        val artistIsName = artist.isNotEmpty() && artist.any { it.isLetter() }

        return (if (artistIsName) {
            Suggestion(artist, CONFIDENCE_ARTIST_AND_TITLE, "from the file name")
        } else {
            null
        }) to title.takeIf { it.isNotEmpty() }
            ?.let { Suggestion(it, CONFIDENCE_ARTIST_AND_TITLE, "from the file name") }
    }

    /**
     * Album and artist from the folders: ".../Artist/Album/01 - Track.mp3" gives the album from the
     * file's own folder and the artist from the one above it.
     */
    fun fromFolder(relativePath: String): Pair<Suggestion?, Suggestion?> {
        val folders = relativePath.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (folders.isEmpty()) return null to null

        val albumFolder = folders.last()
        val artistFolder = folders.getOrNull(folders.size - 2)
        val album = albumFolder.takeIf { it.any { c -> c.isLetter() } }
            ?.let { Suggestion(it, CONFIDENCE_FOLDER, "from the folder name") }
        val artist = artistFolder?.takeIf { it.any { c -> c.isLetter() } }
            ?.let { Suggestion(it, CONFIDENCE_FOLDER - 10, "from the folder above it") }
        return artist to album
    }

    /** The file's own name, without any folder part. */
    fun fileNameOf(path: String): String = path.substringAfterLast('/')

    /** The folders above the file, in the form the scan stored them. */
    fun folderOf(relativePath: String): String =
        relativePath.substringBeforeLast('/', missingDelimiterValue = "")

    private fun cleanTrackNumber(value: String): String =
        value.replace(TRACK_NUMBER, "").trim()

    /** Both parts of the name agree, so this is the strongest guess available without a tag. */
    const val CONFIDENCE_ARTIST_AND_TITLE = 60

    /** Only a title is visible in the name. */
    const val CONFIDENCE_TITLE_ONLY = 45

    /** A folder name, which is a weaker signal than the file name. */
    const val CONFIDENCE_FOLDER = 40
}

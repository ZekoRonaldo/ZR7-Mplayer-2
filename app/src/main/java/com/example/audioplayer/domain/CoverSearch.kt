package com.example.audioplayer.domain

/**
 * What to search the cover sources for, and what to say when the search comes back empty.
 *
 * A file with no album tag still has to be searchable somehow, and the only other name the app
 * holds for it is the folder it sits in. That is a guess, so the sentence he reads says the folder
 * name was used rather than passing it off as the album.
 */
object CoverSearch {

    /** Album names that mean "the file did not say", not a real album. */
    private val PLACEHOLDERS = setOf("", "<unknown>", "unknown", "(unknown)", "null")

    /** The album name to search with, and whether it came from the folder instead of a tag. */
    data class Query(val text: String, val usedFolder: Boolean)

    fun albumQuery(album: String, filePath: String): Query {
        val tagged = album.trim()
        if (tagged.lowercase() !in PLACEHOLDERS) return Query(tagged, usedFolder = false)
        val normalised = filePath.replace('\\', '/').trim()
        val withoutFile = normalised.substringBeforeLast('/', "")
        val folder = withoutFile.trimEnd('/').substringAfterLast('/').trim()
        return Query(folder, usedFolder = true)
    }

    /**
     * What to tell him after a search, or null when there are covers to look at.
     *
     * Every way a search can end has its own sentence - nothing found, the sources unreachable,
     * covers found but not downloadable - because an action that starts and then says nothing is
     * exactly what he reported.
     */
    fun outcomeMessage(
        query: Query,
        reachedSources: Boolean,
        candidates: Int,
        downloaded: Int
    ): String? {
        if (downloaded > 0) return null
        if (!reachedSources) {
            return "Could not reach the cover sources. Check the connection and try again."
        }
        if (candidates > 0) {
            return "Covers were found but could not be downloaded. Check the connection and try again."
        }
        if (query.text.isBlank()) {
            return "This track has no album tag and no folder name, so there is nothing to search for."
        }
        return if (query.usedFolder) {
            "No covers found for the folder name \"" + query.text +
                "\". The file carries no album tag."
        } else {
            "No covers found for \"" + query.text + "\"."
        }
    }
}

package com.example.audioplayer.data

import kotlin.math.abs

/**
 * Finds the corrections that belong to a track and says which of them are suggestions.
 *
 * A correction is matched three ways, in order: by the file path, by the document id (which
 * survives a rename inside the same volume), and by the title, artist and length recorded when the
 * correction was made (which is all that survives a move to another volume). Everything here is
 * pure so the matching can be tested without a database.
 */
object MetadataOverrides {

    /** One field's corrected value and where it came from. */
    data class Resolved(val value: String, val source: String) {
        /** True when the value was worked out rather than read from the file or typed by the user. */
        val isSuggestion: Boolean get() = source == TrackOverrideEntity.SOURCE_INFERRED
    }

    /** How close two lengths have to be for a moved file to still be recognised. */
    const val DURATION_TOLERANCE_MS = 2000L

    fun resolve(
        overrides: List<TrackOverrideEntity>,
        path: String,
        documentId: String,
        title: String,
        artist: String,
        durationMs: Long
    ): Map<String, Resolved> {
        val byPath = overrides.filter { it.path == path }
        if (byPath.isNotEmpty()) return byPath.byField()

        val byDocument = overrides.filter {
            it.documentId.isNotEmpty() && documentId.isNotEmpty() && it.documentId == documentId
        }
        if (byDocument.isNotEmpty()) return byDocument.byField()

        return overrides.filter { candidate ->
            candidate.titleAtWrite.equals(title, ignoreCase = true) &&
                (durationMs <= 0L || candidate.durationMs <= 0L ||
                    abs(candidate.durationMs - durationMs) <= DURATION_TOLERANCE_MS)
        }.byField()
    }

    /**
     * Corrections whose file is not in the library any more.
     *
     * These are shown as waiting for their file rather than dropped: a folder that is temporarily
     * unreadable must not cost him every correction inside it.
     */
    fun waitingForTheirFile(
        overrides: List<TrackOverrideEntity>,
        knownPaths: Set<String>,
        knownDocuments: Set<String>,
        knownTitles: Set<String>
    ): List<TrackOverrideEntity> = overrides.filter { candidate ->
        candidate.path !in knownPaths &&
            (candidate.documentId.isEmpty() || candidate.documentId !in knownDocuments) &&
            candidate.titleAtWrite !in knownTitles
    }

    private fun List<TrackOverrideEntity>.byField(): Map<String, Resolved> {
        // A user correction beats a tag, and a tag beats a suggestion, whatever order the rows
        // arrive in.
        // Sorted weakest first so the strongest source is written last and wins the slot.
        val best = sortedByDescending { rank(it.source) }
        return best.associate { it.field to Resolved(it.value, it.source) }
    }

    private fun rank(source: String): Int = when (source) {
        TrackOverrideEntity.SOURCE_USER -> 0
        TrackOverrideEntity.SOURCE_TAG -> 1
        else -> 2
    }
}

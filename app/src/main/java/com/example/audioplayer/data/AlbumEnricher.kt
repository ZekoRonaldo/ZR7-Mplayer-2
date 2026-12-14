package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.LibraryNames
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fills in the album for the tracks whose scan found none.
 *
 * The folder a file sits in is the only album name available when the tags are empty, and in this
 * library that is most of it. The name is stored as a suggestion with its source, so the screen can
 * say it came from the folder and he can correct it, and nothing is ever written into his audio
 * files.
 */
@Singleton
class AlbumEnricher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val overrides: MetadataOverridesRepository
) {

    suspend fun enrich(tracks: List<TrackEntity>): Int = withContext(Dispatchers.IO) {
        if (tracks.isEmpty()) return@withContext 0
        val existing = overrides.all()
        val known = existing.map { it.path to it.field }.toSet()
        var written = 0

        for (track in tracks) {
            if (!LibraryNames.isMissing(track.album)) continue
            val key = track.filePath to TrackOverrideEntity.FIELD_ALBUM
            if (key in known) continue

            val folders = LibraryNames.foldersOf(track.relativePath, track.filePath)
            val guess = LibraryNames.albumGuess(folders) ?: continue
            overrides.put(track, TrackOverrideEntity.FIELD_ALBUM, guess, TrackOverrideEntity.SOURCE_INFERRED)
            written++
        }
        written
    }
}

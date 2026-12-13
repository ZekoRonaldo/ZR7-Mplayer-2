package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.MetadataInference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fills in the artist for the tracks whose scan found none.
 *
 * The order matters: the file's own tag is read first, and only when the file has nothing to say
 * does the app guess from the file name or the folder. A tag is stored as a fact, a guess is stored
 * as a suggestion with its source, and neither is ever written into the audio file.
 */
@Singleton
class MetadataEnricher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tagReader: TagReader,
    private val overrides: MetadataOverridesRepository
) {

    suspend fun enrich(tracks: List<TrackEntity>): Int = withContext(Dispatchers.IO) {
        if (tracks.isEmpty()) return@withContext 0
        val existing = overrides.all()
        val known = existing.map { it.path to it.field }.toSet()
        var written = 0

        for (track in tracks) {
            if (!ArtistReport.isMissing(track.artist)) continue
            val key = track.filePath to TrackOverrideEntity.FIELD_ARTIST
            if (key in known) continue

            val tags = tagReader.read(track.filePath)
            val fromTag = tags?.artist ?: tags?.albumArtist
            if (fromTag != null) {
                overrides.put(track, TrackOverrideEntity.FIELD_ARTIST, fromTag, TrackOverrideEntity.SOURCE_TAG)
                written++
                continue
            }

            val guess = guessArtist(track) ?: continue
            overrides.put(track, TrackOverrideEntity.FIELD_ARTIST, guess, TrackOverrideEntity.SOURCE_INFERRED)
            written++
        }
        written
    }

    /** The artist the file name or the folder suggests, or null when neither has one. */
    private fun guessArtist(track: TrackEntity): String? {
        val fileName = MetadataInference.fileNameOf(track.filePath)
        val (fromName, _) = MetadataInference.fromFileName(fileName)
        if (fromName != null) return fromName.value

        val folder = MetadataInference.folderOf(track.relativePath)
        val (fromFolder, _) = MetadataInference.fromFolder(folder)
        return fromFolder?.value
    }
}

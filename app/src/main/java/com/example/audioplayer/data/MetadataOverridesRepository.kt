package com.example.audioplayer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The corrections the app holds over what the scan read.
 *
 * They live in the app's database and nowhere else: the audio files are never touched.
 */
@Singleton
class MetadataOverridesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val dao: TrackOverrideDao
        get() = AppDatabase.getDatabase(context).trackOverrideDao()

    fun overrides(): Flow<List<TrackOverrideEntity>> = dao.getAll()

    suspend fun all(): List<TrackOverrideEntity> = dao.getAllOnce()

    /** Stores one value for one track, replacing any earlier value for the same field. */
    suspend fun put(
        track: TrackEntity,
        field: String,
        value: String,
        source: String
    ) {
        dao.upsert(
            TrackOverrideEntity(
                path = track.filePath,
                documentId = documentIdOf(track.filePath),
                field = field,
                value = value,
                source = source,
                titleAtWrite = track.title,
                artistAtWrite = track.artist,
                durationMs = track.durationMs,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /** Drops a correction, so the track shows what the scan read again. */
    suspend fun remove(path: String, field: String) = dao.delete(path, field)

    /** The media id behind a content:// URI, which survives a rename inside the same volume. */
    fun documentIdOf(path: String): String = runCatching {
        ContentUris.parseId(Uri.parse(path)).toString()
    }.getOrDefault("")
}

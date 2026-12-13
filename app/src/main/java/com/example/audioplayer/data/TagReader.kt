package com.example.audioplayer.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads a file's own tags with the platform retriever.
 *
 * MediaStore's columns are what the system scanner happened to index; this asks the file itself.
 * It is slower, so it is only used for rows the scan could not fill, and never for a whole library.
 */
@Singleton
class TagReader @Inject constructor(
    @ApplicationContext private val context: Context
) {

    data class Tags(
        val artist: String?,
        val albumArtist: String?,
        val title: String?,
        val album: String?
    )

    suspend fun read(path: String): Tags? = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(path) }.getOrNull() ?: return@withContext null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            Tags(
                artist = retriever.text(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                albumArtist = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    retriever.text(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                } else {
                    null
                },
                title = retriever.text(MediaMetadataRetriever.METADATA_KEY_TITLE),
                album = retriever.text(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            )
        } catch (_: RuntimeException) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun MediaMetadataRetriever.text(key: Int): String? =
        extractMetadata(key)?.trim()?.takeIf { it.isNotEmpty() }
}

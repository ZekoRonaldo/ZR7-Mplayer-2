package com.example.audioplayer.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.audioplayer.domain.Track

/**
 * Decodes a track's artwork once and keeps it, for the widget and the notification.
 *
 * The picture is read from the track's own art URI when it has one and from the audio file's
 * embedded picture otherwise. Results are scaled down and cached per file path.
 */
object ArtworkLoader {

    private const val MAX_PIXELS = 256

    private val cache = object : LinkedHashMap<String, Bitmap?>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap?>): Boolean = size > 8
    }

    fun load(context: Context, track: Track?): Bitmap? {
        if (track == null) return null
        synchronized(cache) { cache[track.filePath] }?.let { return it }
        val bitmap = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                val source = track.albumArtUri?.takeIf { it.isNotBlank() } ?: track.filePath
                if (source.startsWith("content://") || source.startsWith("file://")) {
                    retriever.setDataSource(context, Uri.parse(source))
                } else {
                    retriever.setDataSource(source)
                }
                retriever.embeddedPicture?.let { decodeScaled(it) }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
        synchronized(cache) { cache[track.filePath] = bitmap }
        return bitmap
    }

    private fun decodeScaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_PIXELS && bounds.outHeight / (sample * 2) >= MAX_PIXELS) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}

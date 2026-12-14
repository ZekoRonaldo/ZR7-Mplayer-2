package com.example.audioplayer.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Where a playlist's cover lives.
 *
 * A cover he picks is copied into the app's own files, under `playlist-covers`, and the playlist row
 * keeps that path. Nothing is written into an audio file, nothing is written into his music folders,
 * and the picture is not re-read from wherever he picked it: the picker's permission is for one
 * moment, so a copy is the only way the cover still shows after the app restarts.
 */
class PlaylistCoverStore(private val context: Context) {

    private val directory: File
        get() = File(context.filesDir, "playlist-covers").apply { mkdirs() }

    /**
     * Copies the picture he picked and returns where it landed, or null when it could not be read.
     *
     * A cover that cannot be copied is not worth an error screen: the playlist simply keeps the
     * cover it already had.
     */
    suspend fun copy(playlistId: Long, source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val type = context.contentResolver.getType(source)
            val target = File(directory, "cover-" + playlistId + "." + extensionFor(type))
            val stream = context.contentResolver.openInputStream(source) ?: return@runCatching null
            stream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            // One cover per playlist: an older file with another extension would otherwise linger
            // and take space for nothing.
            directory.listFiles()
                ?.filter { it.name.startsWith("cover-" + playlistId + ".") && it != target }
                ?.forEach { it.delete() }
            target.absolutePath
        }.getOrNull()
    }

    /** Forgets the cover file. The playlist row is cleared by the caller. */
    fun delete(playlistId: Long) {
        runCatching {
            directory.listFiles()
                ?.filter { it.name.startsWith("cover-" + playlistId + ".") }
                ?.forEach { it.delete() }
        }
    }

    companion object {
        /** The extension to store under, from the type the picker reports. */
        fun extensionFor(mimeType: String?): String = when (mimeType?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
    }
}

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
        val type = runCatching { context.contentResolver.getType(source) }.getOrNull()
        val target = File(directory, "cover-" + playlistId + "." + extensionFor(type))
        // A picked file is not necessarily a picture, and a picture can be enormous: a phone photo
        // is routinely eight megabytes. Both are refused here rather than discovered later by a
        // card that cannot draw its cover.
        val copied = runCatching {
            context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var total = 0L
                    var head = ByteArray(0)
                    while (true) {
                        val count = input.read(buffer)
                        if (count <= 0) break
                        if (head.size < HEAD_BYTES) {
                            head += buffer.copyOfRange(0, minOf(count, HEAD_BYTES - head.size))
                        }
                        total += count
                        if (total > MAX_BYTES) error("the picture is larger than the app keeps")
                        output.write(buffer, 0, count)
                    }
                    if (!isPicture(head)) error("that file is not a picture")
                }
            } ?: error("the picture could not be opened")
            true
        }.getOrDefault(false)

        if (!copied) {
            runCatching { target.delete() }
            return@withContext null
        }

        // One cover per playlist: an older file with another extension would otherwise linger
        // and take space for nothing.
        directory.listFiles()
            ?.filter { it.name.startsWith("cover-" + playlistId + ".") && it != target }
            ?.forEach { it.delete() }
        target.absolutePath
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
        /** The most a cover may be. A playlist tile is drawn at a few hundred pixels. */
        const val MAX_BYTES = 8L * 1024L * 1024L

        /** How much of the file is read before it is asked whether it is a picture at all. */
        private const val HEAD_BYTES = 12

        /** The extension to store under, from the type the picker reports. */
        fun extensionFor(mimeType: String?): String = when (mimeType?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }

        /** True when the first bytes are a picture this app can draw. */
        fun isPicture(head: ByteArray): Boolean {
            if (head.size < 4) return false
            val jpeg = head.size >= 3 &&
                head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() && head[2] == 0xFF.toByte()
            val png = head[0] == 0x89.toByte() && head[1] == 0x50.toByte() &&
                head[2] == 0x4E.toByte() && head[3] == 0x47.toByte()
            val gif = head[0] == 'G'.code.toByte() && head[1] == 'I'.code.toByte() &&
                head[2] == 'F'.code.toByte()
            val webp = head.size >= 12 &&
                head.copyOfRange(0, 4).contentEquals("RIFF".toByteArray()) &&
                head.copyOfRange(8, 12).contentEquals("WEBP".toByteArray())
            return jpeg || png || gif || webp
        }
    }
}

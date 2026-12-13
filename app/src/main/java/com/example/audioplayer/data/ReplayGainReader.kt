package com.example.audioplayer.data

import android.content.Context
import android.net.Uri
import com.example.audioplayer.domain.ReplayGain
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The volume factor a track's own tags ask for, or 1 when it asks for nothing.
 *
 * Only the first part of the file is read, and only its tags: the audio is never decoded or
 * analysed. A file with no ReplayGain plays at its own level, which is what the settings screen
 * says rather than implying the app measured anything.
 */
@Singleton
class ReplayGainReader @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun gainFor(path: String): Float = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = headOf(path)
            ReplayGain.trackGain(bytes)?.let { ReplayGain.factor(it) } ?: 1f
        }.getOrDefault(1f)
    }

    private fun headOf(path: String): ByteArray {
        val uri = Uri.parse(path)
        return if (uri.scheme == "content") {
            context.contentResolver.openInputStream(uri)?.use { readHead(it) } ?: ByteArray(0)
        } else {
            runCatching { File(path).inputStream().use { readHead(it) } }.getOrDefault(ByteArray(0))
        }
    }

    private fun readHead(stream: InputStream): ByteArray {
        val buffer = ByteArray(ReplayGain.HEAD_BYTES)
        var total = 0
        while (total < buffer.size) {
            val read = stream.read(buffer, total, buffer.size - total)
            if (read <= 0) break
            total += read
        }
        return if (total == buffer.size) buffer else buffer.copyOf(total)
    }
}

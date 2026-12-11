package com.example.audioplayer.crash

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Keeps a running account of what the playback path did, and shows the last line when it fails.
 *
 * The media session connection is the seam that has broken twice, and from a phone there is no
 * logcat. Every step records here: whether the controller connected, whether a command was queued
 * or applied, and what the session's player reported. The file is in the app's external files
 * directory so it can be read without a computer.
 */
object PlaybackLog {
    private const val FILE_NAME = "playback-last.txt"

    private val _last = MutableStateFlow<String?>(null)
    val last: StateFlow<String?> = _last.asStateFlow()

    fun record(context: Context, event: String) {
        val line = "${System.currentTimeMillis()}  $event"
        _last.value = line
        runCatching { file(context).appendText(line + "\n") }
    }

    fun read(context: Context): String? =
        runCatching { file(context).takeIf { it.isFile }?.readText() }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
        _last.value = null
    }

    private fun file(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, FILE_NAME)
}

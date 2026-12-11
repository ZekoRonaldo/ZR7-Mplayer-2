package com.example.audioplayer.crash

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Keeps the last uncaught exception where the app can show it again on the next start.
 *
 * The file sits in the app's external files directory, which a file manager or USB can reach, and
 * the first lines are shown on screen at launch, so a crash can be reported from the phone without
 * a computer and without a debugger.
 */
object CrashLog {
    private const val FILE_NAME = "crash-last.txt"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { write(appContext, thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun file(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, FILE_NAME)

    fun read(context: Context): String? =
        runCatching { file(context).takeIf { it.isFile }?.readText() }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    private fun write(context: Context, thread: Thread, throwable: Throwable) {
        val stack = StringWriter().also { throwable.printStackTrace(PrintWriter(it)) }.toString()
        file(context).writeText("Thread: ${thread.name}\n\n$stack")
    }
}

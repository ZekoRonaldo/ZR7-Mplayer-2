package com.example.audioplayer.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * The storage permission the library needs on this Android version.
 *
 * Android 13 replaced READ_EXTERNAL_STORAGE with the per-type READ_MEDIA_AUDIO, so asking for the
 * wrong one either does nothing or is refused outright.
 */
object AudioPermission {

    fun required(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun granted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, required()) == PackageManager.PERMISSION_GRANTED
}

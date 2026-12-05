package com.example.audioplayer.audio

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat

class AudioFocusManager private constructor(
    private val context: Context,
    private val onFocusChange: (Int) -> Unit
) {

    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var hasFocus = false

    fun requestFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener { focusChange ->
                    onFocusChange(focusChange)
                    hasFocus = focusChange == android.media.AudioManager.AUDIOFOCUS_GAIN
                }
                .build()
            val result = audioManager.requestAudioFocus(request)
            hasFocus = result == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            hasFocus
        } else {
            val result = audioManager.requestAudioFocus(
                { focusChange ->
                    onFocusChange(focusChange)
                    hasFocus = focusChange == android.media.AudioManager.AUDIOFOCUS_GAIN
                },
                android.media.AudioManager.STREAM_MUSIC,
                android.media.AudioManager.AUDIOFOCUS_GAIN
            )
            hasFocus = result == android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            hasFocus
        }
    }

    fun abandonFocus() {
        audioManager.abandonAudioFocus(null)
        hasFocus = false
    }

    fun hasFocus(): Boolean = hasFocus

    companion object {
        @Volatile
        private var INSTANCE: AudioFocusManager? = null

        fun getInstance(
            context: Context,
            onFocusChange: (Int) -> Unit
        ): AudioFocusManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE = AudioFocusManager(context.applicationContext, onFocusChange)
                INSTANCE!!
            }
        }
    }
}
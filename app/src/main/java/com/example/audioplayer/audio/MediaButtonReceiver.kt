package com.example.audioplayer.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent

class MediaButtonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_MEDIA_BUTTON == intent.action) {
            intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)?.let { event ->
                when (event.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        // Handle play/pause via MediaSession
                    }
                    KeyEvent.KEYCODE_MEDIA_NEXT -> {
                        // Handle next
                    }
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                        // Handle previous
                    }
                }
            }
        }
    }
}
package com.example.audioplayer.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audioplayer.audio.ExoPlayerWrapper

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val player = ExoPlayerWrapper.getInstance(context.applicationContext)
        when (intent.action) {
            ACTION_PLAY_PAUSE -> if (player.isPlaying.value) player.pause() else player.play()
            ACTION_NEXT -> player.seekToNext()
            ACTION_PREVIOUS -> player.seekToPrevious()
        }
        // Redraw straight away so the play/pause icon does not wait for the next state tick.
        WidgetUpdater.refresh(context)
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.audioplayer.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.audioplayer.widget.NEXT"
        const val ACTION_PREVIOUS = "com.example.audioplayer.widget.PREVIOUS"
    }
}

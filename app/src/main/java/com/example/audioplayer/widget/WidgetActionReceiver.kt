package com.example.audioplayer.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.domain.WidgetState
import com.example.audioplayer.ui.MainActivity

/**
 * The widget's transport buttons.
 *
 * The widget talks to the same player the app and the notification use, so a tap here is the same
 * action as a tap on the lock screen. Two things it used to miss: a tap on a cold process, where
 * there is nothing loaded to play, and starting the watcher, so the widget only redrew once after
 * a tap and then stopped following playback.
 */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val player = ExoPlayerWrapper.getInstance(app)

        // Nothing is loaded, so a play tap has nothing to act on. Opening the app is the honest
        // answer; doing nothing looked like a broken widget.
        if (intent.action == ACTION_PLAY_PAUSE &&
            !WidgetState.canControl(player.currentTrack.value)
        ) {
            val open = Intent(app, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            app.startActivity(open)
            return
        }

        when (intent.action) {
            ACTION_PLAY_PAUSE -> if (player.isPlaying.value) player.pause() else player.play()
            ACTION_NEXT -> player.seekToNext()
            ACTION_PREVIOUS -> player.seekToPrevious()
        }
        // Watch the player from here on, so the widget keeps following playback rather than
        // showing the state it had at the moment of the tap.
        WidgetUpdater.start(app)
        WidgetUpdater.refresh(app)
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.audioplayer.widget.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.audioplayer.widget.NEXT"
        const val ACTION_PREVIOUS = "com.example.audioplayer.widget.PREVIOUS"
    }
}


package com.example.audioplayer.audio

import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/** Media3 service keeps the player available to Android media controls while the UI is absent. */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val wrapper = ExoPlayerWrapper.getInstance(applicationContext)
        mediaSession = MediaSession.Builder(this, wrapper.player).build()
        // Pick up a sleep timer that was still running when the app last closed.
        SleepTimerManager.getInstance(applicationContext, wrapper).restore()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}


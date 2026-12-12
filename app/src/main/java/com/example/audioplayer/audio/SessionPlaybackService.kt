package com.example.audioplayer.audio

import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.audioplayer.widget.WidgetUpdater

/**
 * Media3 service keeps the player available to Android media controls while the UI is absent.
 *
 * The notification is Media3's own. MediaSessionService publishes it through its
 * DefaultMediaNotificationProvider, which produces a real media notification: the transport actions
 * Android looks for, the media session token, and the lock-screen and media-control integration that
 * a hand-built NotificationCompat card never gets. The card this replaces appeared in the shade and
 * nowhere else, which is exactly what the device showed.
 *
 * The service is started with plain startService. Media3 promotes it to the foreground itself when
 * playback starts, so nothing here has to beat the five-second startForeground deadline that
 * startForegroundService imposes.
 *
 * This replaces audio/PlaybackService.kt. That file is left in the tree, unreferenced by the
 * manifest and by every call site, until it can be deleted.
 */
class SessionPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val wrapper = ExoPlayerWrapper.getInstance(applicationContext)
        mediaSession = MediaSession.Builder(this, wrapper.player).build()
        // Pick up a sleep timer that was still running when the app last closed.
        SleepTimerManager.getInstance(applicationContext, wrapper).restore()
        WidgetUpdater.start(this)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}

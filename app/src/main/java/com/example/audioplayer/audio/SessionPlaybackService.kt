package com.example.audioplayer.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.audioplayer.ui.MainActivity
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
        mediaSession = MediaSession.Builder(this, wrapper.player)
            // Media3 builds the media notification's content intent from the session activity
            // (DefaultMediaNotificationProvider calls setContentIntent(session.getSessionActivity())),
            // so with none set the notification and its lock-screen twin open nothing at all.
            .setSessionActivity(openApp())
            .build()
        // Pick up a sleep timer that was still running when the app last closed.
        SleepTimerManager.getInstance(applicationContext, wrapper).restore()
        WidgetUpdater.start(this)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    /**
     * Where a tap on the notification lands: the app's own launcher activity.
     *
     * SINGLE_TOP and CLEAR_TOP keep the task that is already running, so he comes back to the screen
     * he left - Now Playing if that is where he was - instead of a second instance starting cold at
     * the library.
     */
    private fun openApp(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}

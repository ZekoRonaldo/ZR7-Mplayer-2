package com.example.audioplayer.audio

import android.app.Notification
import android.content.Intent
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationManagerCompat
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.audioplayer.widget.WidgetUpdater

/**
 * Media3 service keeps the player available to Android media controls while the UI is absent.
 *
 * It is started with startForegroundService, so it posts the media notification and enters the
 * foreground in onStartCommand, before anything can wait on playback. The five-second window the
 * system allows is therefore met even when the first track has not been loaded yet, which is what
 * killed the process with ForegroundServiceDidNotStartInTimeException.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val wrapper = ExoPlayerWrapper.getInstance(applicationContext)
        mediaSession = MediaSession.Builder(this, wrapper.player).build()
        PlaybackNotification.ensureChannel(this)
        // Pick up a sleep timer that was still running when the app last closed.
        SleepTimerManager.getInstance(applicationContext, wrapper).restore()
        WidgetUpdater.start(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(PlaybackNotification.NOTIFICATION_ID, currentNotification())
        return super.onStartCommand(intent, flags, startId)
    }

    /**
     * Keeps the notification in step with the player. Replacing the default handler means the
     * service's foreground state is ours to set, which is why startForeground is called here too.
     */
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val notification = currentNotification()
        if (startInForegroundRequired) {
            startForeground(PlaybackNotification.NOTIFICATION_ID, notification)
        } else {
            NotificationManagerCompat.from(this).notify(PlaybackNotification.NOTIFICATION_ID, notification)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        PlaybackNotification.cancel(this)
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun currentNotification(): Notification {
        val wrapper = ExoPlayerWrapper.getInstance(applicationContext)
        val token = mediaSession?.platformToken as? MediaSessionCompat.Token
        return PlaybackNotification.build(
            context = this,
            track = wrapper.currentTrack.value,
            isPlaying = wrapper.isPlaying.value,
            sessionToken = token
        )
    }
}

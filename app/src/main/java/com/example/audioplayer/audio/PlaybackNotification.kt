package com.example.audioplayer.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.audioplayer.R
import com.example.audioplayer.domain.Track
import com.example.audioplayer.ui.MainActivity
import com.example.audioplayer.widget.WidgetActionReceiver

/**
 * The media notification the foreground service shows.
 *
 * The service must call startForeground with a notification inside five seconds of
 * startForegroundService, so this builds one even before a track exists. Title, artist and artwork
 * come from the track the player is on, and the actions go through the widget receiver, which
 * already knows how to drive the player.
 */
object PlaybackNotification {

    const val CHANNEL_ID = "playback"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows the track that is playing and its controls"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** What the notification says for a track, kept separate so it can be tested. */
    fun contentFor(track: Track?): Pair<String, String> =
        if (track == null) {
            "Nothing playing" to "Tap to open the player"
        } else {
            track.title to track.artist.ifBlank { track.album }
        }

    fun build(
        context: Context,
        track: Track?,
        isPlaying: Boolean,
        sessionToken: MediaSessionCompat.Token?
    ): Notification {
        ensureChannel(context)
        val (title, text) = contentFor(track)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(context))
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                R.drawable.ic_widget_prev,
                "Previous",
                broadcast(context, WidgetActionReceiver.ACTION_PREVIOUS, 1)
            )
            .addAction(
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                if (isPlaying) "Pause" else "Play",
                broadcast(context, WidgetActionReceiver.ACTION_PLAY_PAUSE, 2)
            )
            .addAction(
                R.drawable.ic_widget_next,
                "Next",
                broadcast(context, WidgetActionReceiver.ACTION_NEXT, 3)
            )

        ArtworkLoader.load(context, track)?.let { builder.setLargeIcon(it) }

        if (sessionToken != null) {
            builder.setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        }
        return builder.build()
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun broadcast(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}

package com.example.audioplayer.di

import android.content.Context
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.audio.MediaControllerPlayback
import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.audio.VisualizerReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AudioModule {

    @Provides
    @Singleton
    fun provideExoPlayerWrapper(@ApplicationContext context: Context): ExoPlayerWrapper {
        return ExoPlayerWrapper.getInstance(context)
    }

    @Provides
    @Singleton
    fun providePlaybackController(@ApplicationContext context: Context): PlaybackController {
        return MediaControllerPlayback(context)
    }

    /**
     * The controller is handed out unbound. The player binds it to its audio session as soon as
     * that session exists, because reading the session id here would run before the player has one.
     */
    @Provides
    @Singleton
    fun provideAudioEffectController(@ApplicationContext context: Context): AudioEffectController {
        return AudioEffectController.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideVisualizerReader(@ApplicationContext context: Context, exoPlayer: ExoPlayerWrapper): VisualizerReader {
        val sessionId = exoPlayer.player.audioSessionId
        return VisualizerReader.getInstance(context, sessionId)
    }
}

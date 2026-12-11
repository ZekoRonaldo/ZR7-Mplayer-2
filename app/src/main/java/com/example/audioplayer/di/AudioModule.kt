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

    @Provides
    @Singleton
    fun provideAudioEffectController(@ApplicationContext context: Context, exoPlayer: ExoPlayerWrapper): AudioEffectController {
        val sessionId = exoPlayer.player.audioSessionId
        return AudioEffectController.getInstance(context, sessionId)
    }

    @Provides
    @Singleton
    fun provideVisualizerReader(@ApplicationContext context: Context, exoPlayer: ExoPlayerWrapper): VisualizerReader {
        val sessionId = exoPlayer.player.audioSessionId
        return VisualizerReader.getInstance(context, sessionId)
    }
}


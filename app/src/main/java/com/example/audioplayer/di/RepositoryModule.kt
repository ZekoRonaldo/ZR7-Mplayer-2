package com.example.audioplayer.di

import com.example.audioplayer.data.PlaylistRepository
import com.example.audioplayer.data.PlaylistRepositoryImpl
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.data.TrackRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideTrackRepository(trackDao: com.example.audioplayer.data.TrackDao): TrackRepository {
        return TrackRepositoryImpl(trackDao)
    }

    @Provides
    @Singleton
    fun providePlaylistRepository(playlistDao: com.example.audioplayer.data.PlaylistDao): PlaylistRepository {
        return PlaylistRepositoryImpl(playlistDao)
    }
}
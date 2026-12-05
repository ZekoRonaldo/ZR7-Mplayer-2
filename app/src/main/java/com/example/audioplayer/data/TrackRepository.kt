package com.example.audioplayer.data

import com.example.audioplayer.domain.Track
import kotlinx.coroutines.flow.Flow

interface TrackRepository {
    fun getAllTracks(): Flow<List<TrackEntity>>
    suspend fun getTrackById(id: Long): TrackEntity?
    suspend fun insertTrack(track: TrackEntity): Long
    suspend fun insertTracks(tracks: List<TrackEntity>): List<Long>
    suspend fun deleteTrack(id: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean)
    fun getFavoriteTracks(): Flow<List<TrackEntity>>
    fun searchTracks(query: String): Flow<List<TrackEntity>>
}

class TrackRepositoryImpl(private val trackDao: TrackDao) : TrackRepository {
    override fun getAllTracks(): Flow<List<TrackEntity>> = trackDao.getAllTracks()
    override suspend fun getTrackById(id: Long): TrackEntity? = trackDao.getTrackById(id)
    override suspend fun insertTrack(track: TrackEntity): Long = trackDao.insertTrack(track)
    override suspend fun insertTracks(tracks: List<TrackEntity>): List<Long> = trackDao.insertTracks(tracks)
    override suspend fun deleteTrack(id: Long) = trackDao.deleteTrack(id)
    override suspend fun setFavorite(id: Long, favorite: Boolean) = trackDao.setFavorite(id, favorite)
    override fun getFavoriteTracks(): Flow<List<TrackEntity>> = trackDao.getFavoriteTracks()
    override fun searchTracks(query: String): Flow<List<TrackEntity>> = trackDao.searchTracks(query)
}
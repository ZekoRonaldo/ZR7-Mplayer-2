package com.example.audioplayer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumArtworkDao {

    @Query("SELECT * FROM album_artwork")
    fun getAll(): Flow<List<AlbumArtworkEntity>>

    @Query("SELECT * FROM album_artwork")
    suspend fun getAllOnce(): List<AlbumArtworkEntity>

    @Query("SELECT * FROM album_artwork WHERE albumKey = :albumKey AND status = 'chosen' LIMIT 1")
    suspend fun chosen(albumKey: String): AlbumArtworkEntity?

    /** One row per album and image, so a choice replaces a rejection of that same image. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AlbumArtworkEntity)

    @Query("DELETE FROM album_artwork WHERE albumKey = :albumKey AND status = 'chosen'")
    suspend fun clearChosen(albumKey: String)

    @Query("DELETE FROM album_artwork")
    suspend fun clearAll()
}

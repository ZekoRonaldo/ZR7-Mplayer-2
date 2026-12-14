package com.example.audioplayer.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The measurements, and nothing else: what each track measured, so it is measured once.
 */
@Singleton
class LoudnessRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val dao: TrackLoudnessDao
        get() = AppDatabase.getDatabase(context).trackLoudnessDao()

    suspend fun all(): Map<String, Double> = withContext(Dispatchers.IO) {
        runCatching { dao.getAllOnce().associate { it.path to it.lufs } }.getOrDefault(emptyMap())
    }

    suspend fun forPath(path: String): TrackLoudnessEntity? = withContext(Dispatchers.IO) {
        runCatching { dao.forPath(path) }.getOrNull()
    }

    suspend fun count(): Int = withContext(Dispatchers.IO) {
        runCatching { dao.count() }.getOrDefault(0)
    }

    suspend fun save(path: String, lufs: Double) = withContext(Dispatchers.IO) {
        runCatching { dao.upsert(TrackLoudnessEntity(path, lufs, System.currentTimeMillis())) }
        Unit
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching { dao.clear() }
        Unit
    }
}

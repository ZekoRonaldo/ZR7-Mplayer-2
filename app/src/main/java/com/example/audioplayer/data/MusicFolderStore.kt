package com.example.audioplayer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.musicFolderStore by preferencesDataStore(name = "music_folders")

/**
 * The folders the user chose to scan, kept as tree URIs.
 *
 * An empty set means "no folders chosen", which the scanner reads as the whole device, so the app
 * behaves exactly as it did before folders existed until the user picks one. Kept in its own store
 * so the settings file keeps holding only playback and appearance preferences.
 */
object MusicFolderStore {

    private val MUSIC_FOLDERS = stringSetPreferencesKey("music_folders")

    /** The folders the user chose, sorted so the list does not jump around. */
    fun getFoldersFlow(context: Context): Flow<List<String>> =
        context.musicFolderStore.data.map { it[MUSIC_FOLDERS]?.sorted() ?: emptyList() }

    suspend fun getFoldersOnce(context: Context): List<String> = getFoldersFlow(context).first()

    suspend fun add(context: Context, folder: String) {
        context.musicFolderStore.edit { preferences ->
            preferences[MUSIC_FOLDERS] = (preferences[MUSIC_FOLDERS] ?: emptySet()) + folder
        }
    }

    suspend fun remove(context: Context, folder: String) {
        context.musicFolderStore.edit { preferences ->
            preferences[MUSIC_FOLDERS] = (preferences[MUSIC_FOLDERS] ?: emptySet()) - folder
        }
    }

    /** Back to scanning the whole device. */
    suspend fun clear(context: Context) {
        context.musicFolderStore.edit { it.remove(MUSIC_FOLDERS) }
    }
}

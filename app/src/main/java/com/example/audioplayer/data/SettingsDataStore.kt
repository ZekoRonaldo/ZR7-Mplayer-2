package com.example.audioplayer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.audioPlayerDataStore by preferencesDataStore(name = "audioplayer_settings")

/**
 * Typed access to the app's preference store.
 *
 * These are plain functions that take the caller's [Context] instead of member extensions on
 * [Context], so a caller does not need this object as a dispatch receiver to use them.
 */
object SettingsDataStore {
    private val THEME_MODE = booleanPreferencesKey("theme_mode_dark")
    private val SLEEP_TIMER_MINUTES = intPreferencesKey("sleep_timer_minutes")
    private val SLEEP_TIMER_ENDS_AT = longPreferencesKey("sleep_timer_ends_at")
    private val EQ_PRESET_INDEX = intPreferencesKey("eq_preset_index")
    private val LAST_POSITION = longPreferencesKey("last_position_ms")

    /** Which design language the app wears. Defaults to the first theme. */
    private val THEME_ID = stringPreferencesKey("theme_id")

    /**
     * The tree URIs of the folders the user chose to scan, kept as strings.
     *
     * An empty set means "no folders chosen", which the scanner reads as the whole device, so the
     * app behaves exactly as it did before folders existed until the user picks one.
     */
    private val MUSIC_FOLDERS = stringSetPreferencesKey("music_folders")

    fun getThemeModeFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[THEME_MODE] ?: false }

    suspend fun saveThemeMode(context: Context, isDark: Boolean) {
        context.audioPlayerDataStore.edit { it[THEME_MODE] = isDark }
    }

    /** The chosen theme, or null while the app should follow the system setting. */
    fun getThemeModeOrNullFlow(context: Context): Flow<Boolean?> =
        context.audioPlayerDataStore.data.map { it[THEME_MODE] }

    /** Drops the stored choice so the app follows the system theme again. */
    suspend fun clearThemeMode(context: Context) {
        context.audioPlayerDataStore.edit { it.remove(THEME_MODE) }
    }

    fun getSleepTimerFlow(context: Context): Flow<Int> =
        context.audioPlayerDataStore.data.map { it[SLEEP_TIMER_MINUTES] ?: 0 }

    suspend fun saveSleepTimer(context: Context, minutes: Int) {
        context.audioPlayerDataStore.edit { it[SLEEP_TIMER_MINUTES] = minutes }
    }

    /** Wall-clock end of the running sleep timer, or 0 when no timer is running. */
    fun getSleepTimerEndFlow(context: Context): Flow<Long> =
        context.audioPlayerDataStore.data.map { it[SLEEP_TIMER_ENDS_AT] ?: 0L }

    suspend fun saveSleepTimerEnd(context: Context, endsAtMillis: Long) {
        context.audioPlayerDataStore.edit { it[SLEEP_TIMER_ENDS_AT] = endsAtMillis }
    }

    fun getEqPresetIndexFlow(context: Context): Flow<Int> =
        context.audioPlayerDataStore.data.map { it[EQ_PRESET_INDEX] ?: 0 }

    suspend fun saveEqPresetIndex(context: Context, index: Int) {
        context.audioPlayerDataStore.edit { it[EQ_PRESET_INDEX] = index }
    }

    fun getThemeIdFlow(context: Context): Flow<String> =
        context.audioPlayerDataStore.data.map { it[THEME_ID] ?: "concept" }

    suspend fun saveThemeId(context: Context, themeId: String) {
        context.audioPlayerDataStore.edit { it[THEME_ID] = themeId }
    }

    fun getLastPositionFlow(context: Context): Flow<Long> =
        context.audioPlayerDataStore.data.map { it[LAST_POSITION] ?: 0L }

    suspend fun saveLastPosition(context: Context, positionMs: Long) {
        context.audioPlayerDataStore.edit { it[LAST_POSITION] = positionMs }
    }

    /** The folders the user chose, sorted so the list does not jump around. */
    fun getMusicFoldersFlow(context: Context): Flow<List<String>> =
        context.audioPlayerDataStore.data.map { it[MUSIC_FOLDERS]?.sorted() ?: emptyList() }

    suspend fun getMusicFoldersOnce(context: Context): List<String> = getMusicFoldersFlow(context).first()

    suspend fun addMusicFolder(context: Context, folder: String) {
        context.audioPlayerDataStore.edit { preferences ->
            preferences[MUSIC_FOLDERS] = (preferences[MUSIC_FOLDERS] ?: emptySet()) + folder
        }
    }

    suspend fun removeMusicFolder(context: Context, folder: String) {
        context.audioPlayerDataStore.edit { preferences ->
            preferences[MUSIC_FOLDERS] = (preferences[MUSIC_FOLDERS] ?: emptySet()) - folder
        }
    }

    /** Back to scanning the whole device. */
    suspend fun clearMusicFolders(context: Context) {
        context.audioPlayerDataStore.edit { it.remove(MUSIC_FOLDERS) }
    }
}

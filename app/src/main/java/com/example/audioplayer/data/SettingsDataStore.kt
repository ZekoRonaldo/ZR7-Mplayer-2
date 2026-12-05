package com.example.audioplayer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioPlayerDataStore by preferencesDataStore(name = "audioplayer_settings")

object SettingsDataStore {
    private val THEME_MODE = booleanPreferencesKey("theme_mode_dark")
    private val SLEEP_TIMER_MINUTES = intPreferencesKey("sleep_timer_minutes")
    private val EQ_PRESET_INDEX = intPreferencesKey("eq_preset_index")
    private val LAST_POSITION = longPreferencesKey("last_position_ms")

    fun Context.getThemeModeFlow(): Flow<Boolean> = audioPlayerDataStore.data.map { it[THEME_MODE] ?: false }
    suspend fun Context.saveThemeMode(isDark: Boolean) { audioPlayerDataStore.edit { it[THEME_MODE] = isDark } }

    fun Context.getSleepTimerFlow(): Flow<Int> = audioPlayerDataStore.data.map { it[SLEEP_TIMER_MINUTES] ?: 0 }
    suspend fun Context.saveSleepTimer(minutes: Int) { audioPlayerDataStore.edit { it[SLEEP_TIMER_MINUTES] = minutes } }

    fun Context.getEqPresetIndexFlow(): Flow<Int> = audioPlayerDataStore.data.map { it[EQ_PRESET_INDEX] ?: 0 }
    suspend fun Context.saveEqPresetIndex(index: Int) { audioPlayerDataStore.edit { it[EQ_PRESET_INDEX] = index } }

    suspend fun Context.saveLastPosition(positionMs: Long) { audioPlayerDataStore.edit { it[LAST_POSITION] = positionMs } }
    fun Context.getLastPositionFlow(): Flow<Long> = audioPlayerDataStore.data.map { it[LAST_POSITION] ?: 0L }
}

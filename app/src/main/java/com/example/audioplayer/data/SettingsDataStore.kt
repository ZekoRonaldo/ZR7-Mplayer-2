package com.example.audioplayer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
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
    private val REPEAT_MODE = intPreferencesKey("repeat_mode")
    private val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
    private val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
    private val QUEUE_PATHS = stringPreferencesKey("queue_paths")
    private val SORT_ORDER = stringPreferencesKey("sort_order")
    private val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
    private val LEVELLING_ENABLED = booleanPreferencesKey("levelling_enabled")
    private val QUEUE_INDEX = intPreferencesKey("queue_index")

    /** Which design language the app wears. Defaults to the first theme. */
    private val THEME_ID = stringPreferencesKey("theme_id")
    private val SHOW_ALBUM_ART = booleanPreferencesKey("show_album_art")
    private val BLUR_EFFECT = booleanPreferencesKey("blur_effect")
    private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    private val ROUNDED_CORNERS = booleanPreferencesKey("rounded_corners")
    private val FONT_SCALE = floatPreferencesKey("font_scale")
    private val ACCENT_COLOR = stringPreferencesKey("accent_color")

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

    /**
     * Whether the app draws album art.
     *
     * Defaults to true: a library that suddenly loses its sleeves after an update would look
     * broken, so "off" only ever comes from him turning it off.
     */
    fun getShowAlbumArtFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[SHOW_ALBUM_ART] ?: true }

    suspend fun saveShowAlbumArt(context: Context, show: Boolean) {
        context.audioPlayerDataStore.edit { it[SHOW_ALBUM_ART] = show }
    }

    /**
     * How large the app's text is drawn, as a multiple of its own scale.
     *
     * One is the app as designed; the slider moves between 0.85 and 1.30 and nothing else changes.
     */
    fun getFontScaleFlow(context: Context): Flow<Float> =
        context.audioPlayerDataStore.data.map { it[FONT_SCALE] ?: 1f }

    suspend fun saveFontScale(context: Context, scale: Float) {
        context.audioPlayerDataStore.edit { it[FONT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    /**
     * The accent he chose, as a hex string.
     *
     * Empty means the accent measured from his board, which is what the app uses until he picks
     * another colour, so an upgrade never changes the accent on its own.
     */
    fun getAccentColorFlow(context: Context): Flow<String> =
        context.audioPlayerDataStore.data.map { it[ACCENT_COLOR] ?: "" }

    suspend fun saveAccentColor(context: Context, hex: String) {
        context.audioPlayerDataStore.edit { it[ACCENT_COLOR] = hex }
    }

    /** Frosted glass on or off: off paints the cards solid, which is what a slow phone wants. */
    fun getBlurEffectFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[BLUR_EFFECT] ?: true }

    suspend fun saveBlurEffect(context: Context, on: Boolean) {
        context.audioPlayerDataStore.edit { it[BLUR_EFFECT] = on }
    }

    /** The wallpaper's own accent, on the Android versions that offer one. */
    fun getDynamicColorFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[DYNAMIC_COLOR] ?: false }

    suspend fun saveDynamicColor(context: Context, on: Boolean) {
        context.audioPlayerDataStore.edit { it[DYNAMIC_COLOR] = on }
    }

    /** Rounded cards, or square ones. */
    fun getRoundedCornersFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[ROUNDED_CORNERS] ?: true }

    suspend fun saveRoundedCorners(context: Context, on: Boolean) {
        context.audioPlayerDataStore.edit { it[ROUNDED_CORNERS] = on }
    }

    fun getThemeIdFlow(context: Context): Flow<String> =
        context.audioPlayerDataStore.data.map { it[THEME_ID] ?: "concept" }

    suspend fun saveThemeId(context: Context, themeId: String) {
        context.audioPlayerDataStore.edit { it[THEME_ID] = themeId }
    }

    /** How the queue repeats: 0 off, 2 all, 1 one. Off until the user picks something else. */
    fun getRepeatModeFlow(context: Context): Flow<Int> =
        context.audioPlayerDataStore.data.map { it[REPEAT_MODE] ?: 0 }

    suspend fun saveRepeatMode(context: Context, mode: Int) {
        context.audioPlayerDataStore.edit { it[REPEAT_MODE] = mode }
    }

    /** Whether the queue plays shuffled. Off until the user turns it on. */
    fun getShuffleFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[SHUFFLE_ENABLED] ?: false }

    suspend fun saveShuffle(context: Context, enabled: Boolean) {
        context.audioPlayerDataStore.edit { it[SHUFFLE_ENABLED] = enabled }
    }

    /** How the visualiser card draws the audio. Bars until the user picks another style. */
    fun getVisualizerStyleFlow(context: Context): Flow<String> =
        context.audioPlayerDataStore.data.map { it[VISUALIZER_STYLE] ?: "BARS" }

    suspend fun saveVisualizerStyle(context: Context, style: String) {
        context.audioPlayerDataStore.edit { it[VISUALIZER_STYLE] = style }
    }

    /**
     * The queue as it was: one file path per line, and which of them was playing.
     *
     * Paths rather than database ids, because a scan rebuilds the ids and a path still names the
     * file. A path that is gone from the library is simply not in the restored queue.
     */
    /**
     * One equaliser curve per output, plus a shared one.
     *
     * A curve is stored as the band levels joined with commas, under a key that names the route, so
     * plugging headphones in does not overwrite what he set for the speaker. Null means he has never
     * set a curve for that route, which is when the shared curve is used instead.
     */
    fun getBandsFlow(context: Context, routeKey: String): Flow<String?> =
        context.audioPlayerDataStore.data.map { it[stringPreferencesKey("eq_bands_" + routeKey)] }

    suspend fun saveBands(context: Context, routeKey: String, levels: String) {
        context.audioPlayerDataStore.edit { it[stringPreferencesKey("eq_bands_" + routeKey)] = levels }
    }

    /**
     * The preamp, in milliBels, for the equalizer.
     *
     * A key of its own rather than part of the saved curve, so a curve written by an older build
     * still reads as a curve and a preamp of zero is simply the default.
     */
    fun getEqPreampFlow(context: Context): Flow<Int> =
        context.audioPlayerDataStore.data.map { it[intPreferencesKey("eq_preamp")] ?: 0 }

    suspend fun saveEqPreamp(context: Context, millibels: Int) {
        context.audioPlayerDataStore.edit { it[intPreferencesKey("eq_preamp")] = millibels }
    }

    /** The fade between tracks in seconds. Off until he turns it on. */
    fun getCrossfadeSecondsFlow(context: Context): Flow<Int> =
        context.audioPlayerDataStore.data.map { it[CROSSFADE_SECONDS] ?: 0 }

    suspend fun saveCrossfadeSeconds(context: Context, seconds: Int) {
        context.audioPlayerDataStore.edit { it[CROSSFADE_SECONDS] = seconds }
    }

    /** Whether ReplayGain tags are applied. Off until he turns it on. */
    fun getLevellingFlow(context: Context): Flow<Boolean> =
        context.audioPlayerDataStore.data.map { it[LEVELLING_ENABLED] ?: false }

    suspend fun saveLevelling(context: Context, enabled: Boolean) {
        context.audioPlayerDataStore.edit { it[LEVELLING_ENABLED] = enabled }
    }

    /** How the library is ordered. Artist until he picks another order. */
    fun getSortOrderFlow(context: Context): Flow<String> =
        context.audioPlayerDataStore.data.map { it[SORT_ORDER] ?: "artist" }

    suspend fun saveSortOrder(context: Context, order: String) {
        context.audioPlayerDataStore.edit { it[SORT_ORDER] = order }
    }

    fun getQueuePathsFlow(context: Context): Flow<List<String>> =
        context.audioPlayerDataStore.data.map { stored ->
            stored[QUEUE_PATHS].orEmpty().split('\n').filter { it.isNotBlank() }
        }

    fun getQueueIndexFlow(context: Context): Flow<Int> =
        context.audioPlayerDataStore.data.map { it[QUEUE_INDEX] ?: 0 }

    suspend fun saveQueue(context: Context, paths: List<String>, index: Int) {
        context.audioPlayerDataStore.edit {
            it[QUEUE_PATHS] = paths.joinToString("\n")
            it[QUEUE_INDEX] = index
        }
    }

    fun getLastPositionFlow(context: Context): Flow<Long> =
        context.audioPlayerDataStore.data.map { it[LAST_POSITION] ?: 0L }

    suspend fun saveLastPosition(context: Context, positionMs: Long) {
        context.audioPlayerDataStore.edit { it[LAST_POSITION] = positionMs }
    }
}

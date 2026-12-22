package com.example.audioplayer.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import com.example.audioplayer.data.SettingsDataStore
import com.example.audioplayer.domain.OutputRoute
import com.example.audioplayer.domain.EqualizerPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Owns the audio effects that sit on the player's audio session.
 *
 * The session id only becomes valid once the player has an audio track, so the effects are built
 * in [bind] rather than in the constructor. Everything the user set is kept in flows and re-applied
 * after a rebind, so a session change does not silently reset the equaliser.
 *
 * Audio effects are optional because OEM audio-effect implementations vary by device.
 */
class AudioEffectController private constructor(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudness: LoudnessEnhancer? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null

    @Volatile
    private var boundSessionId: Int = 0

    private var bandCount: Int = 5

    private val _supported = MutableStateFlow(false)
    /** True when this device gave us a working equaliser. */
    val supported: StateFlow<Boolean> = _supported.asStateFlow()

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _bandLevels = MutableStateFlow(IntArray(5) { 0 })
    val bandLevels: StateFlow<IntArray> = _bandLevels.asStateFlow()

    private val _bandCentres = MutableStateFlow(STANDARD_CENTRES)
    /** The centre of each band in milliHertz, from the effect itself where it will say. */
    val bandCentres: StateFlow<List<Int>> = _bandCentres.asStateFlow()

    private val _preamp = MutableStateFlow(0)
    /** The preamp in milliBels: the whole curve shifted, before the effect clamps it. */
    val preamp: StateFlow<Int> = _preamp.asStateFlow()

    private val _bassBoostEnabled = MutableStateFlow(false)
    val bassBoostEnabled: StateFlow<Boolean> = _bassBoostEnabled.asStateFlow()

    private val _bassBoostStrength = MutableStateFlow(500)
    val bassBoostStrength: StateFlow<Int> = _bassBoostStrength.asStateFlow()

    private val _virtualizerEnabled = MutableStateFlow(false)
    val virtualizerEnabled: StateFlow<Boolean> = _virtualizerEnabled.asStateFlow()

    private val _loudnessEnabled = MutableStateFlow(false)
    val loudnessEnabled: StateFlow<Boolean> = _loudnessEnabled.asStateFlow()

    private val _loudnessGain = MutableStateFlow(0)
    val loudnessGain: StateFlow<Int> = _loudnessGain.asStateFlow()

    /** True when this device actually created a loudness enhancer for the current output. */
    val loudnessAvailable: StateFlow<Boolean> get() = _loudnessAvailable
    private val _loudnessAvailable = MutableStateFlow(false)

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _route = MutableStateFlow(OutputRoute.Route.OTHER)

    /** Which output the audio is going to, and therefore which curve is loaded. */
    val route: StateFlow<OutputRoute.Route> = _route.asStateFlow()

    private var watchingOutput = false

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refreshRoute()

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refreshRoute()
    }

    /** Index into [EqualizerPreset.BUILT_IN], or -1 when the bands were set by hand. */
    private val _presetIndex = MutableStateFlow(-1)
    val presetIndex: StateFlow<Int> = _presetIndex.asStateFlow()

    /**
     * Builds the effects on [audioSessionId] and re-applies the current settings.
     *
     * Safe to call repeatedly: the same session is ignored, and an invalid session id (the player
     * reports 0 before it has an audio track) is skipped instead of attaching to a global session.
     */
    @Synchronized
    fun bind(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == boundSessionId) return
        releaseEffects()
        boundSessionId = audioSessionId
        equalizer = createEffect { Equalizer(0, audioSessionId) }
        bassBoost = createEffect { BassBoost(0, audioSessionId) }
        loudness = createEffect { LoudnessEnhancer(audioSessionId) }
        virtualizer = createEffect { Virtualizer(0, audioSessionId) }
        reverb = createEffect { PresetReverb(0, audioSessionId) }
        bandCount = try { equalizer?.numberOfBands?.toInt() ?: 5 } catch (_: RuntimeException) { 5 }
        if (bandCount <= 0) bandCount = 5
        if (_bandLevels.value.size != bandCount) {
            _bandLevels.value = IntArray(bandCount) { _bandLevels.value.getOrElse(it) { 0 } }
        }
        // The effect knows its own band centres on most devices. Where it will not say, the
        // standard five-band set stands in, so the label is a real frequency either way.
        val deviceCentres = equalizer?.let { eq ->
            runCatching { (0 until bandCount).map { eq.getCenterFreq(it.toShort()) } }.getOrNull()
        }
        _bandCentres.value = deviceCentres
            ?.takeIf { it.size == bandCount && it.all { centre -> centre > 0 } }
            ?: STANDARD_CENTRES.take(bandCount)
        _supported.value = equalizer != null
        _loudnessAvailable.value = loudness != null
        try { equalizer?.enabled = _enabled.value } catch (_: RuntimeException) { }
        _bandLevels.value.forEachIndexed { index, level -> writeBand(index, level) }
        applyBassBoost()
        applyLoudness()
        applyVirtualizer()
        applyReverb()
        restoreSavedPreamp()
        restoreSavedPreset()
        startWatchingOutput()
    }

    private fun restoreSavedPreamp() {
        scope.launch {
            val saved = runCatching { SettingsDataStore.getEqPreampFlow(context).first() }.getOrNull() ?: 0
            if (saved != _preamp.value) {
                _preamp.value = saved.coerceIn(PREAMP_MIN, PREAMP_MAX)
                _bandLevels.value.forEachIndexed { index, level -> writeBand(index, level) }
            }
        }
    }

    private fun restoreSavedPreset() {
        scope.launch {
            val saved = runCatching { SettingsDataStore.getEqPresetIndexFlow(context).first() }.getOrNull() ?: -1
            if (saved in EqualizerPreset.BUILT_IN.indices && _presetIndex.value == -1) {
                applyPreset(EqualizerPreset.BUILT_IN[saved], saved)
            }
        }
    }

    /**
     * Starts following the output, so a curve follows him from the speaker to headphones.
     *
     * Safe to call more than once: the callback is registered once, and the first call loads the
     * curve for whatever the phone is outputting to now.
     */
    fun startWatchingOutput() {
        if (watchingOutput) return
        watchingOutput = true
        runCatching { audioManager?.registerAudioDeviceCallback(deviceCallback, null) }
        refreshRoute(force = true)
    }

    private fun refreshRoute(force: Boolean = false) {
        val types = runCatching {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.map { it.type }?.toSet()
        }.getOrNull() ?: emptySet()
        val next = OutputRoute.resolve(types)
        val previous = _route.value
        if (!force && next == previous) return
        if (next != previous) {
            saveBands(previous)
        }
        _route.value = next
        loadBands(next)
    }

    /** Writes the current curve down for the output it was set on. */
    private fun saveBands(route: OutputRoute.Route) {
        if (route == OutputRoute.Route.OTHER) return
        val levels = _bandLevels.value.joinToString(",")
        scope.launch {
            runCatching {
                SettingsDataStore.saveBands(context, OutputRoute.storageKey(route), levels)
            }
        }
    }

    /**
     * Loads the curve for this output, or the shared one when he has never set a curve for it.
     *
     * The shared curve is what the equaliser already had, so a route he has never touched sounds
     * the way the app sounded before this existed.
     */
    private fun loadBands(route: OutputRoute.Route) {
        scope.launch {
            val own = runCatching {
                SettingsDataStore.getBandsFlow(context, OutputRoute.storageKey(route)).first()
            }.getOrNull()
            val stored = own ?: runCatching {
                SettingsDataStore.getBandsFlow(context, SHARED_KEY).first()
            }.getOrNull()
            val levels = stored?.let { parseBands(it) } ?: return@launch
            if (levels.size != _bandLevels.value.size) return@launch
            levels.forEachIndexed { index, level -> writeBand(index, level) }
            _bandLevels.value = levels
            _presetIndex.value = -1
        }
    }

    private fun parseBands(stored: String): IntArray =
        stored.split(',').mapNotNull { it.trim().toIntOrNull() }.toIntArray()

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        try { equalizer?.enabled = enabled && equalizer != null } catch (_: RuntimeException) { }
        applyBassBoost()
        applyVirtualizer()
        applyReverb()
    }

    fun setBandLevel(band: Int, level: Int) {
        if (band !in 0 until bandCount) return
        writeBand(band, level)
        _presetIndex.value = -1
        saveBands(_route.value)
    }

    private fun writeBand(band: Int, level: Int) {
        val effect = equalizer ?: return
        val range = try { effect.bandLevelRange } catch (_: RuntimeException) { shortArrayOf(-1500, 1500) }
        val curve = level.coerceIn(range[0].toInt(), range[1].toInt())
        // The preamp shifts the whole curve. What the effect receives is the curve plus the shift,
        // clamped to the range the effect supports, so the value the screen shows stays the curve
        // he set rather than the shifted copy.
        val applied = (curve + _preamp.value).coerceIn(range[0].toInt(), range[1].toInt())
        try { effect.setBandLevel(band.toShort(), applied.toShort()) } catch (_: RuntimeException) { return }
        val levels = _bandLevels.value.copyOf()
        if (band !in levels.indices) return
        levels[band] = curve
        _bandLevels.value = levels
    }

    fun setPreamp(millibels: Int) {
        _preamp.value = millibels.coerceIn(PREAMP_MIN, PREAMP_MAX)
        _bandLevels.value.forEachIndexed { index, level -> writeBand(index, level) }
        scope.launch { runCatching { SettingsDataStore.saveEqPreamp(context, _preamp.value) } }
    }

    fun setBassBoost(enabled: Boolean, strength: Int = _bassBoostStrength.value) {
        _bassBoostEnabled.value = enabled
        _bassBoostStrength.value = strength.coerceIn(0, 1000)
        applyBassBoost()
    }

    private fun applyBassBoost() {
        val effect = bassBoost ?: return
        val on = _bassBoostEnabled.value && _enabled.value
        try {
            if (on) effect.setStrength(_bassBoostStrength.value.toShort())
            effect.enabled = on
        } catch (_: RuntimeException) { }
    }

    /**
     * The loudness enhancer: a gain in millibels for the quiet parts, so a track that was mastered
     * quietly still carries at low volume. It is a platform effect like the others, so where the
     * device has none the screen is told rather than shown a switch that does nothing.
     */
    fun setLoudness(enabled: Boolean, gainMb: Int = _loudnessGain.value) {
        _loudnessEnabled.value = enabled
        _loudnessGain.value = gainMb.coerceIn(0, 2000)
        applyLoudness()
    }

    private fun applyLoudness() {
        val effect = loudness ?: return
        val on = _loudnessEnabled.value && _enabled.value
        try {
            if (on) effect.setTargetGain(_loudnessGain.value)
            effect.enabled = on
        } catch (_: RuntimeException) { }
    }

    fun setVirtualizer(enabled: Boolean, strength: Int = 500) {
        _virtualizerEnabled.value = enabled
        val effect = virtualizer ?: return
        val on = enabled && _enabled.value
        try {
            if (on) effect.setStrength(strength.coerceIn(0, 1000).toShort())
            effect.enabled = on
        } catch (_: RuntimeException) { }
    }

    private fun applyVirtualizer() {
        val effect = virtualizer ?: return
        val on = _virtualizerEnabled.value && _enabled.value
        try { effect.enabled = on } catch (_: RuntimeException) { }
    }

    fun setReverb(enabled: Boolean, preset: Int = PresetReverb.PRESET_LARGEHALL.toInt()) {
        reverbPresetLevel = if (enabled) preset.coerceIn(0, 6) else 0
        applyReverb()
    }

    private var reverbPresetLevel: Int = 0

    private fun applyReverb() {
        val effect = reverb ?: return
        val on = reverbPresetLevel > 0 && _enabled.value
        try {
            if (on) effect.preset = reverbPresetLevel.toShort()
            effect.enabled = on
        } catch (_: RuntimeException) { }
    }

    fun applyPreset(preset: EqualizerPreset, index: Int = -1) {
        if (!_enabled.value && equalizer != null) setEnabled(true)
        preset.bandLevels.forEachIndexed { position, level -> if (position < bandCount) writeBand(position, level) }
        for (position in preset.bandLevels.size until bandCount) writeBand(position, 0)
        _presetIndex.value = index
        setBassBoost(preset.bassBoost > 0, if (preset.bassBoost > 0) preset.bassBoost else _bassBoostStrength.value)
        setReverb(preset.reverbPreset > 0, if (preset.reverbPreset > 0) preset.reverbPreset else PresetReverb.PRESET_LARGEHALL.toInt())
        if (index >= 0) {
            scope.launch { runCatching { SettingsDataStore.saveEqPresetIndex(context, index) } }
        }
    }

    fun getCurrentPreset(): EqualizerPreset = EqualizerPreset(
        name = "Custom",
        bandLevels = _bandLevels.value.toList(),
        bassBoost = if (_bassBoostEnabled.value) _bassBoostStrength.value else 0,
        reverbPreset = reverbPresetLevel
    )

    fun release() {
        releaseEffects()
    }

    @Synchronized
    private fun releaseEffects() {
        try { equalizer?.release() } catch (_: RuntimeException) { }
        try { bassBoost?.release() } catch (_: RuntimeException) { }
        try { virtualizer?.release() } catch (_: RuntimeException) { }
        try { reverb?.release() } catch (_: RuntimeException) { }
        try { loudness?.release() } catch (_: RuntimeException) { }
        equalizer = null
        bassBoost = null
        virtualizer = null
        reverb = null
        loudness = null
        boundSessionId = 0
        _supported.value = false
        _loudnessAvailable.value = false
    }

    companion object {
        /** The curve used for an output he has never set one for. */
        private const val SHARED_KEY = "shared"
        @Volatile
        private var instance: AudioEffectController? = null

        /** The five bands a standard equalizer has, in milliHertz: 60, 230, 910, 3.6k, 14k. */
        val STANDARD_CENTRES: List<Int> =
            listOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000)

        /** The preamp's real range: -12 dB to +12 dB, in milliBels. */
        const val PREAMP_MIN = -1_200
        const val PREAMP_MAX = 1_200

        fun getInstance(context: Context): AudioEffectController =
            instance ?: synchronized(this) {
                instance ?: AudioEffectController(context.applicationContext).also { instance = it }
            }

        private inline fun <T> createEffect(factory: () -> T): T? = try { factory() } catch (_: RuntimeException) { null }
    }
}

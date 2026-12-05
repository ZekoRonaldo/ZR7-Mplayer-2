package com.example.audioplayer.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import com.example.audioplayer.domain.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Audio effects are optional because OEM audio-effect implementations vary by device. */
class AudioEffectController private constructor(audioSessionId: Int) {
    private val equalizer: Equalizer? = createEffect { Equalizer(0, audioSessionId) }
    private val bassBoost: BassBoost? = createEffect { BassBoost(0, audioSessionId) }
    private val virtualizer: Virtualizer? = createEffect { Virtualizer(0, audioSessionId) }
    private val reverb: PresetReverb? = createEffect { PresetReverb(0, audioSessionId) }
    private val bandCount: Int = try { equalizer?.numberOfBands?.toInt() ?: 5 } catch (_: RuntimeException) { 5 }

    private val _enabled = MutableStateFlow(equalizer != null)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()
    private val _bandLevels = MutableStateFlow(IntArray(bandCount) { 0 })
    val bandLevels: StateFlow<IntArray> = _bandLevels.asStateFlow()

    init {
        try { equalizer?.enabled = true } catch (_: RuntimeException) { }
        try { bassBoost?.enabled = false } catch (_: RuntimeException) { }
        try { virtualizer?.enabled = false } catch (_: RuntimeException) { }
        try { reverb?.enabled = false } catch (_: RuntimeException) { }
    }

    fun setEnabled(enabled: Boolean) {
        try { equalizer?.enabled = enabled } catch (_: RuntimeException) { }
        try { bassBoost?.enabled = enabled && bassBoost != null } catch (_: RuntimeException) { }
        try { virtualizer?.enabled = enabled && virtualizer != null } catch (_: RuntimeException) { }
        try { reverb?.enabled = enabled && reverb != null } catch (_: RuntimeException) { }
        _enabled.value = enabled && equalizer != null
    }

    fun setBandLevel(band: Int, level: Int) {
        val effect = equalizer ?: return
        if (band !in 0 until bandCount) return
        val range = try { effect.bandLevelRange } catch (_: RuntimeException) { shortArrayOf(-1500, 1500) }
        val safeLevel = level.coerceIn(range[0].toInt(), range[1].toInt())
        try { effect.setBandLevel(band.toShort(), safeLevel.toShort()) } catch (_: RuntimeException) { return }
        val levels = _bandLevels.value.copyOf()
        levels[band] = safeLevel
        _bandLevels.value = levels
    }

    fun setBassBoost(enabled: Boolean, strength: Int = 1000) {
        val effect = bassBoost ?: return
        try {
            if (enabled) effect.setStrength(strength.coerceIn(0, 1000).toShort())
            effect.enabled = enabled
        } catch (_: RuntimeException) { }
    }

    fun setVirtualizer(enabled: Boolean, strength: Int = 500) {
        val effect = virtualizer ?: return
        try {
            if (enabled) effect.setStrength(strength.coerceIn(0, 1000).toShort())
            effect.enabled = enabled
        } catch (_: RuntimeException) { }
    }

    fun setReverb(enabled: Boolean, preset: Int = PresetReverb.PRESET_LARGEHALL.toInt()) {
        val effect = reverb ?: return
        try {
            if (enabled) effect.preset = preset.coerceIn(0, 6).toShort()
            effect.enabled = enabled
        } catch (_: RuntimeException) { }
    }

    fun applyPreset(preset: EqualizerPreset) {
        preset.bandLevels.forEachIndexed { index, level -> if (index < bandCount) setBandLevel(index, level) }
        setBassBoost(preset.bassBoost > 0, preset.bassBoost)
        setReverb(preset.reverbPreset > 0, preset.reverbPreset)
    }

    fun getCurrentPreset(): EqualizerPreset = EqualizerPreset(
        name = "Custom",
        bandLevels = _bandLevels.value.toList(),
        bassBoost = try { if (bassBoost?.enabled == true) bassBoost?.roundedStrength?.toInt() ?: 0 else 0 } catch (_: RuntimeException) { 0 },
        reverbPreset = try { if (reverb?.enabled == true) reverb?.preset?.toInt() ?: 0 else 0 } catch (_: RuntimeException) { 0 }
    )

    fun release() {
        try { equalizer?.release() } catch (_: RuntimeException) { }
        try { bassBoost?.release() } catch (_: RuntimeException) { }
        try { virtualizer?.release() } catch (_: RuntimeException) { }
        try { reverb?.release() } catch (_: RuntimeException) { }
    }

    companion object {
        @Volatile private var instance: AudioEffectController? = null
        fun getInstance(context: Context, audioSessionId: Int): AudioEffectController =
            instance ?: synchronized(this) {
                instance ?: AudioEffectController(audioSessionId).also { instance = it }
            }

        private inline fun <T> createEffect(factory: () -> T): T? = try { factory() } catch (_: RuntimeException) { null }
    }
}

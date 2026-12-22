package com.example.audioplayer.ui

import android.media.audiofx.PresetReverb
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.audio.ChannelBalance

/**
 * The effects that are not the curve: the ones that change the space the music sits in.
 *
 * Every control here is wired to the audio session through [AudioEffectController]. Where the
 * device's effects chain does not offer one, the screen says so instead of showing a switch that
 * would do nothing.
 */
@Composable
fun AudioEffectsScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val effects = AudioEffectController.getInstance(context)
    val supported by effects.supported.collectAsState()
    val enabled by effects.enabled.collectAsState()
    val virtualizerEnabled by effects.virtualizerEnabled.collectAsState()
    val bassBoostEnabled by effects.bassBoostEnabled.collectAsState()
    val bassBoostStrength by effects.bassBoostStrength.collectAsState()
    var reverbOn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val loudnessEnabled by effects.loudnessEnabled.collectAsState()
    val loudnessGain by effects.loudnessGain.collectAsState()
    val loudnessAvailable by effects.loudnessAvailable.collectAsState()
    var balance by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(ChannelBalance.position) }
    var reverbPreset by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(PresetReverb.PRESET_LARGEHALL.toInt())
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Box(Modifier.padding(end = 14.dp, top = 2.dp)) {
                    Zr7Icon(
                        Zr7Icons.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = ZR7Theme.tokens.textPrimary,
                        modifier = Modifier.size(26.dp).clickable { onBack() }
                    )
                }
            }
            Text(
                panelHeading("Audio Effects"),
                style = ZR7Theme.type.headline,
                color = ZR7Theme.tokens.textPrimary
            )
        }
        Text(
            "Surround, loudness and balance for this output.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(top = 2.dp)
        )
        if (!supported) {
            Text(
                "This device has no audio effects, so these stay off.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        // The mockup's preset label, then its big surround card.
        Text(
            "Preset",
            style = MaterialTheme.typography.labelLarge,
            color = ZR7Theme.tokens.textMuted
        )
        Spacer(Modifier.height(8.dp))
        // 3D Surround: the virtualiser, drawn as the mockup's dark image card. The picture is
        // painted here - a lit sphere over a violet field - rather than sourced, and the ON pill
        // sits in its top-right corner.
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1B2A6B), Color(0xFF2B1B5E), Color(0xFF122048))
                    ),
                    RoundedCornerShape(20.dp)
                )
                .clickable(enabled = supported && enabled) { effects.setVirtualizer(!virtualizerEnabled) }
        ) {
            // The sphere: a soft violet light with a bright core, low in the card.
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width * 0.52f
                val cy = size.height * 0.72f
                val r = size.minDimension * 0.34f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF9BB8FF), Color(0xFF6E4BFF), Color(0x006E4BFF)),
                        center = Offset(cx, cy),
                        radius = r * 1.9f
                    ),
                    radius = r * 1.9f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.85f), Color(0x33FFFFFF)),
                        center = Offset(cx - r * 0.3f, cy - r * 0.3f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
            Text(
                "3D Surround",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(start = 18.dp, top = 16.dp)
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (virtualizerEnabled) Zr7Tokens.primary else Color(0x4DFFFFFF))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    if (virtualizerEnabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Bass boost",
                            style = ZR7Theme.type.rowTitle,
                            color = ZR7Theme.tokens.textPrimary
                        )
                        Text(
                            "Strength ${bassBoostStrength / 10}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    AuroraSwitch(
                        checked = bassBoostEnabled,
                        onCheckedChange = { effects.setBassBoost(it, bassBoostStrength) },
                        enabled = supported && enabled
                    )
                }
                AuroraSlider(
                    value = bassBoostStrength.toFloat(),
                    onValueChange = { effects.setBassBoost(bassBoostEnabled, it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = supported && enabled && bassBoostEnabled
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Room",
                            style = ZR7Theme.type.rowTitle,
                            color = ZR7Theme.tokens.textPrimary
                        )
                        Text(
                            "A short reverb for a dry recording.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    AuroraSwitch(
                        checked = reverbOn,
                        onCheckedChange = {
                            reverbOn = it
                            effects.setReverb(it, reverbPreset)
                        },
                        enabled = supported && enabled
                    )
                }
                if (reverbOn) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            "Hall" to PresetReverb.PRESET_LARGEHALL.toInt(),
                            "Room" to PresetReverb.PRESET_MEDIUMROOM.toInt(),
                            "Plate" to PresetReverb.PRESET_PLATE.toInt()
                        ).forEach { (name, preset) ->
                            val chosen = reverbPreset == preset
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (chosen) ZR7Theme.tokens.accent else Color(0xB3FFFFFF)
                                    )
                                    .clickable(enabled = supported && enabled) {
                                        reverbPreset = preset
                                        effects.setReverb(true, preset)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    name,
                                    style = ZR7Theme.type.rowSubtitle,
                                    color = if (chosen) Color.White else ZR7Theme.tokens.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        // Loudness: the platform's own enhancer, so it is offered wherever the device has one.
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Loudness Enhancer",
                            style = ZR7Theme.type.rowTitle,
                            color = ZR7Theme.tokens.textPrimary
                        )
                        Text(
                            "Lifts the quiet parts without turning the loud ones up. " +
                                "Gain ${loudnessGain / 100f} dB",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    AuroraSwitch(
                        checked = loudnessEnabled,
                        onCheckedChange = { effects.setLoudness(it, loudnessGain) },
                        enabled = loudnessAvailable && enabled
                    )
                }
                AuroraSlider(
                    value = loudnessGain.toFloat(),
                    onValueChange = { effects.setLoudness(loudnessEnabled, it.toInt()) },
                    valueRange = 0f..1500f,
                    enabled = loudnessAvailable && enabled && loudnessEnabled
                )
                if (!loudnessAvailable) {
                    Text(
                        "This output has no loudness enhancer, so the control stays off.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        // Balance is not an effect: the two channels are weighted against each other on the way
        // out, which works on every device.
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Volume Balance",
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        when {
                            balance < -0.02f -> "L ${((1f + balance) * 100).toInt()}%"
                            balance > 0.02f -> "R ${((1f - balance) * 100).toInt()}%"
                            else -> "Centred"
                        },
                        style = ZR7Theme.type.rowSubtitle,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
                AuroraSlider(
                    value = balance,
                    onValueChange = {
                        balance = it
                        ChannelBalance.set(it)
                    },
                    valueRange = -1f..1f,
                    enabled = true
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("L", style = MaterialTheme.typography.labelSmall, color = ZR7Theme.tokens.textMuted)
                    Text("R", style = MaterialTheme.typography.labelSmall, color = ZR7Theme.tokens.textMuted)
                }
            }
        }
    }
}

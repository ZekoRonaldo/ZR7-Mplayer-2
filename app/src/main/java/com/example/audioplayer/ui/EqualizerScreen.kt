package com.example.audioplayer.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.domain.EqualizerPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen() {
    val context = LocalContext.current
    val effects = AudioEffectController.getInstance(context)
    val supported by effects.supported.collectAsState()
    val enabled by effects.enabled.collectAsState()
    val bandLevels by effects.bandLevels.collectAsState()
    val presetIndex by effects.presetIndex.collectAsState()
    val bassBoostEnabled by effects.bassBoostEnabled.collectAsState()
    val bassBoostStrength by effects.bassBoostStrength.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Equalizer", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        if (!supported) {
            Text(
                "This device does not expose an audio equalizer, so the controls below will not change the sound.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Enable equalizer", style = MaterialTheme.typography.titleMedium)
            Switch(checked = enabled, onCheckedChange = effects::setEnabled)
        }

        Spacer(Modifier.height(12.dp))
        Text("Presets", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EqualizerPreset.BUILT_IN.forEachIndexed { index, preset ->
                FilterChip(
                    selected = presetIndex == index,
                    onClick = { effects.applyPreset(preset, index) },
                    label = { Text(preset.name) },
                    enabled = supported
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Bands", style = MaterialTheme.typography.titleMedium)
        bandLevels.forEachIndexed { index, level ->
            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Band ${index + 1}", style = MaterialTheme.typography.labelMedium)
                    Text(formatDecibels(level), style = MaterialTheme.typography.labelMedium)
                }
                Slider(
                    value = level.toFloat(),
                    onValueChange = { effects.setBandLevel(index, it.toInt()) },
                    valueRange = -1500f..1500f,
                    enabled = supported && enabled
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Card(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bass boost", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = bassBoostEnabled,
                        onCheckedChange = { effects.setBassBoost(it, bassBoostStrength) },
                        enabled = supported && enabled
                    )
                }
                Text(
                    "Strength ${bassBoostStrength / 10}%",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = bassBoostStrength.toFloat(),
                    onValueChange = { effects.setBassBoost(bassBoostEnabled, it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = supported && enabled && bassBoostEnabled
                )
                Text(
                    "Bass enhancement is available when supported by the device audio effects.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun formatDecibels(millibels: Int): String {
    val decibels = millibels / 100.0
    val rounded = (decibels * 10).toInt() / 10.0
    val prefix = if (rounded > 0) "+" else ""
    return "$prefix$rounded dB"
}

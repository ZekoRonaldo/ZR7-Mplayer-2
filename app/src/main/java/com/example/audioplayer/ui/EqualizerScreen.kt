package com.example.audioplayer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.audioplayer.audio.ExoPlayerWrapper

@Composable
fun EqualizerScreen() {
    val context = LocalContext.current
    val player = ExoPlayerWrapper.getInstance(context)
    val effects = AudioEffectController.getInstance(context, player.player.audioSessionId)
    val bandLevels by effects.bandLevels.collectAsState()
    val enabled by effects.enabled.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Equalizer", style = MaterialTheme.typography.headlineMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Enable equalizer")
            Switch(checked = enabled, onCheckedChange = effects::setEnabled)
        }
        bandLevels.forEachIndexed { index, level ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("Band ${index + 1}", style = MaterialTheme.typography.labelMedium)
                Slider(value = level.toFloat(), onValueChange = { effects.setBandLevel(index, it.toInt()) }, valueRange = -1500f..1500f, enabled = enabled)
            }
        }
        Card(Modifier.fillMaxWidth().padding(top = 12.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Bass boost", style = MaterialTheme.typography.titleMedium)
                Text("Bass enhancement is available when supported by the device audio effects.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

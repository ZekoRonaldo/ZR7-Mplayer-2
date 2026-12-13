package com.example.audioplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.audio.SleepTimerManager

@Composable
fun SleepTimerScreen() {
    val context = LocalContext.current
    val exoPlayer = ExoPlayerWrapper.getInstance(context)
    val sleepTimer = SleepTimerManager.getInstance(context, exoPlayer)

    val running by sleepTimer.running.collectAsState()
    val remainingSeconds by sleepTimer.remainingSeconds.collectAsState()

    var minutes by remember { mutableStateOf(0) }
    val customMinutes = remember { mutableFloatStateOf(30f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(panelHeading("Sleep timer"), style = ZR7Theme.type.headline)
        Spacer(Modifier.height(8.dp))
        Text(
            "The volume fades out over the last " + sleepTimer.fadeSeconds +
                " seconds, then playback pauses. You will hear it coming down.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(20.dp))

        Text("Choose a duration", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        listOf(5, 10, 15, 30, 60, 120).chunked(3).forEach { rowMinutes ->
            Row(
                modifier = Modifier.fillMaxWidth().editorialRule().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowMinutes.forEach { preset ->
                    Button(
                        onClick = {
                            minutes = preset
                            customMinutes.value = preset.toFloat()
                        },
                        enabled = !running,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("$preset min")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Custom duration: ${customMinutes.value.toInt()} minutes", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = customMinutes.value,
            onValueChange = {
                customMinutes.value = it
                minutes = it.toInt()
            },
            valueRange = 1f..180f,
            enabled = !running
        )

        Spacer(Modifier.height(20.dp))
        if (running) {
            Text(
                "Time remaining ${formatRemaining(remainingSeconds)}",
                style = MaterialTheme.typography.headlineSmall
            )
            if (remainingSeconds in 1..sleepTimer.fadeSeconds.toLong()) {
                Text(
                    "Fading out now",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { sleepTimer.stop() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Cancel timer")
            }
        } else {
            Text("No timer running", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { sleepTimer.start(if (minutes > 0) minutes else customMinutes.value.toInt()) },
                enabled = minutes > 0 || customMinutes.value.toInt() > 0
            ) {
                Text("Start sleep timer")
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "The timer keeps counting while the app is closed and picks up where it left off.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted
        )
    }
}

private fun formatRemaining(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%d:%02d".format(minutes, secs)
    }
}

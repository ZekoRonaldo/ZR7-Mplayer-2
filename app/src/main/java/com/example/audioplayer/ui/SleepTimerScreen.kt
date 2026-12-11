package com.example.audioplayer.ui

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.audio.SleepTimerManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val exoPlayer = ExoPlayerWrapper.getInstance(context)
    val sleepTimer = SleepTimerManager.getInstance(context, exoPlayer)

    var minutes by remember { mutableStateOf(0) }
    var isRunning by remember { mutableStateOf(sleepTimer.isRunning()) }
    var remainingSeconds by remember { mutableStateOf(0L) }

    val sliderValue = remember { mutableFloatStateOf(0f) }
    sliderValue.value = if (isRunning) remainingSeconds.toFloat() / 60f else 0f

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        TopAppBar(
            title = { Text(text = "Sleep Timer") },
            colors = androidx.compose.material3.TopAppBarDefaults.mediumTopAppBarColors(
                containerColor = androidx.compose.ui.graphics.Color.Transparent
            )
        )

        androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))

        // Preset duration buttons
        Column {
            Text(text = "Choose duration", style = MaterialTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                listOf(5, 10, 15, 30, 60, 120).forEach { preset ->
                    Button(
                        onClick = { minutes = preset },
                        enabled = !isRunning
                    ) {
                        Text(text = "${preset} min")
                    }
                }
            }
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))

        // Custom slider
        Column {
            Text(text = "Custom duration (minutes)", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = sliderValue.value,
                onValueChange = {
                    sliderValue.value = it
                    minutes = it.toInt()
                },
                valueRange = 0f..120f,
                enabled = !isRunning
            )
            Text(text = "${minutes} minute${if (minutes != 1) "s" else ""}")
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(32.dp))

        // Status
        if (isRunning) {
            Text(
                text = "Time remaining: ${remainingSeconds / 60}:${remainingSeconds % 60}",
                style = MaterialTheme.typography.headlineSmall
            )
            Button(
                onClick = { sleepTimer.stop(); isRunning = false },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(text = "Cancel Timer")
            }
        } else {
            Text(
                text = "No timer active",
                style = MaterialTheme.typography.bodyLarge
            )
            Button(
                onClick = {
                    if (minutes > 0) {
                        sleepTimer.start(minutes)
                        isRunning = true
                        startTimerUpdates(sleepTimer)
                    }
                },
                enabled = minutes > 0
            ) {
                Text(text = "Start Sleep Timer")
            }
        }
    }
}

private fun startTimerUpdates(sleepTimer: SleepTimerManager) {
    // Timer UI updates are handled via LaunchedEffect in a real implementation;
    // here we expose start/stop and let the caller collect state.
}

package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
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

@OptIn(ExperimentalLayoutApi::class)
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
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            panelHeading("Sleep timer"),
            style = ZR7Theme.type.headline,
            color = ZR7Theme.tokens.textPrimary
        )
        Text(
            "The volume fades out over the last ${sleepTimer.fadeSeconds} seconds, then playback " +
                "pauses. You will hear it coming down.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(Modifier.height(18.dp))
        AuroraSectionHeader("Choose a duration")
        Spacer(Modifier.height(8.dp))
        // The durations are chips, not a grid of buttons: one of them is a choice, and the choice
        // is the one that carries the accent.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(5, 10, 15, 30, 60, 120).forEach { preset ->
                val chosen = minutes == preset
                val shape = RoundedCornerShape(AuroraRadius.chip)
                Box(
                    Modifier
                        .clip(shape)
                        .background(
                            if (chosen) ZR7Theme.tokens.accent else Color(0x66FFFFFF),
                            shape
                        )
                        .clickable(enabled = !running) {
                            minutes = preset
                            customMinutes.value = preset.toFloat()
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        "$preset min",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (chosen) ZR7Theme.tokens.onAccent else ZR7Theme.tokens.textPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Custom duration",
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary
                    )
                    Text(
                        "${customMinutes.value.toInt()} min",
                        style = ZR7Theme.type.rowSubtitle,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
                AuroraSlider(
                    value = customMinutes.value,
                    onValueChange = {
                        customMinutes.value = it
                        minutes = it.toInt()
                    },
                    valueRange = 1f..180f,
                    enabled = !running
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                if (running) {
                    Text(
                        "Time remaining",
                        style = ZR7Theme.type.rowSubtitle,
                        color = ZR7Theme.tokens.textMuted
                    )
                    Text(
                        formatRemaining(remainingSeconds),
                        style = ZR7Theme.type.headline,
                        color = ZR7Theme.tokens.textPrimary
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
                    // Stopping is the only action while a timer runs, so it is the one primary.
                    AuroraGradientButton(
                        text = "Cancel timer",
                        onClick = { sleepTimer.stop() },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        "No timer running",
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary
                    )
                    Spacer(Modifier.height(12.dp))
                    AuroraGradientButton(
                        text = "Start sleep timer",
                        onClick = {
                            sleepTimer.start(
                                if (minutes > 0) minutes else customMinutes.value.toInt()
                            )
                        },
                        enabled = minutes > 0 || customMinutes.value.toInt() > 0,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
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

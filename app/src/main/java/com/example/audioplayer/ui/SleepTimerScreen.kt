package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.audio.SleepTimerManager

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepTimerScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val exoPlayer = ExoPlayerWrapper.getInstance(context)
    val sleepTimer = SleepTimerManager.getInstance(context, exoPlayer)

    val running by sleepTimer.running.collectAsState()
    val remainingSeconds by sleepTimer.remainingSeconds.collectAsState()

    // His board opens with one duration already chosen, so Start is never a dead button.
    var minutes by remember { mutableStateOf(30) }
    val customMinutes = remember { mutableFloatStateOf(30f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuroraIconButton(
                icon = Zr7Icons.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                size = 40.dp,
                fill = Color.Transparent
            )
            Text(
                "Sleep Timer",
                style = ZR7Theme.type.headline,
                color = ZR7Theme.tokens.textPrimary,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        // The moon sits in its own soft disc, the way his board has it: a mark, not a picture.
        Box(
            Modifier
                .size(132.dp)
                .align(Alignment.CenterHorizontally)
                .clip(CircleShape)
                .background(Color(0x40FFFFFF))
                .padding(26.dp),
            contentAlignment = Alignment.Center
        ) {
            MoonMark(Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Stop playback in:",
            style = ZR7Theme.type.rowTitle,
            color = ZR7Theme.tokens.textPrimary
        )
        Text(
            "The volume fades out over the last ${sleepTimer.fadeSeconds} seconds, then playback " +
                "pauses. You will hear it coming down.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(Modifier.height(14.dp))
        // One duration is a choice, so it is the one that carries the accent; the rest are rows,
        // not a grid of buttons.
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(15, 30, 45, 60, 90).forEach { preset ->
                val chosen = minutes == preset
                val shape = RoundedCornerShape(AuroraRadius.chip)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(if (chosen) ZR7Theme.tokens.accent else Color.Transparent, shape)
                        .clickable(enabled = !running) {
                            minutes = preset
                            customMinutes.value = preset.toFloat()
                        }
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // His durations are centred, and the chosen one is the only one in a pill.
                    Text(
                        "$preset min",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium
                        ),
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

        if (running) {
            Spacer(Modifier.height(18.dp))
            AuroraGlassCard(Modifier.fillMaxWidth()) {
                Column {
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
                }
            }
        }

        if (!running) {
            Spacer(Modifier.height(18.dp))
            // Start belongs at the foot of the page as its own wide button, the way his board has
            // it, not folded into a card.
            AuroraGradientButton(
                text = "Start",
                onClick = {
                    sleepTimer.start(if (minutes > 0) minutes else customMinutes.value.toInt())
                },
                enabled = minutes > 0 || customMinutes.value.toInt() > 0,
                modifier = Modifier.fillMaxWidth().height(58.dp)
            )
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

/** A crescent, drawn as one shape: his board's mark for the timer, not a glyph from a font. */
@Composable
private fun MoonMark(modifier: Modifier = Modifier) {
    val color = ZR7Theme.tokens.accent
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val disc = Path().apply { addOval(Rect(0f, 0f, w, h)) }
        val bite = Path().apply { addOval(Rect(w * 0.34f, -h * 0.12f, w * 1.24f, h * 0.88f)) }
        val crescent = Path().apply {
            op(disc, bite, PathOperation.Difference)
        }
        drawPath(crescent, color)
        // Two sparkles beside the crescent, as his board has them: part of the mark, drawn in the
        // same colour so they read at any size.
        drawCircle(color, radius = w * 0.055f, center = Offset(w * 0.80f, h * 0.20f))
        drawCircle(color, radius = w * 0.035f, center = Offset(w * 0.90f, h * 0.36f))
    }
}

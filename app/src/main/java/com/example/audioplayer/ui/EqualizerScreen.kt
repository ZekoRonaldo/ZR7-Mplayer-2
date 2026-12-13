package com.example.audioplayer.ui

import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.domain.EqualizerPreset

/**
 * The equalizer, built around the shape of the curve it is making.
 *
 * The same controls as before - the enable switch, the preset chips, one slider per band, the bass
 * boost switch and its strength - with the band gains drawn as a response curve above them, so the
 * screen shows what it is doing instead of only listing numbers.
 */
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
    val outputRoute by effects.route.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
    ) {
        Text(
            panelHeading("Equalizer"),
            style = ZR7Theme.type.headline,
            modifier = Modifier.padding(start = 4.dp)
        )
        Text(
            "Curve for ${outputRoute.label.toLowerCase()}. Each output keeps its own.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        if (!supported) {
            Spacer(Modifier.height(6.dp))
            Text(
                "This device does not expose an audio equalizer, so the controls below will not change the sound.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        DesignGroup(Modifier.fillMaxWidth(), containerColor = ZR7Theme.tokens.elevated) {
            EqualizerCurve(levels = bandLevels, enabled = enabled && supported)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Enable equalizer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(checked = enabled, onCheckedChange = effects::setEnabled)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Presets",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp)
        )
        Spacer(Modifier.height(6.dp))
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
                    shape = RoundedCornerShape(editorialRadius(8.dp)),
                    enabled = supported
                )
            }
            // Shown last and never applied by a tap: it is the state the bands are in once any
            // slider is moved, not a preset of its own.
            FilterChip(
                selected = presetIndex !in EqualizerPreset.BUILT_IN.indices,
                onClick = { },
                label = { Text("Custom") },
                shape = RoundedCornerShape(editorialRadius(8.dp)),
                enabled = supported
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "Bands",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp)
        )
        bandLevels.forEachIndexed { index, level ->
            Column(Modifier.fillMaxWidth().editorialRule().padding(vertical = 6.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Band ${index + 1}", style = MaterialTheme.typography.labelMedium)
                    Text(
                        formatDecibels(level),
                        style = MaterialTheme.typography.labelMedium,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
                Slider(
                    value = level.toFloat(),
                    onValueChange = { effects.setBandLevel(index, it.toInt()) },
                    valueRange = -1500f..1500f,
                    enabled = supported && enabled
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        DesignGroup(Modifier.fillMaxWidth(), containerColor = ZR7Theme.tokens.elevated) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Bass boost",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = bassBoostEnabled,
                    onCheckedChange = { effects.setBassBoost(it, bassBoostStrength) },
                    enabled = supported && enabled
                )
            }
            Text(
                "Strength ${bassBoostStrength / 10}%",
                style = MaterialTheme.typography.labelMedium,
                color = ZR7Theme.tokens.textMuted
            )
            Slider(
                value = bassBoostStrength.toFloat(),
                onValueChange = { effects.setBassBoost(bassBoostEnabled, it.toInt()) },
                valueRange = 0f..1000f,
                enabled = supported && enabled && bassBoostEnabled
            )
            Text(
                "Bass enhancement is available when supported by the device audio effects.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
        }
    }
}

/**
 * The band gains drawn as a response curve: zero in the middle, +/-15 dB at the edges.
 *
 * The line is flat when the equalizer is off or unsupported, so the curve never claims a shape the
 * player is not actually applying.
 */
@Composable
private fun EqualizerCurve(levels: IntArray, enabled: Boolean) {
    val lineColor = controlTint(enabled)
    val editorial = ZR7Theme.design.containerStyle == ContainerStyle.RULE
    val gridColor = ZR7Theme.tokens.textMuted.copy(alpha = 0.25f)
    val fillCurve = ZR7Theme.design.containerStyle == ContainerStyle.CARD
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        val midY = size.height / 2f
        drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
        if (levels.isEmpty()) return@Canvas
        val shown = if (enabled) levels.toList() else List(levels.size) { 0 }
        val stepX = size.width / (shown.size - 1).coerceAtLeast(1)
        val amplitude = (size.height / 2f) * 0.85f
        val points = shown.mapIndexed { index, level ->
            Offset(
                x = index * stepX,
                y = midY - (level / 1500f).coerceIn(-1f, 1f) * amplitude
            )
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (index in 1 until points.size) {
                val previous = points[index - 1]
                val current = points[index]
                val midX = (previous.x + current.x) / 2f
                cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        if (fillCurve) drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                startY = 0f,
                endY = size.height
            )
        )
        drawPath(
            path = line,
            color = lineColor,
            style = Stroke(width = if (editorial) 1.dp.toPx() else 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun formatDecibels(millibels: Int): String {
    val decibels = millibels / 100.0
    val rounded = (decibels * 10).toInt() / 10.0
    val prefix = if (rounded > 0) "+" else ""
    return "$prefix$rounded dB"
}

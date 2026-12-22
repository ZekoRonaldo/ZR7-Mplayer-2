            // The mockup names four chips: Pop, Rock, Jazz, Dance. Each is shown only if this
            // device actually has that preset to apply, so no chip is ever a dead control; the
            // full device list stays in the dropdown above, which is where a real list belongs.
            mockupChips.forEach { chip ->
                val index = presetNames.indexOfFirst { it.equals(chip, ignoreCase = true) }
                val chosen = index >= 0 && index == selectedPreset
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (chosen) ZR7Theme.tokens.accent else Color(0xFFFFFFFF))
                        .clickable(enabled = supported && index in EqualizerPreset.BUILT_IN.indices) {
                            if (index >= 0) effects.applyPreset(EqualizerPreset.BUILT_IN[index], index)
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(
                        chip,
                        style = ZR7Theme.type.rowTitle,
                        color = if (chosen) Color.White else ZR7Theme.tokens.textPrimary
                    )
                }
            }
package com.example.audioplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.domain.EqualizerPreset
import java.util.Locale

/**
 * The equalizer, built around the shape of the curve it is making.
 *
 * The same controls as before, on the design system's own components: the response curve in a glass
 * card with the enable switch, the presets as wrapping chips, one slider per band, and bass boost
 * with its strength. Nothing here is decoration; every control drives the audio effect controller.
 *
 * When the device does not expose an equalizer the controls say so and stay disabled rather than
 * showing a switch that claims to be doing something.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    onBack: (() -> Unit)? = null,
    // The capture harness renders the screen on a device with no audio effects, where every
    // control draws disabled. A preview draws the active look instead, so the picture shows the
    // design rather than the harness. The app never passes it.
    preview: Boolean = false
) {
    val context = LocalContext.current
    val effects = AudioEffectController.getInstance(context)
    val supported by effects.supported.collectAsState()
    val enabled by effects.enabled.collectAsState()
    val bandLevels by effects.bandLevels.collectAsState()
    val presetIndex by effects.presetIndex.collectAsState()
    val bassBoostEnabled by effects.bassBoostEnabled.collectAsState()
    val bassBoostStrength by effects.bassBoostStrength.collectAsState()
    val bandCentres by effects.bandCentres.collectAsState()
    val preamp by effects.preamp.collectAsState()
    val outputRoute by effects.route.collectAsState()

    Box(Modifier.fillMaxSize()) {
        // The equalizer's own wave: blue into orange, the one warm screen in the app.
        Zr7Wave(
            modifier = Modifier.fillMaxWidth().height(130.dp).align(Alignment.BottomCenter),
            first = Color(0xFF4A78FF).copy(alpha = 0.30f),
            second = Color(0xFFFC9922).copy(alpha = 0.30f),
            lines = 4
        )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp)
    ) {
        // The master switch sits at the top right, where the board has it: one thing to turn the
        // whole curve on or off, before any of the controls below.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Pushed, so it carries its own way back, as the board's screen does.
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
                panelHeading("Equalizer"),
                style = ZR7Theme.type.headline,
                color = ZR7Theme.tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
            AuroraSwitch(
                checked = enabled,
                onCheckedChange = effects::setEnabled,
                enabled = supported
            )
        }
        // Full width under the title, so the line reads in one go instead of wrapping around the
        // switch.
        Text(
            "Curve for ${outputRoute.label.toLowerCase()}. Each output keeps its own.",
            style = MaterialTheme.typography.bodySmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(top = 2.dp)
        )

        if (!supported) {
            Text(
                "No audio equalizer on this device, so these controls stay off.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(14.dp))
        // The preset is the name of the curve, so it reads as one field under the title, the way
        // the board has it: the current name on the left, the chevron on the right.
        val presetNames = EqualizerPreset.BUILT_IN.map { it.name } + "Custom"
        // The mockup's chips, kept only where the device has a preset of that name to apply.
        val mockupChips = listOf("Pop", "Rock", "Jazz", "Dance")
            .filter { name -> presetNames.any { it.equals(name, ignoreCase = true) } }
        val selectedPreset = if (presetIndex in EqualizerPreset.BUILT_IN.indices) {
            presetIndex
        } else {
            EqualizerPreset.BUILT_IN.size
        }
        var presetMenuOpen by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xB3FFFFFF))
                    .clickable(enabled = supported) { presetMenuOpen = true }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    presetNames.getOrElse(selectedPreset) { "Custom" },
                    // The mockup's field carries the preset name at row size, not at title size.
                    style = MaterialTheme.typography.titleMedium,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Zr7Icon(
                    Zr7Icons.KeyboardArrowDown,
                    contentDescription = "Choose a preset",
                    tint = ZR7Theme.tokens.textMuted
                )
            }
            // An open menu is its own surface: opaque, shaped, lifted off the page. Material's
            // default takes the scheme's surface, which the theme now keeps opaque for exactly
            // this reason; the shape and the lift are set here so it reads as a menu, not a list.
            DropdownMenu(
                expanded = presetMenuOpen,
                onDismissRequest = { presetMenuOpen = false },
                modifier = Modifier
                    .background(Zr7Tokens.backgroundTop, RoundedCornerShape(20.dp))
                    .border(1.dp, Zr7Tokens.glassBorder, RoundedCornerShape(20.dp))
            ) {
                presetNames.forEachIndexed { index, name ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            presetMenuOpen = false
                            if (index in EqualizerPreset.BUILT_IN.indices) {
                                effects.applyPreset(EqualizerPreset.BUILT_IN[index], index)
                            }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(150.dp))
        // The bands first, the way the board leads: the faders are the screen.
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                bandLevels.forEachIndexed { index, level ->
                    BandFader(
                        level = level,
                        label = formatFrequency(bandCentres.getOrElse(index) { index }),
                        enabled = supported && enabled,
                        active = preview || (supported && enabled),
                        onChange = { effects.setBandLevel(index, it) }
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        // The curve is a read-out, not a control, so it sits under the bands and only appears when
        // there is a curve to read.
        if (bandLevels.any { it != 0 } || (enabled && supported)) {
            AuroraGlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.height(120.dp).padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        ScaleLabel("+15")
                        ScaleLabel("0")
                        ScaleLabel("-15")
                    }
                    EqualizerCurve(
                        levels = bandLevels,
                        enabled = preview || (enabled && supported),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Preamp",
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary
                    )
                    Text(
                        formatDecibels(preamp),
                        style = ZR7Theme.type.rowSubtitle,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
                AuroraSlider(
                    value = preamp.toFloat(),
                    onValueChange = { effects.setPreamp(it.toInt()) },
                    valueRange = AudioEffectController.PREAMP_MIN.toFloat()..AudioEffectController.PREAMP_MAX.toFloat(),
                    enabled = supported && enabled
                )
                Text(
                    "Shifts the whole curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        AuroraSectionHeader("Presets")
        Spacer(Modifier.height(8.dp))
        // Big pills across the row, his size: a preset is a thing you hit with a thumb, not a
        // filter chip.
        // Wrapped, not scrolled: the mockup's chips fit, and a chip cut off at the edge reads as
        // a fault rather than as something you can scroll.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            presetNames.forEachIndexed { index, name ->
                val chosen = index == selectedPreset
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (chosen) ZR7Theme.tokens.accent else Color(0xFFFFFFFF))
                        .clickable(enabled = supported && index in EqualizerPreset.BUILT_IN.indices) {
                            effects.applyPreset(EqualizerPreset.BUILT_IN[index], index)
                        }
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Text(
                        name,
                        style = ZR7Theme.type.rowTitle,
                        color = if (chosen) Color.White else ZR7Theme.tokens.textPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Bass boost",
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary
                    )
                    AuroraSwitch(
                        checked = bassBoostEnabled,
                        onCheckedChange = { effects.setBassBoost(it, bassBoostStrength) },
                        enabled = supported && enabled
                    )
                }
                Text(
                    "Strength ${bassBoostStrength / 10}%",
                    style = ZR7Theme.type.rowSubtitle,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
                AuroraSlider(
                    value = bassBoostStrength.toFloat(),
                    onValueChange = { effects.setBassBoost(bassBoostEnabled, it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = supported && enabled && bassBoostEnabled
                )
                Text(
                    "Bass enhancement is available when the device's audio effects support it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted
                )
            }
        }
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
private fun EqualizerCurve(
    levels: IntArray,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = ZR7Theme.tokens.accent
    val muted = ZR7Theme.tokens.textMuted
    val line = if (enabled) accent else muted.copy(alpha = 0.55f)
    Canvas(modifier.fillMaxWidth().height(150.dp)) {
        val midY = size.height / 2f
        // Inset by the dot's own radius so the first and last dot are whole, not sliced by the edge.
        val inset = 5f
        val left = inset
        val right = size.width - inset
        val span = right - left
        val step = if (levels.size > 1) span / (levels.size - 1) else span
        val points = levels.mapIndexed { index, level ->
            val x = if (levels.size > 1) left + index * step else size.width / 2f
            val gain = if (enabled) level else 0
            val y = midY - (gain / 1500f) * (size.height / 2f) * 0.92f
            Offset(x, y)
        }

        // The zero line, so a flat curve still reads as a curve at rest.
        drawLine(
            color = muted.copy(alpha = 0.35f),
            start = Offset(left, midY),
            end = Offset(right, midY),
            strokeWidth = 1f
        )

        if (points.isNotEmpty()) {
            val path = Path()
            path.moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { path.lineTo(it.x, it.y) }
            drawPath(path, color = line, style = Stroke(width = 3f, cap = StrokeCap.Round))
            points.forEach { point ->
                drawCircle(color = line, radius = 4f, center = point)
            }
        }
    }
}

/** A mark on the curve's scale: the top of the range, zero, and the bottom. */
@Composable
private fun ScaleLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = ZR7Theme.tokens.textMuted
    )
}

/**
 * One band, standing up: the track, the fill, the value on the thumb and the frequency under it.
 *
 * Drawn by hand rather than rotated from the horizontal slider, so the thumb keeps its shape and
 * the drag reads in the direction the eye already expects on an equaliser.
 */
@Composable
private fun BandFader(
    level: Int,
    label: String,
    enabled: Boolean,
    active: Boolean = false,
    onChange: (Int) -> Unit
) {
    val range = 1500f
    val fraction = ((level.toFloat() + range) / (range * 2f)).coerceIn(0f, 1f)
    val trackColour = if (active) Color(0x332A3260) else Color(0x1A2A3260)
    val fillColour = if (active) ZR7Theme.tokens.accent else Color(0x332A3260)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(48.dp)
                .height(240.dp)
                .then(
                    if (enabled) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val y = change.position.y.coerceIn(0f, h)
                                onChange((((1f - y / h) * range * 2f) - range).toInt())
                            }
                        }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.width(10.dp).fillMaxHeight().clip(CircleShape).background(trackColour)
            )
            // The fill rises from the bottom of the track to the thumb.
            Box(
                Modifier.align(Alignment.BottomCenter).width(10.dp)
                    .fillMaxHeight(fraction).clip(CircleShape).background(fillColour)
            )
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = ((240 - 30) * fraction).dp)
                    .width(30.dp).height(30.dp).clip(CircleShape).background(Color.White)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = ZR7Theme.tokens.textPrimary
        )
    }
}

/** A band centre as the frequency it is: 60 Hz, 910 Hz, 3.6 kHz, 14 kHz. */
private fun formatFrequency(milliHertz: Int): String {
    val hertz = milliHertz / 1000f
    return if (hertz >= 1000f) {
        val kilo = hertz / 1000f
        val text = if (kilo >= 10f) String.format(Locale.US, "%.0f", kilo)
        else String.format(Locale.US, "%.1f", kilo)
        "$text kHz"
    } else {
        "${String.format(Locale.US, "%.0f", hertz)} Hz"
    }
}

private fun formatDecibels(millibels: Int): String {
    val decibels = millibels / 100f
    val sign = if (decibels > 0) "+" else ""
    return "$sign${String.format(Locale.US, "%.1f", decibels)} dB"
}

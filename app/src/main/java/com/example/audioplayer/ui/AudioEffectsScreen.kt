package com.example.audioplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.audio.ChannelBalance
import kotlin.math.roundToInt

/**
 * The effects that are not the curve: the ones that change the space the music sits in.
 *
 * Every control is wired to the audio session through [AudioEffectController]; the switch, the
 * pills and the sliders all store the choice and apply it whenever the output's effect chain
 * offers it. Nothing here is drawn dead.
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
    val loudnessEnabled by effects.loudnessEnabled.collectAsState()
    val loudnessGain by effects.loudnessGain.collectAsState()
    var balance by remember { mutableStateOf(ChannelBalance.position) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 96.dp)
    ) {
        // Mockup top bar: back, the title, and the page's master switch on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Zr7Icon(
                    Zr7Icons.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .size(26.dp)
                        .clickable { onBack() }
                )
            }
            Text(
                "Audio Effects",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = ZR7Theme.tokens.textPrimary,
                modifier = Modifier.weight(1f)
            )
            AuroraSwitch(checked = enabled, onCheckedChange = { effects.setEnabled(it) })
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Preset",
            style = MaterialTheme.typography.labelLarge,
            color = ZR7Theme.tokens.textMuted
        )
        Spacer(Modifier.height(10.dp))

        // 3D Surround: the mockup's dark picture card. The picture is painted here - a lit sphere
        // in a violet nebula with its ring - and the ON pill sits in the top-right corner.
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable { effects.setVirtualizer(!virtualizerEnabled) }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(Brush.horizontalGradient(listOf(Color(0xFF101B4A), Color(0xFF241046), Color(0xFF0B1236)), endX = w))
                // Nebula haze, violet on the left, pink on the right.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x99B06BFF), Color(0x338A4BFF), Color(0x008A4BFF)),
                        center = Offset(w * 0.22f, h * 0.25f),
                        radius = w * 0.45f
                    ),
                    radius = w * 0.45f,
                    center = Offset(w * 0.22f, h * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x99FF5FB0), Color(0x22FF5FB0), Color(0x00FF5FB0)),
                        center = Offset(w * 0.88f, h * 0.78f),
                        radius = w * 0.38f
                    ),
                    radius = w * 0.38f,
                    center = Offset(w * 0.88f, h * 0.78f)
                )
                // Stars: small dots of light across the field.
                var seed = 7L
                repeat(70) {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    val rx = ((seed ushr 33) % 1000L) / 1000f
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    val ry = ((seed ushr 33) % 1000L) / 1000f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f + 0.5f * ry),
                        radius = 0.7.dp.toPx() + 0.9.dp.toPx() * rx,
                        center = Offset(w * rx, h * ry)
                    )
                }
                // The sphere, sitting low and right of centre, with a bright lit edge.
                val cx = w * 0.60f
                val cy = h * 0.62f
                val r = h * 0.40f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xCC7C5BFF), Color(0x338A5BFF), Color(0x008A5BFF)),
                        center = Offset(cx, cy),
                        radius = r * 2.1f
                    ),
                    radius = r * 2.1f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xAA39C6FF), Color(0x2239C6FF), Color(0x0039C6FF)),
                        center = Offset(cx - r * 0.9f, cy + r * 0.5f),
                        radius = r * 1.6f
                    ),
                    radius = r * 1.6f,
                    center = Offset(cx - r * 0.9f, cy + r * 0.5f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFF9FB6FF), Color(0xFF2E2A8E)),
                        center = Offset(cx - r * 0.35f, cy - r * 0.4f),
                        radius = r * 1.5f
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                // Rim light along the lower right, where the pink haze reaches it.
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0x00FFFFFF), Color(0x99FFC2E4)),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r)
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
                // The ring, flattened by perspective.
                val ringR = r * 1.55f
                repeat(48) { step ->
                    val a0 = step / 48f * 2f * Math.PI
                    val a1 = (step + 1) / 48f * 2f * Math.PI
                    val p0 = Offset(cx + (ringR * kotlin.math.cos(a0)).toFloat(), cy + (ringR * 0.30f * kotlin.math.sin(a0)).toFloat())
                    val p1 = Offset(cx + (ringR * kotlin.math.cos(a1)).toFloat(), cy + (ringR * 0.30f * kotlin.math.sin(a1)).toFloat())
                    drawLine(
                        color = Color(0x66FFD9F0),
                        start = p0,
                        end = p1,
                        strokeWidth = 1.4.dp.toPx()
                    )
                }
            }
            Text(
                "3D Surround",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.padding(start = 18.dp, top = 14.dp)
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp, top = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (virtualizerEnabled) ZR7Theme.tokens.accent else Color(0x33FFFFFF))
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    if (virtualizerEnabled) "ON" else "OFF",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        // Bass boost: the mockup puts the value where a switch would sit and the slider inside.
        EffectCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Bass Boost",
                    style = effectTitle,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${if (bassBoostStrength >= 0) "+" else ""}${(bassBoostStrength / 100f).roundToInt()} dB",
                    style = effectTitle,
                    color = ZR7Theme.tokens.textPrimary
                )
            }
            Spacer(Modifier.height(6.dp))
            AuroraSlider(
                value = bassBoostStrength.toFloat(),
                onValueChange = { effects.setBassBoost(bassBoostEnabled, it.toInt()) },
                valueRange = 0f..1500f
            )
        }

        Spacer(Modifier.height(12.dp))
        EffectCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Virtualizer",
                    style = effectTitle,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                EffectPill(on = virtualizerEnabled) { effects.setVirtualizer(it) }
            }
        }

        Spacer(Modifier.height(12.dp))
        EffectCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Loudness Enhancer",
                    style = effectTitle,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                EffectPill(on = loudnessEnabled) { effects.setLoudness(it, loudnessGain) }
            }
        }

        Spacer(Modifier.height(12.dp))
        // Balance is not an effect: the two channels are weighted on the way out, so it works
        // everywhere.
        EffectCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Volume Balance",
                    style = effectTitle,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    when {
                        balance < -0.02f -> "L ${((1f + balance) * 100).roundToInt()}%"
                        balance > 0.02f -> "R ${((1f - balance) * 100).roundToInt()}%"
                        else -> "Centred"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZR7Theme.tokens.textMuted
                )
            }
            Spacer(Modifier.height(4.dp))
            AuroraSlider(
                value = balance,
                onValueChange = {
                    balance = it
                    ChannelBalance.set(it)
                },
                valueRange = -1f..1f
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("L", style = balanceEnd, color = ZR7Theme.tokens.textPrimary)
                Text("R", style = balanceEnd, color = ZR7Theme.tokens.textPrimary)
            }
        }

        if (!supported) {
            Text(
                "This output has no effect chain; the choices above are kept and apply as soon as one is available.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 14.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        // The mockup's wave closes the screen.
        Zr7Wave(Modifier.fillMaxWidth().height(150.dp))
    }
}

private val effectTitle = androidx.compose.ui.text.TextStyle(
    fontSize = 22.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.3).sp
)

private val balanceEnd = androidx.compose.ui.text.TextStyle(
    fontSize = 16.sp,
    fontWeight = FontWeight.SemiBold
)

/** The mockup's frosted row: a light card with rounded corners holding one effect. */
@Composable
private fun EffectCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xC6FFFFFF), Color(0x99EDE9FF)))
            )
            .padding(horizontal = 20.dp, vertical = 20.dp),
        content = content
    )
}

/** The mockup's ON/OFF pill: filled violet when on, pale when off. */
@Composable
private fun EffectPill(on: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (on) ZR7Theme.tokens.accent else Color(0x1F000000))
            .clickable { onChange(!on) }
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Text(
            if (on) "ON" else "OFF",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (on) Color.White else ZR7Theme.tokens.textMuted
        )
    }
}

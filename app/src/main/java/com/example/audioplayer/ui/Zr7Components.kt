package com.example.audioplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The mockup's shared components, built once against [Zr7Tokens].
 *
 * Screens use these instead of composing their own cards and rows: that is how a colour or a
 * radius changes in one place, and how two screens stop drifting apart.
 */

/** A glass card: translucent blue-violet, a hairline white border, a soft violet shadow. */
@Composable
fun Zr7GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = Zr7Tokens.cardShape,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    Box(
        modifier
            .shadow(18.dp, shape, clip = false, ambientColor = Zr7Tokens.glassShadow, spotColor = Zr7Tokens.glassShadow)
            .clip(shape)
            .background(Zr7Tokens.glassCard.copy(alpha = Zr7Tokens.glassCardAlpha), shape)
            .border(Zr7Tokens.borderWidth, Zr7Tokens.glassBorder, shape),
        content = content
    )
}

/** The one primary action: a gradient, never a flat fill. */
@Composable
fun Zr7GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Zr7Tokens.buttonGradientStart, Zr7Tokens.buttonGradientEnd)
                ),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

/** A chip: fully round, accent-filled when chosen. */
@Composable
fun Zr7Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Zr7Tokens.chipSelected else Color(0x66FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else Zr7Tokens.textPrimary
        )
    }
}

/** A section heading: 18sp semibold navy, the size the mockup uses above a group. */
@Composable
fun Zr7SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Zr7Tokens.textPrimary
    )
}

/**
 * The top bar: a menu on the left, the title, and up to two actions on the right. The mockup's
 * screens all open with this shape, so it is one component rather than three.
 */
@Composable
fun Zr7TopBar(
    title: String? = null,
    onMenu: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onAction: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    actionLabel: String = "Action",
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            onBack != null -> AuroraIconButton(
                icon = Zr7Icons.KeyboardArrowLeft,
                contentDescription = "Back",
                onClick = onBack,
                size = 40.dp,
                fill = Color.Transparent
            )
            onMenu != null -> AuroraIconButton(
                icon = Zr7Icons.MoreVert,
                contentDescription = "Menu",
                onClick = onMenu,
                size = 40.dp,
                fill = Color.Transparent
            )
        }
        Text(
            title.orEmpty(),
            modifier = Modifier.weight(1f).padding(start = 6.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = Zr7Tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (onSearch != null) {
            AuroraIconButton(
                icon = Zr7Icons.Search,
                contentDescription = "Search",
                onClick = onSearch,
                size = 40.dp,
                fill = Color.Transparent
            )
        }
        if (onAction != null && actionIcon != null) {
            AuroraIconButton(
                icon = actionIcon,
                contentDescription = actionLabel,
                onClick = onAction,
                size = 40.dp,
                fill = Color.Transparent
            )
        }
    }
}

/** One of the four ways into the library: a glassy tile with a filled, coloured mark. */
@Composable
fun Zr7QuickTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Zr7GlassCard(Modifier.size(64.dp), shape = RoundedCornerShape(20.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(
                    icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            label,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = Zr7Tokens.textPrimary
        )
    }
}

/**
 * A song row: art, title over a quiet secondary line, and the length on the right. Covers draw over
 * the seeded tile, so a track whose artwork is missing still shows a coloured square.
 */
@Composable
fun Zr7SongRow(
    title: String,
    secondary: String,
    length: String,
    seed: String,
    cover: Any? = null,
    playing: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(Zr7Tokens.cardShape)
            .background(if (playing) Color(0x33FFFFFF) else Color.Transparent)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(Zr7Tokens.artworkShape)) {
            ArtworkPlaceholder(seed.ifEmpty { title }, Modifier.fillMaxSize()) {
                Zr7Icon(
                    Zr7Icons.Album,
                    contentDescription = null,
                    tint = Zr7Tokens.textSecondary,
                    modifier = Modifier.fillMaxSize(0.42f)
                )
            }
            if (cover != null) {
                CoverArt(model = cover, contentDescription = null, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Zr7Tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                secondary,
                style = MaterialTheme.typography.bodySmall,
                color = Zr7Tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            length,
            style = MaterialTheme.typography.bodySmall,
            color = Zr7Tokens.textSecondary
        )
    }
}

/**
 * The wave: layered fine lines, blue and pink, drawn once behind the page rather than per row.
 * The equalizer passes its own two colours.
 */
@Composable
fun Zr7Wave(
    modifier: Modifier = Modifier,
    first: Color = Color(0xFF5B7BFF),
    second: Color = Color(0xFFE85FC0),
    lines: Int = 14
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // His wave is a dense field of strands: a broad swell with one sharp crest, drawn many
        // times at rising amplitude, blue on the left running to magenta on the right.
        repeat(lines) { index ->
            val t = index / (lines - 1f)
            val amp = h * (0.10f + 0.26f * t)
            val base = h * (0.94f - 0.30f * t)
            val path = Path()
            val steps = 120
            for (step in 0..steps) {
                val x = w * step / steps
                val u = x / w
                val swell = kotlin.math.sin(u * 2f * Math.PI * 1.15f).toFloat() * 0.45f
                val crest = kotlin.math.exp(-((u - 0.46f) * 9f) * ((u - 0.46f) * 9f))
                val y = base - amp * (swell + crest * 0.85f)
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val alpha = 0.30f + 0.55f * (1f - t)
            val brush = Brush.horizontalGradient(
                listOf(first.copy(alpha = alpha), second.copy(alpha = alpha * 0.9f))
            )
            drawPath(
                path,
                brush = brush,
                style = Stroke(width = (1.8f - 0.6f * t).dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/** A dot the size of a bullet, used where the mockup marks a live or chosen thing. */
@Composable
fun Zr7Dot(color: Color, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 6.dp) {
    Canvas(modifier.size(size)) {
        drawCircle(color, radius = this.size.minDimension / 2f, center = Offset(this.size.width / 2f, this.size.height / 2f))
    }
}

/**
 * The home sky: drawn here, from his own palette, rather than sourced from anywhere.
 *
 * A dusk sky in the mockup's colours - a warm glow at the top right where its light comes from, three
 * depths of cloud with a lit edge and a soft underside, and two hills at a high horizon. The band
 * fades into the page rather than ending on a line, and a light scrim sits under the greeting so the
 * text stays legible at the brightest part of the sky. Every colour is a token or a token at low
 * alpha, so it can be retinted in one place and it scales at any width.
 */
@Composable
fun Zr7SkyArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // The page wash.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Zr7Tokens.backgroundTop, Color(0xFFDCD9F6), Zr7Tokens.backgroundBottom)
            )
        )

        // The light: warm at the top right, cool pink at the left, as the mockup's dusk has it.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFF3D6).copy(alpha = 0.55f), Color(0x00FFF3D6)),
                center = Offset(w * 0.86f, h * 0.12f),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(w * 0.86f, h * 0.12f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF6B8D8).copy(alpha = 0.42f), Color(0x00F6B8D8)),
                center = Offset(w * 0.14f, h * 0.34f),
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.14f, h * 0.34f)
        )

        // Hills first, so the clouds sit in front of them and the horizon reads as high.
        val far = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(w * 0.24f, h * 0.50f, w * 0.44f, h * 0.70f, w * 0.64f, h * 0.60f)
            cubicTo(w * 0.80f, h * 0.52f, w * 0.90f, h * 0.64f, w, h * 0.58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(far, Color(0xFF8E86D6).copy(alpha = 0.34f))

        val near = Path().apply {
            moveTo(0f, h * 0.76f)
            cubicTo(w * 0.28f, h * 0.64f, w * 0.52f, h * 0.82f, w * 0.74f, h * 0.72f)
            cubicTo(w * 0.86f, h * 0.67f, w * 0.94f, h * 0.74f, w, h * 0.71f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(near, Color(0xFF5F5C9E).copy(alpha = 0.26f))

        // Three depths of cloud. Each is a cluster of soft forms: a lit rim drawn just above the
        // body, the body itself in a vertical gradient from lit top to shaded underside.
        fun cloud(puffs: List<SkyPuff>, rimAlpha: Float, bodyTop: Color, bodyBottom: Color) {
            puffs.forEach { p ->
                val centre = Offset(w * p.cx, h * p.cy)
                // The rim: the same form, lifted a hair, bright.
                drawOval(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = rimAlpha * p.lit), Color(0x00FFFFFF)),
                        center = Offset(centre.x, centre.y - h * 0.012f),
                        radius = w * p.rx
                    ),
                    topLeft = Offset(centre.x - w * p.rx, centre.y - h * p.ry - h * 0.012f),
                    size = androidx.compose.ui.geometry.Size(w * p.rx * 2f, h * p.ry * 2f)
                )
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(bodyTop.copy(alpha = bodyTop.alpha * p.lit), bodyBottom.copy(alpha = bodyBottom.alpha * p.lit)),
                        startY = centre.y - h * p.ry,
                        endY = centre.y + h * p.ry
                    ),
                    topLeft = Offset(centre.x - w * p.rx, centre.y - h * p.ry),
                    size = androidx.compose.ui.geometry.Size(w * p.rx * 2f, h * p.ry * 2f)
                )
            }
        }

        // The heavy mass across the top: his sky's clouds are dark under their lit tops, and that
        // contrast is what makes the band read as a photograph rather than a wash.
        cloud(
            listOf(
                SkyPuff(0.10f, 0.14f, 0.34f, 0.10f, 1f),
                SkyPuff(0.38f, 0.10f, 0.30f, 0.09f, 0.85f),
                SkyPuff(0.66f, 0.15f, 0.28f, 0.08f, 0.7f),
                SkyPuff(0.88f, 0.12f, 0.24f, 0.07f, 0.6f)
            ),
            rimAlpha = 0.95f,
            bodyTop = Color(0xFFFFFFFF).copy(alpha = 0.92f),
            bodyBottom = Color(0xFF6A63B0).copy(alpha = 0.85f)
        )

        // Far, high, small: the ones that read as distant weather.
        cloud(
            listOf(
                SkyPuff(0.18f, 0.22f, 0.20f, 0.045f, 0.8f),
                SkyPuff(0.34f, 0.19f, 0.24f, 0.055f, 1f),
                SkyPuff(0.52f, 0.23f, 0.18f, 0.040f, 0.7f)
            ),
            rimAlpha = 0.55f,
            bodyTop = Color(0xFFFFFFFF).copy(alpha = 0.55f),
            bodyBottom = Color(0xFF7E76C4).copy(alpha = 0.72f)
        )
        // Middle depth: the main bank, brightest on its right where the light is.
        cloud(
            listOf(
                SkyPuff(0.62f, 0.34f, 0.30f, 0.070f, 1f),
                SkyPuff(0.84f, 0.31f, 0.24f, 0.060f, 0.9f),
                SkyPuff(0.44f, 0.37f, 0.22f, 0.050f, 0.65f)
            ),
            rimAlpha = 0.70f,
            bodyTop = Color(0xFFFFFFFF).copy(alpha = 0.70f),
            bodyBottom = Color(0xFF5F589F).copy(alpha = 0.82f)
        )
        // A warm glow along the horizon, the way his sky lights the land from behind.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0x00FFE6C8), Color(0x99FFD9B0), Color(0x00FFD9B0)),
                startY = h * 0.44f,
                endY = h * 0.72f
            )
        )

        // The ridge: his dusk has one dominant peak with a long fall to the right, not a row of
        // even triangles. Two ridges, the far one paler, the near one in shadow.
        val farRidge = Path().apply {
            moveTo(0f, h * 0.74f)
            cubicTo(w * 0.12f, h * 0.70f, w * 0.20f, h * 0.64f, w * 0.30f, h * 0.60f)
            cubicTo(w * 0.36f, h * 0.57f, w * 0.40f, h * 0.50f, w * 0.43f, h * 0.46f)
            cubicTo(w * 0.47f, h * 0.52f, w * 0.53f, h * 0.60f, w * 0.62f, h * 0.65f)
            cubicTo(w * 0.74f, h * 0.71f, w * 0.86f, h * 0.73f, w, h * 0.71f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        // The sky's last light sits on the crest itself.
        drawPath(
            farRidge,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF4E4688).copy(alpha = 0.85f), Color(0xFF2E2A5C).copy(alpha = 0.92f)),
                startY = h * 0.46f,
                endY = h * 0.80f
            )
        )
        drawPath(
            farRidge,
            brush = Brush.horizontalGradient(
                listOf(Color(0x00FFFFFF), Color(0xAAFFE0C4), Color(0x66FFFFFF))
            ),
            style = Stroke(width = 2.0.dp.toPx())
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0x00FFD9A8), Color(0x77FFC98A), Color(0x00FFC98A)),
                startY = h * 0.52f,
                endY = h * 0.74f
            )
        )
        // A nearer shoulder, darker, so the peak reads as sitting behind something.
        val nearRidge = Path().apply {
            moveTo(0f, h * 0.86f)
            cubicTo(w * 0.18f, h * 0.80f, w * 0.34f, h * 0.84f, w * 0.52f, h * 0.80f)
            cubicTo(w * 0.70f, h * 0.76f, w * 0.84f, h * 0.84f, w, h * 0.82f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(nearRidge, Color(0xFF241F44).copy(alpha = 0.72f))

        // Near, low, wide: a thin bank over the hills.
        cloud(
            listOf(
                SkyPuff(0.26f, 0.50f, 0.34f, 0.050f, 0.7f),
                SkyPuff(0.56f, 0.48f, 0.28f, 0.045f, 0.55f)
            ),
            rimAlpha = 0.45f,
            bodyTop = Color(0xFFFFFFFF).copy(alpha = 0.42f),
            bodyBottom = Color(0xFF8B84C8).copy(alpha = 0.48f)
        )

        // A light scrim under the greeting, so the text stays readable at the brightest part.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0x66FFFFFF), Color(0x00FFFFFF)),
                startY = h * 0.28f,
                endY = h * 0.62f
            )
        )

        // And the band ends by fading into the page: no seam, no edge.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0x00E4E0F0), Zr7Tokens.backgroundTop),
                startY = h * 0.62f,
                endY = h
            )
        )
    }
}

/** One soft form in a cloud: a centre as a fraction of the band, a radius, and how lit it is. */
private data class SkyPuff(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
    val lit: Float
)

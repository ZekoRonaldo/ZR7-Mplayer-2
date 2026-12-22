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
    first: Color = Color(0xFF6E8CFF),
    second: Color = Color(0xFFF073C0),
    lines: Int = 5
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        repeat(lines) { index ->
            val t = (index + 1f) / (lines + 1f)
            val path = Path()
            val amplitude = h * (0.10f + 0.05f * index)
            val mid = h * (0.45f + 0.10f * t)
            path.moveTo(0f, mid)
            var x = 0f
            while (x <= w) {
                val y = mid + amplitude * kotlin.math.sin((x / w) * (2.4f + index * 0.6f) * Math.PI).toFloat()
                path.lineTo(x, y)
                x += w / 40f
            }
            drawPath(
                path,
                brush = Brush.horizontalGradient(
                    listOf(first.copy(alpha = 0.30f - index * 0.04f), second.copy(alpha = 0.26f - index * 0.04f))
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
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
 * A dusk sky in the mockup's colours - a pale blue glow on the right, a pink one on the left, soft
 * cloud bands, and two low hills at the horizon - painted as gradients so it scales cleanly at any
 * width and is tinted from the token file. It sits under the greeting, so it stays quiet: every
 * colour is either a token or that token at low alpha.
 */
@Composable
fun Zr7SkyArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // The page wash, then the two glows the mockup has in its sky.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Zr7Tokens.backgroundTop,
                    Color(0xFFDCD9F6),
                    Zr7Tokens.backgroundBottom
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF9FC4FF).copy(alpha = 0.55f), Color(0x009FC4FF)),
                center = Offset(w * 0.82f, h * 0.18f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.82f, h * 0.18f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF6B8D8).copy(alpha = 0.45f), Color(0x00F6B8D8)),
                center = Offset(w * 0.16f, h * 0.42f),
                radius = w * 0.45f
            ),
            radius = w * 0.45f,
            center = Offset(w * 0.16f, h * 0.42f)
        )

        // Cloud bands: wide, soft, low-contrast, so text on top stays readable.
        repeat(3) { index ->
            val y = h * (0.30f + index * 0.13f)
            val rx = w * (0.55f + index * 0.12f)
            val ry = h * 0.055f
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.32f - index * 0.06f), Color(0x00FFFFFF)),
                    center = Offset(w * (0.35f + index * 0.2f), y),
                    radius = rx
                ),
                topLeft = Offset(w * (0.35f + index * 0.2f) - rx, y - ry),
                size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f)
            )
        }

        // The horizon: two hills, the far one lighter, both in the palette's own violet.
        val far = Path().apply {
            moveTo(0f, h * 0.80f)
            cubicTo(w * 0.22f, h * 0.66f, w * 0.42f, h * 0.86f, w * 0.62f, h * 0.76f)
            cubicTo(w * 0.78f, h * 0.68f, w * 0.90f, h * 0.80f, w, h * 0.74f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(far, Color(0xFF8E86D6).copy(alpha = 0.38f))

        val near = Path().apply {
            moveTo(0f, h * 0.92f)
            cubicTo(w * 0.28f, h * 0.80f, w * 0.52f, h * 0.98f, w * 0.74f, h * 0.88f)
            cubicTo(w * 0.86f, h * 0.83f, w * 0.94f, h * 0.90f, w, h * 0.87f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(near, Color(0xFF5F5C9E).copy(alpha = 0.30f))
    }
}

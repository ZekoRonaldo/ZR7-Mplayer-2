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
                // Two swells and one narrow peak at 0.46, which is where his crest sits.
                val swell = kotlin.math.sin(u * 2f * Math.PI * 1.15f).toFloat() * 0.45f
                val crest = kotlin.math.exp(-((u - 0.46f) * 9f) * ((u - 0.46f) * 9f)) * 1.0f
                val y = base - amp * (swell + crest * 0.85f)
                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val alpha = 0.30f + 0.55f * (1f - t)
            val brush = Brush.horizontalGradient(
                listOf(first.copy(alpha = alpha), second.copy(alpha = alpha * 0.9f))
            )
            drawPath(path, brush = brush, style = Stroke(width = (1.8f - 0.6f * t).dp.toPx(), cap = StrokeCap.Round))
        }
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

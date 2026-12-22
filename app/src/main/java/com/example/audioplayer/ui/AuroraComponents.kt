package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

/**
 * The Aurora design system's components.
 *
 * One place for every surface, control and card the screens are built from, so a change to the look
 * is a change here rather than an edit in fourteen screens. Colours come from the sampled palette in
 * AudioPlayerTheme, icons from Zr7Icons, and the glass surfaces from AuroraBackdrop's panel.
 *
 * The name is the design system's. The app itself is ZR7: no user-facing string here carries it.
 */

/** Spacing steps the whole app shares. */
object AuroraSpacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Corner radii the whole app shares. */
object AuroraRadius {
    val chip = 18.dp
    val card = 24.dp
    val sheet = 30.dp
    val tile = 19.dp
    val artwork = 22.dp
}

/** The page every screen sits on: the lit aurora. */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) = AuroraBackdrop(modifier, content)

/**
 * The glass surface: a translucent film of white, a hairline of light along the edge and a soft
 * shadow, so the aurora comes through and the surface sits above the page.
 */
@Composable
fun AuroraGlassSurface(
    modifier: Modifier = Modifier,
    corner: Dp = AuroraRadius.card,
    fill: Color = Color(0x8CF6F2FF),
    borderColor: Color = Color(0xCCFFFFFF),
    shadow: Dp = 18.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .shadow(
                elevation = shadow,
                shape = shape,
                clip = false,
                ambientColor = Color(0x3D4C1D95),
                spotColor = Color(0x666D28D9)
            )
            .clip(shape)
            .background(fill, shape)
            // The light lands on the top edge and fades out by a third of the way down: that sheen
            // is what separates glass from a white rectangle with an outline.
            .background(
                Brush.verticalGradient(
                    0f to Color(0x8CFFFFFF),
                    0.35f to Color(0x1FFFFFFF),
                    1f to Color(0x00FFFFFF)
                ),
                shape
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    0f to Color(0xFFFFFFFF),
                    0.5f to Color(0x80FFFFFF),
                    1f to Color(0x33FFFFFF)
                ),
                shape
            )
    ) { content() }
}

/** A card: the glass surface with the app's standard padding. */
@Composable
fun AuroraGlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = AuroraRadius.card,
    content: @Composable () -> Unit
) = AuroraGlassSurface(modifier, corner) {
    Box(Modifier.padding(AuroraSpacing.l)) { content() }
}

/** A filled call to action in the hero card's gradient. */
@Composable
fun AuroraGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(AuroraRadius.chip)
    Box(
        modifier
            // Dimmed, not just paler text: a disabled button that keeps its full gradient reads as
            // one you can press.
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(
                // His wide button is a lit blue, brighter at its left edge.
                Brush.horizontalGradient(
                    listOf(Color(0xFF5E9BFF), Color(0xFF3D6FF5), Color(0xFF2F5BD8))
                ),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = AuroraSpacing.xl, vertical = AuroraSpacing.m),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White
        )
    }
}

/** A round control: the app's own icon on a film of light. */
@Composable
fun AuroraIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = ZR7Theme.tokens.textPrimary,
    fill: Color = Color(0x40FFFFFF)
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Zr7Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** A section title, with an optional action on the right. */
@Composable
fun AuroraSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    large: Boolean = false
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = AuroraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            // The board's section titles are the loudest small thing on the page: about 19sp and
            // bold. The quiet 11sp label stays where a section is a footnote.
            style = if (large) {
                ZR7Theme.type.rowTitle.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            } else {
                ZR7Theme.type.sectionLabel
            },
            color = ZR7Theme.tokens.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (action != null && onAction != null) {
            // The mockup's See All carries a chevron: it is a way in, not a label.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onAction)
            ) {
                Text(
                    action,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZR7Theme.tokens.accent
                )
                Zr7Icon(
                    Zr7Icons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = ZR7Theme.tokens.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** A slider on the app's track colours. */
@Composable
fun AuroraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        valueRange = valueRange,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = ZR7Theme.tokens.accent,
            activeTrackColor = ZR7Theme.tokens.accent,
            inactiveTrackColor = ZR7Theme.tokens.border
        )
    )
}

/** A switch on the app's accent. */
@Composable
fun AuroraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = ZR7Theme.tokens.accent,
            uncheckedThumbColor = Color.White,
            // The muted ink at a third strength: dark enough to see on the pale glass, light
            // enough to see on the dark screen. A white track on a white card was invisible.
            uncheckedTrackColor = ZR7Theme.tokens.textMuted.copy(alpha = 0.38f)
        )
    )
}

/** Artwork in a rounded frame, with the app's own fallback when there is none. */
@Composable
fun AuroraArtworkContainer(
    model: Any?,
    modifier: Modifier = Modifier,
    corner: Dp = AuroraRadius.artwork,
    contentDescription: String? = null,
    seed: String = ""
) {
    val artShape = RoundedCornerShape(corner)
    Box(
        modifier
            // A sleeve sits above the page: a shadow under it, a lit edge over it, and a sheen
            // across the top so the tile has depth instead of being a flat square.
            .shadow(
                elevation = 12.dp,
                shape = artShape,
                clip = false,
                ambientColor = Color(0x334C1D95),
                spotColor = Color(0x4D6D28D9)
            )
            .clip(artShape)
            .background(Color(0x33FFFFFF), artShape)
            .background(
                Brush.verticalGradient(
                    0f to Color(0x40FFFFFF),
                    0.45f to Color(0x0DFFFFFF),
                    1f to Color(0x1A000000)
                ),
                artShape
            )
            .border(1.dp, Color(0x59FFFFFF), artShape),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            CoverArt(model = model, contentDescription = contentDescription, modifier = Modifier.fillMaxSize())
        } else {
            ArtworkPlaceholder(seed.ifEmpty { "zr7" }, Modifier.fillMaxSize()) {
                // Sized to the frame it sits in: an unsized icon drew nothing at all in a small
                // tile, which left a blank square where the fallback should be.
                Zr7Icon(
                    Zr7Icons.Album,
                    contentDescription = null,
                    tint = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.fillMaxSize(0.42f)
                )
            }
        }
    }
}

/** An album or playlist tile: artwork, a title, and a count or artist under it. */
@Composable
fun AuroraAlbumCard(
    title: String,
    subtitle: String?,
    model: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: String = ""
) {
    Column(modifier.clickable(onClick = onClick)) {
        AuroraArtworkContainer(
            model = model,
            modifier = Modifier.fillMaxWidth().aspectRatioSquare(),
            corner = AuroraRadius.artwork,
            seed = seed.ifEmpty { title }
        )
        Text(
            title,
            style = ZR7Theme.type.rowTitle,
            color = ZR7Theme.tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = AuroraSpacing.s)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** One track row: artwork, title over artist, the length, and an optional trailing control. */
@Composable
fun AuroraTrackItem(
    title: String,
    artist: String,
    durationMs: Long,
    model: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    seed: String = "",
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = AuroraSpacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuroraArtworkContainer(
            model = model,
            modifier = Modifier.size(50.dp),
            corner = AuroraRadius.tile,
            seed = seed.ifEmpty { title + artist }
        )
        Spacer(Modifier.width(AuroraSpacing.m))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = ZR7Theme.type.rowTitle,
                color = if (isPlaying) ZR7Theme.tokens.accent else ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                artist,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            trackLengthLabel(durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = AuroraSpacing.s)
        )
        trailing?.invoke()
    }
}

/** The transport row: shuffle, previous, play, next, repeat. */
@Composable
fun AuroraPlaybackControls(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    onShuffle: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    shuffleOn: Boolean = false,
    repeatOn: Boolean = false,
    repeatOne: Boolean = false,
    // On the dark screen the transport is drawn the way the board has it: a white disc for the
    // one control that matters, and white marks beside it. On the light page the accent disc is
    // the same idea in the app's own colour.
    onDark: Boolean = false
) {
    val quietInk = if (onDark) Color(0xCCFFFFFF) else ZR7Theme.tokens.textMuted
    val strongInk = if (onDark) Color.White else ZR7Theme.tokens.textPrimary
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onShuffle != null) {
            Zr7Icon(
                Zr7Icons.Shuffle,
                contentDescription = "Shuffle",
                tint = if (shuffleOn) ZR7Theme.tokens.accent else quietInk,
                modifier = Modifier.size(22.dp).clickable(onClick = onShuffle)
            )
        }
        Zr7Icon(
            Zr7Icons.SkipPrevious,
            contentDescription = "Previous",
            tint = strongInk,
            modifier = Modifier.size(28.dp).clickable(onClick = onPrevious)
        )
        Box(
            Modifier.size(64.dp).clip(CircleShape)
                .background(if (onDark) Color.White else ZR7Theme.tokens.accent)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center
        ) {
            Zr7Icon(
                if (isPlaying) Zr7Icons.Pause else Zr7Icons.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = if (onDark) Color(0xFF0A0718) else ZR7Theme.tokens.onAccent,
                modifier = Modifier.size(28.dp)
            )
        }
        Zr7Icon(
            Zr7Icons.SkipNext,
            contentDescription = "Next",
            tint = strongInk,
            modifier = Modifier.size(28.dp).clickable(onClick = onNext)
        )
        if (onRepeat != null) {
            // Three states, not two: off, all, one. The screen owns which, the row shows it.
            Zr7Icon(
                if (repeatOne) Zr7Icons.RepeatOne else Zr7Icons.Repeat,
                contentDescription = when {
                    repeatOne -> "Repeat one"
                    repeatOn -> "Repeat all"
                    else -> "Repeat off"
                },
                tint = if (repeatOn || repeatOne) ZR7Theme.tokens.accent else quietInk,
                modifier = Modifier.size(22.dp).clickable(onClick = onRepeat)
            )
        }
    }
}

/** A row of presets, the chosen one filled with the accent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuroraPresetSelector(
    presets: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    // Wrapped, not scrolled: a preset row that runs off the edge hides the ones at the end, and the
    // equalizer's list is long enough to do it.
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AuroraSpacing.s),
        verticalArrangement = Arrangement.spacedBy(AuroraSpacing.xs)
    ) {
        presets.forEachIndexed { index, name ->
            val chosen = index == selected
            val shape = RoundedCornerShape(AuroraRadius.chip)
            Box(
                Modifier
                    .clip(shape)
                    .background(if (chosen) ZR7Theme.tokens.accent else Color(0x66FFFFFF), shape)
                    .clickable(enabled = enabled) { onSelect(index) }
                    .alpha(if (enabled) 1f else 0.5f)
                    .padding(horizontal = AuroraSpacing.m, vertical = AuroraSpacing.xs),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (chosen) ZR7Theme.tokens.onAccent else ZR7Theme.tokens.textPrimary
                )
            }
        }
    }
}

/** The bottom navigation: a floating glass slab with the active destination in violet. */
@Composable
fun AuroraBottomNavigation(currentRoute: String?, onNavigate: (String) -> Unit) =
    GlassBottomBar(currentRoute, onNavigate)

/** The persistent mini player: artwork, title, artist, play, and a way into Now Playing. */
@Composable
fun AuroraMiniPlayer(viewModel: MainViewModel, onOpenNowPlaying: () -> Unit) =
    MiniPlayer(viewModel, onOpenNowPlaying)

/** A track's length as minutes and seconds. */
internal fun trackLengthLabel(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    return (totalSeconds / 60L).toString() + ":" + (totalSeconds % 60L).toString().padStart(2, '0')
}

/** Square artwork without importing the aspect-ratio helper at every call site. */
private fun Modifier.aspectRatioSquare(): Modifier = this.aspectRatio(1f)

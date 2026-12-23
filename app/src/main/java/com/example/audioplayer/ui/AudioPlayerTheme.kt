package com.example.audioplayer.ui

import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Shapes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A theme is a design language, not a colour swap.
 *
 * Everything that makes one theme look unlike another lives here: the palette, the surface
 * hierarchy, corner radii, border weight, the type scale, how artwork is drawn, and what the accent
 * is allowed to mean. Screens read these and never hard-code a look, so adding a theme means adding
 * one value here rather than editing every screen.
 */
@Immutable
data class ZR7Palette(
    val page: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textMuted: Color,
    /** The wash painted behind the page, if the theme has one. */
    val washStart: Color? = null,
    val washEnd: Color? = null
) {
    /** The end of the wash, or the accent when the theme has no wash. Never null. */
    val washEndColor: Color get() = washEnd ?: accent

    /** The start of the wash, or the page when the theme has no wash. Never null. */
    val washStartColor: Color get() = washStart ?: page
}

@Immutable
data class ZR7Shape(
    val card: Dp,
    val artwork: Dp,
    val chip: Dp,
    val border: Dp,
    val showCardBorder: Boolean
)

@Immutable
data class ZR7Type(
    val headline: TextStyle,
    val sectionLabel: TextStyle,
    val rowTitle: TextStyle,
    val rowSubtitle: TextStyle,
    val body: TextStyle
)

/** What the accent is for. A theme may use it as a highlight, only for the active row, or as a rule. */
enum class AccentRole {
    /** Accent marks artwork, controls, chips and the playing row. */
    HIGHLIGHT,

    /** Accent appears only on what is active or playing, and nowhere else. */
    ACTIVE_ONLY,

    /** Accent is a single rule or bar, never a fill. */
    RULE
}

/** How a theme groups things: filled cards, or rows separated by a rule, or hard blocks. */
enum class ContainerStyle {
    /** Filled, bordered cards on the page. */
    CARD,

    /** No cards: content sits on the page and a hairline rule separates one block from the next. */
    RULE,

    /** Chunky blocks with thick dividers and hard corners. */
    BLOCK
}

/** How a theme draws artwork a track does not have. */
enum class ArtworkStyle {
    /** Two-stop gradient derived from the track. */
    GRADIENT,

    /** A flat block in one theme colour. */
    FLAT
}

@Immutable
data class ZR7Design(
    val id: String,
    val name: String,
    val palette: ZR7Palette,
    val shape: ZR7Shape,
    val type: ZR7Type,
    val accentRole: AccentRole,
    val artworkStyle: ArtworkStyle,
    /** The hue window artwork may use, in degrees, so a track varies but never leaves the theme. */
    val artHueFrom: Float,
    val artHueTo: Float,
    /** How this theme groups things. Screens read it instead of assuming cards. */
    val containerStyle: ContainerStyle,
    /** True when cards are translucent over the wash, so they read as glass. */
    val glassCards: Boolean
)

private val ConceptType = ZR7Type(
    headline = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    sectionLabel = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp),
    rowTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    rowSubtitle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    body = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal)
)

/** Theme one, dark: the concepts, which is the state the user runs. */
val ConceptDark = ZR7Design(
    id = "concept",
    name = "Concept",
    palette = ZR7Palette(
        page = Color(0xFF0B0B10),
        card = Color(0xFF17171F),
        elevated = Color(0xFF21212C),
        border = Color(0xFF34344A),
        accent = Color(0xFFB7A0FF),
        onAccent = Color(0xFF241443),
        accentSoft = Color(0x33B7A0FF),
        textPrimary = Color(0xFFF1ECFA),
        textMuted = Color(0xFFC3BBD4),
        washStart = Color(0xFF2B1B4D),
        washEnd = Color(0xFF0E2A33)
    ),
    shape = ZR7Shape(card = 22.dp, artwork = 14.dp, chip = 999.dp, border = 1.dp, showCardBorder = true),
    type = ConceptType,
    accentRole = AccentRole.HIGHLIGHT,
    artworkStyle = ArtworkStyle.GRADIENT,
    artHueFrom = 268f,
    artHueTo = 178f,
    containerStyle = ContainerStyle.CARD,
    glassCards = true
)

/** Theme one, light: the same language on a pale wash. */
val ConceptLight = ZR7Design(
    id = "concept",
    name = "Concept",
    palette = ZR7Palette(
        page = Color(0xFFFCFAFF),
        card = Color(0xFFF6F2FC),
        elevated = Color(0xFFFFFFFF),
        border = Color(0xFFDCD3EC),
        accent = Color(0xFF6A4BB5),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0x226A4BB5),
        textPrimary = Color(0xFF1B1725),
        textMuted = Color(0xFF5A5269),
        washStart = Color(0xFFEDE4FF),
        washEnd = Color(0xFFE4F3F4)
    ),
    shape = ZR7Shape(card = 22.dp, artwork = 14.dp, chip = 999.dp, border = 1.dp, showCardBorder = true),
    type = ConceptType,
    accentRole = AccentRole.HIGHLIGHT,
    artworkStyle = ArtworkStyle.GRADIENT,
    artHueFrom = 268f,
    artHueTo = 178f,
    containerStyle = ContainerStyle.CARD,
    glassCards = true
)


private val AuroraType = ZR7Type(
    // Heavy and tight at the top, small and quiet underneath: the board's contrast between levels
    // is in the weight, not in the size alone. A light 30sp heading reads thin next to it.
    // The board steps hard: a greeting you cannot miss, quiet section labels, song titles in
    // between. One weight everywhere is what made the screens read as a list of equal things.
    headline = TextStyle(fontSize = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.0).sp),
    sectionLabel = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
    rowTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    rowSubtitle = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Normal),
    body = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal)
)

/**
 * The redesign: frosted glass over a violet aurora.
 *
 * Deep violet page, a lit wash behind it, cards that are translucent rather than filled, large
 * rounded corners and a light type scale for headings. The screens read the same tokens they always
 * did, so this is a design language and not a repaint of every screen.
 */
val AuroraDark = ZR7Design(
    id = "aurora",
    name = "Aurora",
    palette = ZR7Palette(
        // The mockup's own tokens, from Zr7Tokens: the page wash, the translucent blue-violet
        // glass, the one violet the app is built around, and navy ink at 70% for secondary text.
        page = Zr7Tokens.backgroundTop,
        card = Zr7Tokens.glassCard.copy(alpha = Zr7Tokens.glassCardAlpha),
        elevated = Color(0xB3E6E8FA),
        border = Zr7Tokens.glassBorder,
        accent = Zr7Tokens.primary,
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Zr7Tokens.primary.copy(alpha = 0.20f),
        textPrimary = Zr7Tokens.textPrimary,
        textMuted = Zr7Tokens.textSecondary,
        washStart = Zr7Tokens.buttonGradientStart,
        washEnd = Zr7Tokens.backgroundBottom
    ),
    shape = ZR7Shape(card = 20.dp, artwork = 12.dp, chip = 999.dp, border = 1.dp, showCardBorder = true),
    type = AuroraType,
    accentRole = AccentRole.HIGHLIGHT,
    artworkStyle = ArtworkStyle.GRADIENT,
    artHueFrom = 276f,
    artHueTo = 196f,
    containerStyle = ContainerStyle.CARD,
    glassCards = true
)

/**
 * Dark Neon: his second card. A near-black page, electric violet ink, and a cyan edge light, so
 * the same language reads as a night club rather than a dusk.
 */
val NeonDark = AuroraDark.copy(
    id = "neon",
    name = "Dark Neon",
    palette = ZR7Palette(
        page = Color(0xFF08060F),
        card = Color(0x1FFFFFFF),
        elevated = Color(0x33FFFFFF),
        border = Color(0x4D39E0FF),
        accent = Color(0xFFB14CFF),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0x4DB14CFF),
        textPrimary = Color(0xFFF2EEFF),
        textMuted = Color(0xFF9C93C4),
        washStart = Color(0xFF2A0B4F),
        washEnd = Color(0xFF00303F)
    ),
    shape = ZR7Shape(card = 24.dp, artwork = 16.dp, chip = 999.dp, border = 1.dp, showCardBorder = true),
    artHueFrom = 292f,
    artHueTo = 186f
)

/**
 * The same glass language at the other end of the scale, for the one dark screen.
 *
 * Now Playing puts the artwork behind everything and washes it dark, so the ink there has to be
 * light. Same shapes, same tokens, same accent: the language holds, the light changes.
 */
val AuroraNight = AuroraDark.copy(
    id = "aurora-night",
    name = "Aurora Night",
    palette = AuroraDark.palette.copy(
        page = Color(0xFF120B24),
        card = Color(0x2EFFFFFF),
        elevated = Color(0x3DFFFFFF),
        border = Color(0x40FFFFFF),
        accent = Color(0xFF7C4DFF),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0x4D7C4DFF),
        textPrimary = Color(0xFFF7F3FF),
        textMuted = Color(0xFFD3C7EE)
    )
)

/** The same language on a pale wash, for a phone set to light. */
val AuroraLight = ZR7Design(
    id = "aurora",
    name = "Aurora",
    palette = ZR7Palette(
        page = Color(0xFFF7F3FF),
        card = Color(0xCCFFFFFF),
        elevated = Color(0xFFFFFFFF),
        border = Color(0x332A1055),
        accent = Color(0xFF7C4DFF),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0x227C4DFF),
        textPrimary = Color(0xFF1B1233),
        textMuted = Color(0xFF5F5578),
        washStart = Color(0xFFE9DFFF),
        washEnd = Color(0xFFDDEBFF)
    ),
    shape = ZR7Shape(card = 28.dp, artwork = 18.dp, chip = 999.dp, border = 1.dp, showCardBorder = true),
    type = AuroraType,
    accentRole = AccentRole.HIGHLIGHT,
    artworkStyle = ArtworkStyle.GRADIENT,
    artHueFrom = 276f,
    artHueTo = 196f,
    containerStyle = ContainerStyle.CARD,
    glassCards = true
)

/**
 * Sunset: his third card. A warm cream page with an orange to pink accent, the same glass and the
 * same shapes, lit by a low sun instead of a cold one.
 */
val SunsetLight = AuroraLight.copy(
    id = "sunset",
    name = "Sunset",
    palette = ZR7Palette(
        page = Color(0xFFFFF6EE),
        card = Color(0xD9FFFFFF),
        elevated = Color(0xFFFFFFFF),
        border = Color(0x33A0431C),
        accent = Color(0xFFF2683C),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0x26F2683C),
        textPrimary = Color(0xFF2A160E),
        textMuted = Color(0xFF6F5346),
        washStart = Color(0xFFFFE0C9),
        washEnd = Color(0xFFFFC9D6)
    ),
    artHueFrom = 24f,
    artHueTo = 336f
)

private val LocalZR7Design = staticCompositionLocalOf { ConceptDark }

/** The active design language, as the current screen sees it. */
object ZR7Theme {
    val design: ZR7Design
        @Composable get() = LocalZR7Design.current

    /** The palette, kept as its own name because that is what most screens need. */
    val tokens: ZR7Palette
        @Composable get() = LocalZR7Design.current.palette

    val shape: ZR7Shape
        @Composable get() = LocalZR7Design.current.shape

    val type: ZR7Type
        @Composable get() = LocalZR7Design.current.type

    val isDark: Boolean
        @Composable get() = LocalZR7Design.current.palette.page == ConceptDark.palette.page
}

private fun colorSchemeFor(design: ZR7Design) = darkColorScheme(
    primary = when {
        // Text links on the dark screen: a deep violet link on a deep violet page is unreadable, so
        // the ink goes lighter while filled controls keep the brand violet underneath.
        design.palette.textPrimary.luminance() > 0.5f -> Color(0xFFB9A0FF)
        design.accentRole != AccentRole.HIGHLIGHT -> design.palette.textPrimary
        else -> design.palette.accent
    },
    onPrimary = if (design.accentRole != AccentRole.HIGHLIGHT) design.palette.page else design.palette.onAccent,

    secondary = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.textPrimary else design.palette.washEnd ?: design.palette.accent,
    // A chosen chip is the accent with its own ink on top, which is what the board shows. The old
    // luminance rule turned every chosen chip grey on a dark page.
    secondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK || design.glassCards) design.palette.accent else if (design.palette.page.luminance() < 0.4f) Color(0xFF4A4458) else Color(0xFFE8DEF8),
    onSecondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK || design.glassCards) design.palette.onAccent else if (design.palette.page.luminance() < 0.4f) Color(0xFFE8DEF8) else Color(0xFF1D192B),
    background = design.palette.page,
    onBackground = design.palette.textPrimary,
    // Material's own surfaces - menus, dialogs, sheets - must be opaque: the design's card token is
    // translucent on purpose, and an open menu inheriting it let the screen show through its items.
    // Screens read the design tokens directly, so this reaches overlays only.
    surface = design.palette.card.compositeOver(design.palette.page),
    onSurface = design.palette.textPrimary,
    surfaceVariant = design.palette.elevated,
    onSurfaceVariant = design.palette.textMuted,
    outline = design.palette.border,
    outlineVariant = design.palette.border
)

private fun lightColorSchemeFor(design: ZR7Design) = lightColorScheme(
    primary = if (design.accentRole != AccentRole.HIGHLIGHT) design.palette.textPrimary else design.palette.accent,
    onPrimary = if (design.accentRole != AccentRole.HIGHLIGHT) design.palette.page else design.palette.onAccent,

    secondary = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.textPrimary else design.palette.washEnd ?: design.palette.accent,
    // A chosen chip is the accent with its own ink on top, which is what the board shows. The old
    // luminance rule turned every chosen chip grey on a dark page.
    secondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK || design.glassCards) design.palette.accent else if (design.palette.page.luminance() < 0.4f) Color(0xFF4A4458) else Color(0xFFE8DEF8),
    onSecondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK || design.glassCards) design.palette.onAccent else if (design.palette.page.luminance() < 0.4f) Color(0xFFE8DEF8) else Color(0xFF1D192B),
    background = design.palette.page,
    onBackground = design.palette.textPrimary,
    // Material's own surfaces - menus, dialogs, sheets - must be opaque: the design's card token is
    // translucent on purpose, and an open menu inheriting it let the screen show through its items.
    // Screens read the design tokens directly, so this reaches overlays only.
    surface = design.palette.card.compositeOver(design.palette.page),
    onSurface = design.palette.textPrimary,
    surfaceVariant = design.palette.elevated,
    onSurfaceVariant = design.palette.textMuted,
    outline = design.palette.border,
    outlineVariant = design.palette.border
)

/**
 * The app's theme.
 *
 * The dynamic colour schemes are gone on purpose: they took the accent from the wallpaper, which is
 * why the app kept its old blue while the design called for violet.
 */
@Composable
fun AudioPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    designId: String = "concept",
    // His own settings, applied here once so every screen follows: a scale on the app's text and
    // an accent that replaces the measured one without touching the page or the ink.
    fontScale: Float = 1f,
    accentColor: Color? = null,
    // His two display switches, applied once here so every screen follows them.
    roundedCorners: Boolean = true,
    blurEffect: Boolean = true,
    content: @Composable () -> Unit
) {
    val baseDesign = designFor(designId, darkTheme)
    // Square corners mean square everywhere: the design's radii go to zero rather than each
    // screen deciding for itself.
    val shaped = if (roundedCorners) baseDesign else baseDesign.copy(
        shape = baseDesign.shape.copy(card = 0.dp, artwork = 0.dp, chip = 0.dp)
    )
    val design0 = if (blurEffect) shaped else shaped.copy(
        palette = shaped.palette.copy(
            // Solid, not frosted: the card is the elevated surface laid flat on the page, so a
            // phone that cannot blur still gets an opaque card rather than a see-through one.
            card = shaped.palette.elevated.compositeOver(shaped.palette.page),
            elevated = shaped.palette.elevated.compositeOver(shaped.palette.page)
        ),
        glassCards = false
    )
    val design = if (accentColor != null) {
        design0.copy(
            palette = design0.palette.copy(
                accent = accentColor,
                accentSoft = accentColor.copy(alpha = 0.25f)
            )
        )
    } else design0
    val baseDensity = LocalDensity.current
    val colorScheme = if (darkTheme) colorSchemeFor(design) else lightColorSchemeFor(design)
    // Text that sets no colour of its own has to get one from the design. Without this it falls
    // back to black, which is how a light title ended up near-black on a dark wash.
    CompositionLocalProvider(
        LocalZR7Design provides design,
        LocalContentColor provides design.palette.textPrimary,
        // The scale rides on the density, so text set in sp anywhere in the app follows it,
        // including the Material components that never read the design's own type scale.
        LocalDensity provides Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * fontScale
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography(),
            shapes = if (design.containerStyle != ContainerStyle.CARD) {
                val corners = RoundedCornerShape(design.shape.card)
                Shapes(extraSmall = corners, small = corners, medium = corners, large = corners, extraLarge = corners)
            } else Shapes(),
            content = content
        )
    }
}

/**
 * Puts one screen in the dark half of the glass language.
 *
 * Everything else in the app is light glass with dark ink. Now Playing is the exception the board
 * makes: artwork large, a dark wash over it, light ink and the transport on top of the dark.
 */
@Composable
fun DarkGlassTheme(content: @Composable () -> Unit) {
    val design = AuroraNight
    CompositionLocalProvider(
        LocalZR7Design provides design,
        LocalContentColor provides design.palette.textPrimary
    ) {
        MaterialTheme(
            colorScheme = colorSchemeFor(design),
            typography = Typography(),
            content = content
        )
    }
}

/** Resolves a stored theme choice to the design language for the current light or dark state. */
fun designFor(designId: String, darkTheme: Boolean): ZR7Design {
    // His three themes. Aurora follows the phone's light and dark; Dark Neon and Sunset are fixed
    // palettes of their own, because a neon page lit as cream would not be the theme he drew.
    // Anything else - including an install still holding "editorial" from an earlier build - lands
    // on Aurora rather than on a design that no longer exists.
    return when (designId) {
        "neon" -> NeonDark
        "sunset" -> SunsetLight
        else -> if (darkTheme) AuroraDark else AuroraLight
    }
}

/**
 * The two-stop gradient the concepts use for artwork, derived from the track itself.
 *
 * The seed is the track's own identity, so the same track gets the same gradient on every launch
 * and on every screen. It is not a stand-in for real artwork: it is what the app shows when a
 * track has none.
 */
/** The artwork colours a theme wants for a track: a gradient in its own hue window, or a flat block. */
fun artworkColors(seed: String, design: ZR7Design): List<Color> = when (design.artworkStyle) {
    ArtworkStyle.GRADIENT -> trackGradient(
        seed = seed,
        dark = design.palette.page.luminance() < 0.4f,
        hueFrom = design.artHueFrom,
        hueTo = design.artHueTo
    )
    ArtworkStyle.FLAT -> listOf(design.palette.elevated, design.palette.elevated)
}

fun trackGradient(seed: String, dark: Boolean): List<Color> = trackGradient(seed, dark, 268f, 178f)

fun trackGradient(seed: String, dark: Boolean, hueFrom: Float, hueTo: Float): List<Color> {
    // FNV-1a: neighbouring track ids land far apart, so a list does not come out one flat colour.
    var hash = -2128831035
    for (character in seed) {
        hash = hash xor character.code
        hash *= 16777619
    }
    val span = hueTo - hueFrom
    val offset = ((hash.toLong() and 0xFFFFFFFFL) % 1000L) / 1000f
    val hue = hueFrom + span * offset
    val hue2 = hue + (if (span >= 0f) 14f else -14f)
    // Light pages need a stronger tile than they used to: at 0.54/0.60 the placeholder came out a
    // faint lilac on a lilac page and vanished at 44dp. Same hues, same seeding, more colour.
    val saturation = if (dark) 0.52f else 0.70f
    val lightness = if (dark) 0.33f else 0.55f
    val lightness2 = if (dark) 0.19f else 0.40f
    return listOf(
        Color.hsl(hue, saturation, lightness),
        Color.hsl(hue2, saturation * 0.9f, lightness2)
    )
}




@Composable
internal fun editorialRadius(existing: Dp, artwork: Boolean = false): Dp =
    if (ZR7Theme.design.containerStyle != ContainerStyle.CARD) {
        if (artwork) ZR7Theme.shape.artwork else ZR7Theme.shape.card
    } else existing

@Composable
internal fun Modifier.editorialRule(): Modifier {
    val style = ZR7Theme.design.containerStyle
    if (style == ContainerStyle.CARD) return this
    val ink = ZR7Theme.tokens.border
    if (style == ContainerStyle.BLOCK) return this.border(ZR7Theme.shape.border, ink)
    return drawBehind {
        val y = size.height - 0.5f
        drawLine(ink, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
    }
}

@Composable
internal fun DesignGroup(
    modifier: Modifier = Modifier,
    containerColor: Color = ZR7Theme.tokens.card,
    border: BorderStroke? = null,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    if (ZR7Theme.design.containerStyle == ContainerStyle.RULE) {
        Column(modifier.editorialRule().padding(vertical = 18.dp), content = content)
    } else if (ZR7Theme.design.containerStyle == ContainerStyle.BLOCK) {
        Column(modifier.background(ZR7Theme.tokens.elevated).editorialRule().padding(14.dp), content = content)
    } else {
        // Drawn from the design's own tokens instead of a Material card. A Material card picks its
        // own tint and its own ink, which is how a pale card ended up carrying pale text on the
        // dark screen.
        Box(
            modifier
                .clip(shape)
                .background(containerColor, shape)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
        ) {
            CompositionLocalProvider(LocalContentColor provides ZR7Theme.tokens.textPrimary) {
                Column(Modifier.padding(16.dp), content = content)
            }
        }
    }
}

@Composable
internal fun ArtworkPlaceholder(
    seed: String,
    modifier: Modifier = Modifier,
    conceptBrush: Brush? = null,
    content: @Composable () -> Unit
) {
    val design = ZR7Theme.design
    val flat = design.artworkStyle == ArtworkStyle.FLAT
    Box(
        modifier = modifier.then(
            if (flat) Modifier.background(
                if (design.accentRole == AccentRole.RULE) design.palette.accent.copy(alpha = 0.12f).compositeOver(design.palette.elevated)
                else design.palette.elevated
            )
            else Modifier.background(
                conceptBrush ?: Brush.linearGradient(
                    // The accent is mixed in so a tile with no cover reads as part of this theme
                    // rather than as a wash: one change here reaches every screen that has one.
                    artworkColors(seed, design).map {
                        androidx.compose.ui.graphics.lerp(it, design.palette.accent, 0.22f)
                    }
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        if (flat && design.accentRole == AccentRole.RULE) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(4.dp)
            .background(design.palette.accent))
        content()
    }
}

@Composable
internal fun panelHeading(title: String): String =
    if (ZR7Theme.design.containerStyle == ContainerStyle.BLOCK) title.uppercase(java.util.Locale.ROOT) else title

@Composable
internal fun controlTint(active: Boolean = false): Color =
    if (ZR7Theme.design.accentRole == AccentRole.ACTIVE_ONLY && !active) ZR7Theme.tokens.textPrimary
    else ZR7Theme.tokens.accent

@Composable
internal fun Modifier.instrumentFrame(): Modifier =
    if (ZR7Theme.design.containerStyle == ContainerStyle.BLOCK) border(ZR7Theme.shape.border, ZR7Theme.tokens.border)
    else this

@Composable
internal fun Modifier.playingMark(alpha: Float): Modifier {
    if (alpha <= 0f || ZR7Theme.design.accentRole != AccentRole.ACTIVE_ONLY) return this
    val accent = ZR7Theme.tokens.accent
    val drawn = alpha.coerceIn(0f, 1f)
    return drawBehind {
        drawLine(
            accent.copy(alpha = accent.alpha * drawn),
            Offset(3.dp.toPx(), 0f),
            Offset(3.dp.toPx(), size.height),
            strokeWidth = 4.dp.toPx()
        )
    }
}

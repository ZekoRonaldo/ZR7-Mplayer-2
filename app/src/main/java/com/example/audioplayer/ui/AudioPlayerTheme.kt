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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.isSystemInDarkTheme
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


private val EditorialType = ZR7Type(
    headline = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.8).sp),
    sectionLabel = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.2.sp),
    rowTitle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.1).sp),
    rowSubtitle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.3.sp),
    body = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal)
)

/** Theme two, light: paper, rules instead of cards, serif hierarchy, one brick accent mark. */
val EditorialLight = ZR7Design(
    id = "editorial",
    name = "Editorial",
    palette = ZR7Palette(
        page = Color(0xFFFAF6EE),
        card = Color(0xFFFAF6EE),
        elevated = Color(0xFFFFFDF8),
        border = Color(0xFFCFC6B4),
        accent = Color(0xFF9B3B2E),
        onAccent = Color(0xFFFFFDF8),
        accentSoft = Color(0x149B3B2E),
        textPrimary = Color(0xFF17140F),
        textMuted = Color(0xFF5B5347)
    ),
    shape = ZR7Shape(card = 4.dp, artwork = 2.dp, chip = 4.dp, border = 1.dp, showCardBorder = false),
    type = EditorialType,
    accentRole = AccentRole.RULE,
    artworkStyle = ArtworkStyle.FLAT,
    artHueFrom = 12f,
    artHueTo = 34f,
    containerStyle = ContainerStyle.RULE,
    glassCards = false
)

/** Theme two, dark: the same page after dark, still ruled rather than boxed. */
val EditorialDark = ZR7Design(
    id = "editorial",
    name = "Editorial",
    palette = ZR7Palette(
        page = Color(0xFF14120F),
        card = Color(0xFF14120F),
        elevated = Color(0xFF1E1A15),
        border = Color(0xFF3B352C),
        accent = Color(0xFFE0715C),
        onAccent = Color(0xFF14120F),
        accentSoft = Color(0x1FE0715C),
        textPrimary = Color(0xFFF6F0E5),
        textMuted = Color(0xFFB5AA97)
    ),
    shape = ZR7Shape(card = 4.dp, artwork = 2.dp, chip = 4.dp, border = 1.dp, showCardBorder = false),
    type = EditorialType,
    accentRole = AccentRole.RULE,
    artworkStyle = ArtworkStyle.FLAT,
    artHueFrom = 12f,
    artHueTo = 34f,
    containerStyle = ContainerStyle.RULE,
    glassCards = false
)

private val InstrumentType = ZR7Type(
    headline = TextStyle(fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp,
        textGeometricTransform = TextGeometricTransform(scaleX = 0.80f)),
    sectionLabel = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp,
        textGeometricTransform = TextGeometricTransform(scaleX = 0.83f)),
    rowTitle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    rowSubtitle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    body = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
)

private fun instrumentDesign(dark: Boolean): ZR7Design {
    val page = if (dark) Color.Black else Color.White
    val ink = if (dark) Color.White else Color.Black
    return ZR7Design(
        id = "instrument", name = "Instrument",
        palette = ZR7Palette(
            page = page, card = page,
            elevated = if (dark) Color(0xFF1B1B1B) else Color(0xFFE5E5E5),
            border = ink,
            accent = if (dark) Color(0xFFFF632D) else Color(0xFFB83100),
            onAccent = if (dark) Color.Black else Color.White,
            accentSoft = if (dark) Color(0xFF1B1B1B) else Color(0xFFE5E5E5),
            textPrimary = ink,
            textMuted = if (dark) Color(0xFFC7C7C7) else Color(0xFF474747)
        ),
        shape = ZR7Shape(card = 0.dp, artwork = 0.dp, chip = 0.dp, border = 2.dp, showCardBorder = true),
        type = InstrumentType, accentRole = AccentRole.ACTIVE_ONLY, artworkStyle = ArtworkStyle.FLAT,
        artHueFrom = 0f, artHueTo = 0f, containerStyle = ContainerStyle.BLOCK, glassCards = false
    )
}

private val InstrumentDark = instrumentDesign(true)
private val InstrumentLight = instrumentDesign(false)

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
    primary = if (design.accentRole != AccentRole.HIGHLIGHT) design.palette.textPrimary else design.palette.accent,
    onPrimary = if (design.accentRole != AccentRole.HIGHLIGHT) design.palette.page else design.palette.onAccent,

    secondary = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.textPrimary else design.palette.washEnd ?: design.palette.accent,
    secondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.accent else if (design.palette.page.luminance() < 0.4f) Color(0xFF4A4458) else Color(0xFFE8DEF8),
    onSecondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.onAccent else if (design.palette.page.luminance() < 0.4f) Color(0xFFE8DEF8) else Color(0xFF1D192B),
    background = design.palette.page,
    onBackground = design.palette.textPrimary,
    surface = design.palette.card,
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
    secondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.accent else if (design.palette.page.luminance() < 0.4f) Color(0xFF4A4458) else Color(0xFFE8DEF8),
    onSecondaryContainer = if (design.containerStyle == ContainerStyle.BLOCK) design.palette.onAccent else if (design.palette.page.luminance() < 0.4f) Color(0xFFE8DEF8) else Color(0xFF1D192B),
    background = design.palette.page,
    onBackground = design.palette.textPrimary,
    surface = design.palette.card,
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
    content: @Composable () -> Unit
) {
    val design = designFor(designId, darkTheme)
    val colorScheme = if (darkTheme) colorSchemeFor(design) else lightColorSchemeFor(design)
    CompositionLocalProvider(LocalZR7Design provides design) {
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

/** Resolves a stored theme choice to the design language for the current light or dark state. */
fun designFor(designId: String, darkTheme: Boolean): ZR7Design = when (designId) {
    "instrument" -> if (darkTheme) InstrumentDark else InstrumentLight
    "editorial" -> if (darkTheme) EditorialDark else EditorialLight
    else -> if (darkTheme) ConceptDark else ConceptLight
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
    val saturation = if (dark) 0.44f else 0.54f
    val lightness = if (dark) 0.33f else 0.60f
    val lightness2 = if (dark) 0.19f else 0.46f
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
        Card(modifier = modifier, shape = shape, border = border,
            colors = CardDefaults.cardColors(containerColor = containerColor)) {
            Column(Modifier.padding(16.dp), content = content)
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
            else Modifier.background(conceptBrush ?: Brush.linearGradient(artworkColors(seed, design)))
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
internal fun Modifier.playingMark(active: Boolean): Modifier {
    if (!active || ZR7Theme.design.accentRole != AccentRole.ACTIVE_ONLY) return this
    val accent = ZR7Theme.tokens.accent
    return drawBehind {
        drawLine(accent, Offset(3.dp.toPx(), 0f), Offset(3.dp.toPx(), size.height), strokeWidth = 4.dp.toPx())
    }
}

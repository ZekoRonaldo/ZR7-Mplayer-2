package com.example.audioplayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The app's colour set, in one place.
 *
 * Every screen reads these through [ZR7Theme.tokens] instead of hard-coding a colour, so the
 * palette is a decision made here rather than a hundred small ones spread across the screens.
 */
@Immutable
data class ZR7Tokens(
    /** The page behind everything. */
    val page: Color,
    /** A card sitting on the page. Must be visibly lighter than [page] in dark mode. */
    val card: Color,
    /** A card on top of a card: the equaliser curve panel, the now playing controls. */
    val elevated: Color,
    /** The hairline that separates a card from the page where a shadow would not show. */
    val border: Color,
    /** The violet accent from the concepts. */
    val accent: Color,
    /** Text and glyphs drawn on [accent]. */
    val onAccent: Color,
    /** The accent at low strength, for chips, tiles and the playing row. */
    val accentSoft: Color,
    /** Body text. */
    val textPrimary: Color,
    /** Supporting text: artist lines, labels, counts. Checked for contrast, not just present. */
    val textMuted: Color
)

private val DarkTokens = ZR7Tokens(
    page = Color(0xFF0B0B10),
    card = Color(0xFF17171F),
    elevated = Color(0xFF21212C),
    border = Color(0xFF2E2E3C),
    accent = Color(0xFFB7A0FF),
    onAccent = Color(0xFF241443),
    accentSoft = Color(0x2EB7A0FF),
    textPrimary = Color(0xFFF1ECFA),
    textMuted = Color(0xFFBDB6CC)
)

private val LightTokens = ZR7Tokens(
    page = Color(0xFFFCFAFF),
    card = Color(0xFFF4F0FA),
    elevated = Color(0xFFFFFFFF),
    border = Color(0xFFDED7EC),
    accent = Color(0xFF6A4BB5),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1F6A4BB5),
    textPrimary = Color(0xFF1B1725),
    textMuted = Color(0xFF5C556B)
)

private val LocalZR7Tokens = staticCompositionLocalOf { DarkTokens }

/** The app's colour set, as the current screen sees it. */
object ZR7Theme {
    val tokens: ZR7Tokens
        @Composable get() = LocalZR7Tokens.current

    /** True when the dark set is in use, for the few places that need to know. */
    val isDark: Boolean
        @Composable get() = LocalZR7Tokens.current.page == DarkTokens.page
}

private val DarkColorScheme = darkColorScheme(
    primary = DarkTokens.accent,
    onPrimary = DarkTokens.onAccent,
    secondary = Color(0xFF80CBC4),
    background = DarkTokens.page,
    onBackground = DarkTokens.textPrimary,
    surface = DarkTokens.card,
    onSurface = DarkTokens.textPrimary,
    surfaceVariant = DarkTokens.elevated,
    onSurfaceVariant = DarkTokens.textMuted,
    outline = DarkTokens.border,
    outlineVariant = DarkTokens.border
)

private val LightColorScheme = lightColorScheme(
    primary = LightTokens.accent,
    onPrimary = LightTokens.onAccent,
    secondary = Color(0xFF006B63),
    background = LightTokens.page,
    onBackground = LightTokens.textPrimary,
    surface = LightTokens.card,
    onSurface = LightTokens.textPrimary,
    surfaceVariant = LightTokens.elevated,
    onSurfaceVariant = LightTokens.textMuted,
    outline = LightTokens.border,
    outlineVariant = LightTokens.border
)

/**
 * The app's theme.
 *
 * The dynamic colour schemes are gone on purpose: they took the accent from the wallpaper, which is
 * why the app kept its old blue while the design called for violet. The palette is the app's own
 * now, in both themes.
 */
@Composable
fun AudioPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkTokens else LightTokens
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalZR7Tokens provides tokens) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

/**
 * The two-stop gradient the concepts use for artwork, derived from the track itself.
 *
 * The seed is the track's own identity, so the same track gets the same gradient on every launch
 * and on every screen. It is not a placeholder for real artwork: it is what the app shows when a
 * track has none.
 */
fun trackGradient(seed: String, dark: Boolean): List<Color> {
    val hash = seed.fold(7L) { acc, c -> acc * 31L + c.code }
    val hue = ((hash % 360L) + 360L) % 360L
    val hue2 = (hue + 34L) % 360L
    val saturation = if (dark) 0.42f else 0.58f
    val lightness = if (dark) 0.34f else 0.62f
    val lightness2 = if (dark) 0.18f else 0.44f
    return listOf(
        Color.hsl(hue.toFloat(), saturation, lightness),
        Color.hsl(hue2.toFloat(), saturation * 0.9f, lightness2)
    )
}

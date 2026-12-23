package com.example.audioplayer.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The design tokens, taken from the reference mockup rather than from the app's earlier palette.
 *
 * Every value here is either printed in the mockup's own token table or measured off the crops at
 * the mockup's scale (one mockup pixel is 1.68 dp: a 214 px wide screen is 360 dp). Screens should
 * read these and stop carrying colours of their own; anything a screen still hardcodes is a bug.
 *
 * This file is the only place a colour, radius or type size is allowed to be written down. The next
 * stage maps ZR7Theme onto it, then the shared components, then the screens.
 */
internal object Zr7Tokens {
    /** Mockup pixels to dp: the mockup draws a 214 px screen as 360 dp. */
    const val PX_TO_DP = 1.68f

    fun mockupPx(px: Float): Dp = (px * PX_TO_DP).dp

    /** The page: a vertical wash, with soft pink and blue glows drawn over it. */
    val backgroundTop = Color(0xFFE4E0F0)
    val backgroundBottom = Color(0xFFCED1FD)

    /** A glass card: translucent blue-violet, a 1dp white border at 60%, a soft blue-violet shadow. */
    val glassCard = Color(0xFFCBD2F3)
    val glassCardAlpha = 0.62f
    val glassBorder = Color(0x99FFFFFF)
    val glassShadow = Color(0x335838FD)

    /** The one violet the app is built around. */
    val primary = Color(0xFF5838FD)
    val chipSelected = Color(0xFF4758FE)

    /** A primary button is a gradient, never a flat fill. */
    val buttonGradientStart = Color(0xFF807BFC)
    val buttonGradientEnd = Color(0xFF8C71FC)

    /** New playlist gets its own lighter blue. */
    val newPlaylist = Color(0xFF829BFD)

    /** The seek bar's accent is a warmer violet than the buttons. */
    val seekAccent = Color(0xFFA94FF6)

    /** Now Playing and the other dark surfaces fade between these two. */
    val playerTop = Color(0xFF171A34)
    val playerBottom = Color(0xFF1D2D70)

    /** The mini player is its own indigo, deliberately darker than a card. */
    val miniPlayer = Color(0xFF4D5793)

    /** The Library banner is the darkest surface in the app. */
    val libraryBanner = Color(0xFF202D60)

    /** Folders get the one warm accent in the palette. */
    val folderIcon = Color(0xFFFEC14A)

    /** The accent swatches the Appearance screen offers. */
    val swatchBlue = Color(0xFF267FFE)
    val swatchViolet = primary
    val swatchPink = Color(0xFFF83281)
    val swatchOrange = Color(0xFFFC9922)
    val swatchGreen = Color(0xFF57B766)

    /** Ink: navy on light, white on dark. Secondary is the same ink at about 70%. */
    val textPrimary = Color(0xFF15173A)
    val textSecondary = textPrimary.copy(alpha = 0.70f)
    val textOnDark = Color.White
    val textOnDarkSecondary = Color.White.copy(alpha = 0.72f)

    /** Radii, as the mockup draws them. */
    val cardShape = RoundedCornerShape(20.dp)
    val panelShape = RoundedCornerShape(28.dp)
    val artworkShape = RoundedCornerShape(12.dp)
    val pillShape = RoundedCornerShape(50)

    /** Spacing. Side padding is 20dp on every screen; cards sit 8-10dp apart. */
    val screenPadding = 20.dp
    val cardGap = 8.dp
    val cardGapWide = 10.dp
    val borderWidth = 1.dp

    /**
     * Type sizes in sp. The mockup's font is unidentified; Inter is the closest match and is what
     * the app will bundle.
     */
    val titleSize = 22
    val sectionSize = 18
    val rowTitleSize = 17
    val secondarySize = 14
    val navLabelSize = 12
    val lyricsLineSize = 24
}

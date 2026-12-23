package com.example.audioplayer.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The app's own icon set.
 *
 * Material's default set reads generic beside the board, so these are drawn here instead, on one
 * grid with one rule: a 24dp canvas, a 16dp live area, a 1.8dp stroke, round caps and round joins,
 * and the same corner language everywhere. A person, a disc and a folder are built from the same
 * strokes so they look like they came from one hand. Filled variants exist where the board fills a
 * shape: play, pause, the active heart, the skip marks.
 *
 * They are vectors, not bitmaps: every path is on the 24dp grid, so they stay sharp at any density
 * and take their colour from the tint they are given.
 */
object Zr7Icons {

    private const val STROKE = 1.8f

    private fun vector(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = "zr7_" + name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(build).build()

    /** An outlined shape: the stroke rule the whole set is drawn on. */
    private fun ImageVector.Builder.stroked(build: PathBuilder.() -> Unit) = path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = STROKE,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = build
    )

    /** A solid shape, for the marks the board fills in. */
    private fun ImageVector.Builder.filled(build: PathBuilder.() -> Unit) = path(
        fill = SolidColor(Color.Black),
        strokeLineWidth = 0f,
        pathBuilder = build
    )

    /** The same circle wound the other way, so a filled shape can leave a hole in it. */
    private fun PathBuilder.circleReverse(cx: Float, cy: Float, r: Float) {
        val k = r * 0.5523f
        moveTo(cx, cy - r)
        curveTo(cx - k, cy - r, cx - r, cy - k, cx - r, cy)
        curveTo(cx - r, cy + k, cx - k, cy + r, cx, cy + r)
        curveTo(cx + k, cy + r, cx + r, cy + k, cx + r, cy)
        curveTo(cx + r, cy - k, cx + k, cy - r, cx, cy - r)
        close()
    }

    /** A circle drawn from four cubic segments: the vector path builder has no oval of its own. */
    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = r * 0.5523f
        moveTo(cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        close()
    }

    private fun PathBuilder.dot(x: Float, y: Float, r: Float = 1.6f) = circle(x, y, r)

    // ---- library and browsing ----

    /** A disc with its centre: albums. */
    val Album: ImageVector = vector("album") {
        stroked { circle(12f, 12f, 8f) }
        filled { circle(12f, 12f, 2f) }
    }

    /** Three shelves and a note: playlists. */
    val PlaylistPlay: ImageVector = vector("playlist") {
        stroked {
            moveTo(4f, 7f); lineTo(15f, 7f)
            moveTo(4f, 12f); lineTo(15f, 12f)
            moveTo(4f, 17f); lineTo(10f, 17f)
        }
        stroked { circle(16.5f, 17f, 2.6f) }
        stroked { moveTo(19.1f, 17f); lineTo(19.1f, 8.4f); lineTo(21f, 8.4f) }
    }

    /** Spines on a shelf: the library. */
    val LibraryMusic: ImageVector = vector("library") {
        stroked {
            moveTo(5f, 4.5f); lineTo(5f, 19.5f)
            moveTo(9.5f, 4.5f); lineTo(9.5f, 19.5f)
        }
        stroked { moveTo(14f, 5.5f); lineTo(18.4f, 4.6f); lineTo(19.6f, 18.4f); lineTo(15.2f, 19.3f); close() }
    }

    /** A folder with the same corner language as the rest. */
    val Folder: ImageVector = vector("folder") {
        stroked {
            moveTo(4f, 8f)
            lineTo(4f, 6.6f)
            quadTo(4f, 5.2f, 5.4f, 5.2f)
            lineTo(9.2f, 5.2f)
            lineTo(11f, 7.6f)
            lineTo(18.6f, 7.6f)
            quadTo(20f, 7.6f, 20f, 9f)
            lineTo(20f, 17.4f)
            quadTo(20f, 18.8f, 18.6f, 18.8f)
            lineTo(5.4f, 18.8f)
            quadTo(4f, 18.8f, 4f, 17.4f)
            close()
        }
    }

    /** A list with a play mark: the queue. */
    val QueueMusic: ImageVector = vector("queue") {
        stroked {
            moveTo(4f, 7f); lineTo(14f, 7f)
            moveTo(4f, 12f); lineTo(14f, 12f)
            moveTo(4f, 17f); lineTo(11f, 17f)
        }
        filled {
            moveTo(16.4f, 13.2f); lineTo(21f, 16f); lineTo(16.4f, 18.8f); close()
        }
    }

    /** Three faders: the equaliser. */
    val Equalizer: ImageVector = vector("equalizer") {
        stroked {
            moveTo(7f, 4.5f); lineTo(7f, 19.5f)
            moveTo(12f, 4.5f); lineTo(12f, 19.5f)
            moveTo(17f, 4.5f); lineTo(17f, 19.5f)
        }
        filled {
            circle(7f, 9f, 2.1f)
            circle(12f, 15f, 2.1f)
            circle(17f, 7f, 2.1f)
        }
    }

    // ---- transport ----

    val PlayArrow: ImageVector = vector("play") {
        filled {
            moveTo(8.2f, 5.4f)
            lineTo(19f, 12f)
            lineTo(8.2f, 18.6f)
            close()
        }
    }

    val Pause: ImageVector = vector("pause") {
        filled {
            moveTo(8.4f, 5.4f); lineTo(11f, 5.4f); lineTo(11f, 18.6f); lineTo(8.4f, 18.6f); close()
            moveTo(13f, 5.4f); lineTo(15.6f, 5.4f); lineTo(15.6f, 18.6f); lineTo(13f, 18.6f); close()
        }
    }

    val SkipNext: ImageVector = vector("skip_next") {
        filled { moveTo(6.4f, 5.6f); lineTo(15f, 12f); lineTo(6.4f, 18.4f); close() }
        stroked { moveTo(18.2f, 5.4f); lineTo(18.2f, 18.6f) }
    }

    val SkipPrevious: ImageVector = vector("skip_previous") {
        filled { moveTo(17.6f, 5.6f); lineTo(9f, 12f); lineTo(17.6f, 18.4f); close() }
        stroked { moveTo(5.8f, 5.4f); lineTo(5.8f, 18.6f) }
    }

    val Shuffle: ImageVector = vector("shuffle") {
        stroked {
            moveTo(4f, 7.5f); lineTo(7.4f, 7.5f); curveTo(10.6f, 7.5f, 13.4f, 16.5f, 16.6f, 16.5f); lineTo(19.6f, 16.5f)
            moveTo(4f, 16.5f); lineTo(7.4f, 16.5f); curveTo(8.9f, 16.5f, 10.2f, 14.6f, 11.4f, 12.6f)
            moveTo(12.6f, 10.4f); curveTo(13.6f, 8.6f, 14.9f, 7.5f, 16.6f, 7.5f); lineTo(19.6f, 7.5f)
        }
        stroked { moveTo(17.2f, 5.2f); lineTo(19.8f, 7.5f); lineTo(17.2f, 9.8f) }
        stroked { moveTo(17.2f, 14.2f); lineTo(19.8f, 16.5f); lineTo(17.2f, 18.8f) }
    }

    val Repeat: ImageVector = vector("repeat") {
        stroked {
            moveTo(7f, 8.2f); lineTo(15.6f, 8.2f); quadTo(18.4f, 8.2f, 18.4f, 11f); lineTo(18.4f, 12.4f)
            moveTo(17f, 15.8f); lineTo(8.4f, 15.8f); quadTo(5.6f, 15.8f, 5.6f, 13f); lineTo(5.6f, 11.6f)
        }
        stroked { moveTo(16.4f, 6.6f); lineTo(18.4f, 8.2f); lineTo(16.4f, 9.8f) }
        stroked { moveTo(7.6f, 14.2f); lineTo(5.6f, 15.8f); lineTo(7.6f, 17.4f) }
    }

    val RepeatOne: ImageVector = vector("repeat_one") {
        stroked {
            moveTo(7f, 8.2f); lineTo(15.6f, 8.2f); quadTo(18.4f, 8.2f, 18.4f, 11f); lineTo(18.4f, 12.4f)
            moveTo(17f, 15.8f); lineTo(8.4f, 15.8f); quadTo(5.6f, 15.8f, 5.6f, 13f); lineTo(5.6f, 11.6f)
        }
        stroked { moveTo(16.4f, 6.6f); lineTo(18.4f, 8.2f); lineTo(16.4f, 9.8f) }
        stroked { moveTo(7.6f, 14.2f); lineTo(5.6f, 15.8f); lineTo(7.6f, 17.4f) }
        stroked { moveTo(11.6f, 10.8f); lineTo(12.8f, 10.8f); lineTo(12.8f, 14.2f) }
    }

    // ---- marks ----

    val Favorite: ImageVector = vector("heart_filled") {
        filled { heartPath() }
    }

    val FavoriteBorder: ImageVector = vector("heart") {
        stroked { heartPath() }
    }

    private fun PathBuilder.heartPath() {
        moveTo(12f, 19.2f)
        curveTo(12f, 19.2f, 3.8f, 14.4f, 3.8f, 9.2f)
        curveTo(3.8f, 6.4f, 6f, 4.4f, 8.4f, 4.4f)
        curveTo(10.1f, 4.4f, 11.3f, 5.4f, 12f, 6.6f)
        curveTo(12.7f, 5.4f, 13.9f, 4.4f, 15.6f, 4.4f)
        curveTo(18f, 4.4f, 20.2f, 6.4f, 20.2f, 9.2f)
        curveTo(20.2f, 14.4f, 12f, 19.2f, 12f, 19.2f)
        close()
    }

    val Check: ImageVector = vector("check") {
        stroked { moveTo(5f, 12.6f); lineTo(9.8f, 17.4f); lineTo(19f, 6.8f) }
    }

    val CheckCircle: ImageVector = vector("check_circle") {
        stroked { circle(12f, 12f, 8f) }
        stroked { moveTo(8.2f, 12.2f); lineTo(11f, 15f); lineTo(15.8f, 9.4f) }
    }

    val RadioButtonUnchecked: ImageVector = vector("circle") {
        stroked { circle(12f, 12f, 8f) }
    }

    val Close: ImageVector = vector("close") {
        stroked {
            moveTo(6.6f, 6.6f); lineTo(17.4f, 17.4f)
            moveTo(17.4f, 6.6f); lineTo(6.6f, 17.4f)
        }
    }

    val Add: ImageVector = vector("add") {
        stroked {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Delete: ImageVector = vector("delete") {
        stroked {
            moveTo(4.8f, 7.2f); lineTo(19.2f, 7.2f)
            moveTo(9.4f, 7.2f); lineTo(9.4f, 5.4f); quadTo(9.4f, 4.6f, 10.2f, 4.6f)
            lineTo(13.8f, 4.6f); quadTo(14.6f, 4.6f, 14.6f, 5.4f); lineTo(14.6f, 7.2f)
            moveTo(6.6f, 7.2f); lineTo(7.6f, 18.4f); quadTo(7.7f, 19.4f, 8.7f, 19.4f)
            lineTo(15.3f, 19.4f); quadTo(16.3f, 19.4f, 16.4f, 18.4f); lineTo(17.4f, 7.2f)
            moveTo(10.4f, 10.4f); lineTo(10.7f, 16.2f)
            moveTo(13.6f, 10.4f); lineTo(13.3f, 16.2f)
        }
    }

    val MoreVert: ImageVector = vector("more_vert") {
        filled {
            dot(12f, 5.6f, 1.5f)
            dot(12f, 12f, 1.5f)
            dot(12f, 18.4f, 1.5f)
        }
    }

    // ---- navigation ----

    val Search: ImageVector = vector("search") {
        stroked { circle(11f, 11f, 6.4f) }
        stroked { moveTo(15.6f, 15.6f); lineTo(19.4f, 19.4f) }
    }

    val Settings: ImageVector = vector("settings") {
        stroked { circle(12f, 12f, 6.4f) }
        stroked { circle(12f, 12f, 2.2f) }
        stroked {
            moveTo(12f, 3.2f); lineTo(12f, 5.6f)
            moveTo(12f, 18.4f); lineTo(12f, 20.8f)
            moveTo(3.2f, 12f); lineTo(5.6f, 12f)
            moveTo(18.4f, 12f); lineTo(20.8f, 12f)
            moveTo(5.8f, 5.8f); lineTo(7.5f, 7.5f)
            moveTo(16.5f, 16.5f); lineTo(18.2f, 18.2f)
            moveTo(18.2f, 5.8f); lineTo(16.5f, 7.5f)
            moveTo(7.5f, 16.5f); lineTo(5.8f, 18.2f)
        }
    }

    // The Quick Access marks, filled: the board's tiles carry solid, chunky glyphs rather than
    // strokes, so these are the same shapes at the same weight with the ink inside them.

    val PersonFilled: ImageVector = vector("person_filled") {
        filled { circle(12f, 8.3f, 4f) }
        filled {
            moveTo(4.4f, 20.2f)
            curveTo(4.4f, 16.1f, 7.8f, 13.6f, 12f, 13.6f)
            curveTo(16.2f, 13.6f, 19.6f, 16.1f, 19.6f, 20.2f)
            close()
        }
    }

    // A record: a solid disc with the label hole cut through it and the spindle in the middle.
    // The hole has to live in the same path as the disc, wound the other way: a second path is
    // filled on its own, so a reversed circle drawn separately paints a disc instead of a hole.
    val AlbumFilled: ImageVector = vector("album_filled") {
        filled {
            circle(12f, 12f, 8.6f)
            circleReverse(12f, 12f, 3.4f)
        }
        filled { circle(12f, 12f, 1.5f) }
    }

    // Three filled discs, just touching, in one path: overlapping circles merge into a blob, and a
    // cross of four reads as a plus sign rather than as a family of things.
    val GenreFilled: ImageVector = vector("genre_filled") {
        filled {
            circle(8.2f, 8.4f, 3.5f)
            circle(15.8f, 8.4f, 3.5f)
            circle(12f, 15.6f, 3.5f)
        }
    }

    val FolderFilled: ImageVector = vector("folder_filled") {
        filled {
            moveTo(4f, 7.4f)
            quadTo(4f, 5.6f, 5.8f, 5.6f)
            lineTo(9.4f, 5.6f)
            lineTo(11.2f, 7.8f)
            lineTo(18.2f, 7.8f)
            quadTo(20f, 7.8f, 20f, 9.6f)
            lineTo(20f, 17.4f)
            quadTo(20f, 19.2f, 18.2f, 19.2f)
            lineTo(5.8f, 19.2f)
            quadTo(4f, 19.2f, 4f, 17.4f)
            close()
        }
    }

    /** A house: the way home is drawn in the bar, not three bars on a shelf. */
    val Home: ImageVector = vector("home") {
        filled {
            moveTo(12f, 3.2f)
            lineTo(21.2f, 10.6f)
            lineTo(19.4f, 12.6f)
            lineTo(12f, 6.6f)
            lineTo(4.6f, 12.6f)
            lineTo(2.8f, 10.6f)
            close()
        }
        filled {
            moveTo(5.8f, 12.2f)
            lineTo(18.2f, 12.2f)
            lineTo(18.2f, 20.2f)
            quadTo(18.2f, 20.9f, 17.5f, 20.9f)
            lineTo(6.5f, 20.9f)
            quadTo(5.8f, 20.9f, 5.8f, 20.2f)
            close()
        }
    }

    val Person: ImageVector = vector("person") {
        stroked { circle(12f, 8.6f, 3.6f) }
        stroked {
            moveTo(5.2f, 19.2f)
            curveTo(5.2f, 15.9f, 8.2f, 13.8f, 12f, 13.8f)
            curveTo(15.8f, 13.8f, 18.8f, 15.9f, 18.8f, 19.2f)
        }
    }

    val KeyboardArrowDown: ImageVector = vector("chevron_down") {
        stroked { moveTo(6.4f, 9.4f); lineTo(12f, 15f); lineTo(17.6f, 9.4f) }
    }

    val KeyboardArrowUp: ImageVector = vector("chevron_up") {
        stroked { moveTo(6.4f, 14.6f); lineTo(12f, 9f); lineTo(17.6f, 14.6f) }
    }

    val KeyboardArrowRight: ImageVector = vector("chevron_right") {
        stroked { moveTo(9.4f, 6.4f); lineTo(15f, 12f); lineTo(9.4f, 17.6f) }
    }

    /** The way back on a pushed screen. */
    val KeyboardArrowLeft: ImageVector = vector("chevron_left") {
        stroked { moveTo(14.6f, 6.4f); lineTo(9f, 12f); lineTo(14.6f, 17.6f) }
    }

    /** The board's card mark: a rounded tile with a dot in it, used for the queue button. */
    val NowPlayingCard: ImageVector = vector("now_playing_card") {
        stroked {
            moveTo(6.4f, 5.2f); lineTo(17.6f, 5.2f)
            curveTo(18.5f, 5.2f, 19.2f, 5.9f, 19.2f, 6.8f)
            lineTo(19.2f, 17.2f)
            curveTo(19.2f, 18.1f, 18.5f, 18.8f, 17.6f, 18.8f)
            lineTo(6.4f, 18.8f)
            curveTo(5.5f, 18.8f, 4.8f, 18.1f, 4.8f, 17.2f)
            lineTo(4.8f, 6.8f)
            curveTo(4.8f, 5.9f, 5.5f, 5.2f, 6.4f, 5.2f)
            close()
        }
        filled { circle(12f, 12f, 1.7f) }
    }

    /** The expand mark on the board: one line across the grid with a head at each end. */
    val Expand: ImageVector = vector("expand") {
        stroked {
            moveTo(9.2f, 14.8f); lineTo(14.8f, 9.2f)
            moveTo(10.4f, 9.2f); lineTo(14.8f, 9.2f); lineTo(14.8f, 13.6f)
            moveTo(13.6f, 14.8f); lineTo(9.2f, 14.8f); lineTo(9.2f, 10.4f)
        }
    }
}

/**
 * Draws one of the app's icons, at the size the caller gives it.
 *
 * Same signature shape as the Material icon it replaces, so a screen swaps one for the other without
 * changing anything else about how it draws.
 */
@Composable
fun Zr7Icon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    Icon(icon, contentDescription, modifier, tint)
}

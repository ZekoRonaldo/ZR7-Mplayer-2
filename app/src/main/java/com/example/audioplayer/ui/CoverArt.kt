package com.example.audioplayer.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A cover drawn to fill its box, with any flat bars in the picture itself taken out.
 *
 * Album art is often a video still padded to a square, so the file carries black bands above and
 * below the picture. Cropping the draw to a square cannot remove those bands: they are pixels in the
 * file. This measures the picture inside the file first, then fills the box with that part, so a
 * padded cover fills the panel and a normal square cover is unaffected.
 */
@Composable
internal fun CoverArt(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    var frame by remember(model) { mutableStateOf<CoverFrame?>(null) }
    var failed by remember(model) { mutableStateOf(false) }
    LaunchedEffect(model) {
        val loaded = withContext(Dispatchers.IO) { loadCover(context, model) }
        frame = loaded
        failed = loaded == null
    }
    val loaded = frame
    if (loaded == null) {
        if (failed) fallback() else Box(modifier.background(ZR7Theme.tokens.elevated))
        return
    }
    Canvas(modifier) {
        val picture = loaded.picture
        val scale = max(size.width / picture.width, size.height / picture.height)
        val drawnWidth = picture.width * scale
        val drawnHeight = picture.height * scale
        drawImage(
            image = loaded.image,
            srcOffset = IntOffset(picture.left.toInt(), picture.top.toInt()),
            srcSize = IntSize(picture.width.toInt(), picture.height.toInt()),
            dstOffset = IntOffset(
                ((size.width - drawnWidth) / 2f).roundToInt(),
                ((size.height - drawnHeight) / 2f).roundToInt()
            ),
            dstSize = IntSize(drawnWidth.roundToInt(), drawnHeight.roundToInt()),
            filterQuality = FilterQuality.Medium
        )
    }
}

private class CoverFrame(val image: ImageBitmap, val picture: Rect)

private suspend fun loadCover(context: Context, model: Any?): CoverFrame? {
    if (model == null) return null
    val request = ImageRequest.Builder(context)
        .data(model)
        // The pixels are read to find the bars, so the bitmap cannot stay on the GPU.
        .allowHardware(false)
        .size(1200)
        .build()
    val result = context.imageLoader.execute(request)
    val bitmap = (result as? SuccessResult)?.drawable?.toBitmap() ?: return null
    return CoverFrame(bitmap.asImageBitmap(), pictureRectOf(bitmap))
}

/**
 * The part of [bitmap] that is picture rather than a flat bar.
 *
 * A band counts as a bar when nearly every pixel sampled along it is close to black. The search
 * stops a third of the way in from each edge, and a result that would keep less than 40% of the
 * image is thrown away, so a genuinely dark photograph is left alone.
 */
internal fun pictureRectOf(bitmap: Bitmap): Rect {
    val width = bitmap.width
    val height = bitmap.height
    val columnStep = (width / 32).coerceAtLeast(1)
    val rowStep = (height / 32).coerceAtLeast(1)

    fun rowIsBar(y: Int): Boolean {
        var dark = 0
        var seen = 0
        var x = 0
        while (x < width) {
            if (luma(bitmap.getPixel(x, y)) < 26) dark++
            seen++
            x += columnStep
        }
        return seen > 0 && dark.toFloat() / seen > 0.98f
    }

    fun columnIsBar(x: Int): Boolean {
        var dark = 0
        var seen = 0
        var y = 0
        while (y < height) {
            if (luma(bitmap.getPixel(x, y)) < 26) dark++
            seen++
            y += rowStep
        }
        return seen > 0 && dark.toFloat() / seen > 0.98f
    }

    var top = 0
    while (top < height / 3 && rowIsBar(top)) top++
    var bottom = height - 1
    while (bottom > height * 2 / 3 && rowIsBar(bottom)) bottom--
    var left = 0
    while (left < width / 3 && columnIsBar(left)) left++
    var right = width - 1
    while (right > width * 2 / 3 && columnIsBar(right)) right--

    val keptWidth = right - left + 1
    val keptHeight = bottom - top + 1
    if (keptWidth < width * 0.4f || keptHeight < height * 0.4f) {
        return Rect(0f, 0f, width.toFloat(), height.toFloat())
    }
    return Rect(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat())
}

private fun luma(color: Int): Int {
    val red = (color shr 16) and 0xFF
    val green = (color shr 8) and 0xFF
    val blue = color and 0xFF
    return (red * 299 + green * 587 + blue * 114) / 1000
}

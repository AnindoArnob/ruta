package com.omersusin.ruta.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Backdrop snapshot for the glass controls floating on the map.
 *
 * MapLibre renders into a SurfaceView, so Compose cannot blur it directly.
 * RutaMap captures its viewport through MapLibreMap.snapshot and publishes
 * it here. Each glass surface then draws and blurs the matching crop of
 * that snapshot underneath its translucent glass tint.
 */
@Stable
class RutaGlassBackdropState {
    var snapshot by mutableStateOf<ImageBitmap?>(null)
        private set
    var mapBounds by mutableStateOf(Rect.Zero)
        private set

    fun updateMapBounds(bounds: Rect) {
        if (mapBounds != bounds) mapBounds = bounds
    }

    fun updateSnapshot(bitmap: Bitmap) {
        snapshot = bitmap.asImageBitmap()
    }
}

val LocalRutaGlassBackdrop = compositionLocalOf<RutaGlassBackdropState?> { null }

@Composable
fun rememberRutaGlassBackdropState(): RutaGlassBackdropState = remember { RutaGlassBackdropState() }

/**
 * Draws the blurred map snapshot crop aligned to this element's bounds,
 * clipped and tinted by the caller's glass surface. The crop is expanded
 * by two blur radii so the blur pulls in real map pixels from around the
 * chip instead of smearing its own edge, then the parent glass clip trims
 * it back to the chip shape.
 */
@Composable
internal fun RutaGlassBackdropLayer(
    bounds: Rect,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 10.dp,
) {
    val state = LocalRutaGlassBackdrop.current ?: return
    val snapshot = state.snapshot ?: return
    val mapBounds = state.mapBounds
    if (mapBounds.width <= 0f || mapBounds.height <= 0f) return
    if (bounds.width <= 0f || bounds.height <= 0f) return
    if (bounds.right <= mapBounds.left || bounds.left >= mapBounds.right) return
    if (bounds.bottom <= mapBounds.top || bounds.top >= mapBounds.bottom) return

    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }
    val pad = with(density) { (blurRadius * 2).roundToPx() }.coerceAtLeast(0)
    val expanded = Rect(
        left = bounds.left - pad,
        top = bounds.top - pad,
        right = bounds.right + pad,
        bottom = bounds.bottom + pad,
    )
    val expandedW = bounds.width.roundToInt().coerceAtLeast(1) + pad * 2
    val expandedH = bounds.height.roundToInt().coerceAtLeast(1) + pad * 2

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val effect = remember(blurPx) { BlurEffect(blurPx, blurPx, TileMode.Clamp) }
        Canvas(
            modifier = modifier
                .layout { measurable, constraints ->
                    val chipW = if (constraints.hasBoundedWidth) {
                        constraints.maxWidth
                    } else {
                        bounds.width.roundToInt().coerceAtLeast(1)
                    }
                    val chipH = if (constraints.hasBoundedHeight) {
                        constraints.maxHeight
                    } else {
                        bounds.height.roundToInt().coerceAtLeast(1)
                    }
                    val placeable = measurable.measure(
                        Constraints.fixed(chipW + pad * 2, chipH + pad * 2),
                    )
                    layout(chipW, chipH) {
                        placeable.place(-pad, -pad)
                    }
                }
                .graphicsLayer { renderEffect = effect },
        ) {
            drawBackdropCrop(snapshot, mapBounds, expanded)
        }
    } else {
        val blurred = remember(snapshot, mapBounds, expanded, blurPx) {
            blurredCropImage(snapshot, mapBounds, expanded, blurPx, expandedW, expandedH)
        }
        if (blurred != null) {
            Canvas(modifier = modifier) {
                drawImage(
                    image = blurred,
                    dstOffset = IntOffset(-pad, -pad),
                    dstSize = IntSize(expandedW, expandedH),
                    filterQuality = FilterQuality.Low,
                )
            }
        }
    }
}

private fun DrawScope.drawBackdropCrop(
    snapshot: ImageBitmap,
    mapBounds: Rect,
    bounds: Rect,
) {
    val scaleX = snapshot.width / mapBounds.width
    val scaleY = snapshot.height / mapBounds.height
    val srcLeft = ((bounds.left - mapBounds.left) * scaleX).roundToInt()
    val srcTop = ((bounds.top - mapBounds.top) * scaleY).roundToInt()
    val srcW = (bounds.width * scaleX).roundToInt().coerceAtLeast(1)
        .coerceAtMost(snapshot.width)
    val srcH = (bounds.height * scaleY).roundToInt().coerceAtLeast(1)
        .coerceAtMost(snapshot.height)
    val maxLeft = (snapshot.width - srcW).coerceAtLeast(0)
    val maxTop = (snapshot.height - srcH).coerceAtLeast(0)
    drawImage(
        image = snapshot,
        srcOffset = IntOffset(
            srcLeft.coerceIn(0, maxLeft),
            srcTop.coerceIn(0, maxTop),
        ),
        srcSize = IntSize(srcW, srcH),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(
            size.width.roundToInt().coerceAtLeast(1),
            size.height.roundToInt().coerceAtLeast(1),
        ),
        filterQuality = FilterQuality.Low,
    )
}

/**
 * CPU fallback for API 26 to 30, where RenderEffect is unavailable.
 * Crops the snapshot at the expanded chip size and runs a separable box blur.
 */
private fun blurredCropImage(
    snapshot: ImageBitmap,
    mapBounds: Rect,
    expanded: Rect,
    blurPx: Float,
    targetW: Int,
    targetH: Int,
): ImageBitmap? {
    return runCatching {
        val source = snapshot.asAndroidBitmap()
        val scaleX = source.width / mapBounds.width
        val scaleY = source.height / mapBounds.height
        val srcLeft = (((expanded.left - mapBounds.left) * scaleX).roundToInt())
            .coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val srcTop = (((expanded.top - mapBounds.top) * scaleY).roundToInt())
            .coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val srcW = (expanded.width * scaleX).roundToInt().coerceAtLeast(1)
            .coerceAtMost((source.width - srcLeft).coerceAtLeast(1))
        val srcH = (expanded.height * scaleY).roundToInt().coerceAtLeast(1)
            .coerceAtMost((source.height - srcTop).coerceAtLeast(1))
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(out)
        canvas.drawBitmap(
            source,
            android.graphics.Rect(srcLeft, srcTop, srcLeft + srcW, srcTop + srcH),
            android.graphics.Rect(0, 0, targetW, targetH),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        boxBlur(out, (blurPx * 0.7f).roundToInt().coerceAtLeast(1))
        out.asImageBitmap()
    }.getOrNull()
}

private fun boxBlur(bitmap: Bitmap, radius: Int) {
    val w = bitmap.width
    val h = bitmap.height
    if (radius <= 0 || w < 2 || h < 2) return
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val temp = IntArray(w * h)
    blurHorizontal(pixels, temp, w, h, radius)
    blurVertical(temp, pixels, w, h, radius)
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}

private fun blurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
    val span = radius * 2 + 1
    for (y in 0 until h) {
        val row = y * w
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val p = src[row + i.coerceIn(0, w - 1)]
            a += (p ushr 24) and 0xFF
            r += (p ushr 16) and 0xFF
            g += (p ushr 8) and 0xFF
            b += p and 0xFF
        }
        for (x in 0 until w) {
            dst[row + x] = ((a / span) shl 24) or
                ((r / span) shl 16) or
                ((g / span) shl 8) or
                (b / span)
            val out = src[row + (x - radius).coerceIn(0, w - 1)]
            val incoming = src[row + (x + radius + 1).coerceIn(0, w - 1)]
            a += ((incoming ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
            r += ((incoming ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
            g += ((incoming ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
            b += (incoming and 0xFF) - (out and 0xFF)
        }
    }
}

private fun blurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
    val span = radius * 2 + 1
    for (x in 0 until w) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val p = src[i.coerceIn(0, h - 1) * w + x]
            a += (p ushr 24) and 0xFF
            r += (p ushr 16) and 0xFF
            g += (p ushr 8) and 0xFF
            b += p and 0xFF
        }
        for (y in 0 until h) {
            dst[y * w + x] = ((a / span) shl 24) or
                ((r / span) shl 16) or
                ((g / span) shl 8) or
                (b / span)
            val out = src[(y - radius).coerceIn(0, h - 1) * w + x]
            val incoming = src[(y + radius + 1).coerceIn(0, h - 1) * w + x]
            a += ((incoming ushr 24) and 0xFF) - ((out ushr 24) and 0xFF)
            r += ((incoming ushr 16) and 0xFF) - ((out ushr 16) and 0xFF)
            g += ((incoming ushr 8) and 0xFF) - ((out ushr 8) and 0xFF)
            b += (incoming and 0xFF) - (out and 0xFF)
        }
    }
}

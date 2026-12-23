package com.omersusin.ruta.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.omersusin.ruta.R
import java.io.File
import org.maplibre.android.geometry.LatLng

/**
 * Renders a 1080x1350 share card (route + stats) to a PNG in the cache
 * `shared/` folder, ready for the system share sheet via FileProvider.
 * Everything is drawn locally — the image never leaves the device except
 * through the user's own share action.
 */
object ShareCardGenerator {

    fun generate(
        context: Context,
        points: List<LatLng>,
        dateText: String,
        distanceText: String,
        durationText: String,
        stepsText: String,
    ): File {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // v5 paper card: paper ground, ink type, the route is the only coral.
        val paper = Color.parseColor("#F1EEE4")
        val ink = Color.parseColor("#151A21")
        val muted = Color.parseColor("#5E645D")
        val coral = Color.parseColor("#FF6E00")
        val background = Paint().apply { color = paper }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

        // Route path fitted into the card's middle band.
        if (points.size >= 2) {
            var minLat = Double.MAX_VALUE
            var maxLat = Double.MIN_VALUE
            var minLng = Double.MAX_VALUE
            var maxLng = Double.MIN_VALUE
            for (point in points) {
                minLat = minOf(minLat, point.latitude)
                maxLat = maxOf(maxLat, point.latitude)
                minLng = minOf(minLng, point.longitude)
                maxLng = maxOf(maxLng, point.longitude)
            }
            val midLatRad = Math.toRadians((minLat + maxLat) / 2.0)
            val lngScale = Math.cos(midLatRad)
            val xSpan = ((maxLng - minLng) * lngScale).coerceAtLeast(1e-7)
            val ySpan = (maxLat - minLat).coerceAtLeast(1e-7)
            val left = 110f
            val top = 300f
            val right = width - 110f
            val bottom = 820f
            val scale = minOf(
                (right - left) / xSpan,
                (bottom - top) / ySpan,
            )
            val drawWidth = (xSpan * scale).toFloat()
            val drawHeight = (ySpan * scale).toFloat()
            val offsetX = left + ((right - left) - drawWidth) / 2f
            val offsetY = top + ((bottom - top) - drawHeight) / 2f
            fun xy(point: LatLng): Pair<Float, Float> {
                val x = offsetX + (((point.longitude - minLng) * lngScale) * scale).toFloat()
                val y = offsetY + ((maxLat - point.latitude) * scale).toFloat()
                return x to y
            }
            val path = Path()
            points.forEachIndexed { index, point ->
                val (x, y) = xy(point)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val routePaint = Paint().apply {
                color = coral
                strokeWidth = 16f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            canvas.drawPath(path, routePaint)

            val startDotPaint = Paint().apply {
                color = coral
                isAntiAlias = true
            }
            val endDotPaint = Paint().apply {
                color = ink
                isAntiAlias = true
            }
            val (startX, startY) = xy(points.first())
            val (endX, endY) = xy(points.last())
            canvas.drawCircle(startX, startY, 20f, startDotPaint)
            canvas.drawCircle(endX, endY, 20f, endDotPaint)
        }

        val boldTypeface = ResourcesCompat.getFont(context, R.font.instrument_sans_bold)
            ?: Typeface.DEFAULT_BOLD
        val regularTypeface = ResourcesCompat.getFont(context, R.font.instrument_sans_regular)
            ?: Typeface.DEFAULT

        val titlePaint = Paint().apply {
            color = ink
            textSize = 56f
            typeface = boldTypeface
            isAntiAlias = true
            letterSpacing = 0.3f
        }
        val datePaint = Paint().apply {
            color = muted
            textSize = 40f
            typeface = regularTypeface
            isAntiAlias = true
        }
        val bigPaint = Paint().apply {
            color = ink
            textSize = 150f
            typeface = boldTypeface
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = ink
            textSize = 52f
            typeface = regularTypeface
            isAntiAlias = true
        }
        fun fitTextSize(paint: Paint, text: String, maxWidth: Float, minSize: Float = 24f) {
            var size = paint.textSize
            while (size > minSize && paint.measureText(text) > maxWidth) {
                size -= 4f
                paint.textSize = size
            }
        }

        val maxTextWidth = width - 180f
        val subText = "$durationText · $stepsText"
        fitTextSize(bigPaint, distanceText, maxTextWidth, minSize = 64f)
        fitTextSize(subPaint, subText, maxTextWidth, minSize = 28f)

        canvas.drawText("RUTA", 90f, 140f, titlePaint)
        canvas.drawText(dateText, 90f, 205f, datePaint)
        canvas.drawText(distanceText, 90f, 1010f, bigPaint)
        canvas.drawText(subText, 90f, 1100f, subPaint)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "route_card_${System.currentTimeMillis()}.png")
        try {
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bitmap.recycle()
        }
        return file
    }
}

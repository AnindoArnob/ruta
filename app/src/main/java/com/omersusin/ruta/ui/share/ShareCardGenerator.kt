package com.omersusin.ruta.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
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

        val background = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#17202A"), Color.parseColor("#E8502F")),
                null,
                Shader.TileMode.CLAMP,
            )
        }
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
            val latSpan = (maxLat - minLat).coerceAtLeast(0.001)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.001)
            val left = 110f
            val top = 300f
            val right = width - 110f
            val bottom = 820f
            val path = Path()
            points.forEachIndexed { index, point ->
                val x = left + ((point.longitude - minLng) / lngSpan).toFloat() * (right - left)
                val y = top + ((maxLat - point.latitude) / latSpan).toFloat() * (bottom - top)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val routePaint = Paint().apply {
                color = Color.WHITE
                strokeWidth = 16f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            canvas.drawPath(path, routePaint)

            val dotPaint = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
            }
            fun xy(point: LatLng): Pair<Float, Float> {
                val x = left + ((point.longitude - minLng) / lngSpan).toFloat() * (right - left)
                val y = top + ((maxLat - point.latitude) / latSpan).toFloat() * (bottom - top)
                return x to y
            }
            val (startX, startY) = xy(points.first())
            val (endX, endY) = xy(points.last())
            canvas.drawCircle(startX, startY, 20f, dotPaint)
            canvas.drawCircle(endX, endY, 20f, dotPaint)
        }

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 56f
            isFakeBoldText = true
            isAntiAlias = true
            letterSpacing = 0.3f
        }
        val datePaint = Paint().apply {
            color = Color.argb(200, 255, 255, 255)
            textSize = 40f
            isAntiAlias = true
        }
        val bigPaint = Paint().apply {
            color = Color.WHITE
            textSize = 150f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 52f
            isAntiAlias = true
        }
        val footerPaint = Paint().apply {
            color = Color.argb(160, 255, 255, 255)
            textSize = 28f
            isAntiAlias = true
        }

        canvas.drawText("RUTA", 90f, 140f, titlePaint)
        canvas.drawText(dateText, 90f, 205f, datePaint)
        canvas.drawText(distanceText, 90f, 1010f, bigPaint)
        canvas.drawText("$durationText · $stepsText", 90f, 1100f, subPaint)
        canvas.drawText("© OpenStreetMap contributors", 90f, 1280f, footerPaint)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "route_card_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }
}

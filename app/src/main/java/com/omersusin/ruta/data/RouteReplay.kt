package com.omersusin.ruta.data

/**
 * Pure JVM route-replay engine using arc-length interpolation so playback
 * moves smoothly at constant speed regardless of GPS vertex spacing.
 */
object RouteReplay {

    val SPEED_OPTIONS: List<Float> = listOf(0.5f, 1f, 2f, 4f)

    data class ReplayPoint(
        val latitude: Double,
        val longitude: Double,
    )

    class ReplayTrack(
        val points: List<ReplayPoint>,
        val cumulativeMeters: DoubleArray,
        val totalMeters: Double,
    )

    data class ReplayFrame(
        val points: List<ReplayPoint>,
        val head: ReplayPoint?,
        val coveredMeters: Double,
    )

    fun speedLabel(speed: Float): String = when (speed) {
        0.5f -> "0.5×"
        1f -> "1×"
        2f -> "2×"
        4f -> "4×"
        else -> "${speed}×"
    }

    fun buildTrack(points: List<ReplayPoint>): ReplayTrack {
        if (points.isEmpty()) {
            return ReplayTrack(emptyList(), DoubleArray(0), 0.0)
        }
        val cumulative = DoubleArray(points.size)
        var total = 0.0
        for (i in 1 until points.size) {
            total += GeoMath.distanceMeters(
                points[i - 1].latitude,
                points[i - 1].longitude,
                points[i].latitude,
                points[i].longitude,
            )
            cumulative[i] = total
        }
        return ReplayTrack(points, cumulative, total)
    }

    fun baseDurationMillis(track: ReplayTrack, reducedMotion: Boolean): Int {
        if (reducedMotion) return 1
        if (track.points.size < 2) return 1
        if (track.totalMeters <= 0.0) {
            return (track.points.size * 40).coerceIn(3_000, 12_000)
        }
        // ~10 s for a 5 km walk at 1x speed, clamped for very short/long routes.
        return ((track.totalMeters / 500.0) * 1_000.0).toInt().coerceIn(4_000, 16_000)
    }

    fun remainingDurationMillis(
        currentFraction: Float,
        baseDurationMs: Int,
        speed: Float,
    ): Int {
        val remainingFraction = (1f - currentFraction.coerceIn(0f, 1f)).toDouble()
        val safeSpeed = speed.coerceAtLeast(0.25f).toDouble()
        return (remainingFraction * baseDurationMs / safeSpeed).toInt().coerceAtLeast(1)
    }

    fun sampleFrame(track: ReplayTrack, fraction: Float): ReplayFrame {
        val pts = track.points
        if (pts.isEmpty()) return ReplayFrame(emptyList(), null, 0.0)
        if (pts.size == 1) return ReplayFrame(pts, pts.first(), 0.0)

        val clamped = fraction.coerceIn(0f, 1f).toDouble()
        if (clamped >= 1.0) {
            return ReplayFrame(pts, pts.last(), track.totalMeters)
        }
        if (track.totalMeters <= 0.0) {
            val count = (pts.size * clamped).toInt().coerceIn(1, pts.size)
            val slice = pts.take(count)
            return ReplayFrame(slice, slice.last(), 0.0)
        }

        val targetMeters = track.totalMeters * clamped
        if (targetMeters <= 0.0) {
            return ReplayFrame(listOf(pts.first()), pts.first(), 0.0)
        }

        val cum = track.cumulativeMeters
        var idx = 0
        while (idx < cum.lastIndex - 1 && cum[idx + 1] < targetMeters) {
            idx++
        }
        val segStart = cum[idx]
        val segEnd = cum[idx + 1]
        val segLen = segEnd - segStart
        val t = if (segLen > 0.0) ((targetMeters - segStart) / segLen).coerceIn(0.0, 1.0) else 0.0
        val a = pts[idx]
        val b = pts[idx + 1]
        val head = ReplayPoint(
            latitude = a.latitude + (b.latitude - a.latitude) * t,
            longitude = a.longitude + (b.longitude - a.longitude) * t,
        )
        val out = ArrayList<ReplayPoint>(idx + 2)
        for (i in 0..idx) {
            out.add(pts[i])
        }
        if (out.last() != head) {
            out.add(head)
        }
        return ReplayFrame(out, head, targetMeters)
    }

    /**
     * Maps each marker to the cumulative route distance of its nearest vertex
     * so replay reveals markers cleanly even when coordinates differ slightly.
     */
    fun markerDistances(track: ReplayTrack, markers: List<ReplayPoint>): List<Double> {
        if (markers.isEmpty() || track.points.isEmpty()) return markers.map { 0.0 }
        val pts = track.points
        val cum = track.cumulativeMeters
        return markers.map { marker ->
            var bestIdx = 0
            var bestDist = Double.MAX_VALUE
            for (i in pts.indices) {
                val d = GeoMath.distanceMeters(
                    pts[i].latitude,
                    pts[i].longitude,
                    marker.latitude,
                    marker.longitude,
                )
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = i
                }
            }
            cum[bestIdx]
        }
    }
}

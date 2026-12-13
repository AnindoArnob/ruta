package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.RoutePointEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure geo helpers: haversine distance and km-split computation. */
object GeoMath {

    private const val EARTH_RADIUS_METERS = 6371000.0

    fun distanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * atan2(sqrt(a), sqrt(1 - a))
    }

    /**
     * Per-kilometre split durations (seconds) for [points] in recording
     * order. Crossing times are linearly interpolated between the points
     * bracketing each kilometre boundary. A trailing partial kilometre
     * produces no split, matching how runners read splits ("1 km 10'48\"").
     */
    fun kmSplitsSeconds(points: List<RoutePointEntity>): List<Long> {
        if (points.size < 2) return emptyList()
        val cumulative = ArrayList<Double>(points.size)
        var total = 0.0
        cumulative += 0.0
        for (i in 1 until points.size) {
            total += distanceMeters(
                points[i - 1].latitude,
                points[i - 1].longitude,
                points[i].latitude,
                points[i].longitude,
            )
            cumulative += total
        }
        // +1 cm tolerance: ending a hair under 2000.0 m still counts 2 km.
        val fullKilometers = ((total + 0.01) / 1000.0).toInt()
        if (fullKilometers < 1) return emptyList()

        val splits = ArrayList<Long>(fullKilometers)
        var previousSplitMillis = points.first().recordedAtMillis
        for (km in 1..fullKilometers) {
            val target = km * 1000.0
            var index = 1
            while (index < cumulative.size && cumulative[index] < target - 0.01) index++
            if (index >= cumulative.size) {
                // Walk ended within a centimetre of the boundary (floating
                // point noise at the final point): count the split there.
                if (cumulative.last() < target - 0.01) break
                val crossingMillis = points.last().recordedAtMillis
                splits += (crossingMillis - previousSplitMillis) / 1000L
                previousSplitMillis = crossingMillis
                continue
            }
            val segmentMeters = cumulative[index] - cumulative[index - 1]
            val fraction = if (segmentMeters > 0.0) {
                (target - cumulative[index - 1]) / segmentMeters
            } else {
                0.0
            }
            val t0 = points[index - 1].recordedAtMillis
            val t1 = points[index].recordedAtMillis
            // Round, don't truncate: fraction can be 0.9999999999 when the
            // crossing lands on a point, and truncating shaves a whole second.
            val crossingMillis = t0 + ((t1 - t0) * fraction).roundToLong()
            splits += (crossingMillis - previousSplitMillis) / 1000L
            previousSplitMillis = crossingMillis
        }
        return splits
    }
}

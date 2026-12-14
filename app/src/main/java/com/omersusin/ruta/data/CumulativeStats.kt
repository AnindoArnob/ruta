package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.RoutePointEntity
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.floor

/**
 * "Your map fills in" numbers (P2): how much of the world the user's
 * own walks cover, on a ~110 m grid (0.001° cells). Pure functions over
 * stored points — no boundary datasets, nothing leaves the device.
 */
object CumulativeStats {

    data class Result(
        val exploredCells: Int,
        val newCellsThisMonth: Int,
        val totalDistanceKm: Double,
    )

    fun cellKey(latitude: Double, longitude: Double): Pair<Long, Long> =
        floor(latitude * 1000.0).toLong() to floor(longitude * 1000.0).toLong()

    fun compute(
        points: List<RoutePointEntity>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Result {
        if (points.isEmpty()) return Result(0, 0, 0.0)

        val firstSeenMillisByCell = mutableMapOf<Pair<Long, Long>, Long>()
        points.forEach { point ->
            val key = cellKey(point.latitude, point.longitude)
            val existing = firstSeenMillisByCell[key]
            if (existing == null || point.recordedAtMillis < existing) {
                firstSeenMillisByCell[key] = point.recordedAtMillis
            }
        }
        val currentMonth = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zone))
        val newThisMonth = firstSeenMillisByCell.values.count { millis ->
            YearMonth.from(Instant.ofEpochMilli(millis).atZone(zone)) == currentMonth
        }

        // Distance per workout (never connect the end of one walk to the
        // start of the next).
        var totalMeters = 0.0
        points.groupBy { it.workoutId }.values.forEach { workoutPoints ->
            val ordered = workoutPoints.sortedBy { it.seq }
            for (index in 1 until ordered.size) {
                val from = ordered[index - 1]
                val to = ordered[index]
                totalMeters += GeoMath.distanceMeters(
                    from.latitude, from.longitude, to.latitude, to.longitude,
                )
            }
        }

        return Result(
            exploredCells = firstSeenMillisByCell.size,
            newCellsThisMonth = newThisMonth,
            totalDistanceKm = totalMeters / 1000.0,
        )
    }
}

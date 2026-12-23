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

    /**
     * Display-and-stats GPS outlier filter: drops points far from each
     * workout's median fix, then drops stationary jitter (<25 m) and
     * remaining teleports (>300 m). Stored data is untouched.
     */
    fun filterOutlierPointsByWorkout(
        points: List<RoutePointEntity>,
    ): List<List<RoutePointEntity>> {
        if (points.isEmpty()) return emptyList()
        return points
            .groupBy { it.workoutId }
            .values
            .map { workoutPoints ->
                val sorted = workoutPoints.sortedBy { it.seq }
                val medianLat = sorted.map { it.latitude }.sorted()[sorted.size / 2]
                val medianLon = sorted.map { it.longitude }.sorted()[sorted.size / 2]
                val nearMedian = sorted.filter { point ->
                    GeoMath.distanceMeters(
                        point.latitude, point.longitude, medianLat, medianLon,
                    ) <= 1_000.0
                }
                val accepted = mutableListOf<RoutePointEntity>()
                nearMedian.forEach { point ->
                    val last = accepted.lastOrNull()
                    if (last == null) {
                        accepted += point
                    } else {
                        val stepMeters = GeoMath.distanceMeters(
                            last.latitude, last.longitude,
                            point.latitude, point.longitude,
                        )
                        if (stepMeters in 25.0..300.0) {
                            accepted += point
                        }
                    }
                }
                accepted
            }
            .filter { it.isNotEmpty() }
    }

    fun compute(
        points: List<RoutePointEntity>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Result {
        if (points.isEmpty()) return Result(0, 0, 0.0)
        val filteredWorkouts = filterOutlierPointsByWorkout(points)
        if (filteredWorkouts.isEmpty()) return Result(0, 0, 0.0)

        val firstSeenMillisByCell = mutableMapOf<Pair<Long, Long>, Long>()
        var totalMeters = 0.0
        filteredWorkouts.forEach { ordered ->
            ordered.forEach { point ->
                val key = cellKey(point.latitude, point.longitude)
                val existing = firstSeenMillisByCell[key]
                if (existing == null || point.recordedAtMillis < existing) {
                    firstSeenMillisByCell[key] = point.recordedAtMillis
                }
            }
            for (index in 1 until ordered.size) {
                val from = ordered[index - 1]
                val to = ordered[index]
                totalMeters += GeoMath.distanceMeters(
                    from.latitude, from.longitude, to.latitude, to.longitude,
                )
            }
        }
        val currentMonth = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zone))
        val monthStartMillis = currentMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEndMillis = currentMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val newThisMonth = firstSeenMillisByCell.values.count { millis ->
            millis in monthStartMillis until monthEndMillis
        }

        return Result(
            exploredCells = firstSeenMillisByCell.size,
            newCellsThisMonth = newThisMonth,
            totalDistanceKm = totalMeters / 1000.0,
        )
    }
}

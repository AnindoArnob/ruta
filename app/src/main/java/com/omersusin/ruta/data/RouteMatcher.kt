package com.omersusin.ruta.data

import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import kotlin.math.abs
import kotlin.math.max

/** On-device route match summary for a workout that shares a repeated route. */
data class RouteMatchInfo(
    /** Stable cluster id (the earliest workout id in the matched route group). */
    val clusterId: Long,
    /** Total number of finished walks matched to this route (>= 2). */
    val matchCount: Int,
    /** True when this workout has the fastest moving pace on the matched route. */
    val isFastest: Boolean,
    /** Workout id of the fastest walk on the matched route. */
    val fastestWorkoutId: Long,
    /** Fastest moving pace (seconds per km) on the matched route. */
    val fastestPaceSecondsPerKm: Double,
    /** How many seconds/km slower this walk is than the fastest (0.0 for fastest). */
    val paceDeltaSecondsPerKm: Double,
)

/**
 * Pure on-device route matching and personal records engine.
 * Clusters repeated walks/loops/commutes by geometric similarity using
 * arc-length resampling (forward or reversed direction) with no server.
 */
object RouteMatcher {

    private const val SAMPLE_COUNT = 12
    private const val MIN_DISTANCE_METERS = 200.0
    private const val ENDPOINT_TOLERANCE_METERS = 150.0
    private const val MEAN_PATH_TOLERANCE_METERS = 150.0
    private const val LENGTH_RATIO_TOLERANCE = 0.25

    private data class Point2D(val lat: Double, val lon: Double)

    private data class RouteSignature(
        val workout: WorkoutEntity,
        val lengthMeters: Double,
        val paceSecondsPerKm: Double,
        val samples: List<Point2D>,
    )

    fun matchWorkouts(
        workouts: List<WorkoutEntity>,
        allPoints: List<RoutePointEntity>,
    ): Map<Long, RouteMatchInfo> {
        if (workouts.size < 2 || allPoints.isEmpty()) return emptyMap()
        val pointsByWorkout = CumulativeStats.filterOutlierPointsByWorkout(allPoints)
            .associateBy { it.first().workoutId }

        val signatures = workouts
            .filter { it.endedAtMillis != null && it.durationSeconds > 0L && it.distanceMeters >= MIN_DISTANCE_METERS }
            .sortedBy { it.startedAtMillis }
            .mapNotNull { workout ->
                val pts = pointsByWorkout[workout.id] ?: return@mapNotNull null
                if (pts.size < 3) return@mapNotNull null
                val (length, samples) = resample(pts, SAMPLE_COUNT) ?: return@mapNotNull null
                if (length < MIN_DISTANCE_METERS) return@mapNotNull null
                val pace = workout.durationSeconds / (workout.distanceMeters / 1000.0)
                if (!pace.isFinite() || pace <= 0.0) return@mapNotNull null
                RouteSignature(
                    workout = workout,
                    lengthMeters = length,
                    paceSecondsPerKm = pace,
                    samples = samples,
                )
            }

        if (signatures.size < 2) return emptyMap()

        val clusters = mutableListOf<MutableList<RouteSignature>>()
        for (sig in signatures) {
            val match = clusters.firstOrNull { cluster ->
                areSimilar(cluster.first(), sig)
            }
            if (match != null) {
                match += sig
            } else {
                clusters += mutableListOf(sig)
            }
        }

        val result = mutableMapOf<Long, RouteMatchInfo>()
        for (cluster in clusters) {
            if (cluster.size < 2) continue
            val clusterId = cluster.first().workout.id
            val fastest = cluster.minByOrNull { it.paceSecondsPerKm } ?: continue
            for (sig in cluster) {
                val delta = (sig.paceSecondsPerKm - fastest.paceSecondsPerKm).coerceAtLeast(0.0)
                result[sig.workout.id] = RouteMatchInfo(
                    clusterId = clusterId,
                    matchCount = cluster.size,
                    isFastest = sig.workout.id == fastest.workout.id,
                    fastestWorkoutId = fastest.workout.id,
                    fastestPaceSecondsPerKm = fastest.paceSecondsPerKm,
                    paceDeltaSecondsPerKm = delta,
                )
            }
        }
        return result
    }

    private fun areSimilar(a: RouteSignature, b: RouteSignature): Boolean {
        val longer = max(a.lengthMeters, b.lengthMeters)
        if (longer <= 0.0) return false
        if (abs(a.lengthMeters - b.lengthMeters) / longer > LENGTH_RATIO_TOLERANCE) {
            return false
        }
        val forwardMatch = endpointMatches(a.samples.first(), b.samples.first()) &&
            endpointMatches(a.samples.last(), b.samples.last()) &&
            meanDistance(a.samples, b.samples, reversed = false) <= MEAN_PATH_TOLERANCE_METERS
        if (forwardMatch) return true

        return endpointMatches(a.samples.first(), b.samples.last()) &&
            endpointMatches(a.samples.last(), b.samples.first()) &&
            meanDistance(a.samples, b.samples, reversed = true) <= MEAN_PATH_TOLERANCE_METERS
    }

    private fun endpointMatches(p1: Point2D, p2: Point2D): Boolean =
        GeoMath.distanceMeters(p1.lat, p1.lon, p2.lat, p2.lon) <= ENDPOINT_TOLERANCE_METERS

    private fun meanDistance(
        a: List<Point2D>,
        b: List<Point2D>,
        reversed: Boolean,
    ): Double {
        val count = a.size
        var sum = 0.0
        for (i in 0 until count) {
            val p1 = a[i]
            val p2 = if (reversed) b[count - 1 - i] else b[i]
            sum += GeoMath.distanceMeters(p1.lat, p1.lon, p2.lat, p2.lon)
        }
        return sum / count
    }

    private fun resample(
        points: List<RoutePointEntity>,
        count: Int,
    ): Pair<Double, List<Point2D>>? {
        if (points.size < 2 || count < 2) return null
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
        if (total <= 0.0) return null
        val samples = ArrayList<Point2D>(count)
        var segIdx = 1
        for (s in 0 until count) {
            val target = total * s / (count - 1)
            while (segIdx < cumulative.size - 1 && cumulative[segIdx] < target) {
                segIdx++
            }
            val d0 = cumulative[segIdx - 1]
            val d1 = cumulative[segIdx]
            val span = d1 - d0
            val fraction = if (span > 0.0) ((target - d0) / span).coerceIn(0.0, 1.0) else 0.0
            val p0 = points[segIdx - 1]
            val p1 = points[segIdx]
            samples += Point2D(
                lat = p0.latitude + (p1.latitude - p0.latitude) * fraction,
                lon = p0.longitude + (p1.longitude - p0.longitude) * fraction,
            )
        }
        return total to samples
    }
}

package com.omersusin.ruta

import com.omersusin.ruta.data.RouteMatcher
import com.omersusin.ruta.data.db.RoutePointEntity
import com.omersusin.ruta.data.db.WorkoutEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteMatcherTest {

    private fun workout(id: Long, startedAt: Long, distanceMeters: Double, durationSeconds: Long) =
        WorkoutEntity(
            id = id,
            startedAtMillis = startedAt,
            endedAtMillis = startedAt + durationSeconds * 1000L,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            totalDurationSeconds = durationSeconds,
            steps = (distanceMeters / 0.74).toLong(),
        )

    private fun northRoute(
        workoutId: Long,
        latOffset: Double = 0.0,
        lonOffset: Double = 0.0,
        reversed: Boolean = false,
        steps: Int = 8,
    ): List<RoutePointEntity> {
        val raw = (0..steps).map { idx ->
            val lat = 41.0000 + latOffset + idx * 0.0010 // ~111 m per step -> ~890 m
            val lon = 28.9700 + lonOffset
            lat to lon
        }
        val ordered = if (reversed) raw.reversed() else raw
        return ordered.mapIndexed { seq, (lat, lon) ->
            RoutePointEntity(
                workoutId = workoutId,
                seq = seq,
                latitude = lat,
                longitude = lon,
                recordedAtMillis = 1_700_000_000_000L + seq * 15_000L,
                accuracyMeters = 6f,
            )
        }
    }

    @Test
    fun matchesRepeatedRoutesForwardAndReversedAndMarksFastest() {
        val w1 = workout(1L, 1_000L, 900.0, 600L) // slower
        val w2 = workout(2L, 2_000L, 900.0, 540L) // fastest
        val w3 = workout(3L, 3_000L, 900.0, 570L) // reversed direction
        val points = northRoute(1L) +
            northRoute(2L, latOffset = 0.0002, lonOffset = 0.0002) +
            northRoute(3L, reversed = true)

        val matches = RouteMatcher.matchWorkouts(listOf(w1, w2, w3), points)
        assertEquals(3, matches.size)
        assertEquals(3, matches[1L]?.matchCount)
        assertEquals(3, matches[2L]?.matchCount)
        assertEquals(3, matches[3L]?.matchCount)
        assertTrue(matches[2L]?.isFastest == true)
        assertFalse(matches[1L]?.isFastest == true)
        assertEquals(2L, matches[1L]?.fastestWorkoutId)
        assertTrue((matches[1L]?.paceDeltaSecondsPerKm ?: 0.0) > 60.0)
    }

    @Test
    fun doesNotMatchDistantRoutes() {
        val w1 = workout(1L, 1_000L, 900.0, 600L)
        val w2 = workout(2L, 2_000L, 900.0, 580L)
        val points = northRoute(1L) + northRoute(2L, lonOffset = 0.05) // several km away

        val matches = RouteMatcher.matchWorkouts(listOf(w1, w2), points)
        assertTrue(matches.isEmpty())
    }

    @Test
    fun ignoresSingleOrTooShortWorkouts() {
        val short = workout(1L, 1_000L, 120.0, 100L)
        val w2 = workout(2L, 2_000L, 900.0, 580L)
        val points = northRoute(1L, steps = 1) + northRoute(2L)

        val matches = RouteMatcher.matchWorkouts(listOf(short, w2), points)
        assertTrue(matches.isEmpty())
    }
}

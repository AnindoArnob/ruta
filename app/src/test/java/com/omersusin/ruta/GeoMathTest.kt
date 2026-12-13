package com.omersusin.ruta

import com.omersusin.ruta.data.GeoMath
import com.omersusin.ruta.data.db.RoutePointEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class GeoMathTest {

    @Test
    fun haversine_oneDegreeLatitude() {
        // 1° of latitude = PI/180 * 6371000 m ≈ 111194.93 m.
        val meters = GeoMath.distanceMeters(0.0, 0.0, 1.0, 0.0)
        assertEquals(111194.93, meters, 1.0)
    }

    @Test
    fun haversine_samePointIsZero() {
        assertEquals(0.0, GeoMath.distanceMeters(41.0, 29.0, 41.0, 29.0), 0.001)
    }

    @Test
    fun kmSplits_interpolatesCrossingTimes() {
        // Points every ~500 m along the equator, 300 s apart:
        // 0 m @0s, 500 m @300s, 1000 m @600s (approx via longitude degrees).
        fun lonForMeters(meters: Double): Double =
            meters / 111194.92664455874 // (PI/180)*6371000: degrees at equator
        val points = listOf(
            RoutePointEntity(workoutId = 1, seq = 0, latitude = 0.0, longitude = lonForMeters(0.0), recordedAtMillis = 0L, accuracyMeters = 5f),
            RoutePointEntity(workoutId = 1, seq = 1, latitude = 0.0, longitude = lonForMeters(500.0), recordedAtMillis = 300_000L, accuracyMeters = 5f),
            RoutePointEntity(workoutId = 1, seq = 2, latitude = 0.0, longitude = lonForMeters(1000.0), recordedAtMillis = 600_000L, accuracyMeters = 5f),
            RoutePointEntity(workoutId = 1, seq = 3, latitude = 0.0, longitude = lonForMeters(1500.0), recordedAtMillis = 900_000L, accuracyMeters = 5f),
            RoutePointEntity(workoutId = 1, seq = 4, latitude = 0.0, longitude = lonForMeters(2000.0), recordedAtMillis = 1_200_000L, accuracyMeters = 5f),
        )
        assertEquals(listOf(600L, 600L), GeoMath.kmSplitsSeconds(points))
    }

    @Test
    fun kmSplits_noFullKilometerReturnsEmpty() {
        val points = listOf(
            RoutePointEntity(workoutId = 1, seq = 0, latitude = 0.0, longitude = 0.0, recordedAtMillis = 0L, accuracyMeters = 5f),
            RoutePointEntity(workoutId = 1, seq = 1, latitude = 0.0, longitude = 0.001, recordedAtMillis = 60_000L, accuracyMeters = 5f),
        )
        assertEquals(emptyList<Long>(), GeoMath.kmSplitsSeconds(points))
    }
}

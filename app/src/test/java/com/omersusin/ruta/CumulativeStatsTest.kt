package com.omersusin.ruta

import com.omersusin.ruta.data.CumulativeStats
import com.omersusin.ruta.data.db.RoutePointEntity
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CumulativeStatsTest {

    private fun point(
        workoutId: Long,
        seq: Int,
        lat: Double,
        lon: Double,
        millis: Long,
    ) = RoutePointEntity(
        id = 0,
        workoutId = workoutId,
        seq = seq,
        latitude = lat,
        longitude = lon,
        recordedAtMillis = millis,
        accuracyMeters = 5f,
    )

    private val zone = ZoneId.of("Europe/Istanbul")
    private val nov2026 = Instant.parse("2026-11-15T10:00:00Z").toEpochMilli()
    private val dec2026 = Instant.parse("2026-12-14T10:00:00Z").toEpochMilli()

    @Test
    fun countsDistinctCellsAndNewThisMonth() {
        val points = listOf(
            point(1, 0, 41.0001, 28.0001, nov2026),
            point(1, 1, 41.0004, 28.0004, nov2026), // same ~110m cell
            point(1, 2, 41.0020, 28.0001, nov2026), // new cell, last month
            point(2, 0, 41.0050, 28.0001, dec2026), // new cell, this month
            point(2, 1, 41.0054, 28.0004, dec2026), // same cell again
        )
        val result = CumulativeStats.compute(points, dec2026, zone)
        assertEquals(3, result.exploredCells)
        assertEquals(1, result.newCellsThisMonth)
        assertTrue(result.totalDistanceKm > 0.0)
    }

    @Test
    fun distanceDoesNotConnectSeparateWorkouts() {
        // Two one-point walks 10 km apart: no connecting segment counted.
        val points = listOf(
            point(1, 0, 41.0, 28.0, nov2026),
            point(2, 0, 41.09, 28.0, nov2026),
        )
        val result = CumulativeStats.compute(points, dec2026, zone)
        assertEquals(0.0, result.totalDistanceKm, 0.0001)
        assertEquals(2, result.exploredCells)
    }

    @Test
    fun emptyInputIsZero() {
        val result = CumulativeStats.compute(emptyList(), dec2026, zone)
        assertEquals(0, result.exploredCells)
        assertEquals(0, result.newCellsThisMonth)
        assertEquals(0.0, result.totalDistanceKm, 0.0001)
    }

    @Test
    fun rejectsTeleportOutlierPoint() {
        val points = listOf(
            point(1, 0, 41.0000, 28.0000, dec2026),
            point(1, 1, 41.0005, 28.0000, dec2026 + 30_000L),
            point(1, 2, 41.5000, 28.5000, dec2026 + 31_000L), // fake jump > 50 km
        )
        val result = CumulativeStats.compute(points, dec2026, zone)
        assertEquals(1, result.exploredCells)
        assertTrue(result.totalDistanceKm < 0.2)
    }
}

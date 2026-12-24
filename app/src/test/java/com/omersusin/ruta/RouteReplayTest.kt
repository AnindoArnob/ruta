package com.omersusin.ruta

import com.omersusin.ruta.data.RouteReplay
import com.omersusin.ruta.data.RouteReplay.ReplayPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteReplayTest {

    @Test
    fun sampleFrameInterpolatesSmoothlyByDistance() {
        val track = RouteReplay.buildTrack(
            listOf(
                ReplayPoint(0.0, 0.0),
                ReplayPoint(0.0, 0.001),
                ReplayPoint(0.0, 0.002),
            ),
        )
        assertTrue(track.totalMeters > 200.0)

        val start = RouteReplay.sampleFrame(track, 0f)
        assertEquals(0.0, start.head!!.longitude, 1e-7)

        val mid = RouteReplay.sampleFrame(track, 0.25f)
        assertNotNull(mid.head)
        assertEquals(0.0005, mid.head!!.longitude, 1e-6)
        assertEquals(2, mid.points.size)

        val end = RouteReplay.sampleFrame(track, 1f)
        assertEquals(3, end.points.size)
        assertEquals(0.002, end.head!!.longitude, 1e-7)
    }

    @Test
    fun remainingDurationScalesWithPlaybackSpeed() {
        val base = 10_000
        assertEquals(20_000, RouteReplay.remainingDurationMillis(0f, base, 0.5f))
        assertEquals(10_000, RouteReplay.remainingDurationMillis(0f, base, 1f))
        assertEquals(5_000, RouteReplay.remainingDurationMillis(0f, base, 2f))
        assertEquals(2_500, RouteReplay.remainingDurationMillis(0f, base, 4f))
        assertEquals(2_500, RouteReplay.remainingDurationMillis(0.5f, base, 2f))
    }

    @Test
    fun markerDistancesMatchNearestRouteVertex() {
        val track = RouteReplay.buildTrack(
            listOf(
                ReplayPoint(23.6000, 89.8400),
                ReplayPoint(23.6010, 89.8400),
                ReplayPoint(23.6020, 89.8400),
            ),
        )
        val distances = RouteReplay.markerDistances(
            track,
            listOf(ReplayPoint(23.60102, 89.84001)),
        )
        assertEquals(1, distances.size)
        assertEquals(track.cumulativeMeters[1], distances[0], 0.01)
    }

    @Test
    fun speedOptionsAndLabelsMatchExpectedChoices() {
        assertEquals(listOf(0.5f, 1f, 2f, 4f), RouteReplay.SPEED_OPTIONS)
        assertEquals("0.5×", RouteReplay.speedLabel(0.5f))
        assertEquals("1×", RouteReplay.speedLabel(1f))
        assertEquals("2×", RouteReplay.speedLabel(2f))
        assertEquals("4×", RouteReplay.speedLabel(4f))
    }
}

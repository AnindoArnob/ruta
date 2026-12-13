package com.omersusin.ruta

import com.omersusin.ruta.data.StationaryTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StationaryTrackerTest {

    @Test
    fun sustainedStopTriggersBreakAfterThreshold() {
        val tracker = StationaryTracker()
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(0.0, atMillis = 0L))
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(0.0, atMillis = 29_000L))
        assertEquals(StationaryTracker.Event.BreakStarted, tracker.onSpeed(0.0, atMillis = 30_000L))
        assertEquals(0L, tracker.stationarySinceMillis)
    }

    @Test
    fun breakStartedFiresOnlyOnceWhileStillStopped() {
        val tracker = StationaryTracker()
        tracker.onSpeed(0.0, atMillis = 0L)
        tracker.onSpeed(0.0, atMillis = 31_000L)
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(0.0, atMillis = 45_000L))
    }

    @Test
    fun movingAgainEndsBreak() {
        val tracker = StationaryTracker()
        tracker.onSpeed(0.0, atMillis = 0L)
        tracker.onSpeed(0.0, atMillis = 35_000L)
        assertEquals(StationaryTracker.Event.BreakEnded, tracker.onSpeed(1.4, atMillis = 40_000L))
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(1.4, atMillis = 41_000L))
    }

    @Test
    fun briefSlowdownDoesNotTrigger() {
        val tracker = StationaryTracker()
        tracker.onSpeed(0.0, atMillis = 0L)
        tracker.onSpeed(0.0, atMillis = 20_000L)
        // Moving blip resets the stationary window.
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(2.0, atMillis = 21_000L))
        assertNull(tracker.stationarySinceMillis)
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(0.0, atMillis = 45_000L))
    }

    @Test
    fun manualOpenSyncsState() {
        val tracker = StationaryTracker()
        tracker.markBreakOpenManually()
        assertEquals(StationaryTracker.Event.None, tracker.onSpeed(0.0, atMillis = 10_000L))
        assertEquals(StationaryTracker.Event.BreakEnded, tracker.onSpeed(1.2, atMillis = 20_000L))
    }
}

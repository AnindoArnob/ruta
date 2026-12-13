package com.omersusin.ruta

import com.omersusin.ruta.data.AutoResumeDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoResumeDetectorTest {

    @Test
    fun standingStillNeverResumes() {
        val detector = AutoResumeDetector()
        // GPS jitter while standing: small displacement, near-zero speed.
        assertFalse(detector.onSample(0.1, 3.0, atMillis = 0L))
        assertFalse(detector.onSample(0.2, 5.0, atMillis = 5_000L))
        assertFalse(detector.onSample(0.1, 4.0, atMillis = 10_000L))
    }

    @Test
    fun walkingAwayResumesAfterSustainedSamples() {
        val detector = AutoResumeDetector()
        assertFalse(detector.onSample(1.2, 13.0, atMillis = 0L))
        assertFalse(detector.onSample(1.3, 16.0, atMillis = 2_000L))
        assertTrue(detector.onSample(1.2, 18.0, atMillis = 3_500L))
    }

    @Test
    fun speedSpikeWithoutDisplacementDoesNotResume() {
        val detector = AutoResumeDetector()
        assertFalse(detector.onSample(1.5, 4.0, atMillis = 0L))
        assertFalse(detector.onSample(1.6, 6.0, atMillis = 5_000L))
        assertFalse(detector.onSample(1.4, 8.0, atMillis = 10_000L))
    }

    @Test
    fun candidateResetsWhenMovementStops() {
        val detector = AutoResumeDetector()
        assertFalse(detector.onSample(1.2, 13.0, atMillis = 0L))
        assertFalse(detector.onSample(0.1, 13.0, atMillis = 2_000L))
        // Window restarted: needs a fresh sustained stretch.
        assertFalse(detector.onSample(1.2, 15.0, atMillis = 3_000L))
        assertTrue(detector.onSample(1.2, 19.0, atMillis = 6_500L))
    }
}

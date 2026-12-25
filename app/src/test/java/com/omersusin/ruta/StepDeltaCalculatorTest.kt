package com.omersusin.ruta

import com.omersusin.ruta.data.StepDeltaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StepDeltaCalculatorTest {

    @Test
    fun firstReadingIsBaselineOnly() {
        assertEquals(0L, StepDeltaCalculator.delta(previousRaw = null, raw = 12345L))
    }

    @Test
    fun normalReadingReturnsDifference() {
        assertEquals(37L, StepDeltaCalculator.delta(previousRaw = 1000L, raw = 1037L))
    }

    @Test
    fun unchangedReadingReturnsZero() {
        assertEquals(0L, StepDeltaCalculator.delta(previousRaw = 1000L, raw = 1000L))
    }

    @Test
    fun rebootResetReturnsStepsSinceBoot() {
        // Sensor went back to near-zero after reboot: raw counts since boot.
        assertEquals(120L, StepDeltaCalculator.delta(previousRaw = 50000L, raw = 120L))
    }

    @Test
    fun negativeReadingIsIgnored() {
        assertEquals(0L, StepDeltaCalculator.delta(previousRaw = 10L, raw = -5L))
    }

    @Test
    fun sameBootSensorDropIsIgnoredAndKeepsBaseline() {
        val result = StepDeltaCalculator.evaluate(
            previousRaw = 320_000L,
            raw = 319_752L,
            previousBootCount = 10,
            currentBootCount = 10,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_020_000L,
            elapsedSinceBootMillis = 86_400_000L,
        )
        assertEquals(0L, result.delta)
        assertEquals(320_000L, result.nextRawValue)
        assertTrue(result.isAnomaly)
    }

    @Test
    fun sameBootTransientZeroThenRestoreAddsZero() {
        val zero = StepDeltaCalculator.evaluate(
            previousRaw = 319_752L,
            raw = 0L,
            previousBootCount = 10,
            currentBootCount = 10,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_005_000L,
            elapsedSinceBootMillis = 86_400_000L,
        )
        assertEquals(0L, zero.delta)
        assertEquals(319_752L, zero.nextRawValue)
        assertTrue(zero.isAnomaly)

        val restored = StepDeltaCalculator.evaluate(
            previousRaw = zero.nextRawValue,
            raw = 319_752L,
            previousBootCount = 10,
            currentBootCount = 10,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_010_000L,
            elapsedSinceBootMillis = 86_405_000L,
        )
        assertEquals(0L, restored.delta)
        assertEquals(319_752L, restored.nextRawValue)
        assertFalse(restored.isAnomaly)
    }

    @Test
    fun rebootTransientZeroThenCumulativeRestoreIsBaselineOnly() {
        val zero = StepDeltaCalculator.evaluate(
            previousRaw = 319_752L,
            raw = 0L,
            previousBootCount = 10,
            currentBootCount = 11,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_120_000L,
            elapsedSinceBootMillis = 60_000L,
        )
        assertEquals(0L, zero.delta)
        assertEquals(0L, zero.nextRawValue)
        assertFalse(zero.isAnomaly)

        val restored = StepDeltaCalculator.evaluate(
            previousRaw = zero.nextRawValue,
            raw = 319_752L,
            previousBootCount = 11,
            currentBootCount = 11,
            previousAtMillis = 1_120_000L,
            nowMillis = 1_125_000L,
            elapsedSinceBootMillis = 65_000L,
        )
        assertEquals(0L, restored.delta)
        assertEquals(319_752L, restored.nextRawValue)
        assertTrue(restored.isAnomaly)
    }

    @Test
    fun rebootWithStaleHighCounterIsBaselineOnly() {
        val result = StepDeltaCalculator.evaluate(
            previousRaw = 320_000L,
            raw = 319_752L,
            previousBootCount = 10,
            currentBootCount = 11,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_180_000L,
            elapsedSinceBootMillis = 120_000L,
        )
        assertEquals(0L, result.delta)
        assertEquals(319_752L, result.nextRawValue)
        assertTrue(result.isAnomaly)
    }

    @Test
    fun normalRebootCountsActualStepsSinceBoot() {
        val result = StepDeltaCalculator.evaluate(
            previousRaw = 50_000L,
            raw = 120L,
            previousBootCount = 10,
            currentBootCount = 11,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_300_000L,
            elapsedSinceBootMillis = 300_000L,
        )
        assertEquals(120L, result.delta)
        assertEquals(120L, result.nextRawValue)
        assertFalse(result.isAnomaly)
    }

    @Test
    fun unknownBootCountUpgradeRebaselinesHighDrop() {
        val result = StepDeltaCalculator.evaluate(
            previousRaw = 320_000L,
            raw = 319_752L,
            previousBootCount = null,
            currentBootCount = 11,
            previousAtMillis = null,
            nowMillis = 1_180_000L,
            elapsedSinceBootMillis = 120_000L,
        )
        assertEquals(0L, result.delta)
        assertEquals(319_752L, result.nextRawValue)
        assertTrue(result.isAnomaly)
    }

    @Test
    fun normalSameBootReadingCountsDelta() {
        val result = StepDeltaCalculator.evaluate(
            previousRaw = 1_000L,
            raw = 1_037L,
            previousBootCount = 11,
            currentBootCount = 11,
            previousAtMillis = 1_000_000L,
            nowMillis = 1_020_000L,
            elapsedSinceBootMillis = 300_000L,
        )
        assertEquals(37L, result.delta)
        assertEquals(1_037L, result.nextRawValue)
        assertFalse(result.isAnomaly)
    }
}

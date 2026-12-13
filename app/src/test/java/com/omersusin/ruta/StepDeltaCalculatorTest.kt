package com.omersusin.ruta

import com.omersusin.ruta.data.StepDeltaCalculator
import org.junit.Assert.assertEquals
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
}

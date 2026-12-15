package com.omersusin.ruta

import com.omersusin.ruta.data.Calibration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationTest {

    @Test
    fun `target is a step count, not a distance`() {
        val steps = Calibration.TARGET_STEPS
        // Default stride 0.74 m lands near the old 100 m walk, but a
        // shorter or longer stride still ends after the same sample size.
        assertTrue(Calibration.isComplete(steps, steps * 0.60))
        assertTrue(Calibration.isComplete(steps, steps * 1.10))
    }

    @Test
    fun `walk stays open before the target steps`() {
        assertFalse(Calibration.isComplete(Calibration.TARGET_STEPS - 1, 400.0))
    }

    @Test
    fun `walk stays open without a usable gps sample`() {
        assertFalse(Calibration.isComplete(Calibration.TARGET_STEPS, 0.0))
        // 15 m over 150 steps is a 0.1 m stride: a lost fix, not a walk.
        assertFalse(Calibration.isComplete(Calibration.TARGET_STEPS, 15.0))
        // 400 m over 150 steps is a 2.7 m stride: a jumped fix.
        assertFalse(Calibration.isComplete(Calibration.TARGET_STEPS, 400.0))
    }

    @Test
    fun `sampled stride needs enough steps and a distance`() {
        assertNull(Calibration.sampledStride(80.0, 49))
        assertNull(Calibration.sampledStride(0.0, 150))
        assertEquals(0.74f, Calibration.sampledStride(111.0, 150)!!, 0.001f)
    }
}

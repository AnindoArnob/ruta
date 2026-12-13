package com.omersusin.ruta

import org.junit.Assert.assertEquals
import org.junit.Test

class StepProgressTest {
    @Test
    fun fraction_matchesHomeSheetExample() {
        // Design D mockup: 8.412 of 10.000 goal shows as the 84% line.
        assertEquals(0.8412f, StepProgress.fraction(8412, 10000), 0.0001f)
    }

    @Test
    fun fraction_clampsAboveGoal() {
        assertEquals(1f, StepProgress.fraction(12000, 10000), 0.0001f)
    }

    @Test
    fun fraction_zeroGoalIsZero() {
        assertEquals(0f, StepProgress.fraction(500, 0), 0.0001f)
    }
}

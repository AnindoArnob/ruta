package com.omersusin.ruta

/**
 * Fraction of the daily step goal used by the home sheet progress line
 * (design D: 8.412 / 10.000 shows as the 84% line and the "84" week dot).
 * Kept pure and tiny so the counting layer can reuse the same clamping.
 */
object StepProgress {
    fun fraction(steps: Int, goal: Int): Float {
        if (goal <= 0) return 0f
        return (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    }
}

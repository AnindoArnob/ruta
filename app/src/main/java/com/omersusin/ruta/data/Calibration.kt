package com.omersusin.ruta.data

/**
 * Stride calibration policy.
 *
 * A calibration walk is measured in steps, not metres, because the value
 * being calibrated is metres per step and the app serves both km and mi
 * users. 150 steps is roughly a minute of walking and gives the step
 * counter enough samples for a stable average. The distance still comes
 * from GPS, so the sample is only accepted when the implied stride is
 * physically plausible: a lost or jumped fix can never write a 3 cm or
 * 4 m stride into Settings.
 */
object Calibration {

    /** Steps needed before a calibration walk closes itself. */
    const val TARGET_STEPS = 150L

    /** Minimum steps before any stride value is trusted at all. */
    const val MIN_SAMPLE_STEPS = 50L

    /** Walking stride bounds: shorter reads as a bad fix, longer as running. */
    const val MIN_STRIDE_METERS = 0.35f
    const val MAX_STRIDE_METERS = 1.30f

    /**
     * True once the walk has the target steps and a usable GPS sample.
     * An implausible sample keeps the walk open instead of discarding it
     * silently, so the user can keep walking until the fix settles.
     */
    fun isComplete(steps: Long, distanceMeters: Double): Boolean =
        steps >= TARGET_STEPS && sampledStride(distanceMeters, steps) != null

    /**
     * Metres per step, or null when there are too few steps, no distance,
     * or the result is outside the walking stride bounds.
     */
    fun sampledStride(distanceMeters: Double, steps: Long): Float? {
        if (steps < MIN_SAMPLE_STEPS || distanceMeters <= 0.0) return null
        val stride = (distanceMeters / steps).toFloat()
        return stride.takeIf { it in MIN_STRIDE_METERS..MAX_STRIDE_METERS }
    }
}

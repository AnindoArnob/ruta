package com.omersusin.ruta.data

/** Step-count distance estimation and unit conversion (pure, testable). */
object DistanceUnits {

    const val METERS_PER_MILE = 1609.344

    /** Estimated walked distance from steps and a stride length in metres. */
    fun estimatedMeters(steps: Long, strideMeters: Float): Double =
        steps.toDouble() * strideMeters.toDouble()

    fun metersToKm(meters: Double): Double = meters / 1000.0

    fun metersToMiles(meters: Double): Double = meters / METERS_PER_MILE
}

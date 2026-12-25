package com.omersusin.ruta.data

/**
 * Turns TYPE_STEP_COUNTER readings into step deltas.
 *
 * The sensor reports total steps since the last device reboot, so the app
 * must persist the previous raw value ("baseline") and only add the
 * difference. Steps walked while the service was down (between reboot and
 * service restart, or right before a reboot) can be lost or approximated —
 * that limitation is documented for users in the app.
 */
object StepDeltaCalculator {

    private const val MAX_STEPS_PER_SECOND = 5.0
    private const val MIN_GAP_TOLERANCE_STEPS = 500L
    private const val MAX_REBOOT_STEPS_UNKNOWN_UPTIME = 25_000L
    private const val MAX_SINGLE_JUMP_STEPS = 50_000L

    data class StepReadingResult(
        val delta: Long,
        val nextRawValue: Long,
        val isAnomaly: Boolean,
    )

    /**
     * @param previousRaw last stored sensor value, or null before the first
     *   reading ever (baseline only, the first raw value is NOT counted).
     * @param raw current sensor value (steps since reboot).
     * @return steps to add to today's total; never negative.
     */
    fun delta(previousRaw: Long?, raw: Long): Long {
        if (raw < 0L) return 0L
        if (previousRaw == null) return 0L
        return if (raw >= previousRaw) {
            raw - previousRaw
        } else {
            raw
        }
    }

    /**
     * Evaluates a TYPE_STEP_COUNTER reading using boot count and elapsed time
     * so OEM sensor glitches, transient zeros, and stale restored counters
     * after OS updates cannot dump multi-week totals into today's steps.
     */
    fun evaluate(
        previousRaw: Long?,
        raw: Long,
        previousBootCount: Int? = null,
        currentBootCount: Int? = null,
        previousAtMillis: Long? = null,
        nowMillis: Long? = null,
        elapsedSinceBootMillis: Long? = null,
    ): StepReadingResult {
        if (raw < 0L) {
            return StepReadingResult(
                delta = 0L,
                nextRawValue = previousRaw ?: 0L,
                isAnomaly = true,
            )
        }
        if (previousRaw == null) {
            return StepReadingResult(delta = 0L, nextRawValue = raw, isAnomaly = false)
        }

        val sameBootKnown = previousBootCount != null &&
            currentBootCount != null &&
            previousBootCount == currentBootCount
        val rebooted = previousBootCount != null &&
            currentBootCount != null &&
            previousBootCount != currentBootCount

        if (raw >= previousRaw) {
            val diff = raw - previousRaw
            if (diff == 0L) {
                return StepReadingResult(delta = 0L, nextRawValue = raw, isAnomaly = false)
            }
            // Transient 0 followed by the sensor hub restoring its persisted counter.
            if (previousRaw == 0L && raw > maxPlausibleSteps(elapsedSinceBootMillis)) {
                return StepReadingResult(delta = 0L, nextRawValue = raw, isAnomaly = true)
            }
            val elapsedGapMillis = if (previousAtMillis != null && nowMillis != null && nowMillis >= previousAtMillis) {
                nowMillis - previousAtMillis
            } else {
                null
            }
            val allowedJump = if (elapsedGapMillis != null) {
                minOf(maxPlausibleSteps(elapsedGapMillis), MAX_SINGLE_JUMP_STEPS)
            } else {
                MAX_SINGLE_JUMP_STEPS
            }
            if (diff > allowedJump) {
                return StepReadingResult(delta = 0L, nextRawValue = raw, isAnomaly = true)
            }
            return StepReadingResult(delta = diff, nextRawValue = raw, isAnomaly = false)
        }

        // raw < previousRaw:
        // Within the same boot session, a drop is an OEM glitch or transient 0.
        // Hold previousRaw so a later rebound does not double-count.
        if (sameBootKnown) {
            return StepReadingResult(delta = 0L, nextRawValue = previousRaw, isAnomaly = true)
        }

        // Confirmed reboot or unknown boot state (upgrade from older schema).
        val ceiling = if (rebooted) {
            MAX_SINGLE_JUMP_STEPS
        } else {
            MAX_REBOOT_STEPS_UNKNOWN_UPTIME
        }
        val allowedAfterReset = minOf(maxPlausibleSteps(elapsedSinceBootMillis), ceiling)
        return if (raw <= allowedAfterReset) {
            StepReadingResult(delta = raw, nextRawValue = raw, isAnomaly = false)
        } else {
            // Sensor reported a stale multi-week total shortly after reboot.
            StepReadingResult(delta = 0L, nextRawValue = raw, isAnomaly = true)
        }
    }

    private fun maxPlausibleSteps(windowMillis: Long?): Long {
        if (windowMillis == null || windowMillis < 0L) return MAX_REBOOT_STEPS_UNKNOWN_UPTIME
        return (windowMillis / 1000.0 * MAX_STEPS_PER_SECOND).toLong() + MIN_GAP_TOLERANCE_STEPS
    }
}

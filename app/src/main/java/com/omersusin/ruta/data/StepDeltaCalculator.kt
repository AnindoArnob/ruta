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

    /**
     * @param previousRaw last stored sensor value, or null before the first
     *   reading ever (baseline only — the first raw value is NOT counted).
     * @param raw current sensor value (steps since reboot).
     * @return steps to add to today's total; never negative.
     */
    fun delta(previousRaw: Long?, raw: Long): Long {
        if (raw < 0L) return 0L
        if (previousRaw == null) return 0L
        return if (raw >= previousRaw) {
            raw - previousRaw
        } else {
            // Sensor reset (device rebooted): raw is steps since boot.
            // TODO(edge): a rare OEM glitch that lowers the value without a
            // reboot would double-count; acceptable for v1, revisit with
            // device data.
            raw
        }
    }
}

package com.omersusin.ruta.data

/**
 * Decides when a walk recording is "on a break": the user has effectively
 * stopped (speed below [maxSpeedMps]) for at least [minDurationMillis].
 * Pure state machine — the service feeds it speeds, tests feed it scripts.
 *
 * Pacer-style behavior: stopping drops a marker at that spot; moving
 * again closes it. Manual pause in the UI bypasses detection and marks
 * the break open/closed directly (see [markBreakOpenManually]/[reset]).
 */
class StationaryTracker(
    private val minDurationMillis: Long = 30_000L,
    private val maxSpeedMps: Double = 0.5,
) {

    sealed interface Event {
        data object None : Event

        /** Sustained stop reached the threshold; drop the marker now. */
        data object BreakStarted : Event

        /** Movement resumed after a detected/manual break. */
        data object BreakEnded : Event
    }

    /** When the current stop began (marker start time), null while moving. */
    var stationarySinceMillis: Long? = null
        private set

    var isBreakOpen: Boolean = false
        private set

    fun onSpeed(speedMps: Double, atMillis: Long): Event {
        return if (speedMps < maxSpeedMps) {
            val since = stationarySinceMillis ?: atMillis.also { stationarySinceMillis = it }
            if (!isBreakOpen && atMillis - since >= minDurationMillis) {
                isBreakOpen = true
                Event.BreakStarted
            } else {
                Event.None
            }
        } else {
            stationarySinceMillis = null
            if (isBreakOpen) {
                isBreakOpen = false
                Event.BreakEnded
            } else {
                Event.None
            }
        }
    }

    /** Manual pause dropped a marker outside detection; sync the state. */
    fun markBreakOpenManually() {
        isBreakOpen = true
        stationarySinceMillis = null
    }

    fun reset() {
        stationarySinceMillis = null
        isBreakOpen = false
    }
}

/**
 * Decides when a manually paused workout should resume on its own because
 * the user started moving again (they may forget to press resume).
 *
 * Both conditions must hold continuously for [sustainedMillis]:
 * speed at/above [resumeSpeedMps] AND displacement from the pause anchor
 * at/above [minDisplacementMeters]. The displacement rule stops GPS jitter
 * while standing (speed spikes from position wander) from resuming a
 * workout the user is still paused on. Thresholds are v1 guesses to be
 * tuned with device data.
 */
class AutoResumeDetector(
    private val resumeSpeedMps: Double = 0.5,
    private val minDisplacementMeters: Double = 12.0,
    private val sustainedMillis: Long = 3_000L,
) {

    private var candidateSinceMillis: Long? = null

    /** @return true exactly once when the sustained conditions are met. */
    fun onSample(
        speedMps: Double,
        displacementFromAnchorMeters: Double,
        atMillis: Long,
    ): Boolean {
        val movingAway = speedMps >= resumeSpeedMps &&
            displacementFromAnchorMeters >= minDisplacementMeters
        if (!movingAway) {
            candidateSinceMillis = null
            return false
        }
        val since = candidateSinceMillis ?: atMillis.also { candidateSinceMillis = it }
        return if (atMillis - since >= sustainedMillis) {
            candidateSinceMillis = null
            true
        } else {
            false
        }
    }

    fun reset() {
        candidateSinceMillis = null
    }
}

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

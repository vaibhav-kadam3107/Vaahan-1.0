package com.example.service

/**
 * Tracks a snapshot of the bike's GPS location at the exact moment Bluetooth disconnects,
 * holding it during the 1-minute grace period so walking away from the bike does not
 * shift the recorded parking spot or pollute ride telemetry.
 */
class DisconnectParkingTracker(
    val graceDurationMs: Long = DEFAULT_GRACE_DURATION_MS
) {
    var capturedLocation: LocationPoint? = null
        private set

    var disconnectedAtMs: Long? = null
        private set

    var isPendingDisconnect: Boolean = false
        private set

    fun onDisconnected(
        lastAccepted: LocationPoint?,
        lastRaw: LocationPoint?,
        nowMs: Long
    ) {
        if (isPendingDisconnect) return
        isPendingDisconnect = true
        disconnectedAtMs = nowMs
        capturedLocation = lastAccepted ?: lastRaw
    }

    /**
     * Fallback only when no GPS fix existed at the instant of disconnect.
     * Once captured, subsequent walking fixes do not overwrite it.
     */
    fun onFallbackLocationDuringGrace(point: LocationPoint) {
        if (isPendingDisconnect && capturedLocation == null) {
            capturedLocation = point
        }
    }

    fun onReconnected() {
        reset()
    }

    fun consumeParkingSnapshot(
        fallbackAccepted: LocationPoint?,
        fallbackRaw: LocationPoint?,
        nowMs: Long
    ): Pair<LocationPoint?, Long> {
        val loc = capturedLocation ?: fallbackAccepted ?: fallbackRaw
        val ts = disconnectedAtMs ?: nowMs
        reset()
        return loc to ts
    }

    fun reset() {
        capturedLocation = null
        disconnectedAtMs = null
        isPendingDisconnect = false
    }

    companion object {
        const val DEFAULT_GRACE_DURATION_MS = 60_000L
    }
}

package com.example

import com.example.service.DisconnectParkingTracker
import com.example.service.LocationPoint
import org.junit.Assert.*
import org.junit.Test

class DisconnectParkingTrackerTest {

    @Test
    fun capturesLocationImmediatelyOnDisconnect_andIgnoresWalkingUpdates() {
        val tracker = DisconnectParkingTracker()
        val bikeSpot = LocationPoint(18.5204, 73.8567, speedKmh = 0f, accuracy = 6f, time = 10_000L)
        val walkedFar = LocationPoint(18.5250, 73.8600, speedKmh = 4f, accuracy = 5f, time = 45_000L)

        tracker.onDisconnected(lastAccepted = bikeSpot, lastRaw = bikeSpot, nowMs = 10_000L)
        assertTrue(tracker.isPendingDisconnect)
        assertEquals(60_000L, tracker.graceDurationMs)

        // Walking away during the 1-minute wait must not overwrite the captured parking spot
        tracker.onFallbackLocationDuringGrace(walkedFar)

        val (parkLoc, parkTs) = tracker.consumeParkingSnapshot(
            fallbackAccepted = walkedFar,
            fallbackRaw = walkedFar,
            nowMs = 70_000L
        )
        assertEquals(bikeSpot, parkLoc)
        assertEquals(10_000L, parkTs)
        assertFalse(tracker.isPendingDisconnect)
    }

    @Test
    fun reconnectWithinGraceClearsCapturedLocation() {
        val tracker = DisconnectParkingTracker()
        val firstStop = LocationPoint(18.5204, 73.8567, speedKmh = 0f, accuracy = 6f, time = 10_000L)
        val nextStop = LocationPoint(18.5300, 73.8700, speedKmh = 0f, accuracy = 5f, time = 90_000L)

        tracker.onDisconnected(lastAccepted = firstStop, lastRaw = firstStop, nowMs = 10_000L)
        tracker.onReconnected()

        assertFalse(tracker.isPendingDisconnect)
        assertNull(tracker.capturedLocation)
        assertNull(tracker.disconnectedAtMs)

        // Later stop should use the new stop location
        val (parkLoc, parkTs) = tracker.consumeParkingSnapshot(
            fallbackAccepted = nextStop,
            fallbackRaw = nextStop,
            nowMs = 90_000L
        )
        assertEquals(nextStop, parkLoc)
        assertEquals(90_000L, parkTs)
    }

    @Test
    fun usesFirstFallbackOnlyIfNoFixExistedAtDisconnect() {
        val tracker = DisconnectParkingTracker()
        val firstFix = LocationPoint(18.5204, 73.8567, speedKmh = 0f, accuracy = 8f, time = 12_000L)
        val laterFix = LocationPoint(18.5220, 73.8590, speedKmh = 4f, accuracy = 6f, time = 40_000L)

        tracker.onDisconnected(lastAccepted = null, lastRaw = null, nowMs = 10_000L)
        tracker.onFallbackLocationDuringGrace(firstFix)
        tracker.onFallbackLocationDuringGrace(laterFix)

        val (parkLoc, _) = tracker.consumeParkingSnapshot(null, laterFix, 70_000L)
        assertEquals(firstFix, parkLoc)
    }
}

package com.example

import com.example.service.LocationPoint
import com.example.service.RideTracker
import org.junit.Assert.*
import org.junit.Test

class RideTrackerTest {

    @Test
    fun testHaversineDistance() {
        val dist = RideTracker.calculateHaversineDistance(0.0, 0.0, 1.0, 0.0)
        assertTrue(dist > 110000.0 && dist <= 112000.0)
    }

    @Test
    fun testAccuracyFilter() {
        val tracker = RideTracker()
        val badPoint = LocationPoint(12.0, 77.0, 30f, 30f, 1000L) // accuracy 30m (> 25m)
        val accepted = tracker.processLocation(badPoint)
        assertFalse(accepted)
        assertEquals(0.0, tracker.distanceMeters, 0.001)
    }

    @Test
    fun testJumpFilter() {
        val tracker = RideTracker()
        val p1 = LocationPoint(12.0, 77.0, 10f, 10f, 1000L)
        tracker.processLocation(p1)

        val p2 = LocationPoint(13.0, 78.0, 50f, 10f, 2000L)
        val accepted = tracker.processLocation(p2)
        assertFalse(accepted)
    }

    @Test
    fun testMovingStoppedDetection() {
        val tracker = RideTracker()
        val t0 = 1000L
        val p1 = LocationPoint(12.0, 77.0, 0f, 5f, t0)
        tracker.processLocation(p1)

        // Same location, speed 0.5 km/h (< 1.5) -> stopped
        val p2 = LocationPoint(12.0, 77.0, 0.5f, 5f, t0 + 5000L)
        tracker.processLocation(p2)
        assertEquals(5L, tracker.stoppedSeconds)

        // Movement -> moving
        val p3 = LocationPoint(12.001, 77.0, 30f, 5f, t0 + 10000L)
        tracker.processLocation(p3)
        assertTrue(tracker.movingSeconds > 0)
    }
}

package com.example.service

import kotlin.math.*

data class LocationPoint(
    val lat: Double,
    val lon: Double,
    val speedKmh: Float,
    val accuracy: Float,
    val time: Long
)

class RideTracker {
    var distanceMeters: Double = 0.0
        private set
    var movingSeconds: Long = 0
        private set
    var stoppedSeconds: Long = 0
        private set
    var maxSpeedKmh: Float = 0f
        private set
    var currentSpeedKmh: Float = 0f
        private set

    val avgMovingSpeedKmh: Float
        get() {
            val hours = movingSeconds / 3600.0
            if (hours <= 0.0 || distanceMeters <= 0.0) return 0f
            val km = distanceMeters / 1000.0
            return (km / hours).toFloat()
        }

    private var lastPoint: LocationPoint? = null

    fun processLocation(point: LocationPoint): Boolean {
        // 1. Accuracy filter
        if (point.accuracy > 25f) return false

        val speed = if (point.speedKmh >= 0f) {
            point.speedKmh
        } else {
            0f
        }

        // 2. Jump filter: ignore if speed > 200 km/h
        if (speed > 200f) return false

        currentSpeedKmh = speed

        val prev = lastPoint
        if (prev != null) {
            val timeDiffSec = (point.time - prev.time) / 1000.0
            if (timeDiffSec <= 0.0) return false

            val dist = calculateHaversineDistance(prev.lat, prev.lon, point.lat, point.lon)

            // Jump check: distance over time implied speed > 200 km/h (55.5 m/s)
            val impliedSpeedKmh = (dist / timeDiffSec) * 3.6
            if (impliedSpeedKmh > 200.0) return false

            // Moving vs stopped threshold: < 1.5 km/h is stopped
            if (speed >= 1.5f || impliedSpeedKmh >= 1.5f) {
                distanceMeters += dist
                movingSeconds += max(1L, timeDiffSec.toLong())
            } else {
                stoppedSeconds += max(1L, timeDiffSec.toLong())
            }

            if (speed > maxSpeedKmh) {
                maxSpeedKmh = speed
            }
        } else {
            if (speed > maxSpeedKmh) {
                maxSpeedKmh = speed
            }
        }

        lastPoint = point
        return true
    }

    fun reset() {
        distanceMeters = 0.0
        movingSeconds = 0
        stoppedSeconds = 0
        maxSpeedKmh = 0f
        currentSpeedKmh = 0f
        lastPoint = null
    }

    companion object {
        fun calculateHaversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                    sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return earthRadiusKm * c * 1000.0 // meters
        }
    }
}

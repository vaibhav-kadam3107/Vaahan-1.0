package com.example.garage.calculator

import kotlin.math.max
import kotlin.math.min

object OdometerCalculator {
    fun computeOdometer(
        startingOdometerKm: Double,
        trackedDistanceSinceStartKm: Double,
        calibrationFactor: Double
    ): Double {
        val clampedFactor = max(0.9, min(1.1, calibrationFactor))
        return startingOdometerKm + (trackedDistanceSinceStartKm * clampedFactor)
    }

    fun computeNewCalibrationFactor(
        previousFactor: Double,
        realDistanceTraveledKm: Double,
        trackedDistanceTraveledKm: Double
    ): Double {
        if (trackedDistanceTraveledKm <= 0.0) return previousFactor
        val rawFactor = realDistanceTraveledKm / trackedDistanceTraveledKm
        return max(0.9, min(1.1, rawFactor))
    }
}

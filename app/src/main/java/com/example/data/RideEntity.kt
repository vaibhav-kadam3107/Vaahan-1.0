package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val startTime: Long,
    val endTime: Long?,
    val distanceMeters: Double,
    val movingSeconds: Long,
    val stoppedSeconds: Long,
    val maxSpeedKmh: Float,
    val avgMovingSpeedKmh: Float,
    val startedBy: String // "AUTO" or "MANUAL"
)

@Entity(tableName = "ride_points")
data class RidePointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val rideId: Long,
    val time: Long,
    val lat: Double,
    val lon: Double,
    val speedKmh: Float,
    val accuracy: Float
)

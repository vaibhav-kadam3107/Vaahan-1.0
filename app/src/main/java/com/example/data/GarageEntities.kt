package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parking_spots")
data class ParkingSpot(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val lat: Double,
    val lon: Double,
    val timestamp: Long,
    val accuracy: Float,
    val address: String?,
    val note: String?
)

@Entity(tableName = "service_items")
data class ServiceItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val intervalKm: Double?,
    val intervalMonths: Int?,
    val lastDoneKm: Double,
    val lastDoneDate: Long,
    val notes: String?
)

@Entity(tableName = "fuel_entries")
data class FuelEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateTime: Long,
    val odometerKm: Double,
    val litres: Double,
    val pricePerLitre: Double,
    val totalCost: Double,
    val fullTank: Boolean,
    val notes: String?
)

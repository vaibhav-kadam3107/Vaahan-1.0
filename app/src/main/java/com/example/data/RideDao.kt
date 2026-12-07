package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRide(ride: RideEntity): Long

    @Update
    suspend fun updateRide(ride: RideEntity)

    @Query("SELECT * FROM rides WHERE id = :id")
    suspend fun getRideById(id: Long): RideEntity?

    @Query("SELECT * FROM rides ORDER BY startTime DESC")
    fun getAllRides(): Flow<List<RideEntity>>

    @Query("DELETE FROM rides WHERE id = :id")
    suspend fun deleteRide(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: RidePointEntity)

    @Query("SELECT * FROM ride_points WHERE rideId = :rideId ORDER BY time ASC")
    suspend fun getPointsForRide(rideId: Long): List<RidePointEntity>

    @Query("DELETE FROM ride_points WHERE rideId = :rideId")
    suspend fun deletePointsForRide(rideId: Long)

    // Parking Spot DAOs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParkingSpot(spot: ParkingSpot): Long

    @Query("SELECT * FROM parking_spots ORDER BY timestamp DESC")
    fun getAllParkingSpots(): Flow<List<ParkingSpot>>

    @Query("DELETE FROM parking_spots WHERE id = :id")
    suspend fun deleteParkingSpot(id: Long)

    @Query("DELETE FROM parking_spots WHERE id NOT IN (SELECT id FROM parking_spots ORDER BY timestamp DESC LIMIT 10)")
    suspend fun trimParkingSpots()

    // Service Item DAOs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceItem(item: ServiceItem): Long

    @Update
    suspend fun updateServiceItem(item: ServiceItem)

    @Query("SELECT * FROM service_items")
    fun getAllServiceItems(): Flow<List<ServiceItem>>

    @Query("SELECT * FROM service_items")
    suspend fun getServiceItemsOnce(): List<ServiceItem>

    @Query("SELECT COALESCE(SUM(distanceMeters), 0) FROM rides")
    suspend fun getTotalRideDistanceMeters(): Double

    @Query("DELETE FROM service_items WHERE id = :id")
    suspend fun deleteServiceItem(id: Long)

    // Fuel Entry DAOs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelEntry(entry: FuelEntry): Long

    @Update
    suspend fun updateFuelEntry(entry: FuelEntry)

    @Query("SELECT * FROM fuel_entries ORDER BY dateTime DESC")
    fun getAllFuelEntries(): Flow<List<FuelEntry>>

    @Query("DELETE FROM fuel_entries WHERE id = :id")
    suspend fun deleteFuelEntry(id: Long)
}
